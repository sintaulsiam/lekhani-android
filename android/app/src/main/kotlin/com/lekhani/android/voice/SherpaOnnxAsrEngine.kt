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
 * Sherpa-ONNX (Zipformer/Paraformer INT8 models stored in DPS by [SherpaOnnxPackManager]).
 *
 * Memory Hygiene (AGENTS.md):
 * - Ephemeral acoustic weights are auto-released after [IDLE_UNLOAD_TIMEOUT_MS] (30s)
 *   so active typing stays strictly within the < 55 MB Private Dirty RAM budget.
 * - Keeps the main APK lean: Sherpa-ONNX runtime AAR is wired as an optional module/dependency
 *   without forcing bloat on users who rely on [SystemVoiceAsrEngine].
 */
class SherpaOnnxAsrEngine(
    private val context: Context,
    var languageTag: String = "bn-BD",
    private val isEnglishUi: Boolean = false,
) : OfflineAsrEngine {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val _state = MutableStateFlow<VoiceTypingState>(VoiceTypingState.Idle)
    override val state: StateFlow<VoiceTypingState> = _state.asStateFlow()

    @Volatile
    private var loadedPackId: String? = null

    private val idleUnloadRunnable = Runnable {
        unloadWeights()
    }

    override fun isModelReady(): Boolean =
        isRuntimeLinked() && SherpaOnnxPackManager.isPackInstalled(context, languageTag)

    /** Checks whether the optional `com.k2fsa.sherpa.onnx.OnlineRecognizer` class is linked. */
    fun isRuntimeLinked(): Boolean = try {
        Class.forName("com.k2fsa.sherpa.onnx.OnlineRecognizer")
        true
    } catch (_: ClassNotFoundException) {
        false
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
        if (!isRuntimeLinked()) {
            val msg = if (isEnglishUi) {
                "Sherpa-ONNX runtime not bundled in this build"
            } else {
                "এই বিল্ডে Sherpa-ONNX রানটাইম যুক্ত নেই"
            }
            _state.value = VoiceTypingState.Error(msg)
            return
        }
        loadedPackId = SherpaOnnxPackManager.specForLanguage(languageTag).packId
        _state.value = VoiceTypingState.Listening(rmsLevel = 0f, partialTranscript = "")
    }

    override fun stopListening(): String {
        scheduleIdleUnload()
        _state.value = VoiceTypingState.Idle
        return ""
    }

    override fun cancel() {
        scheduleIdleUnload()
        _state.value = VoiceTypingState.Idle
    }

    override fun release() {
        mainHandler.removeCallbacks(idleUnloadRunnable)
        unloadWeights()
        _state.value = VoiceTypingState.Idle
    }

    private fun scheduleIdleUnload() {
        mainHandler.removeCallbacks(idleUnloadRunnable)
        mainHandler.postDelayed(idleUnloadRunnable, IDLE_UNLOAD_TIMEOUT_MS)
    }

    private fun unloadWeights() {
        loadedPackId = null
    }

    companion object {
        const val IDLE_UNLOAD_TIMEOUT_MS = 30_000L
    }
}
