package com.lekhani.android.data.dictionary

import com.lekhani.android.net.SafeHttpsClient
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.text.Normalizer

/**
 * Pure Kotlin parser, privacy sanitizer, and JSON payload builder for
 * opt-in, zero-telemetry community dictionary & override contributions.
 *
 * Strictly drops:
 *  - Raw sentences, user_bigrams, last_committed_word, timestamps, device IDs
 *  - Digits, emails, URLs, paths, @mentions, #hashtags, mixed alphanumeric tokens
 *  - Short ambiguous tokens (latin <= 2 chars or Bengali < 2 code points)
 */
object ContributionHelper {

    const val CONTRIBUTE_ENDPOINT_URL =
        "https://lekhani-contribute-worker.sintaulsiam.workers.dev/v1/contribute"

    private const val MAX_ITEMS_PER_BUCKET = 50
    private const val MAX_ITEMS_PER_BATCH = 100
    private const val MAX_BATCH_UTF8_BYTES = 14_000
    private const val MAX_RESPONSE_BYTES = 16 * 1024

    data class BatchSubmissionResult(
        val acceptedCount: Int,
        val succeededItems: List<ContributionItem>,
        val error: Throwable? = null,
    )

    data class LearnerSnapshot(
        val learnedWords: List<String> = emptyList(),
        val observingCounts: Map<String, Int> = emptyMap(),
        val autoLearnThreshold: Int = 3,
        val candidateMemory: Map<String, String> = emptyMap(),
        val inputErrorMap: Map<String, String> = emptyMap(),
        val customUserWords: List<String> = emptyList(),
        val userBigrams: Map<String, Int> = emptyMap(),
    )

    enum class ContributionKind(val key: String) {
        OVERRIDE("override"),
        TYPO_FIX("typo_fix"),
        MISSING_WORD("missing_word"),
        SHORTHAND("shorthand"),
        WORD_BIGRAM("word_bigram"),
    }

    data class ContributionItem(
        val id: String,
        val kind: ContributionKind,
        val sourceKey: String,
        val targetBn: String,
    ) {
        fun displayLabel(): String = when (kind) {
            ContributionKind.MISSING_WORD -> targetBn
            ContributionKind.WORD_BIGRAM -> "$sourceKey + $targetBn"
            else -> "$sourceKey → $targetBn"
        }

        /** Compact 8-hex-char SHA-256 hash (~8 bytes) for bounded local dedup without storing raw words. */
        fun shortHash(): String {
            val digest = java.security.MessageDigest.getInstance("SHA-256")
                .digest(id.toByteArray(Charsets.UTF_8))
            val sb = StringBuilder(8)
            for (i in 0 until 4) {
                val b = digest[i].toInt() and 0xFF
                sb.append(HEX_CHARS[b ushr 4]).append(HEX_CHARS[b and 0x0F])
            }
            return sb.toString()
        }
    }

    private const val HEX_CHARS = "0123456789abcdef"

