package com.lekhani.android.theme

import kotlin.math.roundToInt

/**
 * Generates balanced, WCAG-compliant (`>= 4.5:1` label contrast) theme palettes
 * from a single user-chosen accent color using pure integer ARGB math (JVM unit-test safe).
 */
object ThemeHarmonyGenerator {

    enum class Mood {
        DARK,
        LIGHT,
        AMOLED,
    }

    /**
     * Derives a full color palette from [accentColor] for the requested [mood],
     * preserving non-color properties (name, effects, geometry) from [base].
     */
    fun generate(base: KeyboardTheme, accentColor: Int, mood: Mood): KeyboardTheme {
        val bg: Int
        val keyNormal: Int
        val keyShift: Int
        val keySpace: Int
        val keySpecial: Int
        val border: Int
        val isDark: Boolean

        when (mood) {
            Mood.AMOLED -> {
                isDark = true
                bg = 0xFF000000.toInt()
                keyNormal = blendArgb(0xFF14171D.toInt(), accentColor, 0.08f)
                keyShift = blendArgb(0xFF1D222B.toInt(), accentColor, 0.16f)
                keySpace = keyNormal
                keySpecial = blendArgb(0xFF232936.toInt(), accentColor, 0.24f)
                border = withAlpha(accentColor, 0x3D)
            }
            Mood.DARK -> {
                isDark = true
                bg = blendArgb(0xFF0E1117.toInt(), accentColor, 0.07f)
                keyNormal = blendArgb(0xFF1B2029.toInt(), accentColor, 0.11f)
                keyShift = blendArgb(0xFF242B37.toInt(), accentColor, 0.20f)
                keySpace = blendArgb(0xFF1E242E.toInt(), accentColor, 0.14f)
                keySpecial = blendArgb(0xFF28303E.toInt(), accentColor, 0.28f)
                border = withAlpha(accentColor, 0x44)
            }
            Mood.LIGHT -> {
                isDark = false
                bg = blendArgb(0xFFF1F3F7.toInt(), accentColor, 0.08f)
                keyNormal = blendArgb(0xFFFFFFFF.toInt(), accentColor, 0.04f)
                keyShift = blendArgb(0xFFE1E6EE.toInt(), accentColor, 0.14f)
                keySpace = keyNormal
                keySpecial = blendArgb(0xFFD6DCE7.toInt(), accentColor, 0.20f)
                border = withAlpha(0xFF000000.toInt(), 0x1A)
            }
        }

        val label = ensureReadableLabel(keyNormal, preferLight = isDark)
        val dimBase = if (isDark) 0xFF9AA4B2.toInt() else 0xFF4B5563.toInt()
        val labelDim = if (ThemeContrastUtils.contrastRatio(dimBase, keyNormal) >= 4.5) {
            dimBase
        } else {
            ensureReadableLabel(keyNormal, preferLight = isDark)
        }

        return base.copy(
            isDark = isDark,
            backgroundColor = bg,
            keyNormalColor = keyNormal,
            keyShiftColor = keyShift,
            keySpaceColor = keySpace,
            keyHasantaColor = keySpecial,
            keyBorderColor = border,
            labelColor = label,
            labelDimColor = labelDim,
            accentColor = accentColor,
            rippleColor = withAlpha(accentColor, if (isDark) 0x44 else 0x33),
            glideStrokeColor = accentColor,
            glideGlowColor = withAlpha(accentColor, 0x66),
            bgGradStart = 0,
            bgGradEnd = 0,
        )
    }

    /**
     * Returns a high-contrast label color (`>= 4.5:1`) for [surfaceColor].
     */
    fun ensureReadableLabel(surfaceColor: Int, preferLight: Boolean): Int {
        val light = 0xFFF5F7FA.toInt()
        val dark = 0xFF11161E.toInt()
        val lightRatio = ThemeContrastUtils.contrastRatio(light, surfaceColor)
        val darkRatio = ThemeContrastUtils.contrastRatio(dark, surfaceColor)
        return when {
            preferLight && lightRatio >= 4.5 -> light
            !preferLight && darkRatio >= 4.5 -> dark
            lightRatio >= darkRatio -> light
            else -> dark
        }
    }

    private fun blendArgb(c1: Int, c2: Int, ratio: Float): Int {
        val r = ratio.coerceIn(0f, 1f)
        val inv = 1f - r
        val a = (((c1 ushr 24) and 0xFF) * inv + ((c2 ushr 24) and 0xFF) * r).roundToInt()
        val red = (((c1 ushr 16) and 0xFF) * inv + ((c2 ushr 16) and 0xFF) * r).roundToInt()
        val green = (((c1 ushr 8) and 0xFF) * inv + ((c2 ushr 8) and 0xFF) * r).roundToInt()
        val blue = ((c1 and 0xFF) * inv + (c2 and 0xFF) * r).roundToInt()
        return (a shl 24) or (red shl 16) or (green shl 8) or blue
    }

    private fun withAlpha(color: Int, alpha: Int): Int {
        return ((alpha and 0xFF) shl 24) or (color and 0x00FFFFFF)
    }

    data class StarterRecipe(
        val labelEn: String,
        val labelBn: String,
        val apply: (KeyboardTheme) -> KeyboardTheme,
    )

    val STARTER_RECIPES: List<StarterRecipe> = listOf(
        StarterRecipe("OLED", "ওএলইডি") { base ->
            generate(base, 0xFF00F0B5.toInt(), Mood.AMOLED).copy(
                isFlat = true,
                keyShadowDp = 0f,
                borderWidthDp = 0.75f,
                cornerRadiusScale = 1.0f,
            )
        },
        StarterRecipe("Pastel", "প্যাস্টেল") { base ->
            generate(base, 0xFFE879F9.toInt(), Mood.LIGHT).copy(
                isFlat = false,
                keyShadowDp = 1.4f,
                borderWidthDp = 0.5f,
                cornerRadiusScale = 1.35f,
            )
        },
        StarterRecipe("Glass", "গ্লাস") { base ->
            generate(base, 0xFF38BDF8.toInt(), Mood.DARK).copy(
                glassOpacity = 0.65f,
                borderWidthDp = 1.0f,
                cornerRadiusScale = 1.2f,
            )
        },
        StarterRecipe("Contrast", "কনট্রাস্ট") { base ->
            base.copy(
                isDark = true,
                backgroundColor = 0xFF000000.toInt(),
                keyNormalColor = 0xFF111111.toInt(),
                keyShiftColor = 0xFF1F1F1F.toInt(),
                keySpaceColor = 0xFF111111.toInt(),
                keyHasantaColor = 0xFF262626.toInt(),
                keyBorderColor = 0xFFFFFFFF.toInt(),
                labelColor = 0xFFFFFFFF.toInt(),
                labelDimColor = 0xFFE5E7EB.toInt(),
                accentColor = 0xFFFFD60A.toInt(),
                borderWidthDp = 1.25f,
                isFlat = true,
                keyShadowDp = 0f,
            )
        },
        StarterRecipe("Brutalist", "ব্রুটালিস্ট") { base ->
            generate(base, 0xFFFF5E5B.toInt(), Mood.LIGHT).copy(
                isFlat = true,
                keyShadowDp = 0f,
                borderWidthDp = 2.0f,
                keyBorderColor = 0xFF111111.toInt(),
                cornerRadiusScale = 0.45f,
            )
        },
    )
}
