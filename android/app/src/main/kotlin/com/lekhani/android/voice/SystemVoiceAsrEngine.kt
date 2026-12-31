package com.lekhani.android.voice

import android.Manifest
import android.content.ComponentName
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
 *   is missing or the on-device recognizer fails before capturing speech, retries once
 *   with the default system `SpeechRecognizer`.
 * - [VoiceRecognitionMode.SYSTEM_DEFAULT]: directly uses the default system `SpeechRecognizer`
 *   (same approach as Borno).
 *
 * Tuned for single-utterance dictation: speak one line continuously, pause to auto-stop.
 * Results are always delivered asynchronously via [onResult] to avoid duplicate commits.
 */
class SystemVoiceAsrEngine(
    private val context: Context,
    private val audioProcessor: AsrAudioProcessor = AsrAudioProcessor(),
    var languageTag: String = "bn-BD",
    var mode: VoiceRecognitionMode = VoiceRecognitionMode.AUTO_FALLBACK,
    var autoPunctuation: Boolean = true,
    var isEnglishUi: Boolean = true,
    private val contextProvider: (() -> CharSequence)? = null,
    private val onResult: ((String) -> Unit)? = null,
) : OfflineAsrEngine {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val _state = MutableStateFlow<VoiceTypingState>(VoiceTypingState.Idle)
    override val state: StateFlow<VoiceTypingState> = _state.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevelFlow: StateFlow<Float> = _rmsLevel.asStateFlow()

    private var recognizer: SpeechRecognizer? = null
    private var lastTranscript: String = ""
    private var lastPartialTranscript: String = ""
    private var usingFallbackThisSession: Boolean = false
    private var hasFinalizedThisSession: Boolean = false
    private var userRequestedStop: Boolean = false
    private var lastSpeechActivityMs: Long = 0L
    private var consecutiveSilentRetries: Int = 0
    private var companionPrepared: Boolean = false
    private var committedViaCompanion: Boolean = false
    private var sessionGen: Long = 0L

    private val restartRunnable = Runnable {
        if (userRequestedStop) return@Runnable
        if (!isModelReady()) {
            _state.value = VoiceTypingState.Idle
            return@Runnable
        }
        val preferOnDevice = mode != VoiceRecognitionMode.SYSTEM_DEFAULT && isOnDeviceAvailable()
        startInternal(
            useOnDevice = preferOnDevice && !usingFallbackThisSession,
            preferOffline = mode == VoiceRecognitionMode.ON_DEVICE_ONLY,
        )
    }

    private val finalizingWatchdog = Runnable {
        if (hasFinalizedThisSession) return@Runnable
        val cur = _state.value
        if (cur is VoiceTypingState.Processing || cur is VoiceTypingState.Listening) {
            finalizeSession(lastPartialTranscript)
        }
    }

    private val maxSessionWatchdog = Runnable {
        if (hasFinalizedThisSession) return@Runnable
        if (_state.value is VoiceTypingState.Listening) {
            beginProcessingAndArmWatchdog()
            try {
                recognizer?.stopListening()
            } catch (_: Exception) {
                finalizeSession(lastPartialTranscript)
            }
        }
    }

    fun isLekhaniVoiceInstalled(): Boolean = isLekhaniVoiceCompanionInstalled(context)

    fun isOnDeviceAvailable(): Boolean {
        return isLekhaniVoiceInstalled() ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                SpeechRecognizer.isOnDeviceRecognitionAvailable(context))
    }

    override fun isModelReady(): Boolean {
        return isOnDeviceAvailable() || SpeechRecognizer.isRecognitionAvailable(context)
    }

    override fun startListening() {
        mainHandler.post {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED
            ) {
                _state.value = VoiceTypingState.Error(
                    if (isEnglishUi) "Microphone permission required" else "মাইক্রোফোন অনুমতি প্রয়োজন"
                )
                return@post
            }
            if (!isModelReady()) {
                _state.value = VoiceTypingState.Error(
                    if (isEnglishUi) "Voice recognition unavailable" else "ভয়েস রিকগনিশন পাওয়া যাচ্ছে না"
                )
                return@post
            }
            usingFallbackThisSession = false
            userRequestedStop = false
            lastSpeechActivityMs = System.currentTimeMillis()
            consecutiveSilentRetries = 0
            val preferOnDevice = mode != VoiceRecognitionMode.SYSTEM_DEFAULT && isOnDeviceAvailable()
            startInternal(useOnDevice = preferOnDevice, preferOffline = mode == VoiceRecognitionMode.ON_DEVICE_ONLY)
        }
    }

    /** Switches dictation language mid-session without closing the voice bar. */
    fun switchLanguage(newLanguageTag: String) {
        mainHandler.post {
            val previousTag = languageTag
            languageTag = newLanguageTag
            if (userRequestedStop || _state.value is VoiceTypingState.Idle) return@post
            // Commit any partial utterance before switching language
            val pending = lastPartialTranscript.trim()
            if (pending.isNotEmpty()) {
                val out = formatFinalTranscript(pending, previousTag)
                if (out.isNotEmpty()) onResult?.invoke(out)
            }
            lastPartialTranscript = ""
            consecutiveSilentRetries = 0
            usingFallbackThisSession = false
            hasFinalizedThisSession = false
            lastSpeechActivityMs = System.currentTimeMillis()
            mainHandler.removeCallbacks(restartRunnable)
            val preferOnDevice = mode != VoiceRecognitionMode.SYSTEM_DEFAULT && isOnDeviceAvailable()
            startInternal(
                useOnDevice = preferOnDevice,
                preferOffline = mode == VoiceRecognitionMode.ON_DEVICE_ONLY,
            )
        }
    }

    private fun startInternal(useOnDevice: Boolean, preferOffline: Boolean) {
        cancelInternal()
        sessionGen += 1L
        val currentGen = sessionGen
        lastTranscript = ""
        lastPartialTranscript = ""
        hasFinalizedThisSession = false
        committedViaCompanion = false

        val useCompanion = useOnDevice && isLekhaniVoiceInstalled()
        if (useCompanion) {
            // Promote Lekhani Voice to a microphone FGS from the visible IME so Android 14/15
            // audioserver does not silence AudioRecord ('App op 27 missing').
            companionPrepared = runCatching {
                val prep = Intent("com.lekhani.voice.action.PREPARE_MIC").apply {
                    component = LEKHANI_VOICE_COMPONENT
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
                }
                ContextCompat.startForegroundService(context, prep)
                true
            }.getOrDefault(false)
        }
        val sr = try {
            when {
                useCompanion ->
                    SpeechRecognizer.createSpeechRecognizer(context, LEKHANI_VOICE_COMPONENT)
                useOnDevice && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    SpeechRecognizer.isOnDeviceRecognitionAvailable(context) ->
                    SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
                else ->
                    SpeechRecognizer.createSpeechRecognizer(context)
            }
        } catch (_: Exception) {
            _state.value = VoiceTypingState.Error("Failed to start speech recognizer")
            return
        }
        sr.setRecognitionListener(createListener(currentGen))
        recognizer = sr

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            // GoogleTTSRecognitionService expects Int (not Long) for silence duration extras.
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, COMPLETE_SILENCE_MS.toInt())
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, POSSIBLY_COMPLETE_SILENCE_MS.toInt())
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, MIN_SPEECH_LENGTH_MS.toInt())
            if (preferOffline) {
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            }
        }
        _rmsLevel.value = 0f
        _state.value = VoiceTypingState.Listening(rmsLevel = 0f, partialTranscript = "")
        mainHandler.postDelayed(maxSessionWatchdog, MAX_SESSION_MS)
        try {
            sr.startListening(intent)
        } catch (_: Exception) {
            clearWatchdogs()
            _state.value = VoiceTypingState.Error("Could not start voice recognition")
            cancelInternal()
        }
    }

    override fun stopListening(): String {
        mainHandler.post {
            userRequestedStop = true
            mainHandler.removeCallbacks(restartRunnable)
            val sr = recognizer ?: run {
                if (!hasFinalizedThisSession && lastPartialTranscript.isNotBlank()) {
                    finalizeSession(lastPartialTranscript)
                } else {
                    _state.value = VoiceTypingState.Idle
                }
                return@post
            }
            if (_state.value is VoiceTypingState.Listening) {
                beginProcessingAndArmWatchdog()
                try {
                    sr.stopListening()
                } catch (_: Exception) {
                    finalizeSession(lastPartialTranscript)
                }
            } else {
                cancelInternal()
                _state.value = VoiceTypingState.Idle
            }
        }
        // Always deliver the final transcript asynchronously via onResult to prevent double commits.
        return ""
    }

    override fun cancel() {
        mainHandler.post {
            userRequestedStop = true
            usingFallbackThisSession = false
            hasFinalizedThisSession = true
            sessionGen += 1L
            mainHandler.removeCallbacks(restartRunnable)
            cancelInternal()
            lastPartialTranscript = ""
            _state.value = VoiceTypingState.Idle
        }
    }

    override fun release() {
        mainHandler.post {
            userRequestedStop = true
            usingFallbackThisSession = false
            hasFinalizedThisSession = true
            sessionGen += 1L
            mainHandler.removeCallbacks(restartRunnable)
            cancelInternal()
            lastPartialTranscript = ""
            _state.value = VoiceTypingState.Idle
        }
    }

    private fun clearWatchdogs() {
        mainHandler.removeCallbacks(finalizingWatchdog)
        mainHandler.removeCallbacks(maxSessionWatchdog)
        mainHandler.removeCallbacks(restartRunnable)
    }

    private fun beginProcessingAndArmWatchdog() {
        mainHandler.removeCallbacks(maxSessionWatchdog)
        mainHandler.removeCallbacks(finalizingWatchdog)
        _state.value = VoiceTypingState.Processing(lastPartialTranscript)
        mainHandler.postDelayed(finalizingWatchdog, FINALIZING_WATCHDOG_MS)
    }

    private fun formatFinalTranscript(rawText: String, langTag: String): String {
        val ctx = contextProvider?.invoke() ?: ""
        val normalized = VoiceTextPostProcessor.normalize(
            raw = rawText,
            languageTag = langTag,
            contextBefore = ctx,
            applySpokenPunctuation = true,
        )
        if (normalized.isEmpty()) return ""
        return if (autoPunctuation && langTag.startsWith("bn")) {
            runCatching { audioProcessor.restorePunctuation(normalized) }.getOrDefault(normalized)
        } else {
            normalized
        }
    }

    private fun finalizeSession(rawText: String) {
        if (hasFinalizedThisSession) return
        hasFinalizedThisSession = true
        sessionGen += 1L
        val finalOutput = formatFinalTranscript(rawText, languageTag)
        lastTranscript = finalOutput
        lastPartialTranscript = ""
        _rmsLevel.value = 0f
        cancelInternal()
        if (finalOutput.isNotEmpty()) {
            lastSpeechActivityMs = System.currentTimeMillis()
            consecutiveSilentRetries = 0
            onResult?.invoke(finalOutput)
        }
        if (!userRequestedStop) {
            _state.value = VoiceTypingState.Listening(rmsLevel = 0f, partialTranscript = "")
            mainHandler.postDelayed(restartRunnable, CONTINUOUS_RESTART_DELAY_MS)
        } else {
            usingFallbackThisSession = false
            _state.value = VoiceTypingState.Idle
        }
    }

    private fun cancelInternal() {
        clearWatchdogs()
        if (companionPrepared) {
            companionPrepared = false
            runCatching {
                val release = Intent("com.lekhani.voice.action.RELEASE_MIC").apply {
                    component = LEKHANI_VOICE_COMPONENT
                }
                context.startService(release)
            }
        }
        val sr = recognizer
        recognizer = null
        if (sr != null) {
            try {
                sr.setRecognitionListener(null)
            } catch (_: Exception) {
            }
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

    private fun createListener(gen: Long) = object : RecognitionListener {
        private fun isStale(): Boolean = gen != sessionGen || hasFinalizedThisSession

        override fun onReadyForSpeech(params: Bundle?) = Unit
        override fun onBeginningOfSpeech() {
            if (isStale()) return
            lastSpeechActivityMs = System.currentTimeMillis()
            consecutiveSilentRetries = 0
        }

        override fun onRmsChanged(rmsdB: Float) {
            if (isStale()) return
            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            // Direct MutableStateFlow update avoids recomposing the entire VoiceWaveformOverlay tree.
            _rmsLevel.value = normalized
        }

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            if (isStale()) return
            beginProcessingAndArmWatchdog()
        }

        override fun onError(error: Int) {
            if (isStale()) return
            clearWatchdogs()

            val isMissingPack = error == SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED ||
                error == SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE
            val isRetriableOnDeviceFailure = isMissingPack ||
                error == SpeechRecognizer.ERROR_CLIENT ||
                error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY ||
                error == SpeechRecognizer.ERROR_AUDIO ||
                error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS

            // In AUTO_FALLBACK mode, transparently retry once using default system recognizer
            // if the on-device recognizer failed before producing any speech.
            // Post to mainHandler so we never destroy() SpeechRecognizer re-entrantly inside onError().
            if (isRetriableOnDeviceFailure &&
                lastPartialTranscript.isBlank() &&
                mode == VoiceRecognitionMode.AUTO_FALLBACK &&
                !usingFallbackThisSession &&
                SpeechRecognizer.isRecognitionAvailable(context)
            ) {
                usingFallbackThisSession = true
                sessionGen += 1L
                mainHandler.post {
                    if (!hasFinalizedThisSession) {
                        startInternal(useOnDevice = false, preferOffline = false)
                    }
                }
                return
            }

            // Preserve any partial transcript already captured instead of silently discarding it.
            val recoverableError = error == SpeechRecognizer.ERROR_NO_MATCH ||
                error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT ||
                error == SpeechRecognizer.ERROR_AUDIO ||
                error == SpeechRecognizer.ERROR_NETWORK ||
                error == SpeechRecognizer.ERROR_NETWORK_TIMEOUT ||
                error == SpeechRecognizer.ERROR_CLIENT
            if (recoverableError && lastPartialTranscript.isNotBlank()) {
                finalizeSession(lastPartialTranscript)
                return
            }

            val msg = when (error) {
                SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
                SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE,
                -> if (languageTag.startsWith("en")) {
                    if (isEnglishUi) "Offline English voice pack missing" else "অফলাইন ইংরেজি ভয়েস প্যাক নেই"
                } else {
                    if (isEnglishUi) "Offline Bengali voice pack missing" else "অফলাইন বাংলা ভয়েস প্যাক নেই"
                }
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                    if (isEnglishUi) "Microphone permission required" else "মাইক্রোফোন অনুমতি প্রয়োজন"
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY ->
                    if (isEnglishUi) "Speech service busy, try again" else "ভয়েস সার্ভিস ব্যস্ত, আবার চেষ্টা করুন"
                SpeechRecognizer.ERROR_AUDIO ->
                    if (isEnglishUi) "Audio recording error" else "অডিও রেকর্ডিং সমস্যা"
                SpeechRecognizer.ERROR_NO_MATCH -> ""
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> ""
                SpeechRecognizer.ERROR_NETWORK,
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT,
                -> if (isEnglishUi) "Speech service unavailable" else "ভয়েস সার্ভিস পাওয়া যাচ্ছে না"
                else -> if (isEnglishUi) "Voice recognition failed" else "ভয়েস রিকগনিশন ব্যর্থ হয়েছে"
            }
            hasFinalizedThisSession = true
            sessionGen += 1L
            lastPartialTranscript = ""
            cancelInternal()
            val isSilentTimeout = error == SpeechRecognizer.ERROR_NO_MATCH ||
                error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
            if (isSilentTimeout &&
                !userRequestedStop &&
                (System.currentTimeMillis() - lastSpeechActivityMs) < CONTINUOUS_IDLE_TIMEOUT_MS &&
                consecutiveSilentRetries < MAX_SILENT_RETRIES
            ) {
                consecutiveSilentRetries += 1
                _state.value = VoiceTypingState.Listening(rmsLevel = 0f, partialTranscript = "")
                mainHandler.postDelayed(restartRunnable, SILENT_RETRY_DELAY_MS)
                return
            }
            _state.value = if (msg.isEmpty()) VoiceTypingState.Idle else VoiceTypingState.Error(msg)
        }

        override fun onResults(results: Bundle?) {
            if (isStale()) return
            // If Lekhani Voice already committed completed phrases piece-by-piece via EXTRA_COMMIT_PHRASE,
            // only finalize the remaining trailing partial so earlier sentences are never duplicated.
            val textToCommit = if (committedViaCompanion) {
                lastPartialTranscript
            } else {
                val raw = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                raw.ifEmpty { lastPartialTranscript }
            }
            finalizeSession(textToCommit)
        }

        override fun onPartialResults(partialResults: Bundle?) {
            if (isStale()) return
            val commitPhrase = partialResults?.getString(EXTRA_COMMIT_PHRASE)?.trim().orEmpty()
            if (commitPhrase.isNotEmpty()) {
                lastSpeechActivityMs = System.currentTimeMillis()
                consecutiveSilentRetries = 0
                committedViaCompanion = true
                lastPartialTranscript = ""
                val formatted = formatFinalTranscript(commitPhrase, languageTag)
                if (formatted.isNotEmpty()) {
                    onResult?.invoke(formatted)
                }
                val cur = _state.value
                if (cur is VoiceTypingState.Listening && cur.partialTranscript.isNotEmpty()) {
                    _state.value = cur.copy(partialTranscript = "")
                }
                return
            }
            val partial = (partialResults?.getString(EXTRA_CURRENT_TAIL)
                ?: partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull())
                ?.trim()
                .orEmpty()
            if (partial.isNotEmpty()) {
                lastSpeechActivityMs = System.currentTimeMillis()
                consecutiveSilentRetries = 0
                if (partial == lastPartialTranscript) return
                lastPartialTranscript = partial
                val ctx = contextProvider?.invoke() ?: ""
                val preview = VoiceTextPostProcessor.normalize(
                    raw = partial,
                    languageTag = languageTag,
                    contextBefore = ctx,
                    applySpokenPunctuation = false,
                )
                val cur = _state.value
                when (cur) {
                    is VoiceTypingState.Listening -> if (cur.partialTranscript != preview) {
                        _state.value = cur.copy(partialTranscript = preview)
                    }
                    is VoiceTypingState.Processing -> if (cur.partialTranscript != preview) {
                        _state.value = cur.copy(partialTranscript = preview)
                    }
                    else -> Unit
                }
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    companion object {
        const val COMPLETE_SILENCE_MS = 1500L
        const val POSSIBLY_COMPLETE_SILENCE_MS = 1200L
        const val MIN_SPEECH_LENGTH_MS = 1000L
        const val FINALIZING_WATCHDOG_MS = 2500L
        const val MAX_SESSION_MS = 45_000L
        const val CONTINUOUS_RESTART_DELAY_MS = 180L
        const val SILENT_RETRY_DELAY_MS = 260L
        const val CONTINUOUS_IDLE_TIMEOUT_MS = 40_000L
        const val MAX_SILENT_RETRIES = 8
        const val EXTRA_COMMIT_PHRASE = "com.lekhani.voice.extra.COMMIT_PHRASE"
        const val EXTRA_CURRENT_TAIL = "com.lekhani.voice.extra.CURRENT_TAIL"

        val LEKHANI_VOICE_COMPONENT = ComponentName(
            "com.lekhani.voice",
            "com.lekhani.voice.LekhaniRecognitionService",
        )

        fun isLekhaniVoiceCompanionInstalled(context: Context): Boolean = runCatching {
            val intent = Intent("android.speech.RecognitionService").apply {
                component = LEKHANI_VOICE_COMPONENT
            }
            context.packageManager.resolveService(intent, 0) != null
        }.getOrDefault(false)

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
                    // Delay destroy so OEM speech services complete dispatching the download intent.
                    Handler(Looper.getMainLooper()).postDelayed(
                        { runCatching { sr.destroy() } },
                        1_500L,
                    )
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
