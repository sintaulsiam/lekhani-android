package com.lekhani.android.voice

import org.junit.Assert.*
import org.junit.Test

/**
 * Unit tests for voice typing state management and audio chunk mathematics.
 * Pure JVM test suite.
 */
class AudioStreamingTest {

    @Test
    fun `audio chunk duration calculation is accurate for 16kHz`() {
        val sampleRate = AudioStreamingManager.SAMPLE_RATE
        val chunkSize = AudioStreamingManager.CHUNK_SIZE_SAMPLES

        // Duration in ms = (chunkSize * 1000) / sampleRate
        val durationMs = (chunkSize * 1000) / sampleRate
        assertEquals(100, durationMs)

        // 1.5-second silence timeout equates to 15 consecutive 100ms chunks
        val chunksForTimeout = 1500 / durationMs
        assertEquals(15, chunksForTimeout)
    }

    @Test
    fun `voice typing states preserve values correctly`() {
        val idleState = VoiceTypingState.Idle
        assertEquals(VoiceTypingState.Idle, idleState)

        val listeningState = VoiceTypingState.Listening(
            rmsLevel = 0.45f,
            partialTranscript = "আমি ভাত"
        )
        assertEquals(0.45f, listeningState.rmsLevel, 0.001f)
        assertEquals("আমি ভাত", listeningState.partialTranscript)

        val processingState = VoiceTypingState.Processing(
            partialTranscript = "আমি ভাত খাব"
        )
        assertEquals("আমি ভাত খাব", processingState.partialTranscript)

        val completedState = VoiceTypingState.Completed(
            finalTranscript = "আমি ভাত খাব।"
        )
        assertEquals("আমি ভাত খাব।", completedState.finalTranscript)

        val errorState = VoiceTypingState.Error("Microphone busy")
        assertEquals("Microphone busy", errorState.message)
    }

    @Test
    fun `partial transcript accumulation logic produces expected output`() {
        val buffer = StringBuilder()

        fun appendWord(text: String) {
            if (text.isNotBlank()) {
                if (buffer.isNotEmpty()) buffer.append(" ")
                buffer.append(text.trim())
            }
        }

        appendWord("আজকে")
        appendWord("আবহাওয়া")
        appendWord("খুব ভালো")

        assertEquals("আজকে আবহাওয়া খুব ভালো", buffer.toString())
    }

    @Test
    fun `sherpa transcript normalizes all-caps english and preserves pronoun I`() {
        assertEquals(
            "hello world I think I'm testing",
            SherpaOnnxAsrEngine.normalizeTranscript("HELLO WORLD I THINK I'M TESTING", "en-US"),
        )
        assertEquals(
            "I've got what I'll need and I'd say it's fine",
            SherpaOnnxAsrEngine.normalizeTranscript("I'VE GOT WHAT I'LL NEED AND I'D SAY IT'S FINE", "en-US"),
        )
        assertEquals(
            "Mixed Case stays Unchanged",
            SherpaOnnxAsrEngine.normalizeTranscript("Mixed Case stays Unchanged", "en-US"),
        )
        assertEquals(
            "আমি বাংলায় কথা বলছি",
            SherpaOnnxAsrEngine.normalizeTranscript("আমি বাংলায় কথা বলছি", "bn-BD"),
        )
    }

    @Test
    fun `voice post processor handles sentence caps and spoken punctuation`() {
        assertEquals(
            "Hello world, I'm here. Are you ready?",
            VoiceTextPostProcessor.normalize(
                raw = "HELLO WORLD COMMA I'M HERE PERIOD ARE YOU READY QUESTION MARK",
                languageTag = "en-US",
                contextBefore = "",
                applySpokenPunctuation = true,
            ),
        )
        assertEquals(
            "and then I left!",
            VoiceTextPostProcessor.normalize(
                raw = "AND THEN I LEFT EXCLAMATION MARK",
                languageTag = "en-US",
                contextBefore = "I arrived ",
                applySpokenPunctuation = true,
            ),
        )
        assertEquals(
            "আমি ভালো আছি। তুমি কেমন আছো?",
            VoiceTextPostProcessor.normalize(
                raw = "আমি ভালো আছি দাঁড়ি তুমি কেমন আছো প্রশ্নবোধক",
                languageTag = "bn-BD",
                contextBefore = "",
                applySpokenPunctuation = true,
            ),
        )
    }
}
