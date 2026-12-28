package com.lekhani.android.ui

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import androidx.core.view.WindowCompat
import com.lekhani.android.data.settings.KeyboardPreferences
import com.lekhani.android.theme.KeyboardTheme

/**
 * Derive a harmonious tonal accent by shifting the HSV hue of [seedArgb]
 * while keeping saturation and value within a calm, legible range.
 */
private fun deriveHarmoniousAccent(
    seedArgb: Int,
    hueShiftDegrees: Float,
    isDark: Boolean,
): Color {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(seedArgb, hsl)
    hsl[0] = (hsl[0] + hueShiftDegrees + 360f) % 360f
    // Keep neutral/monochrome themes calm instead of injecting arbitrary saturated hues
    if (hsl[1] < 0.08f) {
        hsl[1] = 0.08f
    } else {
        hsl[1] = hsl[1].coerceIn(0.32f, 0.72f)
    }
    hsl[2] = if (isDark) hsl[2].coerceIn(0.68f, 0.78f) else hsl[2].coerceIn(0.34f, 0.44f)
    return Color(ColorUtils.HSLToColor(hsl))
}

/**
 * Bengali-safe Material 3 typography with generous line heights so
 * vowel signs (কার), ref (রেফ), and conjunct ascenders/descenders never clip.
 */
private val LekhaniTypography = Typography(
    headlineSmall = TextStyle(
        fontSize = 24.sp,
        lineHeight = 34.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.2).sp,
    ),
    titleLarge = TextStyle(
        fontSize = 20.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 25.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.1.sp,
    ),
    titleSmall = TextStyle(
        fontSize = 14.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.1.sp,
    ),
    bodyLarge = TextStyle(
        fontSize = 16.sp,
        lineHeight = 25.sp,
        fontWeight = FontWeight.Normal,
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Normal,
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 19.sp,
        fontWeight = FontWeight.Normal,
    ),
    labelLarge = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Medium,
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Medium,
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
    ),
)

