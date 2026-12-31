package com.lekhani.android.ime

import android.content.Context
import android.content.Intent
import java.io.File
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.text.InputType
import android.util.Log
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodSubtype
import com.lekhani.android.R
import android.content.res.Configuration
import android.graphics.drawable.ColorDrawable
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.inputmethod.InlineSuggestionsRequest
import android.view.inputmethod.InlineSuggestionsResponse
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import android.provider.UserDictionary
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.lekhani.android.canvas.KeyboardCanvasView
import com.lekhani.android.data.avro.AvroReverseTransliterator
import com.lekhani.android.data.avro.AvroWordHistory
import com.lekhani.android.data.clipboard.LekhaniClipboardStore
import com.lekhani.android.data.dictionary.LekhaniAssetInstaller
import com.lekhani.android.data.dictionary.LekhaniDictionaryManager
import com.lekhani.android.data.emoji.EmojiData
import com.lekhani.android.data.emoji.EmojiRecentsManager
import com.lekhani.android.data.settings.KeyboardPreferences
import com.lekhani.android.data.smart.SmartAssistant
import com.lekhani.android.feedback.LekhaniFeedbackManager
import com.lekhani.android.ffi.AndroidLekhaniSession
import com.lekhani.android.ffi.LekhaniLayoutType
import com.lekhani.android.ffi.LekhaniException
import com.lekhani.android.model.Key
import com.lekhani.android.model.KeyAction
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Warning
import androidx.compose.ui.graphics.vector.ImageVector
import com.lekhani.android.model.LayoutRegistry
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.lekhani.android.theme.KeyboardTheme
import com.lekhani.android.theme.ThemeRegistry
import com.lekhani.android.ui.LekhaniSettingsActivity
import com.lekhani.android.ui.candidate.CandidateBlacklist
import com.lekhani.android.ui.candidate.CandidateStripState
import com.lekhani.android.ui.candidate.CandidateStripView
import com.lekhani.android.ui.candidate.DeleteGranularity
import com.lekhani.android.ui.candidate.HomophoneAnnotator
import com.lekhani.android.ui.candidate.UndoInfo
import com.lekhani.android.ui.clipboard.ClipboardSheetView
import com.lekhani.android.ui.emoji.EmojiPickerView
import com.lekhani.android.ui.voice.VoiceWaveformOverlay
import com.lekhani.android.voice.AudioStreamingManager
import com.lekhani.android.voice.VoiceTypingState
import com.lekhani.android.model.NumberSymbolsLayout
import com.lekhani.android.ui.editor.TextEditorSheetView
import com.lekhani.android.ui.floating.FloatingHeaderView
import com.lekhani.android.ui.picker.QuickLayoutPickerSheet
import com.lekhani.android.ui.tools.ExtraToolsSheetView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * LekhaniInputMethodService
 * The central Android IME service. Bridges the Kotlin/Android layer with the
 * Rust [AndroidLekhaniSession] engine via UniFFI-generated bindings.
 *
 * Architecture (Three-Tier):
 *   Tier 3 (this class) ──UniFFI──► Tier 2 (lekhani-android Rust crate)
 *                                        │
 *                                   Tier 1 (lekhani-core / lekhani-parser)
 *
 * System constraint compliance:
 *   - directBootAware="true"  — prefs use Device Protected Storage
 *   - Password field policy   — auto-switch to English, freeze learning
 *   - Landscape non-fullscreen — onEvaluateFullscreenMode() → false
 *   - WebView resilience       — pre-edit shadow buffer + cursor guard
 *   - Zero INTERNET permission — no network calls anywhere in this file
 *
 * Threading model:
 *   - [onKey] and [onStartInput] run on the **main thread**.
 *   - All calls into [session] are synchronized internally by the Rust Mutex.
 *   - [serviceScope] (Dispatchers.Default) is used for dictionary indexing
 *     and surrounding-text context refresh (non-blocking background work).
 */
class LekhaniInputMethodService : InputMethodService() {

    // ── UniFFI session ─────────────────────────────────────────────────────────

    /**
     * The Rust-backed IME state machine. Thread-safe via internal Mutex.
     * Initialized lazily so the .so is loaded only when the service starts.
     */
    private val session: AndroidLekhaniSession by lazy { AndroidLekhaniSession() }

    private inline val isEngineReady: Boolean
        get() = assetsReadyLatch.count == 0L

    private fun activeLayoutFast(): LekhaniLayoutType =
        keyboardView?.currentLayoutType
            ?: if (isEngineReady) session.getLayout() else getSavedLayout()

    // ── Coroutine scope ────────────────────────────────────────────────────────

    /**
     * Service-scoped coroutine scope for background work (context refresh,
     * dictionary indexing). Uses SupervisorJob so individual task failures
     * don't cancel the whole scope.
     */
    private val serviceScope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    // ── InputConnection Mediator (Mediator Pattern) ───────────────────────────
    val icDispatcher = InputConnectionDispatcher { currentInputConnection }

    // ── Synthetic Lifecycle for Jetpack Compose views ────────────────────────
    private val imeLifecycleOwner = ImeLifecycleOwner()

    // ── Canvas keyboard view ───────────────────────────────────────────────────

    /** The hardware-canvas keyboard view. Null until [onCreateInputView] is called. */
    private var keyboardView: KeyboardCanvasView? = null

    // ── Candidate strip state ─────────────────────────────────────────────────

    /**
     * Hot [StateFlow] of [CandidateStripState] observed by [CandidateStripView].
     * Updated on every [processKey] / [handleBackspace] / [handleSpace] call.
     * Published on the main thread — no synchronization needed.
     */
    private val _candidateState = MutableStateFlow<CandidateStripState>(CandidateStripState.Empty)
    val candidateState: StateFlow<CandidateStripState> = _candidateState.asStateFlow()
    private val candidateStripController by lazy {
        CandidateStripController(
            scope = serviceScope,
            currentState = { _candidateState.value },
            onEmit = { emitCandidateState(it) },
        )
    }

    /** Routes plain active-typing candidates to the zero-alloc Canvas strip (120 FPS). */
    private var isFastCanvasStripActive: Boolean = false
    private var lastActiveLpsChips: List<com.lekhani.android.ffi.LpsLetterChipItem> = emptyList()

    private fun emitCandidateState(state: CandidateStripState) {
        val canvasStrip = candidateStripCanvasView
        val useFastCanvas = canvasStrip != null &&
            currentMode == InputViewMode.KEYBOARD &&
            !isNumericMode && !isMoreSymbolsMode &&
            state is CandidateStripState.Candidates &&
            state.undoInfo == null &&
            state.items.isNotEmpty()
        if (useFastCanvas) {
            val candState = state as CandidateStripState.Candidates
            isFastCanvasStripActive = true
            lastActiveLpsChips = candState.lpsChips
            // Clear stale Compose state so returning to the toolbar never flashes old candidates
            if (_candidateState.value != CandidateStripState.Empty) {
                _candidateState.value = CandidateStripState.Empty
            }
            canvasStrip!!.setCandidates(candState.items, candState.lpsChips)
            updateCandidatesVisibility()
            return
        }
        lastActiveLpsChips = if (state is CandidateStripState.Candidates) state.lpsChips else emptyList()
        isFastCanvasStripActive = false
        _candidateState.value = state
        updateCandidatesVisibility()
    }

    /** Resolves the active theme, honoring any transient live preview from Theme Studio. */
    private fun resolveActiveTheme(): com.lekhani.android.theme.KeyboardTheme =
        ThemeSyncController.resolveActiveTheme(this, keyboardPrefs)

    /** Dynamic theme StateFlow observed by CandidateStripView and auxiliary sheets. */
    private val _themeFlow by lazy {
        MutableStateFlow(resolveActiveTheme())
    }
    val themeFlow: StateFlow<com.lekhani.android.theme.KeyboardTheme> get() = _themeFlow.asStateFlow()

    /** Dynamic toolbar tools StateFlow observed by CandidateStripView. */
    private val _toolsFlow by lazy {
        MutableStateFlow(keyboardPrefs.getActiveToolbarTools())
    }
    val toolsFlow: StateFlow<List<KeyboardPreferences.ToolbarTool>> get() = _toolsFlow.asStateFlow()

    /** Dynamic input view mode StateFlow observed by CandidateStripView. */
    private val _inputViewModeFlow by lazy {
        MutableStateFlow(InputViewMode.KEYBOARD)
    }
    private val _phoneticClassicFlow = MutableStateFlow(false)
    private val _phoneticModeApplicableFlow = MutableStateFlow(true)
    private var lastUserAutocorrectMtime = 0L
    private var lastPopupThemeId: String? = null
    private var lastPopupThemeBg: Int = 0
    private var lastPopupFormFactor: KeyboardPreferences.FormFactor? = null
    private var lastPopupFloatingTransparent: Boolean = false
    private var popupPrefsDirty: Boolean = true
    private var lastPopupLayout: LekhaniLayoutType? = null
    private var lastAppliedPhoneticMode: com.lekhani.android.ffi.PhoneticEngineMode? = null
    private var lastAppliedAutoLearn: Boolean? = null
    @Volatile
    private var lastLpsChipsCacheKey: String? = null
    @Volatile
    private var lastLpsChipsCacheValue: List<com.lekhani.android.ffi.LpsLetterChipItem> = emptyList()

    private fun syncPhoneticModeState(layout: LekhaniLayoutType) {
        val applicable = layout == LekhaniLayoutType.AVRO || layout == LekhaniLayoutType.LPS_PHONETIC
        val isClassic = applicable && keyboardPrefs.isPhoneticClassicActive(layout)
        _phoneticModeApplicableFlow.value = applicable
        _phoneticClassicFlow.value = isClassic
    }

    /** Persists long-press blacklisted candidates to Device Protected Storage. */
    private val blacklist: CandidateBlacklist by lazy { CandidateBlacklist(this) }

    /** Audio streaming manager for legacy PCM utilities (avoid eager native init). */
    private val audioManagerLazy = lazy { AudioStreamingManager(this, coroutineScope = serviceScope) }
    private val audioManager: AudioStreamingManager by audioManagerLazy

    /** On-device System Voice ASR engine (avoid eager native init until mic is tapped). */
    private val voiceAsrEngineLazy = lazy {
        com.lekhani.android.voice.SystemVoiceAsrEngine(
            context = this,
            languageTag = if (activeLayoutFast() == LekhaniLayoutType.ENGLISH) "en-US" else "bn-BD",
            contextProvider = { cachedSurroundingContext },
            onResult = { finalTranscript ->
                serviceScope.launch(Dispatchers.Main) {
                    commitVoiceTranscript(finalTranscript)
                    updateCandidatesVisibility()
                }
            },
        )
    }
    private val voiceAsrEngine: com.lekhani.android.voice.SystemVoiceAsrEngine by voiceAsrEngineLazy

    /** Optional Google-free Sherpa-ONNX streaming ASR engine (active only in `offlineVoice` flavor when pack is installed). */
    private val sherpaAsrEngineLazy = lazy {
        com.lekhani.android.voice.SherpaOnnxAsrEngine(
            context = this,
            languageTag = if (activeLayoutFast() == LekhaniLayoutType.ENGLISH) "en-US" else "bn-BD",
            isEnglishUi = keyboardPrefs.uiLanguage == "en",
            contextProvider = { cachedSurroundingContext },
            onResult = { finalTranscript ->
                serviceScope.launch(Dispatchers.Main) {
                    commitVoiceTranscript(finalTranscript)
                    updateCandidatesVisibility()
                }
            },
            onEarcon = { cue ->
                when (cue) {
                    com.lekhani.android.voice.VoiceEarcon.START -> feedbackManager.playVoiceStart()
                    com.lekhani.android.voice.VoiceEarcon.STOP -> feedbackManager.playVoiceStop()
                    com.lekhani.android.voice.VoiceEarcon.ERROR -> feedbackManager.playVoiceError()
                }
            },
        )
    }
    private val sherpaAsrEngine: com.lekhani.android.voice.SherpaOnnxAsrEngine by sherpaAsrEngineLazy
    @Volatile private var useSherpaForVoice: Boolean = false
    private val _activeVoiceStateFlow = MutableStateFlow<VoiceTypingState>(VoiceTypingState.Idle)
    private val _activeVoiceRmsFlow = MutableStateFlow(0f)
    private var voiceComposingActive: Boolean = false

    private val _isVoiceOverlayVisibleFlow = MutableStateFlow(false)
    private val _voiceLangBadgeFlow = MutableStateFlow("BN")

    private fun observeVoiceAsrState() {
        serviceScope.launch {
            voiceAsrEngine.state.collect { st ->
                if (!useSherpaForVoice) {
                    handleObservedVoiceState(st)
                }
            }
        }
        serviceScope.launch {
            voiceAsrEngine.rmsLevelFlow.collect { rms ->
                if (!useSherpaForVoice) _activeVoiceRmsFlow.value = rms
            }
        }
        serviceScope.launch {
            sherpaAsrEngine.state.collect { st ->
                if (useSherpaForVoice) {
                    handleObservedVoiceState(st)
                }
            }
        }
        serviceScope.launch {
            sherpaAsrEngine.rmsLevelFlow.collect { rms ->
                if (useSherpaForVoice) _activeVoiceRmsFlow.value = rms
            }
        }
    }

    private suspend fun handleObservedVoiceState(st: VoiceTypingState) {
        _activeVoiceStateFlow.value = st
        val visible = st is VoiceTypingState.Listening ||
            st is VoiceTypingState.Processing ||
            st is VoiceTypingState.Error
        if (st is VoiceTypingState.Listening) {
            withContext(Dispatchers.Main) { updateVoiceComposingPreview(st.partialTranscript) }
        } else if (st is VoiceTypingState.Idle || st is VoiceTypingState.Error) {
            withContext(Dispatchers.Main) { clearVoiceComposingPreview() }
        }
        if (_isVoiceOverlayVisibleFlow.value != visible) {
            _isVoiceOverlayVisibleFlow.value = visible
            withContext(Dispatchers.Main) { updateCandidatesVisibility() }
        }
    }

    private fun updateVoiceComposingPreview(partial: String) {
        // setComposingText does not learn/persist text; keep password fields guarded while allowing search/URL bars.
        if (isCurrentFieldPrivate) return
        val ic = currentInputConnection ?: return
        val cleaned = partial.trim()
        if (cleaned.isEmpty()) {
            clearVoiceComposingPreview()
            return
        }
        val prevChar = cachedSurroundingContext.lastOrNull()
        val needsLeadingSpace = prevChar != null &&
            !prevChar.isWhitespace() &&
            prevChar !in charArrayOf('(', '[', '{', '"', '\'', '“', '‘', '\n', '\r')
        val preview = if (needsLeadingSpace) " $cleaned" else cleaned
        lastComposingMutationTimeMs = android.os.SystemClock.uptimeMillis()
        voiceComposingActive = true
        setComposingTextSafe(ic, preview)
    }

    private fun clearVoiceComposingPreview() {
        if (!voiceComposingActive) return
        voiceComposingActive = false
        val ic = currentInputConnection ?: return
        lastComposingMutationTimeMs = android.os.SystemClock.uptimeMillis()
        ic.setComposingText("", 1)
        ic.finishComposingText()
        preeditShadow = ""
        composingCursorTrusted = false
    }

    // ── Input modes & auxiliary views (Phase 6) ──────────────────────────────

    enum class InputViewMode { KEYBOARD, EMOJI, EMOJI_SEARCH, CLIPBOARD, TEXT_EDITOR, RESIZE, TOOLS_MENU }

    private var currentMode: InputViewMode = InputViewMode.KEYBOARD
    private var emojiSearchQuery: String = ""
    private var emojiSearchCommittedPrefix: String = ""
    private var emojiSearchRawQuery: String = ""
    private var emojiSearchSession: AndroidLekhaniSession? = null
    private var rootInputContainer: ViewGroup? = null
    private var floatingCardContainer: LinearLayout? = null
    private var floatingHeaderComposeView: ComposeView? = null
    private var floatingFooterComposeView: ComposeView? = null
    private var modesContainer: FrameLayout? = null
    private val inlineAutofillController = InlineAutofillController(TAG)
    private var candidateStripComposeView: ComposeView? = null
    private var candidateStripCanvasView: com.lekhani.android.ui.candidate.CandidateStripCanvasView? = null
    private var resizeOverlayComposeView: ComposeView? = null
    private var emojiPickerView: ComposeView? = null
    private var clipboardView: ComposeView? = null
    private var textEditorView: ComposeView? = null
    private var toolsMenuView: ComposeView? = null
    private var quickLayoutPickerComposeView: ComposeView? = null
    private val _showQuickLayoutPickerFlow = MutableStateFlow(false)
    private val _paletteHeightDp = MutableStateFlow(304.dp)
    private val _emojiOpenEpoch = MutableStateFlow(0)
    private val _toolsOpenEpoch = MutableStateFlow(0)
    private var isCurrentFieldPrivate: Boolean = false
    private var isCurrentFieldFormalApp: Boolean = false
    @Volatile
    private var isCurrentFieldLearningFrozen: Boolean = false
    private var consumedBackOnKeyDown: Boolean = false
    private val isEnglishDictLoaded: Boolean
        get() = assetPersistenceCoordinator.isEnglishDictLoaded
    private var previousLayoutBeforePassword: LekhaniLayoutType? = null
    private var layoutPrefListener: android.content.SharedPreferences.OnSharedPreferenceChangeListener? = null
    private var crossWindowBlurListener: java.util.function.Consumer<Boolean>? = null
    private var lastMeasuredKeyboardHeightPx: Int = 0
    private var lastMeasuredStripHeightPx: Int = 0
    private var lastTouchCoordinates: Pair<Float, Float>? = null
    private val assetsReadyLatch = java.util.concurrent.CountDownLatch(1)
    private var lastNavBarLeftInset: Int = 0
    private var lastNavBarRightInset: Int = 0
    private var lastNavBarBottomInset: Int = 0
    private var isThreeButtonNav: Boolean = false
    private var watchedDecorView: View? = null
    private var decorLayoutListener: View.OnLayoutChangeListener? = null

    private val modeController = KeyboardModeController()
    private var isNumericMode: Boolean
        get() = modeController.isNumericMode
        set(value) { modeController.isNumericMode = value }
    private var isMoreSymbolsMode: Boolean
        get() = modeController.isMoreSymbolsMode
        set(value) { modeController.isMoreSymbolsMode = value }
    private var isBengaliDigitsMode: Boolean
        get() = modeController.isBengaliDigitsMode
        set(value) { modeController.isBengaliDigitsMode = value }
    private var isNumericFieldMode: Boolean
        get() = modeController.isNumericFieldMode
        set(value) { modeController.isNumericFieldMode = value }
    private var isPhoneDialpadMode: Boolean
        get() = modeController.isPhoneDialpadMode
        set(value) { modeController.isPhoneDialpadMode = value }
    private var isPinOnlyFieldMode: Boolean
        get() = modeController.isPinOnlyFieldMode
        set(value) { modeController.isPinOnlyFieldMode = value }
    private var isDateTimeFieldMode: Boolean
        get() = modeController.isDateTimeFieldMode
        set(value) { modeController.isDateTimeFieldMode = value }
    private var previousLayoutBeforeNumeric: LekhaniLayoutType?
        get() = modeController.previousLayoutBeforeNumeric
        set(value) { modeController.previousLayoutBeforeNumeric = value }
    private val recentsManager: EmojiRecentsManager by lazy { EmojiRecentsManager(this) }
    private val clipboardStore: LekhaniClipboardStore by lazy { LekhaniClipboardStore.getInstance(this) }
    private val clipboardCoordinator: SmartClipboardCoordinator by lazy {
        SmartClipboardCoordinator(
            context = this,
            clipboardStore = clipboardStore,
            isPrivateFieldProvider = { isCurrentFieldPrivate || isCurrentFieldLearningFrozen },
            onNewClipDetected = { checkAndShowQuickChip() }
        )
    }
    private var isQuickChipDismissed: Boolean
        get() = clipboardCoordinator.isQuickChipDismissed
        set(value) { clipboardCoordinator.isQuickChipDismissed = value }
    private var lastAutoDariCommitTime: Long = 0L

    // ── WebView / Chromium composing shadow buffer ─────────────────────────────

    /**
     * Shadow copy of the last committed preedit text sent to setComposingText().
     * Required for WebView / Chromium resilience: Chromium occasionally drops
     * composing state silently. Before committing, we verify the shadow matches
     * what the InputConnection actually reports and re-set if diverged.
     */
    @Volatile private var preeditShadow: String = ""
    private var lastComposingMutationTimeMs: Long = 0L
    private var lastInputWasHardwareKey: Boolean = false
    private var currentSelStart: Int = -1
    private var currentSelEnd: Int = -1
    private var editorSelectionAnchor: Int = -1
    private val swipeDeleteCoordinator: SwipeDeleteCoordinator by lazy {
        SwipeDeleteCoordinator(
            context = this,
            keyboardPrefs = keyboardPrefs,
            getPreeditShadow = { preeditShadow },
            clearPreeditAndResetSession = {
                session.reset()
                preeditShadow = ""
                composingCursorTrusted = false
                clearCandidates()
            },
            getCurrentSelEnd = { currentSelEnd },
            publishPreviewState = { state ->
                _candidateState.value = state
                isFastCanvasStripActive = false
                updateCandidatesVisibility()
            },
            restoreStateAfterCancel = {
                restoreStateAfterSwipeDeleteCancel()
                updateCandidatesVisibility()
            },
            onKeyFeedback = { keyboardView?.let { feedbackManager.onKeyFeedback(it) } },
            cancelCanvasSwipeDelete = { keyboardView?.cancelSwipeDelete() },
            onWordDeletedWithUndo = { undo ->
                undoController.setUndo(undo)
                _candidateState.value = CandidateStripState.Undo(undo)
                isFastCanvasStripActive = false
                updateCandidatesVisibility()
            },
            onCommitCleanup = { refreshSurroundingContext() },
            isPrivateFieldProvider = { isCurrentFieldPrivate || isCurrentFieldLearningFrozen },
            getCachedContext = { cachedSurroundingContext },
        )
    }

