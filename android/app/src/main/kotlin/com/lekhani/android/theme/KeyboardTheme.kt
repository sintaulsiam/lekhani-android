package com.lekhani.android.theme

import android.content.Context
import android.graphics.Color
import android.os.Build

/**
 * ThemeCategory
 * Categorization taxonomy for Lekhani keyboard themes.
 */
enum class ThemeCategory(val titleBengali: String, val titleEnglish: String) {
    ALL("সব থিম", "All Themes"),
    GLASS_GRADIENT("গ্লাস ও গ্রেডিয়েন্ট", "Glass & Gradient"),
    CLASSIC("ক্লাসিক ও মডার্ন", "Classic & Modern"),
    AESTHETIC("এসথেটিক পেস্টেল", "Aesthetic & Pastel"),
    NEON("নিওন ও সাইবার", "Neon & Cyber"),
    RGB_CHROMA("আরজিবি ডাইনামিক", "RGB & Dynamic"),
    MATERIALS("ম্যাটেরিয়াল ও টেক্সচার", "Materials"),
    BENGALI_HERITAGE("বাংলার ঐতিহ্য", "Bengali Heritage"),
    CONTRAST_NATURE("কনট্রাস্ট ও প্রকৃতি", "Contrast & Nature"),
    CUSTOM("কাস্টম", "Custom");
}

/**
 * ChromaMode
 * Dynamic color-shifting algorithms for 120 FPS animated RGB themes.
 */
enum class ChromaMode(val titleBengali: String, val titleEnglish: String) {
    NONE("কোনটি নয়", "None"),
    RAINBOW_FLOW("রেনবো ফ্লো", "Rainbow Flow"),
    AURORA_BOREALIS("অরোরা বোরিয়ালিস", "Aurora Borealis"),
    SUNSET_HORIZON("সানসেট হরাইজন", "Sunset Horizon"),
    COSMIC_NEBULA("কসমিক নেবুলা", "Cosmic Nebula"),
    MATRIX_PULSE("ম্যাট্রিক্স পালস", "Matrix Pulse"),
    OCEAN_ABYSS("অতল সমুদ্র", "Ocean Abyss"),
    VAPORWAVE_SYNTH("ভেপারওয়েভ ড্রিম", "Vaporwave Dream"),
    SAKURA_GLOW("সাকুরা গ্লো", "Sakura Flow"),
    MAGMA_EMBER("ম্যাগমা এম্বার", "Magma Ember"),
    CELESTIAL_AMETHYST("স্টারলাইট অ্যামিথিস্ট", "Celestial Amethyst"),
    ENCHANTED_JADE("এলভেন জেড", "Enchanted Jade"),
    PRISM_SPECTRUM("প্রিজম স্পেকট্রাম", "Prism Spectrum"),
    ELECTRIC_CYBER("ইলেকট্রিক সাইবার", "Electric Cyber"),
    SOLAR_GOLD("সোলার গোল্ড", "Solar Gold"),
    FROST_NEBULA("ফ্রস্ট নেবুলা", "Frost Nebula"),
    NORDIC_AURORA("নর্ডিক অরোরা", "Nordic Aurora"),
    BIOLUMINESCENCE("বায়োলুমিনেসেন্স", "Bioluminescence"),
    GLITCH_STATIC("গ্লিচ স্ট্যাটিক", "Glitch Static"),
    REACTIVE_RIPPLE("রিঅ্যাক্টিভ রিপল", "Reactive Ripple");
}

/**
 * ChromaStyle
 * Visual layout and border presentation styles for dynamic themes.
 */
enum class ChromaStyle(val titleBengali: String, val titleEnglish: String) {
    FULL_BORDER("সম্পূর্ণ বর্ডার", "Full Border"),
    CLEAN_MINIMAL("ক্লিন মিনিমাল", "Clean Minimal"),
    AMBIENT_BREATHE("অ্যাম্বিয়েন্ট গ্লো", "Ambient Breathe"),
    LABEL_WAVE("লেবেল ওয়েভ", "Label Wave");
}

/**
 * RippleStyle
 * Tap-reactive lighting physics for [ChromaMode.REACTIVE_RIPPLE] themes.
 * All styles execute zero-alloc with smooth weighted RGB blending at 120 FPS.
 */
enum class RippleStyle(val titleBengali: String, val titleEnglish: String) {
    RING("রিং ওয়েভ", "Ring Wave"),
    KEY_FADE("আফটারগ্লো", "Afterglow"),
    BLOOM("সফট ব্লুম", "Soft Bloom"),
    CROSS("ক্রসহেয়ার", "Crosshair"),
    SWEEP("সুইপ ওয়েভ", "Sweep"),
    BORDER_WAVE("বর্ডার ওয়েভ", "Border Wave"),
    BEHIND_KEY_WAVE("আন্ডার-গ্লাস ওয়েভ", "Under-Glass Wave");
}

/**
 * PressEffect
 * Composable zero-alloc press physics & utility feedback layered onto any theme.
 */
enum class PressEffect(val titleBengali: String, val titleEnglish: String, val bit: Int) {
    NONE("সাধারণ", "Standard", 0),
    JELLY_SQUASH("জেলি বাউন্স", "Jelly Squash", 1 shl 0),
    LENGTH_METER("দৈর্ঘ্য মিটার", "Length Meter", 1 shl 1),
    KEY_TRAIL("চক ট্রেইল", "Chalk Trail", 1 shl 2),
    HEATMAP("হিটম্যাপ", "Typing Heatmap", 1 shl 3),
    KEY_TILT("পেপার টিল্ট", "Paper Tilt", 1 shl 4),
    GOLD_SEAM_FLASH("কিন্টসুগি ফ্ল্যাশ", "Gold Seam Flash", 1 shl 5),
    LIQUID_FLUID("তরল গ্লাস", "Liquid Fluid", 1 shl 6),
    GLASS_GLINT("গ্লাস গ্লিন্ট", "Glass Glint", 1 shl 7),
    DEPTH_PARALLAX("ডেপথ প্যারালাক্স", "Depth Parallax", 1 shl 8),
    PRISM_FOIL("প্রিজম ফয়েল", "Prism Foil", 1 shl 9),
    DRIFT_PARTICLES("ভাসমান কণা", "Drift Particles", 1 shl 10),
    SHAKE_JIGGLE("ঝাঁকুনি জিগল", "Shake Jiggle", 1 shl 11),
    FOCUS_LAMP("ফোকাস ল্যাম্প", "Focus Lamp", 1 shl 12),
    RAIN_ON_GLASS("কাচে বৃষ্টি", "Rain on Glass", 1 shl 13),
    FERRO_PULL("ফেরো পুল", "Ferrofluid Pull", 1 shl 14),
    BUBBLE_DIMPLE("বাবল ডিম্পল", "Bubble Dimple", 1 shl 15),
    INK_BLOOM("কালির আঁচড়", "Ink Bleed", 1 shl 16),
    STARFIELD_LINES("নক্ষত্ররেখা", "Starfield Trace", 1 shl 17),
    HOURGLASS_SAND("বালুঘড়ি", "Hourglass Sand", 1 shl 18),
    FLORAL_CORNERS("রিকশা ফুল", "Floral Corners", 1 shl 19),
    WATER_BASIN("অ্যাকোয়ারিয়াম", "Water Basin", 1 shl 20),
    FIRE_GLOW("অগ্নিশিখা", "Fire Ember", 1 shl 21),
    WATER_RIPPLES("জলতরঙ্গ", "Water Ripples", 1 shl 22);

    companion object {
        /** Mutually exclusive press transform bits (none: JELLY_SQUASH and KEY_TILT compose cleanly). */
        const val MOTION_MASK: Int = 0

        /** Effects that wake up [com.lekhani.android.canvas.DeviceTiltTracker]. */
        val SENSOR_MASK: Int =
            LIQUID_FLUID.bit or GLASS_GLINT.bit or DEPTH_PARALLAX.bit or PRISM_FOIL.bit or
                DRIFT_PARTICLES.bit or SHAKE_JIGGLE.bit or RAIN_ON_GLASS.bit or
                FERRO_PULL.bit or HOURGLASS_SAND.bit or WATER_BASIN.bit or FIRE_GLOW.bit or
                WATER_RIPPLES.bit

        /** Toggles an effect on/off while keeping motion transforms mutually exclusive. */
        fun toggleInMask(currentMask: Int, effect: PressEffect): Int {
            if (effect == NONE) return currentMask and MOTION_MASK.inv()
            val isMotion = (effect.bit and MOTION_MASK) != 0
            val alreadyOn = (currentMask and effect.bit) != 0
            return if (isMotion) {
                val base = currentMask and MOTION_MASK.inv()
                if (alreadyOn) base else base or effect.bit
            } else {
                if (alreadyOn) currentMask and effect.bit.inv() else currentMask or effect.bit
            }
        }
    }
}

/**
 * KeySurfaceStyle
 * Physical surface material & shader rendering modes for 120 FPS zero-alloc keycaps.
 */
enum class KeySurfaceStyle(val titleBengali: String, val titleEnglish: String) {
    STANDARD("স্ট্যান্ডার্ড", "Standard"),
    FROSTED_GLASS("ফ্রস্টেড গ্লাস", "Frosted Glass"),
    LIQUID_CRYSTAL("লিকুইড ক্রিস্টাল", "Liquid Crystal"),
    CRAYON_SKETCH("ক্রেয়ন স্কেচ", "Crayon Sketch"),
    MECHANICAL_KEYCAP("মেকানিক্যাল ক্যাপ", "Mechanical PBT"),
    E_INK_PAPER("ই-ইঙ্ক পেপার", "E-Ink Paper"),
    RETRO_PIXEL("রেট্রো পিক্সেল", "Retro Pixel"),
    BRUTALIST("ব্রুটালিস্ট", "Brutalist"),
    CLAYMORPHIC("ক্লেমরফিক", "Claymorphic"),
    TYPEWRITER("টাইপরাইটার", "Typewriter"),
    ART_DECO("আর্ট ডেকো", "Art Deco"),
    DRAGON_SCALE("ড্রাগন স্কেল", "Dragon Scale"),
    DOT_MATRIX("ডট-ম্যাট্রিক্স", "Dot Matrix"),
    BRUSHED_METAL("ব্রাশড মেটাল", "Brushed Metal"),
    LIQUID_CHROME("লিকুইড ক্রোম", "Liquid Chrome"),
    ORIGAMI("অরিগামি", "Origami Paper"),
    SYNTHWAVE_GRID("সিন্থওয়েভ গ্রিড", "Synthwave Grid"),
    AURORA_BLOBS("অরোরা ব্লবস", "Aurora Blobs"),
    TOPO_CONTOUR("টপো কন্ট্যুর", "Topo Contour"),
    ALPONA_NAKSHA("আলপনা নকশা", "Alpona Naksha"),
    CONSTELLATION_DRIFT("নক্ষত্রপুঞ্জ", "Constellation Drift"),
    NEUMORPHIC("নিউমরফিক", "Neumorphic"),
    CERAMIC("সিরামিক", "Ceramic"),
    ACRYLIC_BLOCK("অ্যাক্রিলিক", "Acrylic Block"),
    ANODIZED_CNC("সিএনসি মেটাল", "Anodized CNC"),
    KINTSUGI("কিন্টসুগি", "Kintsugi"),
    TINY_CITY("টাইনি সিটি", "Tiny City"),
    GARDEN_BLOOM("গার্ডেন ব্লুম", "Garden Bloom"),
    CLOCKWORK("ক্লকওয়ার্ক", "Clockwork"),
    JAMDANI_WEAVE("জামদানি বুনন", "Jamdani Weave");
}

/**
 * StripStyle
 * Visual presentation style for the candidate suggestion strip.
 */
enum class StripStyle(val titleBengali: String, val titleEnglish: String) {
    PILL("পিল", "Pill"),
    UNDERLINE("আন্ডারলাইন", "Underline"),
    FLAT("ফ্ল্যাট", "Flat"),
    OUTLINE("আউটলাইন", "Outline"),
}

/**
 * KeyboardTheme
 * Immutable definition of color tokens used by [KeyboardCanvasView],
 * [CandidateStripView], and the keyboard toolbar.
 *
 * All color values are packed 32-bit ARGB ints for zero-allocation rendering.
 */
data class KeyboardTheme(
    val id: String,
    val nameBengali: String,
    val nameEnglish: String,
    val backgroundColor: Int,
    val keyNormalColor: Int,
    val keyShiftColor: Int,
    val keySpaceColor: Int,
    val keyHasantaColor: Int,
    val keyBorderColor: Int,
    val labelColor: Int,
    val labelDimColor: Int,
    val accentColor: Int,
    val rippleColor: Int,
    val glideStrokeColor: Int,
    val glideGlowColor: Int,
    val isDark: Boolean = true,
    val isCustom: Boolean = false,
    val isRgbChroma: Boolean = false,
    val chromaMode: ChromaMode = if (isRgbChroma) ChromaMode.RAINBOW_FLOW else ChromaMode.NONE,
    val chromaStyle: ChromaStyle = ChromaStyle.FULL_BORDER,
    val category: ThemeCategory = ThemeCategory.CLASSIC,
    val surfaceStyle: KeySurfaceStyle = KeySurfaceStyle.STANDARD,
    val author: String = "",
    val description: String = "",
    val tags: List<String> = emptyList(),
    val schemaVersion: Int = ThemeSchema.CURRENT_VERSION,
    val cornerRadiusScale: Float = 1.0f,
    val borderWidthDp: Float = 1.0f,
    val rippleRadiusScale: Float = 1.0f,
    val rippleDurationMs: Int = 460,
    val rippleHueStep: Float = 48f,
    val rippleStyle: RippleStyle = RippleStyle.RING,
    val bgGradStart: Int = 0,
    val bgGradEnd: Int = 0,
    val bgGradAngle: Float = 135f,
    val isFlat: Boolean = false,
    val keyShadowDp: Float = 0f,
    val chromaSpeedScale: Float = 1.0f,
    val glowIntensity: Float = 1.0f,
    val artworkOpacity: Float = 1.0f,
    val glassOpacity: Float = 1.0f,
    val pressEffect: PressEffect = PressEffect.NONE,
    val pressEffectsMask: Int = pressEffect.bit,
    val fontStyle: String = "",
    val pairedThemeId: String = "",
    val soundPack: String = "",
    val hapticDurationMs: Int = -1,
    val extensionsJson: String = "",
    // Optional per-theme wallpaper configuration (lets custom themes carry saved photo configs).
    val wallpaperUri: String = "",
    val wallpaperOpacity: Float = 0.35f,
    val wallpaperDim: Float = 0.25f,
    val wallpaperBlur: Float = 0f,
    val wallpaperZoom: Float = 1.0f,
    // Optional suggestion strip customization (0 / defaults = auto-derived from theme).
    val stripBgColor: Int = 0,
    val stripTextColor: Int = 0,
    val stripAccentColor: Int = 0,
    val stripStyle: StripStyle = StripStyle.PILL,
    val stripShowDividers: Boolean = true,
    val stripShowHairline: Boolean = false,
) {
    /** True when the theme has [effect] active (zero-alloc bitwise check). */
    fun hasPressEffect(effect: PressEffect): Boolean =
        effect != PressEffect.NONE && (pressEffectsMask and effect.bit) != 0

    /** True when the theme defines a static two-stop background gradient. */
    fun hasGradient(): Boolean = bgGradStart != 0 && bgGradEnd != 0

    /** Resolved suggestion strip background color (falls back to gradient start or keyboard background). */
    fun resolvedStripBgColor(): Int =
        if (stripBgColor != 0) stripBgColor
        else if (hasGradient()) bgGradStart else backgroundColor

    /** Resolved suggestion strip text/icon color (auto-protects contrast when unset). */
    fun resolvedStripTextColor(): Int {
        if (stripTextColor != 0) return stripTextColor
        val bg = resolvedStripBgColor()
        return if (ThemeContrastUtils.contrastRatio(labelColor, bg) >= 4.5) {
            labelColor
        } else {
            ThemeContrastUtils.bestForegroundArgb(bg)
        }
    }

    /** Resolved suggestion strip accent color (auto-protects >= 3:1 contrast when unset). */
    fun resolvedStripAccentColor(): Int {
        if (stripAccentColor != 0) return stripAccentColor
        val bg = resolvedStripBgColor()
        return if (ThemeContrastUtils.contrastRatio(accentColor, bg) >= 3.0) {
            accentColor
        } else {
            resolvedStripTextColor()
        }
    }

    fun toJson(): org.json.JSONObject = ThemeSchema.encodeThemeObject(this)

    companion object {
        fun fromJson(json: org.json.JSONObject): KeyboardTheme {
            return ThemeSchema.parseThemeObject(json).theme
        }
    }
}

/**
 * ThemeRegistry
 * Provides built-in theme presets and dynamic Material You theme generation.
 */
object ThemeRegistry {

    // Classic & Modern IDs
    const val ID_FLOW_TEAL = "flow_teal"
    const val ID_OLED_BLACK = "oled_black"
    const val ID_AVRO_BLUE = "avro_blue"
    const val ID_DAYLIGHT_LIGHT = "daylight_light"
    const val ID_MATERIAL_YOU = "material_you"

    // Neon & Cyber IDs
    const val ID_CYBERPUNK_NEON = "cyberpunk_neon"
    const val ID_MATRIX_GREEN = "matrix_green"
    const val ID_TOKYO_MIDNIGHT = "tokyo_midnight"
    const val ID_SOLAR_FLARE = "solar_flare"
    const val ID_SYNTHWAVE_84 = "synthwave_84"
    const val ID_CYBER_INDIGO = "cyber_indigo"
    const val ID_CRIMSON_VOID = "crimson_void"

    // Aesthetic & Pastel IDs
    const val ID_SAKURA_BLOSSOM = "sakura_blossom"
    const val ID_LAVENDER_HAZE = "lavender_haze"
    const val ID_MATCHA_MINT = "matcha_mint"
    const val ID_PEACH_SORBET = "peach_sorbet"
    const val ID_NORDIC_FROST = "nordic_frost"
    const val ID_MOCHA_LATTE = "mocha_latte"
    const val ID_DUSK_ROSE = "dusk_rose"
    const val ID_MIDNIGHT_BOTANICAL = "midnight_botanical"
    const val ID_CHAMPAGNE_LUXURY = "champagne_luxury"
    const val ID_OBSIDIAN_MARBLE = "obsidian_marble"
    const val ID_ICE_CRYSTAL = "ice_crystal"

    // RGB & Dynamic Chroma IDs
    const val ID_RGB_CHROMA_FLOW = "rgb_chroma_flow"
    const val ID_AURORA_BOREALIS = "aurora_borealis"
    const val ID_SUNSET_HORIZON = "sunset_horizon"
    const val ID_COSMIC_NEBULA = "cosmic_nebula"
    const val ID_MATRIX_PULSE = "matrix_pulse"
    const val ID_OCEAN_ABYSS = "ocean_abyss"
    const val ID_VAPORWAVE_DREAM = "vaporwave_dream"
    const val ID_SAKURA_GLOW = "sakura_glow"
    const val ID_MAGMA_EMBER = "magma_ember"
    const val ID_CELESTIAL_AMETHYST = "celestial_amethyst"
    const val ID_ENCHANTED_JADE = "enchanted_jade"
    const val ID_MIDNIGHT_PRISM = "midnight_prism"
    const val ID_ELECTRIC_CYBER = "electric_cyber"
    const val ID_FROST_NEBULA = "frost_nebula"
    const val ID_SOLAR_ECLIPSE = "solar_eclipse"
    const val ID_NORDIC_LIGHTS = "nordic_lights"
    const val ID_BIOLUMINESCENCE = "bioluminescence"
    const val ID_GLITCH_STATIC = "glitch_static"
    const val ID_STEALTH_RGB = "stealth_rgb"
    const val ID_PEARL_RGB = "pearl_rgb"
    const val ID_AMBER_PHOSPHOR = "amber_phosphor"
    const val ID_SUMI_VERMILION = "sumi_vermilion"
    const val ID_EMERALD_SONAR = "emerald_sonar"

    // Signature Editorial, Hardware & Craft IDs
    const val ID_RANGEFINDER = "rangefinder"
    const val ID_BRAUN_STUDIO = "braun_studio"
    const val ID_BLUEPRINT_DRAFT = "blueprint_draft"
    const val ID_TERRACOTTA = "terracotta"
    const val ID_JAMDANI_MUSLIN = "jamdani_muslin"

    // 3D Sculpted & Clean Minimalist IDs
    const val ID_NEUMORPHIC_LIGHT = "neumorphic_light"
    const val ID_NEUMORPHIC_DARK = "neumorphic_dark"
    const val ID_CERAMIC_IVORY = "ceramic_ivory"
    const val ID_SMOKED_ACRYLIC = "smoked_acrylic"
    const val ID_ANODIZED_SILVER = "anodized_silver"
    const val ID_WALNUT_BRASS = "walnut_brass"
    const val ID_ESPRESSO = "espresso"
    const val ID_MATCHA_SLATE = "matcha_slate"
    const val ID_NORDIC_LINEN = "nordic_linen"
    const val ID_TWILIGHT_INDIGO = "twilight_indigo"

    // High Contrast & Nature IDs
    const val ID_HIGH_CONTRAST = "high_contrast"
    const val ID_FOREST_EMERALD = "forest_emerald"

    // Surface Materials & Texture IDs
    const val ID_FROSTED_GLASS = "frosted_glass"
    const val ID_LIQUID_CRYSTAL = "liquid_crystal"
    const val ID_CRAYON_SKETCH = "crayon_sketch"
    const val ID_MECHANICAL_PBT = "mechanical_pbt"
    const val ID_E_INK_PAPER = "e_ink_paper"
    const val ID_RETRO_PIXEL = "retro_pixel"
    const val ID_BRUTALIST = "brutalist"
    const val ID_BRUTALIST_HARSH = "brutalist_harsh"
    const val ID_CLAY_PUFF = "clay_puff"
    const val ID_GUMDROP = "gumdrop"
    const val ID_TYPEWRITER = "typewriter"
    const val ID_ART_DECO = "art_deco"
    const val ID_OLYMPUS = "olympus"
    const val ID_PHARAOH = "pharaoh"
    const val ID_MIDNIGHT_RUNE = "midnight_rune"
    const val ID_FIRE_DRAGON = "fire_dragon"
    const val ID_PEARL_DRAGON = "pearl_dragon"
    const val ID_BLACK_DRAGON = "black_dragon"
    const val ID_NOTHING_DOT = "nothing_dot"
    const val ID_BRUSHED_TITANIUM = "brushed_titanium"
    const val ID_LIQUID_CHROME = "liquid_chrome"
    const val ID_ORIGAMI_PAPER = "origami_paper"
    const val ID_SYNTHWAVE_GRID = "synthwave_grid"
    const val ID_AURORA_BLOBS = "aurora_blobs"
    const val ID_TOPO_CONTOUR = "topo_contour"
    const val ID_ALPONA_NAKSHA = "alpona_naksha"
    const val ID_CONSTELLATION_DRIFT = "constellation_drift"

    // Glass & Gradient IDs (Light & Dark translucent keycaps over static gradients)
    const val ID_CRYSTAL_DAYBREAK = "crystal_daybreak"
    const val ID_ROSE_QUARTZ_MIST = "rose_quartz_mist"
    const val ID_MORNING_DEWDROP = "morning_dewdrop"
    const val ID_SUNLIT_HALO = "sunlit_halo"
    const val ID_AURORA_GLASS = "aurora_glass"
    const val ID_CYBER_SYNTHWAVE_GLASS = "cyber_synthwave_glass"
    const val ID_SUNSET_PRISM = "sunset_prism"
    const val ID_NEBULA_CORE = "nebula_core"

    // Label Wave & Border Wave IDs
    const val ID_RGB_LABEL_WAVE = "rgb_label_wave"
    const val ID_RGB_WAVE_AMOLED = "rgb_wave_amoled"
    const val ID_BORDER_WAVE_LIGHT = "border_wave_light"
    const val ID_BORDER_WAVE_AMOLED = "border_wave_amoled"
    const val ID_TAP_WAVE_DARK = "tap_wave_dark"
    const val ID_TAP_WAVE_LIGHT = "tap_wave_light"
    const val ID_TAP_WAVE_AURORA = "tap_wave_aurora"

    // Motion-Reactive Showcase Theme IDs
    const val ID_TIDE_GLASS = "tide_glass"
    const val ID_AMBER_VIAL = "amber_vial"
    const val ID_HOLO_OBSIDIAN = "holo_obsidian"
    const val ID_SUNLIT_PRISM = "sunlit_prism"
    const val ID_SAKURA_SNOWGLOBE = "sakura_snowglobe"
    const val ID_EMBER_FORGE = "ember_forge"
    const val ID_CLEAR_GLASS = "clear_glass"
    const val ID_SMOKED_GLASS = "smoked_glass"
    const val ID_WATER_GLASS = "water_glass"
    const val ID_SHAKE_JELLY = "shake_jelly"
    const val ID_NIGHT_LAMP = "night_lamp"
    const val ID_RAINY_WINDOW = "rainy_window"
    const val ID_WATER_BASIN = "water_basin"

    // Balanced Light & Solid Classics
    const val ID_PURE_CHALK = "pure_chalk"
    const val ID_CUPERTINO_SLATE = "cupertino_slate"
    const val ID_ASTRAL_MIRAGE = "astral_mirage"
    const val ID_BLUE_HYDRANGEA = "blue_hydrangea"
    const val ID_COBALT_DEPTH = "cobalt_depth"
    const val ID_OCEANIC_TEAL = "oceanic_teal"

    // Signature Interactive Presets (v1 Spec Trio)
    const val ID_JELLY_KEYS = "jelly_keys"
    const val ID_RIPPLE_POND = "ripple_pond"
    const val ID_LENGTH_METER = "length_meter"

    // Lightweight Creative & Utility Pack
    const val ID_CHALK_TRAIL = "chalk_trail"
    const val ID_TYPING_HEATMAP = "typing_heatmap"
    const val ID_KINTSUGI = "kintsugi"
    const val ID_TINY_CITY = "tiny_city"
    const val ID_WIND_DOWN = "wind_down"

    // Optional Showcase Pack
    const val ID_GROW_GARDEN = "grow_a_garden"
    const val ID_CLOCKWORK = "clockwork"
    const val ID_DEEP_SEA = "deep_sea"

    // Dark Variants of Signature Light Themes
    const val ID_JELLY_KEYS_DARK = "jelly_keys_dark"
    const val ID_LENGTH_METER_DARK = "length_meter_dark"
    const val ID_TYPING_HEATMAP_DARK = "typing_heatmap_dark"
    const val ID_GROW_GARDEN_NIGHT = "grow_a_garden_night"

    // Bengali Heritage, Tactile Physics, Typing-Reactive & Ultra-Minimal Collection
    const val ID_RICKSHAW_ART = "rickshaw_art"
    const val ID_MONSOON_SHRABAN = "monsoon_shraban"
    const val ID_KANTANAGAR_CLAY = "kantanagar_clay"
    const val ID_JAMDANI_INDIGO_WEAVE = "jamdani_indigo_weave"
    const val ID_FERROFLUID = "ferrofluid"
    const val ID_HOURGLASS_DUST = "hourglass_dust"
    const val ID_BUBBLE_POP = "bubble_pop"
    const val ID_PENDULUM_LAMP = "pendulum_lamp"
    const val ID_INK_BLEED = "ink_bleed"
    const val ID_RHYTHM_GLOW = "rhythm_glow"
    const val ID_STARFIELD_TRACE = "starfield_trace"
    const val ID_E_INK_SUNLIGHT = "e_ink_sunlight"
    const val ID_AMOLED_EMBER = "amoled_ember"

    // Legacy Aliases
    const val ID_SAKURA_DUSK = ID_SAKURA_BLOSSOM
    const val ID_SUNSET_AMBER = ID_SUNSET_HORIZON

