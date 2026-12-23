package com.lekhani.android.voice

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import com.lekhani.android.ffi.AsrAudioProcessor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Zero-download System Voice engine implementing [OfflineAsrEngine].
 *
 * - **Android 12+ (API 31+)**: strictly uses `SpeechRecognizer.createOnDeviceSpeechRecognizer()`
 *   (no silent cloud fallback).
 * - **Older Android (API < 31)**: uses `SpeechRecognizer.createSpeechRecognizer()` with
 *   `RecognizerIntent.EXTRA_PREFER_OFFLINE = true`.
 * - Pipes returned Bengali transcripts through local [AsrAudioProcessor.formatTranscript]
 *   for offline smart punctuation (`।`, `?`, `,`).
 */
class SystemVoiceAsrEngine(
    private val context: Context,
    private val audioProcessor: AsrAudioProcessor = AsrAudioProcessor(),
    var languageTag: String = "bn-BD",
    private val onResult: ((String) -> Unit)? = null,
) : OfflineAsrEngine {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val _state = MutableStateFlow<VoiceTypingState>(VoiceTypingState.Idle)
    override val state: StateFlow<VoiceTypingState> = _state.asStateFlow()

    private var recognizer: SpeechRecognizer? = null
    private var lastTranscript: String = ""

    override fun isModelReady(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
        } else {
            SpeechRecognizer.isRecognitionAvailable(context)
        }
    }

    override fun startListening() {
        mainHandler.post {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED
            ) {
                _state.value = VoiceTypingState.Error("Microphone permission not granted")
                return@post
            }
            if (!isModelReady()) {
                _state.value = VoiceTypingState.Error(
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        "On-device voice recognition unavailable on this device"
                    } else {
                        "System voice recognition unavailable"
                    }
                )
                return@post
            }
            cancelInternal()
            lastTranscript = ""
            val sr = try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
                } else {
                    SpeechRecognizer.createSpeechRecognizer(context)
                }
            } catch (_: Exception) {
                _state.value = VoiceTypingState.Error("Failed to initialize speech recognizer")
                return@post
            }
            sr.setRecognitionListener(listener)
            recognizer = sr

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            }
            _state.value = VoiceTypingState.Listening(rmsLevel = 0f, partialTranscript = "")
            try {
                sr.startListening(intent)
            } catch (_: Exception) {
                _state.value = VoiceTypingState.Error("Could not start voice recognition")
                cancelInternal()
            }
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
            cancelInternal()
            _state.value = VoiceTypingState.Idle
        }
    }

    override fun release() {
        mainHandler.post {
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
            val msg = when (error) {
                SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
                SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE,
                -> "Offline Bengali voice pack not installed"
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required"
                SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                SpeechRecognizer.ERROR_NO_MATCH -> ""
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> ""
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
                runCatching { audioProcessor.restorePunctuation(raw) }.getOrDefault(raw)
            } else {
                ""
            }
            lastTranscript = punctuated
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
}
