package com.lekhani.android.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlin.math.pow

/**
 * Shared WCAG 2.1 contrast utilities used across both the 120 FPS Canvas renderer
 * and Material 3 Compose surfaces so `onAccent` / `onSurface` foreground selection
 * always picks the mathematically higher-contrast ink instead of ad-hoc luminance cutoffs.
 *
 * Zero heap allocations per call.
 */
object ThemeContrastUtils {

    const val DARK_INK_ARGB: Int = 0xFF0F172A.toInt()
    const val LIGHT_INK_ARGB: Int = 0xFFFFFFFF.toInt()

    val DarkInk: Color = Color(0xFF0F172A)
    val LightInk: Color = Color.White

    /** WCAG 2.1 relative luminance for a packed ARGB int (JVM-test safe, no Android framework dep). */
    fun relativeLuminance(argb: Int): Double {
        val r = linearize(((argb shr 16) and 0xFF) / 255.0)
        val g = linearize(((argb shr 8) and 0xFF) / 255.0)
        val b = linearize((argb and 0xFF) / 255.0)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    private fun linearize(channel: Double): Double =
        if (channel <= 0.03928) channel / 12.92 else ((channel + 0.055) / 1.055).pow(2.4)

    /** WCAG 2.1 contrast ratio (1.0..21.0) between two packed ARGB colors. */
    fun contrastRatio(c1: Int, c2: Int): Double {
        val l1 = relativeLuminance(c1)
        val l2 = relativeLuminance(c2)
        val lighter = if (l1 >= l2) l1 else l2
        val darker = if (l1 >= l2) l2 else l1
        return (lighter + 0.05) / (darker + 0.05)
    }

    /**
     * Picks either [darkInk] or [lightInk] based on which achieves the higher WCAG 2.1
     * contrast ratio against [backgroundArgb].
     */
    fun bestForegroundArgb(
        backgroundArgb: Int,
        darkInk: Int = DARK_INK_ARGB,
        lightInk: Int = LIGHT_INK_ARGB,
    ): Int {
        val darkRatio = contrastRatio(darkInk, backgroundArgb)
        val lightRatio = contrastRatio(lightInk, backgroundArgb)
        return if (darkRatio >= lightRatio) darkInk else lightInk
    }

    /** Compose convenience overload of [bestForegroundArgb]. */
    fun bestForeground(
        background: Color,
        darkInk: Color = DarkInk,
        lightInk: Color = LightInk,
    ): Color = if (bestForegroundArgb(background.toArgb(), darkInk.toArgb(), lightInk.toArgb()) == darkInk.toArgb()) {
        darkInk
    } else {
        lightInk
    }

    /** Returns true if [backgroundArgb] is perceptually dark (prefers light ink). */
    fun isDarkColor(backgroundArgb: Int): Boolean =
        bestForegroundArgb(backgroundArgb) == LIGHT_INK_ARGB
}