    // ── 1. Classic & Modern ───────────────────────────────────────────────────

    val THEME_FLOW_TEAL = KeyboardTheme(
        id = ID_FLOW_TEAL,
        nameBengali = "প্রবাহ টিল",
        nameEnglish = "Flow Teal",
        backgroundColor = 0xFF0A1114.toInt(),
        keyNormalColor = 0xFF132026.toInt(),
        keyShiftColor = 0xFF0E181D.toInt(),
        keySpaceColor = 0xFF17272E.toInt(),
        keyHasantaColor = 0xFF003D4D.toInt(),
        keyBorderColor = 0x662C4B54.toInt(),
        labelColor = 0xFFECF2F4.toInt(),
        labelDimColor = 0xFF8CA7B0.toInt(),
        accentColor = 0xFF00D4A0.toInt(),
        rippleColor = 0x4000D4A0.toInt(),
        glideStrokeColor = 0xFF00E5B8.toInt(),
        glideGlowColor = 0x4000D4A0.toInt(),
        isDark = true,
        category = ThemeCategory.CLASSIC,
    )

    val THEME_OLED_BLACK = KeyboardTheme(
        id = ID_OLED_BLACK,
        nameBengali = "ওলেড ব্ল্যাক",
        nameEnglish = "OLED Pure Black",
        backgroundColor = 0xFF000000.toInt(),
        keyNormalColor = 0xFF141416.toInt(),
        keyShiftColor = 0xFF0A0A0C.toInt(),
        keySpaceColor = 0xFF1A1A1E.toInt(),
        keyHasantaColor = 0xFF152C22.toInt(),
        keyBorderColor = 0x2EFFFFFF.toInt(),
        labelColor = 0xFFFFFFFF.toInt(),
        labelDimColor = 0xFF98989F.toInt(),
        accentColor = 0xFF00E676.toInt(),
        rippleColor = 0x3300E676.toInt(),
        glideStrokeColor = 0xFF00E676.toInt(),
        glideGlowColor = 0x4000E676.toInt(),
        isDark = true,
        category = ThemeCategory.CLASSIC,
        stripShowHairline = true,
    )

    val THEME_AVRO_BLUE = KeyboardTheme(
        id = ID_AVRO_BLUE,
        nameBengali = "ক্লাসিক ব্লু",
        nameEnglish = "Classic Blue",
        backgroundColor = 0xFF090E1A.toInt(),
        keyNormalColor = 0xFF121C33.toInt(),
        keyShiftColor = 0xFF0C1426.toInt(),
        keySpaceColor = 0xFF182542.toInt(),
        keyHasantaColor = 0xFF1A365D.toInt(),
        keyBorderColor = 0x662A4473.toInt(),
        labelColor = 0xFFF0F4F8.toInt(),
        labelDimColor = 0xFF8FA5C7.toInt(),
        accentColor = 0xFF3B82F6.toInt(),
        rippleColor = 0x403B82F6.toInt(),
        glideStrokeColor = 0xFF60A5FA.toInt(),
        glideGlowColor = 0x403B82F6.toInt(),
        isDark = true,
        category = ThemeCategory.CLASSIC,
    )

    val THEME_DAYLIGHT_LIGHT = KeyboardTheme(
        id = ID_DAYLIGHT_LIGHT,
        nameBengali = "ডেলাইট পেপার",
        nameEnglish = "Daylight Paper",
        backgroundColor = 0xFFF2F4F7.toInt(),
        keyNormalColor = 0xFFFFFFFF.toInt(),
        keyShiftColor = 0xFFE2E7EE.toInt(),
        keySpaceColor = 0xFFFFFFFF.toInt(),
        keyHasantaColor = 0xFFB2DFDB.toInt(),
        keyBorderColor = 0x80CBD5E1.toInt(),
        labelColor = 0xFF1A202C.toInt(),
        labelDimColor = 0xFF526071.toInt(),
        accentColor = 0xFF006B4F.toInt(),
        rippleColor = 0x33006B4F.toInt(),
        glideStrokeColor = 0xFF00897B.toInt(),
        glideGlowColor = 0x3300897B.toInt(),
        isDark = false,
        category = ThemeCategory.CLASSIC,
    )

    // ── 2. Neon & Cyber ───────────────────────────────────────────────────────

    val THEME_CYBERPUNK_NEON = KeyboardTheme(
        id = ID_CYBERPUNK_NEON,
        nameBengali = "সাইবারপাংক নিওন",
        nameEnglish = "Cyberpunk Neon",
        backgroundColor = 0xFF08060F.toInt(),
        keyNormalColor = 0xFF140E24.toInt(),
        keyShiftColor = 0xFF1D0F38.toInt(),
        keySpaceColor = 0xFF1C1333.toInt(),
        keyHasantaColor = 0xFF3D0845.toInt(),
        keyBorderColor = 0x6600E5FF.toInt(),
        labelColor = 0xFFF8FAFC.toInt(),
        labelDimColor = 0xFF7CE7F5.toInt(),
        accentColor = 0xFFFF007F.toInt(),
        rippleColor = 0x50FF007F.toInt(),
        glideStrokeColor = 0xFF00F0FF.toInt(),
        glideGlowColor = 0x6000F0FF.toInt(),
        isDark = true,
        category = ThemeCategory.NEON,
    )

    val THEME_MATRIX_GREEN = KeyboardTheme(
        id = ID_MATRIX_GREEN,
        nameBengali = "ম্যাট্রিক্স টার্মিনাল",
        nameEnglish = "Matrix Terminal",
        backgroundColor = 0xFF040A06.toInt(),
        keyNormalColor = 0xFF0A1C10.toInt(),
        keyShiftColor = 0xFF07140B.toInt(),
        keySpaceColor = 0xFF0E2415.toInt(),
        keyHasantaColor = 0xFF11381E.toInt(),
        keyBorderColor = 0x5500FF66.toInt(),
        labelColor = 0xFF4ADE80.toInt(),
        labelDimColor = 0xFF22C55E.toInt(),
        accentColor = 0xFF00FF66.toInt(),
        rippleColor = 0x4000FF66.toInt(),
        glideStrokeColor = 0xFF00FF66.toInt(),
        glideGlowColor = 0x5000FF66.toInt(),
        isDark = true,
        category = ThemeCategory.NEON,
    )

    val THEME_TOKYO_MIDNIGHT = KeyboardTheme(
        id = ID_TOKYO_MIDNIGHT,
        nameBengali = "টোকিও মিডনাইট",
        nameEnglish = "Tokyo Midnight",
        backgroundColor = 0xFF0D0B18.toInt(),
        keyNormalColor = 0xFF19152E.toInt(),
        keyShiftColor = 0xFF130F24.toInt(),
        keySpaceColor = 0xFF221C3E.toInt(),
        keyHasantaColor = 0xFF3B1E63.toInt(),
        keyBorderColor = 0x66A855F7.toInt(),
        labelColor = 0xFFF3ECFF.toInt(),
        labelDimColor = 0xFFC4B5FD.toInt(),
        accentColor = 0xFFB026FF.toInt(),
        rippleColor = 0x40B026FF.toInt(),
        glideStrokeColor = 0xFF00D2FF.toInt(),
        glideGlowColor = 0x5000D2FF.toInt(),
        isDark = true,
        category = ThemeCategory.NEON,
    )

    val THEME_SOLAR_FLARE = KeyboardTheme(
        id = ID_SOLAR_FLARE,
        nameBengali = "সোলার ফ্লেয়ার",
        nameEnglish = "Solar Flare",
        backgroundColor = 0xFF120804.toInt(),
        keyNormalColor = 0xFF24130A.toInt(),
        keyShiftColor = 0xFF1A0C06.toInt(),
        keySpaceColor = 0xFF2E180C.toInt(),
        keyHasantaColor = 0xFF4D220A.toInt(),
        keyBorderColor = 0x66FF6D00.toInt(),
        labelColor = 0xFFFFF3E0.toInt(),
        labelDimColor = 0xFFFDBA74.toInt(),
        accentColor = 0xFFFF3D00.toInt(),
        rippleColor = 0x40FF6D00.toInt(),
        glideStrokeColor = 0xFFFF9100.toInt(),
        glideGlowColor = 0x50FF6D00.toInt(),
        isDark = true,
        category = ThemeCategory.NEON,
    )

    val THEME_SYNTHWAVE_84 = KeyboardTheme(
        id = ID_SYNTHWAVE_84,
        nameBengali = "সিন্থওয়েভ ৮৪",
        nameEnglish = "Synthwave '84",
        backgroundColor = 0xFF140D26.toInt(),
        keyNormalColor = 0xFF24143D.toInt(),
        keyShiftColor = 0xFF1B0E2E.toInt(),
        keySpaceColor = 0xFF2E1A4E.toInt(),
        keyHasantaColor = 0xFF4F1A5E.toInt(),
        keyBorderColor = 0x66FF2A85.toInt(),
        labelColor = 0xFFFEEBFA.toInt(),
        labelDimColor = 0xFFF9A8D4.toInt(),
        accentColor = 0xFFFF007F.toInt(),
        rippleColor = 0x40FF007F.toInt(),
        glideStrokeColor = 0xFF00E5FF.toInt(),
        glideGlowColor = 0x5000E5FF.toInt(),
        isDark = true,
        category = ThemeCategory.NEON,
    )

    val THEME_CYBER_INDIGO = KeyboardTheme(
        id = ID_CYBER_INDIGO,
        nameBengali = "ডিপ ভায়োলেট",
        nameEnglish = "Deep Violet",
        backgroundColor = 0xFF0C081A.toInt(),
        keyNormalColor = 0xFF1A1333.toInt(),
        keyShiftColor = 0xFF120D24.toInt(),
        keySpaceColor = 0xFF251B47.toInt(),
        keyHasantaColor = 0xFF3B1D66.toInt(),
        keyBorderColor = 0x667C5AA8.toInt(),
        labelColor = 0xFFF5EEFF.toInt(),
        labelDimColor = 0xFFA996C8.toInt(),
        accentColor = 0xFFB388FF.toInt(),
        rippleColor = 0x40B388FF.toInt(),
        glideStrokeColor = 0xFF7C4DFF.toInt(),
        glideGlowColor = 0x407C4DFF.toInt(),
        isDark = true,
        category = ThemeCategory.NEON,
    )

    val THEME_CRIMSON_VOID = KeyboardTheme(
        id = ID_CRIMSON_VOID,
        nameBengali = "ক্রিমসন ভয়েড",
        nameEnglish = "Crimson Void",
        backgroundColor = 0xFF080204.toInt(),
        keyNormalColor = 0xFF180509.toInt(),
        keyShiftColor = 0xFF100306.toInt(),
        keySpaceColor = 0xFF22070D.toInt(),
        keyHasantaColor = 0xFF420914.toInt(),
        keyBorderColor = 0x66FF1744.toInt(),
        labelColor = 0xFFFFF0F2.toInt(),
        labelDimColor = 0xFFFCA5A5.toInt(),
        accentColor = 0xFFFF1744.toInt(),
        rippleColor = 0x40FF1744.toInt(),
        glideStrokeColor = 0xFFFF5252.toInt(),
        glideGlowColor = 0x50FF1744.toInt(),
        isDark = true,
        category = ThemeCategory.NEON,
    )

    // ── 3. Aesthetic & Pastel ─────────────────────────────────────────────────

    val THEME_SAKURA_BLOSSOM = KeyboardTheme(
        id = ID_SAKURA_BLOSSOM,
        nameBengali = "সাকুরা ব্লসম",
        nameEnglish = "Sakura Blossom",
        backgroundColor = 0xFF2A1F26.toInt(),
        keyNormalColor = 0xFF3D2C37.toInt(),
        keyShiftColor = 0xFF30232B.toInt(),
        keySpaceColor = 0xFF473441.toInt(),
        keyHasantaColor = 0xFF5C2D44.toInt(),
        keyBorderColor = 0x668C627A.toInt(),
        labelColor = 0xFFFFF0F5.toInt(),
        labelDimColor = 0xFFE5B8C9.toInt(),
        accentColor = 0xFFFF80AB.toInt(),
        rippleColor = 0x40FF80AB.toInt(),
        glideStrokeColor = 0xFFFF4081.toInt(),
        glideGlowColor = 0x40FF80AB.toInt(),
        isDark = true,
        category = ThemeCategory.AESTHETIC,
    )

    val THEME_LAVENDER_HAZE = KeyboardTheme(
        id = ID_LAVENDER_HAZE,
        nameBengali = "ল্যাভেন্ডার হেজ",
        nameEnglish = "Lavender Haze",
        backgroundColor = 0xFF1C1929.toInt(),
        keyNormalColor = 0xFF2C273D.toInt(),
        keyShiftColor = 0xFF221E30.toInt(),
        keySpaceColor = 0xFF352F4A.toInt(),
        keyHasantaColor = 0xFF4A3E6E.toInt(),
        keyBorderColor = 0x666E5E99.toInt(),
        labelColor = 0xFFF3F0FF.toInt(),
        labelDimColor = 0xFFC4B5DF.toInt(),
        accentColor = 0xFFB388FF.toInt(),
        rippleColor = 0x40B388FF.toInt(),
        glideStrokeColor = 0xFF9575CD.toInt(),
        glideGlowColor = 0x40B388FF.toInt(),
        isDark = true,
        category = ThemeCategory.AESTHETIC,
    )

    val THEME_MATCHA_MINT = KeyboardTheme(
        id = ID_MATCHA_MINT,
        nameBengali = "মাচা মিন্ট",
        nameEnglish = "Matcha Mint",
        backgroundColor = 0xFF15221B.toInt(),
        keyNormalColor = 0xFF21352A.toInt(),
        keyShiftColor = 0xFF1A2B22.toInt(),
        keySpaceColor = 0xFF2A4234.toInt(),
        keyHasantaColor = 0xFF355C46.toInt(),
        keyBorderColor = 0x664A705A.toInt(),
        labelColor = 0xFFEDF7F0.toInt(),
        labelDimColor = 0xFF9BC4A0.toInt(),
        accentColor = 0xFF66BB6A.toInt(),
        rippleColor = 0x4066BB6A.toInt(),
        glideStrokeColor = 0xFF81C784.toInt(),
        glideGlowColor = 0x4066BB6A.toInt(),
        isDark = true,
        category = ThemeCategory.AESTHETIC,
    )

    val THEME_PEACH_SORBET = KeyboardTheme(
        id = ID_PEACH_SORBET,
        nameBengali = "পিচ সর্বেত",
        nameEnglish = "Peach Sorbet",
        backgroundColor = 0xFF291B19.toInt(),
        keyNormalColor = 0xFF3D2A26.toInt(),
        keyShiftColor = 0xFF31201D.toInt(),
        keySpaceColor = 0xFF47322E.toInt(),
        keyHasantaColor = 0xFF61372E.toInt(),
        keyBorderColor = 0x6682564D.toInt(),
        labelColor = 0xFFFFF3F0.toInt(),
        labelDimColor = 0xFFE8BCAE.toInt(),
        accentColor = 0xFFFF8A65.toInt(),
        rippleColor = 0x40FF8A65.toInt(),
        glideStrokeColor = 0xFFFF7043.toInt(),
        glideGlowColor = 0x40FF8A65.toInt(),
        isDark = true,
        category = ThemeCategory.AESTHETIC,
    )

    val THEME_NORDIC_FROST = KeyboardTheme(
        id = ID_NORDIC_FROST,
        nameBengali = "নর্ডিক ফ্রস্ট",
        nameEnglish = "Nordic Frost",
        backgroundColor = 0xFF111A22.toInt(),
        keyNormalColor = 0xFF1C2935.toInt(),
        keyShiftColor = 0xFF15202B.toInt(),
        keySpaceColor = 0xFF223342.toInt(),
        keyHasantaColor = 0xFF164E63.toInt(),
        keyBorderColor = 0x663B546B.toInt(),
        labelColor = 0xFFF1F5F9.toInt(),
        labelDimColor = 0xFF9BB0C1.toInt(),
        accentColor = 0xFF7DD3FC.toInt(),
        rippleColor = 0x407DD3FC.toInt(),
        glideStrokeColor = 0xFF38BDF8.toInt(),
        glideGlowColor = 0x407DD3FC.toInt(),
        isDark = true,
        category = ThemeCategory.AESTHETIC,
    )

    val THEME_MOCHA_LATTE = KeyboardTheme(
        id = ID_MOCHA_LATTE,
        nameBengali = "মোকা লাতে",
        nameEnglish = "Mocha Latte",
        backgroundColor = 0xFFF3ECE4.toInt(),
        keyNormalColor = 0xFFFFFFFF.toInt(),
        keyShiftColor = 0xFFE4D8CE.toInt(),
        keySpaceColor = 0xFFFAF6F2.toInt(),
        keyHasantaColor = 0xFFD7CCC8.toInt(),
        keyBorderColor = 0x73C7B2A0.toInt(),
        labelColor = 0xFF2D241E.toInt(),
        labelDimColor = 0xFF795548.toInt(),
        accentColor = 0xFF5C3D31.toInt(),
        rippleColor = 0x335C3D31.toInt(),
        glideStrokeColor = 0xFF8D6E63.toInt(),
        glideGlowColor = 0x335C3D31.toInt(),
        isDark = false,
        category = ThemeCategory.AESTHETIC,
    )

    val THEME_DUSK_ROSE = KeyboardTheme(
        id = ID_DUSK_ROSE,
        nameBengali = "ডাস্ক রোজ",
        nameEnglish = "Dusk Rose",
        backgroundColor = 0xFF231820.toInt(),
        keyNormalColor = 0xFF352631.toInt(),
        keyShiftColor = 0xFF291D26.toInt(),
        keySpaceColor = 0xFF402E3B.toInt(),
        keyHasantaColor = 0xFF54344B.toInt(),
        keyBorderColor = 0x667A556E.toInt(),
        labelColor = 0xFFFAF0E6.toInt(),
        labelDimColor = 0xFFCFA8BE.toInt(),
        accentColor = 0xFFE07A5F.toInt(),
        rippleColor = 0x40E07A5F.toInt(),
        glideStrokeColor = 0xFFE07A5F.toInt(),
        glideGlowColor = 0x33E07A5F.toInt(),
        isDark = true,
        category = ThemeCategory.AESTHETIC,
    )

    val THEME_MIDNIGHT_BOTANICAL = KeyboardTheme(
        id = ID_MIDNIGHT_BOTANICAL,
        nameBengali = "বোটানিক্যাল নাইট",
        nameEnglish = "Midnight Botanical",
        backgroundColor = 0xFF111A16.toInt(),
        keyNormalColor = 0xFF1C2B24.toInt(),
        keyShiftColor = 0xFF15221C.toInt(),
        keySpaceColor = 0xFF24372E.toInt(),
        keyHasantaColor = 0xFF2D4B3D.toInt(),
        keyBorderColor = 0x66446B58.toInt(),
        labelColor = 0xFFF4F6F0.toInt(),
        labelDimColor = 0xFFA3B899.toInt(),
        accentColor = 0xFFE07A5F.toInt(),
        rippleColor = 0x40E07A5F.toInt(),
        glideStrokeColor = 0xFFE07A5F.toInt(),
        glideGlowColor = 0x40E07A5F.toInt(),
        isDark = true,
        category = ThemeCategory.AESTHETIC,
    )

    val THEME_CHAMPAGNE_LUXURY = KeyboardTheme(
        id = ID_CHAMPAGNE_LUXURY,
        nameBengali = "শ্যাম্পেন লাক্সারি",
        nameEnglish = "Champagne Luxury",
        backgroundColor = 0xFF16110E.toInt(),
        keyNormalColor = 0xFF231B16.toInt(),
        keyShiftColor = 0xFF1C1511.toInt(),
        keySpaceColor = 0xFF2C221C.toInt(),
        keyHasantaColor = 0xFF423120.toInt(),
        keyBorderColor = 0x73E8C590.toInt(),
        labelColor = 0xFFFAF3E8.toInt(),
        labelDimColor = 0xFFBFA888.toInt(),
        accentColor = 0xFFE8C590.toInt(),
        rippleColor = 0x40E8C590.toInt(),
        glideStrokeColor = 0xFFE8C590.toInt(),
        glideGlowColor = 0x50E8C590.toInt(),
        isDark = true,
        category = ThemeCategory.AESTHETIC,
    )

    val THEME_OBSIDIAN_MARBLE = KeyboardTheme(
        id = ID_OBSIDIAN_MARBLE,
        nameBengali = "অবসিডিয়ান মার্বেল",
        nameEnglish = "Obsidian Marble",
        backgroundColor = 0xFF0C0D10.toInt(),
        keyNormalColor = 0xFF181A1F.toInt(),
        keyShiftColor = 0xFF111317.toInt(),
        keySpaceColor = 0xFF20232A.toInt(),
        keyHasantaColor = 0xFF2A313D.toInt(),
        keyBorderColor = 0x5594A3B8.toInt(),
        labelColor = 0xFFF1F5F9.toInt(),
        labelDimColor = 0xFF94A3B8.toInt(),
        accentColor = 0xFFE2E8F0.toInt(),
        rippleColor = 0x33E2E8F0.toInt(),
        glideStrokeColor = 0xFFE2E8F0.toInt(),
        glideGlowColor = 0x33CBD5E1.toInt(),
        isDark = true,
        category = ThemeCategory.AESTHETIC,
    )

    val THEME_ICE_CRYSTAL = KeyboardTheme(
        id = ID_ICE_CRYSTAL,
        nameBengali = "আইস ক্রিস্টাল",
        nameEnglish = "Ice Crystal",
        backgroundColor = 0xFFE8F1F5.toInt(),
        keyNormalColor = 0xFFFFFFFF.toInt(),
        keyShiftColor = 0xFFDCE7ED.toInt(),
        keySpaceColor = 0xFFFFFFFF.toInt(),
        keyHasantaColor = 0xFFC5E1ED.toInt(),
        keyBorderColor = 0x73A3C2D1.toInt(),
        labelColor = 0xFF1E3A5F.toInt(),
        labelDimColor = 0xFF5C7E9D.toInt(),
        accentColor = 0xFF0077B6.toInt(),
        rippleColor = 0x330077B6.toInt(),
        glideStrokeColor = 0xFF0096C7.toInt(),
        glideGlowColor = 0x330096C7.toInt(),
        isDark = false,
        category = ThemeCategory.AESTHETIC,
    )

    // ── 4. RGB Chroma & Dynamic ───────────────────────────────────────────────

    val THEME_RGB_CHROMA_FLOW = KeyboardTheme(
        id = ID_RGB_CHROMA_FLOW,
        nameBengali = "আরজিবি ক্রোমা ফ্লো",
        nameEnglish = "RGB Chroma Flow",
        backgroundColor = 0xFF08080C.toInt(),
        keyNormalColor = 0xFF121218.toInt(),
        keyShiftColor = 0xFF0D0D12.toInt(),
        keySpaceColor = 0xFF171720.toInt(),
        keyHasantaColor = 0xFF1C1A2E.toInt(),
        keyBorderColor = 0xFF00E5FF.toInt(),
        labelColor = 0xFFFFFFFF.toInt(),
        labelDimColor = 0xFFB0BEC5.toInt(),
        accentColor = 0xFF00E5B8.toInt(),
        rippleColor = 0x5000E5B8.toInt(),
        glideStrokeColor = 0xFFFF007F.toInt(),
        glideGlowColor = 0x6000E5FF.toInt(),
        isDark = true,
        isRgbChroma = true,
        chromaMode = ChromaMode.RAINBOW_FLOW,
        category = ThemeCategory.RGB_CHROMA,
    )

    val THEME_AURORA_BOREALIS = KeyboardTheme(
        id = ID_AURORA_BOREALIS,
        nameBengali = "অরোরা বোরিয়ালিস",
        nameEnglish = "Aurora Borealis",
        backgroundColor = 0xFF07121E.toInt(),
        keyNormalColor = 0xFF0E2235.toInt(),
        keyShiftColor = 0xFF0A1A29.toInt(),
        keySpaceColor = 0xFF142E46.toInt(),
        keyHasantaColor = 0xFF144D50.toInt(),
        keyBorderColor = 0xFF00E5A3.toInt(),
        labelColor = 0xFFF0FDF4.toInt(),
        labelDimColor = 0xFF5EEAD4.toInt(),
        accentColor = 0xFF2DD4BF.toInt(),
        rippleColor = 0x402DD4BF.toInt(),
        glideStrokeColor = 0xFF38BDF8.toInt(),
        glideGlowColor = 0x502DD4BF.toInt(),
        isDark = true,
        isRgbChroma = true,
        chromaMode = ChromaMode.AURORA_BOREALIS,
        chromaStyle = ChromaStyle.AMBIENT_BREATHE,
        category = ThemeCategory.RGB_CHROMA,
    )

    val THEME_SUNSET_HORIZON = KeyboardTheme(
        id = ID_SUNSET_HORIZON,
        nameBengali = "সানসেট হরাইজন",
        nameEnglish = "Sunset Horizon",
        backgroundColor = 0xFF190C16.toInt(),
        keyNormalColor = 0xFF2A1525.toInt(),
        keyShiftColor = 0xFF1E0E1B.toInt(),
        keySpaceColor = 0xFF351B30.toInt(),
        keyHasantaColor = 0xFF521C38.toInt(),
        keyBorderColor = 0xFFFF4081.toInt(),
        labelColor = 0xFFFFF0F5.toInt(),
        labelDimColor = 0xFFFFAB91.toInt(),
        accentColor = 0xFFFF5252.toInt(),
        rippleColor = 0x40FF5252.toInt(),
        glideStrokeColor = 0xFFFF9100.toInt(),
        glideGlowColor = 0x50FF5252.toInt(),
        isDark = true,
        isRgbChroma = true,
        chromaMode = ChromaMode.SUNSET_HORIZON,
        category = ThemeCategory.RGB_CHROMA,
    )

    val THEME_COSMIC_NEBULA = KeyboardTheme(
        id = ID_COSMIC_NEBULA,
        nameBengali = "কসমিক নেবুলা",
        nameEnglish = "Cosmic Nebula",
        backgroundColor = 0xFF090A1A.toInt(),
        keyNormalColor = 0xFF141630.toInt(),
        keyShiftColor = 0xFF0E1024.toInt(),
        keySpaceColor = 0xFF1C1E40.toInt(),
        keyHasantaColor = 0xFF332057.toInt(),
        keyBorderColor = 0xFF7C4DFF.toInt(),
        labelColor = 0xFFEDE7F6.toInt(),
        labelDimColor = 0xFFB388FF.toInt(),
        accentColor = 0xFF651FFF.toInt(),
        rippleColor = 0x407C4DFF.toInt(),
        glideStrokeColor = 0xFF00E5FF.toInt(),
        glideGlowColor = 0x507C4DFF.toInt(),
        isDark = true,
        isRgbChroma = true,
        chromaMode = ChromaMode.COSMIC_NEBULA,
        category = ThemeCategory.RGB_CHROMA,
    )

    val THEME_MATRIX_PULSE = KeyboardTheme(
        id = ID_MATRIX_PULSE,
        nameBengali = "ম্যাট্রিক্স পালস",
        nameEnglish = "Matrix Pulse",
        backgroundColor = 0xFF050B07.toInt(),
        keyNormalColor = 0xFF0D1C12.toInt(),
        keyShiftColor = 0xFF08140C.toInt(),
        keySpaceColor = 0xFF12281A.toInt(),
        keyHasantaColor = 0xFF144D2B.toInt(),
        keyBorderColor = 0xFF00FF66.toInt(),
        labelColor = 0xFFE0FFE8.toInt(),
        labelDimColor = 0xFF00E5A3.toInt(),
        accentColor = 0xFF00FF66.toInt(),
        rippleColor = 0x4000FF66.toInt(),
        glideStrokeColor = 0xFF00F5D4.toInt(),
        glideGlowColor = 0x5000FF66.toInt(),
        isDark = true,
        isRgbChroma = true,
        chromaMode = ChromaMode.MATRIX_PULSE,
        category = ThemeCategory.RGB_CHROMA,
    )

