package com.lekhani.android.ui

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import android.app.Activity
import com.lekhani.android.data.settings.KeyboardPreferences
import com.lekhani.android.theme.KeyboardTheme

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

            if (shouldUseDark) {
                val baseBg = Color(0xFF0B0D11)
                val solidPrimaryContainer = Color(
                    androidx.core.graphics.ColorUtils.blendARGB(0xFF12151B.toInt(), theme.accentColor, 0.22f)
                )
                val secondaryAccent = Color(0xFF38BDF8)
                darkColorScheme(
                    primary = primaryColor,
                    onPrimary = onPrimaryColor,
                    primaryContainer = solidPrimaryContainer,
                    onPrimaryContainer = if (isAccentLight) Color(0xFFF1F5F9) else primaryColor,
                    secondary = secondaryAccent,
                    onSecondary = Color(0xFF052436),
                    secondaryContainer = Color(0xFF142A3A),
                    onSecondaryContainer = Color(0xFFBAE6FD),
                    tertiary = Color(0xFFA78BFA),
                    onTertiary = Color(0xFF251247),
                    tertiaryContainer = Color(0xFF2A1D47),
                    onTertiaryContainer = Color(0xFFDDD6FE),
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
                lightColorScheme(
                    primary = primaryColor,
                    onPrimary = onPrimaryColor,
                    primaryContainer = primaryColor.copy(alpha = 0.14f),
                    onPrimaryContainer = if (isAccentLight) Color(0xFF0F172A) else primaryColor,
                    secondary = Color(0xFF0284C7),
                    onSecondary = Color.White,
                    secondaryContainer = Color(0xFFE0F2FE),
                    onSecondaryContainer = Color(0xFF034466),
                    surface = Color(0xFFFFFFFF),
                    onSurface = Color(0xFF0F172A),
                    background = Color(0xFFFFFFFF),
                    onBackground = Color(0xFF0F172A),
                    surfaceVariant = Color(0xFFF1F5F9),
                    onSurfaceVariant = Color(0xFF475569),
                    outline = Color(0xFFE2E8F0),
                    outlineVariant = Color(0xFFEEF2F6)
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
                secondary = Color(0xFF38BDF8),
                onSecondary = Color(0xFF052436),
                secondaryContainer = Color(0xFF142A3A),
                onSecondaryContainer = Color(0xFFBAE6FD),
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
                secondary = Color(0xFF0284C7),
                onSecondary = Color.White,
                secondaryContainer = Color(0xFFE0F2FE),
                onSecondaryContainer = Color(0xFF034466),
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
        content = content
    )
}
