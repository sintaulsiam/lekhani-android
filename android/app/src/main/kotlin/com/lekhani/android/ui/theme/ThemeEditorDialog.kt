package com.lekhani.android.ui.theme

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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.lekhani.android.theme.ChromaMode
import com.lekhani.android.theme.ChromaStyle
import com.lekhani.android.theme.KeySurfaceStyle
import com.lekhani.android.theme.KeyboardTheme
import com.lekhani.android.theme.ThemeCategory
import com.lekhani.android.theme.ThemeChromaUtils
import com.lekhani.android.theme.ThemeContrastUtils
import com.lekhani.android.theme.ThemeSchema
import com.lekhani.android.ui.components.LekhaniSwitch
import java.util.Locale
import kotlin.math.abs

/**
 * ThemeEditorDialog
 * Interactive Material 3 theme customizer with:
 * - Real-time mini-keyboard preview (honors corner radius, border width, and REACTIVE_RIPPLE)
 * - All 12 color tokens with swatches, RGB sliders, and direct #AARRGGBB hex input
 * - Author & description metadata for shareable theme packages
 * - Creative shape & reactive ripple tuning (monochrome pulse or multi-hue RGB wave)
 * - WCAG 2.1 AA contrast badge with one-tap auto-fix
 */
@Composable
fun ThemeEditorDialog(
    initialTheme: KeyboardTheme,
    isEnglish: Boolean = false,
    onSave: (KeyboardTheme) -> Unit,
    onDismiss: () -> Unit,
) {
    var nameEnglish by remember { mutableStateOf(initialTheme.nameEnglish) }
    var nameBengali by remember { mutableStateOf(initialTheme.nameBengali) }
    var author by remember { mutableStateOf(initialTheme.author) }
    var description by remember { mutableStateOf(initialTheme.description) }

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

    var activeColorTarget by remember { mutableStateOf(ColorTarget.BACKGROUND) }
    var isRgbChroma by remember { mutableStateOf(initialTheme.isRgbChroma) }
    var chromaMode by remember {
        mutableStateOf(if (initialTheme.chromaMode != ChromaMode.NONE) initialTheme.chromaMode else ChromaMode.RAINBOW_FLOW)
    }
    var chromaStyle by remember { mutableStateOf(initialTheme.chromaStyle) }
    var surfaceStyle by remember { mutableStateOf(initialTheme.surfaceStyle) }

    var cornerRadiusScale by remember { mutableFloatStateOf(initialTheme.cornerRadiusScale) }
    var borderWidthDp by remember { mutableFloatStateOf(initialTheme.borderWidthDp) }
    var rippleRadiusScale by remember { mutableFloatStateOf(initialTheme.rippleRadiusScale) }
    var rippleDurationMs by remember { mutableIntStateOf(initialTheme.rippleDurationMs) }
    var rippleHueStep by remember { mutableFloatStateOf(initialTheme.rippleHueStep) }

    val activeColorInt = when (activeColorTarget) {
        ColorTarget.BACKGROUND -> bgColor
        ColorTarget.KEY -> keyColor
        ColorTarget.SHIFT -> shiftColor
        ColorTarget.SPACE -> spaceColor
        ColorTarget.SPECIAL -> specialColor
        ColorTarget.BORDER -> borderColor
        ColorTarget.TEXT -> labelColor
        ColorTarget.DIM_TEXT -> labelDimColor
        ColorTarget.ACCENT -> accentColor
        ColorTarget.RIPPLE -> rippleColor
        ColorTarget.GLIDE -> glideStrokeColor
        ColorTarget.GLOW -> glideGlowColor
    }

    fun applyColorToActiveTarget(colorInt: Int) {
        when (activeColorTarget) {
            ColorTarget.BACKGROUND -> bgColor = colorInt
            ColorTarget.KEY -> keyColor = colorInt
            ColorTarget.SHIFT -> shiftColor = colorInt
            ColorTarget.SPACE -> spaceColor = colorInt
            ColorTarget.SPECIAL -> specialColor = colorInt
            ColorTarget.BORDER -> borderColor = colorInt
            ColorTarget.TEXT -> labelColor = colorInt
            ColorTarget.DIM_TEXT -> labelDimColor = colorInt
            ColorTarget.ACCENT -> accentColor = colorInt
            ColorTarget.RIPPLE -> rippleColor = colorInt
            ColorTarget.GLIDE -> glideStrokeColor = colorInt
            ColorTarget.GLOW -> glideGlowColor = colorInt
        }
    }

    var hexInput by remember { mutableStateOf(ThemeSchema.formatColorHex(activeColorInt)) }
    var hexError by remember { mutableStateOf(false) }

    LaunchedEffect(activeColorTarget, activeColorInt) {
        val formatted = ThemeSchema.formatColorHex(activeColorInt)
        if (ThemeSchema.parseColorHex(hexInput) != activeColorInt) {
            hexInput = formatted
            hexError = false
        }
    }

    val isReactiveRipple = isRgbChroma && chromaMode == ChromaMode.REACTIVE_RIPPLE
    val isContinuousChroma = isRgbChroma && !isReactiveRipple

    val infiniteTransition = rememberInfiniteTransition(label = "DialogChroma")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "DialogChromaPhase"
    )

    val textContrast = remember(labelColor, keyColor) {
        ThemeContrastUtils.contrastRatio(labelColor, keyColor)
    }
    val isContrastPass = textContrast >= 4.5
    val previewCorner = (6f * cornerRadiusScale).coerceIn(2f, 12f).dp
    val previewBorderDp = borderWidthDp.coerceIn(0f, 3f).dp

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .clip(RoundedCornerShape(24.dp)),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isEnglish) "Theme Studio Editor" else "থিম স্টুডিও এডিটর",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Theme Name & Metadata
                OutlinedTextField(
                    value = if (isEnglish) nameEnglish else nameBengali,
                    onValueChange = {
                        if (isEnglish) nameEnglish = it else nameBengali = it
                    },
                    label = { Text(if (isEnglish) "Theme Name" else "থিমের নাম") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = author,
                        onValueChange = { author = it },
                        label = { Text(if (isEnglish) "Author (optional)" else "নির্মাতা (ঐচ্ছিক)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text(if (isEnglish) "Note (optional)" else "বিবরণ (ঐচ্ছিক)") },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // ── Live Mini-Keyboard Preview ────────────────────────────────
                Text(
                    text = if (isEnglish) "Live Preview" else "লাইভ কীবোর্ড প্রিভিউ",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(6.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(bgColor)),
                    border = if (isContinuousChroma) {
                        BorderStroke(1.5.dp, Color(ThemeChromaUtils.getColorAtPhase(chromaMode, phase, 0.5f)))
                    } else {
                        BorderStroke(1.dp, Color(borderColor).copy(alpha = 0.6f))
                    }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        fun keyBorderModifier(xRatio: Float): Modifier {
                            return when {
                                isReactiveRipple -> {
                                    val isRippled = abs(xRatio - 0.5f) < 0.16f && (phase % 0.5f) < 0.30f
                                    if (isRippled) {
                                        val c = if (rippleHueStep <= 0.01f) Color(accentColor)
                                        else Color(ThemeChromaUtils.getColorAtPhase(chromaMode, phase, xRatio))
                                        Modifier.border(1.5.dp, c, RoundedCornerShape(previewCorner))
                                    } else if (previewBorderDp > 0.dp) {
                                        Modifier.border(previewBorderDp, Color(borderColor), RoundedCornerShape(previewCorner))
                                    } else Modifier
                                }
                                isContinuousChroma && chromaStyle != ChromaStyle.CLEAN_MINIMAL -> {
                                    val w = if (chromaStyle == ChromaStyle.AMBIENT_BREATHE) 0.9.dp else 1.4.dp
                                    Modifier.border(w, Color(ThemeChromaUtils.getColorAtPhase(chromaMode, phase, xRatio)), RoundedCornerShape(previewCorner))
                                }
                                previewBorderDp > 0.dp -> {
                                    Modifier.border(previewBorderDp, Color(borderColor), RoundedCornerShape(previewCorner))
                                }
                                else -> Modifier
                            }
                        }

                        val r1 = listOf("আ", "ো", "ী", "প", "ব", "ম", "দ", "ল")
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            r1.forEachIndexed { colIdx, ch ->
                                val xRatio = colIdx.toFloat() / (r1.size - 1).toFloat()
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(28.dp)
                                        .clip(RoundedCornerShape(previewCorner))
                                        .background(Color(keyColor))
                                        .then(keyBorderModifier(xRatio)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(ch, color = Color(labelColor), fontSize = 12.sp)
                                }
                            }
                        }

                        val r2 = listOf("অ", "া", "ি", "র", "ত", "ন", "স", "ক")
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            r2.forEachIndexed { colIdx, ch ->
                                val xRatio = colIdx.toFloat() / (r2.size - 1).toFloat()
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(28.dp)
                                        .clip(RoundedCornerShape(previewCorner))
                                        .background(Color(keyColor))
                                        .then(keyBorderModifier(xRatio)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(ch, color = Color(labelColor), fontSize = 12.sp)
                                }
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(
                                modifier = Modifier
                                    .weight(1.3f)
                                    .height(28.dp)
                                    .clip(RoundedCornerShape(previewCorner))
                                    .background(Color(shiftColor))
                                    .then(keyBorderModifier(0.05f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("?123", color = Color(labelDimColor), fontSize = 10.sp)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(3.5f)
                                    .height(28.dp)
                                    .clip(RoundedCornerShape(previewCorner))
                                    .background(Color(spaceColor))
                                    .then(keyBorderModifier(0.5f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(if (isEnglish) "Space" else "স্পেস", color = Color(labelColor), fontSize = 10.sp)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(28.dp)
                                    .clip(RoundedCornerShape(previewCorner))
                                    .background(Color(specialColor))
                                    .then(keyBorderModifier(0.78f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isEnglish) "." else "।",
                                    color = Color(accentColor),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1.3f)
                                    .height(28.dp)
                                    .clip(RoundedCornerShape(previewCorner))
                                    .background(Color(accentColor))
                                    .then(
                                        if (isContinuousChroma) Modifier.border(
                                            1.4.dp,
                                            Color(ThemeChromaUtils.getColorAtPhase(chromaMode, phase, 1f)),
                                            RoundedCornerShape(previewCorner)
                                        ) else Modifier
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "↵",
                                    color = ThemeContrastUtils.bestForeground(Color(accentColor)),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // WCAG 2.1 AA Contrast Badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val badgeColor = if (isContrastPass) Color(0xFF2E7D32) else Color(0xFFD84315)
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(badgeColor.copy(alpha = 0.15f))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isContrastPass) Icons.Filled.Check else Icons.Filled.Warning,
                            contentDescription = null,
                            tint = badgeColor,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isContrastPass) {
                                "WCAG AA Passed (${String.format(Locale.US, "%.1f", textContrast)}:1)"
                            } else {
                                "Low Contrast (${String.format(Locale.US, "%.1f", textContrast)}:1)"
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = badgeColor
                        )
                    }
                    if (!isContrastPass) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            onClick = {
                                val whiteC = ThemeContrastUtils.contrastRatio(0xFFFFFFFF.toInt(), keyColor)
                                val blackC = ThemeContrastUtils.contrastRatio(0xFF000000.toInt(), keyColor)
                                labelColor = if (whiteC >= blackC) 0xFFFFFFFF.toInt() else 0xFF000000.toInt()
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Bolt,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = if (isEnglish) "Auto-Fix" else "সমাধান",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // ── Color Target Selector (All 12 Tokens) ─────────────────────
                Text(
                    text = if (isEnglish) "Color Token (12 editable)" else "রঙ নির্বাচন (১২টি টোকেন)",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(6.dp))

                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ColorTarget.values().forEach { target ->
                        val isSelected = activeColorTarget == target
                        val swatchColor = Color(
                            when (target) {
                                ColorTarget.BACKGROUND -> bgColor
                                ColorTarget.KEY -> keyColor
                                ColorTarget.SHIFT -> shiftColor
                                ColorTarget.SPACE -> spaceColor
                                ColorTarget.SPECIAL -> specialColor
                                ColorTarget.BORDER -> borderColor
                                ColorTarget.TEXT -> labelColor
                                ColorTarget.DIM_TEXT -> labelDimColor
                                ColorTarget.ACCENT -> accentColor
                                ColorTarget.RIPPLE -> rippleColor
                                ColorTarget.GLIDE -> glideStrokeColor
                                ColorTarget.GLOW -> glideGlowColor
                            }
                        )
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                                .border(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                    shape = CircleShape
                                )
                                .clickable { activeColorTarget = target }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(11.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .border(0.8.dp, Color.Gray.copy(alpha = 0.5f), CircleShape)
                            )
                            Text(
                                text = if (isEnglish) target.labelEn else target.labelBn,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // ── Hex Input + RGB Sliders ───────────────────────────────────
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(activeColorInt))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                    )
                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = { raw ->
                            hexInput = raw
                            val parsed = ThemeSchema.parseColorHex(raw)
                            if (parsed != null) {
                                hexError = false
                                applyColorToActiveTarget(parsed)
                            } else {
                                hexError = raw.isNotBlank()
                            }
                        },
                        label = { Text(if (isEnglish) "Hex (#AARRGGBB or #RRGGBB)" else "হেক্স কোড") },
                        isError = hexError,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                val alphaChannel = (activeColorInt ushr 24) and 0xFF
                val redChannel = (activeColorInt ushr 16) and 0xFF
                val greenChannel = (activeColorInt ushr 8) and 0xFF
                val blueChannel = activeColorInt and 0xFF

                ColorChannelSlider("R", redChannel, Color(0xFFEF4444)) { newR ->
                    applyColorToActiveTarget((alphaChannel shl 24) or (newR shl 16) or (greenChannel shl 8) or blueChannel)
                }
                ColorChannelSlider("G", greenChannel, Color(0xFF22C55E)) { newG ->
                    applyColorToActiveTarget((alphaChannel shl 24) or (redChannel shl 16) or (newG shl 8) or blueChannel)
                }
                ColorChannelSlider("B", blueChannel, Color(0xFF3B82F6)) { newB ->
                    applyColorToActiveTarget((alphaChannel shl 24) or (redChannel shl 16) or (greenChannel shl 8) or newB)
                }
                ColorChannelSlider("A", alphaChannel, MaterialTheme.colorScheme.onSurfaceVariant) { newA ->
                    applyColorToActiveTarget((newA shl 24) or (redChannel shl 16) or (greenChannel shl 8) or blueChannel)
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Quick Swatches
                val swatches = listOf(
                    0xFF0A111E.toInt(), 0xFF12151A.toInt(), 0xFF000000.toInt(), 0xFF1C2128.toInt(),
                    0xFF0A1410.toInt(), 0xFF0F172A.toInt(), 0xFF2C3440.toInt(), 0xFF1E293B.toInt(),
                    0xFF00E5B8.toInt(), 0xFF00E676.toInt(), 0xFF38BDF8.toInt(), 0xFF2563EB.toInt(),
                    0xFFF48FB1.toInt(), 0xFFFF9100.toInt(), 0xFFCFBCFF.toInt(), 0xFFFFD700.toInt(),
                    0xFFFFFFFF.toInt(), 0xFFECEFF4.toInt(), 0xFFFAF6F2.toInt(), 0xFF8C97A8.toInt(),
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    swatches.chunked(5).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            row.forEach { colorInt ->
                                val isChosen = activeColorInt == colorInt
                                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(Color(colorInt))
                                            .border(
                                                width = if (isChosen) 2.2.dp else 1.dp,
                                                color = if (isChosen) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.4f),
                                                shape = CircleShape
                                            )
                                            .clickable { applyColorToActiveTarget(colorInt) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isChosen) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = ThemeContrastUtils.bestForeground(Color(colorInt)),
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // ── Key Shape & Border Tuning ─────────────────────────────────
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = if (isEnglish) "Key Shape & Border" else "কী শেপ ও বর্ডার",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        LabeledFloatSlider(
                            label = if (isEnglish) "Corner Roundness" else "কোণার গোলাকারতা",
                            valueText = "${String.format(Locale.US, "%.2f", cornerRadiusScale)}x",
                            value = cornerRadiusScale,
                            range = 0.4f..1.8f,
                            onChange = { cornerRadiusScale = it }
                        )
                        LabeledFloatSlider(
                            label = if (isEnglish) "Border Width" else "বর্ডার পুরুত্ব",
                            valueText = "${String.format(Locale.US, "%.1f", borderWidthDp)} dp",
                            value = borderWidthDp,
                            range = 0f..3.0f,
                            onChange = { borderWidthDp = it }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // ── Dynamic RGB / Reactive Ripple Settings ────────────────────
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Animation,
                                    contentDescription = null,
                                    tint = if (isRgbChroma) Color(ThemeChromaUtils.getColorAtPhase(chromaMode, phase, 0.5f))
                                    else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = if (isEnglish) "Dynamic / Reactive Lighting" else "ডাইনামিক / রিঅ্যাক্টিভ লাইটিং",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (isEnglish) "RGB wave or calm reactive tap ripple" else "আরজিবি ওয়েভ অথবা ট্যাপ রিপল",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            LekhaniSwitch(
                                checked = isRgbChroma,
                                onCheckedChange = { isRgbChroma = it }
                            )
                        }

                        if (isRgbChroma) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ChromaMode.values().filter { it != ChromaMode.NONE }.forEach { mode ->
                                    val isSelected = chromaMode == mode
                                    val modePreviewColor = Color(ThemeChromaUtils.getColorAtPhase(mode, phase, 0.5f))
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable { chromaMode = mode }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(9.dp)
                                                    .clip(CircleShape)
                                                    .background(modePreviewColor)
                                            )
                                            Text(
                                                text = if (isEnglish) mode.titleEnglish else mode.titleBengali,
                                                fontSize = 11.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                                else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            if (chromaMode == ChromaMode.REACTIVE_RIPPLE) {
                                Spacer(modifier = Modifier.height(8.dp))
                                LabeledFloatSlider(
                                    label = if (isEnglish) "Ripple Radius" else "রিপল ব্যাসার্ধ",
                                    valueText = "${String.format(Locale.US, "%.2f", rippleRadiusScale)}x",
                                    value = rippleRadiusScale,
                                    range = 0.5f..1.8f,
                                    onChange = { rippleRadiusScale = it }
                                )
                                LabeledFloatSlider(
                                    label = if (isEnglish) "Ripple Duration" else "রিপল সময়",
                                    valueText = "${rippleDurationMs}ms",
                                    value = rippleDurationMs.toFloat(),
                                    range = 180f..1000f,
                                    onChange = { rippleDurationMs = it.toInt() }
                                )
                                LabeledFloatSlider(
                                    label = if (isEnglish) "Color Shift (0° = Accent)" else "রঙ পরিবর্তন (০° = একক)",
                                    valueText = "${rippleHueStep.toInt()}°",
                                    value = rippleHueStep,
                                    range = 0f..120f,
                                    onChange = { rippleHueStep = it }
                                )
                            } else {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    ChromaStyle.values().forEach { style ->
                                        val isSelected = chromaStyle == style
                                        Surface(
                                            shape = CircleShape,
                                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .clickable { chromaStyle = style }
                                        ) {
                                            Text(
                                                text = if (isEnglish) style.titleEnglish else style.titleBengali,
                                                fontSize = 11.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Surface Material Selector
                Text(
                    text = if (isEnglish) "Surface Material" else "সারফেস ম্যাটেরিয়াল",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    KeySurfaceStyle.values().forEach { sStyle ->
                        val isSelected = surfaceStyle == sStyle
                        Surface(
                            shape = CircleShape,
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { surfaceStyle = sStyle }
                        ) {
                            Text(
                                text = if (isEnglish) sStyle.titleEnglish else sStyle.titleBengali,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)
                ) {
                    OutlinedButton(onClick = onDismiss, shape = CircleShape) {
                        Text(if (isEnglish) "Cancel" else "বাতিল")
                    }
                    Button(
                        onClick = {
                            val isDark = ThemeContrastUtils.isDarkColor(bgColor)
                            val safeEn = nameEnglish.trim().ifBlank { nameBengali.trim().ifBlank { "Custom Theme" } }
                            val safeBn = nameBengali.trim().ifBlank { safeEn }
                            val finalTheme = initialTheme.copy(
                                id = if (initialTheme.isCustom) initialTheme.id else "custom_${System.currentTimeMillis()}",
                                nameEnglish = safeEn,
                                nameBengali = safeBn,
                                author = author.trim(),
                                description = description.trim(),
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
                                isRgbChroma = isRgbChroma,
                                chromaMode = if (isRgbChroma) chromaMode else ChromaMode.NONE,
                                chromaStyle = if (isRgbChroma) chromaStyle else ChromaStyle.FULL_BORDER,
                                surfaceStyle = surfaceStyle,
                                category = ThemeCategory.CUSTOM,
                                cornerRadiusScale = cornerRadiusScale,
                                borderWidthDp = borderWidthDp,
                                rippleRadiusScale = rippleRadiusScale,
                                rippleDurationMs = rippleDurationMs,
                                rippleHueStep = rippleHueStep,
                            )
                            onSave(finalTheme)
                        },
                        shape = CircleShape
                    ) {
                        Text(if (isEnglish) "Save Theme" else "থিম সংরক্ষণ করুন")
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorChannelSlider(
    channelLabel: String,
    value: Int,
    accent: Color,
    onValueChange: (Int) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = channelLabel,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace),
            color = accent,
            modifier = Modifier.width(14.dp)
        )
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.toInt().coerceIn(0, 255)) },
            valueRange = 0f..255f,
            modifier = Modifier
                .weight(1f)
                .height(26.dp)
        )
        Text(
            text = value.toString().padStart(3, ' '),
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(26.dp)
        )
    }
}

@Composable
private fun LabeledFloatSlider(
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
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace),
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
        )
    }
}

private enum class ColorTarget(val labelEn: String, val labelBn: String) {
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