    val THEME_OCEAN_ABYSS = KeyboardTheme(
        id = ID_OCEAN_ABYSS,
        nameBengali = "অতল সমুদ্র",
        nameEnglish = "Ocean Abyss",
        backgroundColor = 0xFF050E17.toInt(),
        keyNormalColor = 0xFF0B1A28.toInt(),
        keyShiftColor = 0xFF07121D.toInt(),
        keySpaceColor = 0xFF0F2335.toInt(),
        keyHasantaColor = 0xFF0A374A.toInt(),
        keyBorderColor = 0xFF00E5FF.toInt(),
        labelColor = 0xFFE0F7FA.toInt(),
        labelDimColor = 0xFF4DD0E1.toInt(),
        accentColor = 0xFF00E5FF.toInt(),
        rippleColor = 0x4000E5FF.toInt(),
        glideStrokeColor = 0xFF00E5FF.toInt(),
        glideGlowColor = 0x5000E5FF.toInt(),
        isDark = true,
        isRgbChroma = true,
        chromaMode = ChromaMode.OCEAN_ABYSS,
        category = ThemeCategory.RGB_CHROMA,
    )

    val THEME_VAPORWAVE_DREAM = KeyboardTheme(
        id = ID_VAPORWAVE_DREAM,
        nameBengali = "ভেপারওয়েভ ড্রিম",
        nameEnglish = "Vaporwave Dream",
        backgroundColor = 0xFF0D061A.toInt(),
        keyNormalColor = 0xFF190E33.toInt(),
        keyShiftColor = 0xFF120A24.toInt(),
        keySpaceColor = 0xFF221345.toInt(),
        keyHasantaColor = 0xFF3F135C.toInt(),
        keyBorderColor = 0xFF00F0FF.toInt(),
        labelColor = 0xFFFEEBFF.toInt(),
        labelDimColor = 0xFFFF007F.toInt(),
        accentColor = 0xFFFF007F.toInt(),
        rippleColor = 0x40FF007F.toInt(),
        glideStrokeColor = 0xFF00F0FF.toInt(),
        glideGlowColor = 0x50FF007F.toInt(),
        isDark = true,
        isRgbChroma = true,
        chromaMode = ChromaMode.VAPORWAVE_SYNTH,
        category = ThemeCategory.RGB_CHROMA,
    )

    val THEME_SAKURA_GLOW = KeyboardTheme(
        id = ID_SAKURA_GLOW,
        nameBengali = "সাকুরা গ্লো",
        nameEnglish = "Sakura Flow",
        backgroundColor = 0xFF1C1019.toInt(),
        keyNormalColor = 0xFF2C1B28.toInt(),
        keyShiftColor = 0xFF20131E.toInt(),
        keySpaceColor = 0xFF382333.toInt(),
        keyHasantaColor = 0xFF4E203E.toInt(),
        keyBorderColor = 0xFFFF80AB.toInt(),
        labelColor = 0xFFFFF0F5.toInt(),
        labelDimColor = 0xFFF48FB1.toInt(),
        accentColor = 0xFFFF4081.toInt(),
        rippleColor = 0x40FF80AB.toInt(),
        glideStrokeColor = 0xFFFF80AB.toInt(),
        glideGlowColor = 0x50FF4081.toInt(),
        isDark = true,
        isRgbChroma = true,
        chromaMode = ChromaMode.SAKURA_GLOW,
        category = ThemeCategory.RGB_CHROMA,
    )

    val THEME_MAGMA_EMBER = KeyboardTheme(
        id = ID_MAGMA_EMBER,
        nameBengali = "ম্যাগমা এম্বার",
        nameEnglish = "Magma Ember",
        backgroundColor = 0xFF0D0503.toInt(),
        keyNormalColor = 0xFF1C0D08.toInt(),
        keyShiftColor = 0xFF140804.toInt(),
        keySpaceColor = 0xFF26120B.toInt(),
        keyHasantaColor = 0xFF421508.toInt(),
        keyBorderColor = 0xFFFF3D00.toInt(),
        labelColor = 0xFFFFF3E0.toInt(),
        labelDimColor = 0xFFFF9100.toInt(),
        accentColor = 0xFFFF3D00.toInt(),
        rippleColor = 0x40FF3D00.toInt(),
        glideStrokeColor = 0xFFFF6D00.toInt(),
        glideGlowColor = 0x50FF3D00.toInt(),
        isDark = true,
        isRgbChroma = true,
        chromaMode = ChromaMode.MAGMA_EMBER,
        category = ThemeCategory.RGB_CHROMA,
    )

    val THEME_CELESTIAL_AMETHYST = KeyboardTheme(
        id = ID_CELESTIAL_AMETHYST,
        nameBengali = "স্টারলাইট অ্যামিথিস্ট",
        nameEnglish = "Celestial Amethyst",
        backgroundColor = 0xFF0A071A.toInt(),
        keyNormalColor = 0xFF161033.toInt(),
        keyShiftColor = 0xFF0F0B24.toInt(),
        keySpaceColor = 0xFF20174A.toInt(),
        keyHasantaColor = 0xFF351B66.toInt(),
        keyBorderColor = 0xFFB388FF.toInt(),
        labelColor = 0xFFF5EEFF.toInt(),
        labelDimColor = 0xFFD1C4E9.toInt(),
        accentColor = 0xFF7C4DFF.toInt(),
        rippleColor = 0x40B388FF.toInt(),
        glideStrokeColor = 0xFFB388FF.toInt(),
        glideGlowColor = 0x507C4DFF.toInt(),
        isDark = true,
        isRgbChroma = true,
        chromaMode = ChromaMode.CELESTIAL_AMETHYST,
        category = ThemeCategory.RGB_CHROMA,
    )

    val THEME_ENCHANTED_JADE = KeyboardTheme(
        id = ID_ENCHANTED_JADE,
        nameBengali = "এলভেন জেড",
        nameEnglish = "Enchanted Jade",
        backgroundColor = 0xFF061311.toInt(),
        keyNormalColor = 0xFF0D2320.toInt(),
        keyShiftColor = 0xFF081917.toInt(),
        keySpaceColor = 0xFF13302C.toInt(),
        keyHasantaColor = 0xFF15473E.toInt(),
        keyBorderColor = 0x6610D9A0.toInt(),
        labelColor = 0xFFECFDF5.toInt(),
        labelDimColor = 0xFF7CE8C8.toInt(),
        accentColor = 0xFF10D9A0.toInt(),
        rippleColor = 0x4010D9A0.toInt(),
        glideStrokeColor = 0xFF34D399.toInt(),
        glideGlowColor = 0x5010D9A0.toInt(),
        isDark = true,
        isRgbChroma = true,
        chromaMode = ChromaMode.ENCHANTED_JADE,
        category = ThemeCategory.RGB_CHROMA,
    )

    val THEME_MIDNIGHT_PRISM = KeyboardTheme(
        id = ID_MIDNIGHT_PRISM,
        nameBengali = "মিডনাইট প্রিজম",
        nameEnglish = "Midnight Prism",
        backgroundColor = 0xFF090B10.toInt(),
        keyNormalColor = 0xFF131722.toInt(),
        keyShiftColor = 0xFF0D1017.toInt(),
        keySpaceColor = 0xFF191F2D.toInt(),
        keyHasantaColor = 0xFF1C2A3A.toInt(),
        keyBorderColor = 0xFF64B5F6.toInt(),
        labelColor = 0xFFF1F5F9.toInt(),
        labelDimColor = 0xFF94A3B8.toInt(),
        accentColor = 0xFF38BDF8.toInt(),
        rippleColor = 0x4038BDF8.toInt(),
        glideStrokeColor = 0xFF818CF8.toInt(),
        glideGlowColor = 0x5038BDF8.toInt(),
        isDark = true,
        isRgbChroma = true,
        chromaMode = ChromaMode.PRISM_SPECTRUM,
        chromaStyle = ChromaStyle.CLEAN_MINIMAL,
        category = ThemeCategory.RGB_CHROMA,
    )

    val THEME_ELECTRIC_CYBER = KeyboardTheme(
        id = ID_ELECTRIC_CYBER,
        nameBengali = "ইলেকট্রিক সাইবার",
        nameEnglish = "Electric Cyber",
        backgroundColor = 0xFF080914.toInt(),
        keyNormalColor = 0xFF101426.toInt(),
        keyShiftColor = 0xFF0B0D1A.toInt(),
        keySpaceColor = 0xFF171D36.toInt(),
        keyHasantaColor = 0xFF1C2652.toInt(),
        keyBorderColor = 0xFF3D5AFE.toInt(),
        labelColor = 0xFFEEF2FF.toInt(),
        labelDimColor = 0xFF818CF8.toInt(),
        accentColor = 0xFF7C4DFF.toInt(),
        rippleColor = 0x407C4DFF.toInt(),
        glideStrokeColor = 0xFF3D5AFE.toInt(),
        glideGlowColor = 0x507C4DFF.toInt(),
        isDark = true,
        isRgbChroma = true,
        chromaMode = ChromaMode.ELECTRIC_CYBER,
        chromaStyle = ChromaStyle.FULL_BORDER,
        category = ThemeCategory.RGB_CHROMA,
    )

    val THEME_FROST_NEBULA = KeyboardTheme(
        id = ID_FROST_NEBULA,
        nameBengali = "ফ্রস্ট নেবুলা",
        nameEnglish = "Frost Nebula",
        backgroundColor = 0xFF060D14.toInt(),
        keyNormalColor = 0xFF0E1A26.toInt(),
        keyShiftColor = 0xFF09121B.toInt(),
        keySpaceColor = 0xFF142435.toInt(),
        keyHasantaColor = 0xFF13394A.toInt(),
        keyBorderColor = 0xFF00E5FF.toInt(),
        labelColor = 0xFFF0F9FF.toInt(),
        labelDimColor = 0xFF7DD3FC.toInt(),
        accentColor = 0xFF38BDF8.toInt(),
        rippleColor = 0x4038BDF8.toInt(),
        glideStrokeColor = 0xFF00E5FF.toInt(),
        glideGlowColor = 0x5038BDF8.toInt(),
        isDark = true,
        isRgbChroma = true,
        chromaMode = ChromaMode.FROST_NEBULA,
        chromaStyle = ChromaStyle.CLEAN_MINIMAL,
        category = ThemeCategory.RGB_CHROMA,
    )

    val THEME_SOLAR_ECLIPSE = KeyboardTheme(
        id = ID_SOLAR_ECLIPSE,
        nameBengali = "সোলার একলিপ্স",
        nameEnglish = "Solar Eclipse",
        backgroundColor = 0xFF0F0C09.toInt(),
        keyNormalColor = 0xFF1C1712.toInt(),
        keyShiftColor = 0xFF14100C.toInt(),
        keySpaceColor = 0xFF262019.toInt(),
        keyHasantaColor = 0xFF3D2F18.toInt(),
        keyBorderColor = 0xFFFFAB00.toInt(),
        labelColor = 0xFFFFFDF5.toInt(),
        labelDimColor = 0xFFFFD54F.toInt(),
        accentColor = 0xFFFFB300.toInt(),
        rippleColor = 0x40FFB300.toInt(),
        glideStrokeColor = 0xFFFF8F00.toInt(),
        glideGlowColor = 0x50FFB300.toInt(),
        isDark = true,
        isRgbChroma = true,
        chromaMode = ChromaMode.SOLAR_GOLD,
        chromaStyle = ChromaStyle.AMBIENT_BREATHE,
        category = ThemeCategory.RGB_CHROMA,
    )

    val THEME_NORDIC_LIGHTS = KeyboardTheme(
        id = ID_NORDIC_LIGHTS,
        nameBengali = "নর্ডিক লাইটস",
        nameEnglish = "Nordic Lights",
        backgroundColor = 0xFF071015.toInt(),
        keyNormalColor = 0xFF0F2028.toInt(),
        keyShiftColor = 0xFF0A161C.toInt(),
        keySpaceColor = 0xFF162B36.toInt(),
        keyHasantaColor = 0xFF18444B.toInt(),
        keyBorderColor = 0xFF14B8A6.toInt(),
        labelColor = 0xFFF0FDF4.toInt(),
        labelDimColor = 0xFF5EEAD4.toInt(),
        accentColor = 0xFF2DD4BF.toInt(),
        rippleColor = 0x402DD4BF.toInt(),
        glideStrokeColor = 0xFF38BDF8.toInt(),
        glideGlowColor = 0x502DD4BF.toInt(),
        isDark = true,
        isRgbChroma = true,
        chromaMode = ChromaMode.NORDIC_AURORA,
        chromaStyle = ChromaStyle.AMBIENT_BREATHE,
        category = ThemeCategory.RGB_CHROMA,
    )

    val THEME_BIOLUMINESCENCE = KeyboardTheme(
        id = ID_BIOLUMINESCENCE,
        nameBengali = "বায়োলুমিনেসেন্স",
        nameEnglish = "Bioluminescence",
        backgroundColor = 0xFF02060C.toInt(),
        keyNormalColor = 0xFF071220.toInt(),
        keyShiftColor = 0xFF040A12.toInt(),
        keySpaceColor = 0xFF0C1B30.toInt(),
        keyHasantaColor = 0xFF0A3048.toInt(),
        keyBorderColor = 0xFF00E5C8.toInt(),
        labelColor = 0xFFE6FFFA.toInt(),
        labelDimColor = 0xFF38BDF8.toInt(),
        accentColor = 0xFF00E5C8.toInt(),
        rippleColor = 0x4000E5C8.toInt(),
        glideStrokeColor = 0xFF818CF8.toInt(),
        glideGlowColor = 0x5000E5C8.toInt(),
        isDark = true,
        isRgbChroma = true,
        chromaMode = ChromaMode.BIOLUMINESCENCE,
        chromaStyle = ChromaStyle.AMBIENT_BREATHE,
        category = ThemeCategory.RGB_CHROMA,
    )

    val THEME_GLITCH_STATIC = KeyboardTheme(
        id = ID_GLITCH_STATIC,
        nameBengali = "গ্লিচ স্ট্যাটিক",
        nameEnglish = "Glitch Static",
        backgroundColor = 0xFF0A0C14.toInt(),
        keyNormalColor = 0xFF141824.toInt(),
        keyShiftColor = 0xFF0E101A.toInt(),
        keySpaceColor = 0xFF1B2030.toInt(),
        keyHasantaColor = 0xFF2A2045.toInt(),
        keyBorderColor = 0xFF00E5FF.toInt(),
        labelColor = 0xFFFFFFFF.toInt(),
        labelDimColor = 0xFFFF007F.toInt(),
        accentColor = 0xFF00E5FF.toInt(),
        rippleColor = 0x50FF007F.toInt(),
        glideStrokeColor = 0xFFFFE600.toInt(),
        glideGlowColor = 0x6000E5FF.toInt(),
        isDark = true,
        isRgbChroma = true,
        chromaMode = ChromaMode.GLITCH_STATIC,
        chromaStyle = ChromaStyle.FULL_BORDER,
        category = ThemeCategory.RGB_CHROMA,
    )

    val THEME_STEALTH_RGB = KeyboardTheme(
        id = ID_STEALTH_RGB,
        nameBengali = "স্টেলথ আরজিবি",
        nameEnglish = "Stealth RGB",
        backgroundColor = 0xFF12151A.toInt(),
        keyNormalColor = 0xFF1C2128.toInt(),
        keyShiftColor = 0xFF161A20.toInt(),
        keySpaceColor = 0xFF212730.toInt(),
        keyHasantaColor = 0xFF232A35.toInt(),
        keyBorderColor = 0xFF2C3440.toInt(),
        labelColor = 0xFFE8ECF2.toInt(),
        labelDimColor = 0xFF8C97A8.toInt(),
        accentColor = 0xFF38BDF8.toInt(),
        rippleColor = 0x4038BDF8.toInt(),
        glideStrokeColor = 0xFF38BDF8.toInt(),
        glideGlowColor = 0x5038BDF8.toInt(),
        isDark = true,
        isRgbChroma = true,
        chromaMode = ChromaMode.REACTIVE_RIPPLE,
        chromaStyle = ChromaStyle.CLEAN_MINIMAL,
        category = ThemeCategory.RGB_CHROMA,
        rippleHueStep = 28f,
        rippleStyle = RippleStyle.BLOOM,
    )

    val THEME_PEARL_RGB = KeyboardTheme(
        id = ID_PEARL_RGB,
        nameBengali = "পার্ল আরজিবি",
        nameEnglish = "Pearl RGB",
        backgroundColor = 0xFFECEFF4.toInt(),
        keyNormalColor = 0xFFFFFFFF.toInt(),
        keyShiftColor = 0xFFDFE5EE.toInt(),
        keySpaceColor = 0xFFFFFFFF.toInt(),
        keyHasantaColor = 0xFFE3E8F0.toInt(),
        keyBorderColor = 0xFFCFD7E3.toInt(),
        labelColor = 0xFF181D26.toInt(),
        labelDimColor = 0xFF5D687A.toInt(),
        accentColor = 0xFF2563EB.toInt(),
        rippleColor = 0x302563EB.toInt(),
        glideStrokeColor = 0xFF2563EB.toInt(),
        glideGlowColor = 0x402563EB.toInt(),
        isDark = false,
        isRgbChroma = true,
        chromaMode = ChromaMode.REACTIVE_RIPPLE,
        chromaStyle = ChromaStyle.CLEAN_MINIMAL,
        category = ThemeCategory.RGB_CHROMA,
        rippleHueStep = 28f,
        rippleStyle = RippleStyle.BLOOM,
    )

    val THEME_AMBER_PHOSPHOR = KeyboardTheme(
        id = ID_AMBER_PHOSPHOR,
        nameBengali = "অ্যাম্বার ফসফর",
        nameEnglish = "Amber Phosphor",
        backgroundColor = 0xFF0C0A08.toInt(),
        keyNormalColor = 0xFF17130E.toInt(),
        keyShiftColor = 0xFF110E0A.toInt(),
        keySpaceColor = 0xFF1C1711.toInt(),
        keyHasantaColor = 0xFF211B13.toInt(),
        keyBorderColor = 0xFF2F261A.toInt(),
        labelColor = 0xFFF5DEB3.toInt(),
        labelDimColor = 0xFFB5945B.toInt(),
        accentColor = 0xFFFFB000.toInt(),
        rippleColor = 0x40FFB000.toInt(),
        glideStrokeColor = 0xFFFFB000.toInt(),
        glideGlowColor = 0x50FFB000.toInt(),
        isDark = true,
        isRgbChroma = true,
        chromaMode = ChromaMode.REACTIVE_RIPPLE,
        chromaStyle = ChromaStyle.CLEAN_MINIMAL,
        category = ThemeCategory.RGB_CHROMA,
        cornerRadiusScale = 0.72f,
        borderWidthDp = 0.9f,
        rippleRadiusScale = 1.1f,
        rippleDurationMs = 520,
        rippleHueStep = 0f,
        rippleStyle = RippleStyle.KEY_FADE,
    )

    val THEME_SUMI_VERMILION = KeyboardTheme(
        id = ID_SUMI_VERMILION,
        nameBengali = "সুমি ভারমিলিয়ন",
        nameEnglish = "Sumi & Vermilion",
        backgroundColor = 0xFFF4EFE6.toInt(),
        keyNormalColor = 0xFFFBF8F3.toInt(),
        keyShiftColor = 0xFFE9E2D6.toInt(),
        keySpaceColor = 0xFFFBF8F3.toInt(),
        keyHasantaColor = 0xFFEFE6DC.toInt(),
        keyBorderColor = 0xFFD9CFC0.toInt(),
        labelColor = 0xFF231F1E.toInt(),
        labelDimColor = 0xFF706660.toInt(),
        accentColor = 0xFFD9381E.toInt(),
        rippleColor = 0x33D9381E.toInt(),
        glideStrokeColor = 0xFFD9381E.toInt(),
        glideGlowColor = 0x40D9381E.toInt(),
        isDark = false,
        isRgbChroma = true,
        chromaMode = ChromaMode.REACTIVE_RIPPLE,
        chromaStyle = ChromaStyle.CLEAN_MINIMAL,
        category = ThemeCategory.RGB_CHROMA,
        cornerRadiusScale = 0.85f,
        borderWidthDp = 0.8f,
        rippleRadiusScale = 1.05f,
        rippleDurationMs = 480,
        rippleHueStep = 0f,
        rippleStyle = RippleStyle.KEY_FADE,
        stripShowHairline = true,
    )

    val THEME_EMERALD_SONAR = KeyboardTheme(
        id = ID_EMERALD_SONAR,
        nameBengali = "এমেরাল্ড সোনার",
        nameEnglish = "Emerald Sonar",
        backgroundColor = 0xFF09110E.toInt(),
        keyNormalColor = 0xFF101C17.toInt(),
        keyShiftColor = 0xFF0C1612.toInt(),
        keySpaceColor = 0xFF14241E.toInt(),
        keyHasantaColor = 0xFF162922.toInt(),
        keyBorderColor = 0xFF1E372E.toInt(),
        labelColor = 0xFFDFF5EC.toInt(),
        labelDimColor = 0xFF7BA494.toInt(),
        accentColor = 0xFF10B981.toInt(),
        rippleColor = 0x4010B981.toInt(),
        glideStrokeColor = 0xFF10B981.toInt(),
        glideGlowColor = 0x5010B981.toInt(),
        isDark = true,
        isRgbChroma = true,
        chromaMode = ChromaMode.REACTIVE_RIPPLE,
        chromaStyle = ChromaStyle.CLEAN_MINIMAL,
        category = ThemeCategory.RGB_CHROMA,
        cornerRadiusScale = 0.9f,
        borderWidthDp = 0.9f,
        rippleRadiusScale = 1.25f,
        rippleDurationMs = 560,
        rippleHueStep = 0f,
    )

    // ── Signature Hardware, Editorial & Craft ─────────────────────────────────

    val THEME_RANGEFINDER = KeyboardTheme(
        id = ID_RANGEFINDER,
        nameBengali = "রেঞ্জফাইন্ডার",
        nameEnglish = "Rangefinder",
        backgroundColor = 0xFF111111.toInt(),
        keyNormalColor = 0xFF1C1C1C.toInt(),
        keyShiftColor = 0xFF161616.toInt(),
        keySpaceColor = 0xFF212121.toInt(),
        keyHasantaColor = 0xFF242424.toInt(),
        keyBorderColor = 0xFF313131.toInt(),
        labelColor = 0xFFEDEDED.toInt(),
        labelDimColor = 0xFF8A8A8E.toInt(),
        accentColor = 0xFFDC2626.toInt(),
        rippleColor = 0x35DC2626.toInt(),
        glideStrokeColor = 0xFFDC2626.toInt(),
        glideGlowColor = 0x45DC2626.toInt(),
        isDark = true,
        category = ThemeCategory.CLASSIC,
        cornerRadiusScale = 0.78f,
        borderWidthDp = 0.8f,
    )

    val THEME_BRAUN_STUDIO = KeyboardTheme(
        id = ID_BRAUN_STUDIO,
        nameBengali = "ব্রাউন স্টুডিও",
        nameEnglish = "Braun Studio",
        backgroundColor = 0xFFECEAE4.toInt(),
        keyNormalColor = 0xFFF7F5F0.toInt(),
        keyShiftColor = 0xFFE0DDD5.toInt(),
        keySpaceColor = 0xFFF7F5F0.toInt(),
        keyHasantaColor = 0xFFE5E2DA.toInt(),
        keyBorderColor = 0xFFD0CCC2.toInt(),
        labelColor = 0xFF232321.toInt(),
        labelDimColor = 0xFF6B6A64.toInt(),
        accentColor = 0xFFEA580C.toInt(),
        rippleColor = 0x30EA580C.toInt(),
        glideStrokeColor = 0xFFEA580C.toInt(),
        glideGlowColor = 0x40EA580C.toInt(),
        isDark = false,
        category = ThemeCategory.CLASSIC,
        cornerRadiusScale = 0.68f,
        borderWidthDp = 0.7f,
    )

    val THEME_BLUEPRINT_DRAFT = KeyboardTheme(
        id = ID_BLUEPRINT_DRAFT,
        nameBengali = "ব্লুপ্রিন্ট ড্রাফট",
        nameEnglish = "Blueprint Draft",
        backgroundColor = 0xFF0F2A4A.toInt(),
        keyNormalColor = 0xFF15375E.toInt(),
        keyShiftColor = 0xFF102E51.toInt(),
        keySpaceColor = 0xFF183E6A.toInt(),
        keyHasantaColor = 0xFF1B4575.toInt(),
        keyBorderColor = 0x80BAE6FD.toInt(),
        labelColor = 0xFFF0F9FF.toInt(),
        labelDimColor = 0xFF93C5FD.toInt(),
        accentColor = 0xFF38BDF8.toInt(),
        rippleColor = 0x4038BDF8.toInt(),
        glideStrokeColor = 0xFF7DD3FC.toInt(),
        glideGlowColor = 0x5038BDF8.toInt(),
        isDark = true,
        category = ThemeCategory.CLASSIC,
        cornerRadiusScale = 0.55f,
        borderWidthDp = 0.8f,
    )

    val THEME_TERRACOTTA = KeyboardTheme(
        id = ID_TERRACOTTA,
        nameBengali = "টেরাকোটা",
        nameEnglish = "Terracotta",
        backgroundColor = 0xFFF1E5D8.toInt(),
        keyNormalColor = 0xFFFAF3EB.toInt(),
        keyShiftColor = 0xFFE5D2BF.toInt(),
        keySpaceColor = 0xFFFAF3EB.toInt(),
        keyHasantaColor = 0xFFECD8C6.toInt(),
        keyBorderColor = 0xFFD9BFA6.toInt(),
        labelColor = 0xFF2D1A12.toInt(),
        labelDimColor = 0xFF7A5A4A.toInt(),
        accentColor = 0xFFB34B26.toInt(),
        rippleColor = 0x35B34B26.toInt(),
        glideStrokeColor = 0xFFB34B26.toInt(),
        glideGlowColor = 0x45B34B26.toInt(),
        isDark = false,
        category = ThemeCategory.AESTHETIC,
        cornerRadiusScale = 0.95f,
        borderWidthDp = 0.8f,
    )

    val THEME_JAMDANI_MUSLIN = KeyboardTheme(
        id = ID_JAMDANI_MUSLIN,
        nameBengali = "জামদানি মসলিন",
        nameEnglish = "Jamdani Muslin",
        backgroundColor = 0xFFF7F4EE.toInt(),
        keyNormalColor = 0xFFFFFFFF.toInt(),
        keyShiftColor = 0xFFEAE5DA.toInt(),
        keySpaceColor = 0xFFFFFFFF.toInt(),
        keyHasantaColor = 0xFFEDE8DC.toInt(),
        keyBorderColor = 0x80B48A3E.toInt(),
        labelColor = 0xFF1E293B.toInt(),
        labelDimColor = 0xFF64748B.toInt(),
        accentColor = 0xFF1E3A5F.toInt(),
        rippleColor = 0x2E1E3A5F.toInt(),
        glideStrokeColor = 0xFF1E3A5F.toInt(),
        glideGlowColor = 0x3E1E3A5F.toInt(),
        isDark = false,
        category = ThemeCategory.AESTHETIC,
        cornerRadiusScale = 1.0f,
        borderWidthDp = 0.7f,
    )

    // ── 3D Sculpted Keycaps & Clean Minimalist ────────────────────────────────

