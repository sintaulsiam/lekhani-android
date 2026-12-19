package com.lekhani.android.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeContrastUtilsTest {

    @Test
    fun testBestForegroundChoosesHigherWcagContrast() {
        // Bright mint / pastel accents must choose dark ink (previously failed with 0.50 cutoff)
        assertEquals(ThemeContrastUtils.DARK_INK_ARGB, ThemeContrastUtils.bestForegroundArgb(0xFF00D4A0.toInt()))
        assertEquals(ThemeContrastUtils.DARK_INK_ARGB, ThemeContrastUtils.bestForegroundArgb(0xFFFF8F6B.toInt()))
        assertEquals(ThemeContrastUtils.DARK_INK_ARGB, ThemeContrastUtils.bestForegroundArgb(0xFFFF8A65.toInt()))
        assertEquals(ThemeContrastUtils.DARK_INK_ARGB, ThemeContrastUtils.bestForegroundArgb(0xFFFF80AB.toInt()))
        assertEquals(ThemeContrastUtils.DARK_INK_ARGB, ThemeContrastUtils.bestForegroundArgb(0xFF66BB6A.toInt()))
        assertEquals(ThemeContrastUtils.DARK_INK_ARGB, ThemeContrastUtils.bestForegroundArgb(0xFFB388FF.toInt()))

        // Deep saturated accents must choose white ink
        assertEquals(ThemeContrastUtils.LIGHT_INK_ARGB, ThemeContrastUtils.bestForegroundArgb(0xFF006C50.toInt()))
        assertEquals(ThemeContrastUtils.LIGHT_INK_ARGB, ThemeContrastUtils.bestForegroundArgb(0xFF1565C0.toInt()))
        assertEquals(ThemeContrastUtils.LIGHT_INK_ARGB, ThemeContrastUtils.bestForegroundArgb(0xFF000000.toInt()))
        assertEquals(ThemeContrastUtils.DARK_INK_ARGB, ThemeContrastUtils.bestForegroundArgb(0xFFFFFFFF.toInt()))
    }

    @Test
    fun testPresetThemesHaveReadableBestForegroundOnAccent() {
        for (theme in ThemeRegistry.PRESET_THEMES) {
            val fg = ThemeContrastUtils.bestForegroundArgb(theme.accentColor)
            val ratio = ThemeContrastUtils.contrastRatio(fg, theme.accentColor)
            assertTrue(
                "Theme ${theme.id} best foreground contrast on accent too low: $ratio",
                ratio >= 4.5,
            )
        }
    }

    @Test
    fun testMixedThemeTypewriterIsLightBackground() {
        assertFalse(ThemeRegistry.THEME_TYPEWRITER.isDark)
        assertTrue(ThemeContrastUtils.contrastRatio(ThemeRegistry.THEME_PHARAOH.labelDimColor, ThemeRegistry.THEME_PHARAOH.keyShiftColor) >= 4.5)
        assertTrue(ThemeContrastUtils.contrastRatio(ThemeRegistry.THEME_OLYMPUS.labelDimColor, ThemeRegistry.THEME_OLYMPUS.keyShiftColor) >= 4.5)
    }
}
