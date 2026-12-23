package com.lekhani.android.theme

import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeHarmonyGeneratorTest {

    @Test
    fun allMoodsAndAccentsMeetWcagAaContrast() {
        val base = ThemeRegistry.PRESET_THEMES.first()
        val accents = listOf(
            0xFF00F0B5.toInt(), // bright teal
            0xFFFFEB3B.toInt(), // bright yellow
            0xFF1A237E.toInt(), // deep indigo
            0xFFE91E63.toInt(), // rose pink
            0xFF000000.toInt(), // pure black
            0xFFFFFFFF.toInt(), // pure white
        )
        for (mood in ThemeHarmonyGenerator.Mood.entries) {
            for (accent in accents) {
                val generated = ThemeHarmonyGenerator.generate(base, accent, mood)
                val ratio = ThemeContrastUtils.contrastRatio(generated.labelColor, generated.keyNormalColor)
                assertTrue(
                    "Expected >= 4.5:1 for mood=$mood accent=${Integer.toHexString(accent)}, got $ratio",
                    ratio >= 4.5,
                )
                val dimRatio = ThemeContrastUtils.contrastRatio(generated.labelDimColor, generated.keyNormalColor)
                assertTrue(
                    "Expected dim >= 4.5:1 for mood=$mood accent=${Integer.toHexString(accent)}, got $dimRatio",
                    dimRatio >= 4.5,
                )
            }
        }
    }
}
