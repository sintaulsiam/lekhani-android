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
            key == KeyboardPreferences.KEY_THEME_CHROMA_SPEED_OVERRIDE ||
            key == KeyboardPreferences.KEY_THEME_GLOW_OVERRIDE ||
            key == KeyboardPreferences.KEY_THEME_GLASS_OVERRIDE ||
            key == KeyboardPreferences.KEY_THEME_ARTWORK_OVERRIDE ||
            key == KeyboardPreferences.KEY_THEME_FLAT_OVERRIDE ||
            key == KeyboardPreferences.KEY_PREVIEW_THEME_ID ||
            key == KeyboardPreferences.KEY_PREVIEW_RIPPLE_STYLE ||
            key == KeyboardPreferences.KEY_PREVIEW_EFFECTS_MASK ||
            key == KeyboardPreferences.KEY_THEME_EFFECTS_OVERRIDES ||
            key == KeyboardPreferences.KEY_CUSTOM_WALLPAPER_URI ||
            key == KeyboardPreferences.KEY_WALLPAPER_OPACITY ||
            key == KeyboardPreferences.KEY_WALLPAPER_DIM ||
            key == KeyboardPreferences.KEY_WALLPAPER_MATCH_COLORS ||
            key == KeyboardPreferences.KEY_WALLPAPER_ACCENT_COLOR
    }

    fun resolveActiveTheme(context: Context, prefs: KeyboardPreferences): KeyboardTheme {
        val previewId = prefs.previewThemeId
        val activeThemeId = previewId.ifBlank { prefs.themeId }
        val activeRipple = if (previewId.isNotBlank()) {
            prefs.previewRippleStyle
        } else {
            prefs.getRippleOverrideForTheme(activeThemeId)
        }
        val initialBase = ThemeRegistry.resolveThemeWithOverrides(context, activeThemeId, activeRipple)
        // Auto Day/Night twin resolution when no live Theme Studio preview is active
        val isSystemDark = (context.resources.configuration.uiMode and
            android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
        val base = if (previewId.isBlank() &&
            initialBase.pairedThemeId.isNotBlank() &&
            initialBase.isDark != isSystemDark
        ) {
            ThemeRegistry.resolveThemeWithOverrides(context, initialBase.pairedThemeId, activeRipple)
        } else {
            initialBase
        }
        val speedOvr = prefs.themeChromaSpeedOverride
        val glowOvr = prefs.themeGlowOverride
        val glassOvr = prefs.themeGlassOverride
        val artOvr = prefs.themeArtworkOverride
        val flatOvr = prefs.themeFlatOverride
        val previewMask = if (previewId.isNotBlank()) prefs.previewEffectsMask else -1
        val savedMask = prefs.getEffectsOverrideForTheme(activeThemeId)
        val nextEffectsMask = when {
            previewMask >= 0 -> previewMask
            savedMask != null -> savedMask
            else -> base.pressEffectsMask
        }
        val nextSpeed = if (speedOvr > 0f) speedOvr.coerceIn(0.4f, 2.2f) else base.chromaSpeedScale
        val nextGlow = if (glowOvr > 0f) glowOvr.coerceIn(0.3f, 1.6f) else base.glowIntensity
        val nextGlass = if (glassOvr > 0f) glassOvr.coerceIn(0.4f, 1.4f) else base.glassOpacity
        val nextArt = if (artOvr > 0f) artOvr.coerceIn(0.2f, 1.4f) else base.artworkOpacity
        val nextFlat = when (flatOvr) {
            "flat" -> true
            "elevated" -> false
            else -> base.isFlat
        }
        val nextShadow = when (flatOvr) {
            "flat" -> 0f
            "elevated" -> if (base.keyShadowDp < 1.2f) 1.5f else base.keyShadowDp
            else -> base.keyShadowDp
        }
        val nextAccent = if (
            prefs.wallpaperMatchColors &&
            prefs.customWallpaperUri.isNotBlank() &&
            prefs.wallpaperAccentColor != 0
        ) {
            prefs.wallpaperAccentColor
        } else {
            base.accentColor
        }
        return if (
            nextSpeed == base.chromaSpeedScale &&
            nextGlow == base.glowIntensity &&
            nextGlass == base.glassOpacity &&
            nextArt == base.artworkOpacity &&
            nextFlat == base.isFlat &&
            nextShadow == base.keyShadowDp &&
            nextEffectsMask == base.pressEffectsMask &&
            nextAccent == base.accentColor
        ) {
            base
        } else {
            base.copy(
                chromaSpeedScale = nextSpeed,
                glowIntensity = nextGlow,
                glassOpacity = nextGlass,
                artworkOpacity = nextArt,
                isFlat = nextFlat,
                keyShadowDp = nextShadow,
                pressEffectsMask = nextEffectsMask,
                accentColor = nextAccent,
            )
        }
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
