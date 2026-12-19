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

    /**
     * Takes at most the last [maxChars] UTF-16 units without splitting a surrogate pair,
     * and strips any unpaired surrogates so UniFFI UTF-8 encoding never throws [MalformedInputException].
     */
    fun safeTakeLastForFfi(text: String, maxChars: Int): String {
        if (text.isEmpty() || maxChars <= 0) return ""
        var start = (text.length - maxChars).coerceAtLeast(0)
        if (start > 0 && start < text.length && Character.isLowSurrogate(text[start])) {
            start++
        }
        val slice = if (start == 0) text else text.substring(start)
        return sanitizeUtf16(slice)
    }

    /**
     * Removes any unpaired UTF-16 surrogates from [text] (fast-path returns [text] untouched if clean).
     */
    fun sanitizeUtf16(text: String): String {
        val len = text.length
        var hasUnpaired = false
        var i = 0
        while (i < len) {
            val c = text[i]
            if (Character.isHighSurrogate(c)) {
                if (i + 1 < len && Character.isLowSurrogate(text[i + 1])) {
                    i += 2
                    continue
                }
                hasUnpaired = true
                break
            } else if (Character.isLowSurrogate(c)) {
                hasUnpaired = true
                break
            }
            i++
        }
        if (!hasUnpaired) return text

        val sb = StringBuilder(len)
        i = 0
        while (i < len) {
            val c = text[i]
            if (Character.isHighSurrogate(c)) {
                if (i + 1 < len && Character.isLowSurrogate(text[i + 1])) {
                    sb.append(c).append(text[i + 1])
                    i += 2
                    continue
                }
            } else if (!Character.isLowSurrogate(c)) {
                sb.append(c)
            }
            i++
        }
        return sb.toString()
    }
}
