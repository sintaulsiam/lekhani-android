package com.lekhani.android.voice

import android.content.Context
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * SherpaOnnxAsrEngine
 *
 * Implements [OfflineAsrEngine] for optional 100% Google-free streaming ASR via
 * Sherpa-ONNX (Zipformer INT8 models stored in DPS by [SherpaOnnxPackManager]).
 *
 * Flavor split:
 * - `standard`: stub [SherpaOnnxBackend] (0 MB extra APK bloat).
 * - `offlineVoice`: real `OnlineRecognizer` + `AudioRecord` streaming backend.
 *
 * Memory Hygiene (AGENTS.md):
 * - Ephemeral acoustic weights are auto-released after [IDLE_UNLOAD_TIMEOUT_MS] (30s)
 *   so active typing stays strictly within the < 55 MB Private Dirty RAM budget.
 */
enum class VoiceEarcon { START, STOP, ERROR }

class SherpaOnnxAsrEngine(
    private val context: Context,
    var languageTag: String = "bn-BD",
    private val isEnglishUi: Boolean = false,
    private val onResult: ((String) -> Unit)? = null,
    private val onEarcon: ((VoiceEarcon) -> Unit)? = null,
) : OfflineAsrEngine {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val _state = MutableStateFlow<VoiceTypingState>(VoiceTypingState.Idle)
    override val state: StateFlow<VoiceTypingState> = _state.asStateFlow()

    private val backend = SherpaOnnxBackend(
        onReady = {
            mainHandler.post {
                if (_state.value is VoiceTypingState.Processing || _state.value is VoiceTypingState.Listening) {
                    onEarcon?.invoke(VoiceEarcon.START)
                    _state.value = VoiceTypingState.Listening(rmsLevel = 0f, partialTranscript = "")
                }
            }
        },
        onPartial = { text, rms ->
            val normalized = normalizeTranscript(text, languageTag)
            mainHandler.post {
                if (_state.value is VoiceTypingState.Listening) {
                    _state.value = VoiceTypingState.Listening(rmsLevel = rms, partialTranscript = normalized)
                }
            }
        },
        onUtterance = { phrase ->
            val normalized = normalizeTranscript(phrase, languageTag)
            if (normalized.isNotEmpty()) {
                mainHandler.post {
                    onResult?.invoke(normalized)
                    if (_state.value is VoiceTypingState.Listening) {
                        _state.value = VoiceTypingState.Listening(rmsLevel = 0f, partialTranscript = "")
                    }
                }
            }
        },
        onFinal = { finalText ->
            val normalized = normalizeTranscript(finalText, languageTag)
            mainHandler.post {
                scheduleIdleUnload()
                if (normalized.isNotEmpty()) {
                    onResult?.invoke(normalized)
                }
                if (_state.value is VoiceTypingState.Listening || _state.value is VoiceTypingState.Processing) {
                    onEarcon?.invoke(VoiceEarcon.STOP)
                    _state.value = VoiceTypingState.Completed(normalized)
                    mainHandler.postDelayed({
                        if (_state.value is VoiceTypingState.Completed) {
                            _state.value = VoiceTypingState.Idle
                        }
                    }, 400L)
                }
            }
        },
        onError = { msg ->
            mainHandler.post {
                scheduleIdleUnload()
                onEarcon?.invoke(VoiceEarcon.ERROR)
                _state.value = VoiceTypingState.Error(msg)
            }
        },
    )

    private val idleUnloadRunnable = Runnable {
        backend.release()
    }

    override fun isModelReady(): Boolean =
        backend.isLinked() && SherpaOnnxPackManager.isPackInstalled(context, languageTag)

    fun isRuntimeLinked(): Boolean = backend.isLinked()

    override fun startListening() {
        mainHandler.removeCallbacks(idleUnloadRunnable)
        if (!SherpaOnnxPackManager.isPackInstalled(context, languageTag)) {
            val spec = SherpaOnnxPackManager.specForLanguage(languageTag)
            val msg = if (isEnglishUi) {
                "${spec.displayNameEn} not installed"
            } else {
                "${spec.displayNameBn} ইনস্টল করা নেই"
            }
            _state.value = VoiceTypingState.Error(msg)
            return
        }
        if (!backend.isLinked()) {
            val msg = if (isEnglishUi) {
                "Use the offlineVoice build for Sherpa-ONNX"
            } else {
                "Sherpa-ONNX এর জন্য offlineVoice বিল্ড ব্যবহার করুন"
            }
            _state.value = VoiceTypingState.Error(msg)
            return
        }
        val dir = SherpaOnnxPackManager.getPackDir(context, languageTag)
        _state.value = VoiceTypingState.Processing(partialTranscript = "")
        val ok = backend.start(dir, languageTag)
        if (!ok) {
            _state.value = VoiceTypingState.Idle
        }
    }

    override fun stopListening(): String {
        val text = normalizeTranscript(backend.stop(), languageTag)
        val wasListening = _state.value is VoiceTypingState.Listening || _state.value is VoiceTypingState.Processing
        scheduleIdleUnload()
        _state.value = VoiceTypingState.Idle
        if (wasListening) {
            onEarcon?.invoke(VoiceEarcon.STOP)
        }
        return text
    }

    override fun cancel() {
        backend.cancel()
        scheduleIdleUnload()
        _state.value = VoiceTypingState.Idle
    }

    override fun release() {
        mainHandler.removeCallbacks(idleUnloadRunnable)
        backend.release()
        _state.value = VoiceTypingState.Idle
    }

    private fun scheduleIdleUnload() {
        mainHandler.removeCallbacks(idleUnloadRunnable)
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
        val timeoutMs = if (am?.isLowRamDevice == true) {
            IDLE_UNLOAD_LOW_RAM_MS
        } else {
            IDLE_UNLOAD_TIMEOUT_MS
        }
        mainHandler.postDelayed(idleUnloadRunnable, timeoutMs)
    }

    companion object {
        const val IDLE_UNLOAD_TIMEOUT_MS = 90_000L
        const val IDLE_UNLOAD_LOW_RAM_MS = 20_000L

        private val ENGLISH_PRONOUN_I_REGEX = Regex("""\bi(?=('m|'ve|'ll|'d)\b|\b)""")
        private val MULTI_SPACE_REGEX = Regex("""\s{2,}""")

        /**
         * Normalizes Sherpa-ONNX transcripts.
         * Official `k2-fsa` English Zipformer models emit ALL-CAPS BPE tokens (LibriSpeech style);
         * convert those to natural lowercase while preserving standalone pronoun `I` and contractions.
         */
        internal fun normalizeTranscript(raw: String, languageTag: String): String {
            val cleaned = raw.trim().replace(MULTI_SPACE_REGEX, " ")
            if (cleaned.isEmpty() || !languageTag.startsWith("en")) return cleaned
            val hasLetter = cleaned.any { it.isLetter() }
            val hasLowerAscii = cleaned.any { it in 'a'..'z' }
            if (!hasLetter || hasLowerAscii) return cleaned
            val lowered = cleaned.lowercase(java.util.Locale.ROOT)
            return ENGLISH_PRONOUN_I_REGEX.replace(lowered, "I")
        }
    }
}
