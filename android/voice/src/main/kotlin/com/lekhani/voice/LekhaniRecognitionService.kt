package com.lekhani.voice

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionService
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

/**
 * Headless Android [RecognitionService] backed by Sherpa-ONNX streaming INT8 models.
 *
 * Works seamlessly both inside Lekhani Keyboard (via explicit ComponentName binding)
 * and system-wide inside any app that uses Android's SpeechRecognizer API.
 */
class LekhaniRecognitionService : RecognitionService() {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var activeCallback: Callback? = null
    private val accumulated = StringBuilder()

    private val engine = VoiceStreamingEngine(
        onReady = {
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
            val combined = buildCombined(text)
            mainHandler.post {
                val bundle = Bundle().apply {
                    putStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION, arrayListOf(combined))
                }
                runCatching { activeCallback?.partialResults(bundle) }
            }
        },
        onUtterance = { phrase ->
            if (phrase.isNotBlank()) {
                if (accumulated.isNotEmpty()) accumulated.append(' ')
                accumulated.append(phrase.trim())
            }
        },
        onFinal = { finalText ->
            val combined = buildCombined(finalText)
            mainHandler.post {
                scheduleIdleUnload()
                val cb = activeCallback
                activeCallback = null
                accumulated.clear()
                if (cb != null) {
                    val bundle = Bundle().apply {
                        putStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION, arrayListOf(combined))
                    }
                    runCatching { cb.results(bundle) }
                }
            }
        },
        onError = { _ ->
            mainHandler.post {
                scheduleIdleUnload()
                val cb = activeCallback
                activeCallback = null
                accumulated.clear()
                runCatching { cb?.error(SpeechRecognizer.ERROR_AUDIO) }
            }
        },
    )

    private val idleUnloadRunnable = Runnable {
        engine.release()
    }

    private fun buildCombined(tail: String): String {
        val t = tail.trim()
        return when {
            accumulated.isEmpty() -> t
            t.isEmpty() -> accumulated.toString()
            else -> "$accumulated $t"
        }
    }

    override fun onStartListening(recognizerIntent: Intent?, listener: Callback?) {
        mainHandler.removeCallbacks(idleUnloadRunnable)
        if (listener == null) return
        val lang = recognizerIntent?.getStringExtra(RecognizerIntent.EXTRA_LANGUAGE)
            ?: recognizerIntent?.getStringExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE)
            ?: "bn-BD"

        if (!VoicePackManager.isPackInstalled(this, lang)) {
            runCatching { listener.error(SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED) }
            return
        }

        accumulated.clear()
        activeCallback = listener
        val modelDir = VoicePackManager.getPackDir(this, lang)
        engine.start(modelDir)
    }

    override fun onCancel(listener: Callback?) {
        if (listener == null || listener == activeCallback) {
            activeCallback = null
            accumulated.clear()
            engine.cancel()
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
        engine.release()
        super.onDestroy()
    }

    private fun scheduleIdleUnload() {
        mainHandler.removeCallbacks(idleUnloadRunnable)
        val am = getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val timeoutMs = if (am?.isLowRamDevice == true) 20_000L else 90_000L
        mainHandler.postDelayed(idleUnloadRunnable, timeoutMs)
    }
}
