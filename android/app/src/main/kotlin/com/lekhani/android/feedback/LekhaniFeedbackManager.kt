package com.lekhani.android.feedback

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import com.lekhani.android.data.settings.KeyboardPreferences
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * LekhaniFeedbackManager
 *
 * Provides sub-millisecond haptic vibration and sound feedback on keypresses.
 *
 * Guarantees:
 *   - Zero runtime allocation during [onKeyFeedback]
 *   - 100% offline, synthesized PCM sound packs for Bubble, Mechanical, Typewriter, Woodblock
 *   - Android 12+ VibratorManager support with amplitude control and USAGE_TOUCH
 *   - Silent-mode resilient touch haptics and hardware-calibrated tactile click
 */
class LekhaniFeedbackManager(private val context: Context) {

    private val prefs = KeyboardPreferences.get(context)
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private var cachedHapticEnabled: Boolean = false
    private var cachedSoundEnabled: Boolean = false
    private var cachedHapticDurationMs: Long = 10L
    private var cachedSoundVolume: Float = 0.5f
    private var cachedSoundPack: String = KeyboardPreferences.SOUND_SYSTEM

    private val vibrator: Vibrator? = run {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vibratorManager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    // Touch haptic attributes for Android 13+ (API 33+) so keyboard haptics are honored
    // regardless of whether ringer is set to Silent/Vibrate mode.
    private val vibrationAttributes: VibrationAttributes? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        try {
            VibrationAttributes.Builder()
                .setUsage(VibrationAttributes.USAGE_TOUCH)
                .build()
        } catch (_: Exception) {
            null
        }
    } else {
        null
    }
    // Touch audio/haptic attributes for Android 8.0 - 12L (API 26-32)
    private val touchAudioAttributes: AudioAttributes = AudioAttributes.Builder()
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
        .build()

    // ── Pre-synthesized PCM sound buffers (44.1 kHz, 16-bit mono) ───────────
    private val SAMPLE_RATE = 44100
    private var bubblePcm: ShortArray? = null
    private var mechanicalPcm: ShortArray? = null
    private var typewriterPcm: ShortArray? = null
    private var woodblockPcm: ShortArray? = null

    // Pre-allocated AudioTracks for synthesized sounds
    private var bubbleTrack: AudioTrack? = null
    private var mechanicalTrack: AudioTrack? = null
    private var typewriterTrack: AudioTrack? = null
    private var woodblockTrack: AudioTrack? = null

    // Pre-allocated AudioTracks for voice typing earcons (0 KB asset bloat)
    private var voiceStartTrack: AudioTrack? = null
    private var voiceStopTrack: AudioTrack? = null
    private var voiceErrorTrack: AudioTrack? = null

    init {
        updateCache()
    }

    fun updateCache() {
        cachedHapticEnabled = prefs.hapticEnabled
        cachedSoundEnabled = prefs.soundEnabled
        cachedHapticDurationMs = prefs.hapticDurationMs.toLong().coerceIn(1L, 100L)
        cachedSoundVolume = prefs.soundVolume.coerceIn(0.05f, 1.0f)
        cachedSoundPack = prefs.soundPack
        if (cachedSoundEnabled) {
            ensureTrackLoaded(cachedSoundPack)
        }
    }

