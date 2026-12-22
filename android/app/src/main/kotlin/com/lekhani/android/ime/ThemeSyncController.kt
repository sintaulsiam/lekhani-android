package com.lekhani.android.ime

import android.content.Context
import com.lekhani.android.data.settings.KeyboardPreferences
import com.lekhani.android.theme.KeyboardTheme
import com.lekhani.android.theme.ThemeRegistry

/**
 * Single source of truth for resolving, cycling, and live-syncing Lekhani themes
 * (including transient Theme Studio previews and per-theme RippleStyle overrides).
 */
object ThemeSyncController {

    fun isThemePreferenceKey(key: String?): Boolean {
        return key == KeyboardPreferences.KEY_THEME_ID ||
            key == KeyboardPreferences.KEY_RIPPLE_STYLE_OVERRIDE ||
            key == KeyboardPreferences.KEY_THEME_RIPPLE_OVERRIDES ||
            key == KeyboardPreferences.KEY_CHROMA_TAP_EFFECT ||
            key == KeyboardPreferences.KEY_PREVIEW_THEME_ID ||
            key == KeyboardPreferences.KEY_PREVIEW_RIPPLE_STYLE ||
            key == KeyboardPreferences.KEY_CUSTOM_WALLPAPER_URI ||
            key == KeyboardPreferences.KEY_WALLPAPER_OPACITY ||
            key == KeyboardPreferences.KEY_WALLPAPER_DIM
    }

    fun resolveActiveTheme(context: Context, prefs: KeyboardPreferences): KeyboardTheme {
        val previewId = prefs.previewThemeId
        val activeThemeId = previewId.ifBlank { prefs.themeId }
        val activeRipple = if (previewId.isNotBlank()) {
            prefs.previewRippleStyle
        } else {
            prefs.getRippleOverrideForTheme(activeThemeId)
        }
        return ThemeRegistry.resolveThemeWithOverrides(context, activeThemeId, activeRipple)
    }

    fun cycleQuickTheme(context: Context, prefs: KeyboardPreferences): KeyboardTheme {
        val themeIds = ThemeRegistry.QUICK_TOOLBAR_THEME_IDS
        val curId = prefs.previewThemeId.ifBlank { prefs.themeId }
        val idx = themeIds.indexOf(curId)
        val nextId = if (idx == -1) themeIds.first() else themeIds[(idx + 1) % themeIds.size]
        // Clear any leftover Theme Studio live preview so prefListener and cycleTheme()
        // always resolve to the exact same theme (prevents dark strip + light keyboard desync).
        prefs.clearThemePreview()
        prefs.themeId = nextId
        return ThemeRegistry.resolveThemeWithOverrides(
            context,
            nextId,
            prefs.getRippleOverrideForTheme(nextId),
        )
    }
}