    val THEME_NEUMORPHIC_LIGHT = KeyboardTheme(
        id = ID_NEUMORPHIC_LIGHT,
        nameBengali = "নিউমরফিক লাইট",
        nameEnglish = "Neumorphic Light",
        backgroundColor = 0xFFE6E9EF.toInt(),
        keyNormalColor = 0xFFE6E9EF.toInt(),
        keyShiftColor = 0xFFDDE1E8.toInt(),
        keySpaceColor = 0xFFE6E9EF.toInt(),
        keyHasantaColor = 0xFFDDE1E8.toInt(),
        keyBorderColor = 0x00FFFFFF,
        labelColor = 0xFF2B313C.toInt(),
        labelDimColor = 0xFF6B7485.toInt(),
        accentColor = 0xFF334155.toInt(),
        rippleColor = 0x28334155.toInt(),
        glideStrokeColor = 0xFF334155.toInt(),
        glideGlowColor = 0x35334155.toInt(),
        isDark = false,
        category = ThemeCategory.MATERIALS,
        surfaceStyle = KeySurfaceStyle.NEUMORPHIC,
        cornerRadiusScale = 1.2f,
        borderWidthDp = 0f,
        stripBgColor = 0xFFDCE1EA.toInt(),
        stripTextColor = 0xFF2B313C.toInt(),
        stripAccentColor = 0xFF2563EB.toInt(),
        stripShowHairline = true,
    )

    val THEME_NEUMORPHIC_DARK = KeyboardTheme(
        id = ID_NEUMORPHIC_DARK,
        nameBengali = "নিউমরফিক ডার্ক",
        nameEnglish = "Neumorphic Dark",
        backgroundColor = 0xFF23272F.toInt(),
        keyNormalColor = 0xFF23272F.toInt(),
        keyShiftColor = 0xFF1E2229.toInt(),
        keySpaceColor = 0xFF23272F.toInt(),
        keyHasantaColor = 0xFF292E37.toInt(),
        keyBorderColor = 0x00FFFFFF,
        labelColor = 0xFFE4E8F0.toInt(),
        labelDimColor = 0xFF8C96A8.toInt(),
        accentColor = 0xFF38BDF8.toInt(),
        rippleColor = 0x3038BDF8.toInt(),
        glideStrokeColor = 0xFF38BDF8.toInt(),
        glideGlowColor = 0x4038BDF8.toInt(),
        isDark = true,
        category = ThemeCategory.MATERIALS,
        surfaceStyle = KeySurfaceStyle.NEUMORPHIC,
        cornerRadiusScale = 1.2f,
        borderWidthDp = 0f,
        stripBgColor = 0xFF1B1E25.toInt(),
        stripTextColor = 0xFFE4E8F0.toInt(),
        stripAccentColor = 0xFF38BDF8.toInt(),
        stripShowHairline = true,
    )

    val THEME_CERAMIC_IVORY = KeyboardTheme(
        id = ID_CERAMIC_IVORY,
        nameBengali = "সিরামিক আইভরি",
        nameEnglish = "Ceramic Ivory",
        backgroundColor = 0xFFEBE8E2.toInt(),
        keyNormalColor = 0xFFFAF9F6.toInt(),
        keyShiftColor = 0xFFDFDBD3.toInt(),
        keySpaceColor = 0xFFFAF9F6.toInt(),
        keyHasantaColor = 0xFFECE8E0.toInt(),
        keyBorderColor = 0xFFD4CEC2.toInt(),
        labelColor = 0xFF1F242D.toInt(),
        labelDimColor = 0xFF69707D.toInt(),
        accentColor = 0xFF1D4ED8.toInt(),
        rippleColor = 0x2E1D4ED8.toInt(),
        glideStrokeColor = 0xFF1D4ED8.toInt(),
        glideGlowColor = 0x3E1D4ED8.toInt(),
        isDark = false,
        category = ThemeCategory.MATERIALS,
        surfaceStyle = KeySurfaceStyle.CERAMIC,
        cornerRadiusScale = 1.3f,
        borderWidthDp = 0.6f,
    )

    val THEME_SMOKED_ACRYLIC = KeyboardTheme(
        id = ID_SMOKED_ACRYLIC,
        nameBengali = "স্মোকড অ্যাক্রিলিক",
        nameEnglish = "Smoked Acrylic",
        backgroundColor = 0xFF0E131B.toInt(),
        keyNormalColor = 0xFF212B3B.toInt(),
        keyShiftColor = 0xFF192230.toInt(),
        keySpaceColor = 0xFF263244.toInt(),
        keyHasantaColor = 0xFF29364A.toInt(),
        keyBorderColor = 0x5594A3B8.toInt(),
        labelColor = 0xFFF1F5F9.toInt(),
        labelDimColor = 0xFF94A3B8.toInt(),
        accentColor = 0xFF38BDF8.toInt(),
        rippleColor = 0x3838BDF8.toInt(),
        glideStrokeColor = 0xFF38BDF8.toInt(),
        glideGlowColor = 0x4838BDF8.toInt(),
        isDark = true,
        category = ThemeCategory.MATERIALS,
        surfaceStyle = KeySurfaceStyle.ACRYLIC_BLOCK,
        cornerRadiusScale = 0.9f,
        borderWidthDp = 0.9f,
    )

    val THEME_ANODIZED_SILVER = KeyboardTheme(
        id = ID_ANODIZED_SILVER,
        nameBengali = "অ্যানোডাইজড সিলভার",
        nameEnglish = "Anodized Silver",
        backgroundColor = 0xFFD4D8DF.toInt(),
        keyNormalColor = 0xFFECEFF4.toInt(),
        keyShiftColor = 0xFFC5CBD4.toInt(),
        keySpaceColor = 0xFFF1F4F8.toInt(),
        keyHasantaColor = 0xFFDEE2E8.toInt(),
        keyBorderColor = 0xFFAAB2BE.toInt(),
        labelColor = 0xFF1E232B.toInt(),
        labelDimColor = 0xFF5D6573.toInt(),
        accentColor = 0xFF1F2937.toInt(),
        rippleColor = 0x2A1F2937.toInt(),
        glideStrokeColor = 0xFF1F2937.toInt(),
        glideGlowColor = 0x381F2937.toInt(),
        isDark = false,
        category = ThemeCategory.MATERIALS,
        surfaceStyle = KeySurfaceStyle.ANODIZED_CNC,
        cornerRadiusScale = 0.78f,
        borderWidthDp = 0.8f,
    )

    val THEME_WALNUT_BRASS = KeyboardTheme(
        id = ID_WALNUT_BRASS,
        nameBengali = "ওয়ালনাট ও পিতল",
        nameEnglish = "Walnut & Brass",
        backgroundColor = 0xFF17120E.toInt(),
        keyNormalColor = 0xFF2B211A.toInt(),
        keyShiftColor = 0xFF211914.toInt(),
        keySpaceColor = 0xFF31261E.toInt(),
        keyHasantaColor = 0xFF382B22.toInt(),
        keyBorderColor = 0x55C9A45C.toInt(),
        labelColor = 0xFFF3E9D7.toInt(),
        labelDimColor = 0xFFB89E72.toInt(),
        accentColor = 0xFFC9A45C.toInt(),
        rippleColor = 0x35C9A45C.toInt(),
        glideStrokeColor = 0xFFC9A45C.toInt(),
        glideGlowColor = 0x45C9A45C.toInt(),
        isDark = true,
        category = ThemeCategory.MATERIALS,
        surfaceStyle = KeySurfaceStyle.ANODIZED_CNC,
        cornerRadiusScale = 0.82f,
        borderWidthDp = 0.8f,
    )

    val THEME_ESPRESSO = KeyboardTheme(
        id = ID_ESPRESSO,
        nameBengali = "এসপ্রেসো",
        nameEnglish = "Espresso",
        backgroundColor = 0xFF161210.toInt(),
        keyNormalColor = 0xFF231C19.toInt(),
        keyShiftColor = 0xFF1C1614.toInt(),
        keySpaceColor = 0xFF29211D.toInt(),
        keyHasantaColor = 0xFF2E2520.toInt(),
        keyBorderColor = 0xFF3A2F29.toInt(),
        labelColor = 0xFFEFE6DC.toInt(),
        labelDimColor = 0xFFA59384.toInt(),
        accentColor = 0xFFD08B55.toInt(),
        rippleColor = 0x35D08B55.toInt(),
        glideStrokeColor = 0xFFD08B55.toInt(),
        glideGlowColor = 0x45D08B55.toInt(),
        isDark = true,
        category = ThemeCategory.AESTHETIC,
        cornerRadiusScale = 0.95f,
        borderWidthDp = 0.7f,
    )

    val THEME_MATCHA_SLATE = KeyboardTheme(
        id = ID_MATCHA_SLATE,
        nameBengali = "মাচা স্লেট",
        nameEnglish = "Matcha Slate",
        backgroundColor = 0xFF131816.toInt(),
        keyNormalColor = 0xFF1E2623.toInt(),
        keyShiftColor = 0xFF181F1C.toInt(),
        keySpaceColor = 0xFF232C28.toInt(),
        keyHasantaColor = 0xFF28332E.toInt(),
        keyBorderColor = 0xFF32403A.toInt(),
        labelColor = 0xFFE4ECE8.toInt(),
        labelDimColor = 0xFF8CA096.toInt(),
        accentColor = 0xFF7CA995.toInt(),
        rippleColor = 0x357CA995.toInt(),
        glideStrokeColor = 0xFF7CA995.toInt(),
        glideGlowColor = 0x457CA995.toInt(),
        isDark = true,
        category = ThemeCategory.CONTRAST_NATURE,
        cornerRadiusScale = 0.95f,
        borderWidthDp = 0.7f,
    )

    val THEME_NORDIC_LINEN = KeyboardTheme(
        id = ID_NORDIC_LINEN,
        nameBengali = "নর্ডিক লিনেন",
        nameEnglish = "Nordic Linen",
        backgroundColor = 0xFFEDECE8.toInt(),
        keyNormalColor = 0xFFFAF9F7.toInt(),
        keyShiftColor = 0xFFE2E0DA.toInt(),
        keySpaceColor = 0xFFFAF9F7.toInt(),
        keyHasantaColor = 0xFFE6E4DE.toInt(),
        keyBorderColor = 0xFFD6D3CB.toInt(),
        labelColor = 0xFF222831.toInt(),
        labelDimColor = 0xFF646E7A.toInt(),
        accentColor = 0xFF3B5B78.toInt(),
        rippleColor = 0x2C3B5B78.toInt(),
        glideStrokeColor = 0xFF3B5B78.toInt(),
        glideGlowColor = 0x3C3B5B78.toInt(),
        isDark = false,
        category = ThemeCategory.AESTHETIC,
        cornerRadiusScale = 1.0f,
        borderWidthDp = 0.7f,
    )

    val THEME_TWILIGHT_INDIGO = KeyboardTheme(
        id = ID_TWILIGHT_INDIGO,
        nameBengali = "সন্ধ্যা ইন্ডিগো",
        nameEnglish = "Twilight Indigo",
        backgroundColor = 0xFF131726.toInt(),
        keyNormalColor = 0xFF1D2338.toInt(),
        keyShiftColor = 0xFF181D2F.toInt(),
        keySpaceColor = 0xFF222942.toInt(),
        keyHasantaColor = 0xFF272F4B.toInt(),
        keyBorderColor = 0xFF323C5E.toInt(),
        labelColor = 0xFFE2E8F8.toInt(),
        labelDimColor = 0xFF8E9BBF.toInt(),
        accentColor = 0xFFE89D72.toInt(),
        rippleColor = 0x35E89D72.toInt(),
        glideStrokeColor = 0xFFE89D72.toInt(),
        glideGlowColor = 0x45E89D72.toInt(),
        isDark = true,
        category = ThemeCategory.AESTHETIC,
        cornerRadiusScale = 1.05f,
        borderWidthDp = 0.7f,
    )

    // ── 5. Contrast & Nature ──────────────────────────────────────────────────

    val THEME_HIGH_CONTRAST = KeyboardTheme(
        id = ID_HIGH_CONTRAST,
        nameBengali = "হাই কনট্রাস্ট হলুদ",
        nameEnglish = "High Contrast Yellow",
        backgroundColor = 0xFF000000.toInt(),
        keyNormalColor = 0xFF141414.toInt(),
        keyShiftColor = 0xFF222222.toInt(),
        keySpaceColor = 0xFF141414.toInt(),
        keyHasantaColor = 0xFF332B00.toInt(),
        keyBorderColor = 0xFFB8B8B8.toInt(),
        labelColor = 0xFFFFD600.toInt(),
        labelDimColor = 0xFFFFF176.toInt(),
        accentColor = 0xFFFFD600.toInt(),
        rippleColor = 0x40FFD600.toInt(),
        glideStrokeColor = 0xFFFFD600.toInt(),
        glideGlowColor = 0x50FFD600.toInt(),
        isDark = true,
        category = ThemeCategory.CONTRAST_NATURE,
        stripShowHairline = true,
    )

    val THEME_FOREST_EMERALD = KeyboardTheme(
        id = ID_FOREST_EMERALD,
        nameBengali = "ফরেস্ট এমারেল্ড",
        nameEnglish = "Forest Emerald",
        backgroundColor = 0xFF0C1510.toInt(),
        keyNormalColor = 0xFF16261D.toInt(),
        keyShiftColor = 0xFF101C15.toInt(),
        keySpaceColor = 0xFF1E3327.toInt(),
        keyHasantaColor = 0xFF1B4530.toInt(),
        keyBorderColor = 0x662D523E.toInt(),
        labelColor = 0xFFEDF7F0.toInt(),
        labelDimColor = 0xFF98B5A0.toInt(),
        accentColor = 0xFF4ADE80.toInt(),
        rippleColor = 0x404ADE80.toInt(),
        glideStrokeColor = 0xFF4ADE80.toInt(),
        glideGlowColor = 0x404ADE80.toInt(),
        isDark = true,
        category = ThemeCategory.CONTRAST_NATURE,
    )

    // ── Surface Materials & Textures ────────────────────────────────────────

    val THEME_FROSTED_GLASS = KeyboardTheme(
        id = ID_FROSTED_GLASS,
        nameBengali = "ফ্রস্টেড গ্লাস",
        nameEnglish = "Frosted Glass",
        backgroundColor = 0x7A0B1220.toInt(),
        keyNormalColor = 0x1EFFFFFF.toInt(),
        keyShiftColor = 0x1894A3B8.toInt(),
        keySpaceColor = 0x26FFFFFF.toInt(),
        keyHasantaColor = 0x4838BDF8.toInt(),
        keyBorderColor = 0x2EFFFFFF.toInt(),
        labelColor = 0xFFF8FAFC.toInt(),
        labelDimColor = 0xCCCBD5E1.toInt(),
        accentColor = 0xFF38BDF8.toInt(),
        rippleColor = 0x4538BDF8.toInt(),
        glideStrokeColor = 0xFF38BDF8.toInt(),
        glideGlowColor = 0x4038BDF8.toInt(),
        isDark = true,
        category = ThemeCategory.MATERIALS,
        surfaceStyle = KeySurfaceStyle.FROSTED_GLASS,
    )

    val THEME_LIQUID_CRYSTAL = KeyboardTheme(
        id = ID_LIQUID_CRYSTAL,
        nameBengali = "লিকুইড ক্রিস্টাল",
        nameEnglish = "Liquid Crystal",
        backgroundColor = 0xFF090D1A.toInt(),
        keyNormalColor = 0xFF131B31.toInt(),
        keyShiftColor = 0xFF0E1528.toInt(),
        keySpaceColor = 0xFF192442.toInt(),
        keyHasantaColor = 0xFF1B3B5A.toInt(),
        keyBorderColor = 0x4D7DD3FC.toInt(),
        labelColor = 0xFFF0F9FF.toInt(),
        labelDimColor = 0xFF93C5FD.toInt(),
        accentColor = 0xFF22D3EE.toInt(),
        rippleColor = 0x45A855F7.toInt(),
        glideStrokeColor = 0xFF22D3EE.toInt(),
        glideGlowColor = 0x45A855F7.toInt(),
        isDark = true,
        category = ThemeCategory.MATERIALS,
        surfaceStyle = KeySurfaceStyle.LIQUID_CRYSTAL,
    )

    val THEME_CRAYON_SKETCH = KeyboardTheme(
        id = ID_CRAYON_SKETCH,
        nameBengali = "ক্রেয়ন স্কেচ",
        nameEnglish = "Crayon Sketch",
        backgroundColor = 0xFFF6F1E7.toInt(),
        keyNormalColor = 0xFFFFFCF5.toInt(),
        keyShiftColor = 0xFFEBE2D3.toInt(),
        keySpaceColor = 0xFFFFFCF5.toInt(),
        keyHasantaColor = 0xFFFDE6D8.toInt(),
        keyBorderColor = 0xFF475569.toInt(),
        labelColor = 0xFF1E293B.toInt(),
        labelDimColor = 0xFF64748B.toInt(),
        accentColor = 0xFFE11D48.toInt(),
        rippleColor = 0x35E11D48.toInt(),
        glideStrokeColor = 0xFFE11D48.toInt(),
        glideGlowColor = 0x35FB7185.toInt(),
        isDark = false,
        category = ThemeCategory.MATERIALS,
        surfaceStyle = KeySurfaceStyle.CRAYON_SKETCH,
    )

    val THEME_MECHANICAL_PBT = KeyboardTheme(
        id = ID_MECHANICAL_PBT,
        nameBengali = "মেকানিক্যাল পিবিটি",
        nameEnglish = "Mechanical PBT",
        backgroundColor = 0xFF181A1F.toInt(),
        keyNormalColor = 0xFF2B2F3A.toInt(),
        keyShiftColor = 0xFF21242D.toInt(),
        keySpaceColor = 0xFF323744.toInt(),
        keyHasantaColor = 0xFF9A3412.toInt(),
        keyBorderColor = 0x99111318.toInt(),
        labelColor = 0xFFF1F5F9.toInt(),
        labelDimColor = 0xFF94A3B8.toInt(),
        accentColor = 0xFFF97316.toInt(),
        rippleColor = 0x40F97316.toInt(),
        glideStrokeColor = 0xFFF97316.toInt(),
        glideGlowColor = 0x40F97316.toInt(),
        isDark = true,
        category = ThemeCategory.MATERIALS,
        surfaceStyle = KeySurfaceStyle.MECHANICAL_KEYCAP,
    )

    val THEME_E_INK_PAPER = KeyboardTheme(
        id = ID_E_INK_PAPER,
        nameBengali = "ই-ইঙ্ক পেপার",
        nameEnglish = "E-Ink Paper",
        backgroundColor = 0xFFECEAE2.toInt(),
        keyNormalColor = 0xFFF7F5EE.toInt(),
        keyShiftColor = 0xFFE2DFD5.toInt(),
        keySpaceColor = 0xFFF7F5EE.toInt(),
        keyHasantaColor = 0xFFD6D3C7.toInt(),
        keyBorderColor = 0xFF27272A.toInt(),
        labelColor = 0xFF18181B.toInt(),
        labelDimColor = 0xFF52525B.toInt(),
        accentColor = 0xFF18181B.toInt(),
        rippleColor = 0x2518181B.toInt(),
        glideStrokeColor = 0xFF18181B.toInt(),
        glideGlowColor = 0x2018181B.toInt(),
        isDark = false,
        category = ThemeCategory.MATERIALS,
        surfaceStyle = KeySurfaceStyle.E_INK_PAPER,
    )

    val THEME_RETRO_PIXEL = KeyboardTheme(
        id = ID_RETRO_PIXEL,
        nameBengali = "রেট্রো পিক্সেল",
        nameEnglish = "Retro Pixel",
        backgroundColor = 0xFF0A0E0A.toInt(),
        keyNormalColor = 0xFF111A12.toInt(),
        keyShiftColor = 0xFF0D140E.toInt(),
        keySpaceColor = 0xFF152216.toInt(),
        keyHasantaColor = 0xFF1B3A1E.toInt(),
        keyBorderColor = 0xFF22C55E.toInt(),
        labelColor = 0xFF4ADE80.toInt(),
        labelDimColor = 0xFF16A34A.toInt(),
        accentColor = 0xFF4ADE80.toInt(),
        rippleColor = 0x404ADE80.toInt(),
        glideStrokeColor = 0xFF4ADE80.toInt(),
        glideGlowColor = 0x404ADE80.toInt(),
        isDark = true,
        category = ThemeCategory.MATERIALS,
        surfaceStyle = KeySurfaceStyle.RETRO_PIXEL,
    )

    val THEME_BRUTALIST = KeyboardTheme(
        id = ID_BRUTALIST,
        nameBengali = "ব্রুটালিস্ট",
        nameEnglish = "Brutalist",
        backgroundColor = 0xFFEDE0C8.toInt(),
        keyNormalColor = 0xFFFFFBF2.toInt(),
        keyShiftColor = 0xFFE3D0B2.toInt(),
        keySpaceColor = 0xFFFFFBF2.toInt(),
        keyHasantaColor = 0xFFD9C3A1.toInt(),
        keyBorderColor = 0xFF1A1816.toInt(),
        labelColor = 0xFF141210.toInt(),
        labelDimColor = 0xFF4A443C.toInt(),
        accentColor = 0xFFC0392B.toInt(),
        rippleColor = 0x38C0392B.toInt(),
        glideStrokeColor = 0xFF1A1816.toInt(),
        glideGlowColor = 0x35C0392B.toInt(),
        isDark = false,
        category = ThemeCategory.MATERIALS,
        surfaceStyle = KeySurfaceStyle.BRUTALIST,
    )

    val THEME_BRUTALIST_HARSH = KeyboardTheme(
        id = ID_BRUTALIST_HARSH,
        nameBengali = "ব্রুটালিস্ট হার্শ",
        nameEnglish = "Brutalist Harsh",
        backgroundColor = 0xFFFFE600.toInt(),
        keyNormalColor = 0xFFFFFFFF.toInt(),
        keyShiftColor = 0xFF00D1FF.toInt(),
        keySpaceColor = 0xFFFFFFFF.toInt(),
        keyHasantaColor = 0xFFFF3D81.toInt(),
        keyBorderColor = 0xFF000000.toInt(),
        labelColor = 0xFF000000.toInt(),
        labelDimColor = 0xFF333333.toInt(),
        accentColor = 0xFFFF3D81.toInt(),
        rippleColor = 0x4500D1FF.toInt(),
        glideStrokeColor = 0xFF000000.toInt(),
        glideGlowColor = 0x40FF3D81.toInt(),
        isDark = false,
        category = ThemeCategory.MATERIALS,
        surfaceStyle = KeySurfaceStyle.BRUTALIST,
    )

    val THEME_CLAY_PUFF = KeyboardTheme(
        id = ID_CLAY_PUFF,
        nameBengali = "ক্লে পাফ",
        nameEnglish = "Clay Puff",
        backgroundColor = 0xFFFBE8DA.toInt(),
        keyNormalColor = 0xFFFFF6EF.toInt(),
        keyShiftColor = 0xFFFFC9A8.toInt(),
        keySpaceColor = 0xFFFFF6EF.toInt(),
        keyHasantaColor = 0xFFFF8F6B.toInt(),
        keyBorderColor = 0x55E8C1A8.toInt(),
        labelColor = 0xFF4A2B1E.toInt(),
        labelDimColor = 0xFF9A4A2E.toInt(),
        accentColor = 0xFFFF8F6B.toInt(),
        rippleColor = 0x40FF8F6B.toInt(),
        glideStrokeColor = 0xFFFF8F6B.toInt(),
        glideGlowColor = 0x40FFC9A8.toInt(),
        isDark = false,
        category = ThemeCategory.MATERIALS,
        surfaceStyle = KeySurfaceStyle.CLAYMORPHIC,
        stripBgColor = 0xFFF4DAC7.toInt(),
        stripTextColor = 0xFF4A2B1E.toInt(),
        stripAccentColor = 0xFFC2410C.toInt(),
    )

    val THEME_GUMDROP = KeyboardTheme(
        id = ID_GUMDROP,
        nameBengali = "গামড্রপ",
        nameEnglish = "Gumdrop",
        backgroundColor = 0xFFF4F1FF.toInt(),
        keyNormalColor = 0xFFFFFFFF.toInt(),
        keyShiftColor = 0xFFE3DCFF.toInt(),
        keySpaceColor = 0xFFFFE58F.toInt(),
        keyHasantaColor = 0xFFFF9AA0.toInt(),
        keyBorderColor = 0x55C4B5FD.toInt(),
        labelColor = 0xFF1B1340.toInt(),
        labelDimColor = 0xFF52429E.toInt(),
        accentColor = 0xFF5B3DF5.toInt(),
        rippleColor = 0x405B3DF5.toInt(),
        glideStrokeColor = 0xFF5B3DF5.toInt(),
        glideGlowColor = 0x40FF9AA0.toInt(),
        isDark = false,
        category = ThemeCategory.MATERIALS,
        surfaceStyle = KeySurfaceStyle.CLAYMORPHIC,
    )

    val THEME_TYPEWRITER = KeyboardTheme(
        id = ID_TYPEWRITER,
        nameBengali = "টাইপরাইটার",
        nameEnglish = "Typewriter",
        backgroundColor = 0xFFCFC8B8.toInt(),
        keyNormalColor = 0xFF1C1C1C.toInt(),
        keyShiftColor = 0xFF7A1F1F.toInt(),
        keySpaceColor = 0xFF1C1C1C.toInt(),
        keyHasantaColor = 0xFF8C640B.toInt(),
        keyBorderColor = 0xFF8A8372.toInt(),
        labelColor = 0xFFF1EBDD.toInt(),
        labelDimColor = 0xFFD0C6B0.toInt(),
        accentColor = 0xFFC79A2B.toInt(),
        rippleColor = 0x40C79A2B.toInt(),
        glideStrokeColor = 0xFFC79A2B.toInt(),
        glideGlowColor = 0x407A1F1F.toInt(),
        isDark = false,
        borderWidthDp = 0.7f,
        category = ThemeCategory.MATERIALS,
        surfaceStyle = KeySurfaceStyle.TYPEWRITER,
        stripBgColor = 0xFFBFB7A5.toInt(),
        stripTextColor = 0xFF1C1C1C.toInt(),
        stripAccentColor = 0xFF8B6508.toInt(),
    )

    val THEME_ART_DECO = KeyboardTheme(
        id = ID_ART_DECO,
        nameBengali = "আর্ট ডেকো",
        nameEnglish = "Art Deco",
        backgroundColor = 0xFF0F1B2D.toInt(),
        keyNormalColor = 0xFF14233A.toInt(),
        keyShiftColor = 0xFF1E3252.toInt(),
        keySpaceColor = 0xFF14233A.toInt(),
        keyHasantaColor = 0xFFF3E3B3.toInt(),
        keyBorderColor = 0x88D4AF37.toInt(),
        labelColor = 0xFFF3E3B3.toInt(),
        labelDimColor = 0xFFBFA66B.toInt(),
        accentColor = 0xFFD4AF37.toInt(),
        rippleColor = 0x40D4AF37.toInt(),
        glideStrokeColor = 0xFFD4AF37.toInt(),
        glideGlowColor = 0x40F3E3B3.toInt(),
        isDark = true,
        category = ThemeCategory.MATERIALS,
        surfaceStyle = KeySurfaceStyle.ART_DECO,
    )

    val THEME_OLYMPUS = KeyboardTheme(
        id = ID_OLYMPUS,
        nameBengali = "অলিম্পাস মার্বেল",
        nameEnglish = "Olympus Marble",
        backgroundColor = 0xFFE9E4D8.toInt(),
        keyNormalColor = 0xFFFBF9F3.toInt(),
        keyShiftColor = 0xFFC9A94B.toInt(),
        keySpaceColor = 0xFFFBF9F3.toInt(),
        keyHasantaColor = 0xFF2F5FA8.toInt(),
        keyBorderColor = 0xFFC9A94B.toInt(),
        labelColor = 0xFF2A2A3A.toInt(),
        labelDimColor = 0xFF4A3808.toInt(),
        accentColor = 0xFF2F5FA8.toInt(),
        rippleColor = 0x352F5FA8.toInt(),
        glideStrokeColor = 0xFF2F5FA8.toInt(),
        glideGlowColor = 0x40C9A94B.toInt(),
        isDark = false,
        category = ThemeCategory.AESTHETIC,
        surfaceStyle = KeySurfaceStyle.E_INK_PAPER,
    )