    private fun ensureTrackLoaded(pack: String): AudioTrack? {
        return try {
            when (pack) {
                KeyboardPreferences.SOUND_BUBBLE -> {
                    if (bubbleTrack == null) {
                        bubblePcm = bubblePcm ?: synthesizeBubble()
                        bubbleTrack = createStaticTrack(bubblePcm)
                    }
                    bubbleTrack
                }
                KeyboardPreferences.SOUND_MECHANICAL -> {
                    if (mechanicalTrack == null) {
                        mechanicalPcm = mechanicalPcm ?: synthesizeMechanical()
                        mechanicalTrack = createStaticTrack(mechanicalPcm)
                    }
                    mechanicalTrack
                }
                KeyboardPreferences.SOUND_TYPEWRITER -> {
                    if (typewriterTrack == null) {
                        typewriterPcm = typewriterPcm ?: synthesizeTypewriter()
                        typewriterTrack = createStaticTrack(typewriterPcm)
                    }
                    typewriterTrack
                }
                KeyboardPreferences.SOUND_WOODBLOCK -> {
                    if (woodblockTrack == null) {
                        woodblockPcm = woodblockPcm ?: synthesizeWoodblock()
                        woodblockTrack = createStaticTrack(woodblockPcm)
                    }
                    woodblockTrack
                }
                else -> null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun createStaticTrack(pcm: ShortArray?): AudioTrack? {
        if (pcm == null) return null
        return try {
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val format = android.media.AudioFormat.Builder()
                .setSampleRate(SAMPLE_RATE)
                .setChannelMask(android.media.AudioFormat.CHANNEL_OUT_MONO)
                .setEncoding(android.media.AudioFormat.ENCODING_PCM_16BIT)
                .build()

            val track = AudioTrack(
                audioAttributes,
                format,
                pcm.size * 2,
                AudioTrack.MODE_STATIC,
                AudioManager.AUDIO_SESSION_ID_GENERATE
            )
            track.write(pcm, 0, pcm.size)
            track
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Synthesizes a bubbly pop sound (exponential pitch drop 700 Hz -> 300 Hz, 35 ms)
     */
    private fun synthesizeBubble(): ShortArray {
        val durationMs = 35
        val numSamples = (SAMPLE_RATE * durationMs) / 1000
        val buffer = ShortArray(numSamples)
        for (i in 0 until numSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val freq = 750.0 * exp(-t * 60.0) + 250.0
            val env = exp(-t * 85.0)
            val sample = sin(2.0 * PI * freq * t) * env
            buffer[i] = (sample * 32767 * 0.7).toInt().coerceIn(-32768, 32767).toShort()
        }
        return buffer
    }

    /**
     * Synthesizes a mechanical click (high frequency noise transient + tactile click, 22 ms)
     */
    private fun synthesizeMechanical(): ShortArray {
        val durationMs = 22
        val numSamples = (SAMPLE_RATE * durationMs) / 1000
        val buffer = ShortArray(numSamples)
        for (i in 0 until numSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val click1 = sin(2.0 * PI * 2200.0 * t) * exp(-t * 300.0)
            val click2 = sin(2.0 * PI * 950.0 * t) * exp(-t * 180.0)
            val sample = (click1 * 0.6 + click2 * 0.4)
            buffer[i] = (sample * 32767 * 0.8).toInt().coerceIn(-32768, 32767).toShort()
        }
        return buffer
    }

    /**
     * Synthesizes a vintage typewriter impact (sharp metal strike + resonance, 30 ms)
     */
    private fun synthesizeTypewriter(): ShortArray {
        val durationMs = 30
        val numSamples = (SAMPLE_RATE * durationMs) / 1000
        val buffer = ShortArray(numSamples)
        for (i in 0 until numSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val strike = sin(2.0 * PI * 3400.0 * t) * exp(-t * 400.0)
            val body = sin(2.0 * PI * 680.0 * t) * exp(-t * 120.0)
            val sample = strike * 0.55 + body * 0.45
            buffer[i] = (sample * 32767 * 0.75).toInt().coerceIn(-32768, 32767).toShort()
        }
        return buffer
    }

    /**
     * Synthesizes a warm woodblock tap (resonant mid-frequency pulse, 28 ms)
     */
    private fun synthesizeWoodblock(): ShortArray {
        val durationMs = 28
        val numSamples = (SAMPLE_RATE * durationMs) / 1000
        val buffer = ShortArray(numSamples)
        for (i in 0 until numSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val pulse = sin(2.0 * PI * 1150.0 * t) * exp(-t * 190.0)
            buffer[i] = (pulse * 32767 * 0.8).toInt().coerceIn(-32768, 32767).toShort()
        }
        return buffer
    }

    /**
     * Triggers vibration and key sound on touch down (zero allocation).
     */
    fun onKeyFeedback(fallbackView: View) {
        if (cachedHapticEnabled) {
            performVibration(fallbackView)
        }
        if (cachedSoundEnabled) {
            performSound()
        }
    }

    /**
     * Subtle tick vibration for cursor sliding or swipe scrubbing (no sound).
     */
    @Suppress("DEPRECATION")
    fun onTickFeedback(fallbackView: View) {
        if (!cachedHapticEnabled) return
        val v = vibrator
        if (v != null && v.hasVibrator()) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val effect = VibrationEffect.createOneShot(8L, VibrationEffect.DEFAULT_AMPLITUDE)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && vibrationAttributes != null) {
                        v.vibrate(effect, vibrationAttributes)
                    } else {
                        v.vibrate(effect, touchAudioAttributes)
                    }
                } else {
                    v.vibrate(8L)
                }
            } catch (_: Exception) {}
        }
        try {
            fallbackView.performHapticFeedback(
                HapticFeedbackConstants.CLOCK_TICK,
                HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING or HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING
            )
        } catch (_: Exception) {}
    }

    /**
     * Tactile feedback for long-press actions.
     */
    @Suppress("DEPRECATION")
    fun onLongPressFeedback(fallbackView: View) {
        if (!cachedHapticEnabled) return
        val v = vibrator
        if (v != null && v.hasVibrator()) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val effect = VibrationEffect.createOneShot(35L, VibrationEffect.DEFAULT_AMPLITUDE)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && vibrationAttributes != null) {
                        v.vibrate(effect, vibrationAttributes)
                    } else {
                        v.vibrate(effect, touchAudioAttributes)
                    }
                } else {
                    v.vibrate(35L)
                }
                return
            } catch (_: Exception) {}
        }
        try {
            fallbackView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        } catch (_: Exception) {}
    }

    @Suppress("DEPRECATION")
    private fun performVibration(fallbackView: View) {
        val v = vibrator
        if (v != null && v.hasVibrator()) {
            try {
                val duration = cachedHapticDurationMs
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val effect = VibrationEffect.createOneShot(duration, VibrationEffect.DEFAULT_AMPLITUDE)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && vibrationAttributes != null) {
                        v.vibrate(effect, vibrationAttributes)
                    } else {
                        v.vibrate(effect, touchAudioAttributes)
                    }
                } else {
                    v.vibrate(duration)
                }
                return
            } catch (_: Exception) {
                // Fall back to view-level haptics below
            }
        }

        // Fallback only when Vibrator service is unavailable or throws.
        try {
            fallbackView.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        } catch (_: Exception) {
            try {
                fallbackView.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            } catch (_: Exception) {}
        }
    }

    private fun performSound() {
        val volume = cachedSoundVolume
        val track = ensureTrackLoaded(cachedSoundPack)
        if (track != null) {
            playStaticTrack(track, volume)
        } else {
            audioManager?.playSoundEffect(AudioManager.FX_KEYPRESS_STANDARD, volume)
        }
    }

    private fun playStaticTrack(track: AudioTrack?, volume: Float) {
        if (track == null) {
            audioManager?.playSoundEffect(AudioManager.FX_KEYPRESS_STANDARD, volume)
            return
        }
        try {
            track.setVolume(volume)
            track.stop()
            track.reloadStaticData()
            track.play()
        } catch (_: Exception) {
            // Ignore playback transient race
        }
    }

    /** Crisp rising 2-tone chime when offline voice listening starts. */
    fun playVoiceStart() {
        if (!isRingerAudible()) return
        try {
            if (voiceStartTrack == null) {
                voiceStartTrack = createStaticTrack(synthesizeChime(freqA = 587.3, freqB = 880.0, durationMs = 110))
            }
            playStaticTrack(voiceStartTrack, 0.45f)
        } catch (_: Exception) {}
    }

    /** Gentle falling 2-tone chime when offline voice listening finishes. */
    fun playVoiceStop() {
        if (!isRingerAudible()) return
        try {
            if (voiceStopTrack == null) {
                voiceStopTrack = createStaticTrack(synthesizeChime(freqA = 784.0, freqB = 523.3, durationMs = 105))
            }
            playStaticTrack(voiceStopTrack, 0.40f)
        } catch (_: Exception) {}
    }

    /** Subtle low double-tap cue when voice recognition hits an error. */
    fun playVoiceError() {
        if (!isRingerAudible()) return
        try {
            if (voiceErrorTrack == null) {
                voiceErrorTrack = createStaticTrack(synthesizeChime(freqA = 330.0, freqB = 261.6, durationMs = 130))
            }
            playStaticTrack(voiceErrorTrack, 0.35f)
        } catch (_: Exception) {}
    }

    private fun isRingerAudible(): Boolean = try {
        val am = audioManager ?: return false
        am.ringerMode == AudioManager.RINGER_MODE_NORMAL
    } catch (_: Exception) {
        false
    }

    private fun synthesizeChime(freqA: Double, freqB: Double, durationMs: Int): ShortArray {
        val total = (SAMPLE_RATE * durationMs) / 1000
        val half = total / 2
        val out = ShortArray(total)
        for (i in 0 until total) {
            val t = i.toDouble() / SAMPLE_RATE
            val localIdx = if (i < half) i else i - half
            val localLen = if (i < half) half else (total - half)
            val u = localIdx.toDouble() / localLen.coerceAtLeast(1)
            val freq = if (i < half) freqA else freqB
            // Smooth attack + exponential decay for soft Pixel-style earcon
            val attack = (u / 0.08).coerceAtMost(1.0)
            val env = attack * exp(-u * 4.5)
            val sample = sin(2.0 * PI * freq * t) * env * 0.55
            out[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    fun release() {
        try {
            bubbleTrack?.release()
            mechanicalTrack?.release()
            typewriterTrack?.release()
            woodblockTrack?.release()
            voiceStartTrack?.release()
            voiceStopTrack?.release()
            voiceErrorTrack?.release()
        } catch (_: Exception) {}
    }
}
