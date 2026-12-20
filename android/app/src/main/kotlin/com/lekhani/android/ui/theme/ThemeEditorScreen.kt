package com.lekhani.android.ui.theme

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lekhani.android.theme.ChromaMode
import com.lekhani.android.theme.ChromaStyle
import com.lekhani.android.theme.KeySurfaceStyle
import com.lekhani.android.theme.KeyboardTheme
import com.lekhani.android.theme.ThemeCategory
import com.lekhani.android.theme.ThemeChromaUtils
import com.lekhani.android.theme.ThemeContrastUtils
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
}

private enum class LightModeChoice(val labelEn: String, val labelBn: String) {
    STATIC("Static", "স্ট্যাটিক"),
    REACTIVE("Tap Ripple", "ট্যাপ রিপল"),
    AMBIENT("RGB Wave", "আরজিবি"),
}

/**
 * ThemeEditorScreen
 * Full-screen, focused theme creator with:
 * - Pinned live interactive keyboard preview (tap any key to trigger a ripple)
 * - 4 clean tabs: Colors, Shape, Light, Info (no giant scroll wall)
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

    var lastTappedXRatio by remember { mutableFloatStateOf(-1f) }
    var tapCount by remember { mutableIntStateOf(0) }

    fun applyBaseTheme(source: KeyboardTheme) {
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
        surfaceStyle = source.surfaceStyle
        cornerRadiusScale = source.cornerRadiusScale
        borderWidthDp = source.borderWidthDp
        rippleRadiusScale = source.rippleRadiusScale
        rippleDurationMs = source.rippleDurationMs
        rippleHueStep = source.rippleHueStep
        lightChoice = when {
            !source.isRgbChroma -> LightModeChoice.STATIC
            source.chromaMode == ChromaMode.REACTIVE_RIPPLE -> LightModeChoice.REACTIVE
            else -> LightModeChoice.AMBIENT
        }
        if (source.chromaMode != ChromaMode.NONE && source.chromaMode != ChromaMode.REACTIVE_RIPPLE) {
            chromaMode = source.chromaMode
        }
        chromaStyle = source.chromaStyle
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
        )
    }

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
        }
    }

    var hexText by remember { mutableStateOf(ThemeSchema.formatColorHex(activeColorInt)) }
    var hexError by remember { mutableStateOf(false) }

    LaunchedEffect(activeToken, activeColorInt) {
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

    val contrast = remember(labelColor, keyColor) {
        ThemeContrastUtils.contrastRatio(labelColor, keyColor)
    }
    val isContrastOk = contrast >= 4.5

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // ── Minimal Top Bar ────────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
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
                    IconButton(onClick = { showBasePicker = true }) {
                        Icon(
                            imageVector = Icons.Filled.Palette,
                            contentDescription = if (isEnglish) "Start from theme" else "থিম থেকে শুরু করুন",
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(onClick = { onShare(buildCurrentTheme()) }) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = if (isEnglish) "Share" else "শেয়ার",
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Button(
                        onClick = { onSave(buildCurrentTheme()) },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
                        modifier = Modifier.height(36.dp),
                    ) {
                        Text(
                            text = if (isEnglish) "Save" else "সেভ",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }
            }

            // ── Pinned Live Interactive Preview ────────────────────────────
            PinnedKeyboardPreview(
                bgColor = bgColor,
                keyColor = keyColor,
                shiftColor = shiftColor,
                spaceColor = spaceColor,
                specialColor = specialColor,
                borderColor = borderColor,
                labelColor = labelColor,
                labelDimColor = labelDimColor,
                accentColor = accentColor,
                lightChoice = lightChoice,
                chromaMode = chromaMode,
                chromaStyle = chromaStyle,
                cornerRadiusScale = cornerRadiusScale,
                borderWidthDp = borderWidthDp,
                rippleHueStep = rippleHueStep,
                phase = phase,
                tapXRatio = lastTappedXRatio,
                tapCount = tapCount,
                isEnglish = isEnglish,
                onKeyTap = { xRatio ->
                    lastTappedXRatio = xRatio
                    tapCount++
                },
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            )

            // ── Clean 4-Tab Bar ────────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp)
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
                            .background(
                                if (selected) MaterialTheme.colorScheme.surface
                                else Color.Transparent
                            )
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
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (activeTab) {
                    EditorTab.COLORS -> {
                        // Scrollable single-row token strip with live swatch dots
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            ColorToken.values().forEach { token ->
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
                                    }
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { activeToken = token },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(tokColor)
                                                .border(0.7.dp, Color.Gray.copy(alpha = 0.45f), CircleShape)
                                        )
                                        Text(
                                            text = if (isEnglish) token.labelEn else token.labelBn,
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }

                        // Hex row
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
                        }

                        // RGBA sliders
                        val a = (activeColorInt ushr 24) and 0xFF
                        val r = (activeColorInt ushr 16) and 0xFF
                        val g = (activeColorInt ushr 8) and 0xFF
                        val b = activeColorInt and 0xFF
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            ChannelSlider("R", r, Color(0xFFEF4444)) { updateActiveColor((a shl 24) or (it shl 16) or (g shl 8) or b) }
                            ChannelSlider("G", g, Color(0xFF22C55E)) { updateActiveColor((a shl 24) or (r shl 16) or (it shl 8) or b) }
                            ChannelSlider("B", b, Color(0xFF3B82F6)) { updateActiveColor((a shl 24) or (r shl 16) or (g shl 8) or it) }
                            ChannelSlider("A", a, MaterialTheme.colorScheme.onSurfaceVariant) { updateActiveColor((it shl 24) or (r shl 16) or (g shl 8) or b) }
                        }

                        // Quick Palette Row
                        val quickSwatches = listOf(
                            0xFF0A0D12.toInt(), 0xFF12151A.toInt(), 0xFF1C2128.toInt(), 0xFF2C3440.toInt(),
                            0xFF0F172A.toInt(), 0xFF1E293B.toInt(), 0xFF00E5B8.toInt(), 0xFF38BDF8.toInt(),
                            0xFF2563EB.toInt(), 0xFF8B5CF6.toInt(), 0xFFF472B6.toInt(), 0xFFF59E0B.toInt(),
                            0xFF10B981.toInt(), 0xFFEF4444.toInt(), 0xFFECEFF4.toInt(), 0xFFFFFFFF.toInt(),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            quickSwatches.forEach { col ->
                                val chosen = activeColorInt == col
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Color(col))
                                        .border(
                                            width = if (chosen) 2.2.dp else 0.8.dp,
                                            color = if (chosen) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.4f),
                                            shape = CircleShape,
                                        )
                                        .clickable { updateActiveColor(col) },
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

                    EditorTab.SHAPE -> {
                        Text(
                            text = if (isEnglish) "Surface" else "সারফেস",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            KeySurfaceStyle.values().forEach { sStyle ->
                                val selected = surfaceStyle == sStyle
                                Surface(
                                    shape = CircleShape,
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerLow,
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
                                MinimalSlider(
                                    label = if (isEnglish) "Radius" else "ব্যাসার্ধ",
                                    valueText = "${String.format(Locale.US, "%.2f", rippleRadiusScale)}x",
                                    value = rippleRadiusScale,
                                    range = 0.5f..1.8f,
                                    onChange = { rippleRadiusScale = it },
                                )
                                MinimalSlider(
                                    label = if (isEnglish) "Duration" else "সময়",
                                    valueText = "${rippleDurationMs} ms",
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
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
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

                        // Contrast status pill
                        val badgeColor = if (isContrastOk) Color(0xFF15803D) else Color(0xFFC2410C)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(badgeColor.copy(alpha = 0.12f))
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = if (isContrastOk) Icons.Filled.Check else Icons.Filled.Warning,
                                    contentDescription = null,
                                    tint = badgeColor,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = "${String.format(Locale.US, "%.1f", contrast)}:1",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = badgeColor,
                                )
                            }
                            if (!isContrastOk) {
                                Surface(
                                    onClick = {
                                        val w = ThemeContrastUtils.contrastRatio(0xFFFFFFFF.toInt(), keyColor)
                                        val bl = ThemeContrastUtils.contrastRatio(0xFF000000.toInt(), keyColor)
                                        labelColor = if (w >= bl) 0xFFFFFFFF.toInt() else 0xFF000000.toInt()
                                    },
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(13.dp))
                                        Text(if (isEnglish) "Fix" else "ঠিক করুন", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showBasePicker) {
            BaseThemePickerDialog(
                themes = baseThemes,
                isEnglish = isEnglish,
                onPick = { chosen ->
                    applyBaseTheme(chosen)
                    showBasePicker = false
                },
                onDismiss = { showBasePicker = false },
            )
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
    var tone by remember { mutableIntStateOf(0) } // 0=All, 1=Dark, 2=Light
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
private fun PinnedKeyboardPreview(
    bgColor: Int,
    keyColor: Int,
    shiftColor: Int,
    spaceColor: Int,
    specialColor: Int,
    borderColor: Int,
    labelColor: Int,
    labelDimColor: Int,
    accentColor: Int,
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
    onKeyTap: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val keyCorner = (6f * cornerRadiusScale).coerceIn(2f, 13f).dp
    val borderDp = borderWidthDp.coerceIn(0f, 3f).dp
    val shape = RoundedCornerShape(keyCorner)
    val rippleHue = (185f + tapCount * rippleHueStep) % 360f

    fun keyBorder(xRatio: Float): Modifier {
        return when (lightChoice) {
            LightModeChoice.STATIC -> if (borderDp > 0.dp) Modifier.border(borderDp, Color(borderColor), shape) else Modifier
            LightModeChoice.REACTIVE -> {
                val active = tapXRatio >= 0f && abs(xRatio - tapXRatio) < 0.22f
                if (active) {
                    val waveColor = if (rippleHueStep <= 0.01f) Color(accentColor)
                    else Color.hsv(rippleHue, 0.85f, 0.96f)
                    Modifier.border(1.5.dp, waveColor, shape)
                } else if (borderDp > 0.dp) {
                    Modifier.border(borderDp, Color(borderColor), shape)
                } else Modifier
            }
            LightModeChoice.AMBIENT -> {
                if (chromaStyle == ChromaStyle.CLEAN_MINIMAL) {
                    if (borderDp > 0.dp) Modifier.border(borderDp, Color(borderColor).copy(alpha = 0.5f), shape) else Modifier
                } else {
                    val w = if (chromaStyle == ChromaStyle.AMBIENT_BREATHE) 0.9.dp else 1.4.dp
                    Modifier.border(w, Color(ThemeChromaUtils.getColorAtPhase(chromaMode, phase, xRatio)), shape)
                }
            }
        }
    }

    val r1 = if (isEnglish) listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p")
    else listOf("দ", "ূ", "ী", "র", "ট", "এ", "ু", "ি", "ও", "প")
    val r2 = if (isEnglish) listOf("a", "s", "d", "f", "g", "h", "j", "k", "l")
    else listOf("া", "স", "ড", "ত", "গ", "হ", "জ", "ক", "ল")

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color(bgColor),
        border = BorderStroke(
            width = 1.dp,
            color = if (lightChoice == LightModeChoice.AMBIENT) {
                Color(ThemeChromaUtils.getColorAtPhase(chromaMode, phase, 0.5f)).copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
            }
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                r1.forEachIndexed { idx, ch ->
                    val x = idx.toFloat() / (r1.size - 1).coerceAtLeast(1)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(shape)
                            .background(Color(keyColor))
                            .then(keyBorder(x))
                            .clickable { onKeyTap(x) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(ch, color = Color(labelColor), fontSize = 13.sp)
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                r2.forEachIndexed { idx, ch ->
                    val x = idx.toFloat() / (r2.size - 1).coerceAtLeast(1)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(shape)
                            .background(Color(keyColor))
                            .then(keyBorder(x))
                            .clickable { onKeyTap(x) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(ch, color = Color(labelColor), fontSize = 13.sp)
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1.4f)
                        .height(34.dp)
                        .clip(shape)
                        .background(Color(shiftColor))
                        .then(keyBorder(0.05f))
                        .clickable { onKeyTap(0.05f) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("?123", color = Color(labelDimColor), fontSize = 10.5.sp)
                }
                Box(
                    modifier = Modifier
                        .weight(3.8f)
                        .height(34.dp)
                        .clip(shape)
                        .background(Color(spaceColor))
                        .then(keyBorder(0.5f))
                        .clickable { onKeyTap(0.5f) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(if (isEnglish) "Space" else "স্পেস", color = Color(labelColor), fontSize = 11.sp)
                }
                Box(
                    modifier = Modifier
                        .weight(1.0f)
                        .height(34.dp)
                        .clip(shape)
                        .background(Color(specialColor))
                        .then(keyBorder(0.8f))
                        .clickable { onKeyTap(0.8f) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(if (isEnglish) "." else "।", color = Color(accentColor), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
                Box(
                    modifier = Modifier
                        .weight(1.4f)
                        .height(34.dp)
                        .clip(shape)
                        .background(Color(accentColor))
                        .clickable { onKeyTap(0.95f) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "↵",
                        color = ThemeContrastUtils.bestForeground(Color(accentColor)),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun ChannelSlider(label: String, value: Int, tint: Color, onChange: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace),
            color = tint,
            modifier = Modifier.width(12.dp),
        )
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.toInt().coerceIn(0, 255)) },
            valueRange = 0f..255f,
            modifier = Modifier.weight(1f).height(26.dp),
        )
        Text(
            text = value.toString().padStart(3, ' '),
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(26.dp),
        )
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
    Column(modifier = Modifier.fillMaxWidth()) {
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
            modifier = Modifier.fillMaxWidth().height(28.dp),
        )
    }
}
