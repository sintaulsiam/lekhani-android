package com.lekhani.android.data.dictionary

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContributionHelperTest {

    @Test
    fun parseLearnerSnapshot_readsObservingAndOverrides() {
        val raw = """
            {
              "observed_counts": { "রেইড": 1, "টাকা": 2 },
              "learned_words": ["বাংলাদেশ"],
              "custom_user_words": ["লেখনী"],
              "auto_learn_threshold": 3,
              "candidate_memory": { "kand": "কাণ্ড" },
              "input_error_map": { "kosht": "কষ্ট" },
              "user_bigrams": { "এতো\tটাকা": 1 }
            }
        """.trimIndent()

        val snap = ContributionHelper.parseLearnerSnapshot(raw)
        assertEquals(3, snap.autoLearnThreshold)
        assertEquals(2, snap.observingCounts.size)
        assertEquals(1, snap.observingCounts["রেইড"])
        assertEquals(listOf("বাংলাদেশ"), snap.learnedWords)
        assertEquals(listOf("লেখনী"), snap.customUserWords)
        assertEquals("কাণ্ড", snap.candidateMemory["kand"])
        assertEquals("কষ্ট", snap.inputErrorMap["kosht"])
    }

    @Test
    fun buildContributionCandidates_filtersPiiAndShortTokens() {
        val snap = ContributionHelper.LearnerSnapshot(
            candidateMemory = mapOf(
                "kand" to "কাণ্ড",
                "ab" to "অব", // too short
                "user1" to "নাম", // digit in latin key
                "foo@bar" to "মেইল", // email-like
            ),
            inputErrorMap = mapOf(
                "kosht" to "কষ্ট",
                "url" to "https://a.com", // non-Bengali
            ),
            customUserWords = listOf("রেইড", "১২০", "a", "hello"),
            learnedWords = listOf("ক"),
        )
        val shortcuts = mapOf(
            "bf" to "বিএফ", // too short (len 2)
            "kmn" to "কেমন",
        )

        val items = ContributionHelper.buildContributionCandidates(snap, shortcuts)
        val ids = items.map { it.id }.toSet()
        assertTrue(ids.contains("override:kand:কাণ্ড"))
        assertTrue(ids.contains("typo_fix:kosht:কষ্ট"))
        assertTrue(ids.contains("shorthand:kmn:কেমন"))
        assertTrue(ids.contains("missing_word::রেইড"))
        assertEquals(4, items.size)

        val json = ContributionHelper.buildContributionJson(items, layoutHint = "LPS_PHONETIC")
        assertTrue(json.contains("\"schemaVersion\": 1"))
        assertFalse(json.contains("userId"))
        assertFalse(json.contains("timestamp"))
        assertFalse(json.contains("user_bigrams"))
        assertFalse(json.contains("foo@bar"))

        // Opt-in word bigrams are excluded by default and included only when explicitly requested.
        val snapWithBigrams = snap.copy(userBigrams = mapOf("এতো\tটাকা" to 1, "bad\t123" to 1))
        val withoutBigrams = ContributionHelper.buildContributionCandidates(snapWithBigrams, shortcuts)
        assertFalse(withoutBigrams.any { it.kind == ContributionHelper.ContributionKind.WORD_BIGRAM })
        val withBigrams = ContributionHelper.buildContributionCandidates(
            snapWithBigrams,
            shortcuts,
            includeWordBigrams = true,
        )
        assertTrue(withBigrams.any { it.id == "word_bigram:এতো:টাকা" })
        assertFalse(withBigrams.any { it.sourceKey == "bad" })

        // Already-submitted short hashes are excluded to prevent duplicate vote inflation.
        val sentHash = withBigrams.first { it.id == "override:kand:কাণ্ড" }.shortHash()
        assertEquals(8, sentHash.length)
        val filtered = ContributionHelper.buildContributionCandidates(
            snapWithBigrams,
            shortcuts,
            includeWordBigrams = true,
            alreadySentHashes = setOf(sentHash),
        )
        assertFalse(filtered.any { it.id == "override:kand:কাণ্ড" })
    }

    @Test
    fun chunkItemsForSubmission_splitsLargeBucketsAndRespectsUtf8Limit() {
        val manyWords = (1..120).map { i ->
            ContributionHelper.ContributionItem(
                id = "missing_word::বাংলাশব্দ${i}",
                kind = ContributionHelper.ContributionKind.MISSING_WORD,
                sourceKey = "",
                targetBn = "বাংলাশব্দ",
            )
        }
        val batches = ContributionHelper.chunkItemsForSubmission(manyWords, layoutHint = "AVRO")
        assertTrue(batches.size >= 3)
        assertEquals(120, batches.sumOf { it.size })
        for (batch in batches) {
            val countPerKind = batch.groupingBy { it.kind }.eachCount()
            assertTrue(countPerKind.values.all { it <= 50 })
            assertTrue(batch.size <= 100)
            val jsonBytes = ContributionHelper.buildContributionJson(batch, layoutHint = "AVRO", pretty = false)
                .toByteArray(Charsets.UTF_8).size
            assertTrue("Expected <= 14000 bytes, got $jsonBytes", jsonBytes <= 14_000)
        }
    }

    @Test
    fun chunkItemsForSubmission_capsTotalItemsPerBatch() {
        val mixed = buildList {
            for (i in 1..40) {
                add(
                    ContributionHelper.ContributionItem(
                        id = "override:aaa$i:বাংলা",
                        kind = ContributionHelper.ContributionKind.OVERRIDE,
                        sourceKey = "aaa",
                        targetBn = "বাংলা",
                    ),
                )
                add(
                    ContributionHelper.ContributionItem(
                        id = "typo_fix:bbb$i:বাংলা",
                        kind = ContributionHelper.ContributionKind.TYPO_FIX,
                        sourceKey = "bbb",
                        targetBn = "বাংলা",
                    ),
                )
                add(
                    ContributionHelper.ContributionItem(
                        id = "shorthand:ccc$i:বাংলা",
                        kind = ContributionHelper.ContributionKind.SHORTHAND,
                        sourceKey = "ccc",
                        targetBn = "বাংলা",
                    ),
                )
            }
        }
        val batches = ContributionHelper.chunkItemsForSubmission(mixed, layoutHint = "AVRO")
        assertTrue(batches.size >= 2)
        assertTrue(batches.all { it.size <= 100 })
        assertEquals(120, batches.sumOf { it.size })
    }

    @Test
    fun buildContributionJson_preservesLayoutHint() {
        val item = ContributionHelper.ContributionItem(
            id = "override:kand:কাণ্ড",
            kind = ContributionHelper.ContributionKind.OVERRIDE,
            sourceKey = "kand",
            targetBn = "কাণ্ড",
        )
        val json = ContributionHelper.buildContributionJson(listOf(item), layoutHint = "PROBHAT")
        assertTrue(json.contains("\"layoutHint\": \"PROBHAT\""))
    }
}