    val THEME_PHARAOH = KeyboardTheme(
        id = ID_PHARAOH,
        nameBengali = "ফারাও গোল্ড",
        nameEnglish = "Pharaoh Gold",
        backgroundColor = 0xFF1B3A5C.toInt(),
        keyNormalColor = 0xFFE8D5A3.toInt(),
        keyShiftColor = 0xFF1FA39A.toInt(),
        keySpaceColor = 0xFFE8D5A3.toInt(),
        keyHasantaColor = 0xFFB3331F.toInt(),
        keyBorderColor = 0xFFB38B2D.toInt(),
        labelColor = 0xFF2B1A08.toInt(),
        labelDimColor = 0xFF3A2508.toInt(),
        accentColor = 0xFFE3B83B.toInt(),
        rippleColor = 0x401FA39A.toInt(),
        glideStrokeColor = 0xFFE3B83B.toInt(),
        glideGlowColor = 0x401FA39A.toInt(),
        isDark = true,
        category = ThemeCategory.AESTHETIC,
        surfaceStyle = KeySurfaceStyle.ART_DECO,
        stripBgColor = 0xFF132A45.toInt(),
        stripTextColor = 0xFFF8F0D8.toInt(),
        stripAccentColor = 0xFFE3B83B.toInt(),
    )

    val THEME_MIDNIGHT_RUNE = KeyboardTheme(
        id = ID_MIDNIGHT_RUNE,
        nameBengali = "মিডনাইট রুন",
        nameEnglish = "Midnight Rune",
        backgroundColor = 0x800B141D.toInt(),
        keyNormalColor = 0x20FFFFFF.toInt(),
        keyShiftColor = 0x2E0B1A2B.toInt(),
        keySpaceColor = 0x26FFFFFF.toInt(),
        keyHasantaColor = 0x488FD3FF.toInt(),
        keyBorderColor = 0x368FD3FF.toInt(),
        labelColor = 0xFFE6F1F8.toInt(),
        labelDimColor = 0xCC9EC3DE.toInt(),
        accentColor = 0xFF8FD3FF.toInt(),
        rippleColor = 0x458FD3FF.toInt(),
        glideStrokeColor = 0xFF8FD3FF.toInt(),
        glideGlowColor = 0x508FD3FF.toInt(),
        isDark = true,
        category = ThemeCategory.NEON,
        surfaceStyle = KeySurfaceStyle.FROSTED_GLASS,
    )

    val THEME_FIRE_DRAGON = KeyboardTheme(
        id = ID_FIRE_DRAGON,
        nameBengali = "ফায়ার ড্রাগন",
        nameEnglish = "Fire Dragon",
        backgroundColor = 0xFF0B0605.toInt(),
        keyNormalColor = 0x3C26180E.toInt(),
        keyShiftColor = 0x7A1C1610.toInt(),
        keySpaceColor = 0x4A1C140A.toInt(),
        keyHasantaColor = 0xFFFFC933.toInt(),
        keyBorderColor = 0x44FFC933.toInt(),
        labelColor = 0xFFFFEEBD.toInt(),
        labelDimColor = 0xFFFFD76A.toInt(),
        accentColor = 0xFFFFC933.toInt(),
        rippleColor = 0x45FFC933.toInt(),
        glideStrokeColor = 0xFFFFC933.toInt(),
        glideGlowColor = 0x50C8860A.toInt(),
        isDark = true,
        category = ThemeCategory.MATERIALS,
        surfaceStyle = KeySurfaceStyle.DRAGON_SCALE,
    )

    val THEME_PEARL_DRAGON = KeyboardTheme(
        id = ID_PEARL_DRAGON,
        nameBengali = "পার্ল ড্রাগন",
        nameEnglish = "Pearl Dragon",
        backgroundColor = 0xFFF6F4EF.toInt(),
        keyNormalColor = 0x80FFFFFF.toInt(),
        keyShiftColor = 0x98ECE7DA.toInt(),
        keySpaceColor = 0x8CFFFFFF.toInt(),
        keyHasantaColor = 0xFF1A1A1A.toInt(),
        keyBorderColor = 0x448A6A12.toInt(),
        labelColor = 0xFF1A1A1A.toInt(),
        labelDimColor = 0xFF6E5A35.toInt(),
        accentColor = 0xFF8A6A12.toInt(),
        rippleColor = 0x358A6A12.toInt(),
        glideStrokeColor = 0xFF8A6A12.toInt(),
        glideGlowColor = 0x40F5D27A.toInt(),
        isDark = false,
        category = ThemeCategory.MATERIALS,
        surfaceStyle = KeySurfaceStyle.DRAGON_SCALE,
    )

    val THEME_BLACK_DRAGON = KeyboardTheme(
        id = ID_BLACK_DRAGON,
        nameBengali = "ব্ল্যাক ড্রাগন",
        nameEnglish = "Black Dragon",
        backgroundColor = 0xFF050507.toInt(),
        keyNormalColor = 0x40161922.toInt(),
        keyShiftColor = 0x7A18181D.toInt(),
        keySpaceColor = 0x4C12151C.toInt(),
        keyHasantaColor = 0xFFDC2626.toInt(),
        keyBorderColor = 0x44EF4444.toInt(),
        labelColor = 0xFFF1F5F9.toInt(),
        labelDimColor = 0xFF94A3B8.toInt(),
        accentColor = 0xFFEF4444.toInt(),
        rippleColor = 0x45EF4444.toInt(),
        glideStrokeColor = 0xFFEF4444.toInt(),
        glideGlowColor = 0x50991B1B.toInt(),
        isDark = true,
        category = ThemeCategory.MATERIALS,
        surfaceStyle = KeySurfaceStyle.DRAGON_SCALE,
    )

    val THEME_NOTHING_DOT = KeyboardTheme(
        id = ID_NOTHING_DOT,
        nameBengali = "নাথিং ডট-ম্যাট্রিক্স",
        nameEnglish = "Nothing Dot",
        backgroundColor = 0xFF111113.toInt(),
        keyNormalColor = 0xB81B1B1E.toInt(),
        keyShiftColor = 0xC4262629.toInt(),
        keySpaceColor = 0xB81B1B1E.toInt(),
        keyHasantaColor = 0xFFD71921.toInt(),
        keyBorderColor = 0xFF3E3E46.toInt(),
        labelColor = 0xFFFFFFFF.toInt(),
        labelDimColor = 0xFFA1A1AA.toInt(),
        accentColor = 0xFFD71921.toInt(),
        rippleColor = 0x45D71921.toInt(),
        glideStrokeColor = 0xFFD71921.toInt(),
        glideGlowColor = 0x40FFFFFF.toInt(),
        isDark = true,
        category = ThemeCategory.MATERIALS,
        surfaceStyle = KeySurfaceStyle.DOT_MATRIX,
    )

    val THEME_BRUSHED_TITANIUM = KeyboardTheme(
        id = ID_BRUSHED_TITANIUM,
        nameBengali = "ব্রাশড টাইটানিয়াম",
        nameEnglish = "Brushed Titanium",
        backgroundColor = 0xFF2A2E35.toInt(),
        keyNormalColor = 0xFF181B20.toInt(),
        keyShiftColor = 0xFF20242B.toInt(),
        keySpaceColor = 0xFF181B20.toInt(),
        keyHasantaColor = 0xFF785519.toInt(),
        keyBorderColor = 0x805C6470.toInt(),
        labelColor = 0xFFE5E7EB.toInt(),
        labelDimColor = 0xFF9CA3AF.toInt(),
        accentColor = 0xFFE5A93C.toInt(),
        rippleColor = 0x40E5A93C.toInt(),
        glideStrokeColor = 0xFFF2C464.toInt(),
        glideGlowColor = 0x40E5A93C.toInt(),
        isDark = true,
        category = ThemeCategory.MATERIALS,
        surfaceStyle = KeySurfaceStyle.BRUSHED_METAL,
    )

    val THEME_LIQUID_CHROME = KeyboardTheme(
        id = ID_LIQUID_CHROME,
        nameBengali = "৩ডি লিকুইড ক্রোম",
        nameEnglish = "3D Liquid Chrome",
        backgroundColor = 0xFF0C0F14.toInt(),
        keyNormalColor = 0xFF1E2530.toInt(),
        keyShiftColor = 0xFF161B24.toInt(),
        keySpaceColor = 0xFF1E2530.toInt(),
        keyHasantaColor = 0xFF334155.toInt(),
        keyBorderColor = 0x5594A3B8.toInt(),
        labelColor = 0xFFF8FAFC.toInt(),
        labelDimColor = 0xFF94A3B8.toInt(),
        accentColor = 0xFF93C5FD.toInt(),
        rippleColor = 0x4093C5FD.toInt(),
        glideStrokeColor = 0xFFCBD5E1.toInt(),
        glideGlowColor = 0x4093C5FD.toInt(),
        isDark = true,
        category = ThemeCategory.MATERIALS,
        surfaceStyle = KeySurfaceStyle.LIQUID_CHROME,
    )

    val THEME_ORIGAMI_PAPER = KeyboardTheme(
        id = ID_ORIGAMI_PAPER,
        nameBengali = "অরিগামি পেপার",
        nameEnglish = "Origami Paper",
        backgroundColor = 0xFFEDE6D8.toInt(),
        keyNormalColor = 0xFFFCF9F2.toInt(),
        keyShiftColor = 0xFFEFE8DA.toInt(),
        keySpaceColor = 0xFFFCF9F2.toInt(),
        keyHasantaColor = 0xFFBE512A.toInt(),
        keyBorderColor = 0xFFD6CCB8.toInt(),
        labelColor = 0xFF2B2620.toInt(),
        labelDimColor = 0xFF786E5E.toInt(),
        accentColor = 0xFFBE512A.toInt(),
        rippleColor = 0x35BE512A.toInt(),
        glideStrokeColor = 0xFFBE512A.toInt(),
        glideGlowColor = 0x35BE512A.toInt(),
        isDark = false,
        category = ThemeCategory.MATERIALS,
        surfaceStyle = KeySurfaceStyle.ORIGAMI,
        pressEffect = PressEffect.KEY_TILT,
    )

    val THEME_SYNTHWAVE_GRID = KeyboardTheme(
        id = ID_SYNTHWAVE_GRID,
        nameBengali = "সিন্থওয়েভ গ্রিড",
        nameEnglish = "Synthwave Grid",
        backgroundColor = 0xFF0D0620.toInt(),
        keyNormalColor = 0xA016092B.toInt(),
        keyShiftColor = 0xB8210B3D.toInt(),
        keySpaceColor = 0xA016092B.toInt(),
        keyHasantaColor = 0xFFFF2A85.toInt(),
        keyBorderColor = 0x78A855F7.toInt(),
        labelColor = 0xFFE0F2FE.toInt(),
        labelDimColor = 0xFFF472B6.toInt(),
        accentColor = 0xFFFF2A85.toInt(),
        rippleColor = 0x5000F0FF.toInt(),
        glideStrokeColor = 0xFF00F0FF.toInt(),
        glideGlowColor = 0x55FF2A85.toInt(),
        isDark = true,
        category = ThemeCategory.NEON,
        surfaceStyle = KeySurfaceStyle.SYNTHWAVE_GRID,
    )

    // 19. Aurora Blobs (120 FPS Animated Liquid Gradient Blobs + Frosted Glass Keys)
    val THEME_AURORA_BLOBS = KeyboardTheme(
        id = ID_AURORA_BLOBS,
        nameBengali = "অরোরা ব্লবস",
        nameEnglish = "Aurora Blobs",
        backgroundColor = 0xFF06080F.toInt(),
        keyNormalColor = 0x42243048.toInt(),
        keyShiftColor = 0x5632415E.toInt(),
        keySpaceColor = 0x42243048.toInt(),
        keyHasantaColor = 0xFF1A3A4A.toInt(),
        keyBorderColor = 0x38FFFFFF.toInt(),
        labelColor = 0xFFF8FAFC.toInt(),
        labelDimColor = 0xFFB8C7E0.toInt(),
        accentColor = 0xFF7DD3FC.toInt(),
        rippleColor = 0x4838BDF8.toInt(),
        glideStrokeColor = 0xFF38BDF8.toInt(),
        glideGlowColor = 0x60A855F7.toInt(),
        isDark = true,
        category = ThemeCategory.MATERIALS,
        surfaceStyle = KeySurfaceStyle.AURORA_BLOBS,
    )

    // 20. Topo Contour (Crisp Teal Topographic Elevation Lines on Dark Slate)
    val THEME_TOPO_CONTOUR = KeyboardTheme(
        id = ID_TOPO_CONTOUR,
        nameBengali = "টপো কন্ট্যুর",
        nameEnglish = "Topo Contour",
        backgroundColor = 0xFF0E1418.toInt(),
        keyNormalColor = 0xB81E272E.toInt(),
        keyShiftColor = 0xCC26333D.toInt(),
        keySpaceColor = 0xB81E272E.toInt(),
        keyHasantaColor = 0xFF163838.toInt(),
        keyBorderColor = 0x262DD4BF.toInt(),
        labelColor = 0xFFF1F5F9.toInt(),
        labelDimColor = 0xFF94A3B8.toInt(),
        accentColor = 0xFF5EEAD4.toInt(),
        rippleColor = 0x3D2DD4BF.toInt(),
        glideStrokeColor = 0xFF2DD4BF.toInt(),
        glideGlowColor = 0x552DD4BF.toInt(),
        isDark = true,
        category = ThemeCategory.MATERIALS,
        surfaceStyle = KeySurfaceStyle.TOPO_CONTOUR,
    )

    // 21. Alpona Naksha (Bengali Heritage Gold Mandala Line-Art on Midnight Indigo)
    val THEME_ALPONA_NAKSHA = KeyboardTheme(
        id = ID_ALPONA_NAKSHA,
        nameBengali = "আলপনা নকশা",
        nameEnglish = "Alpona Naksha",
        backgroundColor = 0xFF131126.toInt(),
        keyNormalColor = 0x9923203E.toInt(),
        keyShiftColor = 0xB82D294E.toInt(),
        keySpaceColor = 0x9923203E.toInt(),
        keyHasantaColor = 0xFF3A2D18.toInt(),
        keyBorderColor = 0x38EAB308.toInt(),
        labelColor = 0xFFFEF9E7.toInt(),
        labelDimColor = 0xFFD6C79C.toInt(),
        accentColor = 0xFFFACC15.toInt(),
        rippleColor = 0x40FACC15.toInt(),
        glideStrokeColor = 0xFFFACC15.toInt(),
        glideGlowColor = 0x55EAB308.toInt(),
        isDark = true,
        category = ThemeCategory.MATERIALS,
        surfaceStyle = KeySurfaceStyle.ALPONA_NAKSHA,
    )

    // 22. Constellation Drift (120 FPS Starlight Nodes & Mesh on Deep Space Navy)
    val THEME_CONSTELLATION_DRIFT = KeyboardTheme(
        id = ID_CONSTELLATION_DRIFT,
        nameBengali = "নক্ষত্রপুঞ্জ",
        nameEnglish = "Constellation Drift",
        backgroundColor = 0xFF071120.toInt(),
        keyNormalColor = 0x7A17273E.toInt(),
        keyShiftColor = 0x941E3350.toInt(),
        keySpaceColor = 0x7A17273E.toInt(),
        keyHasantaColor = 0xFF173052.toInt(),
        keyBorderColor = 0x2E93C5FD.toInt(),
        labelColor = 0xFFF0F9FF.toInt(),
        labelDimColor = 0xFF8FA6C4.toInt(),
        accentColor = 0xFF93C5FD.toInt(),
        rippleColor = 0x4060A5FA.toInt(),
        glideStrokeColor = 0xFF60A5FA.toInt(),
        glideGlowColor = 0x5538BDF8.toInt(),
        isDark = true,
        category = ThemeCategory.MATERIALS,
        surfaceStyle = KeySurfaceStyle.CONSTELLATION_DRIFT,
    )

    // ── Glass & Gradient (Static Gradient + Translucent Glass Keys) ───────────

    val THEME_CRYSTAL_DAYBREAK = KeyboardTheme(
        id = ID_CRYSTAL_DAYBREAK,
        nameBengali = "ক্রিস্টাল ডেব্রেক",
        nameEnglish = "Crystal Daybreak",
        backgroundColor = 0xFFDBEAFE.toInt(),
        keyNormalColor = 0x80FFFFFF.toInt(),
        keyShiftColor = 0x5CFFFFFF.toInt(),
        keySpaceColor = 0x8CFFFFFF.toInt(),
        keyHasantaColor = 0x66C7D2FE.toInt(),
        keyBorderColor = 0x301E1B4B.toInt(),
        labelColor = 0xFF1E1B4B.toInt(),
        labelDimColor = 0xFF312E81.toInt(),
        accentColor = 0xFF4F46E5.toInt(),
        rippleColor = 0x404F46E5.toInt(),
        glideStrokeColor = 0xFF4F46E5.toInt(),
        glideGlowColor = 0x40818CF8.toInt(),
        isDark = false,
        category = ThemeCategory.GLASS_GRADIENT,
        surfaceStyle = KeySurfaceStyle.FROSTED_GLASS,
        bgGradStart = 0xFFDBEAFE.toInt(),
        bgGradEnd = 0xFFFCE7F3.toInt(),
        bgGradAngle = 135f,
        isFlat = true,
    )

    val THEME_ROSE_QUARTZ_MIST = KeyboardTheme(
        id = ID_ROSE_QUARTZ_MIST,
        nameBengali = "রোজ কোয়ার্টজ মিস্ট",
        nameEnglish = "Rose Quartz Mist",
        backgroundColor = 0xFFFFE4E6.toInt(),
        keyNormalColor = 0x80FFFFFF.toInt(),
        keyShiftColor = 0x5CFFFFFF.toInt(),
        keySpaceColor = 0x8CFFFFFF.toInt(),
        keyHasantaColor = 0x66FBCFE8.toInt(),
        keyBorderColor = 0x2E4C0519.toInt(),
        labelColor = 0xFF4C0519.toInt(),
        labelDimColor = 0xFF881337.toInt(),
        accentColor = 0xFFEC4899.toInt(),
        rippleColor = 0x40EC4899.toInt(),
        glideStrokeColor = 0xFFEC4899.toInt(),
        glideGlowColor = 0x40F472B6.toInt(),
        isDark = false,
        category = ThemeCategory.GLASS_GRADIENT,
        surfaceStyle = KeySurfaceStyle.FROSTED_GLASS,
        bgGradStart = 0xFFFFE4E6.toInt(),
        bgGradEnd = 0xFFEDE9FE.toInt(),
        bgGradAngle = 90f,
        isFlat = true,
    )

    val THEME_MORNING_DEWDROP = KeyboardTheme(
        id = ID_MORNING_DEWDROP,
        nameBengali = "মর্নিং ডিউড্রপ",
        nameEnglish = "Morning Dewdrop",
        backgroundColor = 0xFFD1FAE5.toInt(),
        keyNormalColor = 0x80FFFFFF.toInt(),
        keyShiftColor = 0x5CFFFFFF.toInt(),
        keySpaceColor = 0x8CFFFFFF.toInt(),
        keyHasantaColor = 0x66A7F3D0.toInt(),
        keyBorderColor = 0x2E064E3B.toInt(),
        labelColor = 0xFF064E3B.toInt(),
        labelDimColor = 0xFF0F766E.toInt(),
        accentColor = 0xFF0D9488.toInt(),
        rippleColor = 0x400D9488.toInt(),
        glideStrokeColor = 0xFF0D9488.toInt(),
        glideGlowColor = 0x402DD4BF.toInt(),
        isDark = false,
        category = ThemeCategory.GLASS_GRADIENT,
        surfaceStyle = KeySurfaceStyle.FROSTED_GLASS,
        bgGradStart = 0xFFD1FAE5.toInt(),
        bgGradEnd = 0xFFE0F2FE.toInt(),
        bgGradAngle = 90f,
        isFlat = true,
    )

    val THEME_SUNLIT_HALO = KeyboardTheme(
        id = ID_SUNLIT_HALO,
        nameBengali = "সানলিট হ্যালো",
        nameEnglish = "Sunlit Halo",
        backgroundColor = 0xFFFFEDD5.toInt(),
        keyNormalColor = 0x80FFFFFF.toInt(),
        keyShiftColor = 0x5CFFFFFF.toInt(),
        keySpaceColor = 0x8CFFFFFF.toInt(),
        keyHasantaColor = 0x66FED7AA.toInt(),
        keyBorderColor = 0x2E7C2D12.toInt(),
        labelColor = 0xFF7C2D12.toInt(),
        labelDimColor = 0xFF9A3412.toInt(),
        accentColor = 0xFFEA580C.toInt(),
        rippleColor = 0x40EA580C.toInt(),
        glideStrokeColor = 0xFFEA580C.toInt(),
        glideGlowColor = 0x40FB923C.toInt(),
        isDark = false,
        category = ThemeCategory.GLASS_GRADIENT,
        surfaceStyle = KeySurfaceStyle.FROSTED_GLASS,
        bgGradStart = 0xFFFFEDD5.toInt(),
        bgGradEnd = 0xFFFCE7F3.toInt(),
        bgGradAngle = 90f,
        isFlat = true,
    )

    val THEME_AURORA_GLASS = KeyboardTheme(
        id = ID_AURORA_GLASS,
        nameBengali = "অরোরা গ্লাস",
        nameEnglish = "Aurora Glass",
        backgroundColor = 0xFF0F172A.toInt(),
        keyNormalColor = 0x24FFFFFF.toInt(),
        keyShiftColor = 0x30FFFFFF.toInt(),
        keySpaceColor = 0x28FFFFFF.toInt(),
        keyHasantaColor = 0x3838BDF8.toInt(),
        keyBorderColor = 0x30FFFFFF.toInt(),
        labelColor = 0xFFF8FAFC.toInt(),
        labelDimColor = 0xFFBAE6FD.toInt(),
        accentColor = 0xFF38BDF8.toInt(),
        rippleColor = 0x4038BDF8.toInt(),
        glideStrokeColor = 0xFF38BDF8.toInt(),
        glideGlowColor = 0x5538BDF8.toInt(),
        isDark = true,
        category = ThemeCategory.GLASS_GRADIENT,
        surfaceStyle = KeySurfaceStyle.FROSTED_GLASS,
        bgGradStart = 0xFF0F172A.toInt(),
        bgGradEnd = 0xFF311042.toInt(),
        bgGradAngle = 90f,
        isFlat = true,
    )

    val THEME_CYBER_SYNTHWAVE_GLASS = KeyboardTheme(
        id = ID_CYBER_SYNTHWAVE_GLASS,
        nameBengali = "সাইবার সিন্থওয়েভ গ্লাস",
        nameEnglish = "Cyber Synthwave",
        backgroundColor = 0xFF0B0726.toInt(),
        keyNormalColor = 0x22E0AAFF.toInt(),
        keyShiftColor = 0x2E00BBF9.toInt(),
        keySpaceColor = 0x26E0AAFF.toInt(),
        keyHasantaColor = 0x3A00F5D4.toInt(),
        keyBorderColor = 0x3800F5D4.toInt(),
        labelColor = 0xFFF5F3FF.toInt(),
        labelDimColor = 0xFFC4B5FD.toInt(),
        accentColor = 0xFF00F5D4.toInt(),
        rippleColor = 0x4000F5D4.toInt(),
        glideStrokeColor = 0xFF00F5D4.toInt(),
        glideGlowColor = 0x5500F5D4.toInt(),
        isDark = true,
        category = ThemeCategory.GLASS_GRADIENT,
        surfaceStyle = KeySurfaceStyle.FROSTED_GLASS,
        bgGradStart = 0xFF09061F.toInt(),
        bgGradEnd = 0xFF480CA8.toInt(),
        bgGradAngle = 135f,
        isFlat = true,
    )

    val THEME_SUNSET_PRISM = KeyboardTheme(
        id = ID_SUNSET_PRISM,
        nameBengali = "সানসেট প্রিজম",
        nameEnglish = "Sunset Prism",
        backgroundColor = 0xFF2D1436.toInt(),
        keyNormalColor = 0x24FFFFFF.toInt(),
        keyShiftColor = 0x30FFECD2.toInt(),
        keySpaceColor = 0x28FFFFFF.toInt(),
        keyHasantaColor = 0x3AFF9E64.toInt(),
        keyBorderColor = 0x30FFECD2.toInt(),
        labelColor = 0xFFFFF7ED.toInt(),
        labelDimColor = 0xFFFED7AA.toInt(),
        accentColor = 0xFFFF9E64.toInt(),
        rippleColor = 0x40FF9E64.toInt(),
        glideStrokeColor = 0xFFFF9E64.toInt(),
        glideGlowColor = 0x55FF9E64.toInt(),
        isDark = true,
        category = ThemeCategory.GLASS_GRADIENT,
        surfaceStyle = KeySurfaceStyle.FROSTED_GLASS,
        bgGradStart = 0xFF1D1135.toInt(),
        bgGradEnd = 0xFF8F2D56.toInt(),
        bgGradAngle = 135f,
        isFlat = true,
    )

    val THEME_NEBULA_CORE = KeyboardTheme(
        id = ID_NEBULA_CORE,
        nameBengali = "নেবুলা কোর",
        nameEnglish = "Nebula Core",
        backgroundColor = 0xFF170926.toInt(),
        keyNormalColor = 0x24FFFFFF.toInt(),
        keyShiftColor = 0x30FFFFFF.toInt(),
        keySpaceColor = 0x28FFFFFF.toInt(),
        keyHasantaColor = 0x3AC084FC.toInt(),
        keyBorderColor = 0x30C084FC.toInt(),
        labelColor = 0xFFFAF5FF.toInt(),
        labelDimColor = 0xFFE9D5FF.toInt(),
        accentColor = 0xFFC084FC.toInt(),
        rippleColor = 0x40C084FC.toInt(),
        glideStrokeColor = 0xFFC084FC.toInt(),
        glideGlowColor = 0x55C084FC.toInt(),
        isDark = true,
        category = ThemeCategory.GLASS_GRADIENT,
        surfaceStyle = KeySurfaceStyle.FROSTED_GLASS,
        bgGradStart = 0xFF3B0764.toInt(),
        bgGradEnd = 0xFF090D16.toInt(),
        bgGradAngle = 90f,
        isFlat = true,
    )

    // ── Label Wave & Border Wave Chroma ───────────────────────────────────────

    val THEME_RGB_LABEL_WAVE = KeyboardTheme(
        id = ID_RGB_LABEL_WAVE,
        nameBengali = "আরজিবি লেবেল ওয়েভ",
        nameEnglish = "RGB Label Wave",
        backgroundColor = 0xFF0E1015.toInt(),
        keyNormalColor = 0xFF1A1E26.toInt(),
        keyShiftColor = 0xFF141820.toInt(),
        keySpaceColor = 0xFF1E232D.toInt(),
        keyHasantaColor = 0xFF1C2636.toInt(),
        keyBorderColor = 0x26FFFFFF.toInt(),
        labelColor = 0xFFFFFFFF.toInt(),
        labelDimColor = 0xFFCBD5E1.toInt(),
        accentColor = 0xFF38BDF8.toInt(),
        rippleColor = 0x4038BDF8.toInt(),
        glideStrokeColor = 0xFF00E5FF.toInt(),
        glideGlowColor = 0x50FF007F.toInt(),
        isDark = true,
        isRgbChroma = true,
        chromaMode = ChromaMode.RAINBOW_FLOW,
        chromaStyle = ChromaStyle.LABEL_WAVE,
        category = ThemeCategory.RGB_CHROMA,
    )

