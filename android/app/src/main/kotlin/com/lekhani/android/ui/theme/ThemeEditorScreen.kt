package com.lekhani.android.ui.theme

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.launch
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.viewinterop.AndroidView
import com.lekhani.android.canvas.KeyboardCanvasView
import com.lekhani.android.data.settings.KeyboardPreferences
import com.lekhani.android.ffi.LekhaniLayoutType
import com.lekhani.android.model.AvroPhoneticLayout
import com.lekhani.android.model.EnglishQwertyLayout
import com.lekhani.android.model.Key
import com.lekhani.android.model.KeyAction
import com.lekhani.android.ui.candidate.CandidateItem
import com.lekhani.android.ui.candidate.CandidateStripCanvasView
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.lekhani.android.theme.ChromaMode
import com.lekhani.android.theme.ChromaStyle
import com.lekhani.android.theme.KeySurfaceStyle
import com.lekhani.android.theme.KeyboardTheme
import com.lekhani.android.theme.PressEffect
import androidx.compose.material3.Switch
import com.lekhani.android.theme.RippleStyle
import com.lekhani.android.theme.StripStyle
import com.lekhani.android.theme.ThemeCategory
import com.lekhani.android.theme.ThemeChromaUtils
import com.lekhani.android.theme.ThemeContrastUtils
import com.lekhani.android.theme.ThemeHarmonyGenerator
import com.lekhani.android.theme.ThemeRegistry
import com.lekhani.android.theme.ThemeSchema
import java.util.Locale
import kotlin.math.abs

private enum class EditorTab(val labelEn: String, val labelBn: String) {
    COLORS("Colors", "রং"),
    SHAPE("Shape", "শেপ"),
    LIGHT("Light", "লাইট"),
    INFO("Info", "তথ্য"),
}

private enum class ColorToken(val labelEn: String, val labelBn: String) {
    BACKGROUND("BG", "ব্যাকগ্রাউন্ড"),
    KEY("Key", "কী"),
    SHIFT("Shift", "শিফট"),
    SPACE("Space", "স্পেস"),
    SPECIAL("Special", "বিশেষ"),
    BORDER("Border", "বর্ডার"),
    TEXT("Text", "টেক্সট"),
    DIM_TEXT("Subtext", "হালকা"),
    ACCENT("Accent", "অ্যাকসেন্ট"),
    RIPPLE("Ripple", "রিপল"),
    GLIDE("Glide", "গ্লাইড"),
    GLOW("Glow", "গ্লো"),
    STRIP_BG("Strip BG", "স্ট্রিপ BG"),
    STRIP_TEXT("Strip Text", "স্ট্রিপ টেক্সট"),
    STRIP_ACCENT("Strip Accent", "স্ট্রিপ অ্যাকসেন্ট"),
}

private enum class LightModeChoice(val labelEn: String, val labelBn: String) {
    STATIC("Static", "স্ট্যাটিক"),
    REACTIVE("Tap Ripple", "ট্যাপ রিপল"),
    AMBIENT("RGB Wave", "আরজিবি"),
}

/**
 * ThemeEditorScreen
 * Full-screen Material 3 theme editor with:
 * - Pinned live preview rendering real 3D/material shaders and smart tap-to-pick
 * - 2D HSV saturation/value pad + Hue rainbow bar + Alpha bar + Hex + curated swatches
 * - Subtle "Base: <name>" template switcher + one-tap Reset
 * - 4 calm tabs: Colors, Shape, Light, Info
 */