private val LekhaniShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun LekhaniAppTheme(
    theme: KeyboardTheme? = null,
    appThemeMode: KeyboardPreferences.AppThemeMode = KeyboardPreferences.AppThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val isSystemDark = (context.resources.configuration.uiMode and
            android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES

    val shouldUseDark = when (appThemeMode) {
        KeyboardPreferences.AppThemeMode.LIGHT -> false
        KeyboardPreferences.AppThemeMode.DARK -> true
        KeyboardPreferences.AppThemeMode.SYSTEM,
        KeyboardPreferences.AppThemeMode.DYNAMIC -> isSystemDark
        KeyboardPreferences.AppThemeMode.MATCH_KEYBOARD -> theme?.isDark ?: isSystemDark
    }

    val colorScheme = remember(appThemeMode, isSystemDark, theme, shouldUseDark) {
        if (appThemeMode == KeyboardPreferences.AppThemeMode.MATCH_KEYBOARD && theme != null) {
            val primaryColor = Color(theme.accentColor)
            val onPrimaryColor = com.lekhani.android.theme.ThemeContrastUtils.bestForeground(
                background = primaryColor,
                darkInk = Color(0xFF001F18),
                lightInk = Color.White,
            )
            val isAccentLight = onPrimaryColor != Color.White

            val secondaryAccent = deriveHarmoniousAccent(theme.accentColor, 34f, isDark = shouldUseDark)
            val tertiaryAccent = deriveHarmoniousAccent(theme.accentColor, -34f, isDark = shouldUseDark)

            if (shouldUseDark) {
                val baseBg = Color(0xFF0B0D11)
                val solidPrimaryContainer = Color(
                    ColorUtils.blendARGB(0xFF12151B.toInt(), theme.accentColor, 0.22f)
                )
                val solidSecondaryContainer = Color(
                    ColorUtils.blendARGB(0xFF12151B.toInt(), secondaryAccent.toArgb(), 0.20f)
                )
                val solidTertiaryContainer = Color(
                    ColorUtils.blendARGB(0xFF12151B.toInt(), tertiaryAccent.toArgb(), 0.20f)
                )
                darkColorScheme(
                    primary = primaryColor,
                    onPrimary = onPrimaryColor,
                    primaryContainer = solidPrimaryContainer,
                    onPrimaryContainer = if (isAccentLight) Color(0xFFF1F5F9) else primaryColor,
                    secondary = secondaryAccent,
                    onSecondary = Color(0xFF071A24),
                    secondaryContainer = solidSecondaryContainer,
                    onSecondaryContainer = Color(0xFFE6F0F8),
                    tertiary = tertiaryAccent,
                    onTertiary = Color(0xFF1D1029),
                    tertiaryContainer = solidTertiaryContainer,
                    onTertiaryContainer = Color(0xFFEDE8F8),
                    error = Color(0xFFF87171),
                    onError = Color(0xFF450A0A),
                    errorContainer = Color(0xFF3B1518),
                    onErrorContainer = Color(0xFFFECACA),
                    background = baseBg,
                    onBackground = Color(0xFFEFF3F8),
                    surface = baseBg,
                    onSurface = Color(0xFFEFF3F8),
                    surfaceContainerLowest = Color(0xFF07090C),
                    surfaceContainerLow = Color(0xFF12151B),
                    surfaceContainer = Color(0xFF171B23),
                    surfaceContainerHigh = Color(0xFF1E232D),
                    surfaceContainerHighest = Color(0xFF262C38),
                    surfaceVariant = Color(0xFF1A1F28),
                    onSurfaceVariant = Color(0xFF9AA7B8),
                    outline = Color(0xFF343D4D),
                    outlineVariant = Color(0xFF252C38),
                )
            } else {
                val baseCanvas = Color(ColorUtils.blendARGB(0xFFF4F6F5.toInt(), theme.accentColor, 0.03f))
                val solidPrimaryContainer = Color(
                    ColorUtils.blendARGB(0xFFFFFFFF.toInt(), theme.accentColor, 0.14f)
                )
                val solidSecondaryContainer = Color(
                    ColorUtils.blendARGB(0xFFFFFFFF.toInt(), secondaryAccent.toArgb(), 0.13f)
                )
                val solidTertiaryContainer = Color(
                    ColorUtils.blendARGB(0xFFFFFFFF.toInt(), tertiaryAccent.toArgb(), 0.13f)
                )
                val onContainerInk = Color(
                    ColorUtils.blendARGB(0xFF0F172A.toInt(), theme.accentColor, 0.45f)
                )
                lightColorScheme(
                    primary = primaryColor,
                    onPrimary = onPrimaryColor,
                    primaryContainer = solidPrimaryContainer,
                    onPrimaryContainer = if (isAccentLight) Color(0xFF0F172A) else onContainerInk,
                    secondary = secondaryAccent,
                    onSecondary = Color.White,
                    secondaryContainer = solidSecondaryContainer,
                    onSecondaryContainer = Color(0xFF0F172A),
                    tertiary = tertiaryAccent,
                    onTertiary = Color.White,
                    tertiaryContainer = solidTertiaryContainer,
                    onTertiaryContainer = Color(0xFF0F172A),
                    error = Color(0xFFDC2626),
                    onError = Color.White,
                    errorContainer = Color(0xFFFEE2E2),
                    onErrorContainer = Color(0xFF7F1D1D),
                    surface = baseCanvas,
                    onSurface = Color(0xFF0F172A),
                    background = baseCanvas,
                    onBackground = Color(0xFF0F172A),
                    surfaceContainerLowest = Color(0xFFFFFFFF),
                    surfaceContainerLow = Color(0xFFFFFFFF),
                    surfaceContainer = Color(ColorUtils.blendARGB(0xFFEEF2F0.toInt(), theme.accentColor, 0.03f)),
                    surfaceContainerHigh = Color(ColorUtils.blendARGB(0xFFE6ECE9.toInt(), theme.accentColor, 0.04f)),
                    surfaceContainerHighest = Color(ColorUtils.blendARGB(0xFFDBE3DF.toInt(), theme.accentColor, 0.05f)),
                    surfaceVariant = Color(0xFFF1F5F9),
                    onSurfaceVariant = Color(0xFF475569),
                    outline = Color(0xFFE2E8F0),
                    outlineVariant = Color(0xFFD5DDD9),
                )
            }
        } else if (appThemeMode == KeyboardPreferences.AppThemeMode.DYNAMIC
            && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (shouldUseDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else if (shouldUseDark) {
            darkColorScheme(
                primary = Color(0xFF34D399),
                onPrimary = Color(0xFF052E22),
                primaryContainer = Color(0xFF0D3327),
                onPrimaryContainer = Color(0xFFA7F3D0),
                secondary = Color(0xFF4ADE80),
                onSecondary = Color(0xFF052E16),
                secondaryContainer = Color(0xFF142E25),
                onSecondaryContainer = Color(0xFFA7F3D0),
                tertiary = Color(0xFFA78BFA),
                onTertiary = Color(0xFF251247),
                tertiaryContainer = Color(0xFF2A1D47),
                onTertiaryContainer = Color(0xFFDDD6FE),
                error = Color(0xFFF87171),
                onError = Color(0xFF450A0A),
                errorContainer = Color(0xFF3B1518),
                onErrorContainer = Color(0xFFFECACA),
                background = Color(0xFF0B0D11),
                onBackground = Color(0xFFEFF3F8),
                surface = Color(0xFF0B0D11),
                onSurface = Color(0xFFEFF3F8),
                surfaceContainerLowest = Color(0xFF07090C),
                surfaceContainerLow = Color(0xFF12151B),
                surfaceContainer = Color(0xFF171B23),
                surfaceContainerHigh = Color(0xFF1E232D),
                surfaceContainerHighest = Color(0xFF262C38),
                surfaceVariant = Color(0xFF1A1F28),
                onSurfaceVariant = Color(0xFF9AA7B8),
                outline = Color(0xFF343D4D),
                outlineVariant = Color(0xFF252C38),
            )
        } else {
            lightColorScheme(
                primary = Color(0xFF007A55),
                onPrimary = Color.White,
                primaryContainer = Color(0xFFE6F7F0),
                onPrimaryContainer = Color(0xFF003828),
                secondary = Color(0xFF0D6E52),
                onSecondary = Color.White,
                secondaryContainer = Color(0xFFE0F1EA),
                onSecondaryContainer = Color(0xFF0A3D2E),
                tertiary = Color(0xFF7C3AED),
                onTertiary = Color.White,
                tertiaryContainer = Color(0xFFEDE9FE),
                onTertiaryContainer = Color(0xFF3B0764),
                background = Color(0xFFF3F6F4),
                onBackground = Color(0xFF0F172A),
                surface = Color(0xFFF3F6F4),
                onSurface = Color(0xFF0F172A),
                surfaceContainerLowest = Color(0xFFFFFFFF),
                surfaceContainerLow = Color(0xFFFFFFFF),
                surfaceContainer = Color(0xFFEEF2F0),
                surfaceContainerHigh = Color(0xFFE6ECE9),
                surfaceContainerHighest = Color(0xFFDBE3DF),
                surfaceVariant = Color(0xFFF1F5F9),
                onSurfaceVariant = Color(0xFF475569),
                outline = Color(0xFFE2E8F0),
                outlineVariant = Color(0xFFD5DDD9)
            )
        }
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !shouldUseDark
            insetsController.isAppearanceLightNavigationBars = !shouldUseDark
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = LekhaniTypography,
        shapes = LekhaniShapes,
        content = content
    )
}
