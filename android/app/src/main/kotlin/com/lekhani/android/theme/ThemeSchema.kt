package com.lekhani.android.theme

import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Locale
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/**
 * ThemeSchema
 *
 * Versioned, human-readable, forward-compatible serialization API for sharing
 * single Lekhani themes or curated theme packs (collections).
 *
 * Supported input formats (auto-detected by [parseAny]):
 * - `lekhani-theme` v1 envelope JSON (single theme)
 * - `lekhani-theme-pack` v1 envelope JSON (collection of themes)
 * - Minimal hand-authored JSON (only `background`, `key`, `label`, `accent` required;
 *   remaining tokens derived automatically)
 * - Bare JSON array `[ { ... }, { ... } ]`
 * - Legacy flat `KeyboardTheme.toJson()` JSON (signed decimal ARGB ints)
 * - Compact offline share links: `lekhani://theme?v=1&d=...` or `lekhani://theme-pack?v=1&d=...`
 */
object ThemeSchema {

    const val CURRENT_VERSION = 1
    const val FORMAT_SINGLE = "lekhani-theme"
    const val FORMAT_PACK = "lekhani-theme-pack"
    const val SHARE_SCHEME = "lekhani"
    const val SHARE_HOST_SINGLE = "theme"
    const val SHARE_HOST_PACK = "theme-pack"
    const val FILE_EXT_SINGLE = ".lekhani-theme.json"
    const val FILE_EXT_PACK = ".lekhani-theme-pack.json"

    const val MAX_INPUT_CHARS = 2 * 1024 * 1024
    const val MAX_DECOMPRESSED_BYTES = 2 * 1024 * 1024
    const val MAX_PACK_THEMES = 50

    data class ParsedThemeEntry(
        val theme: KeyboardTheme,
        val sourceId: String,
        val warnings: List<String> = emptyList(),
    )

    data class ThemeParseResult(
        val isPack: Boolean,
        val schemaVersion: Int,
        val packName: String = "",
        val packAuthor: String = "",
        val packDescription: String = "",
        val packTags: List<String> = emptyList(),
        val entries: List<ParsedThemeEntry> = emptyList(),
        val errors: List<String> = emptyList(),
    ) {
        val hasThemes: Boolean get() = entries.isNotEmpty()
        val isSuccess: Boolean get() = entries.isNotEmpty() && errors.isEmpty()
    }

    // ── Hex / Color Formatting & Parsing ─────────────────────────────────────

    fun formatColorHex(argb: Int): String = String.format(Locale.US, "#%08X", argb)

    /**
     * Parses a color from either a JSON hex string (`#RGB`, `#ARGB`, `#RRGGBB`, `#AARRGGBB`,
     * `0xAARRGGBB`) or a legacy signed 32-bit ARGB integer.
     */
    fun parseColorValue(value: Any?): Int? {
        return when (value) {
            is Int -> value
            is Long -> value.toInt()
            is Number -> value.toInt()
            is String -> parseColorHex(value)
            else -> null
        }
    }

    fun parseColorHex(raw: String): Int? {
        val s = raw.trim()
        if (s.isEmpty()) return null
        val hex = when {
            s.startsWith("#") -> s.substring(1)
            s.startsWith("0x", ignoreCase = true) -> s.substring(2)
            else -> s
        }
        return try {
            when (hex.length) {
                3 -> {
                    val r = hex[0].toString().repeat(2)
                    val g = hex[1].toString().repeat(2)
                    val b = hex[2].toString().repeat(2)
                    "FF$r$g$b".toLong(16).toInt()
                }
                4 -> {
                    val a = hex[0].toString().repeat(2)
                    val r = hex[1].toString().repeat(2)
                    val g = hex[2].toString().repeat(2)
                    val b = hex[3].toString().repeat(2)
                    "$a$r$g$b".toLong(16).toInt()
                }
                6 -> "FF$hex".toLong(16).toInt()
                8 -> hex.toLong(16).toInt()
                else -> null
            }
        } catch (_: NumberFormatException) {
            null
        }
    }

    // ── Serialization (Theme -> v1 JSON) ─────────────────────────────────────