    // Raw keystroke buffer and undo action state
    private val rawInputBuffer = StringBuilder()
    private val avroHistory = AvroWordHistory(maxEntries = 100)
    // Nullable backing field for lazy word-inspection session — allows safe null-check
    // in onFinishInput() without reflection on a private lazy delegate.
    private var _wordInspectionSession: AndroidLekhaniSession? = null
    private val wordInspectionSession: AndroidLekhaniSession
        get() = _wordInspectionSession ?: AndroidLekhaniSession().apply {
            setLayout(LekhaniLayoutType.AVRO)
        }.also { _wordInspectionSession = it }
    private val avroInspectionCoordinator: AvroInspectionCoordinator by lazy {
        AvroInspectionCoordinator(
            wordInspectionSession = wordInspectionSession,
            avroHistory = avroHistory,
            blacklist = blacklist,
            keyboardPrefs = keyboardPrefs,
        )
    }
    private var activeInspectedWord: InspectedWord?
        get() = avroInspectionCoordinator.activeInspectedWord
        set(value) { avroInspectionCoordinator.setInspectedWord(value) }
    private val undoController: UndoController by lazy {
        UndoController(
            scope = serviceScope,
            icDispatcher = icDispatcher,
            session = session,
            candidateState = _candidateState,
            onRollbackBuffers = {
                preeditShadow = ""
                composingCursorTrusted = false
                rawInputBuffer.clear()
            },
            onRefreshContext = { refreshSurroundingContext() },
            tag = TAG,
        )
    }
    private var refreshContextJob: kotlinx.coroutines.Job? = null
    private val refreshContextGen = java.util.concurrent.atomic.AtomicLong(0L)
    private var avroStripJob: kotlinx.coroutines.Job? = null
    private var lastSpaceTapTime: Long = 0L
    private var pendingDoubleSpaceRevert: String? = null
    @Volatile private var lastPredictedContext: String = ""
    private var lastCommitWithTrailingSpaceTime: Long = 0L
    private var lastCommittedWordTime: Long = 0L
    private var composingCursorTrusted: Boolean = false
    private val verbParadigmCache = object : LinkedHashMap<String, Boolean>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Boolean>?): Boolean = size > 256
    }

    /**
     * Set to `true` immediately after a word is committed (space, candidate tap, backspace-undo).
     * Prevents [refreshSurroundingContext] from flashing next-word predictions onto the strip
     * before the user begins typing the next word. Cleared on the first keystroke of a new word.
     */
    @Volatile private var suppressNextWordAfterCommit: Boolean = false

    /**
     * Last cached surrounding text for use in word-count scan during swipe-to-delete.
     * Updated asynchronously by [refreshSurroundingContext] — avoids blocking the main thread
     * with a synchronous `getTextBeforeCursor()` Binder IPC call in [handleSwipeDelete].
     */
    @Volatile private var cachedSurroundingContext: String = ""
    @Volatile private var cachedAfterContext: String = ""

    /**
     * Text immediately preceding the cursor captured at the moment a new composing
     * sequence begins. Used by [ensureCursorInComposingRegion] to distinguish genuine
     * user cursor repositioning from Chromium / WebView implementations that omit
     * the active composing span from getTextBeforeCursor().
     */
    @Volatile private var contextBeforeComposing: String = ""

    // Pre-allocated KeyEvent instances for cursor movement — zero allocation in handleCursorMove
    private val curLeftDown  by lazy { android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_DPAD_LEFT) }
    private val curLeftUp    by lazy { android.view.KeyEvent(android.view.KeyEvent.ACTION_UP,   android.view.KeyEvent.KEYCODE_DPAD_LEFT) }
    private val curRightDown by lazy { android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_DPAD_RIGHT) }
    private val curRightUp   by lazy { android.view.KeyEvent(android.view.KeyEvent.ACTION_UP,   android.view.KeyEvent.KEYCODE_DPAD_RIGHT) }
    private var lastConsumedHardwareKeyCode: Int = KeyEvent.KEYCODE_UNKNOWN

    // ── Preferences (Device Protected Storage) ─────────────────────────────────

    /**
     * Returns a SharedPreferences backed by Device Protected Storage.
     *
     * When directBootAware="true", preferences MUST use DPS
     * so they survive cold-boot before device decryption. Using credential-
     * protected storage here would throw an IllegalStateException on the lock
     * screen.
     */
    private val devicePrefs by lazy {
        com.lekhani.android.data.settings.LekhaniPrefsProvider.getDevicePrefs(this)
    }

    private val keyboardPrefs by lazy {
        KeyboardPreferences.get(this)
    }

    private val feedbackManager by lazy {
        LekhaniFeedbackManager(this)
    }

    // Lifecycle

    override fun onCreate() {
        super.onCreate()
        imeLifecycleOwner.onCreate()
        imeLifecycleOwner.onResume()

        val savedLayout = getSavedLayout()

        // Two-phase cold start (guarded by AGENTS.md):
        //   Phase A: minimum work required for smart typing -> release assetsReadyLatch immediately.
        //   Phase B: heavy/secondary loads (emoji catalog, user learned, autocorrect sanitize,
        //            system dict import, spatial calibration, LM pre-warm) run strictly AFTER typing is live.
        serviceScope.launch(Dispatchers.IO) {
            val t0 = android.os.SystemClock.uptimeMillis()
            try {
                LekhaniAssetInstaller.installAssetsIfNeeded(applicationContext)
                val dictDir = File(LekhaniDictionaryManager.getStorageFilesDir(applicationContext), "dictionaries")
                if (dictDir.exists() && savedLayout != LekhaniLayoutType.ENGLISH) {
                    try {
                        com.lekhani.android.ffi.setDictionaryDirectory(dictDir.absolutePath)
                    } catch (e: Exception) {
                        Log.w(TAG, "Failed to set custom dictionary dir: ${e.message}")
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error installing offline assets: ${e.message}")
            }
            try {
                val saved = getSavedLayout()
                session.setLayout(saved)
                session.setPhoneticMode(
                    if (keyboardPrefs.isPhoneticClassicActive(saved)) {
                        com.lekhani.android.ffi.PhoneticEngineMode.CLASSIC
                    } else {
                        com.lekhani.android.ffi.PhoneticEngineMode.SMART
                    }
                )
                session.setAutoLearnEnabled(keyboardPrefs.autoLearnWordsEnabled && !isCurrentFieldLearningFrozen)
                session.setPrivateField(isCurrentFieldPrivate)
                session.setSmartInitialKarEnabled(keyboardPrefs.isSmartInitialKarActive(saved))
                session.setGeminateDoubleTapEnabled(keyboardPrefs.isGeminateDoubleTapActive(saved))
                val hasantaConjuncts = if (saved == LekhaniLayoutType.NATIONAL) {
                    keyboardPrefs.nationalJuktobornoAssist && keyboardPrefs.isHasantaConjunctsActive(saved)
                } else {
                    keyboardPrefs.isHasantaConjunctsActive(saved)
                }
                session.setHasantaConjunctsEnabled(hasantaConjuncts)
            } catch (e: Exception) {
                Log.e(TAG, "Error configuring initial session state: ${e.message}")
            } finally {
                assetsReadyLatch.countDown()
                val phaseAMs = android.os.SystemClock.uptimeMillis() - t0
                Log.i(TAG, "Cold boot Phase A ready in ${phaseAMs}ms (layout=$savedLayout)")
            }

            // Phase B: deferred background restoration (never delays first keystroke)
            // Kick off engine pre-warm (PhoneticSuggestion + GRU neural) immediately on Default
            // so the first phonetic keystroke never initializes heavy models on the UI thread.
            if (!isCompactRamDevice() && savedLayout != LekhaniLayoutType.ENGLISH) {
                serviceScope.launch(Dispatchers.Default) {
                    runCatching { session.predictNextWords(0u) }
                }
            }
            val tB = android.os.SystemClock.uptimeMillis()
            try {
                ensureEnglishDictionaryLoaded()
                val f = getUserLearnedFile()
                session.setLearnerAutosavePath(f.absolutePath)
                if (f.exists()) {
                    val ok = session.loadUserLearned(f.absolutePath)
                    Log.i(TAG, "User learned dictionary loaded ($ok): ${f.absolutePath}")
                }
                val dictMgr = LekhaniDictionaryManager(session)
                dictMgr.sanitizeUserAutocorrect(this@LekhaniInputMethodService)

                val acFile = getUserAutocorrectFile()
                if (acFile.exists()) {
                    val ok = session.loadUserAutocorrect(acFile.absolutePath)
                    lastUserAutocorrectMtime = acFile.lastModified()
                    Log.i(TAG, "User autocorrect rules loaded ($ok): ${acFile.absolutePath}")
                }
                importSystemUserDictionaryIfNeeded()

                keyboardPrefs.spatialCalibrationJson?.let { json ->
                    if (json.isNotBlank() && json != "{}") {
                        val ok = session.importSpatialCalibration(json)
                        Log.i(TAG, "Spatial touch calibration restored ($ok)")
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error in Phase B background init: ${e.message}")
            } finally {
                val phaseBMs = android.os.SystemClock.uptimeMillis() - tB
                Log.i(TAG, "Cold boot Phase B done in ${phaseBMs}ms")
            }

            // Pre-warm Unicode 16.0 emoji catalog strictly after typing settles
            kotlinx.coroutines.delay(1_500L)
            runCatching { com.lekhani.android.data.emoji.EmojiData.categories.size }
        }

        // Apply layout visibility without blocking main thread on Rust engine construction
        updateCandidatesVisibility()
        Log.i(TAG, "Lekhani IME created; layout = $savedLayout")

        // Attach smart clipboard coordinator for primary clip sync
        clipboardCoordinator.attach()

        // Listen for layout changes from Settings (e.g. LayoutFlowScreen card tap, Chin slider)
        val prefListener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { sp, key ->
            popupPrefsDirty = true
            when {
                key == PREF_LAYOUT -> {
                    if (assetsReadyLatch.count == 0L) {
                        val newName = sp.getString(key, null)
                        val newLayout = newName?.let { runCatching { LekhaniLayoutType.valueOf(it) }.getOrNull() }
                        if (newLayout != null && session.getLayout() != newLayout) {
                            switchLayout(newLayout)
                        }
                    }
                }
                key == KeyboardPreferences.KEY_HAPTIC_ENABLED ||
                key == KeyboardPreferences.KEY_HAPTIC_DURATION_MS ||
                key == KeyboardPreferences.KEY_SOUND_ENABLED ||
                key == KeyboardPreferences.KEY_SOUND_PACK ||
                key == KeyboardPreferences.KEY_SOUND_VOLUME -> {
                    feedbackManager.updateCache()
                }
                key == KeyboardPreferences.KEY_BOTTOM_CHIN ||
                key == KeyboardPreferences.KEY_HEIGHT_SCALE ||
                key == KeyboardPreferences.KEY_HEIGHT_SCALE_LANDSCAPE ||
                key == KeyboardPreferences.KEY_FONT_SCALE ||
                key == KeyboardPreferences.KEY_MARGIN_H ||
                key == KeyboardPreferences.KEY_MARGIN_V ||
                key == KeyboardPreferences.KEY_SHOW_KEY_BORDERS ||
                key == KeyboardPreferences.KEY_SHOW_DEDICATED_NUMBER_ROW ||
                key == KeyboardPreferences.KEY_SHOW_KEY_PREVIEWS ||
                key == KeyboardPreferences.KEY_SHOW_KEY_HINTS ||
                key == KeyboardPreferences.KEY_SHOW_BILATERAL_AURA ||
                key == KeyboardPreferences.KEY_GLIDE_TYPING_ENABLED ||
                key == KeyboardPreferences.KEY_SWIPE_TO_DELETE ||
                key == KeyboardPreferences.KEY_SWIPE_UP_FLICK ||
                key == KeyboardPreferences.KEY_LONG_PRESS_DELAY ||
                key == KeyboardPreferences.KEY_SPACEBAR_SWIPE_MODE ||
                key == KeyboardPreferences.KEY_SPACEBAR_HOLD_ACTION ||
                key == KeyboardPreferences.KEY_SHOW_LAYOUT_NAME_ON_SPACEBAR ||
                key == KeyboardPreferences.KEY_LONG_PRESS_CLIPBOARD_SHORTCUTS ||
                key == KeyboardPreferences.KEY_MOTION_MODE ||
                key == KeyboardPreferences.KEY_LIQUID_MOTION_MODE -> {
                    keyboardView?.applyPreferences(keyboardPrefs, feedbackManager)
                    keyboardView?.requestLayout()
                    rootInputContainer?.requestLayout()
                }
                key == KeyboardPreferences.KEY_PROBHAT_HASANTA_CONJUNCTS ||
                key == KeyboardPreferences.KEY_PROBHAT_SMART_INITIAL_KAR ||
                key == KeyboardPreferences.KEY_PROBHAT_GEMINATE_DOUBLE_TAP ||
                key == KeyboardPreferences.KEY_SMART_INITIAL_KAR ||
                key == KeyboardPreferences.KEY_HASANTA_CONJUNCTS ||
                key == KeyboardPreferences.KEY_GEMINATE_DOUBLE_TAP ||
                key == KeyboardPreferences.KEY_HASANTA_HAPTIC ||
                key == KeyboardPreferences.KEY_PURE_AVRO_MODE ||
                key == KeyboardPreferences.KEY_LPS_SMART_AUTOCORRECT ||
                (key != null && key.startsWith("override_")) -> {
                    if (assetsReadyLatch.count == 0L) {
                        applyLayoutSpecificPreferences(session.getLayout())
                    }
                }
                key == KeyboardPreferences.KEY_SPATIAL_CALIBRATION -> {
                    if (assetsReadyLatch.count == 0L) {
                        val json = keyboardPrefs.spatialCalibrationJson
                        if (json.isNullOrBlank()) {
                            runCatching { session.importSpatialCalibration("{}") }
                        }
                    }
                }
                ThemeSyncController.isThemePreferenceKey(key) -> {
                    val activeTheme = resolveActiveTheme()
                    val isFloating = keyboardPrefs.formFactor == KeyboardPreferences.FormFactor.FLOATING
                    val stripBg = when {
                        isFloating -> android.graphics.Color.TRANSPARENT
                        activeTheme.hasGradient() -> activeTheme.bgGradStart
                        else -> activeTheme.backgroundColor
                    }
                    _themeFlow.value = activeTheme
                    candidateStripComposeView?.setBackgroundColor(stripBg)
                    candidateStripCanvasView?.applyTheme(activeTheme, transparentBackground = isFloating)
                    keyboardView?.setChromaTapEffect(keyboardPrefs.chromaTapEffect)
                    keyboardView?.applyTheme(activeTheme)
                    keyboardView?.loadWallpaper(
                        keyboardPrefs.customWallpaperUri,
                        keyboardPrefs.wallpaperOpacity,
                        keyboardPrefs.wallpaperDim,
                    )
                    applyFloatingCardLayout(keyboardPrefs.formFactor)
                    applySheetBottomInset(emojiPickerView)
                    applySheetBottomInset(clipboardView)
                    applySheetBottomInset(textEditorView)
                    applySheetBottomInset(toolsMenuView)
                    applySheetBottomInset(quickLayoutPickerComposeView)
                }
            }
        }
        layoutPrefListener = prefListener
        devicePrefs.registerOnSharedPreferenceChangeListener(prefListener)
    }

    /**
     * Synchronizes the system primary clipboard into Lekhani's local store.
     * Guaranteed to work in Android 10+ where background listeners may be restricted.
     */
    private fun syncSystemClipboard() {
        clipboardCoordinator.syncSystemClipboard(isCurrentFieldPrivate || isCurrentFieldLearningFrozen)
    }

    private fun checkAndShowQuickChip() {
        val quickChip = clipboardCoordinator.resolveQuickChip(
            isPrivateField = isCurrentFieldPrivate || isCurrentFieldLearningFrozen,
            isComposing = (isEngineReady && session.isComposing()) || preeditShadow.isNotEmpty(),
            isEnglish = activeLayoutFast() == LekhaniLayoutType.ENGLISH,
        )
        if (quickChip != null) {
            _candidateState.value = quickChip
            updateCandidatesVisibility()
        }
    }

    override fun onDestroy() {
        clipboardCoordinator.detach()
        layoutPrefListener?.let { listener ->
            devicePrefs.unregisterOnSharedPreferenceChangeListener(listener)
            layoutPrefListener = null
        }
        unregisterCrossWindowBlurListener()
        // Launch persist and spatial export on a separate IO scope so teardown
        // never blocks the main thread on disk I/O or the Rust session mutex.
        val file = getUserLearnedFile()
        CoroutineScope(Dispatchers.IO).launch {
            persistUserLearnedInternal(file)
            try {
                val spatialJson = session.exportSpatialCalibration()
                if (spatialJson.isNotBlank() && spatialJson != "{}") {
                    keyboardPrefs.spatialCalibrationJson = spatialJson
                }
            } catch (_: Exception) {}
        }
        imeLifecycleOwner.onDestroy()
        if (voiceAsrEngineLazy.isInitialized()) voiceAsrEngine.release()
        if (sherpaAsrEngineLazy.isInitialized()) sherpaAsrEngine.release()
        if (audioManagerLazy.isInitialized()) audioManager.release()
        feedbackManager.release()
        clipboardView = null
        emojiPickerView = null
        textEditorView = null
        toolsMenuView = null
        quickLayoutPickerComposeView = null
        resizeOverlayComposeView = null
        modesContainer = null
        keyboardView = null
        inlineAutofillController.release()
        candidateStripController.cancelPending()
        isFastCanvasStripActive = false
        candidateStripComposeView = null
        candidateStripCanvasView = null
        floatingCardContainer = null
        floatingHeaderComposeView = null
        floatingFooterComposeView = null
        detachDecorLayoutListener()
        rootInputContainer = null
        serviceScope.cancel()
        try {
            _wordInspectionSession?.destroy()
            _wordInspectionSession = null
        } catch (_: Exception) {}
        super.onDestroy()
    }

    // Input session lifecycle  (called on every editor focus/blur)

    override fun onStartInput(info: EditorInfo, restarting: Boolean) {
        super.onStartInput(info, restarting)
        candidateStripController.cancelPending()
        isFastCanvasStripActive = false
        clearUndo()
        rawInputBuffer.clear()
        if (isEngineReady) {
            session.reset()
        }
        preeditShadow = ""
        contextBeforeComposing = ""
        cachedSurroundingContext = ""
        cachedAfterContext = ""
        composingCursorTrusted = false
        currentSelStart = -1
        currentSelEnd = -1
        lastComposingMutationTimeMs = 0L
        lastCommitWithTrailingSpaceTime = 0L
        lastCommittedWordTime = 0L
        swipeDeleteCoordinator.reset()
        editorSelectionAnchor = -1
        suppressNextWordAfterCommit = false
        clearInlineAutofillSuggestions()
        setInputViewMode(InputViewMode.KEYBOARD)
        applyInputTypePolicy(info)
        updateEnterActionAndFieldType(info)
        refreshSurroundingContext()
    }

    override fun onFinishInput() {
        avroStripJob?.cancel()
        avroStripJob = null
        refreshContextJob?.cancel()
        refreshContextJob = null
        candidateStripController.cancelPending()
        clearUndo()
        rawInputBuffer.clear()
        if (audioManagerLazy.isInitialized()) audioManager.cancelStreaming()
        if (isEngineReady) {
            session.reset()
        }
        // Fix #3: Reset the word-inspection session so stale composing state from
        // the previous editor field (e.g. tapping into a committed word to inspect it)
        // never bleeds into the next editor focus. Use nullable backing field to avoid
        // unnecessary initialisation of the session if it was never used.
        _wordInspectionSession?.reset()
        activeInspectedWord = null
        preeditShadow = ""
        contextBeforeComposing = ""
        cachedSurroundingContext = ""
        cachedAfterContext = ""
        composingCursorTrusted = false
        currentSelStart = -1
        currentSelEnd = -1
        lastComposingMutationTimeMs = 0L
        lastCommitWithTrailingSpaceTime = 0L
        lastCommittedWordTime = 0L
        swipeDeleteCoordinator.reset()
        previousLayoutBeforeNumeric = null
        previousLayoutBeforePassword = null
        avroHistory.clear()
        clearCandidates()
        clearInlineAutofillSuggestions()
        persistUserLearnedAsync()
        super.onFinishInput()
    }

    override fun onStartInputView(info: EditorInfo, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        registerCrossWindowBlurListener()
        keyboardView?.updateTextLength(info.initialSelEnd.coerceAtLeast(0))
        val engineReady = assetsReadyLatch.count == 0L
        // Defer clipboard Binder IPC and expiry pruning off the main thread after frame 1
        // so opening the keyboard never stalls on ClipboardManager or JSON serialization.
        (window?.window?.decorView ?: rootInputContainer)?.post {
            serviceScope.launch(Dispatchers.IO) {
                syncSystemClipboard()
                clipboardStore.retentionMinutes = keyboardPrefs.clipboardRetentionMinutes
                clipboardStore.pruneExpiredClips()
            }
        }
        serviceScope.launch(Dispatchers.IO) {
            ensureEnglishDictionaryLoaded()
            if (assetsReadyLatch.count == 0L) {
                val acFile = getUserAutocorrectFile()
                val exists = acFile.exists()
                if (exists || lastUserAutocorrectMtime != 0L) {
                    val curMtime = if (exists) acFile.lastModified() else 0L
                    if (curMtime != lastUserAutocorrectMtime) {
                        lastUserAutocorrectMtime = curMtime
                        try {
                            session.clearAutocorrectRules()
                            if (exists) {
                                session.loadUserAutocorrect(acFile.absolutePath)
                            }
                        } catch (_: Exception) {}
                    }
                }
            }
        }
        currentSelStart = -1
        currentSelEnd = -1
        // Re-apply policy in case the editor info changed after the view appeared,
        // but avoid disruptive layout switches if this is an in-flight restart while typing.
        if (!engineReady || !restarting || (!session.isComposing() && rawInputBuffer.isEmpty())) {
            applyInputTypePolicy(info)
        }
        updateEnterActionAndFieldType(info)
        val activeTheme = resolveActiveTheme()
        val themeChanged = (_themeFlow.value != activeTheme) ||
            (lastPopupThemeId != activeTheme.id) ||
            (lastPopupThemeBg != activeTheme.backgroundColor)
        if (_themeFlow.value != activeTheme) {
            _themeFlow.value = activeTheme
        }
        keyboardView?.setChromaTapEffect(keyboardPrefs.chromaTapEffect)
        keyboardView?.setGboardKarsActive(false)
        val curLayout = if (engineReady) {
            val l = session.getLayout()
            val desiredMode = if (keyboardPrefs.isPhoneticClassicActive(l)) {
                com.lekhani.android.ffi.PhoneticEngineMode.CLASSIC
            } else {
                com.lekhani.android.ffi.PhoneticEngineMode.SMART
            }
            if (lastAppliedPhoneticMode != desiredMode) {
                session.setPhoneticMode(desiredMode)
                lastAppliedPhoneticMode = desiredMode
            }
            syncPhoneticModeState(l)
            l
        } else {
            getSavedLayout()
        }
        val layoutChanged = (lastPopupLayout != curLayout)
        if (!isNumericMode && !isNumericFieldMode && !isPhoneDialpadMode && !isPinOnlyFieldMode && !isDateTimeFieldMode) {
            if (keyboardView?.currentLayoutType != curLayout) {
                keyboardView?.setLayout(LayoutRegistry.get(curLayout), curLayout, shifted = false)
            }
        }
        val curFormFactor = keyboardPrefs.formFactor
        val isFloating = (curFormFactor == KeyboardPreferences.FormFactor.FLOATING)
        val formFactorChanged = (lastPopupFormFactor != curFormFactor)
        if (popupPrefsDirty || layoutChanged || themeChanged || formFactorChanged) {
            syncEnabledLayoutCarousel()
            applyLayoutSpecificPreferences(curLayout)
            feedbackManager.updateCache()
            keyboardView?.applyPreferences(keyboardPrefs, feedbackManager)
            lastPopupLayout = curLayout
            popupPrefsDirty = false
        }
        if (formFactorChanged) {
            applyFloatingCardLayout(curFormFactor)
            rootInputContainer?.post {
                updateParentLayoutHierarchy(isFloating)
            }
            lastPopupFormFactor = curFormFactor
        }
        if (themeChanged || formFactorChanged || lastPopupFloatingTransparent != isFloating) {
            val stripBg = InlineAutofillController.resolveBackgroundColor(
                isFloating = isFloating,
                themeBackgroundColor = activeTheme.backgroundColor,
            )
            inlineAutofillController.setBackgroundColor(stripBg)
            candidateStripComposeView?.setBackgroundColor(stripBg)
            candidateStripCanvasView?.applyTheme(
                activeTheme,
                transparentBackground = isFloating,
            )
            updateWindowSystemBars(theme = activeTheme)
            lastPopupThemeId = activeTheme.id
            lastPopupThemeBg = activeTheme.backgroundColor
            lastPopupFloatingTransparent = isFloating
        }
        syncNavBarInsets()
        if (engineReady) {
            val desiredAutoLearn = keyboardPrefs.autoLearnWordsEnabled && !isCurrentFieldLearningFrozen
            if (lastAppliedAutoLearn != desiredAutoLearn) {
                session.setAutoLearnEnabled(desiredAutoLearn)
                lastAppliedAutoLearn = desiredAutoLearn
            }
        }
        updateCandidatesVisibility()
        checkAndShowQuickChip()
        updateAutoCaps()
    }

    override fun onWindowHidden() {
        super.onWindowHidden()
        // 1. Immediately terminate hardware microphone recording and speech streams.
        // Leaving an active AudioRecord stream while the IME window is hidden causes
        // Android 11+ background privacy monitors and OEM battery keepers to kill the process.
        if (voiceAsrEngineLazy.isInitialized()) voiceAsrEngine.cancel()
        if (audioManagerLazy.isInitialized()) audioManager.cancelStreaming()

        // 2. Flush learned vocabulary/stats to DPS so Settings (:settings) sees fresh data.
        persistUserLearnedAsync()

        // 3. Immediately halt in-flight canvas ripples/trails/glows and drop transient sessions.
        keyboardView?.clearTransientEffects()
        destroyEmojiSearchSession()
        clearInlineAutofillSuggestions()
        _candidateState.value = CandidateStripState.Empty
        if (isCompactRamDevice()) {
            runCatching { com.lekhani.android.ffi.trimNativeCaches() }
        }
    }

    private var cachedIsCompactRamDevice: Boolean? = null

    /**
     * Returns true for Android Go (`isLowRamDevice`) and budget 3–4 GB devices whose
     * tight memory causes backgrounded IME heaps to get pushed into zRAM swap.
     */
    private fun isCompactRamDevice(): Boolean {
        cachedIsCompactRamDevice?.let { return it }
        val result = runCatching {
            val am = getSystemService(android.app.ActivityManager::class.java) ?: return@runCatching false
            if (am.isLowRamDevice) return@runCatching true
            val memInfo = android.app.ActivityManager.MemoryInfo()
            am.getMemoryInfo(memInfo)
            memInfo.totalMem in 1L..4_800_000_000L
        }.getOrDefault(false)
        cachedIsCompactRamDevice = result
        return result
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            // High memory pressure and IME is backgrounded.
            // Drop heavy transient objects and let the runtime reclaim memory naturally.
            if (voiceAsrEngineLazy.isInitialized()) voiceAsrEngine.cancel()
            if (audioManagerLazy.isInitialized()) audioManager.cancelStreaming()
            destroyEmojiSearchSession()
            _candidateState.value = CandidateStripState.Empty
            runCatching { com.lekhani.android.ffi.trimNativeCaches() }
        }
    }

    override fun onCurrentInputMethodSubtypeChanged(newSubtype: InputMethodSubtype?) {
        super.onCurrentInputMethodSubtypeChanged(newSubtype)
        if (newSubtype == null || isCurrentFieldPrivate || isNumericFieldMode || isPhoneDialpadMode || isPinOnlyFieldMode || isDateTimeFieldMode) return
        val targetLayout = when (newSubtype.nameResId) {
            R.string.subtype_bilingual -> null
            R.string.subtype_bengali -> {
                val cur = session.getLayout()
                if (cur == LekhaniLayoutType.ENGLISH) {
                    getEnabledLayouts().firstOrNull { it != LekhaniLayoutType.ENGLISH } ?: LekhaniLayoutType.PROBAHO
                } else {
                    null
                }
            }
            R.string.subtype_lps_phonetic -> LekhaniLayoutType.LPS_PHONETIC
            R.string.subtype_probaho -> LekhaniLayoutType.PROBAHO
            R.string.subtype_avro -> LekhaniLayoutType.AVRO
            R.string.subtype_national -> LekhaniLayoutType.NATIONAL
            R.string.subtype_probhat -> LekhaniLayoutType.PROBHAT
            R.string.subtype_gboard -> LekhaniLayoutType.GBOARD
            R.string.subtype_english -> LekhaniLayoutType.ENGLISH
            else -> null
        } ?: return
        if (session.getLayout() != targetLayout) {
            switchLayoutInternal(targetLayout, persist = true, resetClassicVariant = true)
        }
    }

    override fun onUpdateSelection(
        oldSelStart: Int,
        oldSelEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        currentSelStart = newSelStart
        currentSelEnd = newSelEnd
        keyboardView?.updateTextLength(if (newSelEnd >= 0) newSelEnd else -1)
        if (newSelStart == 0 && newSelEnd == 0) {
            cachedSurroundingContext = ""
        }

        // Check if user manually repositioned the cursor or changed selection
        if (session.isComposing() || preeditShadow.isNotEmpty()) {
            val hasComposingSpan = candidatesStart >= 0 && candidatesEnd >= 0
            val cursorOutsideSpan = hasComposingSpan && (newSelStart < candidatesStart || newSelEnd > candidatesEnd)
            val cursorMovedInsideSpan = hasComposingSpan && (newSelStart != candidatesEnd || newSelEnd != candidatesEnd)
            val hasSelectionRange = newSelStart != newSelEnd && newSelStart >= 0 && newSelEnd >= 0
            // In web views or apps that report candidatesStart = -1, allow natural forward cursor progression;
            // only treat as tap-away if the cursor jumped backwards or far beyond the preedit length.
            val cursorMovedWithoutSpan = !hasComposingSpan && (newSelStart < oldSelStart || newSelStart > oldSelStart + preeditShadow.length + 1)

            if (cursorOutsideSpan || cursorMovedInsideSpan || hasSelectionRange || cursorMovedWithoutSpan) {
                val withinFastTypingIpcWindow =
                    (android.os.SystemClock.uptimeMillis() - lastComposingMutationTimeMs) < 180L
                val isFieldCleared =
                    !hasComposingSpan && newSelStart == 0 && newSelEnd == 0 && oldSelStart > 0
                if (withinFastTypingIpcWindow && !hasSelectionRange && !isFieldCleared) {
                    // Ignore stale/in-flight onUpdateSelection callbacks from rapid keystrokes
                    return
                }
                if (!hasComposingSpan) {
                    composingCursorTrusted = false
                }
                composingCursorTrusted = false
                // User manually tapped away from the composing region or highlighted text.
                // Finalize active composing text so it stays in place as committed text.
                currentInputConnection?.finishComposingText()
                session.reset()
                preeditShadow = ""
                contextBeforeComposing = ""
                rawInputBuffer.clear()
                activeInspectedWord = null
                clearUndo()
                refreshSurroundingContext()
                val isPhoneticInspectable = !isFieldCleared &&
                    (session.getLayout() == LekhaniLayoutType.AVRO || session.getLayout() == LekhaniLayoutType.LPS_PHONETIC) &&
                    !isCurrentFieldPrivate
                if (!isPhoneticInspectable) {
                    clearCandidates()
                } else {
                    currentInputConnection?.let { updateAvroStripForWordAtCursor(it) }
                }
            }
        } else if (newSelStart == newSelEnd && newSelStart >= 0) {
            // User tapped somewhere in text to reposition the cursor while idle.
            // Respect the user's intended cursor position without hijacking or resetting it.
            // Clear the post-commit suppression so word inspection (e.g. "Sonar" preview)
            // shows correctly when the user taps back into a committed word.
            suppressNextWordAfterCommit = false
            refreshSurroundingContext()
            updateAutoCaps()
            currentInputConnection?.let { updateAvroStripForWordAtCursor(it) }
        }

        // Contextual Text Selection Toolbar shown whenever text is highlighted
        val hasSelection = (newSelStart != newSelEnd && newSelStart >= 0 && newSelEnd >= 0)
        if (hasSelection) {
            // Guard: Do not clobber active SwipeDeletePreview
            if (_candidateState.value is CandidateStripState.SwipeDeletePreview) {
                return
            }
            // If user highlights text, dismiss any pending Undo chip
            if (_candidateState.value is CandidateStripState.Undo) {
                clearUndo()
            }
            val ic = currentInputConnection
            _candidateState.value = CandidateStripState.Selection(
                onCut = {
                    ic?.performContextMenuAction(android.R.id.cut)
                    _candidateState.value = CandidateStripState.Empty
                    updateCandidatesVisibility()
                    refreshSurroundingContext()
                },
                onCopy = {
                    ic?.performContextMenuAction(android.R.id.copy)
                    // Standard UX: collapse selection to deselect and return to normal candidate bar
                    val collapsePos = maxOf(newSelStart, newSelEnd)
                    if (collapsePos >= 0) {
                        ic?.setSelection(collapsePos, collapsePos)
                    }
                    _candidateState.value = CandidateStripState.Empty
                    updateCandidatesVisibility()
                    refreshSurroundingContext()
                },
                onPaste = {
                    ic?.performContextMenuAction(android.R.id.paste)
                    _candidateState.value = CandidateStripState.Empty
                    updateCandidatesVisibility()
                    refreshSurroundingContext()
                },
                onSelectAll = {
                    if (ic?.performContextMenuAction(android.R.id.selectAll) != true) {
                        sendEditorKeyWithMeta(KeyEvent.KEYCODE_A, KeyEvent.META_CTRL_ON)
                    }
                },
                onDelete = {
                    ic?.commitText("", 0)
                    _candidateState.value = CandidateStripState.Empty
                    updateCandidatesVisibility()
                    refreshSurroundingContext()
                },
                onDeselect = {
                    val collapsePos = maxOf(newSelStart, newSelEnd)
                    if (collapsePos >= 0) {
                        ic?.setSelection(collapsePos, collapsePos)
                    }
                    _candidateState.value = CandidateStripState.Empty
                    updateCandidatesVisibility()
                    refreshSurroundingContext()
                }
            )
            isFastCanvasStripActive = false
            updateCandidatesVisibility()
        } else if (_candidateState.value is CandidateStripState.Selection) {
            _candidateState.value = CandidateStripState.Empty
            updateCandidatesVisibility()
            refreshSurroundingContext()
        }
    }

    // UI — keyboard view (stub; KeyboardCanvasView implemented in Phase 3)

    override fun onConfigureWindow(win: Window, isFullscreen: Boolean, isCandidatesOnly: Boolean) {
        super.onConfigureWindow(win, isFullscreen, isCandidatesOnly)
        WindowCompat.setDecorFitsSystemWindows(win, false)
        attachLifecycleOwner(win.decorView)
        attachDecorLayoutListener(win.decorView)
        if (keyboardPrefs.formFactor == KeyboardPreferences.FormFactor.FLOATING) {
            win.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            win.setGravity(Gravity.TOP or Gravity.START)
            win.setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
        } else {
            win.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            win.setGravity(Gravity.BOTTOM)
            win.setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
        }
        val activeTheme = resolveActiveTheme()
        updateWindowSystemBars(win, activeTheme)
        rootInputContainer?.post {
            updateParentLayoutHierarchy(keyboardPrefs.formFactor == KeyboardPreferences.FormFactor.FLOATING)
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (isEngineReady) {
            val curLayout = session.getLayout()
            val curClassic = keyboardPrefs.isPhoneticClassicActive(curLayout)
            session.setPhoneticMode(
                if (curClassic) com.lekhani.android.ffi.PhoneticEngineMode.CLASSIC
                else com.lekhani.android.ffi.PhoneticEngineMode.SMART
            )
            syncPhoneticModeState(curLayout)
        }
        val activeTheme = resolveActiveTheme()
        _themeFlow.value = activeTheme
        keyboardView?.setChromaTapEffect(keyboardPrefs.chromaTapEffect)
        keyboardView?.applyTheme(activeTheme)
        val isFloating = keyboardPrefs.formFactor == KeyboardPreferences.FormFactor.FLOATING
        rootInputContainer?.setBackgroundColor(android.graphics.Color.TRANSPARENT)
        val stripBg = InlineAutofillController.resolveBackgroundColor(isFloating, activeTheme.backgroundColor)
        inlineAutofillController.setBackgroundColor(stripBg)
        candidateStripComposeView?.setBackgroundColor(stripBg)
        candidateStripCanvasView?.applyTheme(activeTheme, transparentBackground = isFloating)
        updateWindowSystemBars(theme = activeTheme)
        if (isFloating) {
            applyFloatingCardLayout(keyboardPrefs.formFactor)
        } else {
            syncNavBarInsets()
            keyboardView?.requestLayout()
        }
    }

    private fun attachLifecycleOwner(view: View) {
        view.setViewTreeLifecycleOwner(imeLifecycleOwner)
        view.setViewTreeViewModelStoreOwner(imeLifecycleOwner)
        view.setViewTreeSavedStateRegistryOwner(imeLifecycleOwner)
    }

    override fun onCreateInputView(): View {
        clipboardView = null
        emojiPickerView = null
        textEditorView = null
        toolsMenuView = null
        quickLayoutPickerComposeView = null
        resizeOverlayComposeView = null
        val activeTheme = resolveActiveTheme()

        val rootLayout = object : FrameLayout(this) {
            override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
                if (keyboardPrefs.formFactor == KeyboardPreferences.FormFactor.FLOATING) {
                    val dm = resources.displayMetrics
                    val fullWSpec = MeasureSpec.makeMeasureSpec(dm.widthPixels, MeasureSpec.EXACTLY)
                    val fullHSpec = MeasureSpec.makeMeasureSpec(dm.heightPixels, MeasureSpec.EXACTLY)
                    super.onMeasure(fullWSpec, fullHSpec)
                    setMeasuredDimension(dm.widthPixels, dm.heightPixels)
                } else {
                    super.onMeasure(widthMeasureSpec, heightMeasureSpec)
                }
            }
        }.apply {
            clipChildren = false
            clipToPadding = false
            attachLifecycleOwner(this)
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                if (keyboardPrefs.formFactor == KeyboardPreferences.FormFactor.FLOATING) {
                    FrameLayout.LayoutParams.MATCH_PARENT
                } else {
                    FrameLayout.LayoutParams.WRAP_CONTENT
                }
            )
        }
        rootLayout.setBackgroundColor(android.graphics.Color.TRANSPARENT)
        rootInputContainer = rootLayout
        ViewCompat.setOnApplyWindowInsetsListener(rootLayout) { _, insets ->
            updateNavBarInsets(insets)
            WindowInsetsCompat.CONSUMED
        }
        window?.window?.decorView?.let { attachDecorLayoutListener(it) }
        syncNavBarInsets()

        val cardLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            clipChildren = false
            clipToPadding = false
            attachLifecycleOwner(this)
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
        }
        cardLayout.addOnLayoutChangeListener { _, _, top, _, bottom, _, oldTop, _, oldBottom ->
            if (keyboardPrefs.formFactor == KeyboardPreferences.FormFactor.FLOATING) {
                val displayHeight = resources.displayMetrics.heightPixels
                val density = resources.displayMetrics.density
                val floatingH = cardLayout.height
                if (floatingH > 0) {
                    val minY = 48f * density
                    val maxY = (displayHeight - floatingH - 24f * density).coerceAtLeast(minY)
                    if (cardLayout.translationY > maxY) {
                        cardLayout.translationY = maxY
                    }
                }
                requestInsetsRecalculation()
            } else if (top != oldTop || bottom != oldBottom) {
                requestInsetsRecalculation()
            }
        }
        floatingCardContainer = cardLayout
        rootLayout.addView(cardLayout)

        if (keyboardPrefs.formFactor == KeyboardPreferences.FormFactor.FLOATING) {
            ensureFloatingHeader(cardLayout)
        }

        inlineAutofillController.createAndAttach(
            context = this,
            parent = cardLayout,
            backgroundColor = InlineAutofillController.resolveBackgroundColor(
                isFloating = keyboardPrefs.formFactor == KeyboardPreferences.FormFactor.FLOATING,
                themeBackgroundColor = activeTheme.backgroundColor,
            ),
        )

        val candidateStrip = ComposeView(this).apply {
            attachLifecycleOwner(this)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            minimumHeight = if (lastMeasuredStripHeightPx > 0) {
                lastMeasuredStripHeightPx
            } else {
                (44 * resources.displayMetrics.density).toInt()
            }
            setContent {
                val currentTheme by _themeFlow.collectAsState()
                val currentTools by _toolsFlow.collectAsState()
                val currentMode by _inputViewModeFlow.collectAsState()
                val isPhoneticClassic by _phoneticClassicFlow.collectAsState()
                val isPhoneticApplicable by _phoneticModeApplicableFlow.collectAsState()
                val isVoiceOverlayVisible by _isVoiceOverlayVisibleFlow.collectAsState()
                val voiceLangBadge by _voiceLangBadgeFlow.collectAsState()
                Box {
                    if (!isVoiceOverlayVisible) {
                    CandidateStripView(
                        stateFlow = candidateState,
                        onCandidateClick = { text ->
                            candidateStripComposeView?.let { feedbackManager.onKeyFeedback(it) }
                            onCandidateSelected(text)
                        },
                        onLpsChipClick = { charIndex, replacement ->
                            candidateStripComposeView?.let { feedbackManager.onKeyFeedback(it) }
                            onLpsChipSelected(charIndex, replacement)
                        },
                        onBlacklist = { text ->
                            blacklist.add(text)
                            try {
                                session.deleteUserWord(text)
                                persistUserLearnedAsync()
                                val msg = if (keyboardPrefs.uiLanguage == "en") "Removed from suggestions" else "পরামর্শটি মুছে ফেলা হয়েছে"
                                android.widget.Toast.makeText(this@LekhaniInputMethodService, msg, android.widget.Toast.LENGTH_SHORT).show()
                            } catch (e: Exception) {
                                Log.e(TAG, "Failed to delete user word: ${e.message}")
                            }
                            // Re-publish current candidates with the blacklisted word removed
                            val current = _candidateState.value
                            if (current is CandidateStripState.Candidates) {
                                val filtered = current.items.filter { it.text != text }
                                _candidateState.value = if (filtered.isEmpty())
                                    CandidateStripState.Empty
                                else
                                    CandidateStripState.Candidates(filtered, undoInfo = current.undoInfo)
                            }
                        },
                        onGetVerbParadigm = { verb ->
                            try {
                                session.getVerbHonorificParadigm(verb)
                            } catch (_: Exception) {
                                emptyList()
                            }
                        },
                        theme = currentTheme,
                        activeTools = currentTools,
                        isEnglish = (keyboardPrefs.uiLanguage == "en"),
                        isToolsMenuOpen = (currentMode == InputViewMode.TOOLS_MENU),
                        isPhoneticClassicActive = isPhoneticClassic,
                        isPhoneticModeApplicable = isPhoneticApplicable,
                        onToolClick = { tool ->
                            candidateStripComposeView?.let { feedbackManager.onKeyFeedback(it) }
                            handleToolbarToolClick(tool)
                        },
                        onOpenToolsMenu = {
                            if (currentMode == InputViewMode.TOOLS_MENU) {
                                setInputViewMode(InputViewMode.KEYBOARD)
                            } else {
                                setInputViewMode(InputViewMode.TOOLS_MENU)
                            }
                        },
                        onEmojiSearchClose = {
                            setInputViewMode(InputViewMode.EMOJI)
                        },
                        onEmojiSearchClear = {
                            emojiSearchQuery = ""
                            emojiSearchCommittedPrefix = ""
                            emojiSearchRawQuery = ""
                            emojiSearchSession?.reset()
                            updateEmojiSearchStrip()
                        },
                        onEmojiSearchExitToKeyboard = {
                            setInputViewMode(InputViewMode.KEYBOARD)
                        },
                        onUndoClick = { undo ->
                            candidateStripComposeView?.let { feedbackManager.onKeyFeedback(it) }
                            onUndoCommit(undo)
                        },
                    )
                    }

                    VoiceWaveformOverlay(
                        voiceStateFlow = _activeVoiceStateFlow,
                        rmsLevelFlow = _activeVoiceRmsFlow,
                        isEnglish = keyboardPrefs.uiLanguage == "en",
                        languageBadge = voiceLangBadge,
                        theme = currentTheme,
                        onDone = {
                            _activeVoiceStateFlow.value = VoiceTypingState.Idle
                            _activeVoiceRmsFlow.value = 0f
                            _isVoiceOverlayVisibleFlow.value = false
                            if (useSherpaForVoice && sherpaAsrEngineLazy.isInitialized()) {
                                sherpaAsrEngine.stopListening()
                            } else {
                                voiceAsrEngine.stopListening()
                            }
                            updateCandidatesVisibility()
                        },
                        onCancel = {
                            clearVoiceComposingPreview()
                            _activeVoiceStateFlow.value = VoiceTypingState.Idle
                            _activeVoiceRmsFlow.value = 0f
                            _isVoiceOverlayVisibleFlow.value = false
                            if (useSherpaForVoice && sherpaAsrEngineLazy.isInitialized()) {
                                sherpaAsrEngine.cancel()
                            } else {
                                voiceAsrEngine.cancel()
                            }
                            updateCandidatesVisibility()
                        },
                        onRetry = {
                            startVoiceTyping()
                        },
                        onLanguageToggle = {
                            clearVoiceComposingPreview()
                            val curTag = if (useSherpaForVoice && sherpaAsrEngineLazy.isInitialized()) {
                                sherpaAsrEngine.languageTag
                            } else {
                                voiceAsrEngine.languageTag
                            }
                            val nextTag = if (curTag.startsWith("en")) "bn-BD" else "en-US"
                            _voiceLangBadgeFlow.value = if (nextTag.startsWith("en")) "EN" else "BN"
                            if (useSherpaForVoice && sherpaAsrEngineLazy.isInitialized()) {
                                sherpaAsrEngine.switchLanguage(nextTag)
                                if (!sherpaAsrEngine.isModelReady()) {
                                    useSherpaForVoice = false
                                    voiceAsrEngine.switchLanguage(nextTag)
                                }
                            } else {
                                voiceAsrEngine.switchLanguage(nextTag)
                            }
                        },
                        onDownloadPack = {
                            if (com.lekhani.android.voice.SystemVoiceAsrEngine.isLekhaniVoiceCompanionInstalled(this@LekhaniInputMethodService)) {
                                val launched = runCatching {
                                    val intent = android.content.Intent().apply {
                                        component = android.content.ComponentName(
                                            "com.lekhani.voice",
                                            "com.lekhani.voice.VoiceSettingsActivity",
                                        )
                                        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    startActivity(intent)
                                }.isSuccess
                                if (launched) return@VoiceWaveformOverlay
                            }
                            val ok = com.lekhani.android.voice.SystemVoiceAsrEngine.triggerOfflineModelDownload(
                                this@LekhaniInputMethodService,
                                voiceAsrEngine.languageTag,
                            )
                            if (!ok) {
                                val msg = if (keyboardPrefs.uiLanguage == "en") {
                                    "Install offline voice pack in system Settings"
                                } else {
                                    "সিস্টেম সেটিংস থেকে অফলাইন ভয়েস প্যাক ডাউনলোড করুন"
                                }
                                showNotice(msg, Icons.Filled.Mic)
                            }
                        },
                    )
                }
            }
        }
        candidateStrip.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            if (candidateStrip.height > 0) {
                lastMeasuredStripHeightPx = candidateStrip.height
            }
        }
        candidateStrip.setBackgroundColor(
            if (keyboardPrefs.formFactor == KeyboardPreferences.FormFactor.FLOATING) android.graphics.Color.TRANSPARENT
            else if (activeTheme.hasGradient()) activeTheme.bgGradStart
            else activeTheme.backgroundColor
        )
        candidateStripComposeView = candidateStrip
        candidateStrip.visibility = View.VISIBLE
        cardLayout.addView(
            candidateStrip,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        val fastCanvasStrip = com.lekhani.android.ui.candidate.CandidateStripCanvasView(this).apply {
            applyTheme(activeTheme)
            visibility = View.GONE
            onCandidateClick = { item ->
                feedbackManager.onKeyFeedback(this)
                onCandidateSelected(item.text)
            }
            onCandidateLongClick = { item ->
                blacklist.add(item.text)
                feedbackManager.onLongPressFeedback(this)
                removeCandidateText(item.text)
            }
            onShowToolbarClick = {
                feedbackManager.onKeyFeedback(this)
                isFastCanvasStripActive = false
                lastActiveLpsChips = emptyList()
                _candidateState.value = CandidateStripState.Empty
                updateCandidatesVisibility()
            }
            onLpsChipClick = { charIndex, replacement ->
                feedbackManager.onKeyFeedback(this)
                onLpsChipSelected(charIndex, replacement)
            }
        }
        candidateStripCanvasView = fastCanvasStrip
        cardLayout.addView(
            fastCanvasStrip,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (44 * resources.displayMetrics.density).toInt()
            )
        )

        val resizeOverlay = ComposeView(this).apply {
            attachLifecycleOwner(this)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            visibility = View.GONE
        }
        resizeOverlayComposeView = resizeOverlay
        cardLayout.addView(
            resizeOverlay,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        val container = FrameLayout(this).apply {
            clipChildren = false
            clipToPadding = false
            attachLifecycleOwner(this)
        }
        modesContainer = container

        val canvasView = KeyboardCanvasView(this).also { v ->
            val curLayout = session.getLayout()
            v.setLayout(LayoutRegistry.get(curLayout), curLayout, shifted = false)
            v.applyPreferences(keyboardPrefs, feedbackManager)
            v.keyListener = object : KeyboardCanvasView.KeyListener {
                override fun onKey(key: Key, action: KeyAction) {
                    handleKeyAction(key, action)
                }

                override fun onKeyWithTouch(key: Key, action: KeyAction, touchX: Float, touchY: Float) {
                    if (action is KeyAction.Character) {
                        lastTouchCoordinates = Pair(touchX, touchY)
                    }
                }

                override fun clearTouchCoordinates() {
                    lastTouchCoordinates = null
                }

                override fun onGeometryChanged(geometries: List<com.lekhani.android.ffi.KeyGeometryConfig>) {
                    session.updateKeyboardGeometry(geometries)
                }

                override fun onSpaceSwipe(direction: Int) {
                    commitActiveComposingText()
                    cycleLayout(direction)
                    val label = LayoutRegistry.getEnglishName(getCurrentLayoutSlot())
                    keyboardView?.announceForAccessibility(label)
                }

                override fun onSpaceSwipeUp() {
                    setInputViewMode(InputViewMode.TEXT_EDITOR)
                }

                override fun onSpaceLongPress() {
                    if (session.getLayout() == LekhaniLayoutType.AVRO && session.isComposing()) {
                        commitForceAvro()
                    } else {
                        showQuickLayoutPicker()
                    }
                }

                override fun onGlideGesture(keys: List<String>) {
                    handleGlideGesture(keys)
                }

                override fun onCursorMove(deltaChars: Int) {
                    handleCursorMove(deltaChars)
                }

                override fun onSwipeDelete(wordCount: Int) {
                    handleSwipeDelete(wordCount)
                }

                override fun onSwipeDeletePreview(wordCount: Int) {
                    handleSwipeDeletePreview(wordCount)
                }

                override fun canSwipeDelete(): Boolean {
                    // Zero-IPC cached check during ACTION_MOVE to prevent main-thread Binder stalls.
                    // SwipeDeleteCoordinator snapshots the editor once upon actual activation.
                    return session.isComposing() ||
                        preeditShadow.isNotEmpty() ||
                        rawInputBuffer.isNotEmpty() ||
                        cachedSurroundingContext.isNotEmpty() ||
                        currentSelEnd != 0 ||
                        currentSelStart != 0
                }

                override fun canSwipeSwitchLayout(): Boolean {
                    // Always allow layout switching gestures; any in-flight composing word is cleanly committed.
                    return true
                }

                override fun onFormFactorChange(newFormFactor: KeyboardPreferences.FormFactor) {
                    setFormFactor(newFormFactor)
                }
            }
        }
        canvasView.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            if (canvasView.height > 0) {
                lastMeasuredKeyboardHeightPx = canvasView.height
            }
        }
        keyboardView = canvasView
        container.clipChildren = false
        container.clipToPadding = false
        container.addView(
            canvasView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
        )

        // EmojiPickerView is lazily inflated on first tap via ImeSheetOverlayHost.ensureEmojiPicker()
        // so cold boot never pays for Compose compilation or layout of an unused overlay.
        cardLayout.clipChildren = false
        cardLayout.clipToPadding = false
        cardLayout.addView(
            container,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        val floatingFooter = ComposeView(this).apply {
            attachLifecycleOwner(this)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val currentTheme by _themeFlow.collectAsState()
                com.lekhani.android.ui.floating.FloatingBottomDragBar(
                    theme = currentTheme,
                    onDragDelta = { dx, dy ->
                        handleFloatingDrag(dx, dy)
                    },
                    onDragEnd = {
                        saveFloatingPosition()
                    }
                )
            }
            visibility = if (keyboardPrefs.formFactor == KeyboardPreferences.FormFactor.FLOATING) View.VISIBLE else View.GONE
        }
        floatingFooterComposeView = floatingFooter
        cardLayout.addView(
            floatingFooter,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        // Attach Gboard-style in-window key preview overlay inside rootLayout (zero PopupWindow).
        canvasView.attachKeyPreviewOverlay(rootLayout)
        applyFloatingCardLayout(keyboardPrefs.formFactor)
        return rootLayout
    }

    override fun onCreateCandidatesView(): View? = null

    // ── Internal key dispatch ─────────────────────────────────────────────────

    private fun handleKeyAction(key: Key, action: KeyAction) {
        lastInputWasHardwareKey = false
        if (_candidateState.value is CandidateStripState.Selection) {
            _candidateState.value = CandidateStripState.Empty
            updateCandidatesVisibility()
        }
        if (currentMode == InputViewMode.EMOJI_SEARCH) {
            when (action) {
                is KeyAction.Character -> {
                    handleEmojiSearchChar(action.token)
                    return
                }
                KeyAction.Backspace -> {
                    handleEmojiSearchBackspace()
                    return
                }
                KeyAction.Space -> {
                    handleEmojiSearchSpace()
                    return
                }
                KeyAction.Enter -> {
                    val cur = _candidateState.value
                    if (cur is CandidateStripState.EmojiSearch && cur.emojis.isNotEmpty()) {
                        onCandidateSelected(cur.emojis.first())
                    } else {
                        setInputViewMode(InputViewMode.KEYBOARD)
                    }
                    return
                }
                KeyAction.Shift -> {
                    toggleShift()
                    return
                }
                KeyAction.SwitchNumeric -> {
                    setInputViewMode(InputViewMode.KEYBOARD)
                    isNumericMode = true
                    isMoreSymbolsMode = false
                    updateNumberSymbolsKeyboard()
                    return
                }
                KeyAction.SwitchMoreSymbols -> {
                    setInputViewMode(InputViewMode.KEYBOARD)
                    isNumericMode = true
                    isMoreSymbolsMode = true
                    updateNumberSymbolsKeyboard()
                    return
                }
                KeyAction.SwitchAlpha -> {
                    setInputViewMode(InputViewMode.KEYBOARD)
                    restoreAlphaKeyboard()
                    return
                }
                KeyAction.ToggleBengaliDigits -> {
                    isBengaliDigitsMode = !isBengaliDigitsMode
                    updateNumberSymbolsKeyboard()
                    return
                }
                KeyAction.SwitchLayout -> {
                    cycleLayout()
                    emojiSearchSession?.setLayout(session.getLayout())
                    return
                }
                KeyAction.VoiceTyping -> {
                    startVoiceTyping()
                    return
                }
                KeyAction.SwitchEmoji -> {
                    setInputViewMode(InputViewMode.EMOJI)
                    return
                }
                KeyAction.SwitchClipboard -> {
                    setInputViewMode(InputViewMode.CLIPBOARD)
                    return
                }
                KeyAction.SwitchNumpad -> {
                    setInputViewMode(InputViewMode.KEYBOARD)
                    if (previousLayoutBeforeNumeric == null) {
                        previousLayoutBeforeNumeric = session.getLayout()
                    }
                    isNumericFieldMode = true
                    isPhoneDialpadMode = false
                    isPinOnlyFieldMode = false
                    isDateTimeFieldMode = false
                    isNumericMode = true
                    isMoreSymbolsMode = false
                    updateNumberSymbolsKeyboard()
                    return
                }
                KeyAction.CursorLeft, KeyAction.CursorRight, KeyAction.Tab, KeyAction.ToggleGboardVowels,
                KeyAction.Copy, KeyAction.Paste, KeyAction.Cut, KeyAction.SelectAll,
                KeyAction.Undo, KeyAction.Redo -> return
            }
        }

        when (action) {
            is KeyAction.Character -> handleCharacterInput(key, action.token)
            KeyAction.Backspace    -> onBackspace()
            KeyAction.Space        -> onSpace()
            KeyAction.Enter        -> commitEnter()
            KeyAction.Shift        -> toggleShift()
            KeyAction.SwitchNumpad -> {
                if (isNumericFieldMode || isPhoneDialpadMode || isPinOnlyFieldMode || isDateTimeFieldMode) {
                    restoreAlphaKeyboard()
                } else {
                    if (previousLayoutBeforeNumeric == null) {
                        previousLayoutBeforeNumeric = session.getLayout()
                    }
                    isNumericFieldMode = true
                    isPhoneDialpadMode = false
                    isPinOnlyFieldMode = false
                    isDateTimeFieldMode = false
                    isNumericMode = true
                    isMoreSymbolsMode = false
                    setInputViewMode(InputViewMode.KEYBOARD)
                    updateNumberSymbolsKeyboard()
                }
            }
            KeyAction.SwitchNumeric -> {
                if (isNumericFieldMode || isPhoneDialpadMode || isPinOnlyFieldMode || isDateTimeFieldMode) {
                    isNumericFieldMode = false
                    isPhoneDialpadMode = false
                    isPinOnlyFieldMode = false
                    isDateTimeFieldMode = false
                    isNumericMode = true
                    isMoreSymbolsMode = false
                    updateNumberSymbolsKeyboard()
                    return
                }
                if (!isNumericMode) {
                    isNumericMode = true
                    isMoreSymbolsMode = false
                } else if (isMoreSymbolsMode) {
                    isMoreSymbolsMode = false
                } else {
                    restoreAlphaKeyboard()
                    return
                }
                updateNumberSymbolsKeyboard()
            }
            KeyAction.SwitchMoreSymbols -> {
                isNumericMode = true
                isMoreSymbolsMode = true
                updateNumberSymbolsKeyboard()
            }
            KeyAction.SwitchAlpha -> {
                restoreAlphaKeyboard()
            }
            KeyAction.ToggleBengaliDigits -> {
                isBengaliDigitsMode = !isBengaliDigitsMode
                updateNumberSymbolsKeyboard()
            }
            KeyAction.SwitchLayout -> cycleLayout()
            KeyAction.VoiceTyping  -> startVoiceTyping()
            KeyAction.SwitchEmoji  -> setInputViewMode(InputViewMode.EMOJI)
            KeyAction.SwitchClipboard -> setInputViewMode(InputViewMode.CLIPBOARD)
            KeyAction.CursorLeft -> handleCursorMove(-1)
            KeyAction.CursorRight -> handleCursorMove(1)
            KeyAction.Tab -> {
                finalizeComposingTextBeforeOverlay()
                sendDownUpKeyEvents(KeyEvent.KEYCODE_TAB)
            }
            KeyAction.ToggleGboardVowels -> {
                val current = keyboardView?.isGboardKarsActive ?: false
                keyboardView?.setGboardKarsActive(!current, consonant = "")
            }
            KeyAction.Copy -> {
                val ic = currentInputConnection
                ic?.performContextMenuAction(android.R.id.copy)
                keyboardView?.let { feedbackManager?.onKeyFeedback(it) }
            }
            KeyAction.Paste -> {
                finalizeComposingTextBeforeOverlay()
                lastComposingMutationTimeMs = android.os.SystemClock.uptimeMillis()
                val ic = currentInputConnection
                ic?.performContextMenuAction(android.R.id.paste)
                keyboardView?.let { feedbackManager?.onKeyFeedback(it) }
            }
            KeyAction.Cut -> {
                finalizeComposingTextBeforeOverlay()
                lastComposingMutationTimeMs = android.os.SystemClock.uptimeMillis()
                val ic = currentInputConnection
                ic?.performContextMenuAction(android.R.id.cut)
                keyboardView?.let { feedbackManager?.onKeyFeedback(it) }
            }
            KeyAction.SelectAll -> {
                finalizeComposingTextBeforeOverlay()
                val ic = currentInputConnection
                if (ic?.performContextMenuAction(android.R.id.selectAll) != true) {
                    val text = ic?.getExtractedText(android.view.inputmethod.ExtractedTextRequest(), 0)?.text
                    if (!text.isNullOrEmpty()) {
                        ic.setSelection(0, text.length)
                    }
                }
                keyboardView?.let { feedbackManager?.onKeyFeedback(it) }
            }
            KeyAction.Undo -> {
                val activeUndo = undoController.activeUndoInfo
                if (activeUndo != null && !session.isComposing()) {
                    onUndoCommit(activeUndo)
                } else {
                    finalizeComposingTextBeforeOverlay()
                    lastComposingMutationTimeMs = android.os.SystemClock.uptimeMillis()
                    val ic = currentInputConnection
                    if (ic?.performContextMenuAction(android.R.id.undo) != true) {
                        sendEditorKeyWithMeta(KeyEvent.KEYCODE_Z, KeyEvent.META_CTRL_ON)
                    }
                }
                keyboardView?.let { feedbackManager?.onKeyFeedback(it) }
            }
            KeyAction.Redo -> {
                finalizeComposingTextBeforeOverlay()
                lastComposingMutationTimeMs = android.os.SystemClock.uptimeMillis()
                val ic = currentInputConnection
                if (ic?.performContextMenuAction(android.R.id.redo) != true) {
                    sendEditorKeyWithMeta(KeyEvent.KEYCODE_Y, KeyEvent.META_CTRL_ON)
                }
                keyboardView?.let { feedbackManager?.onKeyFeedback(it) }
            }
        }
    }

    private fun flushComposing(ic: InputConnection) {
        if (session.isComposing() || preeditShadow.isNotEmpty()) {
            ic.beginBatchEdit()
            try {
                ic.finishComposingText()
                session.reset()
                preeditShadow = ""
                contextBeforeComposing = ""
                rawInputBuffer.clear()
                clearCandidates()
                clearUndo()
            } finally {
                ic.endBatchEdit()
            }
            val before = try { ic.getTextBeforeCursor(64, 0)?.toString() } catch (_: Exception) { null }
            if (!before.isNullOrEmpty()) {
                session.setContext(ComposingSessionHelper.sanitizeUtf16(before))
            }
        }
    }

    private fun handleCharacterInput(key: Key, token: String) {
        val ic = currentInputConnection ?: return
        val isNumericActive = isNumericMode || isNumericFieldMode || isPhoneDialpadMode || isPinOnlyFieldMode || isDateTimeFieldMode

        if (isNumericActive) {
            flushComposing(ic)
            // When in numeric / numpad / symbol layer:
            if (!isBengaliDigitsMode) {
                // English digits mode (1, 2, 3...) or English symbol mode
                if (token.length == 1 && token[0] in '0'..'9') {
                    ic.commitText(token, 1)
                    val before = try { ic.getTextBeforeCursor(64, 0)?.toString() } catch (_: Exception) { null }
                    if (!before.isNullOrEmpty()) {
                        session.setContext(before)
                    }
                    updateAutoCaps()
                    return
                }
            } else {
                // Bengali digits mode (১, ২, ৩...)
                if (token.length == 1 && token[0] in '0'..'9') {
                    val bnDigit = ('\u09E6' + (token[0] - '0')).toString()
                    ic.commitText(bnDigit, 1)
                    val before = try { ic.getTextBeforeCursor(64, 0)?.toString() } catch (_: Exception) { null }
                    if (!before.isNullOrEmpty()) {
                        session.setContext(before)
                    }
                    updateAutoCaps()
                    return
                }
                if (token.length == 1 && token[0] in '\u09E6'..'\u09EF') {
                    ic.commitText(token, 1)
                    val before = try { ic.getTextBeforeCursor(64, 0)?.toString() } catch (_: Exception) { null }
                    if (!before.isNullOrEmpty()) {
                        session.setContext(before)
                    }
                    updateAutoCaps()
                    return
                }
            }
            // Any other symbol in numeric/symbol mode: commit directly without entering composing buffer
            lastComposingMutationTimeMs = android.os.SystemClock.uptimeMillis()
            ic.commitText(token, 1)
            refreshSurroundingContext()
            updateAutoCaps()
            return
        } else if (session.getLayout() == LekhaniLayoutType.AVRO) {
            // On Avro layout:
            val isDigit = token.length == 1 && token[0] in '0'..'9'
            val isBengaliDigit = token.length == 1 && token[0] in '\u09E6'..'\u09EF'

            if (isDigit) {
                // Tapped on dedicated number row (1..0), or long-pressed q..p (hint 1..0)
                val targetText = if (keyboardPrefs.avroNumeralsBengali) {
                    ('\u09E6' + (token[0] - '0')).toString()
                } else {
                    token
                }
                flushComposing(ic)
                ic.commitText(targetText, 1)
                val before = try { ic.getTextBeforeCursor(64, 0)?.toString() } catch (_: Exception) { null }
                if (!before.isNullOrEmpty()) {
                    session.setContext(before)
                }
                updateAutoCaps()
                return
            } else if (isBengaliDigit) {
                // Long-press on dedicated number row (hold 1 -> ১) or explicit Bengali numeral
                flushComposing(ic)
                ic.commitText(token, 1)
                val before = try { ic.getTextBeforeCursor(64, 0)?.toString() } catch (_: Exception) { null }
                if (!before.isNullOrEmpty()) {
                    session.setContext(before)
                }
                updateAutoCaps()
                return
            }
        }

        onKey(token)
    }

    private fun crossfadeViewMode(activeView: View?, vararg otherViews: View?) {
        modeController.crossfade(activeView, *otherViews)
    }

    /**
     * Toggles between Keyboard Canvas, Emoji/Symbol Picker, and Clipboard History.
     */
    fun setInputViewMode(mode: InputViewMode, initialQuery: String = "") {
        _showQuickLayoutPickerFlow.value = false
        quickLayoutPickerComposeView?.visibility = View.GONE
        currentMode = mode
        _inputViewModeFlow.value = mode
        val container = modesContainer ?: return
        val activeTheme = resolveActiveTheme()

        val stripHeightPx = if (lastMeasuredStripHeightPx > 0) {
            lastMeasuredStripHeightPx
        } else if ((candidateStripCanvasView?.height ?: 0) > 0 && candidateStripCanvasView?.visibility == View.VISIBLE) {
            candidateStripCanvasView!!.height
        } else if ((candidateStripComposeView?.height ?: 0) > 0) {
            candidateStripComposeView!!.height
        } else {
            (44 * resources.displayMetrics.density).toInt()
        }
        val totalKeyboardHeightPx = if (lastMeasuredKeyboardHeightPx > 0) {
            lastMeasuredKeyboardHeightPx + stripHeightPx
        } else {
            (304 * resources.displayMetrics.density).toInt()
        }
        val kbHeightDp = (totalKeyboardHeightPx / resources.displayMetrics.density).dp
        _paletteHeightDp.value = kbHeightDp

        when (mode) {
            InputViewMode.KEYBOARD -> {
                keyboardView?.isResizeVisualGuide = false
                resizeOverlayComposeView?.visibility = View.GONE
                crossfadeViewMode(keyboardView, emojiPickerView, clipboardView, textEditorView, toolsMenuView)
                isFastCanvasStripActive = false
                inlineAutofillController.showIfPopulated()
                emojiSearchQuery = ""
                emojiSearchRawQuery = ""
                destroyEmojiSearchSession()
                clearCandidates()
                updateCandidatesVisibility()
            }
            InputViewMode.EMOJI_SEARCH -> {
                keyboardView?.isResizeVisualGuide = false
                resizeOverlayComposeView?.visibility = View.GONE
                inlineAutofillController.hide()
                crossfadeViewMode(keyboardView, emojiPickerView, clipboardView, textEditorView, toolsMenuView)
                isFastCanvasStripActive = false
                updateCandidatesVisibility()
                emojiSearchQuery = initialQuery
                emojiSearchCommittedPrefix = initialQuery
                emojiSearchRawQuery = initialQuery
                val searchSession = emojiSearchSession ?: AndroidLekhaniSession().also {
                    emojiSearchSession = it
                }
                searchSession.reset()
                searchSession.setLayout(session.getLayout())
                updateEmojiSearchStrip()
            }
            InputViewMode.EMOJI -> {
                finalizeComposingTextBeforeOverlay()
                keyboardView?.isResizeVisualGuide = false
                resizeOverlayComposeView?.visibility = View.GONE
                inlineAutofillController.hide()
                isFastCanvasStripActive = false
                candidateStripCanvasView?.visibility = View.GONE
                candidateStripComposeView?.visibility = View.GONE
                emojiSearchQuery = ""
                emojiSearchRawQuery = ""
                destroyEmojiSearchSession()
                _emojiOpenEpoch.value++

                emojiPickerView = ImeSheetOverlayHost.ensureEmojiPicker(
                    context = this,
                    container = container,
                    existing = emojiPickerView,
                    attachLifecycle = ::attachLifecycleOwner,
                    themeFlow = _themeFlow,
                    paletteHeightDp = _paletteHeightDp,
                    openEpochFlow = _emojiOpenEpoch,
                    recentsManager = recentsManager,
                    keyboardPrefs = keyboardPrefs,
                    feedbackManager = feedbackManager,
                    getInputConnection = { currentInputConnection },
                    onBeforeEmojiCommit = { finalizeComposingTextBeforeOverlay() },
                    onBackspace = { onBackspace() },
                    onSpace = { onSpace() },
                    onClose = { setInputViewMode(InputViewMode.KEYBOARD) },
                    onSearchClick = { query -> setInputViewMode(InputViewMode.EMOJI_SEARCH, query) },
                )
                applySheetBottomInset(emojiPickerView)
                crossfadeViewMode(emojiPickerView, keyboardView, clipboardView, textEditorView, toolsMenuView)
            }
            InputViewMode.CLIPBOARD -> {
                finalizeComposingTextBeforeOverlay()
                inlineAutofillController.hide()
                isFastCanvasStripActive = false
                candidateStripCanvasView?.visibility = View.GONE
                candidateStripComposeView?.visibility = View.GONE
                emojiSearchQuery = ""
                destroyEmojiSearchSession()
                syncSystemClipboard()

                clipboardView = ImeSheetOverlayHost.ensureClipboardSheet(
                    context = this,
                    container = container,
                    existing = clipboardView,
                    attachLifecycle = ::attachLifecycleOwner,
                    themeFlow = _themeFlow,
                    paletteHeightDp = _paletteHeightDp,
                    clipboardStore = clipboardStore,
                    keyboardPrefs = keyboardPrefs,
                    getInputConnection = { currentInputConnection },
                    onBeforePaste = {
                        finalizeComposingTextBeforeOverlay()
                        lastComposingMutationTimeMs = android.os.SystemClock.uptimeMillis()
                    },
                    onOpenEditor = { openClipboardEditor() },
                    onClose = { setInputViewMode(InputViewMode.KEYBOARD) },
                )
                applySheetBottomInset(clipboardView)
                crossfadeViewMode(clipboardView, keyboardView, emojiPickerView, textEditorView, toolsMenuView)
            }
            InputViewMode.TEXT_EDITOR -> {
                finalizeComposingTextBeforeOverlay()
                inlineAutofillController.hide()
                isFastCanvasStripActive = false
                candidateStripCanvasView?.visibility = View.GONE
                candidateStripComposeView?.visibility = View.GONE
                emojiSearchQuery = ""
                destroyEmojiSearchSession()

                textEditorView = ImeSheetOverlayHost.ensureTextEditorSheet(
                    context = this,
                    container = container,
                    existing = textEditorView,
                    attachLifecycle = ::attachLifecycleOwner,
                    themeFlow = _themeFlow,
                    paletteHeightDp = _paletteHeightDp,
                    keyboardPrefs = keyboardPrefs,
                    getInputConnection = { currentInputConnection },
                    resetSelectionAnchor = { editorSelectionAnchor = -1 },
                    getSelBounds = { Pair(currentSelStart, currentSelEnd) },
                    sendNavKey = ::sendEditorNavKey,
                    sendKeyWithMeta = ::sendEditorKeyWithMeta,
                    onUpdateCandidatesVisibility = ::updateCandidatesVisibility,
                    onBeforeMutate = {
                        finalizeComposingTextBeforeOverlay()
                        lastComposingMutationTimeMs = android.os.SystemClock.uptimeMillis()
                    },
                    onTapFeedback = { textEditorView?.let { feedbackManager.onKeyFeedback(it) } },
                    onBackspace = { onBackspace() },
                    onEnter = { commitEnter() },
                    onClose = { setInputViewMode(InputViewMode.KEYBOARD) },
                )
                applySheetBottomInset(textEditorView)
                crossfadeViewMode(textEditorView, keyboardView, emojiPickerView, clipboardView, toolsMenuView)
            }
            InputViewMode.RESIZE -> {
                inlineAutofillController.hide()
                isFastCanvasStripActive = false
                candidateStripCanvasView?.visibility = View.GONE
                candidateStripComposeView?.visibility = View.GONE
                emojiSearchQuery = ""
                destroyEmojiSearchSession()
                clearCandidates()

                crossfadeViewMode(keyboardView, emojiPickerView, clipboardView, textEditorView, toolsMenuView)
                keyboardView?.isResizeVisualGuide = true

                val initialScale = keyboardPrefs.heightScale
                val initialChin = keyboardPrefs.bottomChinPadding
                ImeSheetOverlayHost.bindResizeOverlay(
                    overlayView = resizeOverlayComposeView,
                    initialScale = initialScale,
                    initialChin = initialChin,
                    activeTheme = activeTheme,
                    isEnglish = (keyboardPrefs.uiLanguage == "en"),
                    onScaleLiveChange = { liveScale -> keyboardView?.setLiveHeightScale(liveScale) },
                    onChinLiveChange = { liveChin -> keyboardView?.setLiveBottomChin(liveChin) },
                    onConfirm = { confirmedScale, confirmedChin ->
                        keyboardPrefs.heightScale = confirmedScale
                        keyboardPrefs.bottomChinPadding = confirmedChin
                        setInputViewMode(InputViewMode.KEYBOARD)
                        keyboardView?.applyPreferences(keyboardPrefs, feedbackManager)
                    },
                    onDismiss = {
                        keyboardView?.setLiveHeightScale(initialScale)
                        keyboardView?.setLiveBottomChin(initialChin)
                        setInputViewMode(InputViewMode.KEYBOARD)
                        keyboardView?.applyPreferences(keyboardPrefs, feedbackManager)
                    },
                )
            }
            InputViewMode.TOOLS_MENU -> {
                keyboardView?.isResizeVisualGuide = false
                resizeOverlayComposeView?.visibility = View.GONE
                inlineAutofillController.hide()
                isFastCanvasStripActive = false
                candidateStripCanvasView?.visibility = View.GONE
                candidateStripComposeView?.visibility = View.VISIBLE
                emojiSearchQuery = ""
                destroyEmojiSearchSession()
                clearCandidates()

                val minMenuHeight = (265 * resources.displayMetrics.density).toInt()
                val kbVisibleHeight = (keyboardView?.height ?: 0) - effectiveNavBottomInsetPx()
                val kbHeight = maxOf(kbVisibleHeight, minMenuHeight)
                _toolsOpenEpoch.value++

                toolsMenuView = ImeSheetOverlayHost.ensureToolsMenu(
                    context = this,
                    container = container,
                    existing = toolsMenuView,
                    attachLifecycle = ::attachLifecycleOwner,
                    kbHeightPx = kbHeight,
                    themeFlow = _themeFlow,
                    openEpochFlow = _toolsOpenEpoch,
                    keyboardPrefs = keyboardPrefs,
                    onToolSelected = { tool ->
                        setInputViewMode(InputViewMode.KEYBOARD)
                        handleToolbarToolClick(tool)
                    },
                    onToolsUpdated = { newTools -> _toolsFlow.value = newTools },
                    onClose = {
                        updateCandidatesVisibility()
                        setInputViewMode(InputViewMode.KEYBOARD)
                    },
                    onEditModeChanged = { editing ->
                        val v = toolsMenuView
                        val stripH = maxOf(
                            candidateStripComposeView?.height ?: 0,
                            candidateStripCanvasView?.height ?: 0,
                        ).takeIf { it > 0 } ?: (42f * resources.displayMetrics.density).toInt()
                        if (editing) {
                            candidateStripComposeView?.visibility = View.GONE
                            candidateStripCanvasView?.visibility = View.GONE
                            v?.let { view ->
                                val lp = view.layoutParams
                                if (lp != null) {
                                    lp.height = kbHeight + stripH
                                    view.layoutParams = lp
                                }
                            }
                        } else {
                            v?.let { view ->
                                val lp = view.layoutParams
                                if (lp != null) {
                                    lp.height = kbHeight
                                    view.layoutParams = lp
                                }
                            }
                            updateCandidatesVisibility()
                        }
                    },
                )
                applySheetBottomInset(toolsMenuView)
                crossfadeViewMode(toolsMenuView, keyboardView, emojiPickerView, clipboardView, textEditorView)
            }
        }
    }

    private fun updateNumberSymbolsKeyboard() {
        val currentLayoutType = session.getLayout()
        val layout = modeController.resolveNumberSymbolsLayout(currentLayoutType)
        keyboardView?.setLayout(layout, currentLayoutType, shifted = false)
        keyboardView?.setGboardKarsActive(false)
        updateCandidatesVisibility()
    }

    private fun restoreAlphaKeyboard() {
        val targetLayout = modeController.restoreAlphaKeyboard(session.getLayout())
        session.setLayout(targetLayout)
        emojiSearchSession?.setLayout(targetLayout)
        keyboardView?.setLayout(LayoutRegistry.get(targetLayout), targetLayout, shifted = false)
        keyboardView?.setGboardKarsActive(false)
        updateCandidatesVisibility()
    }

    private fun sendEditorNavKey(keyCode: Int, isShift: Boolean) {
        val ic = currentInputConnection ?: return
        if (!isShift) {
            editorSelectionAnchor = -1
            sendDownUpKeyEvents(keyCode)
            return
        }

        // Resolution order for the selection anchor:
        // 1. If onUpdateSelection has already given us fresh coords, use them directly.
        // 2. Otherwise call getExtractedText (most editors) or fall back to getTextBeforeCursor length.
        // This avoids anchor defaulting to 0 when the user opens Text Editor and taps Select immediately.
        if (currentSelStart < 0 || currentSelEnd < 0) {
            val extracted = try {
                ic.getExtractedText(android.view.inputmethod.ExtractedTextRequest(), 0)
            } catch (_: Exception) {
                null
            }
            if (extracted != null) {
                currentSelStart = extracted.selectionStart
                currentSelEnd = extracted.selectionEnd
            } else {
                val beforeLen = try {
                    ic.getTextBeforeCursor(512, 0)?.length ?: 0
                } catch (_: Exception) {
                    0
                }
                currentSelStart = beforeLen
                currentSelEnd = beforeLen
            }
        }

        if (editorSelectionAnchor < 0) {
            // Use the moving end of an existing selection as the anchor point,
            // or the cursor position if no selection exists.
            editorSelectionAnchor = when {
                currentSelEnd >= 0 -> currentSelEnd
                currentSelStart >= 0 -> currentSelStart
                else -> 0  // genuine fallback only when both are unresolvable
            }
        }


        when (keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT -> {
                val currentEnd = if (currentSelEnd >= 0) currentSelEnd else editorSelectionAnchor
                val newEnd = (currentEnd - 1).coerceAtLeast(0)
                currentSelEnd = newEnd
                val selStart = minOf(editorSelectionAnchor, newEnd)
                val selEnd = maxOf(editorSelectionAnchor, newEnd)
                ic.setSelection(selStart, selEnd)
            }
            KeyEvent.KEYCODE_DPAD_RIGHT -> {
                val currentEnd = if (currentSelEnd >= 0) currentSelEnd else editorSelectionAnchor
                val newEnd = currentEnd + 1
                currentSelEnd = newEnd
                val selStart = minOf(editorSelectionAnchor, newEnd)
                val selEnd = maxOf(editorSelectionAnchor, newEnd)
                ic.setSelection(selStart, selEnd)
            }
            KeyEvent.KEYCODE_MOVE_HOME -> {
                val newEnd = 0
                currentSelEnd = newEnd
                val selStart = minOf(editorSelectionAnchor, newEnd)
                val selEnd = maxOf(editorSelectionAnchor, newEnd)
                ic.setSelection(selStart, selEnd)
            }
            KeyEvent.KEYCODE_MOVE_END -> {
                val textAfter = try {
                    ic.getTextAfterCursor(512, 0)?.length ?: 0
                } catch (_: Exception) {
                    0
                }
                val currentEnd = if (currentSelEnd >= 0) currentSelEnd else editorSelectionAnchor
                val newEnd = currentEnd + textAfter
                currentSelEnd = newEnd
                val selStart = minOf(editorSelectionAnchor, newEnd)
                val selEnd = maxOf(editorSelectionAnchor, newEnd)
                ic.setSelection(selStart, selEnd)
            }
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN -> {
                // Dispatch hardware Shift + Key sequence for vertical multiline selection
                val now = android.os.SystemClock.uptimeMillis()
                val meta = KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON
                ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_SHIFT_LEFT, 0, meta))
                ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0, meta))
                ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0, meta))
                ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_SHIFT_LEFT, 0, 0))
            }
            else -> {
                sendEditorKeyWithMeta(keyCode, KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON)
            }
        }
    }

    private fun sendEditorKeyWithMeta(keyCode: Int, metaState: Int) {
        val ic = currentInputConnection ?: return
        val now = android.os.SystemClock.uptimeMillis()
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0, metaState))
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0, metaState))
    }

    private fun openClipboardEditor() {
        try {
            val intent = Intent(this, com.lekhani.android.ui.LekhaniSettingsActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(com.lekhani.android.ui.LekhaniSettingsActivity.EXTRA_OPEN_CLIPBOARD, true)
            }
            startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to launch clipboard editor: ${e.message}")
        }
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        unregisterCrossWindowBlurListener()
        if (currentMode != InputViewMode.KEYBOARD) {
            setInputViewMode(InputViewMode.KEYBOARD)
        }
        if (finishingInput) {
            finalizeComposingTextBeforeOverlay()
        }
        keyboardView?.cancelSwipeDelete()
        if (swipeDeleteCoordinator.isActive) {
            swipeDeleteCoordinator.reset()
        }
        if (_candidateState.value is CandidateStripState.SwipeDeletePreview ||
            _candidateState.value is CandidateStripState.Selection) {
            _candidateState.value = CandidateStripState.Empty
        }
        refreshContextJob?.cancel()
        avroStripJob?.cancel()
        refreshContextJob = null
        avroStripJob = null
        persistUserLearnedAsync()
        keyboardView?.persistHeatmapIfDirty(keyboardPrefs)
        serviceScope.launch(Dispatchers.IO) {
            try {
                val spatialJson = session.exportSpatialCalibration()
                if (spatialJson.isNotBlank() && spatialJson != "{}") {
                    keyboardPrefs.spatialCalibrationJson = spatialJson
                }
            } catch (_: Exception) {}
        }
    }


    private fun updateCandidatesVisibility() {
        val isSymbols = isNumericMode || isMoreSymbolsMode
        val isVoiceActive = _activeVoiceStateFlow.value is VoiceTypingState.Listening ||
            _activeVoiceStateFlow.value is VoiceTypingState.Processing ||
            _activeVoiceStateFlow.value is VoiceTypingState.Error
        val isStripActive = keyboardPrefs.isCandidateStripActive(activeLayoutFast())
        val show = isVoiceActive ||
                   ((currentMode == InputViewMode.KEYBOARD && !isSymbols && isStripActive) ||
                   currentMode == InputViewMode.EMOJI_SEARCH ||
                   currentMode == InputViewMode.TOOLS_MENU)
        val useCanvas = show &&
            !isVoiceActive &&
            isFastCanvasStripActive &&
            currentMode == InputViewMode.KEYBOARD &&
            !isSymbols &&
            candidateStripCanvasView != null
        if (useCanvas) {
            candidateStripCanvasView?.visibility = View.VISIBLE
            candidateStripComposeView?.visibility = View.GONE
        } else {
            candidateStripCanvasView?.visibility = View.GONE
            candidateStripComposeView?.visibility = if (show) View.VISIBLE else View.GONE
        }
    }

    // ── Android 11+ Inline Autofill / OTP Suggestions ─────────────────────────

    private fun clearInlineAutofillSuggestions() = inlineAutofillController.clear()

    @RequiresApi(Build.VERSION_CODES.R)
    override fun onCreateInlineSuggestionsRequest(uiExtras: Bundle): InlineSuggestionsRequest? {
        val activeTheme = resolveActiveTheme()
        return inlineAutofillController.buildRequest(this, activeTheme)
    }

    @RequiresApi(Build.VERSION_CODES.R)
    override fun onInlineSuggestionsResponse(response: InlineSuggestionsResponse): Boolean =
        inlineAutofillController.handleResponse(
            context = this,
            response = response,
            isKeyboardMode = { currentMode == InputViewMode.KEYBOARD },
        )

    private fun destroyEmojiSearchSession() {
        try {
            emojiSearchSession?.destroy()
        } catch (_: Exception) {
        }
        emojiSearchSession = null
        emojiSearchCommittedPrefix = ""
    }

    private fun handleEmojiSearchChar(token: String) {
        emojiSearchRawQuery += token
        val sSession = emojiSearchSession ?: AndroidLekhaniSession().apply {
            setLayout(session.getLayout())
            emojiSearchSession = this
        }
        val res = try {
            sSession.processKey(token)
        } catch (_: Exception) {
            null
        }
        if (res != null) {
            if (!res.commitText.isNullOrEmpty()) {
                emojiSearchCommittedPrefix += res.commitText
                emojiSearchQuery = emojiSearchCommittedPrefix + res.preedit
            } else if (res.preedit.isNotEmpty()) {
                emojiSearchQuery = emojiSearchCommittedPrefix + res.preedit
            } else {
                emojiSearchCommittedPrefix += token
                emojiSearchQuery = emojiSearchCommittedPrefix
            }
        } else {
            emojiSearchCommittedPrefix += token
            emojiSearchQuery = emojiSearchCommittedPrefix
        }
        updateEmojiSearchStrip()
    }

    private fun handleEmojiSearchBackspace() {
        val sSession = emojiSearchSession
        if (sSession != null && sSession.isComposing()) {
            val res = try { sSession.handleBackspace() } catch (_: Exception) { null }
            emojiSearchQuery = emojiSearchCommittedPrefix + (res?.preedit ?: "")
            if (emojiSearchRawQuery.isNotEmpty()) {
                emojiSearchRawQuery = emojiSearchRawQuery.dropLast(1)
            }
            updateEmojiSearchStrip()
        } else if (emojiSearchQuery.isNotEmpty() || emojiSearchRawQuery.isNotEmpty()) {
            if (emojiSearchCommittedPrefix.isNotEmpty()) {
                emojiSearchCommittedPrefix = emojiSearchCommittedPrefix.dropLast(1)
                emojiSearchQuery = emojiSearchCommittedPrefix
            } else if (emojiSearchQuery.isNotEmpty()) {
                emojiSearchQuery = emojiSearchQuery.dropLast(1)
            }
            if (emojiSearchRawQuery.isNotEmpty()) {
                emojiSearchRawQuery = emojiSearchRawQuery.dropLast(1)
            }
            updateEmojiSearchStrip()
        } else {
            setInputViewMode(InputViewMode.EMOJI)
        }
    }

    private fun handleEmojiSearchSpace() {
        val sSession = emojiSearchSession
        if (sSession != null && sSession.isComposing()) {
            val res = try { sSession.handleSpace() } catch (_: Exception) { null }
            val commitTxt = res?.commitText
            if (!commitTxt.isNullOrEmpty()) {
                val committed = if (commitTxt.endsWith(" ")) commitTxt else "$commitTxt "
                emojiSearchCommittedPrefix += committed
                emojiSearchQuery = emojiSearchCommittedPrefix
            } else {
                emojiSearchCommittedPrefix = "$emojiSearchQuery "
                emojiSearchQuery = emojiSearchCommittedPrefix
            }
        } else {
            emojiSearchCommittedPrefix += " "
            emojiSearchQuery = emojiSearchCommittedPrefix
        }
        emojiSearchRawQuery += " "
        updateEmojiSearchStrip()
    }

    private fun updateEmojiSearchStrip() {
        val q1 = emojiSearchQuery.trim()
        val q2 = emojiSearchRawQuery.trim()
        val results = if (q1.isBlank() && q2.isBlank()) {
            val recents = recentsManager.getRecents()
            if (recents.isNotEmpty()) recents else EmojiData.defaultPopularEmojis
        } else {
            val res1 = if (q1.isNotBlank()) EmojiData.search(q1) else emptyList()
            val res2 = if (q2.isNotBlank() && q2.lowercase() != q1.lowercase()) EmojiData.search(q2) else emptyList()
            (res1 + res2).map { it.emoji }.distinct().take(40)
        }
        val displayQuery = if (q1.isNotBlank()) q1 else q2
        _candidateState.value = CandidateStripState.EmojiSearch(
            query = displayQuery,
            emojis = results
        )
    }

    /**
     * Starts offline voice typing capture and displays waveform overlay.
     */
    private fun startVoiceTyping() {
        val hasMicPermission = ContextCompat.checkSelfPermission(
            this,
            android.Manifest.permission.RECORD_AUDIO,
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (!hasMicPermission) {
            Log.i(TAG, "RECORD_AUDIO not granted; launching native permission prompt")
            val isEnglish = keyboardPrefs.uiLanguage == "en"
            val msg = if (isEnglish) "Allow microphone for voice typing"
                      else "ভয়েস টাইপিংয়ের জন্য মাইক্রোফোন অনুমতি দিন"
            showNotice(msg, Icons.Filled.Mic)
            com.lekhani.android.voice.MicPermissionActivity.launch(this) {
                serviceScope.launch {
                    withContext(Dispatchers.Main) {
                        val grantedNow = ContextCompat.checkSelfPermission(
                            this@LekhaniInputMethodService,
                            android.Manifest.permission.RECORD_AUDIO,
                        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                        if (grantedNow) {
                            startVoiceTyping()
                        }
                    }
                }
            }
            return
        }
        finalizeComposingTextBeforeOverlay()
        val desiredLang = if (activeLayoutFast() == LekhaniLayoutType.ENGLISH) "en-US" else "bn-BD"
        _voiceLangBadgeFlow.value = if (desiredLang.startsWith("en")) "EN" else "BN"
        ensureVoiceObserverStarted()

        // Prefer Sherpa-ONNX unless the user explicitly selected SYSTEM_DEFAULT in Preferences.
        val allowSherpa = keyboardPrefs.voiceRecognitionMode != KeyboardPreferences.VoiceRecognitionMode.SYSTEM_DEFAULT
        sherpaAsrEngine.languageTag = desiredLang
        if (allowSherpa && sherpaAsrEngine.isModelReady()) {
            useSherpaForVoice = true
            if (voiceAsrEngineLazy.isInitialized()) voiceAsrEngine.cancel()
            sherpaAsrEngine.startListening()
        } else {
            useSherpaForVoice = false
            if (sherpaAsrEngineLazy.isInitialized()) sherpaAsrEngine.cancel()
            voiceAsrEngine.languageTag = desiredLang
            voiceAsrEngine.mode = keyboardPrefs.voiceRecognitionMode
            voiceAsrEngine.autoPunctuation = keyboardPrefs.voiceAutoPunctuation
            voiceAsrEngine.isEnglishUi = keyboardPrefs.uiLanguage == "en"
            voiceAsrEngine.startListening()
        }
        updateCandidatesVisibility()
    }

    private var voiceObserverStarted: Boolean = false
    private fun ensureVoiceObserverStarted() {
        if (!voiceObserverStarted) {
            voiceObserverStarted = true
            observeVoiceAsrState()
        }
    }

    private fun toggleShift() {
        keyboardView?.toggleShift()
    }

    private fun commitEnter(forceNewline: Boolean = false) {
        if (currentMode == InputViewMode.EMOJI_SEARCH) {
            val cur = _candidateState.value
            if (cur is CandidateStripState.EmojiSearch && cur.emojis.isNotEmpty()) {
                onCandidateSelected(cur.emojis.first())
            } else {
                setInputViewMode(InputViewMode.EMOJI)
            }
            return
        }
        val ic = currentInputConnection ?: return
        if (session.isComposing() || preeditShadow.isNotEmpty()) {
            ic.finishComposingText()
            session.reset()
            preeditShadow = ""
            rawInputBuffer.clear()
            clearCandidates()
            clearUndo()
        }
        val info = currentInputEditorInfo
        val isShiftActive = forceNewline || (keyboardView?.isShiftActive == true)

        val behavior = EnterKeyResolver.determineBehavior(info, isShiftActive)
        when (behavior) {
            EnterKeyResolver.Behavior.NEWLINE -> {
                if (!ic.commitText("\n", 1)) {
                    sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
                }
            }
            EnterKeyResolver.Behavior.ACTION -> {
                val action = (info?.imeOptions ?: 0) and EditorInfo.IME_MASK_ACTION
                val handled = if (action != EditorInfo.IME_ACTION_UNSPECIFIED && action != EditorInfo.IME_ACTION_NONE) {
                    ic.performEditorAction(action)
                } else {
                    false
                }
                if (!handled) {
                    if (!ic.commitText("\n", 1)) {
                        sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
                    }
                }
            }
            EnterKeyResolver.Behavior.RAW_KEY -> {
                if (info?.inputType == InputType.TYPE_NULL) {
                    sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
                } else if (!sendDefaultEditorAction(true)) {
                    if (!ic.commitText("\n", 1)) {
                        sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
                    }
                }
            }
        }
        session.reset()
        keyboardView?.setShifted(false)
        keyboardView?.setGboardKarsActive(false)
        updateAutoCaps()
        updateEnterActionAndFieldType(currentInputEditorInfo)
    }

    fun getEnabledLayouts(): List<LekhaniLayoutType> {
        val saved = devicePrefs.getString(LayoutRegistry.PREF_ENABLED_LAYOUTS, null)
        return LayoutRegistry.parseEnabledLayouts(saved)
    }

    fun getSavedLayout(): LekhaniLayoutType {
        val enabledList = getEnabledLayouts()
        val fallback = LayoutRegistry.defaultActiveLayoutForLocale()
        return devicePrefs.getString(PREF_LAYOUT, null)
            ?.let { runCatching { LekhaniLayoutType.valueOf(it) }.getOrNull() }
            ?.takeIf { enabledList.contains(it) }
            ?: (if (enabledList.contains(fallback)) fallback else enabledList.firstOrNull())
            ?: fallback
    }

    fun getEnabledLayoutSlots(): List<LayoutRegistry.LayoutSlot> {
        val base = getEnabledLayouts()
        val slots = ArrayList<LayoutRegistry.LayoutSlot>(base.size + 2)
        for (l in base) {
            slots.add(LayoutRegistry.LayoutSlot(l, isClassicVariant = false))
            if (l == LekhaniLayoutType.AVRO && keyboardPrefs.avroClassicLayoutEnabled) {
                slots.add(LayoutRegistry.LayoutSlot(LekhaniLayoutType.AVRO, isClassicVariant = true))
            } else if (l == LekhaniLayoutType.LPS_PHONETIC && keyboardPrefs.lpsClassicLayoutEnabled) {
                slots.add(LayoutRegistry.LayoutSlot(LekhaniLayoutType.LPS_PHONETIC, isClassicVariant = true))
            }
        }
        return slots
    }

    fun getCurrentLayoutSlot(): LayoutRegistry.LayoutSlot {
        val cur = session.getLayout()
        val isClassic = keyboardPrefs.activeClassicVariant && when (cur) {
            LekhaniLayoutType.AVRO -> keyboardPrefs.avroClassicLayoutEnabled
            LekhaniLayoutType.LPS_PHONETIC -> keyboardPrefs.lpsClassicLayoutEnabled
            else -> false
        }
        return LayoutRegistry.LayoutSlot(cur, isClassicVariant = isClassic)
    }

    private fun syncEnabledLayoutCarousel() {
        val enabledSlots = getEnabledLayoutSlots()
        keyboardView?.enabledLayoutsCount = enabledSlots.size
        keyboardView?.enabledLayoutLabels = enabledSlots.map { slot ->
            val isClassic = slot.isClassicVariant || when (slot.baseType) {
                LekhaniLayoutType.AVRO -> keyboardPrefs.pureAvroMode
                LekhaniLayoutType.LPS_PHONETIC -> keyboardPrefs.lpsClassicMode
                else -> false
            }
            LayoutRegistry.getSpacebarNativeName(slot.baseType, isClassic)
        }
        keyboardView?.enabledLayoutIndex = enabledSlots.indexOf(getCurrentLayoutSlot()).coerceAtLeast(0)
    }

    fun switchLayoutSlot(slot: LayoutRegistry.LayoutSlot, persist: Boolean = true) {
        keyboardPrefs.activeClassicVariant = slot.isClassicVariant
        switchLayoutInternal(slot.baseType, persist = persist, resetClassicVariant = false)
    }

    private fun cycleLayout(direction: Int = 1) {
        val current = getCurrentLayoutSlot()
        val enabled = getEnabledLayoutSlots()
        val currentIndex = enabled.indexOf(current)
        val nextIndex = if (currentIndex >= 0 && enabled.isNotEmpty()) {
            ((currentIndex + direction) % enabled.size + enabled.size) % enabled.size
        } else {
            0
        }
        switchLayoutSlot(enabled[nextIndex])
    }

    private fun showQuickLayoutPicker() {
        val container = modesContainer ?: return
        val minSheetHeight = (240 * resources.displayMetrics.density).toInt()
        val kbHeight = maxOf(keyboardView?.height ?: 0, minSheetHeight)
        quickLayoutPickerComposeView = ImeSheetOverlayHost.ensureQuickLayoutPicker(
            context = this,
            container = container,
            existing = quickLayoutPickerComposeView,
            attachLifecycle = ::attachLifecycleOwner,
            kbHeightPx = kbHeight,
            showFlow = _showQuickLayoutPickerFlow,
            themeFlow = _themeFlow,
            getEnabledSlots = ::getEnabledLayoutSlots,
            getCurrentSlot = ::getCurrentLayoutSlot,
            isEnglish = (keyboardPrefs.uiLanguage == "en"),
            onSelectSlot = { selected ->
                switchLayoutSlot(selected)
                _showQuickLayoutPickerFlow.value = false
                quickLayoutPickerComposeView?.visibility = View.GONE
            },
            onOpenTextEditor = {
                _showQuickLayoutPickerFlow.value = false
                quickLayoutPickerComposeView?.visibility = View.GONE
                setInputViewMode(InputViewMode.TEXT_EDITOR)
            },
            onDismiss = {
                _showQuickLayoutPickerFlow.value = false
                quickLayoutPickerComposeView?.visibility = View.GONE
            },
        )
        applySheetBottomInset(quickLayoutPickerComposeView)
        quickLayoutPickerComposeView?.visibility = View.VISIBLE
        quickLayoutPickerComposeView?.bringToFront()
        _showQuickLayoutPickerFlow.value = true
    }

    // Physical / Bluetooth Hardware Keyboard Integration (Phase 7)

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        // Intercept back key when inside Quick Layout Picker, Emoji or Clipboard view to return to Keyboard
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            if (_showQuickLayoutPickerFlow.value) {
                _showQuickLayoutPickerFlow.value = false
                quickLayoutPickerComposeView?.visibility = View.GONE
                consumedBackOnKeyDown = true
                return true
            }
            if (currentMode == InputViewMode.EMOJI_SEARCH) {
                setInputViewMode(InputViewMode.EMOJI)
                consumedBackOnKeyDown = true
                return true
            }
            if (currentMode != InputViewMode.KEYBOARD) {
                setInputViewMode(InputViewMode.KEYBOARD)
                consumedBackOnKeyDown = true
                return true
            }
            consumedBackOnKeyDown = false
            return super.onKeyDown(keyCode, event)
        }

        // Desktop / Samsung DeX hardware keyboard shortcuts
        if (keyCode == KeyEvent.KEYCODE_SPACE && event.isShiftPressed && !event.isCtrlPressed && !event.isAltPressed) {
            if (isInputViewShown) {
                cycleLayout(1)
                return true
            }
        }
        if (event.isCtrlPressed && !event.isAltPressed) {
            val ic = currentInputConnection
            if (ic != null && HardwareKeyShortcuts.handleCtrlShortcut(keyCode, ic) {
                    ic.finishComposingText()
                    session.reset()
                    preeditShadow = ""
                    rawInputBuffer.clear()
                    clearCandidates()
                }
            ) {
                return true
            }
            return super.onKeyDown(keyCode, event)
        }
        if (event.isAltPressed) {
            if (!event.isCtrlPressed &&
                session.getLayout() == LekhaniLayoutType.LPS_PHONETIC &&
                (keyCode == KeyEvent.KEYCODE_1 || keyCode == KeyEvent.KEYCODE_2)
            ) {
                val cur = _candidateState.value as? CandidateStripState.Candidates
                val activeChips = cur?.lpsChips?.takeIf { it.isNotEmpty() } ?: lastActiveLpsChips
                val targetChip = activeChips.lastOrNull { c -> c.siblings.any { it != c.active } }
                val altIdx = if (keyCode == KeyEvent.KEYCODE_1) 0 else 1
                val sib = targetChip?.siblings?.filter { it != targetChip.active }?.getOrNull(altIdx)
                if (targetChip != null && sib != null) {
                    onLpsChipSelected(targetChip.charIndex.toInt(), sib)
                    return true
                }
            }
            return super.onKeyDown(keyCode, event)
        }

        // Volume key cursor navigation (optional power-user preference)
        val volumeKeyMode = keyboardPrefs.volumeKeyCursorMode
        if (volumeKeyMode != KeyboardPreferences.VolumeKeyCursorMode.DISABLED && isInputViewShown && currentInputConnection != null) {
            when (keyCode) {
                KeyEvent.KEYCODE_VOLUME_UP -> {
                    val delta = if (volumeKeyMode == KeyboardPreferences.VolumeKeyCursorMode.UP_LEFT_DOWN_RIGHT) -1 else 1
                    handleCursorMove(delta)
                    keyboardView?.let { feedbackManager.onTickFeedback(it) }
                    return true
                }
                KeyEvent.KEYCODE_VOLUME_DOWN -> {
                    val delta = if (volumeKeyMode == KeyboardPreferences.VolumeKeyCursorMode.UP_LEFT_DOWN_RIGHT) 1 else -1
                    handleCursorMove(delta)
                    keyboardView?.let { feedbackManager.onTickFeedback(it) }
                    return true
                }
            }
        }

        // Handle physical keyboard input while in Emoji Search mode
        if (currentMode == InputViewMode.EMOJI_SEARCH) {
            if (keyCode == KeyEvent.KEYCODE_DEL) {
                handleEmojiSearchBackspace()
                return true
            }
            if (keyCode == KeyEvent.KEYCODE_SPACE) {
                handleEmojiSearchSpace()
                return true
            }
            if (keyCode == KeyEvent.KEYCODE_ENTER) {
                val cur = _candidateState.value
                if (cur is CandidateStripState.EmojiSearch && cur.emojis.isNotEmpty()) {
                    onCandidateSelected(cur.emojis.first())
                } else {
                    setInputViewMode(InputViewMode.KEYBOARD)
                }
                return true
            }
            val unicode = event.unicodeChar
            if (unicode > 0 && !Character.isISOControl(unicode)) {
                handleEmojiSearchChar(unicode.toChar().toString())
                return true
            }
            return super.onKeyDown(keyCode, event)
        }

        // Do not intercept hardware keys when no editable InputConnection is active,
        // in TYPE_NULL views (terminals/games), or when Meta (Win/Cmd) shortcuts are pressed.
        val editorType = currentInputEditorInfo?.inputType ?: android.text.InputType.TYPE_NULL
        if (currentInputConnection == null ||
            editorType == android.text.InputType.TYPE_NULL ||
            event.isMetaPressed
        ) {
            return super.onKeyDown(keyCode, event)
        }

        // Layout cycle shortcut: Shift + Space
        if (keyCode == KeyEvent.KEYCODE_SPACE && event.isShiftPressed) {
            cycleLayout(1)
            lastConsumedHardwareKeyCode = keyCode
            return true
        }

        when (keyCode) {
            KeyEvent.KEYCODE_DEL -> {
                onBackspace()
                lastConsumedHardwareKeyCode = keyCode
                return true
            }
            KeyEvent.KEYCODE_SPACE -> {
                onSpace()
                lastConsumedHardwareKeyCode = keyCode
                return true
            }
            KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                commitEnter(forceNewline = event.isShiftPressed)
                lastConsumedHardwareKeyCode = keyCode
                return true
            }
        }

        // Process printable characters
        val unicode = event.unicodeChar
        if (unicode > 0 && !Character.isISOControl(unicode)) {
            val charStr = unicode.toChar().toString()
            onKey(charStr)
            lastConsumedHardwareKeyCode = keyCode
            return true
        }

        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            if (consumedBackOnKeyDown) {
                consumedBackOnKeyDown = false
                return true
            }
        }
        if (keyCode != KeyEvent.KEYCODE_UNKNOWN && keyCode == lastConsumedHardwareKeyCode) {
            lastConsumedHardwareKeyCode = KeyEvent.KEYCODE_UNKNOWN
            return true
        }
        if (keyCode == KeyEvent.KEYCODE_SHIFT_LEFT || keyCode == KeyEvent.KEYCODE_SHIFT_RIGHT) {
            keyboardView?.setShifted(false)
        }
        val volumeKeyMode = keyboardPrefs.volumeKeyCursorMode
        if (volumeKeyMode != KeyboardPreferences.VolumeKeyCursorMode.DISABLED && isInputViewShown && currentInputConnection != null) {
            if (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
                return true
            }
        }
        return super.onKeyUp(keyCode, event)
    }

    // Fullscreen mode policy

    /**
     * ALWAYS returns false.
     *
     * The default Android IME behaviour in landscape mode is to take over the
     * entire screen with a "full-screen extract UI" that hides the app content.
     * This is disorienting and breaks context-dependent typing (e.g., replying
     * to a message you can no longer read). Lekhani always overlays as a panel.
     */
    override fun onEvaluateFullscreenMode(): Boolean = false

    override fun onEvaluateInputViewShown(): Boolean {
        super.onEvaluateInputViewShown()
        return true
    }

    // Key processing  (hot path — must not block the main thread)

    /**
     * Checks if the user manually repositioned the cursor away from the active
     * composing text before IPC delivered onUpdateSelection. If so, cleanly
     * finalizes the existing composition at its current location and resets state.
     *
     * Resilient against Chromium WebViews, Jetpack Compose, and Flutter where
     * getTextBeforeCursor() may return only the text preceding the composing span,
     * or where the cursor is placed at the start of the span.
     */
    private fun ensureCursorInComposingRegion(ic: InputConnection) {
        ComposingSessionHelper.ensureCursorInComposingRegion(
            ic = ic,
            isSessionComposing = session.isComposing(),
            preeditShadow = preeditShadow,
            composingCursorTrusted = composingCursorTrusted,
            contextBeforeComposing = contextBeforeComposing,
            cachedSurroundingContext = cachedSurroundingContext,
            onCursorJumpedAway = {
                session.reset()
                preeditShadow = ""
                composingCursorTrusted = false
                contextBeforeComposing = ""
                rawInputBuffer.clear()
                clearCandidates()
                clearUndo()
            },
        )
    }

    /**
     * Checks if a key token is a character that contributes to an Avro phonetic composing word.
     */
    private fun isAvroPhoneticKey(keyToken: String): Boolean {
        if (keyToken.length != 1) return false
        val c = keyToken[0]
        return (c in 'a'..'z') || (c in 'A'..'Z') || (c in '0'..'9') || c == ':' || c == '^' || c == '`' || c == '\'' || c == '-' || c == '+' || c == '\\'
    }

    /**
     * Processes a key from the Kotlin keyboard view layer.
     *
     * Called by [KeyboardCanvasView] (Phase 3) for every tap / long-press.
     * This method runs on the main thread and must complete in < 3 ms.
     *
     * The Rust session handles zero-allocation processing internally; we only
     * interact with [InputConnection] here (which involves Binder IPC, but
     * that is unavoidable at the Android layer).
     */
    fun onKey(keyToken: String) {
        // Never block the main UI thread waiting on cold-boot asset installation.
        // Fall through to direct raw commit until the Rust engine finishes loading.
        if (assetsReadyLatch.count > 0L) {
            currentInputConnection?.commitText(keyToken, 1)
            return
        }
        // User is now typing the next word — cancel any pending idle Avro strip inspection.
        avroStripJob?.cancel()
        suppressNextWordAfterCommit = false
        if (_candidateState.value is CandidateStripState.RetroCorrectionChip) {
            session.recordRetroCorrectionDismissed(false)
        }
        clearUndo()
        isQuickChipDismissed = true
        val ic = currentInputConnection ?: return
        ensureCursorInComposingRegion(ic)

        // 0. Selection-aware text replacement:
        // If text is selected in the target editor, typing any key immediately overwrites the selection
        val hasSelection = (currentSelStart != currentSelEnd && currentSelStart >= 0 && currentSelEnd >= 0)
        if (hasSelection) {
            ic.commitText("", 1)
            session.reset()
            preeditShadow = ""
            rawInputBuffer.clear()
            activeInspectedWord = null
            currentSelStart = -1
            currentSelEnd = -1
            clearCandidates()
        }

        // 0a. Smart Punctuation Spacing Auto-Collapse:
        // If a word was just committed with a trailing space and the user taps punctuation within 2.5s,
        // absorb the preceding space and cleanly attach the punctuation.
        if (!session.isComposing() && preeditShadow.isEmpty() &&
            keyboardPrefs.smartPunctuationSpacing &&
            keyToken.length == 1 && keyToken[0] in SMART_PUNCTUATION_CHARS
        ) {
            val now = android.os.SystemClock.uptimeMillis()
            if (now - lastCommitWithTrailingSpaceTime <= 2500) {
                // Rely on shadowed surrounding context instead of synchronous Binder IPC in onKey().
                val endsWithSpace = cachedSurroundingContext.endsWith(' ')
                if (endsWithSpace) {
                    ic.beginBatchEdit()
                    try {
                        ic.deleteSurroundingText(1, 0)
                        val insertText = if (keyToken in listOf("।", "॥", ",", ";", ":", "!", "?")) "$keyToken " else keyToken
                        ic.commitText(insertText, 1)
                    } finally {
                        ic.endBatchEdit()
                    }
                    lastCommitWithTrailingSpaceTime = 0L
                    refreshSurroundingContext()
                    return
                }
            }
        }

        // 0b. Orphan Vowel Kar & Diacritic Healing:
        // When deleting a base consonant leaves an orphan vowel kar right after the cursor (e.g. '|ান'),
        // typing a new consonant key seamlessly absorbs the orphan kar and fuses them (e.g. 'p' + 'া' -> 'পা' + 'ন' = 'পান').
        // Gate Binder IPC behind composing/layout check so active typing does zero synchronous IPC.
        if (!session.isComposing() && preeditShadow.isEmpty() &&
            activeInspectedWord != null &&
            session.getLayout() == LekhaniLayoutType.AVRO &&
            !isCurrentFieldPrivate && isAvroPhoneticKey(keyToken)
        ) {
            val charAfter = cachedAfterContext.firstOrNull()
            if (charAfter != null && charAfter in BENGALI_VOWEL_KARS) {
            val mappedVowel = BENGALI_VOWEL_KARS[charAfter] ?: ""
            val isConsonant = keyToken.length == 1 && keyToken[0].lowercaseChar() !in listOf('a', 'e', 'i', 'o', 'u')
            if (mappedVowel.isNotEmpty() && isConsonant) {
                ic.deleteSurroundingText(0, 1)
                if (cachedAfterContext.isNotEmpty()) {
                    cachedAfterContext = cachedAfterContext.substring(1)
                }
                rawInputBuffer.clear()
                rawInputBuffer.append(keyToken).append(mappedVowel)
                session.reset()
                val immediateBefore = cachedSurroundingContext
                if (immediateBefore.isNotEmpty()) {
                    session.setContext(immediateBefore)
                }
                var result: com.lekhani.android.ffi.TypingResult? = null
                for (i in 0 until rawInputBuffer.length) {
                    result = session.processKey(rawInputBuffer[i].toString())
                }
                if (result != null) {
                    preeditShadow = result.preedit
                    setComposingTextSafe(ic, result.preedit)
                    publishCandidates(result.candidates)
                }
                return
            }
            }
        }

        if (!session.isComposing() && session.getLayout() == LekhaniLayoutType.AVRO && !isCurrentFieldPrivate) {
            val plan = avroInspectionCoordinator.prepareDynamicRecomposition(keyToken, ic)
            if (plan != null) {
                rawInputBuffer.clear()
                rawInputBuffer.append(plan.fullRawText)

                session.reset()
                val immediateBefore = try {
                    ic.getTextBeforeCursor(CONTEXT_CHAR_LIMIT, 0)?.toString()
                } catch (_: Exception) { null }
                if (!immediateBefore.isNullOrEmpty()) {
                    session.setContext(immediateBefore)
                }

                var result: com.lekhani.android.ffi.TypingResult? = null
                for (i in 0 until rawInputBuffer.length) {
                    result = session.processKey(rawInputBuffer[i].toString())
                }

                if (result != null) {
                    result.commitText?.let { commitTxt ->
                        ic.commitText(commitTxt, 1)
                        preeditShadow = ""
                        rawInputBuffer.clear()
                        publishCandidates(result.candidates)
                    } ?: run {
                        preeditShadow = result.preedit
                        setComposingTextSafe(ic, result.preedit)
                        publishCandidates(result.candidates)
                    }
                }
                refreshSurroundingContext()
                updateAutoCaps()
                return
            }
            activeInspectedWord = null
            clearCandidates()
        } else if (activeInspectedWord != null && !session.isComposing()) {
            activeInspectedWord = null
            clearCandidates()
        }

        if (!session.isComposing() && preeditShadow.isEmpty()) {
            rawInputBuffer.clear()
        }
        rawInputBuffer.append(keyToken)

        // Ensure the English dictionary is loaded, but never block the main thread.
        // The check itself is fast (boolean read); the actual load is dispatched to IO only
        // when the dict is missing, which is rare (once per session after layout switch).
        if (session.getLayout() == LekhaniLayoutType.ENGLISH && !isEnglishDictLoaded) {
            serviceScope.launch(Dispatchers.IO) { ensureEnglishDictionaryLoaded() }
        }

        // If not actively composing, push shadowed preceding context without blocking on
        // synchronous Binder IPC (cachedSurroundingContext is refreshed on onUpdateSelection/commits).
        if (!session.isComposing() && preeditShadow.isEmpty()) {
            val immediateBefore = ComposingSessionHelper.safeTakeLastForFfi(cachedSurroundingContext, 64)
            if (immediateBefore.isNotEmpty()) {
                session.setContext(immediateBefore)
            }
            contextBeforeComposing = immediateBefore
        }

        val touch = lastTouchCoordinates
        lastTouchCoordinates = null
        val isNumericLayerActive = isNumericMode || isNumericFieldMode || isPhoneDialpadMode || isPinOnlyFieldMode || isDateTimeFieldMode
        val result = try {
            android.os.Trace.beginSection("lekhani.rust_process_key")
            try {
                if (touch != null && !isNumericLayerActive) {
                    session.processKeyWithTouch(keyToken, touch.first, touch.second)
                } else {
                    session.processKey(keyToken)
                }
            } finally {
                android.os.Trace.endSection()
            }
        } catch (e: LekhaniException) {
            Log.e(TAG, "processKey error: $e")
            return
        }

        if (keyToken == "্" && keyboardPrefs.isHasantaHapticActive(session.getLayout())) {
            keyboardView?.let { feedbackManager.onTickFeedback(it) }
        }

        updateGboardDynamicRow(keyToken)

        result.commitText?.let { rawText ->
            val textBefore = ComposingSessionHelper.safeTakeLastForFfi(
                cachedSurroundingContext,
                4,
            )
            when (val punctResult = SmartPunctuationCoordinator.processCommit(
                rawText = rawText,
                textBefore = textBefore,
                isUrlOrEmailOrNumeric = isUrlOrEmailOrNumericField(),
                isEnglish = (session.getLayout() == LekhaniLayoutType.ENGLISH),
            )) {
                is SmartPunctuationCoordinator.PunctuationResult.Replace -> {
                    ic.beginBatchEdit()
                    try {
                        lastComposingMutationTimeMs = android.os.SystemClock.uptimeMillis()
                        ic.deleteSurroundingText(punctResult.deleteLength, 0)
                        ic.commitText(punctResult.textToCommit, 1)
                        updateCachedContextAfterCommit(punctResult.textToCommit, deleteBefore = punctResult.deleteLength)
                        preeditShadow = ""
                        contextBeforeComposing = ""
                        rawInputBuffer.clear()
                        lastAutoDariCommitTime = 0L
                    } finally {
                        ic.endBatchEdit()
                    }
                    updateAutoCaps()
                    return
                }
                is SmartPunctuationCoordinator.PunctuationResult.Commit -> {
                    lastAutoDariCommitTime = if (punctResult.isDari) android.os.SystemClock.uptimeMillis() else 0L
                    if (punctResult.finalText.endsWith(" ")) {
                        lastCommitWithTrailingSpaceTime = android.os.SystemClock.uptimeMillis()
                    }
                    ic.beginBatchEdit()
                    try {
                        lastComposingMutationTimeMs = android.os.SystemClock.uptimeMillis()
                        if (punctResult.shouldDeletePrecedingSpace) {
                            ic.deleteSurroundingText(1, 0)
                        }
                        ic.commitText(punctResult.finalText, 1)
                        updateCachedContextAfterCommit(
                            punctResult.finalText,
                            deleteBefore = if (punctResult.shouldDeletePrecedingSpace) 1 else 0,
                        )
                        preeditShadow = ""
                        contextBeforeComposing = ""
                        rawInputBuffer.clear()
                    } finally {
                        ic.endBatchEdit()
                    }
                    updateAutoCaps()
                }
                is SmartPunctuationCoordinator.PunctuationResult.PassThrough -> {
                    lastAutoDariCommitTime = 0L
                    if (punctResult.text.endsWith(" ")) {
                        lastCommitWithTrailingSpaceTime = android.os.SystemClock.uptimeMillis()
                    }
                    ic.beginBatchEdit()
                    try {
                        lastComposingMutationTimeMs = android.os.SystemClock.uptimeMillis()
                        ic.commitText(punctResult.text, 1)
                        updateCachedContextAfterCommit(punctResult.text)
                        preeditShadow = ""
                        contextBeforeComposing = ""
                        rawInputBuffer.clear()
                    } finally {
                        ic.endBatchEdit()
                    }
                    updateAutoCaps()
                }
            }

            updateAutoCaps()

            // Publish next-word candidates immediately if the engine returned them,
            // so the strip cross-fades instead of collapsing then re-expanding (jitter fix).
            if (result.candidates.isNotEmpty()) {
                publishCandidates(result.candidates)
            } else {
                clearCandidates()
            }
        } ?: run {
            // Probaho 2.0 Micro-Haptics: tactile tick when a Kar auto-promotes to an independent vowel
            if (session.getLayout() == LekhaniLayoutType.PROBAHO &&
                keyToken.length == 1 && keyToken[0] in '\u09BE'..'\u09CC' &&
                result.preedit.isNotEmpty() && result.preedit.last() in '\u0985'..'\u0994'
            ) {
                keyboardView?.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
            }
            setComposingTextSafe(ic, result.preedit)
            publishCandidates(result.candidates)
        }
    }

    /**
     * Handles the Backspace key.
     * If the composing buffer is non-empty, delegates to the Rust engine for
     * grapheme-cluster-aware deletion. Otherwise sends a raw KEYCODE_DEL to
     * the InputConnection so the target app deletes its own preceding character.
     */
    fun onBackspace() {
        val ic = currentInputConnection ?: return
        ensureCursorInComposingRegion(ic)
        isQuickChipDismissed = true
        // Backspacing into a committed word should show its English preview.
        suppressNextWordAfterCommit = false

        // 0. Frictionless Backspace Undo:
        // If Spacebar just performed an auto-substitution or word transformation,
        // tapping Backspace within 2.5 seconds reverts the commit and restores the raw input / pre-edit!
        val activeUndo = undoController.activeUndoInfo
        if (activeUndo != null && !session.isComposing()) {
            val textBefore = try { icDispatcher.getTextBeforeCursor(activeUndo.committedText.length + 2, 0)?.toString() } catch (_: Exception) { null }
            if (textBefore != null && textBefore.endsWith(activeUndo.committedText)) {
                onUndoCommit(activeUndo)
                return
            }
        }

        val doubleSpaceRevert = pendingDoubleSpaceRevert
        if (doubleSpaceRevert != null && !session.isComposing()) {
            val textBefore = try { icDispatcher.getTextBeforeCursor(doubleSpaceRevert.length + 2, 0)?.toString() } catch (_: Exception) { null }
            if (textBefore != null && textBefore.endsWith(doubleSpaceRevert)) {
                pendingDoubleSpaceRevert = null
                lastSpaceTapTime = 0L
                icDispatcher.withBatchEdit {
                    it.deleteSurroundingText(doubleSpaceRevert.length, 0)
                    it.commitText(" ", 1)
                }
                refreshSurroundingContext()
                updateAutoCaps()
                return
            }
        }

        clearUndo()

        // 1. If text is selected in the target app, delete the selection immediately.
        // Prefer the tracked cursor positions (zero cost) over getSelectedText() which is a
        // synchronous Binder IPC call that can block 20+ ms on React Native / Flutter apps.
        val hasSelection = (currentSelStart != currentSelEnd && currentSelStart >= 0 && currentSelEnd >= 0)
        if (hasSelection) {
            rawInputBuffer.clear()
            if (session.isComposing()) {
                session.reset()
                preeditShadow = ""
                contextBeforeComposing = ""
            }
            ic.finishComposingText()
            ic.commitText("", 1)
            currentSelStart = -1
            currentSelEnd = -1
            if (session.getLayout() == LekhaniLayoutType.GBOARD) {
                keyboardView?.setGboardKarsActive(false)
            }
            clearCandidates()
            return
        }

        // 2. If composing buffer is non-empty, delegate to Rust engine
        if (session.isComposing()) {
            val result = try {
                session.handleBackspace()
            } catch (e: LekhaniException) {
                Log.e(TAG, "handleBackspace error: $e")
                return
            }
            if (rawInputBuffer.isNotEmpty()) {
                val len = rawInputBuffer.length
                val delCount = if (len >= 2 && Character.isSurrogatePair(rawInputBuffer[len - 2], rawInputBuffer[len - 1])) 2 else 1
                rawInputBuffer.setLength(len - delCount)
            }
            setComposingTextSafe(ic, result.preedit)
            if (result.preedit.isEmpty()) {
                preeditShadow = ""
                rawInputBuffer.clear()
                clearCandidates()
                if (session.getLayout() == LekhaniLayoutType.GBOARD) {
                    keyboardView?.setGboardKarsActive(false)
                }
            } else {
                publishCandidates(result.candidates)
                if (session.getLayout() == LekhaniLayoutType.GBOARD) {
                    updateGboardDynamicRowOnBackspace(result.preedit)
                }
            }
        } else {
            rawInputBuffer.clear()
            val now = android.os.SystemClock.uptimeMillis()
            val inspected = avroInspectionCoordinator.activeInspectedWord
            val isRecentlyCommitted = (now - lastCommittedWordTime <= 3500L) &&
                (inspected != null && avroHistory.lastCommittedWord != null && avroHistory.lastCommittedWord == inspected.word)

            val reopenPlan = if (
                currentMode != InputViewMode.EMOJI &&
                session.getLayout() == LekhaniLayoutType.AVRO &&
                !isCurrentFieldPrivate
            ) {
                avroInspectionCoordinator.prepareBackspaceReopening(ic, isRecentlyCommitted = isRecentlyCommitted)
            } else null
            if (reopenPlan != null) {
                lastCommittedWordTime = 0L
                avroHistory.clearLast()
                rawInputBuffer.clear()
                session.reset()
                val rawToReopen = reopenPlan.rawToReopen
                if (rawToReopen.isNotEmpty()) {
                    rawInputBuffer.append(rawToReopen)
                    val immediateBefore = cachedSurroundingContext
                    if (immediateBefore.isNotEmpty()) {
                        session.setContext(immediateBefore)
                    }
                    var result: com.lekhani.android.ffi.TypingResult? = null
                    for (i in 0 until rawInputBuffer.length) {
                        result = session.processKey(rawInputBuffer[i].toString())
                    }
                    if (result != null) {
                        preeditShadow = result.preedit
                        setComposingTextSafe(ic, result.preedit)
                        publishCandidates(result.candidates)
                    }
                } else {
                    preeditShadow = ""
                    clearCandidates()
                }
                refreshSurroundingContext()
                updateAutoCaps()
                return
            }

            activeInspectedWord = null
            // 3. Notify session to trigger rapid-undo mistake penalization (<1500 ms)
            try {
                session.handleBackspace()
            } catch (_: Exception) {}

            // 4. Script-aware character & emoji backspace (never destroys whole word or duplicates letters)
            handleScriptAwareBackspace(ic)
            if (session.getLayout() == LekhaniLayoutType.GBOARD) {
                val before = cachedSurroundingContext.dropLast(1).takeLast(2)
                updateGboardDynamicRowOnBackspace(before)
            }
            val isPhoneticInspectable = (session.getLayout() == LekhaniLayoutType.AVRO || session.getLayout() == LekhaniLayoutType.LPS_PHONETIC) && !isCurrentFieldPrivate
            if (!isPhoneticInspectable) {
                clearCandidates()
            }
            updateAutoCaps()

            // Update candidate strip with English preview & alternatives for word at cursor in Avro/LPS mode
            if (isPhoneticInspectable) {
                updateAvroStripForWordAtCursor(ic)
            }
        }
    }

    /**
     * Deletes the preceding character or surrogate pair (emoji).
     * Preserves script integrity by deleting atomic characters/kars individually
     * (e.g. 'লকে' + backspace leaves 'লক') rather than deleting entire [consonant + vowel kar] clusters.
     */
    private fun handleScriptAwareBackspace(ic: InputConnection) {
        // Smart Reversion: If user typed '.' which auto-converted to '। ',
        // tapping Backspace within 2.5 seconds reverts '। ' back to '.'
        if (lastAutoDariCommitTime > 0 && (android.os.SystemClock.uptimeMillis() - lastAutoDariCommitTime <= 2500)) {
            val textBeforeDari = try { ic.getTextBeforeCursor(3, 0)?.toString() } catch (_: Exception) { null }
            if (textBeforeDari != null && (textBeforeDari.endsWith("। ") || textBeforeDari.endsWith("।"))) {
                val delLen = if (textBeforeDari.endsWith("। ")) 2 else 1
                ic.deleteSurroundingText(delLen, 0)
                ic.commitText(".", 1)
                lastAutoDariCommitTime = 0L
                return
            }
        }
        lastAutoDariCommitTime = 0L

        // On API 24+, prefer deleteSurroundingTextInCodePoints to natively handle surrogate pairs and emojis
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
            val handledInCodePoints = try {
                ic.deleteSurroundingTextInCodePoints(1, 0)
            } catch (_: Exception) {
                false
            }
            if (handledInCodePoints) {
                if (cachedSurroundingContext.isNotEmpty()) {
                    val lastCp = cachedSurroundingContext.codePointBefore(cachedSurroundingContext.length)
                    cachedSurroundingContext = cachedSurroundingContext.dropLast(Character.charCount(lastCp))
                }
                return
            }
        }

        val textBefore = try {
            ic.getTextBeforeCursor(4, 0)?.toString()
        } catch (_: Exception) {
            null
        }

        if (textBefore.isNullOrEmpty()) {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
            return
        }

        val len = textBefore.length
        val lastChar = textBefore[len - 1]
        // Delete 2 code units only if the previous character is a valid UTF-16 surrogate pair (emoji)
        val deleteChars = if (Character.isLowSurrogate(lastChar) && len >= 2 && Character.isHighSurrogate(textBefore[len - 2])) 2 else 1

        val handled = try {
            ic.deleteSurroundingText(deleteChars, 0)
        } catch (_: Exception) {
            false
        }
        if (!handled) {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
        }
    }

    /**
     * Handles the Spacebar key.
     * Commits the current composing buffer (NFC-normalized + space appended).
     */
    fun onSpace() {
        keyboardView?.setGboardKarsActive(false)
        isQuickChipDismissed = true
        val ic = currentInputConnection ?: return

        if (currentMode == InputViewMode.EMOJI) {
            finalizeComposingTextBeforeOverlay()
            lastComposingMutationTimeMs = android.os.SystemClock.uptimeMillis()
            ic.commitText(" ", 1)
            refreshSurroundingContext()
            return
        }

        // 0. Double-tap space shortcut: insert Bengali Dāṛi ("। ") or English period (". ")
        val wasComposing = session.isComposing()
        val now = android.os.SystemClock.uptimeMillis()
        val textBefore = if (!wasComposing && (now - lastSpaceTapTime) in 1L..600L) {
            try { ic.getTextBeforeCursor(6, 0)?.toString() } catch (_: Exception) { null }
        } else {
            null
        }
        val doubleSpaceShortcut = SmartPunctuationCoordinator.resolveDoubleSpaceShortcut(
            textBefore = textBefore,
            isEnglish = (session.getLayout() == LekhaniLayoutType.ENGLISH),
            doubleSpaceDariEnabled = keyboardPrefs.doubleSpaceDariEnabled,
            isComposing = wasComposing,
            isUrlOrEmailOrNumeric = isUrlOrEmailOrNumericField(),
            timeDeltaMs = (now - lastSpaceTapTime)
        )
        if (doubleSpaceShortcut != null) {
            icDispatcher.withBatchEdit {
                it.deleteSurroundingText(1, 0)
                it.commitText(doubleSpaceShortcut, 1)
            }
            lastSpaceTapTime = 0L
            clearUndo()
            pendingDoubleSpaceRevert = doubleSpaceShortcut
            refreshSurroundingContext()
            updateAutoCaps()
            if (isNumericMode && !isNumericFieldMode) {
                restoreAlphaKeyboard()
            }
            return
        }
        // Only arm double-space-to-period after a standalone space, not after committing a composing word
        lastSpaceTapTime = if (wasComposing) 0L else now

        if (activeInspectedWord != null && !session.isComposing()) {
            activeInspectedWord = null
            clearCandidates()
        }

        val candState = _candidateState.value as? CandidateStripState.Candidates
        val activePrimary = candState?.items?.firstOrNull { it.isPrimary }?.text

        clearUndo()
        ensureCursorInComposingRegion(ic)

        val originalRaw = rawInputBuffer.toString()
        val preeditBeforeSpace = preeditShadow
        rawInputBuffer.clear()

        val currentLayout = session.getLayout()
        val isPhoneticOrEnglish = currentLayout == LekhaniLayoutType.AVRO ||
            currentLayout == LekhaniLayoutType.ENGLISH
        val autoCommitAllowed = keyboardPrefs.spacebarAutocompleteEnabled &&
            !lastInputWasHardwareKey &&
            (currentLayout != LekhaniLayoutType.ENGLISH || keyboardPrefs.isAutocorrectActive(LekhaniLayoutType.ENGLISH))
        val chosenForSpace = if (autoCommitAllowed && activePrimary != null && !activePrimary.startsWith("=") && isPhoneticOrEnglish) {
            activePrimary
        } else {
            null
        }

        val result = try {
            if (chosenForSpace != null) {
                session.handleSpaceWithChoice(chosenForSpace)
            } else {
                session.handleSpace()
            }
        } catch (e: LekhaniException) {
            Log.e(TAG, "handleSpace error: $e")
            return
        }

        result.commitText?.let { text ->
            ic.beginBatchEdit()
            try {
                lastComposingMutationTimeMs = android.os.SystemClock.uptimeMillis()
                ic.commitText(text, 1)
                preeditShadow = ""
                contextBeforeComposing = ""
            } finally {
                ic.endBatchEdit()
            }

            val trimmedCommitted = text.trim()
            val isAvro = session.getLayout() == LekhaniLayoutType.AVRO
            if (isAvro && originalRaw.isNotBlank()) {
                avroHistory.record(trimmedCommitted, originalRaw, withSpace = text.endsWith(" "))
                lastCommittedWordTime = android.os.SystemClock.uptimeMillis()
            }
            val isEnglish = session.getLayout() == LekhaniLayoutType.ENGLISH
            val pureAvro = if (isAvro && originalRaw.isNotBlank()) {
                try {
                    session.transliteratePureAvro(originalRaw)
                } catch (_: Exception) {
                    null
                }
            } else null

            val candidateOriginal = when {
                isAvro && pureAvro != null && pureAvro != trimmedCommitted -> pureAvro
                preeditBeforeSpace.isNotEmpty() && preeditBeforeSpace != trimmedCommitted -> preeditBeforeSpace
                isEnglish && originalRaw.isNotEmpty() && originalRaw != trimmedCommitted -> originalRaw
                else -> null
            }
            val undo = if (candidateOriginal != null && candidateOriginal.isNotBlank()) {
                UndoInfo(originalText = candidateOriginal, committedText = text)
            } else null

            if (undo != null) {
                undoController.setUndo(undo)
            } else {
                undoController.clear()
            }

            val currentBefore = cachedSurroundingContext
            if (text.endsWith(" ")) {
                lastCommitWithTrailingSpaceTime = android.os.SystemClock.uptimeMillis()
            }

            if (result.candidates.isNotEmpty()) {
                lastPredictedContext = currentBefore.trimEnd()
                publishCandidates(result.candidates, undo = undo)
            } else if (undo != null) {
                lastPredictedContext = ""
                scheduleUndoExpiry()
                _candidateState.value = CandidateStripState.Undo(undo)
                updateCandidatesVisibility()
            } else {
                // Do NOT poison lastPredictedContext before refreshSurroundingContext() runs,
                // otherwise post-space next-word predictions get silently skipped as "already shown".
                lastPredictedContext = ""
                clearCandidates()
            }
        }

        // After committing a word, refresh surrounding context for AI scorer
        refreshSurroundingContext()
        updateAutoCaps()

        // Auto-return to letters from numbers/symbols on Spacebar (standard Gboard/iOS convention)
        if (isNumericMode && !isNumericFieldMode) {
            restoreAlphaKeyboard()
        }
    }

    /**
     * Commits the pure deterministic Avro transliteration (Slot 2 / Force Avro),
     * bypassing all dictionary overrides, common words, and typo corrections.
     */
    private fun commitForceAvro() {
        val candState = _candidateState.value as? CandidateStripState.Candidates
        // In the Three-Track model: slot 0 = English escape hatch, slot 1 = AI primary, slot 2 = Force Avro def
        val forceCand = candState?.items?.getOrNull(2)?.text
            ?: candState?.items?.getOrNull(1)?.text
            ?: preeditShadow
        if (!forceCand.isNullOrBlank() && !forceCand.startsWith("=")) {
            onCandidateSelected(forceCand)
        } else {
            onSpace()
        }
    }

    /**
     * Handles Glide / Gesture typing swipe completion.
     * Decodes the visited key path through the native Rust engine, commits the top
     * word, and exposes candidate alternatives to the candidate strip.
     */
    fun handleGlideGesture(keys: List<String>) {
        if (keys.isEmpty()) return
        if (isCurrentFieldPrivate || isCurrentFieldLearningFrozen) return
        if (currentMode == InputViewMode.EMOJI_SEARCH) return
        clearUndo()
        val ic = currentInputConnection ?: return

        // Finalize any active composing word before decoding a new glided word
        if (session.isComposing() || preeditShadow.isNotEmpty()) {
            commitActiveComposingText()
            ic.commitText(" ", 1)
        } else {
            rawInputBuffer.clear()
        }

        val result = try {
            session.decodeGlide(keys)
        } catch (e: LekhaniException) {
            Log.e(TAG, "decodeGlide error: $e")
            return
        }

        result.commitText?.let { text ->
            ic.beginBatchEdit()
            try {
                lastComposingMutationTimeMs = android.os.SystemClock.uptimeMillis()
                ic.commitText(text, 1)
                preeditShadow = ""
                if (text.endsWith(" ")) {
                    lastCommitWithTrailingSpaceTime = android.os.SystemClock.uptimeMillis()
                }
            } finally {
                ic.endBatchEdit()
            }
            if (result.candidates.isNotEmpty()) {
                publishCandidates(result.candidates)
            } else {
                clearCandidates()
            }
        } ?: run {
            setComposingTextSafe(ic, result.preedit)
            publishCandidates(result.candidates)
        }

        refreshSurroundingContext()
        updateAutoCaps()
    }

    /**
     * Commits a candidate selected from the strip.
     * Clears composing state and commits the NFC-normalized candidate + space.
     */
    fun onCandidateSelected(candidate: String) {
        clearUndo()
        val originalRaw = rawInputBuffer.toString()
        rawInputBuffer.clear()
        if (currentMode == InputViewMode.EMOJI_SEARCH) {
            finalizeComposingTextBeforeOverlay()
            lastComposingMutationTimeMs = android.os.SystemClock.uptimeMillis()
            currentInputConnection?.commitText(candidate, 1)
            recentsManager.addRecent(candidate)
            return
        }

        val ic = currentInputConnection ?: return

        // 1. QuickChip quick-paste selection
        if (_candidateState.value is CandidateStripState.QuickChip) {
            finalizeComposingTextBeforeOverlay()
            lastComposingMutationTimeMs = android.os.SystemClock.uptimeMillis()
            ic.commitText(candidate, 1)
            isQuickChipDismissed = true
            clearCandidates()
            refreshSurroundingContext()
            return
        }

        // 2. Inline contextual emoji selection
        if (EmojiData.isEmoji(candidate)) {
            ic.beginBatchEdit()
            try {
                lastComposingMutationTimeMs = android.os.SystemClock.uptimeMillis()
                if (session.isComposing() || preeditShadow.isNotEmpty()) {
                    ic.finishComposingText()
                    session.reset()
                    preeditShadow = ""
                    contextBeforeComposing = ""
                }
                ic.commitText("$candidate ", 1)
            } finally {
                ic.endBatchEdit()
            }
            recentsManager.addRecent(candidate)
            clearCandidates()
            refreshSurroundingContext()
            return
        }

        // 3. Math evaluation prefix stripping ("= 750" → "750")
        val actualCandidate = if (candidate.startsWith("= ")) candidate.substring(2) else candidate
        if (session.getLayout() == LekhaniLayoutType.AVRO && originalRaw.isNotBlank()) {
            avroHistory.record(actualCandidate, originalRaw, withSpace = false)
            lastCommittedWordTime = android.os.SystemClock.uptimeMillis()
        }

        // 3a. Inspected word replacement (when user tapped candidate strip for a word at cursor)
        if (!session.isComposing()) {
            val commitRes = avroInspectionCoordinator.commitCandidateForInspectedWord(
                actualCandidate,
                ic,
                cachedAfterContext = cachedAfterContext,
            )
            if (commitRes != null) {
                preeditShadow = ""
                if (commitRes.textCommitted.endsWith(" ")) {
                    lastCommitWithTrailingSpaceTime = android.os.SystemClock.uptimeMillis()
                }
                if (session.getLayout() == LekhaniLayoutType.AVRO && commitRes.rawPhonetic.isNotBlank()) {
                    avroHistory.record(actualCandidate, commitRes.rawPhonetic, withSpace = commitRes.textCommitted.endsWith(" "))
                    lastCommittedWordTime = android.os.SystemClock.uptimeMillis()
                }
                refreshSurroundingContext()
                updateAutoCaps()
                updateAvroStripForWordAtCursor(ic)
                return
            }
        }

        val result = try {
            session.selectCandidate(actualCandidate)
        } catch (e: LekhaniException) {
            Log.e(TAG, "selectCandidate error: $e")
            return
        }

        val charAfter = cachedAfterContext.firstOrNull()
        val shouldOmitTrailingSpace = keyboardPrefs.smartPunctuationSpacing && charAfter != null && charAfter in SMART_PUNCTUATION_CHARS

        result.commitText?.let { text ->
            val finalText = if (shouldOmitTrailingSpace && text.endsWith(" ")) text.trimEnd() else text
            ic.beginBatchEdit()
            try {
                lastComposingMutationTimeMs = android.os.SystemClock.uptimeMillis()
                ic.commitText(finalText, 1)
                preeditShadow = ""
                if (finalText.endsWith(" ")) {
                    lastCommitWithTrailingSpaceTime = android.os.SystemClock.uptimeMillis()
                }
            } finally {
                ic.endBatchEdit()
            }

            val currentBefore = updateCachedContextAfterCommit(finalText)

            if (result.candidates.isNotEmpty()) {
                lastPredictedContext = currentBefore.trimEnd()
                publishCandidates(result.candidates)
            } else if (keyboardPrefs.isNextWordActive(session.getLayout())) {
                val nextWords = try {
                    session.predictNextWords(5u)
                } catch (_: Exception) {
                    emptyList()
                }
                if (nextWords.isNotEmpty()) {
                    lastPredictedContext = currentBefore.trimEnd()
                    publishCandidates(nextWords, annotateHomophones = false)
                } else {
                    lastPredictedContext = ""
                    clearCandidates()
                }
            } else {
                lastPredictedContext = ""
                clearCandidates()
            }
        } ?: run {
            // In-flight conjunct candidate substitution on fixed layouts (e.g. আচ্ + চ্ছ -> আচ্ছ).
            // Keeps composition active so typist can continue typing subsequent vowels/kars (e.g. + া -> আচ্ছা).
            setComposingTextSafe(ic, result.preedit)
            rawInputBuffer.clear()
            rawInputBuffer.append(result.preedit)
            updateGboardDynamicRowOnBackspace(result.preedit)
            if (result.candidates.isNotEmpty()) {
                publishCandidates(result.candidates)
            } else {
                clearCandidates()
            }
        }

        refreshSurroundingContext()
        updateAutoCaps()
    }

    /**
     * Disambiguates an in-flight LPS letter chip without committing or inserting a trailing space.
     * Keeps composition active with the cursor at the end of the composing word.
     */
    fun onLpsChipSelected(charIndex: Int, replacement: String) {
        clearUndo()
        lastActiveLpsChips = emptyList()
        val ic = currentInputConnection ?: return
        if (!session.isComposing()) {
            val inspected = avroInspectionCoordinator.activeInspectedWord
            if (inspected != null) {
                val word = inspected.word
                val cpCount = word.codePointCount(0, word.length)
                if (charIndex in 0 until cpCount) {
                    val startUtf16 = word.offsetByCodePoints(0, charIndex)
                    val endUtf16 = word.offsetByCodePoints(startUtf16, 1)
                    val updated = word.substring(0, startUtf16) +
                        replacement +
                        word.substring(endUtf16)
                    val commitRes = avroInspectionCoordinator.commitCandidateForInspectedWord(
                        updated,
                        ic,
                        cachedAfterContext = cachedAfterContext,
                    )
                    if (commitRes != null) {
                        preeditShadow = ""
                        refreshSurroundingContext()
                        updateAutoCaps()
                        // User explicitly picked a letter chip on an inspected word — clear the
                        // strip instead of immediately re-running Smart AI to fight their edit.
                        clearCandidates()
                        return
                    }
                }
            }
        }
        val result = try {
            session.applyLpsLetterChip(charIndex.toUInt(), replacement)
        } catch (e: LekhaniException) {
            Log.e(TAG, "applyLpsLetterChip error: $e")
            return
        }

        setComposingTextSafe(ic, result.preedit)
        rawInputBuffer.clear()
        rawInputBuffer.append(session.getComposingBuffer())
        if (result.candidates.isNotEmpty()) {
            publishCandidates(result.candidates)
        } else {
            clearCandidates()
        }
    }

    /**
     * Commits any active composing word before switching layouts or modes.
     * Selects the active primary candidate (or current preedit) so that in-flight
     * words are cleanly finalized into the document instead of discarded.
     */
    private fun commitActiveComposingText() {
        if (!session.isComposing() && preeditShadow.isEmpty() && rawInputBuffer.isEmpty()) {
            return
        }
        val ic = currentInputConnection ?: return
        val candState = _candidateState.value as? CandidateStripState.Candidates
        val activePrimary = candState?.items?.firstOrNull { it.isPrimary }?.text
        val isPhonetic = session.getLayout() == LekhaniLayoutType.AVRO
        val autoCommitAllowed = keyboardPrefs.spacebarAutocompleteEnabled

        val chosenWord = if (autoCommitAllowed && activePrimary != null && !activePrimary.startsWith("=") && isPhonetic) {
            activePrimary
        } else if (preeditShadow.isNotEmpty()) {
            preeditShadow
        } else {
            null
        }

        val originalRaw = rawInputBuffer.toString()
        if (chosenWord != null) {
            ic.beginBatchEdit()
            try {
                lastComposingMutationTimeMs = android.os.SystemClock.uptimeMillis()
                ic.commitText(chosenWord, 1)
            } finally {
                ic.endBatchEdit()
            }
            if (isPhonetic && originalRaw.isNotBlank()) {
                avroHistory.record(chosenWord.trim(), originalRaw, withSpace = false)
                lastCommittedWordTime = android.os.SystemClock.uptimeMillis()
            }
        } else {
            ic.finishComposingText()
        }
        session.reset()
        preeditShadow = ""
        rawInputBuffer.clear()
        clearCandidates()
        clearUndo()
    }

    /**
     * Switches the active layout. Persists the choice to Device Protected Storage.
     */
    fun switchLayout(layout: LekhaniLayoutType, persist: Boolean = true) {
        switchLayoutInternal(layout, persist = persist, resetClassicVariant = true)
    }

    private fun switchLayoutInternal(
        layout: LekhaniLayoutType,
        persist: Boolean,
        resetClassicVariant: Boolean
    ) {
        if (resetClassicVariant) {
            keyboardPrefs.activeClassicVariant = false
        }
        // Finalize and commit any active composing text in the target editor before switching layouts
        // to prevent setComposingText in the new layout from wiping out the previously typed word!
        commitActiveComposingText()
        currentInputConnection?.finishComposingText()
        refreshContextJob?.cancel()
        avroStripJob?.cancel()
        session.reset()
        preeditShadow = ""
        rawInputBuffer.clear()
        clearCandidates()
        clearUndo()
        activeInspectedWord = null
        lastPredictedContext = ""

        isNumericMode = false
        isMoreSymbolsMode = false
        if (layout == LekhaniLayoutType.ENGLISH) {
            isBengaliDigitsMode = false
        }
        session.setLayout(layout)
        applyLayoutSpecificPreferences(layout)
        emojiSearchSession?.setLayout(layout)
        if (voiceAsrEngineLazy.isInitialized() || sherpaAsrEngineLazy.isInitialized()) {
            val desiredTag = if (layout == LekhaniLayoutType.ENGLISH) "en-US" else "bn-BD"
            val desiredBadge = if (layout == LekhaniLayoutType.ENGLISH) "EN" else "BN"
            if (_voiceLangBadgeFlow.value != desiredBadge) {
                _voiceLangBadgeFlow.value = desiredBadge
                if (_isVoiceOverlayVisibleFlow.value) {
                    if (sherpaAsrEngineLazy.isInitialized()) {
                        sherpaAsrEngine.languageTag = desiredTag
                    }
                    if (sherpaAsrEngineLazy.isInitialized() && sherpaAsrEngine.isModelReady()) {
                        useSherpaForVoice = true
                        if (voiceAsrEngineLazy.isInitialized()) voiceAsrEngine.cancel()
                        sherpaAsrEngine.startListening()
                    } else if (voiceAsrEngineLazy.isInitialized()) {
                        useSherpaForVoice = false
                        if (sherpaAsrEngineLazy.isInitialized()) sherpaAsrEngine.cancel()
                        voiceAsrEngine.switchLanguage(desiredTag)
                    }
                }
            }
        }
        keyboardView?.setLayout(LayoutRegistry.get(layout), layout, shifted = false)
        keyboardView?.setGboardKarsActive(false)
        syncEnabledLayoutCarousel()
        if (layout == LekhaniLayoutType.ENGLISH) {
            ensureEnglishDictionaryLoaded()
        } else {
            serviceScope.launch(Dispatchers.IO) {
                val dictDir = File(LekhaniDictionaryManager.getStorageFilesDir(applicationContext), "dictionaries")
                if (dictDir.exists()) {
                    runCatching { com.lekhani.android.ffi.setDictionaryDirectory(dictDir.absolutePath) }
                }
            }
        }
        if (persist) {
            devicePrefs.edit().putString(PREF_LAYOUT, layout.name).apply()
        }
        refreshSurroundingContext()
        updateAutoCaps()
        Log.i(TAG, "Layout switched to $layout (persist=$persist)")
    }

    private fun applyLayoutSpecificPreferences(layout: LekhaniLayoutType) {
        if (isEngineReady) {
            session.setSmartInitialKarEnabled(keyboardPrefs.isSmartInitialKarActive(layout))
            session.setGeminateDoubleTapEnabled(keyboardPrefs.isGeminateDoubleTapActive(layout))
            val hasantaConjuncts = if (layout == LekhaniLayoutType.NATIONAL) {
                keyboardPrefs.nationalJuktobornoAssist && keyboardPrefs.isHasantaConjunctsActive(layout)
            } else {
                keyboardPrefs.isHasantaConjunctsActive(layout)
            }
            session.setHasantaConjunctsEnabled(hasantaConjuncts)
            session.setPhoneticMode(
                if (keyboardPrefs.isPhoneticClassicActive(layout)) {
                    com.lekhani.android.ffi.PhoneticEngineMode.CLASSIC
                } else {
                    com.lekhani.android.ffi.PhoneticEngineMode.SMART
                }
            )
            syncPhoneticModeState(layout)
        }
        updateCandidatesVisibility()
    }

    private fun updateGboardDynamicRow(keyToken: String) {
        if (session.getLayout() != LekhaniLayoutType.GBOARD) return
        if (keyToken.isEmpty()) return
        if (keyToken == "র্") return
        val ch = keyToken[0]
        val isConsonant = (ch in '\u0995'..'\u09B9') || (ch in '\u09DC'..'\u09DF') || ch == '\u09CE'
        if (isConsonant) {
            keyboardView?.setGboardKarsActive(true, consonant = keyToken)
        } else {
            keyboardView?.setGboardKarsActive(false, consonant = "")
        }
    }

    private fun updateGboardDynamicRowOnBackspace(trailingText: String?) {
        if (session.getLayout() != LekhaniLayoutType.GBOARD) return
        if (trailingText.isNullOrEmpty()) {
            keyboardView?.setGboardKarsActive(false, consonant = "")
            return
        }
        val lastChar = trailingText.last()
        val isConsonant = (lastChar in '\u0995'..'\u09B9') || (lastChar in '\u09DC'..'\u09DF') || lastChar == '\u09CE'
        if (isConsonant) {
            keyboardView?.setGboardKarsActive(true, consonant = lastChar.toString())
        } else {
            keyboardView?.setGboardKarsActive(false, consonant = "")
        }
    }

    private val assetPersistenceCoordinator by lazy {
        ImeAssetPersistenceCoordinator(
            context = this,
            devicePrefs = devicePrefs,
            session = session,
            scope = serviceScope,
            tag = TAG,
        )
    }

    private fun ensureEnglishDictionaryLoaded() =
        assetPersistenceCoordinator.ensureEnglishDictionaryLoaded()

    private fun importSystemUserDictionaryIfNeeded() =
        assetPersistenceCoordinator.importSystemUserDictionaryIfNeeded()

    private fun getUserLearnedFile(): File =
        assetPersistenceCoordinator.getUserLearnedFile()

    private fun getUserAutocorrectFile(): File =
        assetPersistenceCoordinator.getUserAutocorrectFile()

    fun persistUserLearnedAsync() =
        assetPersistenceCoordinator.persistUserLearnedAsync()

    private fun persistUserLearnedInternal(file: File) =
        assetPersistenceCoordinator.persistUserLearnedInternal(file)

    private fun clearUndo() {
        pendingDoubleSpaceRevert = null
        undoController.clear()
    }

    private fun scheduleUndoExpiry() = undoController.scheduleExpiry()

    fun onUndoCommit(undoInfo: UndoInfo) = undoController.onUndoCommit(undoInfo)

    /**
     * Publishes candidate list to the Compose candidate strip.
     * Filters out user-blacklisted words, injects smart code tokens, math answers,
     * dynamic date/time, and inline contextual emojis.
     */
    private fun publishCandidates(
        raw: List<String>,
        undo: UndoInfo? = null,
        annotateHomophones: Boolean = true,
    ) {
        if (currentMode == InputViewMode.EMOJI_SEARCH || isCurrentFieldPrivate) return
        if (undo != null) {
            undoController.setUndo(undo)
        }
        val layoutSnapshot = session.getLayout()
        val isEngLayout = layoutSnapshot == LekhaniLayoutType.ENGLISH
        if (isEngLayout && !keyboardPrefs.englishPredictiveSuggestions) {
            clearCandidates()
            return
        }

        val wantsLpsChips = layoutSnapshot == LekhaniLayoutType.LPS_PHONETIC &&
            keyboardPrefs.lpsDisambiguationChips
        val isClassicSnapshot = keyboardPrefs.isPhoneticClassicActive(layoutSnapshot)
        val isFormalSnapshot = isCurrentFieldFormalApp
        val isPrivateSnapshot = isCurrentFieldPrivate
        val contextSnapshot = cachedSurroundingContext
        val rawSnapshot = if (raw is ArrayList) raw.toList() else ArrayList(raw)
        val rawInputSnapshot = rawInputBuffer.toString()
        val englishPredSnapshot = keyboardPrefs.englishPredictiveSuggestions
        val avroPreviewSnapshot = keyboardPrefs.avroShowEnglishPreview
        val codeShieldSnapshot = keyboardPrefs.codeShieldEnabled
        val avroStripOrderSnapshot = keyboardPrefs.avroStripOrder

        candidateStripController.enqueueRefinement(
            isClassic = isClassicSnapshot,
            contextSnapshot = contextSnapshot,
            fetchVerbParadigmCount = { word -> session.getVerbHonorificParadigm(word).size },
            fetchTopicAnnotations = { topBn -> session.annotateCandidateTopics(topBn) },
            fetchLpsChips = {
                val primary = rawSnapshot.firstOrNull()
                if (!wantsLpsChips || primary.isNullOrEmpty() || primary.all { it.code < 128 }) {
                    emptyList()
                } else {
                    val key = "$layoutSnapshot:$isClassicSnapshot:$rawInputSnapshot:$primary"
                    if (lastLpsChipsCacheKey == key) {
                        lastLpsChipsCacheValue
                    } else {
                        val chips = session.getLpsLetterChips()
                        lastLpsChipsCacheKey = key
                        lastLpsChipsCacheValue = chips
                        chips
                    }
                }
            },
            buildParams = { verbChecker, topicAnnotator, lpsChips ->
                CandidateStripCoordinator.Params(
                    rawCandidates = rawSnapshot,
                    rawInput = rawInputSnapshot,
                    layout = layoutSnapshot,
                    undo = undo,
                    englishPredictiveSuggestions = englishPredSnapshot,
                    avroShowEnglishPreview = avroPreviewSnapshot,
                    codeShieldEnabled = codeShieldSnapshot,
                    avroStripOrder = avroStripOrderSnapshot,
                    isBlacklisted = { blacklist.isBlacklisted(it) },
                    suppressEmojiHints = isFormalSnapshot || isPrivateSnapshot || isClassicSnapshot,
                    verbParadigmChecker = verbChecker,
                    lpsChips = lpsChips,
                    topicAnnotator = topicAnnotator,
                    annotateHomophones = annotateHomophones,
                )
            },
        )
    }

    /**
     * Clears all candidates and hides the candidate strip view.
     */
    private fun clearCandidates() {
        if (currentMode == InputViewMode.EMOJI_SEARCH) return
        avroStripJob?.cancel()
        candidateStripController.cancelPending()
        isFastCanvasStripActive = false
        candidateStripCanvasView?.visibility = View.GONE
        activeInspectedWord = null
        _candidateState.value = CandidateStripState.Empty
        updateCandidatesVisibility()
        checkAndShowQuickChip()
    }

    private fun handleToolbarToolClick(tool: KeyboardPreferences.ToolbarTool) {
        when (tool) {
            KeyboardPreferences.ToolbarTool.EMOJI -> {
                setInputViewMode(InputViewMode.EMOJI)
            }
            KeyboardPreferences.ToolbarTool.TEXT_EDITOR -> {
                setInputViewMode(InputViewMode.TEXT_EDITOR)
            }
            KeyboardPreferences.ToolbarTool.VOICE -> {
                if (voiceAsrEngine.state.value is VoiceTypingState.Listening) {
                    voiceAsrEngine.stopListening()
                } else if (voiceAsrEngine.state.value is VoiceTypingState.Processing) {
                    voiceAsrEngine.cancel()
                } else {
                    startVoiceTyping()
                }
            }
            KeyboardPreferences.ToolbarTool.CLIPBOARD -> {
                setInputViewMode(InputViewMode.CLIPBOARD)
            }
            KeyboardPreferences.ToolbarTool.NUMPAD -> {
                if (isNumericFieldMode || isPhoneDialpadMode || isPinOnlyFieldMode || isDateTimeFieldMode) {
                    restoreAlphaKeyboard()
                } else {
                    if (previousLayoutBeforeNumeric == null) {
                        previousLayoutBeforeNumeric = session.getLayout()
                    }
                    isNumericFieldMode = true
                    isPhoneDialpadMode = false
                    isPinOnlyFieldMode = false
                    isDateTimeFieldMode = false
                    isNumericMode = true
                    isMoreSymbolsMode = false
                    setInputViewMode(InputViewMode.KEYBOARD)
                    updateNumberSymbolsKeyboard()
                }
            }
            KeyboardPreferences.ToolbarTool.RESIZE -> {
                setInputViewMode(InputViewMode.RESIZE)
            }
            KeyboardPreferences.ToolbarTool.THEME -> {
                cycleTheme()
            }
            KeyboardPreferences.ToolbarTool.ONE_HANDED -> {
                val nextForm = when (keyboardPrefs.formFactor) {
                    KeyboardPreferences.FormFactor.STANDARD -> KeyboardPreferences.FormFactor.ONE_HANDED_RIGHT
                    KeyboardPreferences.FormFactor.ONE_HANDED_RIGHT -> KeyboardPreferences.FormFactor.ONE_HANDED_LEFT
                    KeyboardPreferences.FormFactor.ONE_HANDED_LEFT -> KeyboardPreferences.FormFactor.STANDARD
                    else -> KeyboardPreferences.FormFactor.ONE_HANDED_RIGHT
                }
                setFormFactor(nextForm)
            }
            KeyboardPreferences.ToolbarTool.FLOATING -> {
                val nextForm = if (keyboardPrefs.formFactor == KeyboardPreferences.FormFactor.FLOATING) {
                    KeyboardPreferences.FormFactor.STANDARD
                } else {
                    KeyboardPreferences.FormFactor.FLOATING
                }
                setFormFactor(nextForm)
            }
            KeyboardPreferences.ToolbarTool.SPLIT -> {
                val nextForm = if (keyboardPrefs.formFactor == KeyboardPreferences.FormFactor.SPLIT) {
                    KeyboardPreferences.FormFactor.STANDARD
                } else {
                    KeyboardPreferences.FormFactor.SPLIT
                }
                setFormFactor(nextForm)
            }
            KeyboardPreferences.ToolbarTool.DICTIONARY -> {
                val intent = Intent(this, LekhaniSettingsActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    putExtra(LekhaniSettingsActivity.EXTRA_OPEN_DICTIONARY, true)
                }
                startActivity(intent)
            }
            KeyboardPreferences.ToolbarTool.PHONETIC_MODE -> {
                val curLayout = session.getLayout()
                if (curLayout != LekhaniLayoutType.LPS_PHONETIC && curLayout != LekhaniLayoutType.AVRO) {
                    val msg = if (keyboardPrefs.uiLanguage == "en") {
                        "Classic/Smart mode applies to Avro & Lekhani Phonetic"
                    } else {
                        "ক্লাসিক/স্মার্ট মোড অভ্র ও লেখনী ফোনেটিকে প্রযোজ্য"
                    }
                    android.widget.Toast.makeText(this, msg, android.widget.Toast.LENGTH_SHORT).show()
                    return
                }
                val wasClassic = keyboardPrefs.isPhoneticClassicActive(curLayout)
                val nowClassic = !wasClassic
                // Always clear dedicated Classic slot override so toggling from it cleanly reaches Smart
                keyboardPrefs.activeClassicVariant = false
                when (curLayout) {
                    LekhaniLayoutType.LPS_PHONETIC -> keyboardPrefs.lpsClassicMode = nowClassic
                    LekhaniLayoutType.AVRO -> keyboardPrefs.pureAvroMode = nowClassic
                    else -> Unit
                }
                session.setPhoneticMode(
                    if (nowClassic) com.lekhani.android.ffi.PhoneticEngineMode.CLASSIC
                    else com.lekhani.android.ffi.PhoneticEngineMode.SMART
                )
                syncPhoneticModeState(curLayout)
                keyboardView?.setClassicVariant(nowClassic)
                syncEnabledLayoutCarousel()
                updateCandidatesVisibility()
                val label = if (keyboardPrefs.uiLanguage == "en") {
                    if (nowClassic) "Classic Mode" else "Smart Mode"
                } else {
                    if (nowClassic) "ক্লাসিক মোড" else "স্মার্ট মোড"
                }
                android.widget.Toast.makeText(this, label, android.widget.Toast.LENGTH_SHORT).show()
            }
            KeyboardPreferences.ToolbarTool.SETTINGS -> {
                val intent = Intent(this, LekhaniSettingsActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                }
                startActivity(intent)
            }
        }
    }

    private fun handleCursorMove(deltaChars: Int) {
        val ic = currentInputConnection ?: return
        avroHistory.clearLast()
        lastCommittedWordTime = 0L
        if (session.isComposing() || preeditShadow.isNotEmpty()) {
            ic.finishComposingText()
            session.reset()
            preeditShadow = ""
            rawInputBuffer.clear()
            clearCandidates()
            clearUndo()
        }
        if (deltaChars < 0) {
            repeat(-deltaChars) {
                ic.sendKeyEvent(curLeftDown)
                ic.sendKeyEvent(curLeftUp)
            }
        } else if (deltaChars > 0) {
            repeat(deltaChars) {
                ic.sendKeyEvent(curRightDown)
                ic.sendKeyEvent(curRightUp)
            }
        }
    }

    private fun registerCrossWindowBlurListener() {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.S) return
        if (crossWindowBlurListener != null) return
        val wm = getSystemService(android.view.WindowManager::class.java) ?: return
        keyboardView?.isSystemBlurEnabled = wm.isCrossWindowBlurEnabled
        val listener = java.util.function.Consumer<Boolean> { enabled ->
            keyboardView?.isSystemBlurEnabled = enabled
        }
        try {
            wm.addCrossWindowBlurEnabledListener(mainExecutor, listener)
            crossWindowBlurListener = listener
        } catch (_: Exception) {
            crossWindowBlurListener = null
        }
    }

    private fun unregisterCrossWindowBlurListener() {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.S) return
        val listener = crossWindowBlurListener ?: return
        crossWindowBlurListener = null
        try {
            val wm = getSystemService(android.view.WindowManager::class.java) ?: return
            wm.removeCrossWindowBlurEnabledListener(listener)
        } catch (_: Exception) {}
    }

    private fun handleSwipeDeletePreview(wordCount: Int) {
        swipeDeleteCoordinator.handlePreview(currentInputConnection, wordCount)
    }

    private fun restoreStateAfterSwipeDeleteCancel() {
        if (preeditShadow.isNotEmpty()) {
            publishCandidates(listOf(preeditShadow))
        } else {
            _candidateState.value = CandidateStripState.Empty
            checkAndShowQuickChip()
            refreshSurroundingContext()
        }
    }

    private fun handleSwipeDelete(wordCount: Int) {
        swipeDeleteCoordinator.commitDelete(currentInputConnection, wordCount)
    }

    fun setFormFactor(newForm: KeyboardPreferences.FormFactor) {
        keyboardPrefs.formFactor = newForm
        applyFloatingCardLayout(newForm)
        keyboardView?.applyPreferences(keyboardPrefs, feedbackManager)
        keyboardView?.requestLayout()
        keyboardView?.invalidate()
    }

    private fun updateParentLayoutHierarchy(isFloating: Boolean) {
        val root = rootInputContainer ?: return
        val win = window?.window

        if (isFloating) {
            win?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            win?.setGravity(Gravity.TOP or Gravity.START)
            win?.setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
            root.layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        } else {
            win?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            win?.setGravity(Gravity.BOTTOM)
            root.layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
        }

        var p = root.parent
        while (p is ViewGroup) {
            p.clipChildren = false
            p.clipToPadding = false
            val lp = p.layoutParams
            if (lp != null) {
                val targetH = if (isFloating) {
                    ViewGroup.LayoutParams.MATCH_PARENT
                } else {
                    ViewGroup.LayoutParams.WRAP_CONTENT
                }
                if (lp.height != targetH) {
                    lp.height = targetH
                    p.layoutParams = lp
                }
            }
            if (isFloating) {
                p.setBackgroundColor(android.graphics.Color.TRANSPARENT)
            }
            p = p.parent
        }
    }

    private fun requestInsetsRecalculation() {
        if (isInputViewShown) {
            val win = window?.window
            win?.decorView?.let { decor ->
                decor.requestApplyInsets()
                decor.requestLayout()
            }
        }
    }

    private fun ensureFloatingHeader(cardLayout: LinearLayout): ComposeView {
        floatingHeaderComposeView?.let { return it }
        val floatingHeader = ComposeView(this).apply {
            attachLifecycleOwner(this)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val currentTheme by _themeFlow.collectAsState()
                FloatingHeaderView(
                    theme = currentTheme,
                    isEnglish = (keyboardPrefs.uiLanguage == "en"),
                    onDragDelta = { dx, dy -> handleFloatingDrag(dx, dy) },
                    onDragEnd = { saveFloatingPosition() },
                    onDockToStandard = { setFormFactor(KeyboardPreferences.FormFactor.STANDARD) }
                )
            }
        }
        floatingHeaderComposeView = floatingHeader
        cardLayout.addView(
            floatingHeader,
            0,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )
        return floatingHeader
    }

    private fun applyFloatingCardLayout(formFactor: KeyboardPreferences.FormFactor) {
        val card = floatingCardContainer ?: return
        val root = rootInputContainer ?: return
        val density = resources.displayMetrics.density
        val displayWidth = resources.displayMetrics.widthPixels
        val displayHeight = resources.displayMetrics.heightPixels
        val activeTheme = resolveActiveTheme()

        if (formFactor == KeyboardPreferences.FormFactor.FLOATING) {
            ensureFloatingHeader(card).visibility = View.VISIBLE
            floatingFooterComposeView?.visibility = View.VISIBLE
            root.setBackgroundColor(android.graphics.Color.TRANSPARENT)
            inlineAutofillController.setBackgroundColor(android.graphics.Color.TRANSPARENT)
            candidateStripComposeView?.setBackgroundColor(android.graphics.Color.TRANSPARENT)
            candidateStripCanvasView?.applyTheme(activeTheme, transparentBackground = true)

            val maxFloatingW = (displayWidth - 16 * density).toInt().coerceAtLeast(1)
            val minFloatingW = minOf((270 * density).toInt(), maxFloatingW)
            val floatingW = (displayWidth * keyboardPrefs.floatingWidthPercent).toInt()
                .coerceIn(minFloatingW, maxFloatingW)

            card.layoutParams = FrameLayout.LayoutParams(floatingW, FrameLayout.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.TOP or Gravity.START
            }

            val cornerRadiusPx = 16f * density
            val shapeDrawable = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = cornerRadiusPx
                setColor(activeTheme.backgroundColor)
                setStroke((1.25f * density).toInt().coerceAtLeast(1), androidx.core.graphics.ColorUtils.setAlphaComponent(activeTheme.labelColor, 0x4D))
            }
            card.background = shapeDrawable
            card.clipToOutline = true
            card.elevation = 16f * density

            val floatingH = card.height.takeIf { it > 0 } ?: (280f * density).toInt()

            val minX = 8f * density
            val maxX = (displayWidth - floatingW - 8f * density).coerceAtLeast(minX)
            val minY = 48f * density
            val maxY = (displayHeight - floatingH - 24f * density).coerceAtLeast(minY)

            val defaultX = ((displayWidth - floatingW) / 2f).coerceIn(minX, maxX)
            val defaultY = (displayHeight - floatingH - 80f * density).coerceIn(minY, maxY)

            val savedX = keyboardPrefs.floatingOffsetX
            val savedY = keyboardPrefs.floatingOffsetY

            val targetX = if (savedX < minX || savedX > maxX) defaultX else savedX
            val targetY = if (savedY < minY || savedY > maxY) defaultY else savedY

            card.translationX = targetX
            card.translationY = targetY

            updateParentLayoutHierarchy(isFloating = true)
        } else {
            floatingHeaderComposeView?.visibility = View.GONE
            floatingFooterComposeView?.visibility = View.GONE
            val cardBg = if (activeTheme.surfaceStyle == com.lekhani.android.theme.KeySurfaceStyle.FROSTED_GLASS) {
                android.graphics.Color.TRANSPARENT
            } else {
                activeTheme.backgroundColor
            }
            // rootInputContainer must ALWAYS stay transparent so nothing above the keyboard card
            // ever paints over Messenger/WhatsApp on edge-to-edge full-height IME windows.
            root.setBackgroundColor(android.graphics.Color.TRANSPARENT)
            inlineAutofillController.setBackgroundColor(activeTheme.backgroundColor)
            candidateStripComposeView?.setBackgroundColor(if (activeTheme.hasGradient()) activeTheme.bgGradStart else activeTheme.backgroundColor)
            candidateStripCanvasView?.applyTheme(activeTheme)

            card.layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.BOTTOM
            }
            card.setBackgroundColor(cardBg)
            card.clipToOutline = false
            card.elevation = 0f
            card.translationX = 0f
            card.translationY = 0f

            updateParentLayoutHierarchy(isFloating = false)
        }
        applyNavBarPadding()
        updateWindowSystemBars(theme = activeTheme)
        applyFrostedBlurIfNeeded(activeTheme)
        card.requestLayout()
        root.requestLayout()
        requestInsetsRecalculation()
    }

    private fun attachDecorLayoutListener(decor: View) {
        if (watchedDecorView === decor && decorLayoutListener != null) return
        detachDecorLayoutListener()
        val listener = View.OnLayoutChangeListener { v, _, _, _, _, _, _, _, _ ->
            // Reconcile nav-bar insets after DecorView finishes layout so OEMs that already
            // place android:id/navigationBarBackground below contentRoot never get double-padded.
            v.post { syncNavBarInsets() }
        }
        decor.addOnLayoutChangeListener(listener)
        watchedDecorView = decor
        decorLayoutListener = listener
    }

    private fun detachDecorLayoutListener() {
        val listener = decorLayoutListener
        if (listener != null) {
            watchedDecorView?.removeOnLayoutChangeListener(listener)
        }
        watchedDecorView = null
        decorLayoutListener = null
    }

    private fun effectiveNavBottomInsetPx(): Int =
        if (keyboardPrefs.formFactor == KeyboardPreferences.FormFactor.FLOATING) 0 else lastNavBarBottomInset

    private fun applySheetBottomInset(sheet: View?) {
        val target = sheet ?: return
        val bottom = effectiveNavBottomInsetPx()
        if (target.paddingBottom != bottom) {
            target.setPadding(target.paddingLeft, target.paddingTop, target.paddingRight, bottom)
        }
        // Keep the bottom nav-bar inset strip opaque so the underlying app never bleeds through.
        val isFloating = keyboardPrefs.formFactor == KeyboardPreferences.FormFactor.FLOATING
        val bg = if (isFloating) android.graphics.Color.TRANSPARENT else resolveActiveTheme().backgroundColor
        target.setBackgroundColor(bg)
    }

    private fun applyNavBarPadding() {
        val root = rootInputContainer ?: return
        if (keyboardPrefs.formFactor == KeyboardPreferences.FormFactor.FLOATING) {
            root.setPadding(0, 0, 0, 0)
            keyboardView?.setNavBarBottomInsetPx(0)
            applySheetBottomInset(emojiPickerView)
            applySheetBottomInset(clipboardView)
            applySheetBottomInset(textEditorView)
            applySheetBottomInset(toolsMenuView)
            applySheetBottomInset(quickLayoutPickerComposeView)
        } else {
            // Keep left/right cutout or landscape nav-bar padding on root, but push the
            // bottom inset inside KeyboardCanvasView so wallpapers, procedural backdrops,
            // and Frosted Glass blur bleed edge-to-edge behind the gesture pill/chevron.
            root.setPadding(lastNavBarLeftInset, 0, lastNavBarRightInset, 0)
            keyboardView?.setNavBarBottomInsetPx(lastNavBarBottomInset)
            applySheetBottomInset(emojiPickerView)
            applySheetBottomInset(clipboardView)
            applySheetBottomInset(textEditorView)
            applySheetBottomInset(toolsMenuView)
            applySheetBottomInset(quickLayoutPickerComposeView)
        }
        root.requestLayout()
    }

    private fun computeFrameworkReservedInsets(root: View): Triple<Int, Int, Int> {
        val decor = window?.window?.decorView as? ViewGroup ?: return Triple(0, 0, 0)
        var reservedLeft = decor.paddingLeft
        var reservedRight = decor.paddingRight
        var reservedBottom = decor.paddingBottom

        // Walk ancestors strictly above `root` up to `decor` to detect padding/margins
        // already applied by SoftInputWindow / InputMethodService (e.g. inputArea or parentPanel).
        var contentRoot: View? = root
        var parent: View? = root.parent as? View
        while (parent != null && parent !== decor) {
            reservedLeft += parent.paddingLeft
            reservedRight += parent.paddingRight
            reservedBottom += parent.paddingBottom
            val lp = contentRoot?.layoutParams as? ViewGroup.MarginLayoutParams
            if (lp != null) {
                reservedLeft += lp.leftMargin
                reservedRight += lp.rightMargin
                reservedBottom += lp.bottomMargin
            }
            contentRoot = parent
            parent = parent.parent as? View
        }

        // On HyperOS / MIUI and non-edge-to-edge Android 14 SoftInputWindows, DecorView lays
        // out its content root *above* android:id/navigationBarBackground without setting
        // margins or padding on child views. Subtract that already-reserved frame gap so
        // rootLayout never double-pads the navigation bar (e.g. 81px + 81px = 162px).
        if (contentRoot != null && contentRoot !== decor && contentRoot.parent === decor &&
            decor.height > 0 && contentRoot.height > 0
        ) {
            reservedLeft = maxOf(reservedLeft, contentRoot.left.coerceAtLeast(0))
            reservedRight = maxOf(reservedRight, (decor.width - contentRoot.right).coerceAtLeast(0))
            reservedBottom = maxOf(reservedBottom, (decor.height - contentRoot.bottom).coerceAtLeast(0))
        }

        return Triple(reservedLeft, reservedRight, reservedBottom)
    }

    /**
     * On Android 13–15+ with `config_imeDrawsImeNavBar=true`, `InputMethodService` draws the
     * collapse chevron and IME-switcher globe inside `NavigationBarFrame` (typically `48dp`),
     * which is taller than `WindowInsets.Type.navigationBars().bottom` (`24dp` gesture pill).
     * Measure it directly inside `DecorView` when it overlaps `root` so bottom keys never collide.
     */
    private fun findImeNavBarOverlayBottomPx(root: View): Int {
        val decor = window?.window?.decorView as? ViewGroup ?: return 0
        val rootLoc = IntArray(2)
        val childLoc = IntArray(2)
        root.getLocationInWindow(rootLoc)
        val rootBottomInWin = rootLoc[1] + root.height
        return findNavBarFrameHeight(decor, depth = 0, rootBottomInWin = rootBottomInWin, rootHasHeight = root.height > 0, childLoc = childLoc)
    }

    private fun findNavBarFrameHeight(
        group: ViewGroup,
        depth: Int,
        rootBottomInWin: Int,
        rootHasHeight: Boolean,
        childLoc: IntArray,
    ): Int {
        if (depth > 2) return 0
        var maxH = 0
        for (i in 0 until group.childCount) {
            val child = group.getChildAt(i)
            if (child.visibility != View.VISIBLE) continue
            if (child.height > 0 && child.javaClass.simpleName == "NavigationBarFrame") {
                child.getLocationInWindow(childLoc)
                // Only count NavigationBarFrame when root has been laid out and truly overlaps it.
                val overlapsRoot = rootHasHeight && childLoc[1] < rootBottomInWin
                if (overlapsRoot) {
                    maxH = maxOf(maxH, child.height)
                }
            } else if (child is ViewGroup) {
                maxH = maxOf(maxH, findNavBarFrameHeight(child, depth + 1, rootBottomInWin, rootHasHeight, childLoc))
            }
        }
        return maxH
    }

    private fun updateNavBarInsets(windowInsets: WindowInsetsCompat) {
        val root = rootInputContainer ?: return
        val navAndCutout = windowInsets.getInsets(
            WindowInsetsCompat.Type.navigationBars() or WindowInsetsCompat.Type.displayCutout()
        )
        val tappableBottom = windowInsets.getInsets(WindowInsetsCompat.Type.tappableElement()).bottom
        val newThreeButtonNav = tappableBottom > 0
        val (reservedLeft, reservedRight, reservedBottom) = computeFrameworkReservedInsets(root)
        val imeNavBarOverlayBottom = findImeNavBarOverlayBottomPx(root)
        val newLeft = (navAndCutout.left - reservedLeft).coerceAtLeast(0)
        val newRight = (navAndCutout.right - reservedRight).coerceAtLeast(0)
        val newBottom = maxOf(
            (navAndCutout.bottom - reservedBottom).coerceAtLeast(0),
            (imeNavBarOverlayBottom - reservedBottom).coerceAtLeast(0),
        )

        if (lastNavBarLeftInset != newLeft ||
            lastNavBarRightInset != newRight ||
            lastNavBarBottomInset != newBottom ||
            isThreeButtonNav != newThreeButtonNav
        ) {
            lastNavBarLeftInset = newLeft
            lastNavBarRightInset = newRight
            lastNavBarBottomInset = newBottom
            isThreeButtonNav = newThreeButtonNav
            applyNavBarPadding()
            updateWindowSystemBars(theme = resolveActiveTheme())
        }
    }

    private fun syncNavBarInsets() {
        val root = rootInputContainer ?: return
        val currentInsets = ViewCompat.getRootWindowInsets(root)
            ?: window?.window?.decorView?.let { ViewCompat.getRootWindowInsets(it) }
        if (currentInsets != null) {
            updateNavBarInsets(currentInsets)
        } else {
            applyNavBarPadding()
        }
    }

    private fun applyFrostedBlurIfNeeded(theme: KeyboardTheme) {
        val targetWin = window?.window ?: return
        val isFrosted = theme.surfaceStyle == com.lekhani.android.theme.KeySurfaceStyle.FROSTED_GLASS
        try {
            if (isFrosted) {
                targetWin.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
            }
            // Never apply window-level setBackgroundBlurRadius() on InputMethodService:
            // Android's IME window spans the full screen height, so window blur blurs the entire
            // app behind the keyboard (including Messenger/WhatsApp above the candidate strip).
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                targetWin.clearFlags(android.view.WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                targetWin.setBackgroundBlurRadius(0)
            }
        } catch (_: Exception) {}
    }

    @Suppress("DEPRECATION")
    private fun updateWindowSystemBars(win: Window? = window?.window, theme: KeyboardTheme) {
        val targetWin = win ?: window?.window ?: return
        try {
            val isFloating = keyboardPrefs.formFactor == KeyboardPreferences.FormFactor.FLOATING
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val insetsController = WindowCompat.getInsetsController(targetWin, targetWin.decorView)
                insetsController.isAppearanceLightNavigationBars = if (isFloating) {
                    (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) != Configuration.UI_MODE_NIGHT_YES
                } else {
                    !theme.isDark
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                targetWin.isNavigationBarContrastEnforced = false
            }
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                // Use transparent navigation bar when our canvas bleeds behind a gesture pill;
                // fall back to solid theme background for 3-button nav or OEMs that reserve the bar outside content.
                val bleedTransparent = isFloating || (lastNavBarBottomInset > 0 && !isThreeButtonNav)
                @Suppress("DEPRECATION")
                targetWin.navigationBarColor = if (bleedTransparent) {
                    android.graphics.Color.TRANSPARENT
                } else {
                    theme.backgroundColor
                }
            }
        } catch (_: Exception) {}
    }

    private fun handleFloatingDrag(dx: Float, dy: Float) {
        val card = floatingCardContainer ?: return
        val displayWidth = resources.displayMetrics.widthPixels
        val displayHeight = resources.displayMetrics.heightPixels
        val density = resources.displayMetrics.density
        val floatingW = card.width.takeIf { it > 0 } ?: (displayWidth * keyboardPrefs.floatingWidthPercent).toInt()
        val floatingH = card.height.takeIf { it > 0 } ?: (280f * density).toInt()

        val minX = 8f * density
        val maxX = (displayWidth - floatingW - 8f * density).coerceAtLeast(minX)
        val minY = 48f * density
        val maxY = (displayHeight - floatingH - 24f * density).coerceAtLeast(minY)

        val newX = (card.translationX + dx).coerceIn(minX, maxX)
        val newY = (card.translationY + dy).coerceIn(minY, maxY)

        card.translationX = newX
        card.translationY = newY

        requestInsetsRecalculation()
    }

    private fun saveFloatingPosition() {
        val card = floatingCardContainer ?: return
        if (card.translationX > 0f && card.translationY > 0f) {
            keyboardPrefs.floatingOffsetX = card.translationX
            keyboardPrefs.floatingOffsetY = card.translationY
        }
    }

    override fun onComputeInsets(outInsets: Insets) {
        super.onComputeInsets(outInsets)
        val card = floatingCardContainer
        val decorView = window?.window?.decorView
        val decorH = decorView?.height ?: resources.displayMetrics.heightPixels
        val decorW = decorView?.width ?: resources.displayMetrics.widthPixels

        if (keyboardPrefs.formFactor == KeyboardPreferences.FormFactor.FLOATING) {
            outInsets.contentTopInsets = decorH
            outInsets.visibleTopInsets = decorH

            if (card != null && card.isShown && card.width > 0 && card.height > 0) {
                val loc = IntArray(2)
                card.getLocationInWindow(loc)
                val left = loc[0].coerceAtLeast(0)
                val top = loc[1].coerceAtLeast(0)
                val right = (left + card.width).coerceAtMost(decorW)
                val bottom = (top + card.height).coerceAtMost(decorH)

                if (right > left && bottom > top) {
                    outInsets.touchableRegion.set(left, top, right, bottom)
                } else {
                    outInsets.touchableRegion.setEmpty()
                }
                outInsets.touchableInsets = Insets.TOUCHABLE_INSETS_REGION
            } else {
                outInsets.touchableRegion.setEmpty()
                outInsets.touchableInsets = Insets.TOUCHABLE_INSETS_REGION
            }
        } else if (card != null && card.isShown && card.width > 0 && card.height > 0) {
            // Strictly clamp IME touchableRegion & contentTopInsets to the actual keyboard card
            // so the full-height IME window never swallows taps on Messenger/WhatsApp's Send button.
            val loc = IntArray(2)
            card.getLocationInWindow(loc)
            val top = loc[1].coerceIn(0, decorH)
            val bottom = (loc[1] + card.height).coerceIn(top, decorH)
            outInsets.contentTopInsets = top
            outInsets.visibleTopInsets = top
            outInsets.touchableRegion.set(0, top, decorW, bottom)
            outInsets.touchableInsets = Insets.TOUCHABLE_INSETS_REGION
        } else {
            // Before the card completes its first layout pass, never leave super's full-screen
            // touchableRegion active over the app above the keyboard.
            outInsets.contentTopInsets = decorH
            outInsets.visibleTopInsets = decorH
            outInsets.touchableRegion.setEmpty()
            outInsets.touchableInsets = Insets.TOUCHABLE_INSETS_REGION
        }
    }

    private fun cycleTheme() {
        val nextTheme = ThemeSyncController.cycleQuickTheme(this, keyboardPrefs)
        _themeFlow.value = nextTheme
        candidateStripCanvasView?.applyTheme(
            nextTheme,
            transparentBackground = (keyboardPrefs.formFactor == KeyboardPreferences.FormFactor.FLOATING),
        )
        applyFloatingCardLayout(keyboardPrefs.formFactor)
        keyboardView?.applyTheme(nextTheme)
        keyboardView?.let { feedbackManager.onKeyFeedback(it) }
    }

    /**
     * Enforces password / incognito field policy.
     *
     * When the focused field is a password, PIN, or incognito text area:
     *  - Auto-switch the session to English QWERTY.
     *  - Mark the session as private (freezes AI learning + clipboard capture).
     *
     * When leaving such a field ([onStartInput] is called again for a normal
     * field), we restore the user's preferred layout from Device Protected Storage.
     */
    private fun applyInputTypePolicy(info: EditorInfo) {
        val resolved = InputPolicyController.resolve(info, keyboardPrefs.autoSwitchNumpad)
        val policy = resolved.inputPolicy
        isCurrentFieldPrivate = policy.isPrivate
        isCurrentFieldFormalApp = resolved.isFormalApp
        isCurrentFieldLearningFrozen = policy.isLearningFrozen
        if (assetsReadyLatch.count == 0L) {
            // Only password/PIN fields set is_private_field (hides all predictions).
            // NO_SUGGESTIONS / NO_PERSONALIZED_LEARNING still freeze 100% of learning via setAutoLearnEnabled(false).
            session.setPrivateField(policy.isPrivate)
            session.setAutoLearnEnabled(keyboardPrefs.autoLearnWordsEnabled && !policy.isLearningFrozen)
        }

        if (policy.isPrivate) {
            clearCandidates()
        }

        if (policy.isTextPassword) {
            if (previousLayoutBeforePassword == null && session.getLayout() != LekhaniLayoutType.ENGLISH) {
                previousLayoutBeforePassword = session.getLayout()
            }
            if (session.getLayout() != LekhaniLayoutType.ENGLISH) {
                switchLayout(LekhaniLayoutType.ENGLISH, persist = false)
            }
        } else if (!session.isComposing() && rawInputBuffer.isEmpty()) {
            previousLayoutBeforePassword?.let { restoreLayout ->
                previousLayoutBeforePassword = null
                restoreAlphaKeyboard()
                if (session.getLayout() != restoreLayout) {
                    switchLayout(restoreLayout, persist = false)
                }
            }
        }

        when (policy.numpadTarget) {
            InputTypePolicyResolver.NumpadTarget.PHONE -> {
                isPhoneDialpadMode = true
                isNumericFieldMode = false
                isPinOnlyFieldMode = false
                isDateTimeFieldMode = false
                isBengaliDigitsMode = false
                isNumericMode = true
                isMoreSymbolsMode = false
                if (previousLayoutBeforeNumeric == null) {
                    previousLayoutBeforeNumeric = session.getLayout()
                }
                updateNumberSymbolsKeyboard()
            }
            InputTypePolicyResolver.NumpadTarget.PIN_ONLY -> {
                isPinOnlyFieldMode = true
                isNumericFieldMode = false
                isPhoneDialpadMode = false
                isDateTimeFieldMode = false
                isBengaliDigitsMode = false
                isNumericMode = true
                isMoreSymbolsMode = false
                if (previousLayoutBeforeNumeric == null) {
                    previousLayoutBeforeNumeric = session.getLayout()
                }
                updateNumberSymbolsKeyboard()
            }
            InputTypePolicyResolver.NumpadTarget.DATE_TIME -> {
                isDateTimeFieldMode = true
                isNumericFieldMode = false
                isPhoneDialpadMode = false
                isPinOnlyFieldMode = false
                isBengaliDigitsMode = false
                isNumericMode = true
                isMoreSymbolsMode = false
                if (previousLayoutBeforeNumeric == null) {
                    previousLayoutBeforeNumeric = session.getLayout()
                }
                updateNumberSymbolsKeyboard()
            }
            InputTypePolicyResolver.NumpadTarget.NUMBER -> {
                isNumericFieldMode = true
                isPhoneDialpadMode = false
                isPinOnlyFieldMode = false
                isDateTimeFieldMode = false
                if (isCurrentFieldPrivate) {
                    isBengaliDigitsMode = false
                }
                isNumericMode = true
                isMoreSymbolsMode = false
                if (previousLayoutBeforeNumeric == null) {
                    previousLayoutBeforeNumeric = session.getLayout()
                }
                updateNumberSymbolsKeyboard()
            }
            InputTypePolicyResolver.NumpadTarget.NONE -> {
                if (isPhoneDialpadMode || isNumericFieldMode || isPinOnlyFieldMode || isDateTimeFieldMode || isNumericMode || isMoreSymbolsMode) {
                    restoreAlphaKeyboard()
                }
            }
        }
    }

    private fun updateEnterActionAndFieldType(info: EditorInfo?) {
        val kv = keyboardView ?: return
        val actionIcon = EnterKeyResolver.determineActionIcon(info, kv.isShiftActive)
        val fieldType = EnterKeyResolver.determineFieldType(info)
        kv.setEnterActionIcon(actionIcon)
        kv.setFieldType(fieldType)
    }

    fun isUrlOrEmailOrNumericField(): Boolean {
        if (isNumericMode || isNumericFieldMode || isPhoneDialpadMode || isPinOnlyFieldMode || isDateTimeFieldMode) return true
        val info = currentInputEditorInfo ?: return false
        return InputTypePolicyResolver.isUrlOrEmailOrNumericInputType(info.inputType)
    }

    /**
     * Dynamically updates the Shift state for the English layout based on cursor position,
     * sentence boundaries (including Bengali Dari '।'), and editor capitalization flags.
     */
    fun updateAutoCaps() {
        if (activeLayoutFast() != LekhaniLayoutType.ENGLISH) return
        if (session.isComposing()) return
        val kv = keyboardView ?: return
        if (!keyboardPrefs.englishAutoCapitalize) {
            if (!kv.isShiftLocked) kv.setShifted(false)
            return
        }
        if (kv.isShiftLocked) return
        if (currentInputConnection == null) return
        val info = currentInputEditorInfo ?: return
        val inputType = info.inputType
        val inputClass = inputType and InputType.TYPE_MASK_CLASS
        if (inputClass != InputType.TYPE_CLASS_TEXT) {
            kv.setShifted(false)
            return
        }

        val variation = inputType and InputType.TYPE_MASK_VARIATION
        val isPasswordInput = variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
        kv.setPasswordField(isPasswordInput)
        if (variation == InputType.TYPE_TEXT_VARIATION_URI ||
            variation == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS ||
            variation == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS ||
            isPasswordInput ||
            variation == InputType.TYPE_TEXT_VARIATION_FILTER) {
            kv.setShifted(false)
            return
        }

        var reqModes = 0
        if ((inputType and InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS) != 0) {
            reqModes = reqModes or android.text.TextUtils.CAP_MODE_CHARACTERS
        }
        if ((inputType and InputType.TYPE_TEXT_FLAG_CAP_WORDS) != 0) {
            reqModes = reqModes or android.text.TextUtils.CAP_MODE_WORDS
        }
        if ((inputType and InputType.TYPE_TEXT_FLAG_CAP_SENTENCES) != 0) {
            reqModes = reqModes or android.text.TextUtils.CAP_MODE_SENTENCES
        }
        if (reqModes == 0) {
            kv.setShifted(false)
            return
        }

        // Evaluate auto-caps purely from shadowed context (zero synchronous Binder IPC).
        // Matches Gboard/OpenBoard: never stall the main thread on ic.getCursorCapsMode()
        // or ic.getTextBeforeCursor() while the target app is animating the IME window.
        val ctx = cachedSurroundingContext
        var shouldShift = if (ctx.isEmpty() && currentSelStart > 0) {
            (info.initialCapsMode and reqModes) != 0
        } else {
            android.text.TextUtils.getCapsMode(ctx, ctx.length, reqModes) != 0
        }

        // Support Bengali Dari ('।') as sentence terminator for English
        if (!shouldShift && ctx.isNotEmpty()) {
            if (ctx.endsWith("। ") || ctx.endsWith("।\n") || ctx == "।") {
                shouldShift = true
            }
        }

        kv.setShifted(shouldShift)
    }

    /**
     * Refreshes the surrounding text context in the Rust AI scorer.
     *
     * Run on a background coroutine (Dispatchers.IO for the Binder IPC call to
     * getTextBeforeCursor, then switch to Default for the Rust call) so the
     * main thread is never blocked.
     */
    /**
     * Shows a brief in-strip notification or error banner.
     */
    private fun showNotice(message: String, icon: ImageVector? = Icons.Filled.Warning, durationMs: Long = 3500L) {
        _candidateState.value = CandidateStripState.Notice(
            message = message,
            icon = icon,
            onDismiss = {
                _candidateState.value = CandidateStripState.Empty
                updateCandidatesVisibility()
            }
        )
        updateCandidatesVisibility()
        serviceScope.launch {
            kotlinx.coroutines.delay(durationMs)
            withContext(Dispatchers.Main) {
                if (_candidateState.value is CandidateStripState.Notice) {
                    _candidateState.value = CandidateStripState.Empty
                    updateCandidatesVisibility()
                }
            }
        }
    }

    private fun updateCachedContextAfterCommit(committed: String, deleteBefore: Int = 0): String {
        val base = if (deleteBefore > 0) {
            cachedSurroundingContext.dropLast(deleteBefore.coerceAtMost(cachedSurroundingContext.length))
        } else {
            cachedSurroundingContext
        }
        val updated = ComposingSessionHelper.sanitizeUtf16((base + committed).takeLast(CONTEXT_CHAR_LIMIT))
        cachedSurroundingContext = updated
        return updated
    }

    private fun refreshSurroundingContext() {
        if (isCurrentFieldPrivate || (currentMode != InputViewMode.KEYBOARD && currentMode != InputViewMode.EMOJI_SEARCH)) {
            if (isCurrentFieldPrivate) {
                clearCandidates()
            }
            return
        }
        refreshContextJob?.cancel()
        avroStripJob?.cancel()
        val gen = refreshContextGen.incrementAndGet()
        refreshContextJob = serviceScope.launch {
            kotlinx.coroutines.delay(120L)
            if (gen != refreshContextGen.get() || isCurrentFieldPrivate || (currentMode != InputViewMode.KEYBOARD && currentMode != InputViewMode.EMOJI_SEARCH)) return@launch

            val isIdleOnMain = withContext(Dispatchers.Main) {
                !isCurrentFieldPrivate && preeditShadow.isEmpty() && rawInputBuffer.isEmpty() && !session.isComposing()
            }
            if (!isIdleOnMain || gen != refreshContextGen.get()) return@launch

            val (contextText, afterText) = withContext(Dispatchers.IO) {
                try {
                    kotlinx.coroutines.withTimeout(500L) {
                        val ic = currentInputConnection
                        val before = ic?.getTextBeforeCursor(CONTEXT_CHAR_LIMIT, 0)?.toString() ?: ""
                        val after = ic?.getTextAfterCursor(64, 0)?.toString() ?: ""
                        Pair(before, after)
                    }
                } catch (_: kotlinx.coroutines.TimeoutCancellationException) {
                    // Target app is unresponsive (e.g. Chromium WebView under heavy load);
                    // skip context update rather than blocking the IO dispatcher indefinitely.
                    Pair("", "")
                } catch (e: java.util.concurrent.CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Prevent DeadObjectException or RemoteException if target app detached/died
                    Pair("", "")
                }
            }
            val safeContextText = ComposingSessionHelper.sanitizeUtf16(contextText)
            val safeAfterText = ComposingSessionHelper.sanitizeUtf16(afterText)
            cachedSurroundingContext = safeContextText
            cachedAfterContext = safeAfterText
            val effectiveContext = safeContextText
            val queryLayout = session.getLayout()
            withContext(Dispatchers.Default) {
                if (gen != refreshContextGen.get() || isCurrentFieldPrivate || preeditShadow.isNotEmpty() || session.isComposing()) {
                    return@withContext
                }
                // Only overwrite session context if IPC returned genuine text;
                // never erase valid shadow context accumulated from committed words.
                if (safeContextText.isNotEmpty()) {
                    session.setContext(safeContextText)
                }
                session.setRightContext(safeAfterText)
                // Asynchronous background next-word prediction: keep UI thread 120 FPS.
                // suppressNextWordAfterCommit is set when a word is committed via space/tap.
                // It is cleared on the first keystroke of the next word, preventing the
                // "post-space flash" where predictions briefly overwrite the empty strip.
                val allowNextWordNow = keyboardPrefs.isNextWordActive(queryLayout)
                if (!isCurrentFieldPrivate && preeditShadow.isEmpty() &&
                    effectiveContext.isNotBlank() && (!suppressNextWordAfterCommit || allowNextWordNow)) {
                    val retroCorrection = try {
                        session.getRetroCorrection()
                    } catch (_: Exception) {
                        null
                    }
                    if (isCurrentFieldPrivate || preeditShadow.isNotEmpty() || session.isComposing()) {
                        return@withContext
                    }
                    if (retroCorrection != null) {
                        withContext(Dispatchers.Main) {
                            if (!isCurrentFieldPrivate && preeditShadow.isEmpty() && rawInputBuffer.isEmpty() &&
                                activeInspectedWord == null && !suppressNextWordAfterCommit &&
                                session.getLayout() == queryLayout) {
                                if (_candidateState.value !is CandidateStripState.Undo) {
                                    _candidateState.value = CandidateStripState.RetroCorrectionChip(
                                        originalWord = retroCorrection.originalWord,
                                        replacementWord = retroCorrection.replacementWord,
                                        reason = retroCorrection.reason,
                                        onApply = { applyRetroCorrectionSafe(retroCorrection) },
                                        onDismiss = {
                                            session.recordRetroCorrectionDismissed(true)
                                            _candidateState.value = CandidateStripState.Empty
                                            updateCandidatesVisibility()
                                        }
                                    )
                                    updateCandidatesVisibility()
                                }
                            }
                        }
                    } else if (keyboardPrefs.isNextWordActive(queryLayout)) {
                        val trimmedCtx = effectiveContext.trimEnd()
                        val lastCh = trimmedCtx.lastOrNull()
                        val isSentenceBoundary = lastCh == '।' || lastCh == '॥' || lastCh == '.' || lastCh == '?' || lastCh == '!'
                        val nextWords = if (isSentenceBoundary) {
                            emptyList()
                        } else {
                            try {
                                session.predictNextWords(5u)
                            } catch (_: Exception) {
                                emptyList()
                            }
                        }
                        if (nextWords.isNotEmpty()) {
                            withContext(Dispatchers.Main) {
                                if (!isCurrentFieldPrivate && preeditShadow.isEmpty() && rawInputBuffer.isEmpty() &&
                                    activeInspectedWord == null &&
                                    session.getLayout() == queryLayout) {
                                    if (_candidateState.value !is CandidateStripState.Undo) {
                                        val curCandidates = (_candidateState.value as? CandidateStripState.Candidates)?.items
                                        val trimmedCtx = effectiveContext.trimEnd()
                                        // If strip already displays predictions with the exact same top candidate,
                                        // or if predictions were already published for this context, avoid redundant recomposition churn
                                        if (trimmedCtx != lastPredictedContext && (curCandidates.isNullOrEmpty() || curCandidates.firstOrNull()?.text != nextWords.firstOrNull())) {
                                            lastPredictedContext = trimmedCtx
                                            publishCandidates(nextWords, annotateHomophones = false)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun applyRetroCorrectionSafe(retro: com.lekhani.android.ffi.RetroCorrection) {
        val ic = currentInputConnection ?: return
        ic.beginBatchEdit()
        try {
            ic.deleteSurroundingText(retro.charsToBackspace.toInt(), 0)
            ic.commitText(retro.textToCommit, 1)
        } finally {
            ic.endBatchEdit()
        }
        try {
            session.applyRetroCorrection(retro)
        } catch (_: Exception) {
        }
        clearCandidates()
        refreshSurroundingContext()
    }

    private fun commitVoiceTranscript(transcript: String) {
        val cleaned = transcript.trim().replace(Regex("\\s{2,}"), " ")
        if (cleaned.isBlank()) {
            clearVoiceComposingPreview()
            return
        }
        val hadVoiceComposing = voiceComposingActive
        voiceComposingActive = false
        if (!hadVoiceComposing) {
            finalizeComposingTextBeforeOverlay()
        }
        val prevChar = cachedSurroundingContext.lastOrNull()
        val needsLeadingSpace = prevChar != null &&
            !prevChar.isWhitespace() &&
            prevChar !in charArrayOf('(', '[', '{', '"', '\'', '“', '‘', '\n', '\r')
        val toCommit = if (needsLeadingSpace) " $cleaned" else cleaned
        lastComposingMutationTimeMs = android.os.SystemClock.uptimeMillis()
        currentInputConnection?.commitText(toCommit, 1)
        preeditShadow = ""
        composingCursorTrusted = false
        if (!isCurrentFieldPrivate) {
            undoController.setUndo(UndoInfo(originalText = "", committedText = toCommit))
        }
        refreshSurroundingContext()
    }

    private fun finalizeComposingTextBeforeOverlay() {
        if (session.isComposing() || preeditShadow.isNotEmpty()) {
            currentInputConnection?.finishComposingText()
            session.reset()
            preeditShadow = ""
            contextBeforeComposing = ""
            rawInputBuffer.clear()
            activeInspectedWord = null
            composingCursorTrusted = false
            clearCandidates()
        }
    }

    /**
     * Safely updates composing text with atomic batch editing.
     * Prevents duplicate characters by letting setComposingText replace
     * existing composing spans without premature commit flushes.
     */
    private fun setComposingTextSafe(ic: InputConnection, preedit: String) {
        lastComposingMutationTimeMs = android.os.SystemClock.uptimeMillis()
        val (newShadow, trusted) = ComposingSessionHelper.setComposingTextSafe(ic, preedit, preeditShadow)
        preeditShadow = newShadow
        composingCursorTrusted = trusted
    }

    private fun updateAvroStripForWordAtCursor(ic: InputConnection) {
        if (currentMode != InputViewMode.KEYBOARD) return
        val layout = session.getLayout()
        if (layout != LekhaniLayoutType.AVRO && layout != LekhaniLayoutType.LPS_PHONETIC) return
        if (isCurrentFieldPrivate) return
        if (session.isComposing() || preeditShadow.isNotEmpty()) return

        val curState = _candidateState.value
        if (curState is CandidateStripState.Selection ||
            curState is CandidateStripState.SwipeDeletePreview ||
            curState is CandidateStripState.EmojiSearch
        ) {
            return
        }

        val curItems = (_candidateState.value as? CandidateStripState.Candidates)?.items
        val predictedSnapshot = lastPredictedContext
        val suppressSnapshot = suppressNextWordAfterCommit

        avroStripJob?.cancel()
        val avroGen = refreshContextGen.incrementAndGet()
        avroStripJob = serviceScope.launch {
            kotlinx.coroutines.delay(80L)
            if (avroGen != refreshContextGen.get()) return@launch
            val initialLayout = session.getLayout()
            if (currentMode != InputViewMode.KEYBOARD ||
                (initialLayout != LekhaniLayoutType.AVRO && initialLayout != LekhaniLayoutType.LPS_PHONETIC) ||
                isCurrentFieldPrivate ||
                session.isComposing() ||
                preeditShadow.isNotEmpty()
            ) {
                return@launch
            }

            val (before, after) = withContext(Dispatchers.IO) {
                try {
                    kotlinx.coroutines.withTimeout(500L) {
                        val b = ic.getTextBeforeCursor(CONTEXT_CHAR_LIMIT, 0)?.toString() ?: ""
                        val a = ic.getTextAfterCursor(64, 0)?.toString() ?: ""
                        Pair(b, a)
                    }
                } catch (e: java.util.concurrent.CancellationException) {
                    throw e
                } catch (_: Exception) {
                    Pair("", "")
                }
            }

            if (avroGen != refreshContextGen.get()) return@launch
            cachedSurroundingContext = ComposingSessionHelper.sanitizeUtf16(before)
            cachedAfterContext = ComposingSessionHelper.sanitizeUtf16(after)
            val lastBeforeChar = before.lastOrNull()
            val cursorAtWordBoundary = before.isEmpty() ||
                lastBeforeChar == null ||
                lastBeforeChar.isWhitespace() ||
                lastBeforeChar in SMART_PUNCTUATION_CHARS
            if (cursorAtWordBoundary) {
                val trimmedBefore = before.trimEnd()
                val lastTrimmed = trimmedBefore.lastOrNull()
                val isSentenceBoundary = lastTrimmed == '।' || lastTrimmed == '॥' ||
                    lastTrimmed == '.' || lastTrimmed == '?' || lastTrimmed == '!'
                val nextWords = if (trimmedBefore.isNotEmpty() &&
                    !isSentenceBoundary &&
                    keyboardPrefs.isNextWordActive(initialLayout)
                ) {
                    withContext(Dispatchers.Default) {
                        session.setContext(trimmedBefore)
                        session.setRightContext(after)
                        try {
                            session.predictNextWords(5u)
                        } catch (_: Exception) {
                            emptyList()
                        }
                    }
                } else {
                    emptyList()
                }
                withContext(Dispatchers.Main) {
                    if (avroGen == refreshContextGen.get() &&
                        currentMode == InputViewMode.KEYBOARD &&
                        !session.isComposing() &&
                        preeditShadow.isEmpty() &&
                        rawInputBuffer.isEmpty()
                    ) {
                        if (nextWords.isNotEmpty()) {
                            lastPredictedContext = trimmedBefore
                            publishCandidates(nextWords, annotateHomophones = false)
                        } else {
                            clearCandidates()
                        }
                    }
                }
                return@launch
            }

            val res = withContext(Dispatchers.Default) {
                avroInspectionCoordinator.inspectWordAtCursorText(
                    before = before,
                    after = after,
                    mainSession = session,
                    currentCandidateItems = curItems,
                    lastPredictedContext = predictedSnapshot,
                    suppressNextWordAfterCommit = suppressSnapshot,
                )
            }

            val latestLayout = session.getLayout()
            val lpsChips: List<com.lekhani.android.ffi.LpsLetterChipItem> =
                if (res is AvroInspectionResult.Update &&
                    latestLayout == LekhaniLayoutType.LPS_PHONETIC &&
                    keyboardPrefs.lpsDisambiguationChips
                ) {
                    avroInspectionCoordinator.activeInspectedWord?.word?.let {
                        try {
                            session.getLpsLetterChipsForWord(it)
                        } catch (_: Exception) {
                            emptyList()
                        }
                    } ?: emptyList()
                } else {
                    emptyList()
                }

            withContext(Dispatchers.Main) {
                if (avroGen != refreshContextGen.get()) return@withContext
                val mainLayout = session.getLayout()
                if (currentMode != InputViewMode.KEYBOARD ||
                    (mainLayout != LekhaniLayoutType.AVRO && mainLayout != LekhaniLayoutType.LPS_PHONETIC) ||
                    isCurrentFieldPrivate ||
                    session.isComposing() ||
                    preeditShadow.isNotEmpty() ||
                    rawInputBuffer.isNotEmpty()
                ) {
                    return@withContext
                }

                when (res) {
                    is AvroInspectionResult.NoChange -> Unit
                    is AvroInspectionResult.Clear -> {
                        clearCandidates()
                    }
                    is AvroInspectionResult.Update -> {
                        res.newPredictedContext?.let { lastPredictedContext = it }
                        emitCandidateState(CandidateStripState.Candidates(res.items, lpsChips = lpsChips))
                    }
                }
            }
        }
    }

    // Constants

    companion object {
        private const val TAG = "LekhaniIME"
        private const val PREFS_NAME = KeyboardPreferences.PREFS_NAME
        const val PREF_LAYOUT = "active_layout"
        /**
         * Number of characters before the cursor fetched for AI context.
         * 256 chars covers ~2-3 sentences — sufficient for bigram/trigram scoring
         * without excessive Binder IPC payload.
         */
        private const val CONTEXT_CHAR_LIMIT = 256
        private val SMART_PUNCTUATION_CHARS = setOf('।', '॥', '.', ',', '?', '!', ';', ':', ')', ']', '}', '"', '\'', '\n')
        private val BENGALI_VOWEL_KARS = mapOf(
            'া' to "a",
            'ি' to "i",
            'ী' to "I",
            'ু' to "u",
            'ূ' to "U",
            'ৃ' to "rri",
            'ে' to "e",
            'ৈ' to "oi",
            'ো' to "o",
            'ৌ' to "ou"
        )
    }
}
