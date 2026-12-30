package com.lekhani.android.voice

import android.app.ActivityManager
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
 * - `offlineVoice`: real dual-thread `OnlineRecognizer` + `AudioRecord` streaming backend.
 *
 * Performance & UX:
 * - `rmsLevelFlow` is separated from `state` so 20 Hz waveform animation never recomposes text/pill.
 * - Continuous multi-sentence dictation with 30s pure-silence safety auto-stop.
 * - Flush-preserving `switchLanguage()` so toggling BN <-> EN never drops in-flight speech.
 * - Device-adaptive idle unload (90s normal / 20s low-RAM).
 */
enum class VoiceEarcon { START, STOP, ERROR }

class SherpaOnnxAsrEngine(
    private val context: Context,
    var languageTag: String = "bn-BD",
    private val isEnglishUi: Boolean = false,
    private val contextProvider: (() -> CharSequence)? = null,
    private val onResult: ((String) -> Unit)? = null,
    private val onEarcon: ((VoiceEarcon) -> Unit)? = null,
) : OfflineAsrEngine {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val _state = MutableStateFlow<VoiceTypingState>(VoiceTypingState.Idle)
    override val state: StateFlow<VoiceTypingState> = _state.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevelFlow: StateFlow<Float> = _rmsLevel.asStateFlow()

    private val backend = SherpaOnnxBackend(
        onReady = {
            mainHandler.post {
                if (_state.value is VoiceTypingState.Processing || _state.value is VoiceTypingState.Listening) {
                    onEarcon?.invoke(VoiceEarcon.START)
                    _state.value = VoiceTypingState.Listening(rmsLevel = 0f, partialTranscript = "")
                }
            }
        },
        onRms = { rms ->
            // Direct MutableStateFlow update avoids Posting Listening copies and Compose recomposition.
            _rmsLevel.value = rms
        },
        onPartial = { text ->
            val ctx = contextProvider?.invoke() ?: ""
            val normalized = VoiceTextPostProcessor.normalize(
                raw = text,
                languageTag = languageTag,
                contextBefore = ctx,
                applySpokenPunctuation = false,
            )
            mainHandler.post {
                val cur = _state.value
                if (cur is VoiceTypingState.Listening && cur.partialTranscript != normalized) {
                    _state.value = cur.copy(partialTranscript = normalized)
                }
            }
        },
        onUtterance = { phrase ->
            val ctx = contextProvider?.invoke() ?: ""
            val normalized = VoiceTextPostProcessor.normalize(
                raw = phrase,
                languageTag = languageTag,
                contextBefore = ctx,
                applySpokenPunctuation = true,
            )
            if (normalized.isNotEmpty()) {
                mainHandler.post {
                    onResult?.invoke(normalized)
                    val cur = _state.value
                    if (cur is VoiceTypingState.Listening) {
                        _state.value = cur.copy(partialTranscript = "")
                    }
                }
            }
        },
        onFinal = { finalText ->
            val ctx = contextProvider?.invoke() ?: ""
            val normalized = VoiceTextPostProcessor.normalize(
                raw = finalText,
                languageTag = languageTag,
                contextBefore = ctx,
                applySpokenPunctuation = true,
            )
            mainHandler.post {
                _rmsLevel.value = 0f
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
                    }, 300L)
                }
            }
        },
        onError = { msg ->
            mainHandler.post {
                _rmsLevel.value = 0f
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

    /** Speculatively loads the active model on non-low-RAM devices so the first mic tap is instant. */
    fun prewarmIfReady() {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        if (am?.isLowRamDevice == true) return
        if (!isModelReady()) return
        val dir = SherpaOnnxPackManager.getPackDir(context, languageTag)
        backend.prewarm(dir)
    }

    /** Flushes any in-flight partial transcript before swapping to [newLanguageTag]. */
    fun switchLanguage(newLanguageTag: String) {
        val previousTag = languageTag
        val pending = backend.stop()
        if (pending.isNotBlank()) {
            val ctx = contextProvider?.invoke() ?: ""
            val normalized = VoiceTextPostProcessor.normalize(
                raw = pending,
                languageTag = previousTag,
                contextBefore = ctx,
                applySpokenPunctuation = true,
            )
            if (normalized.isNotEmpty()) {
                mainHandler.post { onResult?.invoke(normalized) }
            }
        }
        backend.cancel()
        languageTag = newLanguageTag
        if (isModelReady()) {
            startListening()
        } else {
            _rmsLevel.value = 0f
            _state.value = VoiceTypingState.Idle
        }
    }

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
        _rmsLevel.value = 0f
        _state.value = VoiceTypingState.Processing(partialTranscript = "")
        val ok = backend.start(dir, languageTag)
        if (!ok) {
            _state.value = VoiceTypingState.Idle
        }
    }

    override fun stopListening(): String {
        val ctx = contextProvider?.invoke() ?: ""
        val text = VoiceTextPostProcessor.normalize(
            raw = backend.stop(),
            languageTag = languageTag,
            contextBefore = ctx,
            applySpokenPunctuation = true,
        )
        val wasListening = _state.value is VoiceTypingState.Listening || _state.value is VoiceTypingState.Processing
        _rmsLevel.value = 0f
        scheduleIdleUnload()
        _state.value = VoiceTypingState.Idle
        if (wasListening) {
            onEarcon?.invoke(VoiceEarcon.STOP)
        }
        return text
    }

    override fun cancel() {
        backend.cancel()
        _rmsLevel.value = 0f
        scheduleIdleUnload()
        _state.value = VoiceTypingState.Idle
    }

    override fun release() {
        mainHandler.removeCallbacks(idleUnloadRunnable)
        backend.release()
        _rmsLevel.value = 0f
        _state.value = VoiceTypingState.Idle
    }

    private fun scheduleIdleUnload() {
        mainHandler.removeCallbacks(idleUnloadRunnable)
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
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

        internal fun normalizeTranscript(raw: String, languageTag: String): String =
            VoiceTextPostProcessor.normalize(
                raw = raw,
                languageTag = languageTag,
                contextBefore = "a ",
                applySpokenPunctuation = false,
            )
    }
}
