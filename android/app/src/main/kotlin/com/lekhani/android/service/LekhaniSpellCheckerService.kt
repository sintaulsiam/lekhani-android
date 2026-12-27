package com.lekhani.android.service

import android.service.textservice.SpellCheckerService
import android.util.Log
import android.view.textservice.SuggestionsInfo
import android.view.textservice.TextInfo
import com.lekhani.android.data.avro.AvroReverseTransliterator
import com.lekhani.android.data.dictionary.LekhaniDictionaryManager
import com.lekhani.android.ffi.AndroidLekhaniSession
import com.lekhani.android.ffi.LekhaniLayoutType

/**
 * LekhaniSpellCheckerService
 *
 * System-integrated, 100% on-device Android [SpellCheckerService].
 * Provides zero-telemetry Bengali and English spell checking and suggestions
 * to all Android apps and edit fields.
 *
 * Characteristics:
 *   - Zero Network: Completely local verification via Lekhani engine.
 *   - Fast execution: Cache-accelerated Trie and phonetic transliteration lookup.
 *   - Bilingual: Intelligently verifies both Bengali script and English text.
 */
class LekhaniSpellCheckerService : SpellCheckerService() {

    override fun createSession(): Session {
        return LekhaniSpellCheckerSession(LekhaniDictionaryManager.getStorageFilesDir(applicationContext))
    }

    private class LekhaniSpellCheckerSession(
        private val filesDir: java.io.File,
    ) : Session() {

        private var session: AndroidLekhaniSession? = null

        override fun onCreate() {
            val s = AndroidLekhaniSession()
            val dictDir = java.io.File(filesDir, "dictionaries")
            if (dictDir.exists()) {
                runCatching { com.lekhani.android.ffi.setDictionaryDirectory(dictDir.absolutePath) }
            }
            session = s
        }

        override fun onClose() {
            super.onClose()
            val s = session
            session = null
            runCatching { s?.destroy() }
        }

        override fun onGetSuggestions(textInfo: TextInfo?, suggestionsLimit: Int): SuggestionsInfo {
            val raw = textInfo?.text?.trim()
            if (raw.isNullOrEmpty()) {
                return SuggestionsInfo(SuggestionsInfo.RESULT_ATTR_IN_THE_DICTIONARY, emptyArray())
            }

            val limit = suggestionsLimit.coerceIn(1, 10)
            val isBengali = AvroReverseTransliterator.isBengaliWord(raw)

            return try {
                if (isBengali) {
                    checkBengaliWord(raw, limit)
                } else {
                    checkEnglishWord(raw, limit)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error checking spelling: ${e.message}")
                SuggestionsInfo(SuggestionsInfo.RESULT_ATTR_IN_THE_DICTIONARY, emptyArray())
            }
        }

        override fun onGetSuggestionsMultiple(
            textInfos: Array<out TextInfo>?,
            suggestionsLimit: Int,
            sequentialWords: Boolean
        ): Array<SuggestionsInfo> {
            val infos = textInfos ?: return emptyArray()
            return Array(infos.size) { i ->
                onGetSuggestions(infos[i], suggestionsLimit)
            }
        }

        private fun checkBengaliWord(word: String, limit: Int): SuggestionsInfo {
            val s = session ?: return SuggestionsInfo(SuggestionsInfo.RESULT_ATTR_IN_THE_DICTIONARY, emptyArray())
            // 1. Check if word is already a known user word
            val userWords = s.getUserWords()
            if (userWords.contains(word)) {
                return SuggestionsInfo(SuggestionsInfo.RESULT_ATTR_IN_THE_DICTIONARY, emptyArray())
            }

            // 2. Check custom user autocorrect rules
            val userAutocorrect = s.getAutocorrectRules()
            if (userAutocorrect.containsKey(word)) {
                val replacement = userAutocorrect[word]
                val suggestions = if (!replacement.isNullOrEmpty()) arrayOf(replacement) else emptyArray()
                return SuggestionsInfo(SuggestionsInfo.RESULT_ATTR_LOOKS_LIKE_TYPO, suggestions)
            }

            // 3. Transliterate via Avro phonetic reverse-lookup, feeding key-by-key
            val avroKey = AvroReverseTransliterator.bengaliToAvro(word)
            s.reset()
            s.setLayout(LekhaniLayoutType.AVRO)
            var result: com.lekhani.android.ffi.TypingResult? = null
            for (ch in avroKey) {
                result = s.processKey(ch.toString())
            }

            if (result != null && result.candidates.isNotEmpty()) {
                val topMatch = result.candidates.first()
                if (topMatch == word) {
                    return SuggestionsInfo(SuggestionsInfo.RESULT_ATTR_IN_THE_DICTIONARY, emptyArray())
                }

                val suggestions = result.candidates
                    .filter { it != word }
                    .take(limit)
                    .toTypedArray()

                return SuggestionsInfo(SuggestionsInfo.RESULT_ATTR_LOOKS_LIKE_TYPO, suggestions)
            }

            return SuggestionsInfo(SuggestionsInfo.RESULT_ATTR_LOOKS_LIKE_TYPO, emptyArray())
        }

        private fun checkEnglishWord(word: String, limit: Int): SuggestionsInfo {
            val s = session ?: return SuggestionsInfo(SuggestionsInfo.RESULT_ATTR_IN_THE_DICTIONARY, emptyArray())
            s.reset()
            s.setLayout(LekhaniLayoutType.ENGLISH)
            var result: com.lekhani.android.ffi.TypingResult? = null
            for (ch in word) {
                result = s.processKey(ch.toString())
            }

            if (result != null && result.candidates.isNotEmpty()) {
                val topMatch = result.candidates.first()
                if (topMatch.equals(word, ignoreCase = true)) {
                    return SuggestionsInfo(SuggestionsInfo.RESULT_ATTR_IN_THE_DICTIONARY, emptyArray())
                }

                val suggestions = result.candidates
                    .filter { !it.equals(word, ignoreCase = true) }
                    .take(limit)
                    .toTypedArray()

                return SuggestionsInfo(SuggestionsInfo.RESULT_ATTR_LOOKS_LIKE_TYPO, suggestions)
            }

            return SuggestionsInfo(SuggestionsInfo.RESULT_ATTR_LOOKS_LIKE_TYPO, emptyArray())
        }
    }

    companion object {
        private const val TAG = "LekhaniSpellChecker"
    }
}
