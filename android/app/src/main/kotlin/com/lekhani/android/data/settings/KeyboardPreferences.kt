package com.lekhani.android.data.settings

import android.app.ActivityManager
import android.content.Context
import android.content.SharedPreferences
import com.lekhani.android.ffi.LekhaniLayoutType
import com.lekhani.android.theme.ThemeRegistry

/**
 * KeyboardPreferences
 *
 * Centralized, Device Protected Storage backed preferences for Lekhani.
 *
 * All settings are direct-boot safe and cached in memory
 * for zero-allocation access inside the rendering and typing loops.
 */
class KeyboardPreferences private constructor(context: Context) {

    private val prefs: SharedPreferences = run {
        if (LekhaniPrefsProvider.isSettingsProcess(context)) {
            RemoteSharedPreferences(context.applicationContext)
        } else {
            val safeContext = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
                context.createDeviceProtectedStorageContext()
            } else {
                context
            }
            safeContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }
    }

    val isLowRamDevice: Boolean = runCatching {
        (context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager)?.isLowRamDevice == true
    }.getOrDefault(false)

    init {
        // Reset legacy OEM bottom clearance once now that real WindowInsets handle system nav bars
        if (!prefs.getBoolean("pref_chin_initialized_v4", false)) {
            val defChin = getDefaultBottomChin(context)
            prefs.edit()
                .putBoolean("pref_chin_initialized_v4", true)
                .putFloat(KEY_BOTTOM_CHIN, defChin)
                .apply()
        }
    }

    // ── Theme & Onboarding Settings ───────────────────────────────────────────
    var themeId: String
        get() {
            val defaultTheme = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                ThemeRegistry.ID_MATERIAL_YOU
            } else {
                ThemeRegistry.ID_FLOW_TEAL
            }
            return prefs.getString(KEY_THEME_ID, defaultTheme) ?: defaultTheme
        }
        set(value) = prefs.edit().putString(KEY_THEME_ID, value).apply()

    /**
     * Optional quick override for [com.lekhani.android.theme.RippleStyle] on reactive themes.
     * Blank string means "use the theme's built-in default".
     */
    var rippleStyleOverride: String
        get() = prefs.getString(KEY_RIPPLE_STYLE_OVERRIDE, "") ?: ""
        set(value) = prefs.edit().putString(KEY_RIPPLE_STYLE_OVERRIDE, value).apply()

    /**
     * Per-theme [com.lekhani.android.theme.RippleStyle] overrides stored as
     * `"themeId=STYLE;themeId2=STYLE2"` so each reactive theme keeps its own ripple.
     */
    fun getRippleOverrideForTheme(themeId: String): String {
        val raw = prefs.getString(KEY_THEME_RIPPLE_OVERRIDES, "") ?: ""
        if (raw.isNotBlank()) {
            for (entry in raw.split(';')) {
                val eq = entry.indexOf('=')
                if (eq > 0 && entry.substring(0, eq) == themeId) {
                    return entry.substring(eq + 1)
                }
            }
        }
        return rippleStyleOverride
    }

    fun setRippleOverrideForTheme(themeId: String, styleName: String) {
        val raw = prefs.getString(KEY_THEME_RIPPLE_OVERRIDES, "") ?: ""
        val map = LinkedHashMap<String, String>()
        if (raw.isNotBlank()) {
            for (entry in raw.split(';')) {
                val eq = entry.indexOf('=')
                if (eq > 0) {
                    map[entry.substring(0, eq)] = entry.substring(eq + 1)
                }
            }
        }
        if (styleName.isBlank()) {
            map.remove(themeId)
        } else {
            map[themeId] = styleName
        }
        val encoded = map.entries.joinToString(";") { "${it.key}=${it.value}" }
        prefs.edit().putString(KEY_THEME_RIPPLE_OVERRIDES, encoded).apply()
    }

    /**
     * Per-theme composable [com.lekhani.android.theme.PressEffect] bitmask overrides stored as
     * `"themeId=mask;themeId2=mask2"` so users can stack overlays (e.g. Crystal Daybreak + Heatmap).
     * Returns `null` if no custom override is saved for [themeId].
     */
    fun getEffectsOverrideForTheme(themeId: String): Int? {
        val raw = prefs.getString(KEY_THEME_EFFECTS_OVERRIDES, "") ?: ""
        if (raw.isNotBlank()) {
            for (entry in raw.split(';')) {
                val eq = entry.indexOf('=')
                if (eq > 0 && entry.substring(0, eq) == themeId) {
                    return entry.substring(eq + 1).toIntOrNull()
                }
            }
        }
        return null
    }

    fun setEffectsOverrideForTheme(themeId: String, mask: Int?) {
        val raw = prefs.getString(KEY_THEME_EFFECTS_OVERRIDES, "") ?: ""
        val map = LinkedHashMap<String, String>()
        if (raw.isNotBlank()) {
            for (entry in raw.split(';')) {
                val eq = entry.indexOf('=')
                if (eq > 0) {
                    map[entry.substring(0, eq)] = entry.substring(eq + 1)
                }
            }
        }
        if (mask == null) {
            map.remove(themeId)
        } else {
            map[themeId] = mask.toString()
        }
        val encoded = map.entries.joinToString(";") { "${it.key}=${it.value}" }
        prefs.edit().putString(KEY_THEME_EFFECTS_OVERRIDES, encoded).apply()
    }

    var previewEffectsMask: Int
        get() = prefs.getInt(KEY_PREVIEW_EFFECTS_MASK, -1)
        set(value) = prefs.edit().putInt(KEY_PREVIEW_EFFECTS_MASK, value).apply()

    enum class MotionMode(val key: String) {
        AUTO("auto"),
        ON("on"),
        OFF("off");

        companion object {
            fun fromKey(raw: String?): MotionMode =
                entries.firstOrNull { it.key == raw } ?: AUTO
        }
    }

    /** Controls canvas ripples, theme loops, and press animations (AUTO, ON, OFF). */
    var motionMode: MotionMode
        get() = MotionMode.fromKey(prefs.getString(KEY_MOTION_MODE, MotionMode.AUTO.key))
        set(value) = prefs.edit().putString(KEY_MOTION_MODE, value.key).apply()

    /**
     * Preset feel for `LIQUID_FLUID` water themes.
     * Precomputed constants keep `DeviceTiltTracker` and `onDraw()` strictly zero-alloc.
     */
    enum class LiquidMotionMode(
        val key: String,
        val tapSloshMul: Float,
        val shakeMagThreshold: Float,
        val shakeAxisThreshold: Float,
        val shakeDivisorX: Float,
        val shakeDivisorY: Float,
        val shakeVelMul: Float,
        val springClampX: Float,
        val springClampY: Float,
        val tiltWaveGain: Float,
        val tiltWaveCap: Float,
        val splashPushMul: Float,
        val splashSlopeMul: Float,
        val rowLagMul: Float,
        val fillMin: Float,
        val fillMax: Float,
        val flatnessMul: Float,
        val travelSpeed: Float,
        val travelAmp: Float,
        val waveBase: Float,
        val waveSlosh: Float,
        val waveVert: Float,
        val sloshWaveMul: Float,
        val splashWaveMul: Float,
        val centerDomeVert: Float,
        val centerDomeBounce: Float,
        val bubbleThreshold: Float,
        val bubbleTapPeak: Float,
        val foamStart: Float,
        val foamStrokeBoost: Float,
        val sprayThreshold: Float,
    ) {
        CALM(
            key = "calm",
            tapSloshMul = 0.08f,
            shakeMagThreshold = 5.0f,
            shakeAxisThreshold = 2.4f,
            shakeDivisorX = 14.0f,
            shakeDivisorY = 13.0f,
            shakeVelMul = 0.16f,
            springClampX = 2.6f,
            springClampY = 2.2f,
            tiltWaveGain = 0.08f,
            tiltWaveCap = 0.26f,
            splashPushMul = 0.04f,
            splashSlopeMul = 0.06f,
            rowLagMul = 0.010f,
            fillMin = 0.24f,
            fillMax = 0.56f,
            flatnessMul = 0.03f,
            travelSpeed = 1.65f,
            travelAmp = 0.012f,
            waveBase = 0.024f,
            waveSlosh = 0.05f,
            waveVert = 0.025f,
            sloshWaveMul = 0.07f,
            splashWaveMul = 0.10f,
            centerDomeVert = 0.06f,
            centerDomeBounce = 0.10f,
            bubbleThreshold = 0.45f,
            bubbleTapPeak = 0.16f,
            foamStart = 0.50f,
            foamStrokeBoost = 0.70f,
            sprayThreshold = 0.92f,
        ),
        BALANCED(
            key = "balanced",
            tapSloshMul = 0.20f,
            shakeMagThreshold = 2.6f,
            shakeAxisThreshold = 1.2f,
            shakeDivisorX = 9.5f,
            shakeDivisorY = 8.5f,
            shakeVelMul = 0.36f,
            springClampX = 5.2f,
            springClampY = 4.2f,
            tiltWaveGain = 0.16f,
            tiltWaveCap = 0.42f,
            splashPushMul = 0.08f,
            splashSlopeMul = 0.14f,
            rowLagMul = 0.024f,
            fillMin = 0.16f,
            fillMax = 0.72f,
            flatnessMul = 0.06f,
            travelSpeed = 2.45f,
            travelAmp = 0.022f,
            waveBase = 0.048f,
            waveSlosh = 0.10f,
            waveVert = 0.05f,
            sloshWaveMul = 0.14f,
            splashWaveMul = 0.20f,
            centerDomeVert = 0.13f,
            centerDomeBounce = 0.22f,
            bubbleThreshold = 0.24f,
            bubbleTapPeak = 0.32f,
            foamStart = 0.25f,
            foamStrokeBoost = 1.25f,
            sprayThreshold = 0.62f,
        ),
        PLAYFUL(
            key = "playful",
            tapSloshMul = 0.45f,
            shakeMagThreshold = 1.0f,
            shakeAxisThreshold = 0.55f,
            shakeDivisorX = 7.5f,
            shakeDivisorY = 6.5f,
            shakeVelMul = 0.48f,
            springClampX = 5.8f,
            springClampY = 4.8f,
            tiltWaveGain = 0.24f,
            tiltWaveCap = 0.56f,
            splashPushMul = 0.14f,
            splashSlopeMul = 0.22f,
            rowLagMul = 0.032f,
            fillMin = 0.08f,
            fillMax = 0.88f,
            flatnessMul = 0.08f,
            travelSpeed = 3.30f,
            travelAmp = 0.032f,
            waveBase = 0.072f,
            waveSlosh = 0.16f,
            waveVert = 0.08f,
            sloshWaveMul = 0.24f,
            splashWaveMul = 0.30f,
            centerDomeVert = 0.22f,
            centerDomeBounce = 0.34f,
            bubbleThreshold = 0.10f,
            bubbleTapPeak = 0.55f,
            foamStart = 0.0f,
            foamStrokeBoost = 1.35f,
            sprayThreshold = 0.34f,
        );

        companion object {
            fun fromKey(raw: String?): LiquidMotionMode =
                entries.firstOrNull { it.key == raw } ?: BALANCED
        }
    }

    /** Controls how calm or lively `LIQUID_FLUID` water themes react to taps and shakes. */
    var liquidMotionMode: LiquidMotionMode
        get() = LiquidMotionMode.fromKey(prefs.getString(KEY_LIQUID_MOTION_MODE, LiquidMotionMode.BALANCED.key))
        set(value) = prefs.edit().putString(KEY_LIQUID_MOTION_MODE, value.key).apply()

    var contributedItemHashes: Set<String>
        get() {
            val ordered = prefs.getString(KEY_CONTRIBUTED_ITEM_HASHES_ORDERED, null)
            if (!ordered.isNullOrEmpty()) {
                return ordered.split(',').filterTo(LinkedHashSet()) { it.isNotBlank() }
            }
            return prefs.getStringSet(KEY_CONTRIBUTED_ITEM_HASHES, emptySet())
                ?.toCollection(LinkedHashSet()) ?: emptySet()
        }
        set(value) {
            val capped = if (value.size > 500) value.toList().takeLast(500) else value.toList()
            prefs.edit()
                .putString(KEY_CONTRIBUTED_ITEM_HASHES_ORDERED, capped.joinToString(","))
                .remove(KEY_CONTRIBUTED_ITEM_HASHES)
                .apply()
        }

    fun recordContributedItemHashes(newHashes: Collection<String>) {
        if (newHashes.isEmpty()) return
        val merged = LinkedHashSet<String>(contributedItemHashes)
        for (h in newHashes) {
            if (h.isNotBlank()) {
                merged.remove(h)
                merged.add(h)
            }
        }
        contributedItemHashes = merged
    }

    /** Tap feedback style for continuous chroma themes: SHOCKWAVE, KEY_GLOW, or OFF. */
    var chromaTapEffect: String
        get() = prefs.getString(KEY_CHROMA_TAP_EFFECT, CHROMA_TAP_SHOCKWAVE) ?: CHROMA_TAP_SHOCKWAVE
        set(value) = prefs.edit().putString(KEY_CHROMA_TAP_EFFECT, value).apply()

    /** Quick-tweak override for chroma animation speed (< 0 means use theme default). */
    var themeChromaSpeedOverride: Float
        get() = prefs.getFloat(KEY_THEME_CHROMA_SPEED_OVERRIDE, -1f)
        set(value) = prefs.edit().putFloat(KEY_THEME_CHROMA_SPEED_OVERRIDE, value).apply()

    /** Quick-tweak override for ripple/under-key glow intensity (< 0 means use theme default). */
    var themeGlowOverride: Float
        get() = prefs.getFloat(KEY_THEME_GLOW_OVERRIDE, -1f)
        set(value) = prefs.edit().putFloat(KEY_THEME_GLOW_OVERRIDE, value).apply()

    /** Quick-tweak override for frosted glass / gradient key opacity (< 0 means use theme default). */
    var themeGlassOverride: Float
        get() = prefs.getFloat(KEY_THEME_GLASS_OVERRIDE, -1f)
        set(value) = prefs.edit().putFloat(KEY_THEME_GLASS_OVERRIDE, value).apply()

    /** Quick-tweak override for dragon artwork crest glow opacity (< 0 means use theme default). */
    var themeArtworkOverride: Float
        get() = prefs.getFloat(KEY_THEME_ARTWORK_OVERRIDE, -1f)
        set(value) = prefs.edit().putFloat(KEY_THEME_ARTWORK_OVERRIDE, value).apply()

    /** Quick-tweak override for standard keycap elevation: "", "flat", or "elevated". */
    var themeFlatOverride: String
        get() = prefs.getString(KEY_THEME_FLAT_OVERRIDE, "") ?: ""
        set(value) = prefs.edit().putString(KEY_THEME_FLAT_OVERRIDE, value).apply()

    /**
     * Transient live-preview overrides written by Theme Studio so the real IME
     * updates instantly without modifying the user's saved [themeId] or
     * [rippleStyleOverride]. Always cleared when preview closes or Theme Studio exits.
     */
    var previewThemeId: String
        get() = prefs.getString(KEY_PREVIEW_THEME_ID, "") ?: ""
        set(value) = prefs.edit().putString(KEY_PREVIEW_THEME_ID, value).apply()

    var previewRippleStyle: String
        get() = prefs.getString(KEY_PREVIEW_RIPPLE_STYLE, "") ?: ""
        set(value) = prefs.edit().putString(KEY_PREVIEW_RIPPLE_STYLE, value).apply()

    fun setThemePreview(themeId: String, rippleStyle: String = "") {
        prefs.edit()
            .putString(KEY_PREVIEW_THEME_ID, themeId)
            .putString(KEY_PREVIEW_RIPPLE_STYLE, rippleStyle)
            .apply()
    }

    fun clearThemePreview() {
        if (prefs.contains(KEY_PREVIEW_THEME_ID) ||
            prefs.contains(KEY_PREVIEW_RIPPLE_STYLE) ||
            prefs.contains(KEY_PREVIEW_EFFECTS_MASK)
        ) {
            prefs.edit()
                .remove(KEY_PREVIEW_THEME_ID)
                .remove(KEY_PREVIEW_RIPPLE_STYLE)
                .remove(KEY_PREVIEW_EFFECTS_MASK)
                .apply()
        }
    }

    var hasCompletedOnboarding: Boolean
        get() = if (prefs.contains(KEY_ONBOARDING_COMPLETED)) {
            prefs.getBoolean(KEY_ONBOARDING_COMPLETED, false)
        } else {
            prefs.contains(com.lekhani.android.model.LayoutRegistry.PREF_ENABLED_LAYOUTS)
        }
        set(value) = prefs.edit().putBoolean(KEY_ONBOARDING_COMPLETED, value).apply()

    var appThemeMode: AppThemeMode
        get() {
            val raw = prefs.getString(KEY_APP_THEME_MODE, AppThemeMode.SYSTEM.name)
            return try { AppThemeMode.valueOf(raw ?: AppThemeMode.SYSTEM.name) } catch (_: Exception) { AppThemeMode.SYSTEM }
        }
        set(value) = prefs.edit().putString(KEY_APP_THEME_MODE, value.name).apply()

    var customWallpaperUri: String
        get() = prefs.getString(KEY_CUSTOM_WALLPAPER_URI, "") ?: ""
        set(value) = prefs.edit().putString(KEY_CUSTOM_WALLPAPER_URI, value).apply()

    var wallpaperOpacity: Float
        get() = prefs.getFloat(KEY_WALLPAPER_OPACITY, 0.35f)
        set(value) = prefs.edit().putFloat(KEY_WALLPAPER_OPACITY, value).apply()

    var wallpaperDim: Float
        get() = prefs.getFloat(KEY_WALLPAPER_DIM, 0.25f)
        set(value) = prefs.edit().putFloat(KEY_WALLPAPER_DIM, value).apply()

    /** Frosted blur amount (0f = sharp, 1f = soft frosted glass). Baked once on decode. */
    var wallpaperBlur: Float
        get() = prefs.getFloat(KEY_WALLPAPER_BLUR, 0f)
        set(value) = prefs.edit().putFloat(KEY_WALLPAPER_BLUR, value.coerceIn(0f, 1f)).apply()

    /** Master enable toggle so users can turn wallpaper off without losing photo & tweaks. */
    var wallpaperEnabled: Boolean
        get() = prefs.getBoolean(KEY_WALLPAPER_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_WALLPAPER_ENABLED, value).apply()

    /** Zoom scale (1.0f = fit/cover, 2.5f = zoomed in). */
    var wallpaperZoom: Float
        get() = prefs.getFloat(KEY_WALLPAPER_ZOOM, 1.0f)
        set(value) = prefs.edit().putFloat(KEY_WALLPAPER_ZOOM, value.coerceIn(1.0f, 2.5f)).apply()

    /** Auto-adapt accent & contrast from custom wallpaper colors (good by default). */
    var wallpaperMatchColors: Boolean
        get() = prefs.getBoolean(KEY_WALLPAPER_MATCH_COLORS, true)
        set(value) = prefs.edit().putBoolean(KEY_WALLPAPER_MATCH_COLORS, value).apply()

    var heightScale: Float
        get() = prefs.getFloat(KEY_HEIGHT_SCALE, 1.0f)
        set(value) = prefs.edit().putFloat(KEY_HEIGHT_SCALE, value).apply()

    var heightScaleLandscape: Float
        get() = prefs.getFloat(KEY_HEIGHT_SCALE_LANDSCAPE, 0.82f)
        set(value) = prefs.edit().putFloat(KEY_HEIGHT_SCALE_LANDSCAPE, value).apply()

    fun getHeightScaleForOrientation(orientation: Int): Float {
        return if (orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE) {
            heightScaleLandscape
        } else {
            heightScale
        }
    }

    var keyMarginH: Float
        get() = prefs.getFloat(KEY_MARGIN_H, 3.0f)
        set(value) = prefs.edit().putFloat(KEY_MARGIN_H, value).apply()

    var keyMarginV: Float
        get() = prefs.getFloat(KEY_MARGIN_V, 4.0f)
        set(value) = prefs.edit().putFloat(KEY_MARGIN_V, value).apply()

    var bottomChinPadding: Float
        get() = prefs.getFloat(KEY_BOTTOM_CHIN, getDefaultBottomChin())
        set(value) = prefs.edit().putFloat(KEY_BOTTOM_CHIN, value).apply()

    var longPressDelayMs: Long
        get() = prefs.getLong(KEY_LONG_PRESS_DELAY, 300L)
        set(value) = prefs.edit().putLong(KEY_LONG_PRESS_DELAY, value).apply()

    var showKeyBorders: Boolean
        get() = prefs.getBoolean(KEY_SHOW_KEY_BORDERS, false)
        set(value) = prefs.edit().putBoolean(KEY_SHOW_KEY_BORDERS, value).apply()

    var showDedicatedNumberRow: Boolean
        get() = prefs.getBoolean(KEY_SHOW_DEDICATED_NUMBER_ROW, false)
        set(value) = prefs.edit().putBoolean(KEY_SHOW_DEDICATED_NUMBER_ROW, value).apply()

    var autoSwitchNumpad: Boolean
        get() = prefs.getBoolean(KEY_AUTO_SWITCH_NUMPAD, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_SWITCH_NUMPAD, value).apply()

    var avroNumeralsBengali: Boolean
        get() = prefs.getBoolean(KEY_AVRO_NUMERALS_BENGALI, false)
        set(value) = prefs.edit().putBoolean(KEY_AVRO_NUMERALS_BENGALI, value).apply()

    var showHomeRowAccents: Boolean
        get() = prefs.getBoolean(KEY_SHOW_HOMEROW_ACCENTS, false)
        set(value) = prefs.edit().putBoolean(KEY_SHOW_HOMEROW_ACCENTS, value).apply()

    enum class VoiceRecognitionMode {
        ON_DEVICE_ONLY,
        AUTO_FALLBACK,
        SYSTEM_DEFAULT,
    }

    var allowThemeTactileOverrides: Boolean
        get() = prefs.getBoolean(KEY_ALLOW_THEME_TACTILE_OVERRIDES, false)
        set(value) = prefs.edit().putBoolean(KEY_ALLOW_THEME_TACTILE_OVERRIDES, value).apply()

    var voiceRecognitionMode: VoiceRecognitionMode
        get() {
            val raw = prefs.getString(KEY_VOICE_RECOGNITION_MODE, VoiceRecognitionMode.AUTO_FALLBACK.name)
                ?: VoiceRecognitionMode.AUTO_FALLBACK.name
            return runCatching { VoiceRecognitionMode.valueOf(raw) }
                .getOrDefault(VoiceRecognitionMode.AUTO_FALLBACK)
        }
        set(value) = prefs.edit().putString(KEY_VOICE_RECOGNITION_MODE, value.name).apply()

    var voiceAutoPunctuation: Boolean
        get() = prefs.getBoolean(KEY_VOICE_AUTO_PUNCTUATION, true)
        set(value) = prefs.edit().putBoolean(KEY_VOICE_AUTO_PUNCTUATION, value).apply()

    var showKeyPreviews: Boolean
        get() = prefs.getBoolean(KEY_SHOW_KEY_PREVIEWS, true)
        set(value) = prefs.edit().putBoolean(KEY_SHOW_KEY_PREVIEWS, value).apply()

    var heatmapPersistEnabled: Boolean
        get() = prefs.getBoolean(KEY_HEATMAP_PERSIST_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_HEATMAP_PERSIST_ENABLED, value).apply()

    var lengthMeterLimit: Int
        get() = prefs.getInt(KEY_LENGTH_METER_LIMIT, 160).coerceIn(40, 10_000)
        set(value) = prefs.edit().putInt(KEY_LENGTH_METER_LIMIT, value.coerceIn(40, 10_000)).apply()

    var heatmapCountsRaw: String
        get() = prefs.getString(KEY_HEATMAP_COUNTS_RAW, "") ?: ""
        set(value) = prefs.edit().putString(KEY_HEATMAP_COUNTS_RAW, value).apply()

    var heatmapResetToken: Long
        get() = prefs.getLong(KEY_HEATMAP_RESET_TOKEN, 0L)
        set(value) = prefs.edit().putLong(KEY_HEATMAP_RESET_TOKEN, value).apply()

    fun clearHeatmapData() {
        prefs.edit()
            .remove(KEY_HEATMAP_COUNTS_RAW)
            .putLong(KEY_HEATMAP_RESET_TOKEN, System.currentTimeMillis())
            .apply()
    }

    var showLayoutNameOnSpacebar: Boolean
        get() = prefs.getBoolean(KEY_SHOW_LAYOUT_NAME_ON_SPACEBAR, true)
        set(value) = prefs.edit().putBoolean(KEY_SHOW_LAYOUT_NAME_ON_SPACEBAR, value).apply()

    var showBilateralAura: Boolean
        get() = prefs.getBoolean(KEY_SHOW_BILATERAL_AURA, false)
        set(value) = prefs.edit().putBoolean(KEY_SHOW_BILATERAL_AURA, value).apply()

    var showKeyHints: Boolean
        get() = prefs.getBoolean(KEY_SHOW_KEY_HINTS, true)
        set(value) = prefs.edit().putBoolean(KEY_SHOW_KEY_HINTS, value).apply()

    var swipeUpFlickEnabled: Boolean
        get() = prefs.getBoolean(KEY_SWIPE_UP_FLICK, true)
        set(value) = prefs.edit().putBoolean(KEY_SWIPE_UP_FLICK, value).apply()

    var longPressClipboardShortcuts: Boolean
        get() = prefs.getBoolean(KEY_LONG_PRESS_CLIPBOARD_SHORTCUTS, true)
        set(value) = prefs.edit().putBoolean(KEY_LONG_PRESS_CLIPBOARD_SHORTCUTS, value).apply()

    // ── Global Bengali Smart Input Preferences ──────────────────────────────
    var smartInitialKarEnabled: Boolean
        get() = prefs.getBoolean(KEY_SMART_INITIAL_KAR, true)
        set(value) = prefs.edit().putBoolean(KEY_SMART_INITIAL_KAR, value).apply()

    var hasantaConjunctsEnabled: Boolean
        get() = prefs.getBoolean(KEY_HASANTA_CONJUNCTS, true)
        set(value) = prefs.edit().putBoolean(KEY_HASANTA_CONJUNCTS, value).apply()

    var geminateDoubleTapEnabled: Boolean
        get() = prefs.getBoolean(KEY_GEMINATE_DOUBLE_TAP, false)
        set(value) = prefs.edit().putBoolean(KEY_GEMINATE_DOUBLE_TAP, value).apply()

    var hasantaHapticEnabled: Boolean
        get() = prefs.getBoolean(KEY_HASANTA_HAPTIC, true)
        set(value) = prefs.edit().putBoolean(KEY_HASANTA_HAPTIC, value).apply()

    // ── Lekhani Phonetic (LPS) Layout Preferences ─────────────────────────
    var lpsDisambiguationChips: Boolean
        get() = prefs.getBoolean(KEY_LPS_DISAMBIGUATION_CHIPS, true)
        set(value) = prefs.edit().putBoolean(KEY_LPS_DISAMBIGUATION_CHIPS, value).apply()

    var lpsSmartAutocorrect: Boolean
        get() = prefs.getBoolean(KEY_LPS_SMART_AUTOCORRECT, true)
        set(value) = prefs.edit().putBoolean(KEY_LPS_SMART_AUTOCORRECT, value).apply()

    var lpsClassicMode: Boolean
        get() = if (prefs.contains(KEY_LPS_CLASSIC_MODE)) {
            prefs.getBoolean(KEY_LPS_CLASSIC_MODE, false)
        } else {
            isLowRamDevice
        }
        set(value) = prefs.edit().putBoolean(KEY_LPS_CLASSIC_MODE, value).apply()

    var avroClassicLayoutEnabled: Boolean
        get() = prefs.getBoolean(KEY_AVRO_CLASSIC_LAYOUT_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_AVRO_CLASSIC_LAYOUT_ENABLED, value).apply()

    var lpsClassicLayoutEnabled: Boolean
        get() = prefs.getBoolean(KEY_LPS_CLASSIC_LAYOUT_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_LPS_CLASSIC_LAYOUT_ENABLED, value).apply()

    var activeClassicVariant: Boolean
        get() = prefs.getBoolean(KEY_ACTIVE_CLASSIC_VARIANT, false)
        set(value) = prefs.edit().putBoolean(KEY_ACTIVE_CLASSIC_VARIANT, value).apply()

    fun isPhoneticClassicActive(layout: LekhaniLayoutType): Boolean = when (layout) {
        LekhaniLayoutType.AVRO -> pureAvroMode || (avroClassicLayoutEnabled && activeClassicVariant)
        LekhaniLayoutType.LPS_PHONETIC -> lpsClassicMode || (lpsClassicLayoutEnabled && activeClassicVariant)
        else -> false
    }

    // ── Probhat Layout Preferences (Legacy mappings) ─────────────────────────
    var probhatHasantaConjuncts: Boolean
        get() = isHasantaConjunctsActive(LekhaniLayoutType.PROBHAT)
        set(value) = prefs.edit().putBoolean(KEY_PROBHAT_HASANTA_CONJUNCTS, value).apply()

    var probhatSmartInitialKar: Boolean
        get() = isSmartInitialKarActive(LekhaniLayoutType.PROBHAT)
        set(value) = prefs.edit().putBoolean(KEY_PROBHAT_SMART_INITIAL_KAR, value).apply()

    var probhatGeminateDoubleTap: Boolean
        get() = isGeminateDoubleTapActive(LekhaniLayoutType.PROBHAT)
        set(value) = prefs.edit().putBoolean(KEY_PROBHAT_GEMINATE_DOUBLE_TAP, value).apply()

    var probhatDeadKeyHaptic: Boolean
        get() = isHasantaHapticActive(LekhaniLayoutType.PROBHAT)
        set(value) = prefs.edit().putBoolean(KEY_PROBHAT_DEAD_KEY_HAPTIC, value).apply()

    var probhatRephHint: Boolean
        get() = prefs.getBoolean(KEY_PROBHAT_REPH_HINT, true)
        set(value) = prefs.edit().putBoolean(KEY_PROBHAT_REPH_HINT, value).apply()

    // ── National (BBS) Layout Preferences ─────────────────────────────────
    var nationalJuktobornoAssist: Boolean
        get() = prefs.getBoolean(KEY_NATIONAL_JUKTOBORNO_ASSIST, true)
        set(value) = prefs.edit().putBoolean(KEY_NATIONAL_JUKTOBORNO_ASSIST, value).apply()

    var nationalNumeralsBengali: Boolean
        get() = prefs.getBoolean(KEY_NATIONAL_NUMERALS_BENGALI, true)
        set(value) = prefs.edit().putBoolean(KEY_NATIONAL_NUMERALS_BENGALI, value).apply()

    // ── Gboard Style Layout Preferences ──────────────────────────────────
    var gboardAlternatePopups: Boolean
        get() = prefs.getBoolean(KEY_GBOARD_ALTERNATE_POPUPS, true)
        set(value) = prefs.edit().putBoolean(KEY_GBOARD_ALTERNATE_POPUPS, value).apply()

    var gboardDynamicPhalaRow: Boolean
        get() = prefs.getBoolean(KEY_GBOARD_DYNAMIC_PHALA_ROW, true)
        set(value) = prefs.edit().putBoolean(KEY_GBOARD_DYNAMIC_PHALA_ROW, value).apply()

    // ── English Layout Preferences ────────────────────────────────────────
    var englishAutoCapitalize: Boolean
        get() = prefs.getBoolean(KEY_ENGLISH_AUTO_CAPITALIZE, true)
        set(value) = prefs.edit().putBoolean(KEY_ENGLISH_AUTO_CAPITALIZE, value).apply()

    var englishPredictiveSuggestions: Boolean
        get() = prefs.getBoolean(KEY_ENGLISH_PREDICTIVE_SUGGESTIONS, true)
        set(value) = prefs.edit().putBoolean(KEY_ENGLISH_PREDICTIVE_SUGGESTIONS, value).apply()

    var uiLanguage: String
        get() = prefs.getString(KEY_UI_LANGUAGE, null)
            ?: if (java.util.Locale.getDefault().language == "bn") "bn" else "en"
        set(value) = prefs.edit().putString(KEY_UI_LANGUAGE, value).apply()

    var fontStyle: String
        get() = prefs.getString(KEY_FONT_STYLE, FONT_SYSTEM) ?: FONT_SYSTEM
        set(value) = prefs.edit().putString(KEY_FONT_STYLE, value).apply()

    var fontScale: Float
        get() = prefs.getFloat(KEY_FONT_SCALE, 1.0f)
        set(value) = prefs.edit().putFloat(KEY_FONT_SCALE, value).apply()

    // ── Haptics & Sound Settings ──────────────────────────────────────────────
    var hapticEnabled: Boolean
        get() = prefs.getBoolean(KEY_HAPTIC_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_HAPTIC_ENABLED, value).apply()

    var hapticDurationMs: Int
        get() = prefs.getInt(KEY_HAPTIC_DURATION_MS, 20)
        set(value) = prefs.edit().putInt(KEY_HAPTIC_DURATION_MS, value).apply()

    var soundEnabled: Boolean
        get() = prefs.getBoolean(KEY_SOUND_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_SOUND_ENABLED, value).apply()

    var soundPack: String
        get() = prefs.getString(KEY_SOUND_PACK, SOUND_SYSTEM) ?: SOUND_SYSTEM
        set(value) = prefs.edit().putString(KEY_SOUND_PACK, value).apply()

    var soundVolume: Float
        get() = prefs.getFloat(KEY_SOUND_VOLUME, 0.5f)
        set(value) = prefs.edit().putFloat(KEY_SOUND_VOLUME, value).apply()

    // ── Form Factor & Gesture Settings ────────────────────────────────────────
    var formFactor: FormFactor
        get() {
            val name = prefs.getString(KEY_FORM_FACTOR, FormFactor.STANDARD.name) ?: FormFactor.STANDARD.name
            return runCatching { FormFactor.valueOf(name) }.getOrDefault(FormFactor.STANDARD)
        }
        set(value) = prefs.edit().putString(KEY_FORM_FACTOR, value.name).apply()

    var floatingOffsetX: Float
        get() = prefs.getFloat(KEY_FLOATING_OFFSET_X, 0f)
        set(value) = prefs.edit().putFloat(KEY_FLOATING_OFFSET_X, value).apply()

    var floatingOffsetY: Float
        get() = prefs.getFloat(KEY_FLOATING_OFFSET_Y, 0f)
        set(value) = prefs.edit().putFloat(KEY_FLOATING_OFFSET_Y, value).apply()

    var floatingWidthPercent: Float
        get() = prefs.getFloat(KEY_FLOATING_WIDTH_PERCENT, 0.82f)
        set(value) = prefs.edit().putFloat(KEY_FLOATING_WIDTH_PERCENT, value).apply()

    var spacebarSwipeMode: SpacebarSwipeMode
        get() {
            val name = prefs.getString(KEY_SPACEBAR_SWIPE_MODE, SpacebarSwipeMode.LAYOUT_SWITCH.name) ?: SpacebarSwipeMode.LAYOUT_SWITCH.name
            return runCatching { SpacebarSwipeMode.valueOf(name) }.getOrDefault(SpacebarSwipeMode.LAYOUT_SWITCH)
        }
        set(value) {
            prefs.edit().putString(KEY_SPACEBAR_SWIPE_MODE, value.name).apply()
            spaceCursorSlideEnabled = (value == SpacebarSwipeMode.CURSOR_NAV)
        }

    var spacebarHoldAction: SpacebarHoldAction
        get() {
            val name = prefs.getString(KEY_SPACEBAR_HOLD_ACTION, SpacebarHoldAction.DUAL_GESTURE.name)
                ?: SpacebarHoldAction.DUAL_GESTURE.name
            return runCatching { SpacebarHoldAction.valueOf(name) }.getOrDefault(SpacebarHoldAction.DUAL_GESTURE)
        }
        set(value) = prefs.edit().putString(KEY_SPACEBAR_HOLD_ACTION, value.name).apply()

    var bottomRowKeyMode: BottomRowKeyMode
        get() {
            val name = prefs.getString(KEY_BOTTOM_ROW_KEY_MODE, BottomRowKeyMode.SMART.name) ?: BottomRowKeyMode.SMART.name
            return runCatching { BottomRowKeyMode.valueOf(name) }.getOrDefault(BottomRowKeyMode.SMART)
        }
        set(value) = prefs.edit().putString(KEY_BOTTOM_ROW_KEY_MODE, value.name).apply()

    var spaceCursorSlideEnabled: Boolean
        get() = prefs.getBoolean(KEY_SPACE_CURSOR_SLIDE, true)
        set(value) = prefs.edit().putBoolean(KEY_SPACE_CURSOR_SLIDE, value).apply()

    var volumeKeyCursorMode: VolumeKeyCursorMode
        get() {
            val name = prefs.getString(KEY_VOLUME_KEY_CURSOR_MODE, VolumeKeyCursorMode.DISABLED.name)
                ?: VolumeKeyCursorMode.DISABLED.name
            return runCatching { VolumeKeyCursorMode.valueOf(name) }.getOrDefault(VolumeKeyCursorMode.DISABLED)
        }
        set(value) = prefs.edit().putString(KEY_VOLUME_KEY_CURSOR_MODE, value.name).apply()

    var swipeToDeleteEnabled: Boolean
        get() = prefs.getBoolean(KEY_SWIPE_TO_DELETE, true)
        set(value) = prefs.edit().putBoolean(KEY_SWIPE_TO_DELETE, value).apply()

    var swipeDeleteHighlightInApp: Boolean
        get() = prefs.getBoolean(KEY_SWIPE_DELETE_HIGHLIGHT_IN_APP, true)
        set(value) = prefs.edit().putBoolean(KEY_SWIPE_DELETE_HIGHLIGHT_IN_APP, value).apply()

    var keyGlowRippleEnabled: Boolean
        get() = prefs.getBoolean(KEY_KEY_GLOW_RIPPLE, true)
        set(value) = prefs.edit().putBoolean(KEY_KEY_GLOW_RIPPLE, value).apply()

    var glideTypingEnabled: Boolean
        get() = prefs.getBoolean(KEY_GLIDE_TYPING_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_GLIDE_TYPING_ENABLED, value).apply()

    var codeShieldEnabled: Boolean
        get() = prefs.getBoolean(KEY_CODE_SHIELD_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_CODE_SHIELD_ENABLED, value).apply()

    var doubleSpaceDariEnabled: Boolean
        get() = prefs.getBoolean(KEY_DOUBLE_SPACE_DARI_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_DOUBLE_SPACE_DARI_ENABLED, value).apply()

    var spacebarAutocompleteEnabled: Boolean
        get() = prefs.getBoolean(KEY_SPACEBAR_AUTOCOMPLETE_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_SPACEBAR_AUTOCOMPLETE_ENABLED, value).apply()

    var autoLearnWordsEnabled: Boolean
        get() = prefs.getBoolean(KEY_AUTO_LEARN_WORDS_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_LEARN_WORDS_ENABLED, value).apply()

    var avroShowEnglishPreview: Boolean
        get() = prefs.getBoolean(KEY_AVRO_SHOW_ENGLISH_PREVIEW, true)
        set(value) = prefs.edit().putBoolean(KEY_AVRO_SHOW_ENGLISH_PREVIEW, value).apply()

    var avroDynamicRecomposition: Boolean
        get() = prefs.getBoolean(KEY_AVRO_DYNAMIC_RECOMPOSITION, true)
        set(value) = prefs.edit().putBoolean(KEY_AVRO_DYNAMIC_RECOMPOSITION, value).apply()

    var avroStripOrder: String
        get() = prefs.getString(KEY_AVRO_STRIP_ORDER, STRIP_ORDER_BENGALI_FIRST) ?: STRIP_ORDER_BENGALI_FIRST
        set(value) = prefs.edit().putString(KEY_AVRO_STRIP_ORDER, value).apply()

    var avroPhoneticBackspaceReopening: Boolean
        get() = prefs.getBoolean(KEY_AVRO_PHONETIC_BACKSPACE_REOPENING, true)
        set(value) = prefs.edit().putBoolean(KEY_AVRO_PHONETIC_BACKSPACE_REOPENING, value).apply()

    var pureAvroMode: Boolean
        get() = if (prefs.contains(KEY_PURE_AVRO_MODE)) {
            prefs.getBoolean(KEY_PURE_AVRO_MODE, false)
        } else {
            isLowRamDevice
        }
        set(value) = prefs.edit().putBoolean(KEY_PURE_AVRO_MODE, value).apply()

    var smartPunctuationSpacing: Boolean
        get() = prefs.getBoolean(KEY_SMART_PUNCTUATION_SPACING, true)
        set(value) = prefs.edit().putBoolean(KEY_SMART_PUNCTUATION_SPACING, value).apply()

    // ── Global Typing & Suggestion Master Toggles ─────────────────────────────
    var candidateStripEnabled: Boolean
        get() = prefs.getBoolean(KEY_CANDIDATE_STRIP_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_CANDIDATE_STRIP_ENABLED, value).apply()

    var autocorrectEnabled: Boolean
        get() = prefs.getBoolean(KEY_AUTOCORRECT_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTOCORRECT_ENABLED, value).apply()

    var nextWordPredictionEnabled: Boolean
        get() = prefs.getBoolean(KEY_NEXT_WORD_PREDICTION_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_NEXT_WORD_PREDICTION_ENABLED, value).apply()

    // ── Cascading Layout Overrides & Resolvers ────────────────────────────────
    fun getCandidateStripOverride(layout: LekhaniLayoutType): SettingOverride {
        val key = getOverrideKey(layout, PREFIX_CANDIDATE_STRIP)
        return SettingOverride.fromInt(prefs.getInt(key, SettingOverride.FOLLOW_GLOBAL.value))
    }

    fun setCandidateStripOverride(layout: LekhaniLayoutType, override: SettingOverride) {
        val key = getOverrideKey(layout, PREFIX_CANDIDATE_STRIP)
        prefs.edit().putInt(key, override.value).apply()
    }

    fun isCandidateStripActive(layout: LekhaniLayoutType): Boolean {
        return when (getCandidateStripOverride(layout)) {
            SettingOverride.ALWAYS_ON -> true
            SettingOverride.ALWAYS_OFF -> false
            SettingOverride.FOLLOW_GLOBAL -> candidateStripEnabled
        }
    }

    fun getAutocorrectOverride(layout: LekhaniLayoutType): SettingOverride {
        val key = getOverrideKey(layout, PREFIX_AUTOCORRECT)
        val defaultOverride = if (layout == LekhaniLayoutType.ENGLISH) {
            SettingOverride.ALWAYS_OFF
        } else {
            SettingOverride.FOLLOW_GLOBAL
        }
        return SettingOverride.fromInt(prefs.getInt(key, defaultOverride.value))
    }

    fun setAutocorrectOverride(layout: LekhaniLayoutType, override: SettingOverride) {
        val key = getOverrideKey(layout, PREFIX_AUTOCORRECT)
        prefs.edit().putInt(key, override.value).apply()
    }

    fun isAutocorrectActive(layout: LekhaniLayoutType): Boolean {
        if (layout == LekhaniLayoutType.LPS_PHONETIC && !lpsSmartAutocorrect) {
            return false
        }
        return when (getAutocorrectOverride(layout)) {
            SettingOverride.ALWAYS_ON -> true
            SettingOverride.ALWAYS_OFF -> false
            SettingOverride.FOLLOW_GLOBAL -> !isPhoneticClassicActive(layout) && autocorrectEnabled
        }
    }

    fun getNumberRowOverride(layout: LekhaniLayoutType): SettingOverride {
        val key = getOverrideKey(layout, PREFIX_NUMBER_ROW)
        return SettingOverride.fromInt(prefs.getInt(key, SettingOverride.FOLLOW_GLOBAL.value))
    }

    fun setNumberRowOverride(layout: LekhaniLayoutType, override: SettingOverride) {
        val key = getOverrideKey(layout, PREFIX_NUMBER_ROW)
        prefs.edit().putInt(key, override.value).apply()
    }

    fun isNumberRowActive(layout: LekhaniLayoutType): Boolean {
        return when (getNumberRowOverride(layout)) {
            SettingOverride.ALWAYS_ON -> true
            SettingOverride.ALWAYS_OFF -> false
            SettingOverride.FOLLOW_GLOBAL -> showDedicatedNumberRow
        }
    }

    fun getNextWordOverride(layout: LekhaniLayoutType): SettingOverride {
        val key = getOverrideKey(layout, PREFIX_NEXT_WORD)
        return SettingOverride.fromInt(prefs.getInt(key, SettingOverride.FOLLOW_GLOBAL.value))
    }

    fun setNextWordOverride(layout: LekhaniLayoutType, override: SettingOverride) {
        val key = getOverrideKey(layout, PREFIX_NEXT_WORD)
        prefs.edit().putInt(key, override.value).apply()
    }

    fun isNextWordActive(layout: LekhaniLayoutType): Boolean {
        return when (getNextWordOverride(layout)) {
            SettingOverride.ALWAYS_ON -> true
            SettingOverride.ALWAYS_OFF -> false
            SettingOverride.FOLLOW_GLOBAL -> !isPhoneticClassicActive(layout) && nextWordPredictionEnabled
        }
    }

    // ── Bengali Smart Input Per-Layout Overrides ──────────────────────────────
    fun getSmartInitialKarOverride(layout: LekhaniLayoutType): SettingOverride {
        val key = getOverrideKey(layout, PREFIX_SMART_KAR)
        return SettingOverride.fromInt(prefs.getInt(key, SettingOverride.FOLLOW_GLOBAL.value))
    }

    fun setSmartInitialKarOverride(layout: LekhaniLayoutType, override: SettingOverride) {
        val key = getOverrideKey(layout, PREFIX_SMART_KAR)
        prefs.edit().putInt(key, override.value).apply()
    }

    fun isSmartInitialKarActive(layout: LekhaniLayoutType): Boolean {
        return when (getSmartInitialKarOverride(layout)) {
            SettingOverride.ALWAYS_ON -> true
            SettingOverride.ALWAYS_OFF -> false
            SettingOverride.FOLLOW_GLOBAL -> smartInitialKarEnabled
        }
    }

    fun getHasantaConjunctsOverride(layout: LekhaniLayoutType): SettingOverride {
        val key = getOverrideKey(layout, PREFIX_HASANTA_CONJUNCTS)
        return SettingOverride.fromInt(prefs.getInt(key, SettingOverride.FOLLOW_GLOBAL.value))
    }

    fun setHasantaConjunctsOverride(layout: LekhaniLayoutType, override: SettingOverride) {
        val key = getOverrideKey(layout, PREFIX_HASANTA_CONJUNCTS)
        prefs.edit().putInt(key, override.value).apply()
    }

    fun isHasantaConjunctsActive(layout: LekhaniLayoutType): Boolean {
        return when (getHasantaConjunctsOverride(layout)) {
            SettingOverride.ALWAYS_ON -> true
            SettingOverride.ALWAYS_OFF -> false
            SettingOverride.FOLLOW_GLOBAL -> hasantaConjunctsEnabled
        }
    }

    fun getSwipeUpFlickOverride(layout: LekhaniLayoutType): SettingOverride {
        val key = getOverrideKey(layout, PREFIX_SWIPE_UP_FLICK)
        return SettingOverride.fromInt(prefs.getInt(key, SettingOverride.FOLLOW_GLOBAL.value))
    }

    fun setSwipeUpFlickOverride(layout: LekhaniLayoutType, override: SettingOverride) {
        val key = getOverrideKey(layout, PREFIX_SWIPE_UP_FLICK)
        prefs.edit().putInt(key, override.value).apply()
    }

    fun isSwipeUpFlickActive(layout: LekhaniLayoutType): Boolean {
        return when (getSwipeUpFlickOverride(layout)) {
            SettingOverride.ALWAYS_ON -> true
            SettingOverride.ALWAYS_OFF -> false
            SettingOverride.FOLLOW_GLOBAL -> swipeUpFlickEnabled
        }
    }

    fun getGeminateDoubleTapOverride(layout: LekhaniLayoutType): SettingOverride {
        val key = getOverrideKey(layout, PREFIX_GEMINATE_DOUBLE_TAP)
        return SettingOverride.fromInt(prefs.getInt(key, SettingOverride.FOLLOW_GLOBAL.value))
    }

    fun setGeminateDoubleTapOverride(layout: LekhaniLayoutType, override: SettingOverride) {
        val key = getOverrideKey(layout, PREFIX_GEMINATE_DOUBLE_TAP)
        prefs.edit().putInt(key, override.value).apply()
    }

    fun isGeminateDoubleTapActive(layout: LekhaniLayoutType): Boolean {
        return when (getGeminateDoubleTapOverride(layout)) {
            SettingOverride.ALWAYS_ON -> true
            SettingOverride.ALWAYS_OFF -> false
            SettingOverride.FOLLOW_GLOBAL -> geminateDoubleTapEnabled
        }
    }

    fun getHasantaHapticOverride(layout: LekhaniLayoutType): SettingOverride {
        val key = getOverrideKey(layout, PREFIX_HASANTA_HAPTIC)
        return SettingOverride.fromInt(prefs.getInt(key, SettingOverride.FOLLOW_GLOBAL.value))
    }

    fun setHasantaHapticOverride(layout: LekhaniLayoutType, override: SettingOverride) {
        val key = getOverrideKey(layout, PREFIX_HASANTA_HAPTIC)
        prefs.edit().putInt(key, override.value).apply()
    }

    fun isHasantaHapticActive(layout: LekhaniLayoutType): Boolean {
        return when (getHasantaHapticOverride(layout)) {
            SettingOverride.ALWAYS_ON -> true
            SettingOverride.ALWAYS_OFF -> false
            SettingOverride.FOLLOW_GLOBAL -> hasantaHapticEnabled
        }
    }

    private fun getOverrideKey(layout: LekhaniLayoutType, prefix: String): String {
        return "${prefix}_${layout.name.lowercase()}"
    }

    /** Resets all per-layout overrides for [layout] back to [SettingOverride.FOLLOW_GLOBAL]. */
    fun resetLayoutOverrides(layout: LekhaniLayoutType) {
        val prefixes = listOf(
            PREFIX_CANDIDATE_STRIP,
            PREFIX_AUTOCORRECT,
            PREFIX_NUMBER_ROW,
            PREFIX_NEXT_WORD,
            PREFIX_SMART_KAR,
            PREFIX_HASANTA_CONJUNCTS,
            PREFIX_SWIPE_UP_FLICK,
            PREFIX_GEMINATE_DOUBLE_TAP,
            PREFIX_HASANTA_HAPTIC,
        )
        prefs.edit().apply {
            for (prefix in prefixes) {
                remove(getOverrideKey(layout, prefix))
            }
        }.apply()
    }

    /**
     * Resets typing, gesture, display, sound, and form-factor preferences to factory defaults
     * while preserving onboarding completion, UI language, theme, and user dictionaries.
     */
    fun resetAllSettingsToDefaults() {
        val preserveOnboarding = hasCompletedOnboarding
        val preserveLang = uiLanguage
        val preserveTheme = themeId
        val preserveAppTheme = appThemeMode
        prefs.edit().clear().apply()
        hasCompletedOnboarding = preserveOnboarding
        uiLanguage = preserveLang
        themeId = preserveTheme
        appThemeMode = preserveAppTheme
    }

    // ── Clipboard Settings ────────────────────────────────────────────────────
    var clipboardRetentionMinutes: Int
        get() = prefs.getInt(KEY_CLIPBOARD_RETENTION_MINUTES, 60)
        set(value) = prefs.edit().putInt(KEY_CLIPBOARD_RETENTION_MINUTES, value).apply()

    // ── Toolbar & Tool Vault Settings ────────────────────────────────────────
    var toolbarTools: String
        get() = prefs.getString(KEY_TOOLBAR_TOOLS, DEFAULT_TOOLBAR) ?: DEFAULT_TOOLBAR
        set(value) = prefs.edit().putString(KEY_TOOLBAR_TOOLS, value).apply()

    var vaultTools: String
        get() = prefs.getString(KEY_VAULT_TOOLS, DEFAULT_VAULT) ?: DEFAULT_VAULT
        set(value) = prefs.edit().putString(KEY_VAULT_TOOLS, value).apply()

    var spatialCalibrationJson: String?
        get() = prefs.getString(KEY_SPATIAL_CALIBRATION, null)
        set(value) = prefs.edit().putString(KEY_SPATIAL_CALIBRATION, value).apply()

    fun getActiveToolbarTools(): List<ToolbarTool> {
        val raw = toolbarTools
        return raw.split(",")
            .mapNotNull { name -> runCatching { ToolbarTool.valueOf(name.trim()) }.getOrNull() }
            .ifEmpty { DEFAULT_TOOL_LIST }
    }

    fun setToolbarToolsList(tools: List<ToolbarTool>) {
        toolbarTools = tools.joinToString(",") { it.name }
    }

    fun getVaultTools(): List<ToolbarTool> {
        val active = getActiveToolbarTools().toSet()
        val raw = vaultTools
        val saved = raw.split(",")
            .mapNotNull { name -> runCatching { ToolbarTool.valueOf(name.trim()) }.getOrNull() }
            .filter { !active.contains(it) }
        val allAvailable = ToolbarTool.values().toList()
        val missing = allAvailable.filter { !active.contains(it) && !saved.contains(it) }
        return (saved + missing).ifEmpty { DEFAULT_VAULT_LIST }
    }

    fun setVaultToolsList(tools: List<ToolbarTool>) {
        vaultTools = tools.joinToString(",") { it.name }
    }

    fun resetToolsToDefault() {
        setToolbarToolsList(DEFAULT_TOOL_LIST)
        setVaultToolsList(DEFAULT_VAULT_LIST)
    }

    enum class SettingOverride(val value: Int, val titleBengali: String, val titleEnglish: String) {
        FOLLOW_GLOBAL(0, "গ্লোবাল ডিফল্ট অনুসরণ", "Follow Global"),
        ALWAYS_ON(1, "সর্বদা চালু", "Always On"),
        ALWAYS_OFF(2, "সর্বদা বন্ধ", "Always Off");

        companion object {
            fun fromInt(v: Int): SettingOverride = entries.firstOrNull { it.value == v } ?: FOLLOW_GLOBAL
        }
    }

    enum class SpacebarSwipeMode(val titleBengali: String, val titleEnglish: String) {
        CURSOR_NAV("কার্সার স্লাইড (Cursor Slide)", "Cursor Slide"),
        LAYOUT_SWITCH("লেআউট পরিবর্তন (Layout Switch)", "Layout Switch"),
        DISABLED("নিষ্ক্রিয় (Disabled)", "Disabled"),
    }

    enum class SpacebarHoldAction {
        DUAL_GESTURE,
        LAYOUT_PICKER,
        OFF,
    }

    enum class VolumeKeyCursorMode(val titleBengali: String, val titleEnglish: String) {
        DISABLED("নিষ্ক্রিয় (Disabled)", "Disabled"),
        UP_LEFT_DOWN_RIGHT("ভলিউম আপ = বামে, ডাউন = ডানে", "Up = Left, Down = Right"),
        UP_RIGHT_DOWN_LEFT("ভলিউম আপ = ডানে, ডাউন = বামে", "Up = Right, Down = Left"),
    }

    enum class BottomRowKeyMode(val titleBengali: String, val titleEnglish: String) {
        SMART("স্মার্ট / স্বয়ংক্রিয়", "Smart (Automatic)"),
        EMOJI("সর্বদা ইমোজি", "Always Emoji Key"),
        LANGUAGE_SWITCH("সর্বদা ভাষা", "Always Language Key"),
    }

    enum class FormFactor(val titleBengali: String, val titleEnglish: String) {
        STANDARD("ফুল স্ক্রিন (Standard)", "Standard Full"),
        ONE_HANDED_LEFT("একহাতে বাম (One-Handed Left)", "One-Handed Left"),
        ONE_HANDED_RIGHT("একহাতে ডান (One-Handed Right)", "One-Handed Right"),
        FLOATING("ভাসমান উইন্ডো (Floating)", "Floating Window"),
        SPLIT("স্প্লিট মোড (Split)", "Split Mode"),
    }

    enum class AppThemeMode(val titleBengali: String, val titleEnglish: String) {
        SYSTEM("সিস্টেম ডিফল্ট", "Follow System"),
        LIGHT("লাইট থিম", "Always Light"),
        DARK("ডার্ক থিম", "Always Dark"),
        DYNAMIC("মেটেরিয়াল ইউ", "Material You Dynamic"),
        MATCH_KEYBOARD("কীবোর্ডের অনুরূপ", "Match Keyboard"),
    }

    enum class ToolbarTool(val titleBengali: String, val titleEnglish: String) {
        EMOJI("ইমোজি", "Emoji"),
        TEXT_EDITOR("এডিটর", "Editor"),
        VOICE("ভয়েস", "Voice"),
        CLIPBOARD("ক্লিপবোর্ড", "Clipboard"),
        DICTIONARY("শব্দকোষ", "Dictionary"),
        NUMPAD("নম্বর প্যাড", "Numpad"),
        RESIZE("উচ্চতা", "Height"),
        THEME("থিম", "Theme"),
        ONE_HANDED("একহাতে", "One-Handed"),
        FLOATING("ভাসমান", "Floating"),
        SPLIT("বিভক্ত", "Split"),
        PHONETIC_MODE("ক্লাসিক/স্মার্ট", "Classic/Smart"),
        SETTINGS("সেটিংস", "Settings"),
    }

    companion object {
        const val PREFS_NAME = "lekhani_device_prefs"

        const val KEY_UI_LANGUAGE = "ui_language"
        const val KEY_THEME_ID = "theme_id"
        const val KEY_RIPPLE_STYLE_OVERRIDE = "ripple_style_override"
        const val KEY_THEME_RIPPLE_OVERRIDES = "theme_ripple_overrides"
        const val KEY_THEME_EFFECTS_OVERRIDES = "theme_effects_overrides"
        const val KEY_PREVIEW_EFFECTS_MASK = "preview_effects_mask"
        const val KEY_CHROMA_TAP_EFFECT = "chroma_tap_effect"
        const val KEY_MOTION_MODE = "effects_motion_mode"
        const val KEY_LIQUID_MOTION_MODE = "effects_liquid_motion_mode"
        const val KEY_CONTRIBUTED_ITEM_HASHES = "contributed_item_hashes"
        const val KEY_CONTRIBUTED_ITEM_HASHES_ORDERED = "contributed_item_hashes_ordered"
        const val KEY_THEME_CHROMA_SPEED_OVERRIDE = "theme_chroma_speed_override"
        const val KEY_THEME_GLOW_OVERRIDE = "theme_glow_override"
        const val KEY_THEME_GLASS_OVERRIDE = "theme_glass_override"
        const val KEY_THEME_ARTWORK_OVERRIDE = "theme_artwork_override"
        const val KEY_THEME_FLAT_OVERRIDE = "theme_flat_override"
        const val CHROMA_TAP_SHOCKWAVE = "SHOCKWAVE"
        const val CHROMA_TAP_KEY_GLOW = "KEY_GLOW"
        const val CHROMA_TAP_OFF = "OFF"
        const val KEY_PREVIEW_THEME_ID = "preview_theme_id"
        const val KEY_PREVIEW_RIPPLE_STYLE = "preview_ripple_style"
        const val KEY_APP_THEME_MODE = "app_theme_mode"
        const val KEY_CUSTOM_WALLPAPER_URI = "custom_wallpaper_uri"
        const val KEY_WALLPAPER_OPACITY = "custom_wallpaper_opacity"
        const val KEY_WALLPAPER_DIM = "custom_wallpaper_dim"
        const val KEY_WALLPAPER_BLUR = "custom_wallpaper_blur"
        const val KEY_WALLPAPER_ENABLED = "custom_wallpaper_enabled"
        const val KEY_WALLPAPER_ZOOM = "custom_wallpaper_zoom"
        const val KEY_WALLPAPER_MATCH_COLORS = "custom_wallpaper_match_colors"

        const val KEY_HEIGHT_SCALE = "keyboard_height_scale"
        const val KEY_HEIGHT_SCALE_LANDSCAPE = "keyboard_height_scale_landscape"
        const val KEY_MARGIN_H = "key_margin_h"
        const val KEY_MARGIN_V = "key_margin_v"
        const val KEY_BOTTOM_CHIN = "bottom_chin_padding"

        fun isMiuiOrHyperOs(): Boolean {
            return try {
                val propClass = Class.forName("android.os.SystemProperties")
                val getMethod = propClass.getMethod("get", String::class.java)
                val miuiVersion = getMethod.invoke(null, "ro.miui.ui.version.name") as? String
                val hyperOsVersion = getMethod.invoke(null, "ro.mi.os.version.name") as? String
                (!miuiVersion.isNullOrBlank()) || (!hyperOsVersion.isNullOrBlank())
            } catch (ignored: Throwable) {
                false
            }
        }

        @Suppress("UNUSED_PARAMETER")
        fun getDefaultBottomChin(context: Context? = null): Float = 0f
        const val KEY_LONG_PRESS_DELAY = "long_press_delay_ms"
        const val KEY_SHOW_KEY_BORDERS = "show_key_borders"
        const val KEY_SHOW_KEY_PREVIEWS = "show_key_previews"
        const val KEY_SHOW_DEDICATED_NUMBER_ROW = "pref_show_dedicated_number_row"
        const val KEY_AUTO_SWITCH_NUMPAD = "auto_switch_numpad"
        const val KEY_SHOW_HOMEROW_ACCENTS = "show_homerow_accents"
        const val KEY_FONT_STYLE = "font_style"
        const val KEY_FONT_SCALE = "font_scale"

        const val KEY_FORM_FACTOR = "keyboard_form_factor"
        const val KEY_FLOATING_OFFSET_X = "floating_offset_x"
        const val KEY_FLOATING_OFFSET_Y = "floating_offset_y"
        const val KEY_FLOATING_WIDTH_PERCENT = "floating_width_percent"
        const val KEY_SPACE_CURSOR_SLIDE = "space_cursor_slide"
        const val KEY_SPACEBAR_SWIPE_MODE = "spacebar_swipe_mode"
        const val KEY_SPACEBAR_HOLD_ACTION = "spacebar_hold_action"
        const val KEY_VOLUME_KEY_CURSOR_MODE = "volume_key_cursor_mode"
        const val KEY_BOTTOM_ROW_KEY_MODE = "bottom_row_key_mode"
        const val KEY_SWIPE_TO_DELETE = "swipe_to_delete"
        const val KEY_SWIPE_DELETE_HIGHLIGHT_IN_APP = "swipe_delete_highlight_in_app"
        const val KEY_KEY_GLOW_RIPPLE = "key_glow_ripple"
        const val KEY_GLIDE_TYPING_ENABLED = "glide_typing_enabled"
        const val KEY_CODE_SHIELD_ENABLED = "code_shield_enabled"
        const val KEY_AVRO_SHOW_ENGLISH_PREVIEW = "avro_show_english_preview"
        const val KEY_AVRO_DYNAMIC_RECOMPOSITION = "avro_dynamic_recomposition"
        const val KEY_AVRO_STRIP_ORDER = "avro_strip_order"
        const val STRIP_ORDER_BENGALI_FIRST = "bengali_first"
        const val STRIP_ORDER_ENGLISH_FIRST = "english_first"
        const val KEY_AVRO_PHONETIC_BACKSPACE_REOPENING = "avro_phonetic_backspace_reopening"
        const val KEY_PURE_AVRO_MODE = "pure_avro_mode"
        const val KEY_SMART_PUNCTUATION_SPACING = "smart_punctuation_spacing"
        const val KEY_AVRO_NUMERALS_BENGALI = "avro_numerals_bengali"
        const val KEY_DOUBLE_SPACE_DARI_ENABLED = "double_space_dari_enabled"
        const val KEY_SPACEBAR_AUTOCOMPLETE_ENABLED = "spacebar_autocomplete_enabled"
        const val KEY_AUTO_LEARN_WORDS_ENABLED = "auto_learn_words_enabled"
        const val KEY_SHOW_LAYOUT_NAME_ON_SPACEBAR = "show_layout_name_on_spacebar"
        const val KEY_SHOW_BILATERAL_AURA = "show_bilateral_aura"
        const val KEY_SHOW_KEY_HINTS = "show_key_hints"
        const val KEY_SWIPE_UP_FLICK = "swipe_up_flick"
        const val KEY_LONG_PRESS_CLIPBOARD_SHORTCUTS = "long_press_clipboard_shortcuts"
        const val KEY_CLIPBOARD_RETENTION_MINUTES = "clipboard_retention_minutes"
        const val KEY_SPATIAL_CALIBRATION = "pref_spatial_calibration_json"

        const val KEY_CANDIDATE_STRIP_ENABLED = "candidate_strip_enabled"
        const val KEY_AUTOCORRECT_ENABLED = "autocorrect_enabled"
        const val KEY_NEXT_WORD_PREDICTION_ENABLED = "next_word_prediction_enabled"

        const val PREFIX_CANDIDATE_STRIP = "override_candidate_strip"
        const val PREFIX_AUTOCORRECT = "override_autocorrect"
        const val PREFIX_NUMBER_ROW = "override_number_row"
        const val PREFIX_NEXT_WORD = "override_next_word"

        const val KEY_SMART_INITIAL_KAR = "smart_initial_kar"
        const val KEY_HASANTA_CONJUNCTS = "hasanta_conjuncts"
        const val KEY_GEMINATE_DOUBLE_TAP = "geminate_double_tap"
        const val KEY_HASANTA_HAPTIC = "hasanta_haptic"

        const val PREFIX_SMART_KAR = "override_smart_kar"
        const val PREFIX_HASANTA_CONJUNCTS = "override_hasanta_conjuncts"
        const val PREFIX_GEMINATE_DOUBLE_TAP = "override_geminate_double_tap"
        const val PREFIX_HASANTA_HAPTIC = "override_hasanta_haptic"
        const val PREFIX_SWIPE_UP_FLICK = "override_swipe_up_flick"

        const val KEY_LPS_DISAMBIGUATION_CHIPS = "lps_disambiguation_chips"
        const val KEY_LPS_SMART_AUTOCORRECT = "lps_smart_autocorrect"
        const val KEY_LPS_CLASSIC_MODE = "lps_classic_mode"
        const val KEY_AVRO_CLASSIC_LAYOUT_ENABLED = "avro_classic_layout_enabled"
        const val KEY_LPS_CLASSIC_LAYOUT_ENABLED = "lps_classic_layout_enabled"
        const val KEY_ACTIVE_CLASSIC_VARIANT = "active_classic_variant"

        const val KEY_PROBHAT_HASANTA_CONJUNCTS = "probhat_hasanta_conjuncts"
        const val KEY_PROBHAT_SMART_INITIAL_KAR = "probhat_smart_initial_kar"
        const val KEY_PROBHAT_GEMINATE_DOUBLE_TAP = "probhat_geminate_double_tap"
        const val KEY_PROBHAT_DEAD_KEY_HAPTIC = "probhat_dead_key_haptic"
        const val KEY_PROBHAT_REPH_HINT = "probhat_reph_hint"

        const val KEY_NATIONAL_JUKTOBORNO_ASSIST = "national_juktoborno_assist"
        const val KEY_NATIONAL_NUMERALS_BENGALI = "national_numerals_bengali"
        const val KEY_GBOARD_ALTERNATE_POPUPS = "gboard_alternate_popups"
        const val KEY_GBOARD_DYNAMIC_PHALA_ROW = "gboard_dynamic_phala_row"
        const val KEY_ENGLISH_AUTO_CAPITALIZE = "english_auto_capitalize"
        const val KEY_ENGLISH_PREDICTIVE_SUGGESTIONS = "english_predictive_suggestions"

        const val KEY_HAPTIC_ENABLED = "haptic_enabled"
        const val KEY_HAPTIC_DURATION_MS = "haptic_duration_ms"
        const val KEY_SOUND_ENABLED = "sound_enabled"
        const val KEY_SOUND_PACK = "sound_pack"
        const val KEY_SOUND_VOLUME = "sound_volume"

        const val KEY_TOOLBAR_TOOLS = "toolbar_tools"
        const val KEY_VAULT_TOOLS = "vault_tools"
        const val KEY_HEATMAP_PERSIST_ENABLED = "pref_heatmap_persist_enabled"
        const val KEY_LENGTH_METER_LIMIT = "pref_length_meter_limit"
        const val KEY_HEATMAP_COUNTS_RAW = "pref_heatmap_counts_raw"
        const val KEY_HEATMAP_RESET_TOKEN = "pref_heatmap_reset_token"
        const val KEY_VOICE_RECOGNITION_MODE = "pref_voice_recognition_mode"
        const val KEY_VOICE_AUTO_PUNCTUATION = "pref_voice_auto_punctuation"
        const val KEY_ALLOW_THEME_TACTILE_OVERRIDES = "pref_allow_theme_tactile_overrides"
        const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"

        const val FONT_SYSTEM = "SYSTEM_DEFAULT"
        const val FONT_SERIF = "SERIF"
        const val FONT_SANS_SERIF = "SANS_SERIF"
        const val FONT_MONOSPACE = "MONOSPACE"
        const val FONT_HIND_SILIGURI = "HIND_SILIGURI"
        const val FONT_BALOO_DA_2 = "BALOO_DA_2"
        const val FONT_NOTO_SERIF_BENGALI = "NOTO_SERIF_BENGALI"
        const val FONT_TIRO_BANGLA = "TIRO_BANGLA"
        const val FONT_JETBRAINS_MONO = "JETBRAINS_MONO"
        const val FONT_SPACE_MONO = "SPACE_MONO"

        const val SOUND_SYSTEM = "SYSTEM"
        const val SOUND_BUBBLE = "BUBBLE"
        const val SOUND_MECHANICAL = "MECHANICAL"
        const val SOUND_TYPEWRITER = "TYPEWRITER"
        const val SOUND_WOODBLOCK = "WOODBLOCK"

        val DEFAULT_TOOL_LIST = listOf(
            ToolbarTool.VOICE,
            ToolbarTool.CLIPBOARD,
            ToolbarTool.NUMPAD,
            ToolbarTool.EMOJI,
            ToolbarTool.TEXT_EDITOR,
            ToolbarTool.THEME,
            ToolbarTool.SETTINGS,
        )

        val DEFAULT_TOOLBAR = DEFAULT_TOOL_LIST.joinToString(",") { it.name }

        val DEFAULT_VAULT_LIST = listOf(
            ToolbarTool.RESIZE,
            ToolbarTool.ONE_HANDED,
            ToolbarTool.FLOATING,
            ToolbarTool.SPLIT,
            ToolbarTool.PHONETIC_MODE,
        )

        val DEFAULT_VAULT = DEFAULT_VAULT_LIST.joinToString(",") { it.name }

        @Volatile
        private var instance: KeyboardPreferences? = null

        fun get(context: Context): KeyboardPreferences {
            return instance ?: synchronized(this) {
                instance ?: KeyboardPreferences(context.applicationContext).also { instance = it }
            }
        }
    }
}
