package com.lekhani.android.ime

import android.content.Context
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputConnection
import android.widget.FrameLayout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.Dp
import com.lekhani.android.data.clipboard.LekhaniClipboardStore
import com.lekhani.android.data.emoji.EmojiRecentsManager
import com.lekhani.android.data.settings.KeyboardPreferences
import com.lekhani.android.feedback.LekhaniFeedbackManager
import com.lekhani.android.ffi.LekhaniLayoutType
import com.lekhani.android.theme.KeyboardTheme
import com.lekhani.android.ui.clipboard.ClipboardSheetView
import com.lekhani.android.ui.editor.TextEditorSheetView
import com.lekhani.android.ui.emoji.EmojiPickerView
import com.lekhani.android.ui.picker.QuickLayoutPickerSheet
import com.lekhani.android.ui.resize.KeyboardResizeOverlayView
import com.lekhani.android.ui.tools.ExtraToolsSheetView
import kotlinx.coroutines.flow.StateFlow

/**
 * Factory and lifecycle host for overlay [ComposeView] panels attached inside the IME window.
 * Eliminates repeated ComposeView attachment and ViewCompositionStrategy boilerplate from
 * [LekhaniInputMethodService].
 */
internal object ImeSheetOverlayHost {

    fun ensureOverlayView(
        context: Context,
        container: ViewGroup,
        existing: ComposeView?,
        attachLifecycle: (View) -> Unit,
        heightPx: Int = FrameLayout.LayoutParams.WRAP_CONTENT,
        content: @Composable () -> Unit,
    ): ComposeView {
        if (existing != null && existing.parent == container) {
            if (heightPx != FrameLayout.LayoutParams.WRAP_CONTENT) {
                existing.layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    heightPx,
                )
            }
            return existing
        }
        (existing?.parent as? ViewGroup)?.removeView(existing)
        val compose = ComposeView(context).apply {
            attachLifecycle(this)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent(content)
        }
        container.addView(
            compose,
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, heightPx),
        )
        return compose
    }

    fun ensureEmojiPicker(
        context: Context,
        container: ViewGroup,
        existing: ComposeView?,
        attachLifecycle: (View) -> Unit,
        themeFlow: StateFlow<KeyboardTheme>,
        paletteHeightDp: StateFlow<Dp>,
        openEpochFlow: StateFlow<Int>,
        recentsManager: EmojiRecentsManager,
        keyboardPrefs: KeyboardPreferences,
        feedbackManager: LekhaniFeedbackManager,
        getInputConnection: () -> InputConnection?,
        onBeforeEmojiCommit: () -> Unit = {},
        onBackspace: () -> Unit,
        onSpace: () -> Unit,
        onClose: () -> Unit,
        onSearchClick: (String) -> Unit,
    ): ComposeView = ensureOverlayView(context, container, existing, attachLifecycle) {
        val theme by themeFlow.collectAsState()
        val heightDp by paletteHeightDp.collectAsState()
        val openEpoch by openEpochFlow.collectAsState()
        EmojiPickerView(
            recentsManager = recentsManager,
            theme = theme,
            isEnglish = (keyboardPrefs.uiLanguage == "en"),
            paletteHeight = heightDp,
            openEpoch = openEpoch,
            onEmojiSelected = { emoji ->
                existing?.let { feedbackManager.onKeyFeedback(it) }
                onBeforeEmojiCommit()
                val ic = getInputConnection()
                ic?.finishComposingText()
                ic?.commitText(emoji, 1)
            },
            onBackspace = onBackspace,
            onSpace = onSpace,
            onTapFeedback = { existing?.let { feedbackManager.onKeyFeedback(it) } },
            onClose = onClose,
            onSearchClick = onSearchClick,
        )
    }

    fun ensureClipboardSheet(
        context: Context,
        container: ViewGroup,
        existing: ComposeView?,
        attachLifecycle: (View) -> Unit,
        themeFlow: StateFlow<KeyboardTheme>,
        paletteHeightDp: StateFlow<Dp>,
        clipboardStore: LekhaniClipboardStore,
        keyboardPrefs: KeyboardPreferences,
        getInputConnection: () -> InputConnection?,
        onBeforePaste: () -> Unit = {},
        onOpenEditor: () -> Unit,
        onClose: () -> Unit,
    ): ComposeView = ensureOverlayView(context, container, existing, attachLifecycle) {
        val theme by themeFlow.collectAsState()
        val heightDp by paletteHeightDp.collectAsState()
        ClipboardSheetView(
            clipboardStore = clipboardStore,
            theme = theme,
            sheetHeight = heightDp,
            isEnglish = (keyboardPrefs.uiLanguage == "en"),
            onPaste = { text ->
                runCatching {
                    onBeforePaste()
                    val ic = getInputConnection()
                    ic?.finishComposingText()
                    ic?.commitText(text, 1)
                }
                onClose()
            },
            onOpenEditor = onOpenEditor,
            onClose = onClose,
        )
    }

    fun ensureTextEditorSheet(
        context: Context,
        container: ViewGroup,
        existing: ComposeView?,
        attachLifecycle: (View) -> Unit,
        themeFlow: StateFlow<KeyboardTheme>,
        paletteHeightDp: StateFlow<Dp>,
        keyboardPrefs: KeyboardPreferences,
        getInputConnection: () -> InputConnection?,
        resetSelectionAnchor: () -> Unit,
        getSelBounds: () -> Pair<Int, Int>,
        sendNavKey: (Int, Boolean) -> Unit,
        sendKeyWithMeta: (Int, Int) -> Unit,
        onUpdateCandidatesVisibility: () -> Unit,
        onBeforeMutate: () -> Unit = {},
        onTapFeedback: () -> Unit = {},
        onBackspace: () -> Unit,
        onEnter: () -> Unit,
        onClose: () -> Unit,
    ): ComposeView = ensureOverlayView(context, container, existing, attachLifecycle) {
        val theme by themeFlow.collectAsState()
        val heightDp by paletteHeightDp.collectAsState()
        TextEditorSheetView(
            theme = theme,
            sheetHeight = heightDp,
            isEnglish = (keyboardPrefs.uiLanguage == "en"),
            onTapFeedback = onTapFeedback,
            onMoveLeft = { select -> sendNavKey(KeyEvent.KEYCODE_DPAD_LEFT, select) },
            onMoveRight = { select -> sendNavKey(KeyEvent.KEYCODE_DPAD_RIGHT, select) },
            onMoveUp = { select -> sendNavKey(KeyEvent.KEYCODE_DPAD_UP, select) },
            onMoveDown = { select -> sendNavKey(KeyEvent.KEYCODE_DPAD_DOWN, select) },
            onMoveHome = { select -> sendNavKey(KeyEvent.KEYCODE_MOVE_HOME, select) },
            onMoveEnd = { select -> sendNavKey(KeyEvent.KEYCODE_MOVE_END, select) },
            onSelectAll = {
                onBeforeMutate()
                resetSelectionAnchor()
                val ic = getInputConnection() ?: return@TextEditorSheetView
                if (!ic.performContextMenuAction(android.R.id.selectAll)) {
                    sendKeyWithMeta(KeyEvent.KEYCODE_A, KeyEvent.META_CTRL_ON)
                }
            },
            onCut = {
                onBeforeMutate()
                resetSelectionAnchor()
                getInputConnection()?.performContextMenuAction(android.R.id.cut)
                onUpdateCandidatesVisibility()
            },
            onCopy = {
                resetSelectionAnchor()
                val ic = getInputConnection()
                ic?.performContextMenuAction(android.R.id.copy)
                val (s, e) = getSelBounds()
                val end = maxOf(s, e)
                if (end >= 0) {
                    ic?.setSelection(end, end)
                }
                onUpdateCandidatesVisibility()
            },
            onPaste = {
                onBeforeMutate()
                resetSelectionAnchor()
                getInputConnection()?.performContextMenuAction(android.R.id.paste)
                onUpdateCandidatesVisibility()
            },
            onBackspace = onBackspace,
            onEnter = onEnter,
            onClose = {
                resetSelectionAnchor()
                onClose()
            },
        )
    }

    fun bindResizeOverlay(
        overlayView: ComposeView?,
        initialScale: Float,
        initialChin: Float,
        activeTheme: KeyboardTheme,
        isEnglish: Boolean,
        onScaleLiveChange: (Float) -> Unit,
        onChinLiveChange: (Float) -> Unit,
        onConfirm: (Float, Float) -> Unit,
        onDismiss: () -> Unit,
    ) {
        overlayView?.setContent {
            KeyboardResizeOverlayView(
                initialScale = initialScale,
                initialChin = initialChin,
                theme = activeTheme,
                isEnglish = isEnglish,
                onScaleLiveChange = onScaleLiveChange,
                onChinLiveChange = onChinLiveChange,
                onConfirm = onConfirm,
                onDismiss = onDismiss,
            )
        }
        overlayView?.visibility = View.VISIBLE
    }

    fun ensureToolsMenu(
        context: Context,
        container: ViewGroup,
        existing: ComposeView?,
        attachLifecycle: (View) -> Unit,
        kbHeightPx: Int,
        themeFlow: StateFlow<KeyboardTheme>,
        openEpochFlow: StateFlow<Int>,
        keyboardPrefs: KeyboardPreferences,
        onToolSelected: (KeyboardPreferences.ToolbarTool) -> Unit,
        onToolsUpdated: (List<KeyboardPreferences.ToolbarTool>) -> Unit,
        onClose: () -> Unit,
        onEditModeChanged: (Boolean) -> Unit = {},
    ): ComposeView = ensureOverlayView(context, container, existing, attachLifecycle, heightPx = kbHeightPx) {
        val theme by themeFlow.collectAsState()
        val openEpoch by openEpochFlow.collectAsState()
        ExtraToolsSheetView(
            theme = theme,
            prefs = keyboardPrefs,
            isEnglish = (keyboardPrefs.uiLanguage == "en"),
            onToolSelected = onToolSelected,
            onToolsUpdated = onToolsUpdated,
            onClose = onClose,
            onEditModeChanged = onEditModeChanged,
            openEpoch = openEpoch,
        )
    }

    fun ensureQuickLayoutPicker(
        context: Context,
        container: ViewGroup,
        existing: ComposeView?,
        attachLifecycle: (View) -> Unit,
        kbHeightPx: Int,
        showFlow: StateFlow<Boolean>,
        themeFlow: StateFlow<KeyboardTheme>,
        getEnabledSlots: () -> List<com.lekhani.android.model.LayoutRegistry.LayoutSlot>,
        getCurrentSlot: () -> com.lekhani.android.model.LayoutRegistry.LayoutSlot,
        isEnglish: Boolean,
        onSelectSlot: (com.lekhani.android.model.LayoutRegistry.LayoutSlot) -> Unit,
        onOpenTextEditor: () -> Unit,
        onDismiss: () -> Unit,
    ): ComposeView = ensureOverlayView(
        context,
        container,
        existing,
        attachLifecycle,
        heightPx = kbHeightPx,
    ) {
        val isVisible by showFlow.collectAsState()
        val theme by themeFlow.collectAsState()
        val enabledSlots = remember(isVisible) { getEnabledSlots() }
        val currentSlot = getCurrentSlot()
        QuickLayoutPickerSheet(
            visible = isVisible,
            theme = theme,
            enabledSlots = enabledSlots,
            currentSlot = currentSlot,
            isEnglish = isEnglish,
            onSelectSlot = onSelectSlot,
            onOpenTextEditor = onOpenTextEditor,
            onDismiss = onDismiss,
        )
    }
}
