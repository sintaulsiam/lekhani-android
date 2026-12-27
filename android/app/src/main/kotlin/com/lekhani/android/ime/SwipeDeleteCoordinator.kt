package com.lekhani.android.ime

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import android.view.inputmethod.ExtractedTextRequest
import android.view.inputmethod.InputConnection
import com.lekhani.android.data.settings.KeyboardPreferences
import com.lekhani.android.ui.candidate.CandidateStripState
import com.lekhani.android.ui.candidate.DeleteGranularity
import com.lekhani.android.ui.candidate.UndoInfo

/**
 * Coordinates swipe-backspace word deletion preview, in-app selection highlighting,
 * copy/cut actions, and undo state emission without cluttering [LekhaniInputMethodService].
 */
internal class SwipeDeleteCoordinator(
    private val context: Context,
    private val keyboardPrefs: KeyboardPreferences,
    private val getPreeditShadow: () -> String,
    private val clearPreeditAndResetSession: () -> Unit,
    private val getCurrentSelEnd: () -> Int,
    private val publishPreviewState: (CandidateStripState) -> Unit,
    private val restoreStateAfterCancel: () -> Unit,
    private val onKeyFeedback: () -> Unit,
    private val cancelCanvasSwipeDelete: () -> Unit,
    private val onWordDeletedWithUndo: (UndoInfo) -> Unit,
    private val onCommitCleanup: () -> Unit,
    private val isPrivateFieldProvider: () -> Boolean = { false },
) {
    var isActive: Boolean = false
        private set
    @Volatile
    var suppressRecomposeUntilMs: Long = 0L
        private set
    private var anchorCursor: Int = -1
    private var previewText: String = ""
    @Volatile
    private var snapshotText: String = ""

    fun isRecomposeSuppressed(): Boolean =
        android.os.SystemClock.uptimeMillis() < suppressRecomposeUntilMs

    fun reset() {
        isActive = false
        anchorCursor = -1
        previewText = ""
        snapshotText = ""
    }

    private fun restoreAnchorAndReset(ic: InputConnection?) {
        if (anchorCursor >= 0 && keyboardPrefs.swipeDeleteHighlightInApp) {
            ic?.setSelection(anchorCursor, anchorCursor)
        }
        reset()
    }

    fun handlePreview(ic: InputConnection?, wordCount: Int) {
        if (wordCount <= 0) {
            if (isActive) {
                restoreAnchorAndReset(ic)
            }
            restoreStateAfterCancel()
            return
        }

        if (!isActive) {
            isActive = true
            val selEnd = getCurrentSelEnd()
            anchorCursor = if (selEnd >= 0) {
                selEnd
            } else {
                try {
                    val extracted = ic?.getExtractedText(ExtractedTextRequest(), 0)
                    if (extracted != null && extracted.selectionEnd >= 0) extracted.selectionEnd else -1
                } catch (_: Exception) {
                    -1
                }
            }
            snapshotText = try {
                ic?.getTextBeforeCursor(1024, 0)?.toString() ?: ""
            } catch (_: Exception) {
                ""
            }
            if (snapshotText.isEmpty() && getPreeditShadow().isEmpty()) {
                reset()
                cancelCanvasSwipeDelete()
                restoreStateAfterCancel()
                return
            }
        }

        val computed = computePreviewText(wordCount)
        if (computed.isEmpty()) {
            restoreAnchorAndReset(ic)
            cancelCanvasSwipeDelete()
            restoreStateAfterCancel()
            return
        }

        previewText = computed

        if (keyboardPrefs.swipeDeleteHighlightInApp && anchorCursor >= 0) {
            val selStart = maxOf(0, anchorCursor - computed.length)
            ic?.setSelection(selStart, anchorCursor)
        }

        if (isPrivateFieldProvider()) {
            return
        }

        publishPreviewState(
            CandidateStripState.SwipeDeletePreview(
                previewText = computed,
                wordCount = wordCount,
                granularity = DeleteGranularity.WORD,
                onCopy = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(createClipData("Lekhani", computed))
                    onKeyFeedback()
                    restoreAnchorAndReset(ic)
                    cancelCanvasSwipeDelete()
                    restoreStateAfterCancel()
                },
                onCut = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(createClipData("Lekhani", computed))
                    onKeyFeedback()
                    cancelCanvasSwipeDelete()
                    commitDelete(ic, wordCount)
                }
            )
        )
    }

    private fun createClipData(label: String, text: String): ClipData {
        val clip = ClipData.newPlainText(label, text)
        if (isPrivateFieldProvider() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            clip.description.extras = (clip.description.extras ?: PersistableBundle()).apply {
                putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
            }
        }
        return clip
    }

    fun computePreviewText(wordCount: Int): String {
        if (wordCount <= 0) return ""
        var remainingWords = wordCount
        val buffer = StringBuilder()
        val shadow = getPreeditShadow()
        if (shadow.isNotEmpty()) {
            buffer.append(shadow)
            remainingWords--
        }
        if (remainingWords > 0 && snapshotText.isNotEmpty()) {
            var charsToDelete = 0
            var wordsFound = 0
            var inWord = false
            for (i in snapshotText.length - 1 downTo 0) {
                val ch = snapshotText[i]
                val isDelimiter = ch.isWhitespace() || isWordBoundaryPunctuation(ch)
                if (!isDelimiter) {
                    inWord = true
                } else if (inWord) {
                    wordsFound++
                    inWord = false
                    if (wordsFound >= remainingWords) break
                }
                charsToDelete++
            }
            if (charsToDelete > 0) {
                val committed = snapshotText.takeLast(charsToDelete)
                if (buffer.isNotEmpty()) {
                    buffer.insert(0, committed)
                } else {
                    buffer.append(committed)
                }
            }
        }
        return buffer.toString()
    }

    fun commitDelete(ic: InputConnection?, wordCount: Int) {
        if (wordCount <= 0 || ic == null) return

        val previewToDelete = previewText.ifEmpty { computePreviewText(wordCount) }
        val wasHighlightingInApp =
            isActive && keyboardPrefs.swipeDeleteHighlightInApp && anchorCursor >= 0
        reset()

        if (previewToDelete.isEmpty()) return

        val shadowLen = getPreeditShadow().length
        ic.beginBatchEdit()
        try {
            if (shadowLen > 0) {
                clearPreeditAndResetSession()
                ic.setComposingText("", 0)
            }
            if (wasHighlightingInApp) {
                ic.commitText("", 0)
            } else {
                val extraBefore = (previewToDelete.length - shadowLen).coerceAtLeast(0)
                if (extraBefore > 0) {
                    ic.deleteSurroundingText(extraBefore, 0)
                }
            }
        } finally {
            ic.endBatchEdit()
        }

        suppressRecomposeUntilMs = android.os.SystemClock.uptimeMillis() + RECOMPOSE_COOLDOWN_MS
        if (!isPrivateFieldProvider()) {
            onWordDeletedWithUndo(UndoInfo(originalText = previewToDelete, committedText = ""))
        }
        onCommitCleanup()
    }

    companion object {
        const val RECOMPOSE_COOLDOWN_MS = 250L
    }

    private fun isWordBoundaryPunctuation(ch: Char): Boolean =
        ch == ',' || ch == '.' || ch == '/' || ch == '\\' ||
            ch == ';' || ch == ':' || ch == '!' || ch == '?' ||
            ch == '।' || ch == '(' || ch == ')' || ch == '[' || ch == ']' ||
            ch == '-' || ch == '_' || ch == '='
}