    fun encodeThemeObject(theme: KeyboardTheme): JSONObject {
        val colors = JSONObject().apply {
            put("background", formatColorHex(theme.backgroundColor))
            put("key", formatColorHex(theme.keyNormalColor))
            put("shift", formatColorHex(theme.keyShiftColor))
            put("space", formatColorHex(theme.keySpaceColor))
            put("special", formatColorHex(theme.keyHasantaColor))
            put("border", formatColorHex(theme.keyBorderColor))
            put("label", formatColorHex(theme.labelColor))
            put("labelDim", formatColorHex(theme.labelDimColor))
            put("accent", formatColorHex(theme.accentColor))
            put("ripple", formatColorHex(theme.rippleColor))
            put("glideStroke", formatColorHex(theme.glideStrokeColor))
            put("glideGlow", formatColorHex(theme.glideGlowColor))
        }

        val chroma = JSONObject().apply {
            put("enabled", theme.isRgbChroma)
            put("mode", theme.chromaMode.name)
            put("style", theme.chromaStyle.name)
        }

        val style = JSONObject().apply {
            put("cornerRadiusScale", theme.cornerRadiusScale.toDouble())
            put("borderWidthDp", theme.borderWidthDp.toDouble())
            put("rippleRadiusScale", theme.rippleRadiusScale.toDouble())
            put("rippleDurationMs", theme.rippleDurationMs)
            put("rippleHueStep", theme.rippleHueStep.toDouble())
            put("rippleStyle", theme.rippleStyle.name)
            put("isFlat", theme.isFlat)
            put("keyShadowDp", theme.keyShadowDp.toDouble())
            put("chromaSpeedScale", theme.chromaSpeedScale.toDouble())
            put("glowIntensity", theme.glowIntensity.toDouble())
            put("artworkOpacity", theme.artworkOpacity.toDouble())
            if (theme.wallpaperUri.isNotBlank()) {
                put("wallpaperUri", theme.wallpaperUri)
                put("wallpaperOpacity", theme.wallpaperOpacity.toDouble())
                put("wallpaperDim", theme.wallpaperDim.toDouble())
                put("wallpaperBlur", theme.wallpaperBlur.toDouble())
                put("wallpaperZoom", theme.wallpaperZoom.toDouble())
            }
            if (theme.stripBgColor != 0) {
                put("stripBgColor", formatColorHex(theme.stripBgColor))
            }
            if (theme.stripTextColor != 0) {
                put("stripTextColor", formatColorHex(theme.stripTextColor))
            }
            if (theme.stripAccentColor != 0) {
                put("stripAccentColor", formatColorHex(theme.stripAccentColor))
            }
            if (theme.stripStyle != StripStyle.PILL) {
                put("stripStyle", theme.stripStyle.name)
            }
            if (!theme.stripShowDividers) {
                put("stripShowDividers", false)
            }
            if (theme.stripShowHairline) {
                put("stripShowHairline", true)
            }
            put("glassOpacity", theme.glassOpacity.toDouble())
            if (theme.pressEffect != PressEffect.NONE) {
                put("pressEffect", theme.pressEffect.name)
            }
            if (theme.pressEffectsMask != 0) {
                put("pressEffectsMask", theme.pressEffectsMask)
            }
            if (theme.fontStyle.isNotBlank()) {
                put("fontStyle", theme.fontStyle)
            }
            if (theme.pairedThemeId.isNotBlank()) {
                put("pairedThemeId", theme.pairedThemeId)
            }
            if (theme.soundPack.isNotBlank()) {
                put("soundPack", theme.soundPack)
            }
            if (theme.hapticDurationMs >= 0) {
                put("hapticDurationMs", theme.hapticDurationMs)
            }
            if (theme.hasGradient()) {
                put("bgGradStart", formatColorHex(theme.bgGradStart))
                put("bgGradEnd", formatColorHex(theme.bgGradEnd))
                put("bgGradAngle", theme.bgGradAngle.toDouble())
            }
        }

        return JSONObject().apply {
            put("id", theme.id)
            put("nameEnglish", theme.nameEnglish)
            put("nameBengali", theme.nameBengali)
            if (theme.author.isNotBlank()) put("author", theme.author)
            if (theme.description.isNotBlank()) put("description", theme.description)
            if (theme.tags.isNotEmpty()) {
                val tagArr = JSONArray()
                theme.tags.forEach { if (it.isNotBlank()) tagArr.put(it.trim()) }
                put("tags", tagArr)
            }
            put("isDark", theme.isDark)
            put("isCustom", theme.isCustom)
            put("category", theme.category.name)
            put("surfaceStyle", theme.surfaceStyle.name)
            put("colors", colors)
            put("chroma", chroma)
            put("style", style)
            if (theme.extensionsJson.isNotBlank()) {
                try {
                    put("extensions", JSONObject(theme.extensionsJson))
                } catch (_: Exception) {
                    // Omit invalid extensions payload
                }
            }
        }
    }

    /**
     * Encodes a single theme into a shareable `lekhani-theme` v1 JSON envelope.
     */
    fun encodeSinglePackage(
        theme: KeyboardTheme,
        pretty: Boolean = true,
    ): String {
        val root = JSONObject().apply {
            put("format", FORMAT_SINGLE)
            put("schemaVersion", CURRENT_VERSION)
            put("name", theme.nameEnglish.ifBlank { theme.nameBengali })
            if (theme.author.isNotBlank()) put("author", theme.author)
            if (theme.description.isNotBlank()) put("description", theme.description)
            if (theme.tags.isNotEmpty()) {
                val tagArr = JSONArray()
                theme.tags.forEach { if (it.isNotBlank()) tagArr.put(it.trim()) }
                put("tags", tagArr)
            }
            put("theme", encodeThemeObject(theme))
        }
        return if (pretty) root.toString(2) else root.toString()
    }

