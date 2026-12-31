package com.lekhani.voice

import android.Manifest
import android.app.ActivityManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.ContextParams
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionService
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.core.content.ContextCompat

/**
 * Headless Android [RecognitionService] backed by Sherpa-ONNX streaming INT8 models.
 *
 * Works seamlessly both inside Lekhani Keyboard (via explicit ComponentName binding)
 * and system-wide inside any app that uses Android's SpeechRecognizer API.
 */
class LekhaniRecognitionService : RecognitionService() {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var activeCallback: Callback? = null
    private val accLock = Any()
    private val accumulated = StringBuilder()

    private val engine = VoiceStreamingEngine(
        onReady = {
            Log.i(TAG, "VoiceStreamingEngine ready")
            mainHandler.post {
                runCatching { activeCallback?.readyForSpeech(Bundle()) }
            }
        },
        onRms = { rms ->
            val rmsDb = (rms * 12f) - 2f
            mainHandler.post {
                runCatching { activeCallback?.rmsChanged(rmsDb) }
            }
        },
        onPartial = { text ->
            val tail = text.trim()
            val combined = buildCombined(tail)
            mainHandler.post {
                val bundle = Bundle().apply {
                    putStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION, arrayListOf(combined))
                    putString(EXTRA_CURRENT_TAIL, tail)
                }
                runCatching { activeCallback?.partialResults(bundle) }
            }
        },
        onUtterance = { phrase ->
            val clean = phrase.trim()
            if (clean.isNotEmpty()) {
                val combined = synchronized(accLock) {
                    if (accumulated.isNotEmpty()) accumulated.append(' ')
                    accumulated.append(clean)
                    accumulated.toString()
                }
                mainHandler.post {
                    val bundle = Bundle().apply {
                        putStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION, arrayListOf(combined))
                        putString(EXTRA_COMMIT_PHRASE, clean)
                    }
                    runCatching { activeCallback?.partialResults(bundle) }
                }
            }
        },
        onFinal = { finalText ->
            val combined = buildCombined(finalText)
            mainHandler.post {
                stopMicForeground()
                scheduleIdleUnload()
                val cb = activeCallback
                activeCallback = null
                synchronized(accLock) { accumulated.clear() }
                if (cb != null) {
                    val bundle = Bundle().apply {
                        putStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION, arrayListOf(combined))
                    }
                    runCatching { cb.results(bundle) }
                }
            }
        },
        onError = { msg ->
            Log.e(TAG, "VoiceStreamingEngine error: $msg")
            mainHandler.post {
                stopMicForeground()
                scheduleIdleUnload()
                val cb = activeCallback
                activeCallback = null
                synchronized(accLock) { accumulated.clear() }
                runCatching { cb?.error(SpeechRecognizer.ERROR_AUDIO) }
            }
        },
    )

    private val idleUnloadRunnable = Runnable {
        engine.release()
    }

    private fun buildCombined(tail: String): String = synchronized(accLock) {
        val t = tail.trim()
        when {
            accumulated.isEmpty() -> t
            t.isEmpty() -> accumulated.toString()
            else -> "$accumulated $t"
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_PREPARE_MIC) {
            Log.i(TAG, "Preparing foreground microphone service from caller")
            startMicForeground()
            // Speculatively pre-warm the preferred installed pack so the first tap feels instant.
            val hintLang = intent.getStringExtra(RecognizerIntent.EXTRA_LANGUAGE)
            val prewarmPack = if (!hintLang.isNullOrBlank() && VoicePackManager.isPackInstalled(this, hintLang)) {
                VoicePackManager.specForLanguage(hintLang)
            } else {
                VoicePackManager.ALL_PACKS.firstOrNull { VoicePackManager.isPackInstalled(this, it.languageTag) }
            }
            if (prewarmPack != null) {
                engine.prewarm(VoicePackManager.getPackDir(this, prewarmPack.languageTag))
            }
        } else if (intent?.action == ACTION_RELEASE_MIC) {
            // Keep the recognizer warm until idleUnloadRunnable fires (avoids 1.2-2.0s cold reload on next tap).
            stopMicForeground()
            scheduleIdleUnload()
        }
        return START_NOT_STICKY
    }

    override fun onStartListening(recognizerIntent: Intent?, listener: Callback?) {
        mainHandler.removeCallbacks(idleUnloadRunnable)
        if (listener == null) return
        val lang = recognizerIntent?.getStringExtra(RecognizerIntent.EXTRA_LANGUAGE)
            ?: recognizerIntent?.getStringExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE)
            ?: "bn-BD"

        val hasSelfMic = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (!hasSelfMic) {
            Log.w(TAG, "Lekhani Voice missing RECORD_AUDIO permission")
            stopMicForeground()
            stopSelf()
            runCatching { listener.error(SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) }
            return
        }

        if (!VoicePackManager.isPackInstalled(this, lang)) {
            Log.w(TAG, "Voice pack not installed for $lang")
            stopMicForeground()
            stopSelf()
            runCatching { listener.error(SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED) }
            return
        }

        Log.i(TAG, "Starting offline recognition for $lang")
        startMicForeground()
        synchronized(accLock) { accumulated.clear() }
        activeCallback = listener
        val modelDir = VoicePackManager.getPackDir(this, lang)
        val audioCtx: Context = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                val params = ContextParams.Builder()
                    .setNextAttributionSource(listener.callingAttributionSource)
                    .build()
                createContext(params)
            }.getOrDefault(this)
        } else {
            this
        }
        engine.start(modelDir, audioContext = audioCtx)
    }

    override fun onCancel(listener: Callback?) {
        if (listener == null || listener == activeCallback) {
            activeCallback = null
            synchronized(accLock) { accumulated.clear() }
            engine.cancel()
            stopMicForeground()
            // Do NOT call stopSelf() here: keep the warm ONNX recognizer alive until idleUnloadRunnable fires.
            scheduleIdleUnload()
        }
    }

    override fun onStopListening(listener: Callback?) {
        if (listener == null || listener == activeCallback) {
            engine.stop()
        }
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(idleUnloadRunnable)
        stopMicForeground()
        engine.release()
        super.onDestroy()
    }

    private fun startMicForeground() {
        runCatching {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val ch = NotificationChannel(
                    CHANNEL_ID,
                    "Voice Typing",
                    NotificationManager.IMPORTANCE_LOW,
                ).apply { setShowBadge(false) }
                nm.createNotificationChannel(ch)
            }
            val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Notification.Builder(this, CHANNEL_ID)
            } else {
                @Suppress("DEPRECATION")
                Notification.Builder(this)
            }
            val notif = builder
                .setSmallIcon(android.R.drawable.ic_btn_speak_now)
                .setContentTitle("Lekhani Voice")
                .setContentText("Listening offline")
                .setOngoing(true)
                .build()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
            } else {
                startForeground(NOTIF_ID, notif)
            }
        }.onFailure { e ->
            Log.w(TAG, "startForeground skipped: ${e.message}")
        }
    }

    private fun stopMicForeground() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
        }
    }

    private fun scheduleIdleUnload() {
        mainHandler.removeCallbacks(idleUnloadRunnable)
        val am = getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val timeoutMs = if (am?.isLowRamDevice == true) 20_000L else 90_000L
        mainHandler.postDelayed(idleUnloadRunnable, timeoutMs)
    }

    companion object {
        private const val TAG = "LekhaniRecService"
        private const val CHANNEL_ID = "lekhani_voice_mic"
        private const val NOTIF_ID = 4107
        const val ACTION_PREPARE_MIC = "com.lekhani.voice.action.PREPARE_MIC"
        const val ACTION_RELEASE_MIC = "com.lekhani.voice.action.RELEASE_MIC"
        const val EXTRA_COMMIT_PHRASE = "com.lekhani.voice.extra.COMMIT_PHRASE"
        const val EXTRA_CURRENT_TAIL = "com.lekhani.voice.extra.CURRENT_TAIL"
    }
}
