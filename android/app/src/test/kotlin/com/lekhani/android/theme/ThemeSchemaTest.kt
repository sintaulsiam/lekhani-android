package com.lekhani.android.theme

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeSchemaTest {

    @Test
    fun testSinglePackageHexRoundTrip() {
        val original = ThemeRegistry.THEME_STEALTH_RGB.copy(
            author = "Siam",
            description = "Calm matte dark with cyan reactive tap ripple",
            tags = listOf("dark", "reactive", "matte"),
            cornerRadiusScale = 1.25f,
            borderWidthDp = 1.4f,
            rippleRadiusScale = 1.15f,
            rippleDurationMs = 520,
            rippleHueStep = 0f,
            rippleStyle = RippleStyle.BLOOM,
            chromaSpeedScale = 1.35f,
            glowIntensity = 0.72f,
            artworkOpacity = 0.65f,
            glassOpacity = 0.85f,
            extensionsJson = """{"communityUrl":"example","featured":true}""",
        )

        val jsonStr = ThemeSchema.encodeSinglePackage(original, pretty = true)
        assertTrue(jsonStr.contains("\"#FF12151A\""))
        assertTrue(jsonStr.contains("\"format\": \"lekhani-theme\""))
        assertTrue(jsonStr.contains("\"schemaVersion\": 1"))

        val parsed = ThemeSchema.parseAny(jsonStr)
        assertFalse(parsed.isPack)
        assertTrue(parsed.isSuccess)
        assertEquals(1, parsed.entries.size)

        val rt = parsed.entries.first().theme
        assertEquals(original.backgroundColor, rt.backgroundColor)
        assertEquals(original.keyNormalColor, rt.keyNormalColor)
        assertEquals(original.accentColor, rt.accentColor)
        assertEquals(original.author, rt.author)
        assertEquals(original.description, rt.description)
        assertEquals(original.tags, rt.tags)
        assertEquals(ChromaMode.REACTIVE_RIPPLE, rt.chromaMode)
        assertEquals(1.25f, rt.cornerRadiusScale, 0.001f)
        assertEquals(1.4f, rt.borderWidthDp, 0.001f)
        assertEquals(1.15f, rt.rippleRadiusScale, 0.001f)
        assertEquals(520, rt.rippleDurationMs)
        assertEquals(0f, rt.rippleHueStep, 0.001f)
        assertEquals(RippleStyle.BLOOM, rt.rippleStyle)
        assertEquals(1.35f, rt.chromaSpeedScale, 0.001f)
        assertEquals(0.72f, rt.glowIntensity, 0.001f)
        assertEquals(0.65f, rt.artworkOpacity, 0.001f)
        assertEquals(0.85f, rt.glassOpacity, 0.001f)
        assertTrue(rt.extensionsJson.contains("featured"))
    }

    @Test
    fun testPackPackageRoundTripAndFaultIsolation() {
        val packJson = ThemeSchema.encodePackPackage(
            themes = listOf(ThemeRegistry.THEME_STEALTH_RGB, ThemeRegistry.THEME_PEARL_RGB),
            packName = "Duo Matte Pack",
            author = "Community",
            description = "Matched dark and light reactive ripple themes",
            tags = listOf("duo", "reactive"),
        )

        val parsed = ThemeSchema.parseAny(packJson)
        assertTrue(parsed.isPack)
        assertTrue(parsed.isSuccess)
        assertEquals("Duo Matte Pack", parsed.packName)
        assertEquals("Community", parsed.packAuthor)
        assertEquals(2, parsed.entries.size)
        assertEquals(ThemeRegistry.THEME_STEALTH_RGB.backgroundColor, parsed.entries[0].theme.backgroundColor)
        assertEquals(ThemeRegistry.THEME_PEARL_RGB.backgroundColor, parsed.entries[1].theme.backgroundColor)

        // Inject one invalid entry into the pack; the valid themes must still parse cleanly
        val root = JSONObject(packJson)
        root.getJSONArray("themes").put(JSONObject().put("id", "broken_only"))
        val partial = ThemeSchema.parseAny(root.toString())
        assertTrue(partial.isPack)
        assertTrue(partial.hasThemes)
        assertEquals(2, partial.entries.size)
        assertEquals(1, partial.errors.size)
    }

    @Test
    fun testMinimalHandAuthoredThemeDerivation() {
        val minimal = """
            {
              "name": "Midnight Mint",
              "colors": {
                "background": "#0E1418",
                "key": "#182228",
                "label": "#E6F4F1",
                "accent": "#2DD4BF"
              }
            }
        """.trimIndent()

        val parsed = ThemeSchema.parseAny(minimal)
        assertTrue(parsed.hasThemes)
        assertTrue(parsed.errors.isEmpty())
        val theme = parsed.entries.first().theme
        assertEquals("Midnight Mint", theme.nameEnglish)
        assertEquals("Midnight Mint", theme.nameBengali)
        assertEquals(0xFF0E1418.toInt(), theme.backgroundColor)
        assertEquals(0xFF2DD4BF.toInt(), theme.accentColor)
        assertTrue(theme.isDark)
        assertEquals(0x402DD4BF, theme.rippleColor)
    }

    @Test
    fun testLegacySignedIntFormatBackwardCompatibility() {
        val legacy = JSONObject().apply {
            put("id", "legacy_custom")
            put("nameEnglish", "Old Theme")
            put("nameBengali", "পুরনো থিম")
            put("backgroundColor", 0xFF101010.toInt())
            put("keyNormalColor", 0xFF202020.toInt())
            put("keyShiftColor", 0xFF181818.toInt())
            put("keySpaceColor", 0xFF242424.toInt())
            put("keyHasantaColor", 0xFF2A2A2A.toInt())
            put("keyBorderColor", 0xFF333333.toInt())
            put("labelColor", 0xFFFFFFFF.toInt())
            put("labelDimColor", 0xFFAAAAAA.toInt())
            put("accentColor", 0xFF00E5B8.toInt())
            put("isRgbChroma", true)
            put("chromaMode", "FUTURE_UNKNOWN_MODE")
            put("surfaceStyle", "FUTURE_UNKNOWN_SURFACE")
        }

        val entry = ThemeSchema.parseThemeObject(legacy)
        assertEquals(0xFF101010.toInt(), entry.theme.backgroundColor)
        assertEquals(ChromaMode.RAINBOW_FLOW, entry.theme.chromaMode)
        assertEquals(KeySurfaceStyle.STANDARD, entry.theme.surfaceStyle)
        assertTrue(entry.warnings.any { it.contains("FUTURE_UNKNOWN_MODE") })
        assertTrue(entry.warnings.any { it.contains("FUTURE_UNKNOWN_SURFACE") })
    }

    @Test
    fun testShareLinkSingleAndPackRoundTrip() {
        val singleLink = ThemeSchema.encodeShareCode(ThemeRegistry.THEME_PEARL_RGB)
        assertTrue(singleLink.startsWith("lekhani://theme?v=1&d="))
        assertTrue(ThemeSchema.isShareLink(singleLink))

        val singleParsed = ThemeSchema.parseAny(singleLink)
        assertFalse(singleParsed.isPack)
        assertTrue(singleParsed.isSuccess)
        assertEquals(ThemeRegistry.THEME_PEARL_RGB.backgroundColor, singleParsed.entries.first().theme.backgroundColor)

        val packLink = ThemeSchema.encodePackShareCode(
            themes = listOf(ThemeRegistry.THEME_STEALTH_RGB, ThemeRegistry.THEME_PEARL_RGB),
            packName = "Reactive Duo",
        )
        assertTrue(packLink.startsWith("lekhani://theme-pack?v=1&d="))
        val packParsed = ThemeSchema.parseAny(packLink)
        assertTrue(packParsed.isPack)
        assertTrue(packParsed.isSuccess)
        assertEquals(2, packParsed.entries.size)

        val badLink = ThemeSchema.parseAny("lekhani://theme?v=1&d=%%%not-valid%%%")
        assertFalse(badLink.hasThemes)
        assertTrue(badLink.errors.isNotEmpty())
    }

    @Test
    fun testColorHexShorthandAndCollisionFreeIds() {
        assertEquals(0xFFFFFFFF.toInt(), ThemeSchema.parseColorHex("#FFF"))
        assertEquals(0x88FF00AA.toInt(), ThemeSchema.parseColorHex("#8F0A"))
        assertEquals(0xFF123456.toInt(), ThemeSchema.parseColorHex("0xFF123456"))
        assertNotNull(ThemeSchema.parseColorHex("#123456"))

        val preset = ThemeRegistry.THEME_FLOW_TEAL
        val existing = setOf(preset.id)
        val minted1 = ThemeSchema.mintImportedTheme(preset, existing)
        val minted2 = ThemeSchema.mintImportedTheme(preset, existing + minted1.id)
        assertNotEquals(preset.id, minted1.id)
        assertNotEquals(minted1.id, minted2.id)
        assertTrue(minted1.isCustom)
    }

    @Test
    fun testBareJsonArrayPackImport() {
        val arr = "[${ThemeSchema.encodeThemeObject(ThemeRegistry.THEME_STEALTH_RGB)},${ThemeSchema.encodeThemeObject(ThemeRegistry.THEME_PEARL_RGB)}]"
        val parsed = ThemeSchema.parseAny(arr)
        assertTrue(parsed.isPack)
        assertTrue(parsed.isSuccess)
        assertEquals(2, parsed.entries.size)
    }

    @Test
    fun testStripCustomizationRoundTripAndDefaults() {
        // Default preset keeps auto-derived strip values and emits no extra strip fields
        val base = ThemeRegistry.THEME_FLOW_TEAL
        val baseJson = ThemeSchema.encodeThemeObject(base)
        assertEquals(base.backgroundColor, base.resolvedStripBgColor())
        assertEquals(base.labelColor, base.resolvedStripTextColor())
        assertEquals(base.accentColor, base.resolvedStripAccentColor())
        assertEquals(StripStyle.PILL, base.stripStyle)
        assertTrue(base.stripShowDividers)
        assertFalse(base.stripShowHairline)

        val baseParsed = ThemeSchema.parseThemeObject(baseJson).theme
        assertEquals(0, baseParsed.stripBgColor)
        assertEquals(0, baseParsed.stripTextColor)
        assertEquals(0, baseParsed.stripAccentColor)
        assertEquals(StripStyle.PILL, baseParsed.stripStyle)
        assertTrue(baseParsed.stripShowDividers)
        assertFalse(baseParsed.stripShowHairline)

        // Custom strip values round-trip cleanly through ThemeSchema JSON
        val custom = base.copy(
            id = "custom_strip_test",
            isCustom = true,
            stripBgColor = 0xFF102030.toInt(),
            stripTextColor = 0xFFEEFFDD.toInt(),
            stripAccentColor = 0xFFFF8800.toInt(),
            stripStyle = StripStyle.UNDERLINE,
            stripShowDividers = false,
            stripShowHairline = true,
        )
        val encoded = ThemeSchema.encodeThemeObject(custom)
        val decoded = ThemeSchema.parseThemeObject(encoded).theme
        assertEquals(0xFF102030.toInt(), decoded.stripBgColor)
        assertEquals(0xFFEEFFDD.toInt(), decoded.stripTextColor)
        assertEquals(0xFFFF8800.toInt(), decoded.stripAccentColor)
        assertEquals(StripStyle.UNDERLINE, decoded.stripStyle)
        assertFalse(decoded.stripShowDividers)
        assertTrue(decoded.stripShowHairline)
        assertEquals(0xFF102030.toInt(), decoded.resolvedStripBgColor())
        assertEquals(0xFFEEFFDD.toInt(), decoded.resolvedStripTextColor())
        assertEquals(0xFFFF8800.toInt(), decoded.resolvedStripAccentColor())

        // Unknown stripStyle degrades safely to PILL with a warning
        encoded.getJSONObject("style").put("stripStyle", "NON_EXISTENT")
        val fallback = ThemeSchema.parseThemeObject(encoded)
        assertEquals(StripStyle.PILL, fallback.theme.stripStyle)
        assertTrue(fallback.warnings.any { it.contains("stripStyle") })
    }
}