    /**
     * Encodes a collection of themes into a shareable `lekhani-theme-pack` v1 JSON envelope.
     */
    fun encodePackPackage(
        themes: List<KeyboardTheme>,
        packName: String,
        author: String = "",
        description: String = "",
        tags: List<String> = emptyList(),
        pretty: Boolean = true,
    ): String {
        val array = JSONArray()
        themes.take(MAX_PACK_THEMES).forEach { array.put(encodeThemeObject(it)) }
        val root = JSONObject().apply {
            put("format", FORMAT_PACK)
            put("schemaVersion", CURRENT_VERSION)
            put("name", packName.ifBlank { "Lekhani Theme Pack" })
            if (author.isNotBlank()) put("author", author.trim())
            if (description.isNotBlank()) put("description", description.trim())
            if (tags.isNotEmpty()) {
                val tagArr = JSONArray()
                tags.forEach { if (it.isNotBlank()) tagArr.put(it.trim()) }
                put("tags", tagArr)
            }
            put("themes", array)
        }
        return if (pretty) root.toString(2) else root.toString()
    }

    // ── Compact Share Link Codec (lekhani://theme?v=1&d=...) ─────────────────

    fun encodeShareCode(theme: KeyboardTheme): String {
        val minified = encodeSinglePackage(theme, pretty = false)
        val compressed = gzipCompress(minified.toByteArray(Charsets.UTF_8))
        return "$SHARE_SCHEME://$SHARE_HOST_SINGLE?v=$CURRENT_VERSION&d=${base64UrlEncode(compressed)}"
    }

    fun encodePackShareCode(
        themes: List<KeyboardTheme>,
        packName: String,
        author: String = "",
        description: String = "",
        tags: List<String> = emptyList(),
    ): String {
        val minified = encodePackPackage(themes, packName, author, description, tags, pretty = false)
        val compressed = gzipCompress(minified.toByteArray(Charsets.UTF_8))
        return "$SHARE_SCHEME://$SHARE_HOST_PACK?v=$CURRENT_VERSION&d=${base64UrlEncode(compressed)}"
    }

    fun isShareLink(raw: String): Boolean {
        val trimmed = raw.trim()
        return trimmed.startsWith("$SHARE_SCHEME://$SHARE_HOST_SINGLE?", ignoreCase = true) ||
            trimmed.startsWith("$SHARE_SCHEME://$SHARE_HOST_PACK?", ignoreCase = true)
    }

    // ── Safe Parsing & Validation ────────────────────────────────────────────

    /**
     * Auto-detects and parses any supported Lekhani theme format:
     * share link, single v1 package, pack v1 package, bare JSON array, legacy flat JSON,
     * or minimal hand-authored JSON.
     */
    fun parseAny(rawInput: String): ThemeParseResult {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) {
            return ThemeParseResult(
                isPack = false,
                schemaVersion = CURRENT_VERSION,
                errors = listOf("Empty theme data"),
            )
        }
        if (trimmed.length > MAX_INPUT_CHARS) {
            return ThemeParseResult(
                isPack = false,
                schemaVersion = CURRENT_VERSION,
                errors = listOf("Theme payload exceeds maximum size (2 MB)"),
            )
        }

        // 1. Compact share link (`lekhani://theme?v=1&d=...` or `lekhani://theme-pack?v=1&d=...`)
        if (isShareLink(trimmed)) {
            val decoded = decodeShareLinkPayload(trimmed)
                ?: return ThemeParseResult(
                    isPack = trimmed.startsWith("$SHARE_SCHEME://$SHARE_HOST_PACK", ignoreCase = true),
                    schemaVersion = CURRENT_VERSION,
                    errors = listOf("Invalid or corrupted Lekhani theme share link"),
                )
            return parseAny(decoded)
        }

        // 2. Bare JSON array of themes
        if (trimmed.startsWith("[")) {
            return try {
                val arr = JSONArray(trimmed)
                parseThemeArray(arr, CURRENT_VERSION, "Imported Pack", "", "", emptyList())
            } catch (e: Exception) {
                ThemeParseResult(
                    isPack = true,
                    schemaVersion = CURRENT_VERSION,
                    errors = listOf("Invalid theme pack JSON: ${e.message ?: "parse error"}"),
                )
            }
        }