    val THEME_RGB_WAVE_AMOLED = KeyboardTheme(
        id = ID_RGB_WAVE_AMOLED,
        nameBengali = "আরজিবি ওয়েভ অ্যামোলেড",
        nameEnglish = "RGB Wave AMOLED",
        backgroundColor = 0xFF000000.toInt(),
        keyNormalColor = 0xFF000000.toInt(),
        keyShiftColor = 0xFF000000.toInt(),
        keySpaceColor = 0xFF0D0D0F.toInt(),
        keyHasantaColor = 0xFF000000.toInt(),
        keyBorderColor = 0x00000000,
        labelColor = 0xFFFFFFFF.toInt(),
        labelDimColor = 0xFFB0BEC5.toInt(),
        accentColor = 0xFF00E5FF.toInt(),
        rippleColor = 0x4000E5FF.toInt(),
        glideStrokeColor = 0xFF00E5FF.toInt(),
        glideGlowColor = 0x55FF007F.toInt(),
        isDark = true,
        isRgbChroma = true,
        chromaMode = ChromaMode.RAINBOW_FLOW,
        chromaStyle = ChromaStyle.LABEL_WAVE,
        category = ThemeCategory.RGB_CHROMA,
        isFlat = true,
        stripShowHairline = true,
    )

    val THEME_BORDER_WAVE_LIGHT = KeyboardTheme(
        id = ID_BORDER_WAVE_LIGHT,
        nameBengali = "বর্ডার ওয়েভ লাইট",
        nameEnglish = "Border Wave Light",
        backgroundColor = 0xFFE8ECF1.toInt(),
        keyNormalColor = 0xFFFFFFFF.toInt(),
        keyShiftColor = 0xFFDDE3EA.toInt(),
        keySpaceColor = 0xFFFFFFFF.toInt(),
        keyHasantaColor = 0xFFE2E8F0.toInt(),
        keyBorderColor = 0x3364748B.toInt(),
        labelColor = 0xFF0F172A.toInt(),
        labelDimColor = 0xFF475569.toInt(),
        accentColor = 0xFF4F46E5.toInt(),
        rippleColor = 0x404F46E5.toInt(),
        glideStrokeColor = 0xFF4F46E5.toInt(),
        glideGlowColor = 0x4000E5FF.toInt(),
        isDark = false,
        isRgbChroma = true,
        chromaMode = ChromaMode.REACTIVE_RIPPLE,
        chromaStyle = ChromaStyle.CLEAN_MINIMAL,
        rippleStyle = RippleStyle.BORDER_WAVE,
        category = ThemeCategory.RGB_CHROMA,
        keyShadowDp = 1.5f,
    )

    val THEME_BORDER_WAVE_AMOLED = KeyboardTheme(
        id = ID_BORDER_WAVE_AMOLED,
        nameBengali = "বর্ডার ওয়েভ অ্যামোলেড",
        nameEnglish = "Border Wave AMOLED",
        backgroundColor = 0xFF000000.toInt(),
        keyNormalColor = 0xFF1A1C20.toInt(),
        keyShiftColor = 0xFF121417.toInt(),
        keySpaceColor = 0xFF1E2025.toInt(),
        keyHasantaColor = 0xFF23272F.toInt(),
        keyBorderColor = 0x26FFFFFF.toInt(),
        labelColor = 0xFFF8FAFC.toInt(),
        labelDimColor = 0xFF94A3B8.toInt(),
        accentColor = 0xFF00E5FF.toInt(),
        rippleColor = 0x4000E5FF.toInt(),
        glideStrokeColor = 0xFF00E5FF.toInt(),
        glideGlowColor = 0x50FF007F.toInt(),
        isDark = true,
        isRgbChroma = true,
        chromaMode = ChromaMode.REACTIVE_RIPPLE,
        chromaStyle = ChromaStyle.CLEAN_MINIMAL,
        rippleStyle = RippleStyle.BORDER_WAVE,
        category = ThemeCategory.RGB_CHROMA,
    )

    val THEME_TAP_WAVE_DARK = KeyboardTheme(
        id = ID_TAP_WAVE_DARK,
        nameBengali = "ট্যাপ ওয়েভ ডার্ক",
        nameEnglish = "Tap Wave Dark",
        backgroundColor = 0xFF000000.toInt(),
        keyNormalColor = 0xB2121216.toInt(),
        keyShiftColor = 0xB81A171C.toInt(),
        keySpaceColor = 0xB4141418.toInt(),
        keyHasantaColor = 0xBA24151B.toInt(),
        keyBorderColor = 0x22FFFFFF.toInt(),
        labelColor = 0xFFF8FAFC.toInt(),
        labelDimColor = 0xFFCBD5E1.toInt(),
        accentColor = 0xFFFF5C8A.toInt(),
        rippleColor = 0x4DFF9E64.toInt(),
        glideStrokeColor = 0xFFFF7EB3.toInt(),
        glideGlowColor = 0x55FF9E64.toInt(),
        isDark = true,
        isRgbChroma = true,
        chromaMode = ChromaMode.REACTIVE_RIPPLE,
        chromaStyle = ChromaStyle.CLEAN_MINIMAL,
        rippleStyle = RippleStyle.BEHIND_KEY_WAVE,
        surfaceStyle = KeySurfaceStyle.FROSTED_GLASS,
        rippleRadiusScale = 1.15f,
        rippleDurationMs = 900,
        rippleHueStep = 48f,
        isFlat = true,
        category = ThemeCategory.RGB_CHROMA,
        stripShowHairline = true,
    )

    val THEME_TAP_WAVE_LIGHT = KeyboardTheme(
        id = ID_TAP_WAVE_LIGHT,
        nameBengali = "ট্যাপ ওয়েভ লাইট",
        nameEnglish = "Tap Wave Light",
        backgroundColor = 0xFFFFF7F2.toInt(),
        keyNormalColor = 0xC8FFFFFF.toInt(),
        keyShiftColor = 0xC0F5EAE4.toInt(),
        keySpaceColor = 0xCCFFFFFF.toInt(),
        keyHasantaColor = 0xC8FFE4DC.toInt(),
        keyBorderColor = 0x267C2D12.toInt(),
        labelColor = 0xFF1F1614.toInt(),
        labelDimColor = 0xFF6B4F47.toInt(),
        accentColor = 0xFFEA580C.toInt(),
        rippleColor = 0x40FB7185.toInt(),
        glideStrokeColor = 0xFFEA580C.toInt(),
        glideGlowColor = 0x44FB923C.toInt(),
        isDark = false,
        isRgbChroma = true,
        chromaMode = ChromaMode.REACTIVE_RIPPLE,
        chromaStyle = ChromaStyle.CLEAN_MINIMAL,
        rippleStyle = RippleStyle.BEHIND_KEY_WAVE,
        surfaceStyle = KeySurfaceStyle.FROSTED_GLASS,
        rippleRadiusScale = 1.12f,
        rippleDurationMs = 860,
        rippleHueStep = 44f,
        isFlat = true,
        category = ThemeCategory.RGB_CHROMA,
        stripShowHairline = true,
    )

    val THEME_TAP_WAVE_AURORA = KeyboardTheme(
        id = ID_TAP_WAVE_AURORA,
        nameBengali = "ট্যাপ ওয়েভ অরোরা",
        nameEnglish = "Tap Wave Aurora",
        backgroundColor = 0xFF040814.toInt(),
        keyNormalColor = 0xC40F172A.toInt(),
        keyShiftColor = 0xC4162036.toInt(),
        keySpaceColor = 0xC8111A2E.toInt(),
        keyHasantaColor = 0xC4163042.toInt(),
        keyBorderColor = 0x2E7DD3FC.toInt(),
        labelColor = 0xFFF0F9FF.toInt(),
        labelDimColor = 0xFFBAE6FD.toInt(),
        accentColor = 0xFF22D3EE.toInt(),
        rippleColor = 0x45A855F7.toInt(),
        glideStrokeColor = 0xFF2DD4BF.toInt(),
        glideGlowColor = 0x55818CF8.toInt(),
        isDark = true,
        isRgbChroma = true,
        chromaMode = ChromaMode.REACTIVE_RIPPLE,
        chromaStyle = ChromaStyle.CLEAN_MINIMAL,
        rippleStyle = RippleStyle.BEHIND_KEY_WAVE,
        surfaceStyle = KeySurfaceStyle.FROSTED_GLASS,
        rippleRadiusScale = 1.18f,
        rippleDurationMs = 920,
        rippleHueStep = 56f,
        isFlat = true,
        category = ThemeCategory.RGB_CHROMA,
        stripShowHairline = true,
    )

    // ── Balanced Light & Solid Classics ───────────────────────────────────────

    val THEME_PURE_CHALK = KeyboardTheme(
        id = ID_PURE_CHALK,
        nameBengali = "পিওর চক",
        nameEnglish = "Pure Chalk",
        backgroundColor = 0xFFEBEFF2.toInt(),
        keyNormalColor = 0xFFFFFFFF.toInt(),
        keyShiftColor = 0xFFDFE1E3.toInt(),
        keySpaceColor = 0xFFFFFFFF.toInt(),
        keyHasantaColor = 0xFFD5F0EC.toInt(),
        keyBorderColor = 0x22000000.toInt(),
        labelColor = 0xFF0F172A.toInt(),
        labelDimColor = 0xFF475569.toInt(),
        accentColor = 0xFF67C3B8.toInt(),
        rippleColor = 0x3367C3B8.toInt(),
        glideStrokeColor = 0xFF0D9488.toInt(),
        glideGlowColor = 0x3367C3B8.toInt(),
        isDark = false,
        category = ThemeCategory.CLASSIC,
        keyShadowDp = 2f,
        stripBgColor = 0xFFDFE5EA.toInt(),
        stripTextColor = 0xFF0F172A.toInt(),
        stripAccentColor = 0xFF0F766E.toInt(),
    )

    val THEME_CUPERTINO_SLATE = KeyboardTheme(
        id = ID_CUPERTINO_SLATE,
        nameBengali = "কুপার্টিনো স্লেট",
        nameEnglish = "Cupertino Slate",
        backgroundColor = 0xFFCFD4D9.toInt(),
        keyNormalColor = 0xFFFFFFFF.toInt(),
        keyShiftColor = 0xFFA9ADB9.toInt(),
        keySpaceColor = 0xFFFFFFFF.toInt(),
        keyHasantaColor = 0xFFBCC2CE.toInt(),
        keyBorderColor = 0x1F000000.toInt(),
        labelColor = 0xFF111827.toInt(),
        labelDimColor = 0xFF374151.toInt(),
        accentColor = 0xFF0A66D6.toInt(),
        rippleColor = 0x330A66D6.toInt(),
        glideStrokeColor = 0xFF0A66D6.toInt(),
        glideGlowColor = 0x330A66D6.toInt(),
        isDark = false,
        category = ThemeCategory.CLASSIC,
        keyShadowDp = 2f,
    )

    // ── Signature Interactive Trio (Jelly Keys / Ripple Pond / Length Meter) ──

    val THEME_JELLY_KEYS = KeyboardTheme(
        id = ID_JELLY_KEYS,
        nameBengali = "জেলি কিজ",
        nameEnglish = "Jelly Keys",
        backgroundColor = 0xFFECCDFB.toInt(),
        keyNormalColor = 0xFFFFC4DF.toInt(),
        keyShiftColor = 0xFFB9E6FF.toInt(),
        keySpaceColor = 0xFFFFC4DF.toInt(),
        keyHasantaColor = 0xFFB9E6FF.toInt(),
        keyBorderColor = 0x333A1E4D.toInt(),
        labelColor = 0xFF3A1E4D.toInt(),
        labelDimColor = 0xFF5D3A73.toInt(),
        accentColor = 0xFF7B3FA0.toInt(),
        rippleColor = 0x407B3FA0.toInt(),
        glideStrokeColor = 0xFF7B3FA0.toInt(),
        glideGlowColor = 0x337B3FA0.toInt(),
        isDark = false,
        category = ThemeCategory.AESTHETIC,
        surfaceStyle = KeySurfaceStyle.CLAYMORPHIC,
        cornerRadiusScale = 1.4f,
        pressEffect = PressEffect.JELLY_SQUASH,
        keyShadowDp = 2f,
    )

    val THEME_RIPPLE_POND = KeyboardTheme(
        id = ID_RIPPLE_POND,
        nameBengali = "রিপল পন্ড",
        nameEnglish = "Ripple Pond",
        backgroundColor = 0xFF9EDDF0.toInt(),
        bgGradStart = 0xFFD4F3FB.toInt(),
        bgGradEnd = 0xFF74C7E5.toInt(),
        bgGradAngle = 155f,
        keyNormalColor = 0x5EFFFFFF.toInt(),
        keyShiftColor = 0x76E6F9FF.toInt(),
        keySpaceColor = 0x66FFFFFF.toInt(),
        keyHasantaColor = 0x84D2F2FC.toInt(),
        keyBorderColor = 0xAAFFFFFF.toInt(),
        labelColor = 0xFF0B2C3D.toInt(),
        labelDimColor = 0xFF28586E.toInt(),
        accentColor = 0xFF0369A1.toInt(),
        rippleColor = 0x44FFFFFF.toInt(),
        glideStrokeColor = 0xFFFFFFFF.toInt(),
        glideGlowColor = 0x440EA5E9.toInt(),
        isDark = false,
        surfaceStyle = KeySurfaceStyle.FROSTED_GLASS,
        pressEffectsMask = PressEffect.WATER_RIPPLES.bit or PressEffect.GLASS_GLINT.bit or PressEffect.DEPTH_PARALLAX.bit,
        cornerRadiusScale = 1.2f,
        borderWidthDp = 0.85f,
        hapticDurationMs = 8,
        category = ThemeCategory.GLASS_GRADIENT,
        keyShadowDp = 1.1f,
    )

    val THEME_LENGTH_METER = KeyboardTheme(
        id = ID_LENGTH_METER,
        nameBengali = "লেন্থ মিটার",
        nameEnglish = "Length Meter",
        backgroundColor = 0xFFE8E1D5.toInt(),
        keyNormalColor = 0xFFFFFFFF.toInt(),
        keyShiftColor = 0xFFD9D0C1.toInt(),
        keySpaceColor = 0xFFFFFFFF.toInt(),
        keyHasantaColor = 0xFFD9D0C1.toInt(),
        keyBorderColor = 0x26000000.toInt(),
        labelColor = 0xFF222222.toInt(),
        labelDimColor = 0xFF555555.toInt(),
        accentColor = 0xFFC88719.toInt(),
        rippleColor = 0x33F2B84B.toInt(),
        glideStrokeColor = 0xFFC88719.toInt(),
        glideGlowColor = 0x33F2B84B.toInt(),
        isDark = false,
        category = ThemeCategory.CLASSIC,
        cornerRadiusScale = 0.6f,
        pressEffect = PressEffect.LENGTH_METER,
        keyShadowDp = 1.5f,
    )

    // ── Lightweight Creative & Utility Pack ──────────────────────────────────

    val THEME_CHALK_TRAIL = KeyboardTheme(
        id = ID_CHALK_TRAIL,
        nameBengali = "চক ট্রেইল",
        nameEnglish = "Chalk Trail",
        backgroundColor = 0xFF1D332B.toInt(),
        keyNormalColor = 0xFF2A453B.toInt(),
        keyShiftColor = 0xFF223930.toInt(),
        keySpaceColor = 0xFF2A453B.toInt(),
        keyHasantaColor = 0xFF223930.toInt(),
        keyBorderColor = 0x38E2F1E8.toInt(),
        labelColor = 0xFFF3F8F5.toInt(),
        labelDimColor = 0xFFB8CDC2.toInt(),
        accentColor = 0xFFF4D35E.toInt(),
        rippleColor = 0x40F4D35E.toInt(),
        glideStrokeColor = 0xFFF4D35E.toInt(),
        glideGlowColor = 0x33F4D35E.toInt(),
        isDark = true,
        category = ThemeCategory.CONTRAST_NATURE,
        pressEffect = PressEffect.KEY_TRAIL,
        keyShadowDp = 1.5f,
    )

    val THEME_TYPING_HEATMAP = KeyboardTheme(
        id = ID_TYPING_HEATMAP,
        nameBengali = "টাইপিং হিটম্যাপ",
        nameEnglish = "Typing Heatmap",
        backgroundColor = 0xFFEBE4D9.toInt(),
        keyNormalColor = 0xFFFFFFFF.toInt(),
        keyShiftColor = 0xFFDAD1C4.toInt(),
        keySpaceColor = 0xFFFFFFFF.toInt(),
        keyHasantaColor = 0xFFDAD1C4.toInt(),
        keyBorderColor = 0x24000000.toInt(),
        labelColor = 0xFF1F2429.toInt(),
        labelDimColor = 0xFF525A63.toInt(),
        accentColor = 0xFFD9534F.toInt(),
        rippleColor = 0x33F59E0B.toInt(),
        glideStrokeColor = 0xFFD9534F.toInt(),
        glideGlowColor = 0x33F59E0B.toInt(),
        isDark = false,
        category = ThemeCategory.CLASSIC,
        pressEffect = PressEffect.HEATMAP,
        keyShadowDp = 1.5f,
    )

    val THEME_KINTSUGI = KeyboardTheme(
        id = ID_KINTSUGI,
        nameBengali = "কিন্টসুগি",
        nameEnglish = "Kintsugi",
        backgroundColor = 0xFF151618.toInt(),
        keyNormalColor = 0xFF232528.toInt(),
        keyShiftColor = 0xFF33291E.toInt(),
        keySpaceColor = 0xFF232528.toInt(),
        keyHasantaColor = 0xFF33291E.toInt(),
        keyBorderColor = 0x45D4AF37.toInt(),
        labelColor = 0xFFF5F1E6.toInt(),
        labelDimColor = 0xFFC0B69C.toInt(),
        accentColor = 0xFFE5BE56.toInt(),
        rippleColor = 0x55E5BE56.toInt(),
        glideStrokeColor = 0xFFE5BE56.toInt(),
        glideGlowColor = 0x40E5BE56.toInt(),
        isDark = true,
        category = ThemeCategory.MATERIALS,
        surfaceStyle = KeySurfaceStyle.KINTSUGI,
        pressEffect = PressEffect.GOLD_SEAM_FLASH,
        keyShadowDp = 2f,
    )

    val THEME_TINY_CITY = KeyboardTheme(
        id = ID_TINY_CITY,
        nameBengali = "টাইনি সিটি",
        nameEnglish = "Tiny City",
        backgroundColor = 0xFF191D3A.toInt(),
        keyNormalColor = 0xFF2A315A.toInt(),
        keyShiftColor = 0xFF3A4175.toInt(),
        keySpaceColor = 0xFF2A315A.toInt(),
        keyHasantaColor = 0xFF3A4175.toInt(),
        keyBorderColor = 0x38FCD34D.toInt(),
        labelColor = 0xFFF8FAFC.toInt(),
        labelDimColor = 0xFFC7D2FE.toInt(),
        accentColor = 0xFFFCD34D.toInt(),
        rippleColor = 0x44FCD34D.toInt(),
        glideStrokeColor = 0xFFFCD34D.toInt(),
        glideGlowColor = 0x33FCD34D.toInt(),
        isDark = true,
        category = ThemeCategory.AESTHETIC,
        surfaceStyle = KeySurfaceStyle.TINY_CITY,
        keyShadowDp = 2f,
    )

    val THEME_WIND_DOWN = KeyboardTheme(
        id = ID_WIND_DOWN,
        nameBengali = "উইন্ড ডাউন",
        nameEnglish = "Wind Down",
        backgroundColor = 0xFF161822.toInt(),
        keyNormalColor = 0xFF232635.toInt(),
        keyShiftColor = 0xFF1C1F2C.toInt(),
        keySpaceColor = 0xFF232635.toInt(),
        keyHasantaColor = 0xFF1C1F2C.toInt(),
        keyBorderColor = 0x28F6AD55.toInt(),
        labelColor = 0xFFF3E9DC.toInt(),
        labelDimColor = 0xFFB8A99A.toInt(),
        accentColor = 0xFFED8936.toInt(),
        rippleColor = 0x33ED8936.toInt(),
        glideStrokeColor = 0xFFED8936.toInt(),
        glideGlowColor = 0x26ED8936.toInt(),
        isDark = true,
        category = ThemeCategory.CONTRAST_NATURE,
        keyShadowDp = 1f,
    )

    // ── Optional Showcase Pack (Reactive, Zero-Alloc, Calm at Rest) ──────────

    val THEME_GROW_GARDEN = KeyboardTheme(
        id = ID_GROW_GARDEN,
        nameBengali = "গ্রো আ গার্ডেন",
        nameEnglish = "Grow a Garden",
        backgroundColor = 0xFFEAF6E6.toInt(),
        keyNormalColor = 0xFFFFFFFF.toInt(),
        keyShiftColor = 0xFF3E7A46.toInt(),
        keySpaceColor = 0xFFFFFFFF.toInt(),
        keyHasantaColor = 0xFF3E7A46.toInt(),
        keyBorderColor = 0x263E7A46.toInt(),
        labelColor = 0xFF1F3B22.toInt(),
        labelDimColor = 0xFF456949.toInt(),
        accentColor = 0xFF3E7A46.toInt(),
        rippleColor = 0x333E7A46.toInt(),
        glideStrokeColor = 0xFF3E7A46.toInt(),
        glideGlowColor = 0x263E7A46.toInt(),
        isDark = false,
        category = ThemeCategory.CONTRAST_NATURE,
        surfaceStyle = KeySurfaceStyle.GARDEN_BLOOM,
        cornerRadiusScale = 1.25f,
        keyShadowDp = 1.5f,
    )

    val THEME_CLOCKWORK = KeyboardTheme(
        id = ID_CLOCKWORK,
        nameBengali = "ক্লকওয়ার্ক",
        nameEnglish = "Clockwork",
        backgroundColor = 0xFF2B1D12.toInt(),
        keyNormalColor = 0xFF46301E.toInt(),
        keyShiftColor = 0xFF5D4028.toInt(),
        keySpaceColor = 0xFF46301E.toInt(),
        keyHasantaColor = 0xFF5D4028.toInt(),
        keyBorderColor = 0x55C9973E.toInt(),
        labelColor = 0xFFF7EBD2.toInt(),
        labelDimColor = 0xFFCDB996.toInt(),
        accentColor = 0xFFE0B354.toInt(),
        rippleColor = 0x44E0B354.toInt(),
        glideStrokeColor = 0xFFE0B354.toInt(),
        glideGlowColor = 0x33E0B354.toInt(),
        isDark = true,
        category = ThemeCategory.MATERIALS,
        surfaceStyle = KeySurfaceStyle.CLOCKWORK,
        cornerRadiusScale = 1.15f,
        keyShadowDp = 2f,
    )

    val THEME_DEEP_SEA = KeyboardTheme(
        id = ID_DEEP_SEA,
        nameBengali = "ডিপ সি",
        nameEnglish = "Deep Sea",
        backgroundColor = 0xFF04141F.toInt(),
        keyNormalColor = 0xFF0B293C.toInt(),
        keyShiftColor = 0xFF103A52.toInt(),
        keySpaceColor = 0xFF0B293C.toInt(),
        keyHasantaColor = 0xFF103A52.toInt(),
        keyBorderColor = 0x3838BDF8.toInt(),
        labelColor = 0xFFE6F6FF.toInt(),
        labelDimColor = 0xFF9ACCE6.toInt(),
        accentColor = 0xFF22D3EE.toInt(),
        rippleColor = 0x6622D3EE.toInt(),
        glideStrokeColor = 0xFF22D3EE.toInt(),
        glideGlowColor = 0x4422D3EE.toInt(),
        isDark = true,
        isRgbChroma = true,
        chromaMode = ChromaMode.REACTIVE_RIPPLE,
        rippleStyle = RippleStyle.BEHIND_KEY_WAVE,
        rippleDurationMs = 520,
        rippleHueStep = 24f,
        category = ThemeCategory.RGB_CHROMA,
    )

    // ── Dark Variants of Signature Light Themes ──────────────────────────────

    val THEME_JELLY_KEYS_DARK = KeyboardTheme(
        id = ID_JELLY_KEYS_DARK,
        nameBengali = "জেলি কিজ ডার্ক",
        nameEnglish = "Jelly Keys Dark",
        backgroundColor = 0xFF1C1026.toInt(),
        keyNormalColor = 0xFF3A1F4F.toInt(),
        keyShiftColor = 0xFF234257.toInt(),
        keySpaceColor = 0xFF3A1F4F.toInt(),
        keyHasantaColor = 0xFF234257.toInt(),
        keyBorderColor = 0x45F472B6.toInt(),
        labelColor = 0xFFFBEBFF.toInt(),
        labelDimColor = 0xFFD8B8E6.toInt(),
        accentColor = 0xFFF472B6.toInt(),
        rippleColor = 0x40F472B6.toInt(),
        glideStrokeColor = 0xFFF472B6.toInt(),
        glideGlowColor = 0x33F472B6.toInt(),
        isDark = true,
        category = ThemeCategory.AESTHETIC,
        surfaceStyle = KeySurfaceStyle.CLAYMORPHIC,
        cornerRadiusScale = 1.4f,
        pressEffect = PressEffect.JELLY_SQUASH,
        keyShadowDp = 2f,
    )

    val THEME_LENGTH_METER_DARK = KeyboardTheme(
        id = ID_LENGTH_METER_DARK,
        nameBengali = "লেন্থ মিটার ডার্ক",
        nameEnglish = "Length Meter Dark",
        backgroundColor = 0xFF181614.toInt(),
        keyNormalColor = 0xFF262320.toInt(),
        keyShiftColor = 0xFF35302B.toInt(),
        keySpaceColor = 0xFF262320.toInt(),
        keyHasantaColor = 0xFF35302B.toInt(),
        keyBorderColor = 0x33F2B84B.toInt(),
        labelColor = 0xFFF5F0E8.toInt(),
        labelDimColor = 0xFFBDB4A6.toInt(),
        accentColor = 0xFFF2B84B.toInt(),
        rippleColor = 0x33F2B84B.toInt(),
        glideStrokeColor = 0xFFF2B84B.toInt(),
        glideGlowColor = 0x33F2B84B.toInt(),
        isDark = true,
        category = ThemeCategory.CLASSIC,
        cornerRadiusScale = 0.6f,
        pressEffect = PressEffect.LENGTH_METER,
        keyShadowDp = 1.5f,
    )

    val THEME_TYPING_HEATMAP_DARK = KeyboardTheme(
        id = ID_TYPING_HEATMAP_DARK,
        nameBengali = "টাইপিং হিটম্যাপ ডার্ক",
        nameEnglish = "Typing Heatmap Dark",
        backgroundColor = 0xFF12151B.toInt(),
        keyNormalColor = 0xFF1E232D.toInt(),
        keyShiftColor = 0xFF282F3C.toInt(),
        keySpaceColor = 0xFF1E232D.toInt(),
        keyHasantaColor = 0xFF282F3C.toInt(),
        keyBorderColor = 0x2FFFFFFF,
        labelColor = 0xFFEDF1F7.toInt(),
        labelDimColor = 0xFFA5B0C2.toInt(),
        accentColor = 0xFFF59E0B.toInt(),
        rippleColor = 0x33F59E0B.toInt(),
        glideStrokeColor = 0xFFF59E0B.toInt(),
        glideGlowColor = 0x33F59E0B.toInt(),
        isDark = true,
        category = ThemeCategory.CLASSIC,
        pressEffect = PressEffect.HEATMAP,
        keyShadowDp = 1.5f,
    )