@Composable
fun ThemeEditorScreen(
    initialTheme: KeyboardTheme,
    baseThemes: List<KeyboardTheme> = ThemeRegistry.PRESET_THEMES,
    isEnglish: Boolean = false,
    onSave: (KeyboardTheme) -> Unit,
    onShare: (KeyboardTheme) -> Unit,
    onCancel: () -> Unit,
) {
    BackHandler(onBack = onCancel)

    var showBasePicker by remember { mutableStateOf(false) }
    var activeTab by remember { mutableStateOf(EditorTab.COLORS) }
    var baseLabelEn by remember { mutableStateOf(initialTheme.nameEnglish.removeSuffix(" Copy")) }
    var baseLabelBn by remember { mutableStateOf(initialTheme.nameBengali.removeSuffix(" কপি")) }

    var nameEnglish by remember { mutableStateOf(initialTheme.nameEnglish) }
    var nameBengali by remember { mutableStateOf(initialTheme.nameBengali) }
    var author by remember { mutableStateOf(initialTheme.author) }
    var description by remember { mutableStateOf(initialTheme.description) }
    var tagsRaw by remember { mutableStateOf(initialTheme.tags.joinToString(", ")) }

    var bgColor by remember { mutableIntStateOf(initialTheme.backgroundColor) }
    var keyColor by remember { mutableIntStateOf(initialTheme.keyNormalColor) }
    var shiftColor by remember { mutableIntStateOf(initialTheme.keyShiftColor) }
    var spaceColor by remember { mutableIntStateOf(initialTheme.keySpaceColor) }
    var specialColor by remember { mutableIntStateOf(initialTheme.keyHasantaColor) }
    var borderColor by remember { mutableIntStateOf(initialTheme.keyBorderColor) }
    var labelColor by remember { mutableIntStateOf(initialTheme.labelColor) }
    var labelDimColor by remember { mutableIntStateOf(initialTheme.labelDimColor) }
    var accentColor by remember { mutableIntStateOf(initialTheme.accentColor) }
    var rippleColor by remember { mutableIntStateOf(initialTheme.rippleColor) }
    var glideStrokeColor by remember { mutableIntStateOf(initialTheme.glideStrokeColor) }
    var glideGlowColor by remember { mutableIntStateOf(initialTheme.glideGlowColor) }

    var activeToken by remember { mutableStateOf(ColorToken.BACKGROUND) }
    var lightChoice by remember {
        mutableStateOf(
            when {
                !initialTheme.isRgbChroma -> LightModeChoice.STATIC
                initialTheme.chromaMode == ChromaMode.REACTIVE_RIPPLE -> LightModeChoice.REACTIVE
                else -> LightModeChoice.AMBIENT
            }
        )
    }
    var chromaMode by remember {
        mutableStateOf(
            if (initialTheme.chromaMode != ChromaMode.NONE && initialTheme.chromaMode != ChromaMode.REACTIVE_RIPPLE) {
                initialTheme.chromaMode
            } else ChromaMode.RAINBOW_FLOW
        )
    }
    var chromaStyle by remember { mutableStateOf(initialTheme.chromaStyle) }
    var surfaceStyle by remember { mutableStateOf(initialTheme.surfaceStyle) }

    var cornerRadiusScale by remember { mutableFloatStateOf(initialTheme.cornerRadiusScale) }
    var borderWidthDp by remember { mutableFloatStateOf(initialTheme.borderWidthDp) }
    var rippleRadiusScale by remember { mutableFloatStateOf(initialTheme.rippleRadiusScale) }
    var rippleDurationMs by remember { mutableIntStateOf(initialTheme.rippleDurationMs) }
    var rippleHueStep by remember { mutableFloatStateOf(initialTheme.rippleHueStep) }
    var rippleStyle by remember { mutableStateOf(initialTheme.rippleStyle) }
    var pressEffectsMask by remember { mutableIntStateOf(initialTheme.pressEffectsMask) }
    var isFlat by remember { mutableStateOf(initialTheme.isFlat) }
    var keyShadowDp by remember { mutableFloatStateOf(initialTheme.keyShadowDp) }
    var bgGradStart by remember { mutableIntStateOf(initialTheme.bgGradStart) }
    var bgGradEnd by remember { mutableIntStateOf(initialTheme.bgGradEnd) }
    var bgGradAngle by remember { mutableFloatStateOf(initialTheme.bgGradAngle) }
    var chromaSpeedScale by remember { mutableFloatStateOf(initialTheme.chromaSpeedScale) }
    var glowIntensity by remember { mutableFloatStateOf(initialTheme.glowIntensity) }
    var artworkOpacity by remember { mutableFloatStateOf(initialTheme.artworkOpacity) }
    var glassOpacity by remember { mutableFloatStateOf(initialTheme.glassOpacity) }
    var editorWallpaperUri by remember { mutableStateOf(initialTheme.wallpaperUri) }
    var editorWallpaperOpacity by remember { mutableFloatStateOf(initialTheme.wallpaperOpacity) }
    var editorWallpaperDim by remember { mutableFloatStateOf(initialTheme.wallpaperDim) }
    var editorWallpaperBlur by remember { mutableFloatStateOf(initialTheme.wallpaperBlur) }
    var editorWallpaperZoom by remember { mutableFloatStateOf(initialTheme.wallpaperZoom) }
    var stripBgColor by remember { mutableIntStateOf(initialTheme.stripBgColor) }
    var stripTextColor by remember { mutableIntStateOf(initialTheme.stripTextColor) }
    var stripAccentColor by remember { mutableIntStateOf(initialTheme.stripAccentColor) }
    var stripStyle by remember { mutableStateOf(initialTheme.stripStyle) }
    var stripShowDividers by remember { mutableStateOf(initialTheme.stripShowDividers) }
    var stripShowHairline by remember { mutableStateOf(initialTheme.stripShowHairline) }

    var lastTappedXRatio by remember { mutableFloatStateOf(-1f) }
    var tapCount by remember { mutableIntStateOf(0) }
    val editorCtx = androidx.compose.ui.platform.LocalContext.current
    val globalPrefsForSnapshot = remember(editorCtx) { KeyboardPreferences.get(editorCtx) }
    val origWallpaperEnabled = remember { globalPrefsForSnapshot.wallpaperEnabled }
    val origWallpaperUri = remember { globalPrefsForSnapshot.customWallpaperUri }
    val origWallpaperOpacity = remember { globalPrefsForSnapshot.wallpaperOpacity }
    val origWallpaperDim = remember { globalPrefsForSnapshot.wallpaperDim }
    val origWallpaperBlur = remember { globalPrefsForSnapshot.wallpaperBlur }
    val origWallpaperZoom = remember { globalPrefsForSnapshot.wallpaperZoom }
    var editorWallpaperDirty by remember { mutableStateOf(false) }
    var editorDidSave by remember { mutableStateOf(false) }
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose {
            if (!editorDidSave && editorWallpaperDirty) {
                globalPrefsForSnapshot.wallpaperEnabled = origWallpaperEnabled
                globalPrefsForSnapshot.customWallpaperUri = origWallpaperUri
                globalPrefsForSnapshot.wallpaperOpacity = origWallpaperOpacity
                globalPrefsForSnapshot.wallpaperDim = origWallpaperDim
                globalPrefsForSnapshot.wallpaperBlur = origWallpaperBlur
                globalPrefsForSnapshot.wallpaperZoom = origWallpaperZoom
            }
        }
    }

    var previewMode by remember { mutableIntStateOf(0) } // 0 = Keyboard, 1 = Carousel, 2 = Voice
    var previewEnglish by remember(isEnglish) { mutableStateOf(isEnglish) }
    val undoStack = remember { androidx.compose.runtime.mutableStateListOf<KeyboardTheme>() }

    fun pushUndoSnapshot(snapshot: KeyboardTheme) {
        if (undoStack.lastOrNull() == snapshot) return
        undoStack.add(snapshot)
        if (undoStack.size > 30) {
            undoStack.removeAt(0)
        }
    }

    fun applyThemeValues(source: KeyboardTheme, updateBaseName: Boolean) {
        bgColor = source.backgroundColor
        keyColor = source.keyNormalColor
        shiftColor = source.keyShiftColor
        spaceColor = source.keySpaceColor
        specialColor = source.keyHasantaColor
        borderColor = source.keyBorderColor
        labelColor = source.labelColor
        labelDimColor = source.labelDimColor
        accentColor = source.accentColor
        rippleColor = source.rippleColor
        glideStrokeColor = source.glideStrokeColor
        glideGlowColor = source.glideGlowColor
        stripBgColor = source.stripBgColor
        stripTextColor = source.stripTextColor
        stripAccentColor = source.stripAccentColor
        stripStyle = source.stripStyle
        stripShowDividers = source.stripShowDividers
        stripShowHairline = source.stripShowHairline
        surfaceStyle = source.surfaceStyle
        cornerRadiusScale = source.cornerRadiusScale
        borderWidthDp = source.borderWidthDp
        rippleRadiusScale = source.rippleRadiusScale
        rippleDurationMs = source.rippleDurationMs
        rippleHueStep = source.rippleHueStep
        rippleStyle = source.rippleStyle
        pressEffectsMask = source.pressEffectsMask
        isFlat = source.isFlat
        keyShadowDp = source.keyShadowDp
        bgGradStart = source.bgGradStart
        bgGradEnd = source.bgGradEnd
        bgGradAngle = source.bgGradAngle
        chromaSpeedScale = source.chromaSpeedScale
        glowIntensity = source.glowIntensity
        artworkOpacity = source.artworkOpacity
        glassOpacity = source.glassOpacity
        editorWallpaperUri = source.wallpaperUri
        editorWallpaperOpacity = source.wallpaperOpacity
        editorWallpaperDim = source.wallpaperDim
        editorWallpaperBlur = source.wallpaperBlur
        editorWallpaperZoom = source.wallpaperZoom
        lightChoice = when {
            !source.isRgbChroma -> LightModeChoice.STATIC
            source.chromaMode == ChromaMode.REACTIVE_RIPPLE -> LightModeChoice.REACTIVE
            else -> LightModeChoice.AMBIENT
        }
        if (source.chromaMode != ChromaMode.NONE && source.chromaMode != ChromaMode.REACTIVE_RIPPLE) {
            chromaMode = source.chromaMode
        }
        chromaStyle = source.chromaStyle
        if (updateBaseName) {
            baseLabelEn = source.nameEnglish
            baseLabelBn = source.nameBengali
        }
        lastTappedXRatio = -1f
    }

    fun buildCurrentTheme(): KeyboardTheme {
        val isDark = ThemeContrastUtils.isDarkColor(bgColor)
        val safeEn = nameEnglish.trim().ifBlank { nameBengali.trim().ifBlank { "Custom Theme" } }
        val safeBn = nameBengali.trim().ifBlank { safeEn }
        val parsedTags = tagsRaw.split(',').map { it.trim() }.filter { it.isNotEmpty() }.take(8)
        val isRgb = lightChoice != LightModeChoice.STATIC
        val resolvedMode = when (lightChoice) {
            LightModeChoice.STATIC -> ChromaMode.NONE
            LightModeChoice.REACTIVE -> ChromaMode.REACTIVE_RIPPLE
            LightModeChoice.AMBIENT -> chromaMode
        }
        return initialTheme.copy(
            id = if (initialTheme.isCustom) initialTheme.id else "custom_${System.currentTimeMillis()}",
            nameEnglish = safeEn,
            nameBengali = safeBn,
            author = author.trim(),
            description = description.trim(),
            tags = parsedTags,
            backgroundColor = bgColor,
            keyNormalColor = keyColor,
            keyShiftColor = shiftColor,
            keySpaceColor = spaceColor,
            keyHasantaColor = specialColor,
            keyBorderColor = borderColor,
            labelColor = labelColor,
            labelDimColor = labelDimColor,
            accentColor = accentColor,
            rippleColor = rippleColor,
            glideStrokeColor = glideStrokeColor,
            glideGlowColor = glideGlowColor,
            isDark = isDark,
            isCustom = true,
            isRgbChroma = isRgb,
            chromaMode = resolvedMode,
            chromaStyle = if (lightChoice == LightModeChoice.AMBIENT) chromaStyle else ChromaStyle.CLEAN_MINIMAL,
            surfaceStyle = surfaceStyle,
            category = ThemeCategory.CUSTOM,
            cornerRadiusScale = cornerRadiusScale,
            borderWidthDp = borderWidthDp,
            rippleRadiusScale = rippleRadiusScale,
            rippleDurationMs = rippleDurationMs,
            rippleHueStep = rippleHueStep,
            rippleStyle = rippleStyle,
            pressEffectsMask = pressEffectsMask,
            bgGradStart = bgGradStart,
            bgGradEnd = bgGradEnd,
            bgGradAngle = bgGradAngle,
            isFlat = isFlat,
            keyShadowDp = keyShadowDp,
            chromaSpeedScale = chromaSpeedScale,
            glowIntensity = glowIntensity,
            artworkOpacity = artworkOpacity,
            glassOpacity = glassOpacity,
            wallpaperUri = editorWallpaperUri,
            wallpaperOpacity = editorWallpaperOpacity,
            wallpaperDim = editorWallpaperDim,
            wallpaperBlur = editorWallpaperBlur,
            wallpaperZoom = editorWallpaperZoom,
            stripBgColor = stripBgColor,
            stripTextColor = stripTextColor,
            stripAccentColor = stripAccentColor,
            stripStyle = stripStyle,
            stripShowDividers = stripShowDividers,
            stripShowHairline = stripShowHairline,
        )
    }

    val hasEdits = bgColor != initialTheme.backgroundColor ||
        keyColor != initialTheme.keyNormalColor ||
        shiftColor != initialTheme.keyShiftColor ||
        spaceColor != initialTheme.keySpaceColor ||
        specialColor != initialTheme.keyHasantaColor ||
        borderColor != initialTheme.keyBorderColor ||
        labelColor != initialTheme.labelColor ||
        labelDimColor != initialTheme.labelDimColor ||
        accentColor != initialTheme.accentColor ||
        rippleColor != initialTheme.rippleColor ||
        glideStrokeColor != initialTheme.glideStrokeColor ||
        glideGlowColor != initialTheme.glideGlowColor ||
        surfaceStyle != initialTheme.surfaceStyle ||
        abs(cornerRadiusScale - initialTheme.cornerRadiusScale) > 0.01f ||
        abs(borderWidthDp - initialTheme.borderWidthDp) > 0.01f ||
        abs(rippleRadiusScale - initialTheme.rippleRadiusScale) > 0.01f ||
        rippleDurationMs != initialTheme.rippleDurationMs ||
        abs(rippleHueStep - initialTheme.rippleHueStep) > 0.1f ||
        rippleStyle != initialTheme.rippleStyle ||
        pressEffectsMask != initialTheme.pressEffectsMask ||
        isFlat != initialTheme.isFlat ||
        abs(keyShadowDp - initialTheme.keyShadowDp) > 0.05f ||
        bgGradStart != initialTheme.bgGradStart ||
        bgGradEnd != initialTheme.bgGradEnd ||
        abs(bgGradAngle - initialTheme.bgGradAngle) > 0.5f ||
        abs(chromaSpeedScale - initialTheme.chromaSpeedScale) > 0.01f ||
        abs(glowIntensity - initialTheme.glowIntensity) > 0.01f ||
        abs(artworkOpacity - initialTheme.artworkOpacity) > 0.01f ||
        abs(glassOpacity - initialTheme.glassOpacity) > 0.01f ||
        editorWallpaperUri != initialTheme.wallpaperUri ||
        abs(editorWallpaperOpacity - initialTheme.wallpaperOpacity) > 0.01f ||
        abs(editorWallpaperDim - initialTheme.wallpaperDim) > 0.01f ||
        abs(editorWallpaperBlur - initialTheme.wallpaperBlur) > 0.01f ||
        abs(editorWallpaperZoom - initialTheme.wallpaperZoom) > 0.01f ||
        stripBgColor != initialTheme.stripBgColor ||
        stripTextColor != initialTheme.stripTextColor ||
        stripAccentColor != initialTheme.stripAccentColor ||
        stripStyle != initialTheme.stripStyle ||
        stripShowDividers != initialTheme.stripShowDividers ||
        stripShowHairline != initialTheme.stripShowHairline ||
        nameEnglish.trim() != initialTheme.nameEnglish.trim() ||
        nameBengali.trim() != initialTheme.nameBengali.trim() ||
        author.trim() != initialTheme.author.trim() ||
        description.trim() != initialTheme.description.trim() ||
        tagsRaw.split(',').map { it.trim() }.filter { it.isNotEmpty() }.take(8) != initialTheme.tags ||
        (lightChoice != LightModeChoice.STATIC) != initialTheme.isRgbChroma ||
        (lightChoice == LightModeChoice.AMBIENT && chromaMode != initialTheme.chromaMode) ||
        (lightChoice == LightModeChoice.AMBIENT && chromaStyle != initialTheme.chromaStyle)

    val resolvedStripBg = if (stripBgColor != 0) stripBgColor else if (bgGradStart != 0 && bgGradEnd != 0) bgGradStart else bgColor
    val resolvedStripText = if (stripTextColor != 0) stripTextColor
        else if (ThemeContrastUtils.contrastRatio(labelColor, resolvedStripBg) >= 4.5) labelColor
        else ThemeContrastUtils.bestForegroundArgb(resolvedStripBg)
    val resolvedStripAccent = if (stripAccentColor != 0) stripAccentColor
        else if (ThemeContrastUtils.contrastRatio(accentColor, resolvedStripBg) >= 3.0) accentColor
        else resolvedStripText

    val activeColorInt = when (activeToken) {
        ColorToken.BACKGROUND -> bgColor
        ColorToken.KEY -> keyColor
        ColorToken.SHIFT -> shiftColor
        ColorToken.SPACE -> spaceColor
        ColorToken.SPECIAL -> specialColor
        ColorToken.BORDER -> borderColor
        ColorToken.TEXT -> labelColor
        ColorToken.DIM_TEXT -> labelDimColor
        ColorToken.ACCENT -> accentColor
        ColorToken.RIPPLE -> rippleColor
        ColorToken.GLIDE -> glideStrokeColor
        ColorToken.GLOW -> glideGlowColor
        ColorToken.STRIP_BG -> resolvedStripBg
        ColorToken.STRIP_TEXT -> resolvedStripText
        ColorToken.STRIP_ACCENT -> resolvedStripAccent
    }

    fun updateActiveColor(c: Int) {
        when (activeToken) {
            ColorToken.BACKGROUND -> bgColor = c
            ColorToken.KEY -> keyColor = c
            ColorToken.SHIFT -> shiftColor = c
            ColorToken.SPACE -> spaceColor = c
            ColorToken.SPECIAL -> specialColor = c
            ColorToken.BORDER -> borderColor = c
            ColorToken.TEXT -> labelColor = c
            ColorToken.DIM_TEXT -> labelDimColor = c
            ColorToken.ACCENT -> accentColor = c
            ColorToken.RIPPLE -> rippleColor = c
            ColorToken.GLIDE -> glideStrokeColor = c
            ColorToken.GLOW -> glideGlowColor = c
            ColorToken.STRIP_BG -> stripBgColor = c
            ColorToken.STRIP_TEXT -> stripTextColor = c
            ColorToken.STRIP_ACCENT -> stripAccentColor = c
        }
    }

    // Track HSV state per active token so dragging along S/V=0 doesn't jump Hue
    val hsvScratch = remember { FloatArray(3) }
    var hue by remember(activeToken) {
        android.graphics.Color.colorToHSV(activeColorInt, hsvScratch)
        mutableFloatStateOf(hsvScratch[0])
    }
    var sat by remember(activeToken) {
        android.graphics.Color.colorToHSV(activeColorInt, hsvScratch)
        mutableFloatStateOf(hsvScratch[1])
    }
    var value by remember(activeToken) {
        android.graphics.Color.colorToHSV(activeColorInt, hsvScratch)
        mutableFloatStateOf(hsvScratch[2])
    }
    var alpha by remember(activeToken) {
        mutableFloatStateOf(((activeColorInt ushr 24) and 0xFF) / 255f)
    }

    var hexText by remember { mutableStateOf(ThemeSchema.formatColorHex(activeColorInt)) }
    var hexError by remember { mutableStateOf(false) }

    LaunchedEffect(activeToken, activeColorInt) {
        val currentRebuilt = hsvToArgb(alpha, hue, sat, value)
        if (currentRebuilt != activeColorInt) {
            android.graphics.Color.colorToHSV(activeColorInt, hsvScratch)
            hue = hsvScratch[0]
            sat = hsvScratch[1]
            value = hsvScratch[2]
            alpha = ((activeColorInt ushr 24) and 0xFF) / 255f
        }
        if (ThemeSchema.parseColorHex(hexText) != activeColorInt) {
            hexText = ThemeSchema.formatColorHex(activeColorInt)
            hexError = false
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "EditorChroma")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "EditorPhase"
    )

    val isEditingStrip = activeToken == ColorToken.STRIP_BG ||
        activeToken == ColorToken.STRIP_TEXT ||
        activeToken == ColorToken.STRIP_ACCENT
    val contrast = remember(
        isEditingStrip, labelColor, keyColor, resolvedStripText, resolvedStripBg,
    ) {
        if (isEditingStrip) {
            ThemeContrastUtils.contrastRatio(resolvedStripText, resolvedStripBg)
        } else {
            ThemeContrastUtils.contrastRatio(labelColor, keyColor)
        }
    }
    val isContrastOk = contrast >= 4.5
    val previewThemeSnapshot = remember(
        bgColor, keyColor, shiftColor, spaceColor, specialColor, borderColor,
        labelColor, labelDimColor, accentColor, rippleColor, glideStrokeColor, glideGlowColor,
        surfaceStyle, lightChoice, chromaMode, chromaStyle,
        cornerRadiusScale, borderWidthDp, rippleRadiusScale, rippleDurationMs, rippleHueStep, rippleStyle,
        pressEffectsMask, isFlat, keyShadowDp, bgGradStart, bgGradEnd, bgGradAngle,
        chromaSpeedScale, glowIntensity, artworkOpacity, glassOpacity,
        editorWallpaperUri, editorWallpaperOpacity, editorWallpaperDim, editorWallpaperBlur, editorWallpaperZoom,
        stripBgColor, stripTextColor, stripAccentColor, stripStyle, stripShowDividers, stripShowHairline,
        nameEnglish, nameBengali, author, description, tagsRaw,
    ) {
        buildCurrentTheme()
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // ── Minimal Top Bar ────────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onCancel) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (isEnglish) "Back" else "ফিরে যান",
                        )
                    }
                    Text(
                        text = if (isEnglish) "Theme Editor" else "থিম এডিটর",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (undoStack.isNotEmpty()) {
                        IconButton(onClick = {
                            val prev = undoStack.removeAt(undoStack.lastIndex)
                            applyThemeValues(prev, updateBaseName = false)
                        }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Undo,
                                contentDescription = if (isEnglish) "Undo" else "পূর্বাবস্থা",
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    if (hasEdits) {
                        IconButton(onClick = {
                            pushUndoSnapshot(previewThemeSnapshot)
                            applyThemeValues(initialTheme, updateBaseName = true)
                        }) {
                            Icon(
                                imageVector = Icons.Filled.RestartAlt,
                                contentDescription = if (isEnglish) "Reset changes" else "রিসেট",
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    IconButton(onClick = { onShare(previewThemeSnapshot) }) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = if (isEnglish) "Share" else "শেয়ার",
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(2.dp))
                    Button(
                        onClick = {
                            editorDidSave = true
                            onSave(previewThemeSnapshot)
                        },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 0.dp),
                        modifier = Modifier.height(34.dp),
                    ) {
                        Text(
                            text = if (isEnglish) "Save" else "সেভ",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                }
            }

            // ── Pinned Live Material Preview (Tap to pick token / ripple) ──
            when (previewMode) {
                1 -> {
                    // Compact 32dp Spacebar layout-carousel preview tinted with draft theme
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 4.dp)
                            .height(82.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(previewThemeSnapshot.backgroundColor)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(
                                if (previewThemeSnapshot.isDark) {
                                    androidx.core.graphics.ColorUtils.blendARGB(previewThemeSnapshot.backgroundColor, 0xFF1F242D.toInt(), 0.72f)
                                } else {
                                    androidx.core.graphics.ColorUtils.blendARGB(previewThemeSnapshot.backgroundColor, 0xFFFFFFFF.toInt(), 0.85f)
                                }
                            ),
                            border = BorderStroke(1.1.dp, Color(previewThemeSnapshot.accentColor).copy(alpha = 0.55f)),
                            shadowElevation = 4.dp,
                            modifier = Modifier.height(32.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = "‹",
                                    fontSize = 14.sp,
                                    color = Color(previewThemeSnapshot.labelColor).copy(alpha = 0.6f),
                                )
                                Text(
                                    text = if (isEnglish) "English" else "লেখনী ক্লাসিক",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(previewThemeSnapshot.accentColor),
                                )
                                Text(
                                    text = "›",
                                    fontSize = 14.sp,
                                    color = Color(previewThemeSnapshot.labelColor).copy(alpha = 0.6f),
                                )
                            }
                        }
                    }
                }
                2 -> {
                    val sampleVoiceFlow = remember {
                        kotlinx.coroutines.flow.MutableStateFlow<com.lekhani.android.voice.VoiceTypingState>(
                            com.lekhani.android.voice.VoiceTypingState.Listening(
                                rmsLevel = 0.55f,
                                partialTranscript = if (isEnglish) "Hello Lekhani..." else "হ্যালো লেখনী...",
                            )
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 4.dp)
                            .height(82.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(previewThemeSnapshot.backgroundColor)),
                        contentAlignment = Alignment.Center,
                    ) {
                        com.lekhani.android.ui.voice.VoiceWaveformOverlay(
                            voiceStateFlow = sampleVoiceFlow,
                            isEnglish = isEnglish,
                            languageBadge = if (isEnglish) "EN" else "BN",
                            theme = previewThemeSnapshot,
                            onDone = {},
                            onCancel = {},
                        )
                    }
                }
                else -> {
                    PinnedKeyboardPreview(
                        theme = previewThemeSnapshot,
                        activeToken = activeToken,
                        showTargetIndicator = activeTab == EditorTab.COLORS,
                        lightChoice = lightChoice,
                        chromaMode = chromaMode,
                        chromaStyle = chromaStyle,
                        cornerRadiusScale = cornerRadiusScale,
                        borderWidthDp = borderWidthDp,
                        rippleHueStep = rippleHueStep,
                        phase = phase,
                        tapXRatio = lastTappedXRatio,
                        tapCount = tapCount,
                        isEnglish = previewEnglish,
                        onTokenTap = { token, xRatio ->
                            if (activeTab == EditorTab.COLORS) {
                                activeToken = token
                            } else {
                                lastTappedXRatio = xRatio
                                tapCount++
                            }
                        },
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                    )
                }
            }
            // ── Merged Compact Bar: Base Switcher + Mode Toggle + Contrast ─
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .height(30.dp)
                        .clip(CircleShape)
                        .clickable { showBasePicker = true },
                ) {
                    Row(
                        modifier = Modifier.padding(
                            horizontal = if (isContrastOk) 10.dp else 8.5.dp,
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Palette,
                            contentDescription = if (isEnglish) "Change base theme" else "বেস থিম বদলান",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp),
                        )
                        if (isContrastOk) {
                            Text(
                                text = if (isEnglish) baseLabelEn else baseLabelBn,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                // Live BN / EN preview toggle
                Surface(
                    onClick = { previewEnglish = !previewEnglish },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.height(30.dp),
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (previewEnglish) "EN" else "বাং",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                // Compact preview mode segmented pill
                Row(
                    modifier = Modifier
                        .height(30.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    listOf(
                        0 to (if (isEnglish) "Keys" else "কী"),
                        1 to (if (isEnglish) "Bar" else "বার"),
                        2 to (if (isEnglish) "Mic" else "মাইক"),
                    ).forEach { (idx, label) ->
                        val sel = previewMode == idx
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(if (sel) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                                .clickable { previewMode = idx }
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                fontSize = 10.sp,
                                fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (sel) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                val badgeColor = if (isContrastOk) Color(0xFF15803D) else Color(0xFFC2410C)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .height(30.dp)
                            .clip(CircleShape)
                            .background(badgeColor.copy(alpha = 0.12f))
                            .padding(horizontal = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = if (isContrastOk) Icons.Filled.Check else Icons.Filled.Warning,
                            contentDescription = null,
                            tint = badgeColor,
                            modifier = Modifier.size(11.dp),
                        )
                        Text(
                            text = if (!isContrastOk) {
                                "${String.format(Locale.US, "%.1f", contrast)}:1"
                            } else if (isEditingStrip) {
                                "${if (isEnglish) "Strip" else "স্ট্রিপ"} ${String.format(Locale.US, "%.1f", contrast)}:1"
                            } else {
                                "${if (isEnglish) "Keys" else "কী"} ${String.format(Locale.US, "%.1f", contrast)}:1"
                            },
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = badgeColor,
                        )
                    }
                    if (!isContrastOk) {
                        Surface(
                            onClick = {
                                pushUndoSnapshot(previewThemeSnapshot)
                                if (isEditingStrip) {
                                    stripTextColor = ThemeHarmonyGenerator.ensureReadableLabel(
                                        resolvedStripBg,
                                        preferLight = ThemeContrastUtils.isDarkColor(resolvedStripBg),
                                    )
                                } else {
                                    labelColor = ThemeHarmonyGenerator.ensureReadableLabel(
                                        keyColor,
                                        preferLight = previewThemeSnapshot.isDark,
                                    )
                                }
                            },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.height(30.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(11.dp))
                                Text(if (isEnglish) "Fix" else "ঠিক", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            // ── Clean 4-Tab Segmented Bar ──────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                EditorTab.values().forEach { tab ->
                    val selected = activeTab == tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(if (selected) MaterialTheme.colorScheme.surface else Color.Transparent)
                            .clickable { activeTab = tab }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (isEnglish) tab.labelEn else tab.labelBn,
                            fontSize = 12.5.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // ── Focused Tab Content ────────────────────────────────────────
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (activeTab) {
                    EditorTab.COLORS -> {
                        // Curated Starter Recipes (1-tap base presets)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = if (isEnglish) "Starter" else "স্টার্টার",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            ThemeHarmonyGenerator.STARTER_RECIPES.forEach { recipe ->
                                Surface(
                                    onClick = {
                                        pushUndoSnapshot(previewThemeSnapshot)
                                        applyThemeValues(recipe.apply(previewThemeSnapshot), updateBaseName = false)
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                ) {
                                    Text(
                                        text = if (isEnglish) recipe.labelEn else recipe.labelBn,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    )
                                }
                            }
                        }

                        // 1-Tap Accent Harmony Generator (guaranteed >= 4.5:1 label contrast)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = if (isEnglish) "Harmony" else "হারমনি",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            listOf(
                                ThemeHarmonyGenerator.Mood.DARK to (if (isEnglish) "Dark" else "ডার্ক"),
                                ThemeHarmonyGenerator.Mood.AMOLED to "AMOLED",
                                ThemeHarmonyGenerator.Mood.LIGHT to (if (isEnglish) "Light" else "লাইট"),
                            ).forEach { (mood, label) ->
                                Surface(
                                    onClick = {
                                        pushUndoSnapshot(previewThemeSnapshot)
                                        val generated = ThemeHarmonyGenerator.generate(
                                            base = previewThemeSnapshot,
                                            accentColor = accentColor,
                                            mood = mood,
                                        )
                                        applyThemeValues(generated, updateBaseName = false)
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    )
                                }
                            }
                        }

                        // Token strip with auto-scroll to active token & subtle edge fade
                        val tokenScrollState = rememberScrollState()
                        LaunchedEffect(activeToken) {
                            val idx = ColorToken.values().indexOf(activeToken)
                            if (idx >= 0) {
                                val targetPx = ((idx * 78) - 80).coerceAtLeast(0)
                                tokenScrollState.animateScrollTo(targetPx)
                            }
                        }
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(tokenScrollState)
                                    .padding(end = 18.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                ColorToken.values().forEachIndexed { idx, token ->
                                    // Subtle visual dividers between Keys / Effects / Strip groups
                                    if (token == ColorToken.ACCENT || token == ColorToken.STRIP_BG) {
                                        Box(
                                            modifier = Modifier
                                                .width(1.dp)
                                                .height(18.dp)
                                                .align(Alignment.CenterVertically)
                                                .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                        )
                                    }
                                    val selected = activeToken == token
                                    val tokColor = Color(
                                        when (token) {
                                            ColorToken.BACKGROUND -> bgColor
                                            ColorToken.KEY -> keyColor
                                            ColorToken.SHIFT -> shiftColor
                                            ColorToken.SPACE -> spaceColor
                                            ColorToken.SPECIAL -> specialColor
                                            ColorToken.BORDER -> borderColor
                                            ColorToken.TEXT -> labelColor
                                            ColorToken.DIM_TEXT -> labelDimColor
                                            ColorToken.ACCENT -> accentColor
                                            ColorToken.RIPPLE -> rippleColor
                                            ColorToken.GLIDE -> glideStrokeColor
                                            ColorToken.GLOW -> glideGlowColor
                                            ColorToken.STRIP_BG -> resolvedStripBg
                                            ColorToken.STRIP_TEXT -> resolvedStripText
                                            ColorToken.STRIP_ACCENT -> resolvedStripAccent
                                        }
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = if (selected) BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary) else null,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable { activeToken = token },
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(11.dp)
                                                    .clip(CircleShape)
                                                    .background(tokColor)
                                                    .border(0.7.dp, Color.Gray.copy(alpha = 0.45f), CircleShape)
                                            )
                                            Text(
                                                text = if (isEnglish) token.labelEn else token.labelBn,
                                                fontSize = 11.5.sp,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .width(22.dp)
                                    .height(30.dp)
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(Color.Transparent, MaterialTheme.colorScheme.background)
                                        )
                                    )
                            )
                        }

                        // Real 2D HSV Saturation / Value Pad
                        SaturationValuePad(
                            hue = hue,
                            sat = sat,
                            value = value,
                            onChange = { newS, newV ->
                                sat = newS
                                value = newV
                                updateActiveColor(hsvToArgb(alpha, hue, newS, newV))
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp),
                        )

                        // Hue Spectrum Bar
                        HueSliderBar(
                            hue = hue,
                            onChange = { newH ->
                                hue = newH
                                updateActiveColor(hsvToArgb(alpha, newH, sat, value))
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(22.dp),
                        )

                        // Opacity / Alpha Bar
                        AlphaSliderBar(
                            baseColor = hsvToArgb(1f, hue, sat, value),
                            alpha = alpha,
                            onChange = { newA ->
                                alpha = newA
                                updateActiveColor(hsvToArgb(newA, hue, sat, value))
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(18.dp),
                        )

                        // Active Swatch + Hex Input
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(activeColorInt))
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                            )
                            OutlinedTextField(
                                value = hexText,
                                onValueChange = { raw ->
                                    hexText = raw
                                    val parsed = ThemeSchema.parseColorHex(raw)
                                    if (parsed != null) {
                                        hexError = false
                                        updateActiveColor(parsed)
                                    } else {
                                        hexError = raw.isNotBlank()
                                    }
                                },
                                label = { Text("Hex") },
                                isError = hexError,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                            )
                            val canResetStripToken = (activeToken == ColorToken.STRIP_BG && stripBgColor != 0) ||
                                (activeToken == ColorToken.STRIP_TEXT && stripTextColor != 0) ||
                                (activeToken == ColorToken.STRIP_ACCENT && stripAccentColor != 0)
                            if (canResetStripToken) {
                                Surface(
                                    onClick = {
                                        pushUndoSnapshot(previewThemeSnapshot)
                                        when (activeToken) {
                                            ColorToken.STRIP_BG -> stripBgColor = 0
                                            ColorToken.STRIP_TEXT -> stripTextColor = 0
                                            ColorToken.STRIP_ACCENT -> stripAccentColor = 0
                                            else -> Unit
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                ) {
                                    Text(
                                        text = if (isEnglish) "Auto" else "অটো",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                    )
                                }
                            }
                        }

                        // Curated 2-Row Swatches
                        val curatedSwatches = listOf(
                            0xFF0A0D12.toInt(), 0xFF12151A.toInt(), 0xFF1C2128.toInt(), 0xFF2C3440.toInt(),
                            0xFF0F2A4A.toInt(), 0xFF161210.toInt(), 0xFFECEAE4.toInt(), 0xFFFFFFFF.toInt(),
                            0xFF00E5B8.toInt(), 0xFF38BDF8.toInt(), 0xFF2563EB.toInt(), 0xFF10B981.toInt(),
                            0xFFFFB000.toInt(), 0xFFEA580C.toInt(), 0xFFD9381E.toInt(), 0xFF8B5CF6.toInt(),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            curatedSwatches.chunked(8).forEach { row ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    row.forEach { col ->
                                        val chosen = activeColorInt == col
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(Color(col))
                                                .border(
                                                    width = if (chosen) 2.2.dp else 0.8.dp,
                                                    color = if (chosen) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.35f),
                                                    shape = CircleShape,
                                                )
                                                .clickable {
                                                    pushUndoSnapshot(previewThemeSnapshot)
                                                    updateActiveColor(col)
                                                },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (chosen) {
                                                Icon(
                                                    imageVector = Icons.Filled.Check,
                                                    contentDescription = null,
                                                    tint = ThemeContrastUtils.bestForeground(Color(col)),
                                                    modifier = Modifier.size(14.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(24.dp))
                    }

                    EditorTab.SHAPE -> {
                        Text(
                            text = if (isEnglish) "Surface Material" else "সারফেস ম্যাটেরিয়াল",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            KeySurfaceStyle.values().forEach { sStyle ->
                                val selected = surfaceStyle == sStyle
                                Surface(
                                    shape = CircleShape,
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { surfaceStyle = sStyle },
                                ) {
                                    Text(
                                        text = if (isEnglish) sStyle.titleEnglish else sStyle.titleBengali,
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        MinimalSlider(
                            label = if (isEnglish) "Roundness" else "গোলাকারতা",
                            valueText = "${String.format(Locale.US, "%.2f", cornerRadiusScale)}x",
                            value = cornerRadiusScale,
                            range = 0.4f..1.8f,
                            onChange = { cornerRadiusScale = it },
                        )
                        MinimalSlider(
                            label = if (isEnglish) "Border" else "বর্ডার",
                            valueText = "${String.format(Locale.US, "%.1f", borderWidthDp)} dp",
                            value = borderWidthDp,
                            range = 0f..3.0f,
                            onChange = { borderWidthDp = it },
                        )

                        // ── Suggestion Strip Customization ──────────────────
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                            modifier = Modifier.padding(vertical = 4.dp),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = if (isEnglish) "Suggestion Strip" else "সাজেশন স্ট্রিপ",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            val hasStripOverride = stripBgColor != 0 || stripTextColor != 0 ||
                                stripAccentColor != 0 || stripStyle != StripStyle.PILL ||
                                !stripShowDividers || stripShowHairline
                            if (hasStripOverride) {
                                Text(
                                    text = if (isEnglish) "Auto" else "অটো",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable {
                                            pushUndoSnapshot(previewThemeSnapshot)
                                            stripBgColor = 0
                                            stripTextColor = 0
                                            stripAccentColor = 0
                                            stripStyle = StripStyle.PILL
                                            stripShowDividers = true
                                            stripShowHairline = false
                                        }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            StripStyle.values().forEach { style ->
                                val selected = stripStyle == style
                                Surface(
                                    shape = CircleShape,
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable {
                                            pushUndoSnapshot(previewThemeSnapshot)
                                            stripStyle = style
                                        },
                                ) {
                                    Text(
                                        text = if (isEnglish) style.titleEnglish else style.titleBengali,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = if (isEnglish) "Show dividers" else "বিভাজক দেখান",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Switch(
                                checked = stripShowDividers,
                                onCheckedChange = {
                                    pushUndoSnapshot(previewThemeSnapshot)
                                    stripShowDividers = it
                                },
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = if (isEnglish) "Bottom hairline" else "নিচের চিকন রেখা",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Switch(
                                checked = stripShowHairline,
                                onCheckedChange = {
                                    pushUndoSnapshot(previewThemeSnapshot)
                                    stripShowHairline = it
                                },
                            )
                        }
                    }

                    EditorTab.LIGHT -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            LightModeChoice.values().forEach { choice ->
                                val selected = lightChoice == choice
                                Surface(
                                    shape = CircleShape,
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(CircleShape)
                                        .clickable { lightChoice = choice },
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 9.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = if (isEnglish) choice.labelEn else choice.labelBn,
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }

                        when (lightChoice) {
                            LightModeChoice.STATIC -> Unit
                            LightModeChoice.REACTIVE -> {
                                @OptIn(ExperimentalLayoutApi::class)
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    listOf(
                                        RippleStyle.RING,
                                        RippleStyle.KEY_FADE,
                                        RippleStyle.BLOOM,
                                        RippleStyle.BEHIND_KEY_WAVE,
                                    ).forEach { style ->
                                        val selected = rippleStyle == style
                                        Surface(
                                            shape = CircleShape,
                                            color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surfaceContainerLow,
                                            border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .clickable { rippleStyle = style },
                                        ) {
                                            Text(
                                                text = if (isEnglish) style.titleEnglish else style.titleBengali,
                                                fontSize = 11.5.sp,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                            )
                                        }
                                    }
                                }
                                MinimalSlider(
                                    label = if (isEnglish) "Radius" else "ব্যাসার্ধ",
                                    valueText = "${String.format(Locale.US, "%.2f", rippleRadiusScale)}x",
                                    value = rippleRadiusScale,
                                    range = 0.5f..1.8f,
                                    onChange = { rippleRadiusScale = it },
                                )
                                MinimalSlider(
                                    label = if (isEnglish) "Duration" else "সময়",
                                    valueText = "$rippleDurationMs ms",
                                    value = rippleDurationMs.toFloat(),
                                    range = 180f..1000f,
                                    onChange = { rippleDurationMs = it.toInt() },
                                )
                                MinimalSlider(
                                    label = if (isEnglish) "Hue Shift" else "রঙ পরিবর্তন",
                                    valueText = if (rippleHueStep <= 0.01f) {
                                        if (isEnglish) "Accent" else "একক"
                                    } else "${rippleHueStep.toInt()}°",
                                    value = rippleHueStep,
                                    range = 0f..120f,
                                    onChange = { rippleHueStep = it },
                                )
                            }
                            LightModeChoice.AMBIENT -> {
                                @OptIn(ExperimentalLayoutApi::class)
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    ChromaMode.values()
                                        .filter { it != ChromaMode.NONE && it != ChromaMode.REACTIVE_RIPPLE }
                                        .forEach { mode ->
                                            val selected = chromaMode == mode
                                            val dot = Color(ThemeChromaUtils.getColorAtPhase(mode, phase, 0.5f))
                                            Surface(
                                                shape = CircleShape,
                                                color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                                else MaterialTheme.colorScheme.surfaceContainerLow,
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .clickable { chromaMode = mode },
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(dot))
                                                    Text(
                                                        text = if (isEnglish) mode.titleEnglish else mode.titleBengali,
                                                        fontSize = 12.sp,
                                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                    )
                                                }
                                            }
                                        }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    ChromaStyle.values().forEach { style ->
                                        val selected = chromaStyle == style
                                        Surface(
                                            shape = CircleShape,
                                            color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surfaceContainerLow,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(CircleShape)
                                                .clickable { chromaStyle = style },
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(vertical = 8.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = if (isEnglish) style.titleEnglish else style.titleBengali,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Clean single-row Effects summary → opens flat full-screen EffectsPickerSheet
                        var showEditorEffectsSheet by remember { mutableStateOf(false) }
                        val editorEffectsCtx = androidx.compose.ui.platform.LocalContext.current
                        val editorEffectsPrefs = remember(editorEffectsCtx) {
                            com.lekhani.android.data.settings.KeyboardPreferences.get(editorEffectsCtx)
                        }
                        val editorEffectsSummary = remember(pressEffectsMask, isEnglish) {
                            summarizeActiveEffects(pressEffectsMask, isEnglish)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showEditorEffectsSheet = true }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = if (isEnglish) "Effects" else "ইফেক্ট",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = editorEffectsSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (pressEffectsMask != 0) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Icon(
                                    imageVector = Icons.Filled.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        if (showEditorEffectsSheet) {
                            EffectsPickerSheet(
                                theme = previewThemeSnapshot,
                                prefs = editorEffectsPrefs,
                                selectedEffectsMask = pressEffectsMask,
                                isEnglish = isEnglish,
                                onEffectsMaskChanged = { pressEffectsMask = it },
                                onDismiss = { showEditorEffectsSheet = false },
                            )
                        }

                        // Clean single-row Wallpaper summary → opens Wallpaper Studio & embeds config in theme
                        var showEditorWallpaperSheet by remember { mutableStateOf(false) }
                        val editorWpScope = rememberCoroutineScope()
                        val editorWpLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                            contract = androidx.activity.result.contract.ActivityResultContracts.GetContent(),
                        ) { pickedUri ->
                            if (pickedUri != null) {
                                editorWpScope.launch {
                                    val copied = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                        com.lekhani.android.data.settings.WallpaperImageHelper.savePickedWallpaperForTheme(
                                            editorEffectsCtx,
                                            pickedUri,
                                            initialTheme.id.ifBlank { "editor" },
                                        )
                                    }
                                    if (!copied.isNullOrBlank()) {
                                        editorWallpaperDirty = true
                                        editorEffectsPrefs.customWallpaperUri = copied
                                        editorEffectsPrefs.wallpaperEnabled = true
                                        editorWallpaperUri = copied
                                        editorWallpaperOpacity = editorEffectsPrefs.wallpaperOpacity
                                        editorWallpaperDim = editorEffectsPrefs.wallpaperDim
                                        editorWallpaperBlur = editorEffectsPrefs.wallpaperBlur
                                        editorWallpaperZoom = editorEffectsPrefs.wallpaperZoom
                                    }
                                }
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showEditorWallpaperSheet = true }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = if (isEnglish) "Wallpaper" else "ওয়ালপেপার",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = if (editorWallpaperUri.isNotBlank()) {
                                        if (isEnglish) "Custom photo" else "নিজস্ব ছবি"
                                    } else {
                                        if (isEnglish) "None" else "কোনোটি নয়"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (editorWallpaperUri.isNotBlank()) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                                Icon(
                                    imageVector = Icons.Filled.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        if (showEditorWallpaperSheet) {
                            WallpaperStudioSheet(
                                theme = previewThemeSnapshot,
                                prefs = editorEffectsPrefs,
                                wallpaperUri = editorWallpaperUri.ifBlank { editorEffectsPrefs.customWallpaperUri },
                                wallpaperThumb = null,
                                isEnglish = isEnglish,
                                onPickImage = { editorWpLauncher.launch("image/*") },
                                onWallpaperRemoved = {
                                    editorWallpaperDirty = true
                                    editorWallpaperUri = ""
                                },
                                onChanged = {
                                    editorWallpaperDirty = true
                                    if (editorEffectsPrefs.wallpaperEnabled && editorEffectsPrefs.customWallpaperUri.isNotBlank()) {
                                        editorWallpaperUri = editorEffectsPrefs.customWallpaperUri
                                        editorWallpaperOpacity = editorEffectsPrefs.wallpaperOpacity
                                        editorWallpaperDim = editorEffectsPrefs.wallpaperDim
                                        editorWallpaperBlur = editorEffectsPrefs.wallpaperBlur
                                        editorWallpaperZoom = editorEffectsPrefs.wallpaperZoom
                                    } else if (!editorEffectsPrefs.wallpaperEnabled) {
                                        editorWallpaperUri = ""
                                    }
                                },
                                onDismiss = { showEditorWallpaperSheet = false },
                            )
                        }

                        // Elevation & Flatness segmented control
                        Text(
                            text = if (isEnglish) "Keycap Elevation" else "কী এলিভেশন",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth().height(38.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize().padding(3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                listOf(
                                    Triple(true, 0f, if (isEnglish) "Flat" else "ফ্ল্যাট"),
                                    Triple(false, 1.5f, if (isEnglish) "Subtle" else "হালকা"),
                                    Triple(false, 2.8f, if (isEnglish) "Elevated" else "উঁচু"),
                                ).forEach { (flat, shadow, label) ->
                                    val selected = isFlat == flat && (!flat && kotlin.math.abs(keyShadowDp - shadow) < 0.6f || flat)
                                    Surface(
                                        shape = CircleShape,
                                        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
                                        shadowElevation = if (selected) 1.dp else 0.dp,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .clip(CircleShape)
                                            .clickable {
                                                isFlat = flat
                                                keyShadowDp = shadow
                                            },
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = label,
                                                fontSize = 11.5.sp,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Fine-tuning sliders for Speed, Glow, Glass & Artwork
                        if (lightChoice != LightModeChoice.STATIC) {
                            Text(
                                text = "${if (isEnglish) "Animation Speed" else "অ্যানিমেশন গতি"} · ${"%.1f".format(chromaSpeedScale)}×",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Slider(
                                value = chromaSpeedScale,
                                onValueChange = { chromaSpeedScale = it },
                                valueRange = 0.5f..2.0f,
                            )
                            Text(
                                text = "${if (isEnglish) "Glow Intensity" else "গ্লো তীব্রতা"} · ${(glowIntensity * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Slider(
                                value = glowIntensity,
                                onValueChange = { glowIntensity = it },
                                valueRange = 0.4f..1.5f,
                            )
                        }
                        if (surfaceStyle == KeySurfaceStyle.FROSTED_GLASS || (bgGradStart != 0 && bgGradEnd != 0)) {
                            Text(
                                text = "${if (isEnglish) "Glass Opacity" else "গ্লাস স্বচ্ছতা"} · ${(glassOpacity * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Slider(
                                value = glassOpacity,
                                onValueChange = { glassOpacity = it },
                                valueRange = 0.5f..1.4f,
                            )
                        }
                        if (surfaceStyle == KeySurfaceStyle.DRAGON_SCALE) {
                            Text(
                                text = "${if (isEnglish) "Artwork Opacity" else "আর্টওয়ার্ক স্বচ্ছতা"} · ${(artworkOpacity * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Slider(
                                value = artworkOpacity,
                                onValueChange = { artworkOpacity = it },
                                valueRange = 0.25f..1.35f,
                            )
                        }
                    }

                    EditorTab.INFO -> {
                        OutlinedTextField(
                            value = if (isEnglish) nameEnglish else nameBengali,
                            onValueChange = { if (isEnglish) nameEnglish = it else nameBengali = it },
                            label = { Text(if (isEnglish) "Name" else "নাম") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = author,
                                onValueChange = { author = it },
                                label = { Text(if (isEnglish) "Author" else "নির্মাতা") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                            )
                            OutlinedTextField(
                                value = tagsRaw,
                                onValueChange = { tagsRaw = it },
                                label = { Text(if (isEnglish) "Tags" else "ট্যাগ") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                            )
                        }
                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            label = { Text(if (isEnglish) "Note" else "বিবরণ") },
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(28.dp))
            }
        }

        if (showBasePicker) {
            BaseThemePickerDialog(
                themes = baseThemes,
                isEnglish = isEnglish,
                onPick = { chosen ->
                    applyThemeValues(chosen, updateBaseName = true)
                    showBasePicker = false
                },
                onDismiss = { showBasePicker = false },
            )
        }
    }
}

@Composable
private fun SaturationValuePad(
    hue: Float,
    sat: Float,
    value: Float,
    onChange: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hueColor = remember(hue) { Color.hsv(hue.coerceIn(0f, 360f), 1f, 1f) }
    val currentOnChange by rememberUpdatedState(onChange)
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .border(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f), shape)
            .pointerInput(Unit) {
                detectTapGestures { pos ->
                    val s = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    val v = (1f - pos.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                    currentOnChange(s, v)
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val s = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    val v = (1f - change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                    currentOnChange(s, v)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(Brush.horizontalGradient(listOf(Color.White, hueColor)))
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
            val cx = sat.coerceIn(0f, 1f) * size.width
            val cy = (1f - value.coerceIn(0f, 1f)) * size.height
            drawCircle(Color.Black.copy(alpha = 0.35f), radius = 10.dp.toPx(), center = Offset(cx, cy))
            drawCircle(Color.White, radius = 8.5.dp.toPx(), center = Offset(cx, cy), style = Stroke(2.2.dp.toPx()))
        }
    }
}

@Composable
private fun HueSliderBar(
    hue: Float,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnChange by rememberUpdatedState(onChange)
    val spectrum = remember {
        listOf(
            Color.Red,
            Color.Yellow,
            Color.Green,
            Color.Cyan,
            Color.Blue,
            Color.Magenta,
            Color.Red,
        )
    }
    Box(
        modifier = modifier
            .clip(CircleShape)
            .border(0.6.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), CircleShape)
            .pointerInput(Unit) {
                detectTapGestures { pos ->
                    currentOnChange(((pos.x / size.width.coerceAtLeast(1)) * 360f).coerceIn(0f, 360f))
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    currentOnChange(((change.position.x / size.width.coerceAtLeast(1)) * 360f).coerceIn(0f, 360f))
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRoundRect(Brush.horizontalGradient(spectrum), cornerRadius = CornerRadius(size.height / 2f))
            val cx = ((hue.coerceIn(0f, 360f) / 360f) * size.width)
                .coerceIn(size.height / 2f, (size.width - size.height / 2f).coerceAtLeast(size.height / 2f))
            drawCircle(Color.White, radius = (size.height * 0.44f), center = Offset(cx, size.height / 2f), style = Stroke(2.4.dp.toPx()))
        }
    }
}

@Composable
private fun AlphaSliderBar(
    baseColor: Int,
    alpha: Float,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnChange by rememberUpdatedState(onChange)
    val solid = Color(baseColor or 0xFF000000.toInt())
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(Color(0xFFDDE1E6))
            .border(0.6.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), CircleShape)
            .pointerInput(Unit) {
                detectTapGestures { pos ->
                    currentOnChange((pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f))
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    currentOnChange((change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f))
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(solid.copy(alpha = 0f), solid)),
                cornerRadius = CornerRadius(size.height / 2f),
            )
            val cx = (alpha.coerceIn(0f, 1f) * size.width)
                .coerceIn(size.height / 2f, (size.width - size.height / 2f).coerceAtLeast(size.height / 2f))
            drawCircle(Color.White, radius = (size.height * 0.42f), center = Offset(cx, size.height / 2f), style = Stroke(2.2.dp.toPx()))
        }
    }
}

@Composable
private fun PinnedKeyboardPreview(
    theme: KeyboardTheme,
    activeToken: ColorToken,
    showTargetIndicator: Boolean,
    lightChoice: LightModeChoice,
    chromaMode: ChromaMode,
    chromaStyle: ChromaStyle,
    cornerRadiusScale: Float,
    borderWidthDp: Float,
    rippleHueStep: Float,
    phase: Float,
    tapXRatio: Float,
    tapCount: Int,
    isEnglish: Boolean,
    onTokenTap: (ColorToken, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember(ctx) { KeyboardPreferences.get(ctx) }
    val previewLayoutType = if (isEnglish) LekhaniLayoutType.ENGLISH else LekhaniLayoutType.AVRO
    val previewLayout = remember(isEnglish) {
        if (isEnglish) EnglishQwertyLayout.layout else AvroPhoneticLayout.layout
    }
    val sampleCandidates = remember(isEnglish) {
        if (isEnglish) {
            listOf(
                CandidateItem(text = "lekhani", isPrimary = true),
                CandidateItem(text = "bengali"),
                CandidateItem(text = "typing"),
                CandidateItem(text = "smart"),
            )
        } else {
            listOf(
                CandidateItem(text = "লেখনী", isPrimary = true),
                CandidateItem(text = "বাংলা"),
                CandidateItem(text = "টাইপিং"),
                CandidateItem(text = "স্মার্ট"),
            )
        }
    }

    // Briefly highlight the edited region & show a subtle "Editing: <token>" pill when switching tokens.
    var indicatorVisible by remember { mutableStateOf(false) }
    LaunchedEffect(activeToken, showTargetIndicator) {
        if (!showTargetIndicator) {
            indicatorVisible = false
            return@LaunchedEffect
        }
        indicatorVisible = true
        kotlinx.coroutines.delay(1_400L)
        indicatorVisible = false
    }
    val highlightAlpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (indicatorVisible) 1f else 0f,
        animationSpec = tween(durationMillis = if (indicatorVisible) 140 else 320),
        label = "previewTargetAlpha",
    )
    val isStripToken = activeToken == ColorToken.STRIP_BG ||
        activeToken == ColorToken.STRIP_TEXT ||
        activeToken == ColorToken.STRIP_ACCENT
    val isBoardToken = activeToken == ColorToken.BACKGROUND
    val isKeyRegionToken = !isStripToken && !isBoardToken
    val highlightColor = MaterialTheme.colorScheme.primary

    Box(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(theme.backgroundColor))
                .border(
                    width = if (isBoardToken && highlightAlpha > 0.01f) 2.dp else 1.dp,
                    color = if (isBoardToken && highlightAlpha > 0.01f) {
                        highlightColor.copy(alpha = 0.85f * highlightAlpha)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                    },
                    shape = RoundedCornerShape(16.dp),
                ),
        ) {
            // Real hardware-accelerated CandidateStripCanvasView (pixel-identical to IME)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .then(
                        if (isStripToken && highlightAlpha > 0.01f) {
                            Modifier.border(
                                width = 2.dp,
                                color = highlightColor.copy(alpha = 0.85f * highlightAlpha),
                                shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                            )
                        } else {
                            Modifier
                        }
                    ),
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { viewCtx ->
                        CandidateStripCanvasView(viewCtx).apply {
                            applyTheme(theme)
                            setCandidates(sampleCandidates)
                            onCandidateClick = { onTokenTap(ColorToken.STRIP_BG, 0.5f) }
                            onShowToolbarClick = { onTokenTap(ColorToken.STRIP_BG, 0.5f) }
                        }
                    },
                    update = { strip ->
                        strip.applyTheme(theme)
                        strip.setCandidates(sampleCandidates)
                        strip.invalidate()
                    },
                )
            }

            // Real hardware-accelerated KeyboardCanvasView (pixel-identical to IME)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
                    .then(
                        if (isKeyRegionToken && highlightAlpha > 0.01f) {
                            Modifier.border(
                                width = 2.dp,
                                color = highlightColor.copy(alpha = 0.72f * highlightAlpha),
                                shape = RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp),
                            )
                        } else {
                            Modifier
                        }
                    ),
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { viewCtx ->
                        KeyboardCanvasView(viewCtx).apply {
                            setNavBarBottomInsetPx(0)
                            setLiveBottomChin(0f)
                            setLiveHeightScale(0.76f)
                            applyPreferences(prefs)
                            applyTheme(theme)
                            setMotionDemoPreview(true)
                            tag = previewLayoutType
                            setLayout(previewLayout, previewLayoutType, false)
                            keyListener = object : KeyboardCanvasView.KeyListener {
                                override fun onKey(key: Key, action: KeyAction) {
                                    when (action) {
                                        is KeyAction.Shift -> onTokenTap(ColorToken.SHIFT, 0.08f)
                                        is KeyAction.Space -> onTokenTap(ColorToken.SPACE, 0.5f)
                                        is KeyAction.Enter -> onTokenTap(ColorToken.ACCENT, 0.92f)
                                        is KeyAction.Backspace -> onTokenTap(ColorToken.SPECIAL, 0.88f)
                                        else -> onTokenTap(ColorToken.KEY, 0.5f)
                                    }
                                }
                                override fun onSpaceSwipe(direction: Int) {}
                                override fun onSpaceLongPress() {}
                                override fun onGlideGesture(keys: List<String>) {}
                                override fun onCursorMove(deltaChars: Int) {}
                                override fun onSwipeDelete(wordCount: Int) {}
                                override fun onSwipeDeletePreview(wordCount: Int) {}
                                override fun onFormFactorChange(newFormFactor: KeyboardPreferences.FormFactor) {}
                            }
                        }
                    },
                    update = { kb ->
                        kb.setNavBarBottomInsetPx(0)
                        kb.setLiveBottomChin(0f)
                        if (kb.tag != previewLayoutType) {
                            kb.tag = previewLayoutType
                            kb.setLayout(previewLayout, previewLayoutType, false)
                        }
                        kb.applyTheme(theme)
                        kb.invalidate()
                    },
                )
            }
        }

        // Floating fading indicator badge naming the exact token being edited
        if (highlightAlpha > 0.01f) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.88f * highlightAlpha),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .align(if (isStripToken) Alignment.BottomCenter else Alignment.TopCenter)
                    .padding(vertical = 8.dp),
            ) {
                Text(
                    text = if (isEnglish) "Editing: ${activeToken.labelEn}" else "সম্পাদনা: ${activeToken.labelBn}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = highlightAlpha),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun BaseThemePickerDialog(
    themes: List<KeyboardTheme>,
    isEnglish: Boolean,
    onPick: (KeyboardTheme) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var tone by remember { mutableIntStateOf(0) }
    val filtered = remember(themes, query, tone) {
        val q = query.trim().lowercase(Locale.US)
        themes.filter { t ->
            val toneOk = when (tone) {
                1 -> t.isDark
                2 -> !t.isDark
                else -> true
            }
            val match = q.isEmpty() ||
                t.nameEnglish.lowercase(Locale.US).contains(q) ||
                t.nameBengali.lowercase(Locale.US).contains(q)
            toneOk && match
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(24.dp)),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = if (isEnglish) "Start from theme" else "থিম বেছে নিন",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(if (isEnglish) "Search..." else "খুঁজুন...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        0 to (if (isEnglish) "All" else "সব"),
                        1 to (if (isEnglish) "Dark" else "ডার্ক"),
                        2 to (if (isEnglish) "Light" else "লাইট"),
                    ).forEach { (id, label) ->
                        val selected = tone == id
                        Surface(
                            shape = CircleShape,
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { tone = id },
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(filtered, key = { "${if (it.isCustom) "c" else "p"}_${it.id}" }) { theme ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .clickable { onPick(theme) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy((-4).dp)) {
                                listOf(
                                    theme.backgroundColor,
                                    theme.keyNormalColor,
                                    theme.accentColor,
                                    theme.labelColor,
                                ).forEach { argb ->
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(Color(argb))
                                            .border(1.dp, MaterialTheme.colorScheme.surface, CircleShape),
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isEnglish) theme.nameEnglish else theme.nameBengali,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = buildString {
                                        append(if (theme.isDark) "Dark" else "Light")
                                        if (theme.isCustom) append(" • Custom")
                                        else if (theme.surfaceStyle != KeySurfaceStyle.STANDARD) append(" • ${theme.surfaceStyle.titleEnglish}")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    OutlinedButton(onClick = onDismiss, shape = CircleShape) {
                        Text(if (isEnglish) "Cancel" else "বাতিল")
                    }
                }
            }
        }
    }
}

@Composable
private fun MinimalSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace),
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            modifier = Modifier.fillMaxWidth().height(36.dp),
        )
    }
}

private fun hsvToArgb(alpha: Float, hue: Float, sat: Float, value: Float): Int {
    val a = (alpha.coerceIn(0f, 1f) * 255f).toInt().coerceIn(0, 255)
    val rgb = android.graphics.Color.HSVToColor(
        floatArrayOf(hue.coerceIn(0f, 360f), sat.coerceIn(0f, 1f), value.coerceIn(0f, 1f))
    )
    return (a shl 24) or (rgb and 0x00FFFFFF)
}
