package com.lekhani.android.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeRegistryTest {

    @Test
    fun testPresetThemesIntegrity() {
        val presets = ThemeRegistry.PRESET_THEMES
        assertTrue(presets.isNotEmpty())
        assertEquals(131, presets.size)

        val tapWaveDark = presets.firstOrNull { it.id == ThemeRegistry.ID_TAP_WAVE_DARK }
        assertNotNull(tapWaveDark)
        assertEquals(RippleStyle.BEHIND_KEY_WAVE, tapWaveDark!!.rippleStyle)
        assertTrue(tapWaveDark.isDark)
        assertNotNull(presets.firstOrNull { it.id == ThemeRegistry.ID_TAP_WAVE_LIGHT })
        assertNotNull(presets.firstOrNull { it.id == ThemeRegistry.ID_TAP_WAVE_AURORA })

        val glassThemes = presets.filter { it.category == ThemeCategory.GLASS_GRADIENT }
        assertEquals(17, glassThemes.size)
        for (gt in glassThemes) {
            assertTrue("Glass theme ${gt.id} must have gradient", gt.hasGradient())
            val roundTrip = KeyboardTheme.fromJson(gt.toJson())
            assertEquals(gt.bgGradStart, roundTrip.bgGradStart)
            assertEquals(gt.bgGradEnd, roundTrip.bgGradEnd)
            assertEquals(gt.isFlat, roundTrip.isFlat)
        }

        val labelWaveTheme = presets.firstOrNull { it.id == ThemeRegistry.ID_RGB_WAVE_AMOLED }
        assertNotNull(labelWaveTheme)
        assertEquals(ChromaStyle.LABEL_WAVE, labelWaveTheme!!.chromaStyle)

        val borderWaveTheme = presets.firstOrNull { it.id == ThemeRegistry.ID_BORDER_WAVE_AMOLED }
        assertNotNull(borderWaveTheme)
        assertEquals(RippleStyle.BORDER_WAVE, borderWaveTheme!!.rippleStyle)

        val signatureIds = listOf(
            ThemeRegistry.ID_AMBER_PHOSPHOR,
            ThemeRegistry.ID_SUMI_VERMILION,
            ThemeRegistry.ID_EMERALD_SONAR,
            ThemeRegistry.ID_RANGEFINDER,
            ThemeRegistry.ID_BRAUN_STUDIO,
            ThemeRegistry.ID_BLUEPRINT_DRAFT,
            ThemeRegistry.ID_TERRACOTTA,
            ThemeRegistry.ID_JAMDANI_INDIGO_WEAVE,
        )
        for (sid in signatureIds) {
            assertNotNull("Missing signature theme $sid", presets.firstOrNull { it.id == sid })
        }
        assertEquals(0f, ThemeRegistry.THEME_AMBER_PHOSPHOR.rippleHueStep, 0.001f)
        assertEquals(0f, ThemeRegistry.THEME_SUMI_VERMILION.rippleHueStep, 0.001f)
        assertEquals(0f, ThemeRegistry.THEME_EMERALD_SONAR.rippleHueStep, 0.001f)

        val stealthRgb = ThemeRegistry.PRESET_THEMES.firstOrNull { it.id == ThemeRegistry.ID_STEALTH_RGB }
        val borderWaveLight = ThemeRegistry.PRESET_THEMES.firstOrNull { it.id == ThemeRegistry.ID_BORDER_WAVE_LIGHT }
        assertNotNull(stealthRgb)
        assertNotNull(borderWaveLight)
        assertEquals(ChromaMode.REACTIVE_RIPPLE, stealthRgb!!.chromaMode)
        assertEquals(ChromaMode.REACTIVE_RIPPLE, borderWaveLight!!.chromaMode)
        assertTrue(stealthRgb.isDark)
        assertFalse(borderWaveLight.isDark)
        assertEquals(ChromaMode.REACTIVE_RIPPLE, KeyboardTheme.fromJson(stealthRgb.toJson()).chromaMode)
        assertEquals(ChromaMode.REACTIVE_RIPPLE, KeyboardTheme.fromJson(borderWaveLight.toJson()).chromaMode)

        val materials = presets.filter { it.category == ThemeCategory.MATERIALS }
        assertEquals(35, materials.size)
        for (mat in materials) {
            val roundTrip = KeyboardTheme.fromJson(mat.toJson())
            assertEquals(mat.surfaceStyle, roundTrip.surfaceStyle)
        }

        val newThemeIds = listOf(
            ThemeRegistry.ID_LIQUID_CRYSTAL,
            ThemeRegistry.ID_BRUTALIST,
            ThemeRegistry.ID_CLAY_PUFF,
            ThemeRegistry.ID_GUMDROP,
            ThemeRegistry.ID_TYPEWRITER,
            ThemeRegistry.ID_ART_DECO,
            ThemeRegistry.ID_OLYMPUS,
            ThemeRegistry.ID_PHARAOH,
            ThemeRegistry.ID_FIRE_DRAGON,
            ThemeRegistry.ID_PEARL_DRAGON,
            ThemeRegistry.ID_BLACK_DRAGON,
            ThemeRegistry.ID_NOTHING_DOT,
            ThemeRegistry.ID_BRUSHED_TITANIUM,
            ThemeRegistry.ID_LIQUID_CHROME,
            ThemeRegistry.ID_ORIGAMI_PAPER,
            ThemeRegistry.ID_SYNTHWAVE_GRID,
            ThemeRegistry.ID_AURORA_BLOBS,
            ThemeRegistry.ID_TOPO_CONTOUR,
            ThemeRegistry.ID_ALPONA_NAKSHA,
            ThemeRegistry.ID_CONSTELLATION_DRIFT,
        )
        for (id in newThemeIds) {
            val theme = presets.find { it.id == id }
            assertNotNull("Missing preset theme $id", theme)
            val roundTrip = KeyboardTheme.fromJson(theme!!.toJson())
            assertEquals(theme.surfaceStyle, roundTrip.surfaceStyle)
        }

        val flowTeal = presets.find { it.id == ThemeRegistry.ID_FLOW_TEAL }
        assertNotNull(flowTeal)
        assertEquals("Flow Teal", flowTeal!!.nameEnglish)
        assertTrue(flowTeal.isDark)
        assertEquals(ThemeCategory.CLASSIC, flowTeal.category)

        val oledBlack = presets.find { it.id == ThemeRegistry.ID_OLED_BLACK }
        assertNotNull(oledBlack)
        assertEquals("OLED Pure Black", oledBlack!!.nameEnglish)
        assertEquals(0xFF000000.toInt(), oledBlack.backgroundColor)

        val avroBlue = presets.find { it.id == ThemeRegistry.ID_AVRO_BLUE }
        assertNotNull(avroBlue)
        assertEquals("Classic Blue", avroBlue!!.nameEnglish)

        val tokyoMidnight = presets.find { it.id == ThemeRegistry.ID_TOKYO_MIDNIGHT }
        assertNotNull(tokyoMidnight)

        val daylight = presets.find { it.id == ThemeRegistry.ID_DAYLIGHT_LIGHT }
        assertNotNull(daylight)
        assertTrue(!daylight!!.isDark)

        val sakura = presets.find { it.id == ThemeRegistry.ID_SAKURA_DUSK }
        assertNotNull(sakura)
        assertTrue(sakura!!.isDark)

        val forest = presets.find { it.id == ThemeRegistry.ID_FOREST_EMERALD }
        assertNotNull(forest)
        assertTrue(forest!!.isDark)

        val mocha = presets.find { it.id == ThemeRegistry.ID_MOCHA_LATTE }
        assertNotNull(mocha)
        assertTrue(!mocha!!.isDark)

        val cyberpunk = presets.find { it.id == ThemeRegistry.ID_CYBERPUNK_NEON }
        assertNotNull(cyberpunk)
        assertEquals(ThemeCategory.NEON, cyberpunk!!.category)

        val crimsonVoid = presets.find { it.id == ThemeRegistry.ID_CRIMSON_VOID }
        assertNotNull(crimsonVoid)
        assertEquals(ThemeCategory.NEON, crimsonVoid!!.category)
        assertTrue(crimsonVoid.isDark)

        // Curated Aesthetic themes
        val champagne = presets.find { it.id == ThemeRegistry.ID_CHAMPAGNE_LUXURY }
        assertNotNull(champagne)
        assertEquals(ThemeCategory.AESTHETIC, champagne!!.category)

        val obsidianMarble = presets.find { it.id == ThemeRegistry.ID_OBSIDIAN_MARBLE }
        assertNotNull(obsidianMarble)
        assertEquals(ThemeCategory.AESTHETIC, obsidianMarble!!.category)
        assertTrue(obsidianMarble.isDark)

        // Dynamic RGB Chroma themes
        val chromaThemes = presets.filter { it.category == ThemeCategory.RGB_CHROMA }
        assertEquals(25, chromaThemes.size)
        for (ct in chromaThemes) {
            val isDynamic = (ct.isRgbChroma && ct.chromaMode != ChromaMode.NONE) ||
                (ct.pressEffectsMask and PressEffect.SENSOR_MASK) != 0
            assertTrue("Chroma/Dynamic theme ${ct.id} must be RGB chroma or sensor-reactive", isDynamic)
        }

        val ocean = presets.find { it.id == ThemeRegistry.ID_OCEAN_ABYSS }
        assertNotNull(ocean)
        assertEquals(ChromaMode.OCEAN_ABYSS, ocean!!.chromaMode)

        val vaporwave = presets.find { it.id == ThemeRegistry.ID_VAPORWAVE_DREAM }
        assertNotNull(vaporwave)
        assertEquals(ChromaMode.VAPORWAVE_SYNTH, vaporwave!!.chromaMode)

        val magma = presets.find { it.id == ThemeRegistry.ID_MAGMA_EMBER }
        assertNotNull(magma)
        assertEquals(ChromaMode.MAGMA_EMBER, magma!!.chromaMode)

        val glitchStatic = presets.find { it.id == ThemeRegistry.ID_GLITCH_STATIC }
        assertNotNull(glitchStatic)
        assertEquals(ChromaMode.GLITCH_STATIC, glitchStatic!!.chromaMode)
        assertEquals(ChromaStyle.FULL_BORDER, glitchStatic.chromaStyle)

        // Toolbar Quick Theme Switcher (Flagship themes across categories)
        val quickThemes = ThemeRegistry.QUICK_TOOLBAR_THEME_IDS
        assertTrue("Quick toolbar themes must not exceed 6", quickThemes.size <= 6)
        assertEquals(6, quickThemes.size)
        for (qId in quickThemes) {
            assertTrue("Quick theme $qId must exist in PRESET_THEMES", presets.any { it.id == qId })
        }
    }

    @Test
    fun testThemeChromaUtilsCalculations() {
        val outHsv = FloatArray(3)
        for (mode in ChromaMode.values()) {
            val duration = ThemeChromaUtils.getCycleDuration(mode)
            assertTrue(duration > 0)

            val color = ThemeChromaUtils.getColor(mode, 1000L, 0.5f, outHsv)
            assertTrue("Color must be non-zero ARGB", color != 0)

            val phaseColor = ThemeChromaUtils.getColorAtPhase(mode, 0.5f, 0.5f)
            assertTrue("Phase color must be non-zero ARGB", phaseColor != 0)
        }
    }

    @Test
    fun testThemeColorContrast() {
        for (theme in ThemeRegistry.PRESET_THEMES) {
            assertTrue("Theme ${theme.id} label should be non-transparent", theme.labelColor != 0)
            assertTrue("Theme ${theme.id} background should be non-transparent", theme.backgroundColor != 0)
            assertTrue("Theme ${theme.id} normal key should be non-transparent", theme.keyNormalColor != 0)
            assertTrue("Theme ${theme.id} accent should be non-transparent", theme.accentColor != 0)
        }
    }

    @Test
    fun testCustomThemeSerializationRoundtrip() {
        val original = ThemeRegistry.THEME_FLOW_TEAL.copy(
            id = "custom_test_123",
            nameBengali = "পরীক্ষামূলক থিম",
            nameEnglish = "Experimental Teal",
            isCustom = true,
            isRgbChroma = true,
            chromaMode = ChromaMode.COSMIC_NEBULA,
            chromaStyle = ChromaStyle.CLEAN_MINIMAL,
            category = ThemeCategory.RGB_CHROMA
        )
        val json = original.toJson()
        val restored = KeyboardTheme.fromJson(json)

        assertEquals(original.id, restored.id)
        assertEquals(original.nameBengali, restored.nameBengali)
        assertEquals(original.nameEnglish, restored.nameEnglish)
        assertEquals(original.backgroundColor, restored.backgroundColor)
        assertEquals(original.keyNormalColor, restored.keyNormalColor)
        assertEquals(original.accentColor, restored.accentColor)
        assertEquals(original.isDark, restored.isDark)
        assertTrue(restored.isCustom)
        assertTrue(restored.isRgbChroma)
        assertEquals(ChromaMode.COSMIC_NEBULA, restored.chromaMode)
        assertEquals(ChromaStyle.CLEAN_MINIMAL, restored.chromaStyle)
        assertEquals(ThemeCategory.RGB_CHROMA, restored.category)
    }

    @Test
    fun testPresetThemesDefaultNotCustom() {
        for (theme in ThemeRegistry.PRESET_THEMES) {
            assertFalse("Preset ${theme.id} should not be marked as custom", theme.isCustom)
        }
    }

    @Test
    fun testV1SignatureTrioRoundTripAndEffects() {
        val jelly = ThemeRegistry.PRESET_THEMES.firstOrNull { it.id == ThemeRegistry.ID_JELLY_KEYS }
        val pond = ThemeRegistry.PRESET_THEMES.firstOrNull { it.id == ThemeRegistry.ID_RIPPLE_POND }
        val meter = ThemeRegistry.PRESET_THEMES.firstOrNull { it.id == ThemeRegistry.ID_LENGTH_METER }
        assertNotNull(jelly)
        assertNotNull(pond)
        assertNotNull(meter)
        assertEquals(PressEffect.JELLY_SQUASH, jelly!!.pressEffect)
        assertEquals(PressEffect.LENGTH_METER, meter!!.pressEffect)
        assertTrue(pond!!.hasPressEffect(PressEffect.WATER_RIPPLES))
        assertEquals(460, pond.rippleDurationMs)
        assertEquals(48f, pond.rippleHueStep, 0.001f)
        assertEquals(PressEffect.JELLY_SQUASH, KeyboardTheme.fromJson(jelly.toJson()).pressEffect)
        assertEquals(PressEffect.LENGTH_METER, KeyboardTheme.fromJson(meter.toJson()).pressEffect)
    }

    @Test
    fun testMilestone3PackAndOrigamiTilt() {
        val ids = listOf(
            ThemeRegistry.ID_CHALK_TRAIL,
            ThemeRegistry.ID_TYPING_HEATMAP,
            ThemeRegistry.ID_KINTSUGI,
            ThemeRegistry.ID_TINY_CITY,
            ThemeRegistry.ID_WIND_DOWN,
        )
        for (id in ids) {
            val t = ThemeRegistry.PRESET_THEMES.firstOrNull { it.id == id }
            assertNotNull("Missing Milestone 3 theme $id", t)
            assertEquals(t!!.pressEffect, KeyboardTheme.fromJson(t.toJson()).pressEffect)
            assertEquals(t.surfaceStyle, KeyboardTheme.fromJson(t.toJson()).surfaceStyle)
        }
        assertEquals(PressEffect.KEY_TILT, ThemeRegistry.THEME_ORIGAMI_PAPER.pressEffect)
    }

    @Test
    fun testPressEffectBitmaskStackingAndDarkVariants() {
        var mask = PressEffect.NONE.bit
        mask = PressEffect.toggleInMask(mask, PressEffect.JELLY_SQUASH)
        assertTrue((mask and PressEffect.JELLY_SQUASH.bit) != 0)
        // Motion transforms can stack cleanly when MOTION_MASK allows composition.
        mask = PressEffect.toggleInMask(mask, PressEffect.KEY_TILT)
        assertTrue((mask and PressEffect.KEY_TILT.bit) != 0)
        assertTrue((mask and PressEffect.JELLY_SQUASH.bit) != 0)
        // Overlays stack freely alongside motion
        mask = PressEffect.toggleInMask(mask, PressEffect.HEATMAP)
        mask = PressEffect.toggleInMask(mask, PressEffect.LENGTH_METER)
        val combo = ThemeRegistry.THEME_CRYSTAL_DAYBREAK.copy(pressEffectsMask = mask)
        assertTrue(combo.hasPressEffect(PressEffect.KEY_TILT))
        assertTrue(combo.hasPressEffect(PressEffect.HEATMAP))
        assertTrue(combo.hasPressEffect(PressEffect.LENGTH_METER))
        assertEquals(mask, KeyboardTheme.fromJson(combo.toJson()).pressEffectsMask)

        val darkIds = listOf(
            ThemeRegistry.ID_JELLY_KEYS_DARK,
            ThemeRegistry.ID_LENGTH_METER_DARK,
            ThemeRegistry.ID_TYPING_HEATMAP_DARK,
            ThemeRegistry.ID_GROW_GARDEN_NIGHT,
        )
        for (id in darkIds) {
            val t = ThemeRegistry.PRESET_THEMES.firstOrNull { it.id == id }
            assertNotNull("Missing dark variant $id", t)
            assertTrue("$id must be dark", t!!.isDark)
        }
    }

    @Test
    fun testPresetThemesContrastAudit() {
        fun channelLum(c: Int): Double {
            val s = c / 255.0
            return if (s <= 0.03928) s / 12.92 else Math.pow((s + 0.055) / 1.055, 2.4)
        }
        fun relLum(argb: Int): Double {
            val r = (argb ushr 16) and 0xFF
            val g = (argb ushr 8) and 0xFF
            val b = argb and 0xFF
            return 0.2126 * channelLum(r) + 0.7152 * channelLum(g) + 0.0722 * channelLum(b)
        }
        fun blendOver(fg: Int, bg: Int): Int {
            val a = ((fg ushr 24) and 0xFF) / 255.0
            val r = (((fg ushr 16) and 0xFF) * a + ((bg ushr 16) and 0xFF) * (1.0 - a)).toInt()
            val g = (((fg ushr 8) and 0xFF) * a + ((bg ushr 8) and 0xFF) * (1.0 - a)).toInt()
            val b = ((fg and 0xFF) * a + (bg and 0xFF) * (1.0 - a)).toInt()
            return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
        fun contrastRatio(fg: Int, bg: Int): Double {
            val l1 = relLum(fg)
            val l2 = relLum(bg)
            return (maxOf(l1, l2) + 0.05) / (minOf(l1, l2) + 0.05)
        }

        val belowTarget = mutableListOf<String>()
        for (theme in ThemeRegistry.PRESET_THEMES) {
            val effectiveBg = if (theme.hasGradient()) theme.bgGradStart else theme.backgroundColor
            val effectiveKey = blendOver(theme.keyNormalColor, effectiveBg)
            val ratio = contrastRatio(theme.labelColor, effectiveKey)
            if (ratio < 4.5) {
                belowTarget += "${theme.id}: %.2f:1".format(ratio)
            }
        }
        // Assert no severe unreadable theme (< 2.5:1) and report any existing presets below 4.5:1
        val severe = belowTarget.filter {
            val valStr = it.substringAfter(": ").substringBefore(":1")
            valStr.toDouble() < 2.5
        }
        if (belowTarget.isNotEmpty()) {
            println("WCAG 4.5:1 audit — ${belowTarget.size} existing presets below 4.5:1: $belowTarget")
        }
        assertTrue("Severely low-contrast themes (< 2.5:1): $severe", severe.isEmpty())
    }
}
