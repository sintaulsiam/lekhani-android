package com.lekhani.android.voice

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import com.lekhani.android.data.settings.KeyboardPreferences.VoiceRecognitionMode
import com.lekhani.android.ffi.AsrAudioProcessor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * System Voice ASR engine implementing [OfflineAsrEngine] with user-selectable mode:
 *
 * - [VoiceRecognitionMode.ON_DEVICE_ONLY]: strictly uses `createOnDeviceSpeechRecognizer()`
 *   on API 31+ with `EXTRA_PREFER_OFFLINE = true`.
 * - [VoiceRecognitionMode.AUTO_FALLBACK]: tries on-device first; if the offline voice pack
 *   is missing (`ERROR_LANGUAGE_UNAVAILABLE` / `ERROR_LANGUAGE_NOT_SUPPORTED`), retries once
 *   with the default system `SpeechRecognizer`.
 * - [VoiceRecognitionMode.SYSTEM_DEFAULT]: directly uses the default system `SpeechRecognizer`
 *   (same approach as Borno).
 */
class SystemVoiceAsrEngine(
    private val context: Context,
    private val audioProcessor: AsrAudioProcessor = AsrAudioProcessor(),
    var languageTag: String = "bn-BD",
    var mode: VoiceRecognitionMode = VoiceRecognitionMode.AUTO_FALLBACK,
    private val onResult: ((String) -> Unit)? = null,
) : OfflineAsrEngine {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val _state = MutableStateFlow<VoiceTypingState>(VoiceTypingState.Idle)
    override val state: StateFlow<VoiceTypingState> = _state.asStateFlow()

    private var recognizer: SpeechRecognizer? = null
    private var lastTranscript: String = ""
    private var usingFallbackThisSession: Boolean = false

    fun isOnDeviceAvailable(): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
    }

    override fun isModelReady(): Boolean {
        return isOnDeviceAvailable() || SpeechRecognizer.isRecognitionAvailable(context)
    }

    override fun startListening() {
        mainHandler.post {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED
            ) {
                _state.value = VoiceTypingState.Error("Microphone permission required")
                return@post
            }
            if (!isModelReady()) {
                _state.value = VoiceTypingState.Error("Voice recognition unavailable")
                return@post
            }
            usingFallbackThisSession = false
            val preferOnDevice = mode != VoiceRecognitionMode.SYSTEM_DEFAULT && isOnDeviceAvailable()
            startInternal(useOnDevice = preferOnDevice, preferOffline = mode == VoiceRecognitionMode.ON_DEVICE_ONLY)
        }
    }

    private fun startInternal(useOnDevice: Boolean, preferOffline: Boolean) {
        cancelInternal()
        lastTranscript = ""
        val sr = try {
            if (useOnDevice && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
            } else {
                SpeechRecognizer.createSpeechRecognizer(context)
            }
        } catch (_: Exception) {
            _state.value = VoiceTypingState.Error("Failed to start speech recognizer")
            return
        }
        sr.setRecognitionListener(listener)
        recognizer = sr

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            if (preferOffline) {
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            }
        }
        _state.value = VoiceTypingState.Listening(rmsLevel = 0f, partialTranscript = "")
        try {
            sr.startListening(intent)
        } catch (_: Exception) {
            _state.value = VoiceTypingState.Error("Could not start voice recognition")
            cancelInternal()
        }
    }

    override fun stopListening(): String {
        mainHandler.post {
            try {
                recognizer?.stopListening()
            } catch (_: Exception) {
            }
        }
        return lastTranscript
    }

    override fun cancel() {
        mainHandler.post {
            usingFallbackThisSession = false
            cancelInternal()
            _state.value = VoiceTypingState.Idle
        }
    }

    override fun release() {
        mainHandler.post {
            usingFallbackThisSession = false
            cancelInternal()
            _state.value = VoiceTypingState.Idle
        }
    }

    private fun cancelInternal() {
        val sr = recognizer
        recognizer = null
        if (sr != null) {
            try {
                sr.cancel()
            } catch (_: Exception) {
            }
            try {
                sr.destroy()
            } catch (_: Exception) {
            }
        }
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) = Unit
        override fun onBeginningOfSpeech() = Unit
        override fun onRmsChanged(rmsdB: Float) {
            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            val cur = _state.value
            if (cur is VoiceTypingState.Listening) {
                _state.value = cur.copy(rmsLevel = normalized)
            }
        }
        override fun onBufferReceived(buffer: ByteArray?) = Unit
        override fun onEndOfSpeech() {
            val cur = _state.value
            if (cur is VoiceTypingState.Listening) {
                _state.value = cur.copy(rmsLevel = 0f)
            }
        }
        override fun onError(error: Int) {
            val isMissingPack = error == SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED ||
                error == SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE

            // In AUTO_FALLBACK mode, transparently retry once using default system recognizer.
            if (isMissingPack &&
                mode == VoiceRecognitionMode.AUTO_FALLBACK &&
                !usingFallbackThisSession &&
                SpeechRecognizer.isRecognitionAvailable(context)
            ) {
                usingFallbackThisSession = true
                startInternal(useOnDevice = false, preferOffline = false)
                return
            }

            val msg = when (error) {
                SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
                SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE,
                -> if (languageTag.startsWith("en")) {
                    "Offline English voice pack missing"
                } else {
                    "Offline Bengali voice pack missing"
                }
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required"
                SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                SpeechRecognizer.ERROR_NO_MATCH -> ""
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> ""
                SpeechRecognizer.ERROR_NETWORK,
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT,
                -> "Speech service unavailable"
                else -> "Voice recognition failed"
            }
            cancelInternal()
            _state.value = if (msg.isEmpty()) VoiceTypingState.Idle else VoiceTypingState.Error(msg)
        }
        override fun onResults(results: Bundle?) {
            val raw = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            val punctuated = if (raw.isNotEmpty()) {
                if (languageTag.startsWith("bn")) {
                    runCatching { audioProcessor.restorePunctuation(raw) }.getOrDefault(raw)
                } else {
                    raw
                }
            } else {
                ""
            }
            lastTranscript = punctuated
            usingFallbackThisSession = false
            cancelInternal()
            _state.value = if (punctuated.isNotEmpty()) {
                VoiceTypingState.Completed(punctuated)
            } else {
                VoiceTypingState.Idle
            }
            if (punctuated.isNotEmpty()) {
                onResult?.invoke(punctuated)
                _state.value = VoiceTypingState.Idle
            }
        }
        override fun onPartialResults(partialResults: Bundle?) {
            val partial = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (partial.isNotEmpty()) {
                val cur = _state.value
                if (cur is VoiceTypingState.Listening) {
                    _state.value = cur.copy(partialTranscript = partial)
                }
            }
        }
        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    companion object {
        fun triggerOfflineModelDownload(context: Context, languageTag: String): Boolean {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
            ) {
                val launched = runCatching {
                    val sr = SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
                    }
                    sr.triggerModelDownload(intent)
                    sr.destroy()
                }.isSuccess
                if (launched) return true
            }
            return runCatching {
                val settingsIntent = Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(settingsIntent)
            }.isSuccess
        }
    }
}