        // 3. JSON object (v1 single, v1 pack, minimal flat, or legacy flat)
        return try {
            val root = JSONObject(trimmed)
            val format = root.optString("format", "").trim().lowercase(Locale.US)
            val version = root.optInt("schemaVersion", CURRENT_VERSION)

            when {
                format == FORMAT_PACK || (root.has("themes") && root.optJSONArray("themes") != null) -> {
                    val arr = root.optJSONArray("themes") ?: JSONArray()
                    val packName = root.optString("name", "Imported Theme Pack").trim()
                    val packAuthor = root.optString("author", "").trim()
                    val packDescription = root.optString("description", "").trim()
                    val packTags = parseStringArray(root.optJSONArray("tags"))
                    val result = parseThemeArray(arr, version, packName, packAuthor, packDescription, packTags)
                    if (version > CURRENT_VERSION) {
                        val updatedEntries = result.entries.mapIndexed { idx, entry ->
                            if (idx == 0) {
                                entry.copy(warnings = entry.warnings + "Pack uses newer schema v$version; some fields may be ignored.")
                            } else entry
                        }
                        result.copy(entries = updatedEntries)
                    } else {
                        result
                    }
                }
                format == FORMAT_SINGLE && root.optJSONObject("theme") != null -> {
                    val themeObj = root.getJSONObject("theme")
                    val entry = parseThemeObject(
                        obj = themeObj,
                        fallbackAuthor = root.optString("author", ""),
                        fallbackDescription = root.optString("description", ""),
                        fallbackTags = parseStringArray(root.optJSONArray("tags")),
                        schemaVersion = version,
                    )
                    val warnings = if (version > CURRENT_VERSION) {
                        entry.warnings + "Theme uses newer schema v$version; some fields may be ignored."
                    } else entry.warnings
                    ThemeParseResult(
                        isPack = false,
                        schemaVersion = version,
                        packName = root.optString("name", entry.theme.nameEnglish),
                        packAuthor = entry.theme.author,
                        packDescription = entry.theme.description,
                        packTags = entry.theme.tags,
                        entries = listOf(entry.copy(warnings = warnings)),
                    )
                }
                else -> {
                    // Legacy flat JSON or minimal hand-authored JSON
                    val entry = parseThemeObject(root, schemaVersion = version)
                    ThemeParseResult(
                        isPack = false,
                        schemaVersion = version,
                        packName = entry.theme.nameEnglish,
                        packAuthor = entry.theme.author,
                        packDescription = entry.theme.description,
                        packTags = entry.theme.tags,
                        entries = listOf(entry),
                    )
                }
            }
        } catch (e: Exception) {
            ThemeParseResult(
                isPack = false,
                schemaVersion = CURRENT_VERSION,
                errors = listOf("Invalid theme JSON: ${e.message ?: "parse error"}"),
            )
        }
    }

    private fun parseThemeArray(
        arr: JSONArray,
        version: Int,
        packName: String,
        packAuthor: String,
        packDescription: String,
        packTags: List<String>,
    ): ThemeParseResult {
        if (arr.length() == 0) {
            return ThemeParseResult(
                isPack = true,
                schemaVersion = version,
                packName = packName,
                packAuthor = packAuthor,
                packDescription = packDescription,
                packTags = packTags,
                errors = listOf("Theme pack contains no themes"),
            )
        }

        val entries = mutableListOf<ParsedThemeEntry>()
        val errors = mutableListOf<String>()
        val count = arr.length().coerceAtMost(MAX_PACK_THEMES)
        if (arr.length() > MAX_PACK_THEMES) {
            errors.add("Pack truncated to first $MAX_PACK_THEMES themes (found ${arr.length()})")
        }

        for (i in 0 until count) {
            val item = arr.optJSONObject(i)
            if (item == null) {
                errors.add("Entry #${i + 1} is not a valid JSON object")
                continue
            }
            try {
                entries.add(
                    parseThemeObject(
                        obj = item,
                        fallbackAuthor = packAuthor,
                        fallbackDescription = "",
                        fallbackTags = packTags,
                        schemaVersion = version,
                    )
                )
            } catch (e: Exception) {
                errors.add("Entry #${i + 1} failed to parse: ${e.message ?: "invalid fields"}")
            }
        }

        return ThemeParseResult(
            isPack = true,
            schemaVersion = version,
            packName = packName,
            packAuthor = packAuthor,
            packDescription = packDescription,
            packTags = packTags,
            entries = entries,
            errors = errors,
        )
    }

    /**
     * Parses a single theme JSON object (supports v1 nested `colors`/`chroma`/`style`
     * as well as legacy flat keys and minimal 4-color definitions).
     */
    fun parseThemeObject(
        obj: JSONObject,
        fallbackAuthor: String = "",
        fallbackDescription: String = "",
        fallbackTags: List<String> = emptyList(),
        schemaVersion: Int = CURRENT_VERSION,
    ): ParsedThemeEntry {
        val warnings = mutableListOf<String>()
        val colorsObj = obj.optJSONObject("colors")
        val chromaObj = obj.optJSONObject("chroma")
        val styleObj = obj.optJSONObject("style")

        fun readColor(newKey: String, legacyKey: String, fallback: Int, required: Boolean = false): Int {
            val raw = when {
                colorsObj != null && colorsObj.has(newKey) -> colorsObj.opt(newKey)
                colorsObj != null && colorsObj.has(legacyKey) -> colorsObj.opt(legacyKey)
                obj.has(legacyKey) -> obj.opt(legacyKey)
                obj.has(newKey) -> obj.opt(newKey)
                else -> null
            }
            if (raw == null || raw == JSONObject.NULL) {
                if (required) {
                    throw IllegalArgumentException("Missing required color '$newKey'")
                }
                return fallback
            }
            val parsed = parseColorValue(raw)
            if (parsed == null) {
                if (required) {
                    throw IllegalArgumentException("Invalid color value for '$newKey': $raw")
                }
                warnings.add("Invalid color '$newKey', used derived default")
                return fallback
            }
            return parsed
        }

        // Core required colors (must provide at least background & key & label, or legacy keys)
        val hasAnyColor = (colorsObj != null && colorsObj.length() > 0) ||
            obj.has("backgroundColor") || obj.has("background") ||
            obj.has("keyNormalColor") || obj.has("key")
        if (!hasAnyColor) {
            throw IllegalArgumentException("No color tokens found in theme")
        }

        val background = readColor("background", "backgroundColor", 0xFF12151A.toInt())
        val isDarkFallback = ThemeContrastUtils.isDarkColor(background)
        val keyNormal = readColor(
            "key",
            "keyNormalColor",
            if (isDarkFallback) 0xFF1C2128.toInt() else 0xFFFFFFFF.toInt(),
        )
        val isDark = if (obj.has("isDark")) obj.optBoolean("isDark", isDarkFallback) else isDarkFallback
        val defaultLabel = if (ThemeContrastUtils.isDarkColor(keyNormal)) 0xFFE8ECF2.toInt() else 0xFF181D26.toInt()
        val label = readColor("label", "labelColor", defaultLabel)
        val accent = readColor("accent", "accentColor", 0xFF00E5B8.toInt())
        val shift = readColor("shift", "keyShiftColor", blendToward(keyNormal, background, 0.25f))
        val space = readColor("space", "keySpaceColor", keyNormal)
        val special = readColor("special", "keyHasantaColor", blendToward(keyNormal, accent, 0.16f))
        val border = readColor(
            "border",
            "keyBorderColor",
            if (isDark) 0x33FFFFFF else 0x22000000,
        )
        val labelDim = readColor(
            "labelDim",
            "labelDimColor",
            withAlpha(label, 0xA8),
        )
        val ripple = readColor("ripple", "rippleColor", withAlpha(accent, 0x40))
        val glideStroke = readColor("glideStroke", "glideStrokeColor", accent)
        val glideGlow = readColor("glideGlow", "glideGlowColor", withAlpha(glideStroke, 0x40))

        // Metadata
        val sourceId = obj.optString("id", "").trim().ifBlank { "imported_${System.nanoTime()}" }
        val rawEnglish = obj.optString("nameEnglish", obj.optString("name", "")).trim()
        val rawBengali = obj.optString("nameBengali", "").trim()
        val nameEnglish = rawEnglish.ifBlank { rawBengali.ifBlank { "Custom Theme" } }
        val nameBengali = rawBengali.ifBlank { nameEnglish }
        val author = obj.optString("author", fallbackAuthor).trim()
        val description = obj.optString("description", fallbackDescription).trim()
        val tags = parseStringArray(obj.optJSONArray("tags")).ifEmpty { fallbackTags }

        // Enums with friendly warnings instead of silent failure
        val rawCat = obj.optString("category", ThemeCategory.CUSTOM.name).trim()
        val category = try {
            ThemeCategory.valueOf(rawCat)
        } catch (_: Exception) {
            if (rawCat.isNotEmpty()) warnings.add("Unknown category '$rawCat', used CUSTOM")
            ThemeCategory.CUSTOM
        }

        val isChroma = when {
            chromaObj != null && chromaObj.has("enabled") -> chromaObj.optBoolean("enabled", false)
            else -> obj.optBoolean("isRgbChroma", false)
        }
        val rawMode = when {
            chromaObj != null && chromaObj.has("mode") -> chromaObj.optString("mode", "")
            else -> obj.optString("chromaMode", "")
        }.trim()
        val chromaMode = if (rawMode.isEmpty()) {
            if (isChroma) ChromaMode.RAINBOW_FLOW else ChromaMode.NONE
        } else {
            try {
                ChromaMode.valueOf(rawMode)
            } catch (_: Exception) {
                warnings.add("Unknown chromaMode '$rawMode', used fallback")
                if (isChroma) ChromaMode.RAINBOW_FLOW else ChromaMode.NONE
            }
        }
        val rawStyle = when {
            chromaObj != null && chromaObj.has("style") -> chromaObj.optString("style", "")
            else -> obj.optString("chromaStyle", "")
        }.trim()
        val chromaStyle = if (rawStyle.isEmpty()) {
            ChromaStyle.FULL_BORDER
        } else {
            try {
                ChromaStyle.valueOf(rawStyle)
            } catch (_: Exception) {
                warnings.add("Unknown chromaStyle '$rawStyle', used FULL_BORDER")
                ChromaStyle.FULL_BORDER
            }
        }
        val rawSurface = obj.optString("surfaceStyle", KeySurfaceStyle.STANDARD.name).trim()
        val surfaceStyle = try {
            KeySurfaceStyle.valueOf(rawSurface)
        } catch (_: Exception) {
            if (rawSurface.isNotEmpty()) warnings.add("Unknown surfaceStyle '$rawSurface', used STANDARD")
            KeySurfaceStyle.STANDARD
        }

        // Creative shape & reactive ripple tuning (clamped to safe visual bounds)
        val cornerRadiusScale = (styleObj?.optDouble("cornerRadiusScale", obj.optDouble("cornerRadiusScale", 1.0)) ?: 1.0)
            .toFloat()
            .let { if (it.isFinite()) it.coerceIn(0.4f, 1.8f) else 1.0f }
        val borderWidthDp = (styleObj?.optDouble("borderWidthDp", obj.optDouble("borderWidthDp", 1.0)) ?: 1.0)
            .toFloat()
            .let { if (it.isFinite()) it.coerceIn(0f, 3.0f) else 1.0f }
        val rippleRadiusScale = (styleObj?.optDouble("rippleRadiusScale", obj.optDouble("rippleRadiusScale", 1.0)) ?: 1.0)
            .toFloat()
            .let { if (it.isFinite()) it.coerceIn(0.5f, 1.8f) else 1.0f }
        val rippleDurationMs = (styleObj?.optInt("rippleDurationMs", obj.optInt("rippleDurationMs", 460)) ?: 460)
            .coerceIn(180, 1000)
        val rippleHueStep = (styleObj?.optDouble("rippleHueStep", obj.optDouble("rippleHueStep", 48.0)) ?: 48.0)
            .toFloat()
            .let { if (it.isFinite()) it.coerceIn(0f, 180f) else 48.0f }
        val rawRippleStyle = (styleObj?.optString("rippleStyle", "") ?: obj.optString("rippleStyle", "")).trim()
        val rippleStyle = if (rawRippleStyle.isEmpty()) {
            RippleStyle.RING
        } else {
            try {
                RippleStyle.valueOf(rawRippleStyle)
            } catch (_: Exception) {
                warnings.add("Unknown rippleStyle '$rawRippleStyle', used RING")
                RippleStyle.RING
            }
        }
        val isFlat = styleObj?.optBoolean("isFlat", obj.optBoolean("isFlat", false)) ?: obj.optBoolean("isFlat", false)
        val keyShadowDp = (styleObj?.optDouble("keyShadowDp", obj.optDouble("keyShadowDp", 0.0)) ?: 0.0)
            .toFloat()
            .let { if (it.isFinite()) it.coerceIn(0f, 6f) else 0f }
        val bgGradStart = parseColorValue(styleObj?.opt("bgGradStart") ?: obj.opt("bgGradStart")) ?: 0
        val bgGradEnd = parseColorValue(styleObj?.opt("bgGradEnd") ?: obj.opt("bgGradEnd")) ?: 0
        val bgGradAngle = (styleObj?.optDouble("bgGradAngle", obj.optDouble("bgGradAngle", 135.0)) ?: 135.0)
            .toFloat()
            .let { if (it.isFinite()) ((it % 360f) + 360f) % 360f else 135f }
        val chromaSpeedScale = (styleObj?.optDouble("chromaSpeedScale", obj.optDouble("chromaSpeedScale", 1.0)) ?: 1.0)
            .toFloat()
            .let { if (it.isFinite()) it.coerceIn(0.4f, 2.2f) else 1.0f }
        val glowIntensity = (styleObj?.optDouble("glowIntensity", obj.optDouble("glowIntensity", 1.0)) ?: 1.0)
            .toFloat()
            .let { if (it.isFinite()) it.coerceIn(0.3f, 1.6f) else 1.0f }
        val artworkOpacity = (styleObj?.optDouble("artworkOpacity", obj.optDouble("artworkOpacity", 1.0)) ?: 1.0)
            .toFloat()
            .let { if (it.isFinite()) it.coerceIn(0.2f, 1.4f) else 1.0f }
        val wallpaperUri = (styleObj?.optString("wallpaperUri", "") ?: "").ifBlank { obj.optString("wallpaperUri", "") }
        val wallpaperOpacity = (styleObj?.optDouble("wallpaperOpacity", obj.optDouble("wallpaperOpacity", 0.35)) ?: 0.35)
            .toFloat().let { if (it.isFinite()) it.coerceIn(0f, 1f) else 0.35f }
        val wallpaperDim = (styleObj?.optDouble("wallpaperDim", obj.optDouble("wallpaperDim", 0.25)) ?: 0.25)
            .toFloat().let { if (it.isFinite()) it.coerceIn(0f, 0.85f) else 0.25f }
        val wallpaperBlur = (styleObj?.optDouble("wallpaperBlur", obj.optDouble("wallpaperBlur", 0.0)) ?: 0.0)
            .toFloat().let { if (it.isFinite()) it.coerceIn(0f, 1f) else 0f }
        val wallpaperZoom = (styleObj?.optDouble("wallpaperZoom", obj.optDouble("wallpaperZoom", 1.0)) ?: 1.0)
            .toFloat().let { if (it.isFinite()) it.coerceIn(1f, 2.5f) else 1.0f }
        val stripBgRaw = (styleObj?.optString("stripBgColor", "") ?: "").ifBlank { obj.optString("stripBgColor", "") }
        val stripBgColor = if (stripBgRaw.isNotBlank()) parseColorHex(stripBgRaw) ?: 0 else 0
        val stripTextRaw = (styleObj?.optString("stripTextColor", "") ?: "").ifBlank { obj.optString("stripTextColor", "") }
        val stripTextColor = if (stripTextRaw.isNotBlank()) parseColorHex(stripTextRaw) ?: 0 else 0
        val stripAccentRaw = (styleObj?.optString("stripAccentColor", "") ?: "").ifBlank { obj.optString("stripAccentColor", "") }
        val stripAccentColor = if (stripAccentRaw.isNotBlank()) parseColorHex(stripAccentRaw) ?: 0 else 0
        val rawStripStyle = (styleObj?.optString("stripStyle", "") ?: obj.optString("stripStyle", "")).trim()
        val stripStyle = if (rawStripStyle.isEmpty()) {
            StripStyle.PILL
        } else {
            try {
                StripStyle.valueOf(rawStripStyle)
            } catch (_: Exception) {
                warnings.add("Unknown stripStyle '$rawStripStyle', used PILL")
                StripStyle.PILL
            }
        }
        val stripShowDividers = styleObj?.optBoolean("stripShowDividers", obj.optBoolean("stripShowDividers", true))
            ?: obj.optBoolean("stripShowDividers", true)
        val stripShowHairline = styleObj?.optBoolean("stripShowHairline", obj.optBoolean("stripShowHairline", false))
            ?: obj.optBoolean("stripShowHairline", false)
        val glassOpacity = (styleObj?.optDouble("glassOpacity", obj.optDouble("glassOpacity", 1.0)) ?: 1.0)
            .toFloat()
            .let { if (it.isFinite()) it.coerceIn(0.4f, 1.4f) else 1.0f }
        val rawPressEffect = (styleObj?.optString("pressEffect", "") ?: obj.optString("pressEffect", "")).trim()
        val pressEffect = if (rawPressEffect.isEmpty()) {
            PressEffect.NONE
        } else {
            try {
                PressEffect.valueOf(rawPressEffect)
            } catch (_: Exception) {
                warnings.add("Unknown pressEffect '$rawPressEffect', used NONE")
                PressEffect.NONE
            }
        }
        val pressEffectsMask = styleObj?.optInt("pressEffectsMask", obj.optInt("pressEffectsMask", pressEffect.bit))
            ?: obj.optInt("pressEffectsMask", pressEffect.bit)
        val fontStyle = styleObj?.optString("fontStyle", obj.optString("fontStyle", ""))?.trim()
            ?: obj.optString("fontStyle", "").trim()
        val pairedThemeId = styleObj?.optString("pairedThemeId", obj.optString("pairedThemeId", ""))?.trim()
            ?: obj.optString("pairedThemeId", "").trim()
        val soundPack = styleObj?.optString("soundPack", obj.optString("soundPack", ""))?.trim()
            ?: obj.optString("soundPack", "").trim()
        val hapticDurationMs = styleObj?.optInt("hapticDurationMs", obj.optInt("hapticDurationMs", -1))
            ?: obj.optInt("hapticDurationMs", -1)

        // Forward-compatible custom extensions bag
        val extensionsJson = obj.optJSONObject("extensions")?.toString() ?: ""

        // Contrast sanity advisory (WCAG AA 4.5:1)
        val contrast = ThemeContrastUtils.contrastRatio(label, keyNormal)
        if (contrast < 4.5) {
            warnings.add(String.format(Locale.US, "Low key label contrast (%.1f:1 < 4.5:1)", contrast))
        }

        val theme = KeyboardTheme(
            id = sourceId,
            nameBengali = nameBengali,
            nameEnglish = nameEnglish,
            backgroundColor = background,
            keyNormalColor = keyNormal,
            keyShiftColor = shift,
            keySpaceColor = space,
            keyHasantaColor = special,
            keyBorderColor = border,
            labelColor = label,
            labelDimColor = labelDim,
            accentColor = accent,
            rippleColor = ripple,
            glideStrokeColor = glideStroke,
            glideGlowColor = glideGlow,
            isDark = isDark,
            isCustom = obj.optBoolean("isCustom", true),
            isRgbChroma = isChroma && chromaMode != ChromaMode.NONE,
            chromaMode = if (isChroma) chromaMode else ChromaMode.NONE,
            chromaStyle = chromaStyle,
            category = category,
            surfaceStyle = surfaceStyle,
            author = author,
            description = description,
            tags = tags,
            schemaVersion = schemaVersion,
            cornerRadiusScale = cornerRadiusScale,
            borderWidthDp = borderWidthDp,
            rippleRadiusScale = rippleRadiusScale,
            rippleDurationMs = rippleDurationMs,
            rippleHueStep = rippleHueStep,
            rippleStyle = rippleStyle,
            bgGradStart = bgGradStart,
            bgGradEnd = bgGradEnd,
            bgGradAngle = bgGradAngle,
            isFlat = isFlat,
            keyShadowDp = keyShadowDp,
            chromaSpeedScale = chromaSpeedScale,
            glowIntensity = glowIntensity,
            artworkOpacity = artworkOpacity,
            wallpaperUri = wallpaperUri,
            wallpaperOpacity = wallpaperOpacity,
            wallpaperDim = wallpaperDim,
            wallpaperBlur = wallpaperBlur,
            wallpaperZoom = wallpaperZoom,
            stripBgColor = stripBgColor,
            stripTextColor = stripTextColor,
            stripAccentColor = stripAccentColor,
            stripStyle = stripStyle,
            stripShowDividers = stripShowDividers,
            stripShowHairline = stripShowHairline,
            glassOpacity = glassOpacity,
            pressEffect = pressEffect,
            pressEffectsMask = pressEffectsMask,
            fontStyle = fontStyle,
            pairedThemeId = pairedThemeId,
            soundPack = soundPack,
            hapticDurationMs = hapticDurationMs,
            extensionsJson = extensionsJson,
        )

        return ParsedThemeEntry(theme = theme, sourceId = sourceId, warnings = warnings)
    }

    /**
     * Mints a collision-free local custom theme ID so imports never overwrite
     * existing user themes or collide with built-in preset IDs.
     */
    fun mintImportedTheme(theme: KeyboardTheme, existingIds: Set<String> = emptySet()): KeyboardTheme {
        var seq = 0
        var candidate: String
        val now = System.currentTimeMillis()
        do {
            candidate = if (seq == 0) "custom_${now}" else "custom_${now}_$seq"
            seq++
        } while (candidate in existingIds)
        return theme.copy(
            id = candidate,
            isCustom = true,
        )
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private fun parseStringArray(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        val out = mutableListOf<String>()
        for (i in 0 until arr.length().coerceAtMost(12)) {
            val s = arr.optString(i, "").trim()
            if (s.isNotEmpty()) out.add(s)
        }
        return out
    }

    private fun withAlpha(color: Int, alpha: Int): Int {
        return (color and 0x00FFFFFF) or ((alpha.coerceIn(0, 255)) shl 24)
    }

    private fun blendToward(from: Int, to: Int, ratio: Float): Int {
        val t = ratio.coerceIn(0f, 1f)
        val a = (((from ushr 24) and 0xFF) + (((to ushr 24) and 0xFF) - ((from ushr 24) and 0xFF)) * t).toInt()
        val r = (((from ushr 16) and 0xFF) + (((to ushr 16) and 0xFF) - ((from ushr 16) and 0xFF)) * t).toInt()
        val g = (((from ushr 8) and 0xFF) + (((to ushr 8) and 0xFF) - ((from ushr 8) and 0xFF)) * t).toInt()
        val b = ((from and 0xFF) + ((to and 0xFF) - (from and 0xFF)) * t).toInt()
        return (a shl 24) or (r shl 16) or (g shl 8) or b
    }

    private fun decodeShareLinkPayload(link: String): String? {
        val qIdx = link.indexOf('?')
        if (qIdx < 0) return null
        val query = link.substring(qIdx + 1)
        val dataParam = query.split('&')
            .firstOrNull { it.startsWith("d=") }
            ?.substring(2)
            ?.trim()
            ?: return null
        if (dataParam.isEmpty()) return null
        return try {
            val compressed = base64UrlDecode(dataParam)
            gzipDecompressBounded(compressed, MAX_DECOMPRESSED_BYTES).toString(Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    private fun gzipCompress(bytes: ByteArray): ByteArray {
        val baos = ByteArrayOutputStream()
        GZIPOutputStream(baos).use { it.write(bytes) }
        return baos.toByteArray()
    }

    private fun gzipDecompressBounded(bytes: ByteArray, maxBytes: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(4096)
        var total = 0
        GZIPInputStream(ByteArrayInputStream(bytes)).use { gis ->
            while (true) {
                val read = gis.read(buf)
                if (read <= 0) break
                total += read
                if (total > maxBytes) {
                    throw IllegalArgumentException("Decompressed theme payload exceeds limit")
                }
                out.write(buf, 0, read)
            }
        }
        return out.toByteArray()
    }

    // Pure-Kotlin RFC 4648 Base64URL (no android.util.Base64 / API 26 dependency)
    private const val B64_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"

    internal fun base64UrlEncode(data: ByteArray): String {
        val out = StringBuilder((data.size * 4 + 2) / 3)
        var i = 0
        while (i < data.size) {
            val b0 = data[i].toInt() and 0xFF
            val b1 = if (i + 1 < data.size) data[i + 1].toInt() and 0xFF else 0
            val b2 = if (i + 2 < data.size) data[i + 2].toInt() and 0xFF else 0
            out.append(B64_ALPHABET[b0 ushr 2])
            out.append(B64_ALPHABET[((b0 and 0x03) shl 4) or (b1 ushr 4)])
            if (i + 1 < data.size) {
                out.append(B64_ALPHABET[((b1 and 0x0F) shl 2) or (b2 ushr 6)])
            }
            if (i + 2 < data.size) {
                out.append(B64_ALPHABET[b2 and 0x3F])
            }
            i += 3
        }
        return out.toString()
    }

    internal fun base64UrlDecode(encoded: String): ByteArray {
        val s = encoded.trimEnd('=')
        val out = ByteArrayOutputStream((s.length * 3) / 4)
        var buffer = 0
        var bits = 0
        for (ch in s) {
            val v = when (ch) {
                in 'A'..'Z' -> ch - 'A'
                in 'a'..'z' -> ch - 'a' + 26
                in '0'..'9' -> ch - '0' + 52
                '-', '+' -> 62
                '_', '/' -> 63
                else -> if (ch.isWhitespace()) continue else throw IllegalArgumentException("Invalid base64 char: $ch")
            }
            buffer = (buffer shl 6) or v
            bits += 6
            if (bits >= 8) {
                bits -= 8
                out.write((buffer ushr bits) and 0xFF)
            }
        }
        return out.toByteArray()
    }
}
