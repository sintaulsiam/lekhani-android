package com.lekhani.android.voice

import java.util.Locale

/**
 * Shared post-processor for both Sherpa-ONNX and System Voice ASR transcripts.
 *
 * Handles:
 * - Whitespace normalization (collapses double spaces, strips stray space before punctuation).
 * - All-caps English Zipformer output normalization (LibriSpeech style -> natural case) while
 *   preserving standalone pronoun `I` and contractions (`I'm`, `I've`, `I'll`, `I'd`).
 * - Optional spoken punctuation commands (English & Bengali).
 * - Smart sentence-start capitalization based on preceding editor context.
 */
object VoiceTextPostProcessor {

    private val MULTI_SPACE_REGEX = Regex("""[ \t]{2,}""")
    private val ENGLISH_PRONOUN_I_REGEX = Regex("""\bi(?=('m|'ve|'ll|'d)\b|\b)""")
    private val SPACE_BEFORE_PUNCT_REGEX = Regex("""[ \t]+([,.;:!?।])""")
    private val SPACE_AROUND_NEWLINE_REGEX = Regex("""[ \t]*\n[ \t]*""")

    private val EN_SPOKEN_PUNCT: List<Pair<Regex, String>> = listOf(
        Regex("""\bquestion mark\b""", RegexOption.IGNORE_CASE) to "?",
        Regex("""\bexclamation (?:mark|point)\b""", RegexOption.IGNORE_CASE) to "!",
        Regex("""\b(?:full stop|period)\b""", RegexOption.IGNORE_CASE) to ".",
        Regex("""\bcomma\b""", RegexOption.IGNORE_CASE) to ",",
        Regex("""\bnew ?line\b""", RegexOption.IGNORE_CASE) to "\n",
    )

    private val BN_SPOKEN_PUNCT: List<Pair<Regex, String>> = listOf(
        Regex("""প্রশ্নবোধক(?: চিহ্ন)?""") to "?",
        Regex("""(?:বিস্ময়সূচক|আশ্চর্যবোধক)(?: চিহ্ন)?""") to "!",
        Regex("""(?:দাঁড়ি|দাড়ি)""") to "।",
        Regex("""কমা""") to ",",
        Regex("""নতুন লাইন""") to "\n",
    )

    /**
     * Returns true if the start of a new English utterance should be capitalized
     * given the text immediately before the cursor.
     */
    fun shouldCapitalizeStart(contextBefore: CharSequence): Boolean {
        var i = contextBefore.length - 1
        while (i >= 0 && (contextBefore[i] == ' ' || contextBefore[i] == '\t')) {
            i--
        }
        if (i < 0) return true
        val ch = contextBefore[i]
        return ch == '.' || ch == '!' || ch == '?' || ch == '।' || ch == '\n' || ch == '\r'
    }

    /**
     * Normalizes a raw ASR transcript for display or commit.
     *
     * @param applySpokenPunctuation enable spoken punctuation replacement (set false for live partials
     *        if you prefer avoiding mid-word flicker, or true for finalized utterances).
     */
    fun normalize(
        raw: String,
        languageTag: String,
        contextBefore: CharSequence = "",
        applySpokenPunctuation: Boolean = true,
    ): String {
        var text = raw.trim().replace(MULTI_SPACE_REGEX, " ")
        if (text.isEmpty()) return ""

        val isEnglish = languageTag.startsWith("en")
        if (isEnglish) {
            // Official k2-fsa English Zipformer emits ALL-CAPS BPE tokens.
            val hasLetter = text.any { it.isLetter() }
            val hasLowerAscii = text.any { it in 'a'..'z' }
            if (hasLetter && !hasLowerAscii) {
                text = text.lowercase(Locale.ROOT)
                text = ENGLISH_PRONOUN_I_REGEX.replace(text, "I")
            }
            if (applySpokenPunctuation) {
                for ((regex, replacement) in EN_SPOKEN_PUNCT) {
                    text = regex.replace(text, replacement)
                }
            }
            text = text
                .replace(SPACE_BEFORE_PUNCT_REGEX, "$1")
                .replace(SPACE_AROUND_NEWLINE_REGEX, "\n")
                .replace(MULTI_SPACE_REGEX, " ")
                .trim(' ', '\t')
            text = capitalizeSentences(text, capitalizeFirst = shouldCapitalizeStart(contextBefore))
        } else {
            if (applySpokenPunctuation) {
                for ((regex, replacement) in BN_SPOKEN_PUNCT) {
                    text = regex.replace(text, replacement)
                }
            }
            text = text
                .replace(SPACE_BEFORE_PUNCT_REGEX, "$1")
                .replace(SPACE_AROUND_NEWLINE_REGEX, "\n")
                .replace(MULTI_SPACE_REGEX, " ")
                .trim(' ', '\t')
        }
        return text
    }

    private fun capitalizeSentences(text: String, capitalizeFirst: Boolean): String {
        if (text.isEmpty()) return text
        val sb = StringBuilder(text.length)
        var capNext = capitalizeFirst
        for (ch in text) {
            if (capNext && ch.isLetter()) {
                sb.append(ch.uppercaseChar())
                capNext = false
            } else {
                sb.append(ch)
                if (ch == '.' || ch == '!' || ch == '?' || ch == '\n') {
                    capNext = true
                }
            }
        }
        return sb.toString()
    }
}