    fun parseLearnerSnapshot(exportJson: String): LearnerSnapshot {
        if (exportJson.isBlank()) return LearnerSnapshot()
        return runCatching {
            val root = JSONObject(exportJson)
            val learned = mutableListOf<String>()
            root.optJSONArray("learned_words")?.let { arr ->
                for (i in 0 until arr.length()) {
                    arr.optString(i).takeIf { it.isNotBlank() }?.let { learned.add(it) }
                }
            }
            val custom = mutableListOf<String>()
            root.optJSONArray("custom_user_words")?.let { arr ->
                for (i in 0 until arr.length()) {
                    arr.optString(i).takeIf { it.isNotBlank() }?.let { custom.add(it) }
                }
            }
            val observing = mutableMapOf<String, Int>()
            root.optJSONObject("observed_counts")?.let { obj ->
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = obj.optInt(k, 0)
                    if (k.isNotBlank() && v > 0) observing[k] = v
                }
            }
            val candMem = mutableMapOf<String, String>()
            root.optJSONObject("candidate_memory")?.let { obj ->
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = obj.optString(k, "")
                    if (k.isNotBlank() && v.isNotBlank()) candMem[k] = v
                }
            }
            val errMap = mutableMapOf<String, String>()
            root.optJSONObject("input_error_map")?.let { obj ->
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = obj.optString(k, "")
                    if (k.isNotBlank() && v.isNotBlank()) errMap[k] = v
                }
            }
            val bigrams = mutableMapOf<String, Int>()
            root.optJSONObject("user_bigrams")?.let { obj ->
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = obj.optInt(k, 0)
                    if (k.contains('\t') && v > 0) bigrams[k] = v
                }
            }
            val threshold = root.optInt("auto_learn_threshold", 3).coerceAtLeast(1)
            LearnerSnapshot(
                learnedWords = learned,
                observingCounts = observing,
                autoLearnThreshold = threshold,
                candidateMemory = candMem,
                inputErrorMap = errMap,
                customUserWords = custom,
                userBigrams = bigrams,
            )
        }.getOrDefault(LearnerSnapshot())
    }

    private fun nfc(text: String): String =
        Normalizer.normalize(text.trim(), Normalizer.Form.NFC)

    private fun isSafeLatinKey(raw: String): Boolean {
        val s = raw.trim()
        if (s.length <= 2 || s.length > 32) return false
        return s.all { ch -> ch in 'a'..'z' || ch in 'A'..'Z' || ch == '\'' || ch == '-' || ch == '+' }
    }

    private fun isSafeBengaliWord(raw: String): Boolean {
        val s = nfc(raw)
        val cpCount = s.codePointCount(0, s.length)
        if (cpCount < 2 || cpCount > 32) return false
        if (s.any { it.isWhitespace() || it.isDigit() }) return false
        // Must contain only Bengali script characters (U+0980..U+09FF excluding Bengali digits U+09E6..U+09EF)
        return s.all { ch -> ch.code in 0x0980..0x09FF && ch.code !in 0x09E6..0x09EF }
    }

    /**
     * Produces the sanitized, deduplicated list of contribution items eligible for
     * explicit user review. Never includes bigrams, raw sentences, or PII-like tokens.
     */
    fun buildContributionCandidates(
        snapshot: LearnerSnapshot,
        shortcuts: Map<String, String>,
        includeWordBigrams: Boolean = false,
        alreadySentHashes: Set<String> = emptySet(),
    ): List<ContributionItem> {
        val out = mutableListOf<ContributionItem>()
        val seen = mutableSetOf<String>()

        fun addIfNew(kind: ContributionKind, key: String, bn: String) {
            val cleanBn = nfc(bn)
            val cleanKey = if (kind == ContributionKind.WORD_BIGRAM) nfc(key) else key.trim().lowercase()
            if (!isSafeBengaliWord(cleanBn)) return
            when (kind) {
                ContributionKind.MISSING_WORD -> Unit
                ContributionKind.WORD_BIGRAM -> if (!isSafeBengaliWord(cleanKey)) return
                else -> if (!isSafeLatinKey(cleanKey)) return
            }
            val id = "${kind.key}:$cleanKey:$cleanBn"
            if (seen.add(id)) {
                val item = ContributionItem(id = id, kind = kind, sourceKey = cleanKey, targetBn = cleanBn)
                if (alreadySentHashes.isEmpty() || item.shortHash() !in alreadySentHashes) {
                    out.add(item)
                }
            }
        }

        snapshot.candidateMemory.forEach { (k, v) -> addIfNew(ContributionKind.OVERRIDE, k, v) }
        snapshot.inputErrorMap.forEach { (k, v) -> addIfNew(ContributionKind.TYPO_FIX, k, v) }
        shortcuts.forEach { (k, v) -> addIfNew(ContributionKind.SHORTHAND, k, v) }
        snapshot.customUserWords.forEach { w -> addIfNew(ContributionKind.MISSING_WORD, "", w) }
        snapshot.learnedWords.forEach { w -> addIfNew(ContributionKind.MISSING_WORD, "", w) }
        if (includeWordBigrams) {
            snapshot.userBigrams.keys.forEach { pair ->
                val parts = pair.split('\t')
                if (parts.size == 2) {
                    addIfNew(ContributionKind.WORD_BIGRAM, parts[0], parts[1])
                }
            }
        }

        return out
    }

    /**
     * Builds the strict zero-telemetry `schemaVersion: 1` JSON payload.
     * Contains NO userId, deviceId, timestamp, or preferences.
     */
    fun buildContributionJson(
        selected: List<ContributionItem>,
        layoutHint: String = "LPS_PHONETIC",
        pretty: Boolean = true,
    ): String {
        val overrides = JSONArray()
        val typoFixes = JSONArray()
        val missingWords = JSONArray()
        val shorthands = JSONArray()
        val wordBigrams = JSONArray()

        for (item in selected) {
            when (item.kind) {
                ContributionKind.OVERRIDE -> overrides.put(
                    JSONObject().put("latin", item.sourceKey).put("bn", item.targetBn),
                )
                ContributionKind.TYPO_FIX -> typoFixes.put(
                    JSONObject().put("wrong", item.sourceKey).put("bn", item.targetBn),
                )
                ContributionKind.MISSING_WORD -> missingWords.put(item.targetBn)
                ContributionKind.SHORTHAND -> shorthands.put(
                    JSONObject().put("abbr", item.sourceKey).put("bn", item.targetBn),
                )
                ContributionKind.WORD_BIGRAM -> wordBigrams.put(
                    JSONObject().put("prev", item.sourceKey).put("next", item.targetBn),
                )
            }
        }

        return JSONObject()
            .put("schemaVersion", 1)
            .put("layoutHint", layoutHint)
            .put("overrides", overrides)
            .put("typoFixes", typoFixes)
            .put("missingWords", missingWords)
            .put("shorthands", shorthands)
            .put("wordBigrams", wordBigrams)
            .let { if (pretty) it.toString(2) else it.toString() }
    }

    fun buildGitHubIssueUrl(payloadJson: String): String {
        val title = URLEncoder.encode("[Dictionary Suggestion] Opt-in community overrides", "UTF-8")
        val maxBodyChars = 5_500
        val bodyText = if (payloadJson.length <= maxBodyChars) {
            "```json\n$payloadJson\n```"
        } else {
            "Payload exceeded URL size limit — please paste the copied JSON below:\n\n```json\n\n```"
        }
        val body = URLEncoder.encode(bodyText, "UTF-8")
        return "https://github.com/sintaulsiam/lekhani-engine/issues/new?title=$title&body=$body"
    }

    /**
     * Splits selected items into Worker-safe batches so no bucket exceeds 50 items
     * and no UTF-8 JSON payload exceeds 14 KB (comfortably under the 16 KB Worker limit).
     */
    fun chunkItemsForSubmission(
        items: List<ContributionItem>,
        layoutHint: String = "LPS_PHONETIC",
        maxPerBucket: Int = MAX_ITEMS_PER_BUCKET,
        maxTotalItems: Int = MAX_ITEMS_PER_BATCH,
        maxUtf8Bytes: Int = MAX_BATCH_UTF8_BYTES,
    ): List<List<ContributionItem>> {
        if (items.isEmpty()) return emptyList()
        val batches = mutableListOf<List<ContributionItem>>()
        var current = mutableListOf<ContributionItem>()
        var bucketCounts = mutableMapOf<ContributionKind, Int>()

        for (item in items) {
            val currentKindCount = bucketCounts[item.kind] ?: 0
            val candidate = if (current.isEmpty()) listOf(item) else current + item
            val fitsBucket = currentKindCount < maxPerBucket
            val fitsTotal = current.size < maxTotalItems
            val fitsSize = current.isEmpty() ||
                buildContributionJson(candidate, layoutHint, pretty = false)
                    .toByteArray(Charsets.UTF_8).size <= maxUtf8Bytes

            if (fitsBucket && fitsTotal && fitsSize) {
                current.add(item)
                bucketCounts[item.kind] = currentKindCount + 1
            } else {
                if (current.isNotEmpty()) {
                    batches.add(current)
                }
                current = mutableListOf(item)
                bucketCounts = mutableMapOf(item.kind to 1)
            }
        }
        if (current.isNotEmpty()) {
            batches.add(current)
        }
        return batches
    }

    /**
     * Submits selected items in Worker-safe batches. If a later batch fails,
     * returns all previously succeeded items so the caller only marks succeeded
     * items as sent and leaves remaining items selectable for retry.
     */
    fun submitContributionsBatched(
        items: List<ContributionItem>,
        layoutHint: String = "LPS_PHONETIC",
        endpointUrl: String = CONTRIBUTE_ENDPOINT_URL,
    ): BatchSubmissionResult {
        val batches = chunkItemsForSubmission(items, layoutHint)
        var totalAccepted = 0
        val succeeded = mutableListOf<ContributionItem>()

        for (batch in batches) {
            val json = buildContributionJson(batch, layoutHint, pretty = false)
            val res = submitContribution(json, endpointUrl)
            val accepted = res.getOrElse { err ->
                return BatchSubmissionResult(
                    acceptedCount = totalAccepted,
                    succeededItems = succeeded,
                    error = err,
                )
            }
            totalAccepted += if (accepted > 0) accepted else batch.size
            succeeded.addAll(batch)
        }
        return BatchSubmissionResult(
            acceptedCount = totalAccepted,
            succeededItems = succeeded,
            error = null,
        )
    }

    /**
     * Explicitly submits ONLY the user-selected, sanitized JSON payload to the
     * zero-telemetry Cloudflare Worker endpoint. Never called automatically.
     */
    fun submitContribution(
        payloadJson: String,
        endpointUrl: String = CONTRIBUTE_ENDPOINT_URL,
    ): Result<Int> = runCatching {
        val url = SafeHttpsClient.validateHttpsUrl(endpointUrl)
        val conn = (url.openConnection() as java.net.HttpURLConnection).apply {
            requestMethod = "POST"
            instanceFollowRedirects = false
            connectTimeout = 8_000
            readTimeout = 8_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
        }
        try {
            val bytes = payloadJson.toByteArray(Charsets.UTF_8)
            conn.setFixedLengthStreamingMode(bytes.size)
            conn.outputStream.use { it.write(bytes) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.use { SafeHttpsClient.readTextBounded(it, MAX_RESPONSE_BYTES) }.orEmpty()
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code: $body")
            }
            JSONObject(body).optInt("accepted", 0)
        } finally {
            conn.disconnect()
        }
    }
}