    val THEME_GROW_GARDEN_NIGHT = KeyboardTheme(
        id = ID_GROW_GARDEN_NIGHT,
        nameBengali = "গার্ডেন নাইট",
        nameEnglish = "Grow a Garden Night",
        backgroundColor = 0xFF0E1D13.toInt(),
        keyNormalColor = 0xFF1A3222.toInt(),
        keyShiftColor = 0xFF254A31.toInt(),
        keySpaceColor = 0xFF1A3222.toInt(),
        keyHasantaColor = 0xFF254A31.toInt(),
        keyBorderColor = 0x386EE7B7.toInt(),
        labelColor = 0xFFE9F7EC.toInt(),
        labelDimColor = 0xFFA7D4B3.toInt(),
        accentColor = 0xFF6EE7B7.toInt(),
        rippleColor = 0x336EE7B7.toInt(),
        glideStrokeColor = 0xFF6EE7B7.toInt(),
        glideGlowColor = 0x266EE7B7.toInt(),
        isDark = true,
        category = ThemeCategory.CONTRAST_NATURE,
        surfaceStyle = KeySurfaceStyle.GARDEN_BLOOM,
        cornerRadiusScale = 1.25f,
        keyShadowDp = 1.5f,
    )

    val THEME_ASTRAL_MIRAGE = KeyboardTheme(
        id = ID_ASTRAL_MIRAGE,
        nameBengali = "অ্যাস্ট্রাল মিরাজ",
        nameEnglish = "Astral Mirage",
        backgroundColor = 0xFFFEFFFF.toInt(),
        keyNormalColor = 0xFF13161E.toInt(),
        keyShiftColor = 0xFF1A1F2B.toInt(),
        keySpaceColor = 0xFF181C26.toInt(),
        keyHasantaColor = 0xFF1E2433.toInt(),
        keyBorderColor = 0x33000000.toInt(),
        labelColor = 0xFFF8FAFC.toInt(),
        labelDimColor = 0xFF94A3B8.toInt(),
        accentColor = 0xFF1E2433.toInt(),
        rippleColor = 0x4038BDF8.toInt(),
        glideStrokeColor = 0xFF38BDF8.toInt(),
        glideGlowColor = 0x4038BDF8.toInt(),
        isDark = false,
        category = ThemeCategory.CONTRAST_NATURE,
        keyShadowDp = 2f,
        stripBgColor = 0xFFEEF2F6.toInt(),
        stripTextColor = 0xFF13161E.toInt(),
        stripAccentColor = 0xFF334155.toInt(),
    )

    val THEME_BLUE_HYDRANGEA = KeyboardTheme(
        id = ID_BLUE_HYDRANGEA,
        nameBengali = "ব্লু হাইড্রেঞ্জিয়া",
        nameEnglish = "Blue Hydrangea",
        backgroundColor = 0xFFE3E2E6.toInt(),
        keyNormalColor = 0xFFFFFFFF.toInt(),
        keyShiftColor = 0xFFBEC6DC.toInt(),
        keySpaceColor = 0xFFFFFFFF.toInt(),
        keyHasantaColor = 0xFFD2DCEF.toInt(),
        keyBorderColor = 0x223B4B6B.toInt(),
        labelColor = 0xFF1E293B.toInt(),
        labelDimColor = 0xFF475569.toInt(),
        accentColor = 0xFF6B93E8.toInt(),
        rippleColor = 0x336B93E8.toInt(),
        glideStrokeColor = 0xFF4F7AD9.toInt(),
        glideGlowColor = 0x336B93E8.toInt(),
        isDark = false,
        category = ThemeCategory.AESTHETIC,
        keyShadowDp = 1.8f,
    )

    val THEME_COBALT_DEPTH = KeyboardTheme(
        id = ID_COBALT_DEPTH,
        nameBengali = "কোবাল্ট ডেপথ",
        nameEnglish = "Cobalt Depth",
        backgroundColor = 0xFF1B5294.toInt(),
        keyNormalColor = 0xFF2868B0.toInt(),
        keyShiftColor = 0xFF1F5899.toInt(),
        keySpaceColor = 0xFF2663A8.toInt(),
        keyHasantaColor = 0xFF17457D.toInt(),
        keyBorderColor = 0x28FFFFFF.toInt(),
        labelColor = 0xFFFFFFFF.toInt(),
        labelDimColor = 0xFFDBEAFE.toInt(),
        accentColor = 0xFF34A4FD.toInt(),
        rippleColor = 0x40FFFFFF.toInt(),
        glideStrokeColor = 0xFF93C5FD.toInt(),
        glideGlowColor = 0x5093C5FD.toInt(),
        isDark = true,
        category = ThemeCategory.CLASSIC,
        keyShadowDp = 1.6f,
    )

    val THEME_OCEANIC_TEAL = KeyboardTheme(
        id = ID_OCEANIC_TEAL,
        nameBengali = "ওশানিক টিল",
        nameEnglish = "Oceanic Teal",
        backgroundColor = 0xFF065E53.toInt(),
        keyNormalColor = 0xFF1A6F64.toInt(),
        keyShiftColor = 0xFF0E6257.toInt(),
        keySpaceColor = 0xFF186B60.toInt(),
        keyHasantaColor = 0xFF084F46.toInt(),
        keyBorderColor = 0x28FFFFFF.toInt(),
        labelColor = 0xFFFFFFFF.toInt(),
        labelDimColor = 0xFFCCFBF1.toInt(),
        accentColor = 0xFF24A89B.toInt(),
        rippleColor = 0x40FFFFFF.toInt(),
        glideStrokeColor = 0xFF5EEAD4.toInt(),
        glideGlowColor = 0x505EEAD4.toInt(),
        isDark = true,
        category = ThemeCategory.CONTRAST_NATURE,
        keyShadowDp = 1.6f,
    )

    // ── Motion-Reactive Showcase Themes (Gyroscope / Accelerometer) ──────────

    val THEME_TIDE_GLASS = KeyboardTheme(
        id = ID_TIDE_GLASS,
        nameBengali = "টাইড গ্লাস",
        nameEnglish = "Tide Glass",
        backgroundColor = 0xFF071318.toInt(),
        bgGradStart = 0xFF041016.toInt(),
        bgGradEnd = 0xFF0E2934.toInt(),
        bgGradAngle = 135f,
        keyNormalColor = 0x8A0F242C.toInt(),
        keyShiftColor = 0xA013303B.toInt(),
        keySpaceColor = 0x900E222A.toInt(),
        keyHasantaColor = 0xA8163A46.toInt(),
        keyBorderColor = 0x3367E8F9.toInt(),
        labelColor = 0xFFECFEFF.toInt(),
        labelDimColor = 0xFF99F6E4.toInt(),
        accentColor = 0xFF22D3EE.toInt(),
        rippleColor = 0x4422D3EE.toInt(),
        glideStrokeColor = 0xFF22D3EE.toInt(),
        glideGlowColor = 0x5506B6D4.toInt(),
        isDark = true,
        surfaceStyle = KeySurfaceStyle.FROSTED_GLASS,
        pressEffectsMask = PressEffect.LIQUID_FLUID.bit or PressEffect.GLASS_GLINT.bit,
        cornerRadiusScale = 1.15f,
        borderWidthDp = 0.8f,
        category = ThemeCategory.GLASS_GRADIENT,
        keyShadowDp = 1.2f,
    )

    val THEME_AMBER_VIAL = KeyboardTheme(
        id = ID_AMBER_VIAL,
        nameBengali = "অ্যাম্বার ভায়াল",
        nameEnglish = "Amber Vial",
        backgroundColor = 0xFF140D08.toInt(),
        bgGradStart = 0xFF120B07.toInt(),
        bgGradEnd = 0xFF26170C.toInt(),
        bgGradAngle = 145f,
        keyNormalColor = 0x94241710.toInt(),
        keyShiftColor = 0xAA301E13.toInt(),
        keySpaceColor = 0x9A261810.toInt(),
        keyHasantaColor = 0xB03C2415.toInt(),
        keyBorderColor = 0x38F59E0B.toInt(),
        labelColor = 0xFFFFFBEB.toInt(),
        labelDimColor = 0xFFFDE68A.toInt(),
        accentColor = 0xFFF59E0B.toInt(),
        rippleColor = 0x44F59E0B.toInt(),
        glideStrokeColor = 0xFFFBBF24.toInt(),
        glideGlowColor = 0x55D97706.toInt(),
        isDark = true,
        surfaceStyle = KeySurfaceStyle.FROSTED_GLASS,
        pressEffectsMask = PressEffect.LIQUID_FLUID.bit or PressEffect.DEPTH_PARALLAX.bit,
        cornerRadiusScale = 1.1f,
        borderWidthDp = 0.8f,
        category = ThemeCategory.GLASS_GRADIENT,
        keyShadowDp = 1.4f,
    )

    val THEME_HOLO_OBSIDIAN = KeyboardTheme(
        id = ID_HOLO_OBSIDIAN,
        nameBengali = "হলো অবসিডিয়ান",
        nameEnglish = "Holo Obsidian",
        backgroundColor = 0xFF000000.toInt(),
        keyNormalColor = 0xFF0E0F13.toInt(),
        keyShiftColor = 0xFF15171E.toInt(),
        keySpaceColor = 0xFF0F1116.toInt(),
        keyHasantaColor = 0xFF191B24.toInt(),
        keyBorderColor = 0x26FFFFFF.toInt(),
        labelColor = 0xFFF8FAFC.toInt(),
        labelDimColor = 0xFF94A3B8.toInt(),
        accentColor = 0xFF38BDF8.toInt(),
        rippleColor = 0x40A78BFA.toInt(),
        glideStrokeColor = 0xFF818CF8.toInt(),
        glideGlowColor = 0x5038BDF8.toInt(),
        isDark = true,
        isFlat = true,
        pressEffectsMask = PressEffect.PRISM_FOIL.bit or PressEffect.GLASS_GLINT.bit,
        borderWidthDp = 0.9f,
        category = ThemeCategory.RGB_CHROMA,
        stripShowHairline = true,
    )

    val THEME_SUNLIT_PRISM = KeyboardTheme(
        id = ID_SUNLIT_PRISM,
        nameBengali = "সানলিট প্রিজম",
        nameEnglish = "Sunlit Prism",
        backgroundColor = 0xFFF1F5F9.toInt(),
        bgGradStart = 0xFFF8FAFC.toInt(),
        bgGradEnd = 0xFFE0F2FE.toInt(),
        bgGradAngle = 125f,
        keyNormalColor = 0xCCFFFFFF.toInt(),
        keyShiftColor = 0xC8E2E8F0.toInt(),
        keySpaceColor = 0xD8FFFFFF.toInt(),
        keyHasantaColor = 0xCCE0F2FE.toInt(),
        keyBorderColor = 0x220F172A.toInt(),
        labelColor = 0xFF0F172A.toInt(),
        labelDimColor = 0xFF475569.toInt(),
        accentColor = 0xFF0369A1.toInt(),
        rippleColor = 0x2E0369A1.toInt(),
        glideStrokeColor = 0xFF0369A1.toInt(),
        glideGlowColor = 0x3538BDF8.toInt(),
        isDark = false,
        surfaceStyle = KeySurfaceStyle.FROSTED_GLASS,
        pressEffectsMask = PressEffect.GLASS_GLINT.bit or PressEffect.DEPTH_PARALLAX.bit,
        cornerRadiusScale = 1.1f,
        borderWidthDp = 0.6f,
        category = ThemeCategory.GLASS_GRADIENT,
        keyShadowDp = 1.2f,
    )

    val THEME_SAKURA_SNOWGLOBE = KeyboardTheme(
        id = ID_SAKURA_SNOWGLOBE,
        nameBengali = "সাকুরা স্নোগ্লোব",
        nameEnglish = "Sakura Snowglobe",
        backgroundColor = 0xFF1F1624.toInt(),
        bgGradStart = 0xFF1B1320.toInt(),
        bgGradEnd = 0xFF332036.toInt(),
        bgGradAngle = 160f,
        keyNormalColor = 0x992C1E31.toInt(),
        keyShiftColor = 0xAD39263F.toInt(),
        keySpaceColor = 0xA02F2034.toInt(),
        keyHasantaColor = 0xB4432944.toInt(),
        keyBorderColor = 0x30F9A8D4.toInt(),
        labelColor = 0xFFFDF2F8.toInt(),
        labelDimColor = 0xFFFBCFE8.toInt(),
        accentColor = 0xFFF472B6.toInt(),
        rippleColor = 0x44F472B6.toInt(),
        glideStrokeColor = 0xFFF9A8D4.toInt(),
        glideGlowColor = 0x55F472B6.toInt(),
        isDark = true,
        surfaceStyle = KeySurfaceStyle.FROSTED_GLASS,
        pressEffectsMask = PressEffect.DRIFT_PARTICLES.bit or PressEffect.GLASS_GLINT.bit,
        cornerRadiusScale = 1.15f,
        borderWidthDp = 0.7f,
        category = ThemeCategory.GLASS_GRADIENT,
        keyShadowDp = 1.0f,
    )

    val THEME_EMBER_FORGE = KeyboardTheme(
        id = ID_EMBER_FORGE,
        nameBengali = "এম্বার ফোর্জ",
        nameEnglish = "Ember Forge",
        backgroundColor = 0xFF0E0907.toInt(),
        bgGradStart = 0xFF0B0706.toInt(),
        bgGradEnd = 0xFF331105.toInt(),
        bgGradAngle = 180f,
        keyNormalColor = 0x8A1D130E.toInt(),
        keyShiftColor = 0xA82B1910.toInt(),
        keySpaceColor = 0x921B120E.toInt(),
        keyHasantaColor = 0xB8421D0C.toInt(),
        keyBorderColor = 0x48FB923C.toInt(),
        labelColor = 0xFFFFF7ED.toInt(),
        labelDimColor = 0xFFFDBA74.toInt(),
        accentColor = 0xFFF97316.toInt(),
        rippleColor = 0x55FBBF24.toInt(),
        glideStrokeColor = 0xFFFBBF24.toInt(),
        glideGlowColor = 0x66EA580C.toInt(),
        isDark = true,
        surfaceStyle = KeySurfaceStyle.FROSTED_GLASS,
        pressEffectsMask = PressEffect.FIRE_GLOW.bit or PressEffect.KEY_TILT.bit,
        cornerRadiusScale = 1.08f,
        borderWidthDp = 0.8f,
        category = ThemeCategory.CONTRAST_NATURE,
        keyShadowDp = 1.4f,
    )

    val THEME_CLEAR_GLASS = KeyboardTheme(
        id = ID_CLEAR_GLASS,
        nameBengali = "ক্লিয়ার গ্লাস",
        nameEnglish = "Clear Glass",
        backgroundColor = 0xFFE8EEF5.toInt(),
        bgGradStart = 0xFFF4F7FB.toInt(),
        bgGradEnd = 0xFFDCE5F0.toInt(),
        bgGradAngle = 145f,
        keyNormalColor = 0xAAFFFFFF.toInt(),
        keyShiftColor = 0xB8E8EEF5.toInt(),
        keySpaceColor = 0xBAFFFFFF.toInt(),
        keyHasantaColor = 0xB8D8E2EE.toInt(),
        keyBorderColor = 0x52FFFFFF.toInt(),
        labelColor = 0xFF0F172A.toInt(),
        labelDimColor = 0xFF475569.toInt(),
        accentColor = 0xFF0F172A.toInt(),
        rippleColor = 0x220F172A.toInt(),
        glideStrokeColor = 0xFF334155.toInt(),
        glideGlowColor = 0x280F172A.toInt(),
        isDark = false,
        surfaceStyle = KeySurfaceStyle.FROSTED_GLASS,
        pressEffectsMask = PressEffect.GLASS_GLINT.bit or PressEffect.DEPTH_PARALLAX.bit,
        cornerRadiusScale = 1.12f,
        borderWidthDp = 0.75f,
        category = ThemeCategory.GLASS_GRADIENT,
        keyShadowDp = 1.0f,
    )

    val THEME_SMOKED_GLASS = KeyboardTheme(
        id = ID_SMOKED_GLASS,
        nameBengali = "স্মোকড গ্লাস",
        nameEnglish = "Smoked Glass",
        backgroundColor = 0xFF0B0D12.toInt(),
        bgGradStart = 0xFF0F131A.toInt(),
        bgGradEnd = 0xFF06070A.toInt(),
        bgGradAngle = 155f,
        keyNormalColor = 0x5E1F242D.toInt(),
        keyShiftColor = 0x752B313C.toInt(),
        keySpaceColor = 0x66222832.toInt(),
        keyHasantaColor = 0x80323946.toInt(),
        keyBorderColor = 0x36FFFFFF.toInt(),
        labelColor = 0xFFF8FAFC.toInt(),
        labelDimColor = 0xFFCBD5E1.toInt(),
        accentColor = 0xFFE2E8F0.toInt(),
        rippleColor = 0x2AFFFFFF.toInt(),
        glideStrokeColor = 0xFFE2E8F0.toInt(),
        glideGlowColor = 0x33FFFFFF.toInt(),
        isDark = true,
        surfaceStyle = KeySurfaceStyle.FROSTED_GLASS,
        pressEffectsMask = PressEffect.GLASS_GLINT.bit or PressEffect.DEPTH_PARALLAX.bit,
        cornerRadiusScale = 1.12f,
        borderWidthDp = 0.75f,
        category = ThemeCategory.GLASS_GRADIENT,
        keyShadowDp = 1.2f,
    )

    val THEME_WATER_GLASS = KeyboardTheme(
        id = ID_WATER_GLASS,
        nameBengali = "ওয়াটার গ্লাস",
        nameEnglish = "Water Glass",
        backgroundColor = 0xFFE6F0F8.toInt(),
        bgGradStart = 0xFFF5F9FD.toInt(),
        bgGradEnd = 0xFFD6E6F4.toInt(),
        bgGradAngle = 150f,
        keyNormalColor = 0xA8FFFFFF.toInt(),
        keyShiftColor = 0xB8E2ECF5.toInt(),
        keySpaceColor = 0xBAFFFFFF.toInt(),
        keyHasantaColor = 0xB8D4E4F2.toInt(),
        keyBorderColor = 0x62FFFFFF.toInt(),
        labelColor = 0xFF0F172A.toInt(),
        labelDimColor = 0xFF475569.toInt(),
        accentColor = 0xFF38BDF8.toInt(),
        rippleColor = 0x2A38BDF8.toInt(),
        glideStrokeColor = 0xFF0EA5E9.toInt(),
        glideGlowColor = 0x3338BDF8.toInt(),
        isDark = false,
        surfaceStyle = KeySurfaceStyle.FROSTED_GLASS,
        pressEffectsMask = PressEffect.LIQUID_FLUID.bit or PressEffect.GLASS_GLINT.bit or PressEffect.DEPTH_PARALLAX.bit,
        cornerRadiusScale = 1.15f,
        borderWidthDp = 0.75f,
        category = ThemeCategory.GLASS_GRADIENT,
        keyShadowDp = 1.0f,
    )

    val THEME_SHAKE_JELLY = KeyboardTheme(
        id = ID_SHAKE_JELLY,
        nameBengali = "শেক জেলি",
        nameEnglish = "Shake Jelly",
        backgroundColor = 0xFFEAF6F2.toInt(),
        bgGradStart = 0xFFF2FAF7.toInt(),
        bgGradEnd = 0xFFDCEEE7.toInt(),
        bgGradAngle = 145f,
        keyNormalColor = 0xFFFFFFFF.toInt(),
        keyShiftColor = 0xFFD6EAE3.toInt(),
        keySpaceColor = 0xFFFFFFFF.toInt(),
        keyHasantaColor = 0xFFFFE1D6.toInt(),
        keyBorderColor = 0x180F172A.toInt(),
        labelColor = 0xFF134E4A.toInt(),
        labelDimColor = 0xFF475569.toInt(),
        accentColor = 0xFFFF6B6B.toInt(),
        rippleColor = 0x33FF6B6B.toInt(),
        glideStrokeColor = 0xFFFF6B6B.toInt(),
        glideGlowColor = 0x44FF6B6B.toInt(),
        isDark = false,
        surfaceStyle = KeySurfaceStyle.CLAYMORPHIC,
        pressEffectsMask = PressEffect.SHAKE_JIGGLE.bit or PressEffect.JELLY_SQUASH.bit,
        cornerRadiusScale = 1.25f,
        category = ThemeCategory.AESTHETIC,
        keyShadowDp = 1.6f,
    )

    val THEME_NIGHT_LAMP = KeyboardTheme(
        id = ID_NIGHT_LAMP,
        nameBengali = "নাইট ল্যাম্প",
        nameEnglish = "Night Lamp",
        backgroundColor = 0xFF0E0D0B.toInt(),
        keyNormalColor = 0xFF191714.toInt(),
        keyShiftColor = 0xFF211E1A.toInt(),
        keySpaceColor = 0xFF1B1815.toInt(),
        keyHasantaColor = 0xFF2A241B.toInt(),
        keyBorderColor = 0x22FFE7B8.toInt(),
        labelColor = 0xFFFDF8EE.toInt(),
        labelDimColor = 0xFFC8BCA6.toInt(),
        accentColor = 0xFFE5B567.toInt(),
        rippleColor = 0x33FFE7B8.toInt(),
        glideStrokeColor = 0xFFE5B567.toInt(),
        glideGlowColor = 0x44E5B567.toInt(),
        isDark = true,
        isFlat = true,
        pressEffectsMask = PressEffect.FOCUS_LAMP.bit,
        hapticDurationMs = 7,
        category = ThemeCategory.AESTHETIC,
        stripShowHairline = true,
    )

    val THEME_RAINY_WINDOW = KeyboardTheme(
        id = ID_RAINY_WINDOW,
        nameBengali = "বৃষ্টির জানালা",
        nameEnglish = "Rainy Window",
        backgroundColor = 0xFF111820.toInt(),
        bgGradStart = 0xFF0E141C.toInt(),
        bgGradEnd = 0xFF1B2836.toInt(),
        bgGradAngle = 155f,
        keyNormalColor = 0x6E1F2A36.toInt(),
        keyShiftColor = 0x82283544.toInt(),
        keySpaceColor = 0x76212C38.toInt(),
        keyHasantaColor = 0x8A2F3F52.toInt(),
        keyBorderColor = 0x36CBE5FF.toInt(),
        labelColor = 0xFFF1F5F9.toInt(),
        labelDimColor = 0xFFCBD5E1.toInt(),
        accentColor = 0xFF7DD3FC.toInt(),
        rippleColor = 0x387DD3FC.toInt(),
        glideStrokeColor = 0xFF7DD3FC.toInt(),
        glideGlowColor = 0x4438BDF8.toInt(),
        isDark = true,
        surfaceStyle = KeySurfaceStyle.FROSTED_GLASS,
        pressEffectsMask = PressEffect.RAIN_ON_GLASS.bit or PressEffect.GLASS_GLINT.bit or PressEffect.DEPTH_PARALLAX.bit,
        cornerRadiusScale = 1.12f,
        borderWidthDp = 0.75f,
        hapticDurationMs = 8,
        category = ThemeCategory.GLASS_GRADIENT,
        keyShadowDp = 1.2f,
    )

    val THEME_WATER_BASIN = KeyboardTheme(
        id = ID_WATER_BASIN,
        nameBengali = "অ্যাকোয়ারিয়াম",
        nameEnglish = "Aquarium Basin",
        backgroundColor = 0xFF0A1D29.toInt(),
        bgGradStart = 0xFF081822.toInt(),
        bgGradEnd = 0xFF0E2C3E.toInt(),
        bgGradAngle = 180f,
        keyNormalColor = 0x521C3A4C.toInt(),
        keyShiftColor = 0x6A224960.toInt(),
        keySpaceColor = 0x5C1D3E52.toInt(),
        keyHasantaColor = 0x76295670.toInt(),
        keyBorderColor = 0x3893E2FF.toInt(),
        labelColor = 0xFFF0F9FF.toInt(),
        labelDimColor = 0xFFBAE6FD.toInt(),
        accentColor = 0xFF38BDF8.toInt(),
        rippleColor = 0x3838BDF8.toInt(),
        glideStrokeColor = 0xFF7DD3FC.toInt(),
        glideGlowColor = 0x440EA5E9.toInt(),
        isDark = true,
        surfaceStyle = KeySurfaceStyle.FROSTED_GLASS,
        pressEffectsMask = PressEffect.WATER_BASIN.bit or PressEffect.GLASS_GLINT.bit or PressEffect.DEPTH_PARALLAX.bit,
        cornerRadiusScale = 1.15f,
        borderWidthDp = 0.75f,
        hapticDurationMs = 8,
        category = ThemeCategory.GLASS_GRADIENT,
        keyShadowDp = 1.2f,
    )

    // ── Curated Heritage, Tactile Physics, Reactive & Minimal Collection ─────

    val THEME_RICKSHAW_ART = KeyboardTheme(
        id = ID_RICKSHAW_ART,
        nameBengali = "রিকশা আর্ট",
        nameEnglish = "Rickshaw Art",
        backgroundColor = 0xFF064E3B.toInt(),
        bgGradStart = 0xFF047857.toInt(),
        bgGradEnd = 0xFF064E3B.toInt(),
        bgGradAngle = 135f,
        keyNormalColor = 0xFFFFFBEB.toInt(),
        keyShiftColor = 0xFFFDE68A.toInt(),
        keySpaceColor = 0xFFFFFBEB.toInt(),
        keyHasantaColor = 0xFFDC2626.toInt(),
        keyBorderColor = 0xFFEA580C.toInt(),
        labelColor = 0xFF1F2937.toInt(),
        labelDimColor = 0xFF9A3412.toInt(),
        accentColor = 0xFFFBBF24.toInt(),
        rippleColor = 0x44DC2626.toInt(),
        glideStrokeColor = 0xFFFBBF24.toInt(),
        glideGlowColor = 0x44FBBF24.toInt(),
        isDark = true,
        surfaceStyle = KeySurfaceStyle.ART_DECO,
        pressEffectsMask = PressEffect.FLORAL_CORNERS.bit,
        cornerRadiusScale = 1.05f,
        borderWidthDp = 1.1f,
        category = ThemeCategory.BENGALI_HERITAGE,
        keyShadowDp = 1.6f,
        stripBgColor = 0xFF065F46.toInt(),
        stripTextColor = 0xFFFFFBEB.toInt(),
        stripAccentColor = 0xFFFBBF24.toInt(),
    )

    val THEME_MONSOON_SHRABAN = KeyboardTheme(
        id = ID_MONSOON_SHRABAN,
        nameBengali = "বর্ষা শ্রাবণ",
        nameEnglish = "Monsoon Shraban",
        backgroundColor = 0xFF0F172A.toInt(),
        bgGradStart = 0xFF0C1A2E.toInt(),
        bgGradEnd = 0xFF1E3A5F.toInt(),
        bgGradAngle = 160f,
        keyNormalColor = 0xCC24344D.toInt(),
        keyShiftColor = 0xD41B4D6B.toInt(),
        keySpaceColor = 0xD024344D.toInt(),
        keyHasantaColor = 0xE00284C7.toInt(),
        keyBorderColor = 0x587DD3FC.toInt(),
        labelColor = 0xFFE2E8F0.toInt(),
        labelDimColor = 0xFF94A3B8.toInt(),
        accentColor = 0xFF38BDF8.toInt(),
        rippleColor = 0x3838BDF8.toInt(),
        glideStrokeColor = 0xFF38BDF8.toInt(),
        glideGlowColor = 0x3A38BDF8.toInt(),
        isDark = true,
        surfaceStyle = KeySurfaceStyle.FROSTED_GLASS,
        pressEffectsMask = PressEffect.RAIN_ON_GLASS.bit or PressEffect.GLASS_GLINT.bit,
        cornerRadiusScale = 1.12f,
        borderWidthDp = 0.75f,
        category = ThemeCategory.BENGALI_HERITAGE,
        keyShadowDp = 1.2f,
    )

