package com.lekhani.android.ime

import android.view.inputmethod.InputConnection

/**
 * Encapsulates Chromium/WebView/Compose-resilient composing span verification
 * and safe `setComposingText` / cursor-jump recovery for [LekhaniInputMethodService].
 */
internal object ComposingSessionHelper {

    fun ensureCursorInComposingRegion(
        ic: InputConnection,
        isSessionComposing: Boolean,
        preeditShadow: String,
        composingCursorTrusted: Boolean,
        contextBeforeComposing: String,
        cachedSurroundingContext: String,
        onCursorJumpedAway: () -> Unit,
    ) {
        if (!isSessionComposing && preeditShadow.isEmpty()) return
        if (composingCursorTrusted) return

        val textBefore = try {
            ic.getTextBeforeCursor(preeditShadow.length + 32, 0)?.toString()
        } catch (_: Exception) {
            null
        } ?: return

        if (textBefore.isEmpty()) return

        if (textBefore.endsWith(preeditShadow) || textBefore.contains(preeditShadow)) {
            return
        }
        if (contextBeforeComposing.isNotEmpty() &&
            (textBefore == contextBeforeComposing || textBefore.endsWith(contextBeforeComposing))
        ) {
            return
        }
        if (cachedSurroundingContext.isNotEmpty() &&
            (textBefore == cachedSurroundingContext || textBefore.endsWith(cachedSurroundingContext))
        ) {
            return
        }

        val textAfter = try {
            ic.getTextAfterCursor(preeditShadow.length + 8, 0)?.toString()
        } catch (_: Exception) {
            null
        }
        if (textAfter != null &&
            (textAfter.startsWith(preeditShadow) || textAfter.contains(preeditShadow))
        ) {
            return
        }

        if (textBefore.length >= preeditShadow.length) {
            ic.finishComposingText()
            onCursorJumpedAway()
        }
    }

    /**
     * Safely updates composing text in-place. Returns the updated `(preeditShadow, composingCursorTrusted)`.
     */
    fun setComposingTextSafe(
        ic: InputConnection,
        preedit: String,
        currentShadow: String,
    ): Pair<String, Boolean> {
        var newShadow = currentShadow
        val trusted: Boolean
        ic.beginBatchEdit()
        try {
            if (preedit.isEmpty()) {
                if (currentShadow.isNotEmpty()) {
                    ic.commitText("", 1)
                    newShadow = ""
                }
                trusted = false
            } else {
                ic.setComposingText(preedit, 1)
                newShadow = preedit
                trusted = true
            }
        } finally {
            ic.endBatchEdit()
        }
        return Pair(newShadow, trusted)
    }
}