    val THEME_KANTANAGAR_CLAY = KeyboardTheme(
        id = ID_KANTANAGAR_CLAY,
        nameBengali = "কান্তনগর পোড়ামাটি",
        nameEnglish = "Kantanagar Clay",
        backgroundColor = 0xFF431407.toInt(),
        bgGradStart = 0xFF7C2D12.toInt(),
        bgGradEnd = 0xFF431407.toInt(),
        bgGradAngle = 150f,
        keyNormalColor = 0xFF9A3412.toInt(),
        keyShiftColor = 0xFF7C2D12.toInt(),
        keySpaceColor = 0xFF9A3412.toInt(),
        keyHasantaColor = 0xFFB45309.toInt(),
        keyBorderColor = 0x44FCD34D.toInt(),
        labelColor = 0xFFFEF3C7.toInt(),
        labelDimColor = 0xFFFDBA74.toInt(),
        accentColor = 0xFFF59E0B.toInt(),
        rippleColor = 0x3AF59E0B.toInt(),
        glideStrokeColor = 0xFFF59E0B.toInt(),
        glideGlowColor = 0x3AF59E0B.toInt(),
        isDark = true,
        surfaceStyle = KeySurfaceStyle.MECHANICAL_KEYCAP,
        cornerRadiusScale = 0.92f,
        borderWidthDp = 0.9f,
        category = ThemeCategory.BENGALI_HERITAGE,
        keyShadowDp = 1.8f,
    )

    val THEME_JAMDANI_INDIGO_WEAVE = KeyboardTheme(
        id = ID_JAMDANI_INDIGO_WEAVE,
        nameBengali = "জামদানি বুনন",
        nameEnglish = "Jamdani Weave",
        backgroundColor = 0xFFF8F6F0.toInt(),
        keyNormalColor = 0xFFFFFFFF.toInt(),
        keyShiftColor = 0xFFE8EEF7.toInt(),
        keySpaceColor = 0xFFFFFFFF.toInt(),
        keyHasantaColor = 0xFF1E3A8A.toInt(),
        keyBorderColor = 0x261E3A8A.toInt(),
        labelColor = 0xFF0F172A.toInt(),
        labelDimColor = 0xFF475569.toInt(),
        accentColor = 0xFF1E3A8A.toInt(),
        rippleColor = 0x261E3A8A.toInt(),
        glideStrokeColor = 0xFF1E3A8A.toInt(),
        glideGlowColor = 0x281E3A8A.toInt(),
        isDark = false,
        surfaceStyle = KeySurfaceStyle.JAMDANI_WEAVE,
        cornerRadiusScale = 1.0f,
        borderWidthDp = 0.8f,
        category = ThemeCategory.BENGALI_HERITAGE,
        keyShadowDp = 0.9f,
        stripShowHairline = true,
    )

    val THEME_FERROFLUID = KeyboardTheme(
        id = ID_FERROFLUID,
        nameBengali = "ফেরোফ্লুইড",
        nameEnglish = "Ferrofluid",
        backgroundColor = 0xFF09090B.toInt(),
        keyNormalColor = 0xFF18181B.toInt(),
        keyShiftColor = 0xFF27272A.toInt(),
        keySpaceColor = 0xFF18181B.toInt(),
        keyHasantaColor = 0xFF3F3F46.toInt(),
        keyBorderColor = 0x38E4E4E7.toInt(),
        labelColor = 0xFFFAFAFA.toInt(),
        labelDimColor = 0xFFA1A1AA.toInt(),
        accentColor = 0xFFE4E4E7.toInt(),
        rippleColor = 0x38E4E4E7.toInt(),
        glideStrokeColor = 0xFFE4E4E7.toInt(),
        glideGlowColor = 0x33E4E4E7.toInt(),
        isDark = true,
        surfaceStyle = KeySurfaceStyle.LIQUID_CHROME,
        pressEffectsMask = PressEffect.FERRO_PULL.bit or PressEffect.DEPTH_PARALLAX.bit or PressEffect.GLASS_GLINT.bit or PressEffect.JELLY_SQUASH.bit,
        cornerRadiusScale = 1.18f,
        borderWidthDp = 0.8f,
        category = ThemeCategory.MATERIALS,
        keyShadowDp = 1.8f,
    )

    val THEME_HOURGLASS_DUST = KeyboardTheme(
        id = ID_HOURGLASS_DUST,
        nameBengali = "বালুঘড়ি",
        nameEnglish = "Hourglass Dust",
        backgroundColor = 0xFF241A10.toInt(),
        bgGradStart = 0xFF3A2918.toInt(),
        bgGradEnd = 0xFF1A120B.toInt(),
        bgGradAngle = 180f,
        keyNormalColor = 0xD8473320.toInt(),
        keyShiftColor = 0xDC382718.toInt(),
        keySpaceColor = 0xD8473320.toInt(),
        keyHasantaColor = 0xFFB45309.toInt(),
        keyBorderColor = 0x4DFBBF24.toInt(),
        labelColor = 0xFFFEF3C7.toInt(),
        labelDimColor = 0xFFD6C2A3.toInt(),
        accentColor = 0xFFF59E0B.toInt(),
        rippleColor = 0x33F59E0B.toInt(),
        glideStrokeColor = 0xFFF59E0B.toInt(),
        glideGlowColor = 0x33F59E0B.toInt(),
        isDark = true,
        surfaceStyle = KeySurfaceStyle.STANDARD,
        pressEffectsMask = PressEffect.HOURGLASS_SAND.bit or PressEffect.DRIFT_PARTICLES.bit or PressEffect.SHAKE_JIGGLE.bit or PressEffect.DEPTH_PARALLAX.bit,
        cornerRadiusScale = 1.05f,
        borderWidthDp = 0.75f,
        category = ThemeCategory.MATERIALS,
        keyShadowDp = 1.4f,
    )

    val THEME_BUBBLE_POP = KeyboardTheme(
        id = ID_BUBBLE_POP,
        nameBengali = "বাবল পপ",
        nameEnglish = "Bubble Pop",
        backgroundColor = 0xFFDCE6F2.toInt(),
        bgGradStart = 0xFFEBF1F8.toInt(),
        bgGradEnd = 0xFFCBD5E1.toInt(),
        bgGradAngle = 145f,
        keyNormalColor = 0xF0FFFFFF.toInt(),
        keyShiftColor = 0xE6E2E8F0.toInt(),
        keySpaceColor = 0xF0FFFFFF.toInt(),
        keyHasantaColor = 0xFFBAE6FD.toInt(),
        keyBorderColor = 0x66FFFFFF.toInt(),
        labelColor = 0xFF0F172A.toInt(),
        labelDimColor = 0xFF475569.toInt(),
        accentColor = 0xFF0369A1.toInt(),
        rippleColor = 0x2A0369A1.toInt(),
        glideStrokeColor = 0xFF0369A1.toInt(),
        glideGlowColor = 0x2A0369A1.toInt(),
        isDark = false,
        surfaceStyle = KeySurfaceStyle.CLAYMORPHIC,
        pressEffectsMask = PressEffect.BUBBLE_DIMPLE.bit or PressEffect.JELLY_SQUASH.bit,
        cornerRadiusScale = 1.45f,
        borderWidthDp = 0.6f,
        hapticDurationMs = 10,
        category = ThemeCategory.MATERIALS,
        keyShadowDp = 1.6f,
    )

    val THEME_PENDULUM_LAMP = KeyboardTheme(
        id = ID_PENDULUM_LAMP,
        nameBengali = "পেন্ডুলাম ল্যাম্প",
        nameEnglish = "Pendulum Lamp",
        backgroundColor = 0xFF141210.toInt(),
        keyNormalColor = 0xFF231F1B.toInt(),
        keyShiftColor = 0xFF1C1916.toInt(),
        keySpaceColor = 0xFF231F1B.toInt(),
        keyHasantaColor = 0xFF78350F.toInt(),
        keyBorderColor = 0x29FCD34D.toInt(),
        labelColor = 0xFFFEF9C3.toInt(),
        labelDimColor = 0xFFA8A29E.toInt(),
        accentColor = 0xFFFCD34D.toInt(),
        rippleColor = 0x30FCD34D.toInt(),
        glideStrokeColor = 0xFFFCD34D.toInt(),
        glideGlowColor = 0x30FCD34D.toInt(),
        isDark = true,
        surfaceStyle = KeySurfaceStyle.CERAMIC,
        pressEffectsMask = PressEffect.FOCUS_LAMP.bit or PressEffect.DEPTH_PARALLAX.bit or PressEffect.GLASS_GLINT.bit,
        cornerRadiusScale = 1.05f,
        borderWidthDp = 0.7f,
        category = ThemeCategory.MATERIALS,
        keyShadowDp = 1.5f,
    )

    val THEME_INK_BLEED = KeyboardTheme(
        id = ID_INK_BLEED,
        nameBengali = "কালির আঁচড়",
        nameEnglish = "Ink Bleed",
        backgroundColor = 0xFFF5F0E6.toInt(),
        keyNormalColor = 0xFFFFFDF9.toInt(),
        keyShiftColor = 0xFFEAE2D3.toInt(),
        keySpaceColor = 0xFFFFFDF9.toInt(),
        keyHasantaColor = 0xFF1E293B.toInt(),
        keyBorderColor = 0x241E293B.toInt(),
        labelColor = 0xFF0F172A.toInt(),
        labelDimColor = 0xFF475569.toInt(),
        accentColor = 0xFF1E293B.toInt(),
        rippleColor = 0x281E293B.toInt(),
        glideStrokeColor = 0xFF1E293B.toInt(),
        glideGlowColor = 0x281E293B.toInt(),
        isDark = false,
        surfaceStyle = KeySurfaceStyle.E_INK_PAPER,
        pressEffectsMask = PressEffect.INK_BLOOM.bit or PressEffect.KEY_TRAIL.bit,
        cornerRadiusScale = 0.85f,
        borderWidthDp = 0.8f,
        category = ThemeCategory.AESTHETIC,
        keyShadowDp = 0.6f,
    )

    val THEME_RHYTHM_GLOW = KeyboardTheme(
        id = ID_RHYTHM_GLOW,
        nameBengali = "রিদম গ্লো",
        nameEnglish = "Rhythm Glow",
        backgroundColor = 0xFF0B1120.toInt(),
        keyNormalColor = 0xFF161E31.toInt(),
        keyShiftColor = 0xFF111827.toInt(),
        keySpaceColor = 0xFF161E31.toInt(),
        keyHasantaColor = 0xFF312E81.toInt(),
        keyBorderColor = 0x336366F1.toInt(),
        labelColor = 0xFFF1F5F9.toInt(),
        labelDimColor = 0xFF94A3B8.toInt(),
        accentColor = 0xFFFB7185.toInt(),
        rippleColor = 0x44FB7185.toInt(),
        glideStrokeColor = 0xFFFB7185.toInt(),
        glideGlowColor = 0x44FB7185.toInt(),
        isDark = true,
        isRgbChroma = true,
        chromaMode = ChromaMode.REACTIVE_RIPPLE,
        chromaStyle = ChromaStyle.AMBIENT_BREATHE,
        rippleStyle = RippleStyle.BLOOM,
        cornerRadiusScale = 1.08f,
        borderWidthDp = 0.8f,
        category = ThemeCategory.RGB_CHROMA,
        keyShadowDp = 1.2f,
    )

    val THEME_STARFIELD_TRACE = KeyboardTheme(
        id = ID_STARFIELD_TRACE,
        nameBengali = "নক্ষত্ররেখা",
        nameEnglish = "Starfield Trace",
        backgroundColor = 0xFF050816.toInt(),
        keyNormalColor = 0xFF0F172A.toInt(),
        keyShiftColor = 0xFF0B1224.toInt(),
        keySpaceColor = 0xFF0F172A.toInt(),
        keyHasantaColor = 0xFF1E3A8A.toInt(),
        keyBorderColor = 0x3393C5FD.toInt(),
        labelColor = 0xFFF8FAFC.toInt(),
        labelDimColor = 0xFF93C5FD.toInt(),
        accentColor = 0xFF93C5FD.toInt(),
        rippleColor = 0x3A93C5FD.toInt(),
        glideStrokeColor = 0xFF93C5FD.toInt(),
        glideGlowColor = 0x3A93C5FD.toInt(),
        isDark = true,
        surfaceStyle = KeySurfaceStyle.CONSTELLATION_DRIFT,
        pressEffectsMask = PressEffect.STARFIELD_LINES.bit or PressEffect.KEY_TRAIL.bit or PressEffect.DRIFT_PARTICLES.bit,
        cornerRadiusScale = 1.05f,
        borderWidthDp = 0.7f,
        category = ThemeCategory.NEON,
        keyShadowDp = 0.8f,
    )

    val THEME_E_INK_SUNLIGHT = KeyboardTheme(
        id = ID_E_INK_SUNLIGHT,
        nameBengali = "ই-ইঙ্ক সানলাইট",
        nameEnglish = "E-Ink Sunlight",
        backgroundColor = 0xFFF7F5F0.toInt(),
        keyNormalColor = 0xFFFFFFFF.toInt(),
        keyShiftColor = 0xFFE5E2DC.toInt(),
        keySpaceColor = 0xFFFFFFFF.toInt(),
        keyHasantaColor = 0xFF111827.toInt(),
        keyBorderColor = 0xFF111827.toInt(),
        labelColor = 0xFF111827.toInt(),
        labelDimColor = 0xFF374151.toInt(),
        accentColor = 0xFF111827.toInt(),
        rippleColor = 0x1A111827.toInt(),
        glideStrokeColor = 0xFF111827.toInt(),
        glideGlowColor = 0x14111827.toInt(),
        isDark = false,
        surfaceStyle = KeySurfaceStyle.E_INK_PAPER,
        pressEffectsMask = 0,
        cornerRadiusScale = 0.6f,
        borderWidthDp = 1.0f,
        category = ThemeCategory.CONTRAST_NATURE,
        keyShadowDp = 0f,
        stripShowHairline = true,
    )

    val THEME_AMOLED_EMBER = KeyboardTheme(
        id = ID_AMOLED_EMBER,
        nameBengali = "অ্যামোলেড এম্বার",
        nameEnglish = "AMOLED Ember",
        backgroundColor = 0xFF000000.toInt(),
        keyNormalColor = 0xFF0A0A0A.toInt(),
        keyShiftColor = 0xFF141414.toInt(),
        keySpaceColor = 0xFF0A0A0A.toInt(),
        keyHasantaColor = 0xFF7C2D12.toInt(),
        keyBorderColor = 0x26F97316.toInt(),
        labelColor = 0xFFF5F5F4.toInt(),
        labelDimColor = 0xFFA8A29E.toInt(),
        accentColor = 0xFFF97316.toInt(),
        rippleColor = 0x4DF97316.toInt(),
        glideStrokeColor = 0xFFF97316.toInt(),
        glideGlowColor = 0x4DF97316.toInt(),
        isDark = true,
        isRgbChroma = true,
        chromaMode = ChromaMode.REACTIVE_RIPPLE,
        chromaStyle = ChromaStyle.CLEAN_MINIMAL,
        rippleStyle = RippleStyle.KEY_FADE,
        cornerRadiusScale = 0.95f,
        borderWidthDp = 0.65f,
        category = ThemeCategory.CONTRAST_NATURE,
        keyShadowDp = 0f,
        stripShowHairline = true,
    )

    val PRESET_THEMES: List<KeyboardTheme> = listOf(
        // Classic & Modern  (flagship dark, OLED black, classic blue, light, hardware & blueprint)
        THEME_FLOW_TEAL,
        THEME_OLED_BLACK,
        THEME_AVRO_BLUE,
        THEME_DAYLIGHT_LIGHT,
        THEME_RANGEFINDER,
        THEME_BRAUN_STUDIO,
        THEME_BLUEPRINT_DRAFT,

        // Aesthetic & Pastel  (distinct dark & light moods)
        THEME_TERRACOTTA,
        THEME_NORDIC_LINEN,
        THEME_ESPRESSO,
        THEME_SAKURA_BLOSSOM,
        THEME_LAVENDER_HAZE,
        THEME_MATCHA_MINT,
        THEME_NORDIC_FROST,
        THEME_ICE_CRYSTAL,
        THEME_MOCHA_LATTE,
        THEME_CHAMPAGNE_LUXURY,
        THEME_OBSIDIAN_MARBLE,
        THEME_OLYMPUS,
        THEME_PHARAOH,

        // Neon & Cyber  (distinct high-contrast neon & grid)
        THEME_CYBERPUNK_NEON,
        THEME_SYNTHWAVE_GRID,
        THEME_TOKYO_MIDNIGHT,
        THEME_MATRIX_GREEN,
        THEME_CRIMSON_VOID,

        // RGB Chroma & Dynamic  (distinct animated & reactive modes)
        THEME_STEALTH_RGB,
        THEME_AMBER_PHOSPHOR,
        THEME_SUMI_VERMILION,
        THEME_EMERALD_SONAR,
        THEME_RGB_CHROMA_FLOW,
        THEME_AURORA_BOREALIS,
        THEME_OCEAN_ABYSS,
        THEME_BIOLUMINESCENCE,
        THEME_MIDNIGHT_PRISM,
        THEME_COSMIC_NEBULA,
        THEME_MATRIX_PULSE,
        THEME_VAPORWAVE_DREAM,
        THEME_GLITCH_STATIC,
        THEME_MAGMA_EMBER,
        THEME_SOLAR_ECLIPSE,

        // Surface Materials & Textures  (all unique 3D/material/dragon shaders)
        THEME_NEUMORPHIC_LIGHT,
        THEME_NEUMORPHIC_DARK,
        THEME_CERAMIC_IVORY,
        THEME_SMOKED_ACRYLIC,
        THEME_ANODIZED_SILVER,
        THEME_WALNUT_BRASS,
        THEME_FROSTED_GLASS,
        THEME_LIQUID_CRYSTAL,
        THEME_CRAYON_SKETCH,
        THEME_MECHANICAL_PBT,
        THEME_E_INK_PAPER,
        THEME_RETRO_PIXEL,
        THEME_BRUTALIST,
        THEME_BRUTALIST_HARSH,
        THEME_CLAY_PUFF,
        THEME_GUMDROP,
        THEME_TYPEWRITER,
        THEME_ART_DECO,
        THEME_FIRE_DRAGON,
        THEME_PEARL_DRAGON,
        THEME_BLACK_DRAGON,
        THEME_NOTHING_DOT,
        THEME_BRUSHED_TITANIUM,
        THEME_LIQUID_CHROME,
        THEME_ORIGAMI_PAPER,
        THEME_AURORA_BLOBS,
        THEME_TOPO_CONTOUR,
        THEME_ALPONA_NAKSHA,
        THEME_CONSTELLATION_DRIFT,

        // Contrast & Nature
        THEME_HIGH_CONTRAST,
        THEME_FOREST_EMERALD,

        // Glass & Gradient (Light & Dark translucent keys over static gradients)
        THEME_CRYSTAL_DAYBREAK,
        THEME_ROSE_QUARTZ_MIST,
        THEME_MORNING_DEWDROP,
        THEME_SUNLIT_HALO,
        THEME_CYBER_SYNTHWAVE_GLASS,
        THEME_SUNSET_PRISM,
        THEME_NEBULA_CORE,

        // Label Wave & Border Wave Chroma
        THEME_RGB_LABEL_WAVE,
        THEME_RGB_WAVE_AMOLED,
        THEME_BORDER_WAVE_LIGHT,
        THEME_BORDER_WAVE_AMOLED,
        THEME_TAP_WAVE_DARK,
        THEME_TAP_WAVE_LIGHT,
        THEME_TAP_WAVE_AURORA,

        // Motion-Reactive Showcase Themes
        THEME_TIDE_GLASS,
        THEME_AMBER_VIAL,
        THEME_HOLO_OBSIDIAN,
        THEME_SUNLIT_PRISM,
        THEME_SAKURA_SNOWGLOBE,
        THEME_EMBER_FORGE,
        THEME_CLEAR_GLASS,
        THEME_SMOKED_GLASS,
        THEME_WATER_GLASS,
        THEME_WATER_BASIN,
        THEME_SHAKE_JELLY,
        THEME_NIGHT_LAMP,
        THEME_RAINY_WINDOW,

        // Balanced Light & Solid Classics
        THEME_PURE_CHALK,
        THEME_CUPERTINO_SLATE,
        THEME_ASTRAL_MIRAGE,
        THEME_BLUE_HYDRANGEA,
        THEME_COBALT_DEPTH,
        THEME_OCEANIC_TEAL,
        THEME_JELLY_KEYS,
        THEME_RIPPLE_POND,
        THEME_LENGTH_METER,
        THEME_CHALK_TRAIL,
        THEME_TYPING_HEATMAP,
        THEME_KINTSUGI,
        THEME_TINY_CITY,
        THEME_WIND_DOWN,
        THEME_GROW_GARDEN,
        THEME_CLOCKWORK,
        THEME_DEEP_SEA,
        THEME_JELLY_KEYS_DARK,
        THEME_LENGTH_METER_DARK,
        THEME_TYPING_HEATMAP_DARK,
        THEME_GROW_GARDEN_NIGHT,

        // Bengali Heritage
        THEME_RICKSHAW_ART,
        THEME_MONSOON_SHRABAN,
        THEME_KANTANAGAR_CLAY,
        THEME_JAMDANI_INDIGO_WEAVE,

        // Tactile & Physics Materials
        THEME_FERROFLUID,
        THEME_HOURGLASS_DUST,
        THEME_BUBBLE_POP,
        THEME_PENDULUM_LAMP,

        // Calligraphic, Typing-Reactive & Ultra-Minimal
        THEME_INK_BLEED,
        THEME_RHYTHM_GLOW,
        THEME_STARFIELD_TRACE,
        THEME_AMOLED_EMBER,
    )

    /**
     * Curated showcase of Lekhani's best, most polished themes (verified via real renders).
     * Shown in the "Featured" shelf at the top of Theme Studio.
     */
    val FEATURED_THEME_IDS: List<String> = listOf(
        ID_CLEAR_GLASS,
        ID_WATER_GLASS,
        ID_RICKSHAW_ART,
        ID_JAMDANI_INDIGO_WEAVE,
        ID_FERROFLUID,
        ID_AMOLED_EMBER,
        ID_SMOKED_GLASS,
        ID_TIDE_GLASS,
        ID_HOLO_OBSIDIAN,
        ID_TAP_WAVE_DARK,
        ID_JELLY_KEYS,
        ID_CRYSTAL_DAYBREAK,
        ID_FLOW_TEAL,
        ID_FIRE_DRAGON,
    )

    /**
     * 6 flagship themes for fast cycling via toolbar button.
     * Spread: dark solid → light solid → ambient chroma → rainbow chroma → warm fire chroma → neon
     * No names announced — the visual change is the feedback.
     */
    val QUICK_TOOLBAR_THEME_IDS: List<String> = listOf(
        ID_FLOW_TEAL,            // 1. Dark signature teal (most recognisable)
        ID_DAYLIGHT_LIGHT,       // 2. Light — the only light in the cycle
        ID_AURORA_BOREALIS,      // 3. Ambient breathe chroma (cool, calm)
        ID_MAGMA_EMBER,          // 4. Warm fire chroma (contrast to aurora)
        ID_OLED_BLACK,           // 5. Pure OLED black (minimalist)
        ID_CYBERPUNK_NEON,       // 6. High-contrast neon (energetic)
    )

    /**
     * List of all preset theme IDs.
     */
    fun allPresetIds(): List<String> = PRESET_THEMES.map { it.id }

    /**
     * Resolves a theme by its string [themeId], or extracts dynamic Material You
     * colors if [themeId] is [ID_MATERIAL_YOU] and the platform is Android 12+.
     */
    fun resolveTheme(context: Context, themeId: String): KeyboardTheme {
        if (themeId == ID_MATERIAL_YOU) {
            return createMaterialYouTheme(context)
        }
        val preset = PRESET_THEMES.find { it.id == themeId }
        if (preset != null) return preset

        // Graceful fallback for retired duplicate preset IDs
        val retiredFallback = when (themeId) {
            ID_NORDIC_LIGHTS, ID_ENCHANTED_JADE -> THEME_AURORA_BOREALIS
            ID_FROST_NEBULA, ID_CELESTIAL_AMETHYST -> THEME_COSMIC_NEBULA
            ID_ELECTRIC_CYBER -> THEME_MIDNIGHT_PRISM
            ID_SAKURA_GLOW -> THEME_VAPORWAVE_DREAM
            ID_SUNSET_HORIZON -> THEME_MAGMA_EMBER
            ID_SYNTHWAVE_84 -> THEME_SYNTHWAVE_GRID
            ID_CYBER_INDIGO, ID_MIDNIGHT_RUNE -> THEME_TOKYO_MIDNIGHT
            ID_SOLAR_FLARE -> THEME_CRIMSON_VOID
            ID_MIDNIGHT_BOTANICAL -> THEME_FOREST_EMERALD
            ID_DUSK_ROSE, ID_PEACH_SORBET -> THEME_SAKURA_BLOSSOM
            ID_E_INK_SUNLIGHT -> THEME_E_INK_PAPER
            ID_JAMDANI_MUSLIN -> THEME_JAMDANI_INDIGO_WEAVE
            ID_MATCHA_SLATE -> THEME_MATCHA_MINT
            ID_AURORA_GLASS -> THEME_FROSTED_GLASS
            ID_PEARL_RGB -> THEME_BORDER_WAVE_LIGHT
            ID_TWILIGHT_INDIGO -> THEME_WIND_DOWN
            else -> null
        }
        if (retiredFallback != null) return retiredFallback

        val custom = CustomThemeManager.get(context).getCustomTheme(themeId)
        if (custom != null) return custom

        return THEME_FLOW_TEAL
    }

    /**
     * Resolves a theme and applies any user-selected quick [RippleStyle] override
     * from [com.lekhani.android.data.settings.KeyboardPreferences.rippleStyleOverride].
     */
    fun resolveThemeWithOverrides(context: Context, themeId: String, rippleOverride: String): KeyboardTheme {
        val base = resolveTheme(context, themeId)
        if (rippleOverride.isBlank() || !base.isRgbChroma || base.chromaMode != ChromaMode.REACTIVE_RIPPLE) {
            return base
        }
        val parsed = runCatching { RippleStyle.valueOf(rippleOverride) }.getOrNull() ?: return base
        return if (parsed == base.rippleStyle) base else base.copy(rippleStyle = parsed)
    }

    /**
     * Dynamically builds a theme based on Android 12+ Material You system colors.
     */
    fun createMaterialYouTheme(context: Context): KeyboardTheme {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                val sysAccent = context.getColor(android.R.color.system_accent1_300)
                val sysAccentDark = context.getColor(android.R.color.system_accent1_700)
                val sysNeutralDark = context.getColor(android.R.color.system_neutral1_900)
                val sysNeutralSurface = context.getColor(android.R.color.system_neutral1_800)
                val sysNeutralKey = context.getColor(android.R.color.system_neutral1_700)
                val sysText = context.getColor(android.R.color.system_neutral1_50)
                val sysTextDim = context.getColor(android.R.color.system_neutral1_200)

                return KeyboardTheme(
                    id = ID_MATERIAL_YOU,
                    nameBengali = "মেটেরিয়াল ইউ",
                    nameEnglish = "Material You",
                    backgroundColor = sysNeutralDark,
                    keyNormalColor = sysNeutralSurface,
                    keyShiftColor = sysNeutralDark,
                    keySpaceColor = sysNeutralKey,
                    keyHasantaColor = sysAccentDark,
                    keyBorderColor = sysNeutralKey,
                    labelColor = sysText,
                    labelDimColor = sysTextDim,
                    accentColor = sysAccent,
                    rippleColor = (sysAccent and 0x00FFFFFF) or 0x40000000,
                    glideStrokeColor = sysAccent,
                    glideGlowColor = (sysAccent and 0x00FFFFFF) or 0x40000000,
                    isDark = true,
                    category = ThemeCategory.CLASSIC,
                )
            } catch (_: Exception) {
                // Fall back to default if color extraction fails
            }
        }
        return THEME_FLOW_TEAL
    }
}
