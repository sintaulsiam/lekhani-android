package com.lekhani.android.ui.theme

import com.lekhani.android.ui.components.LekhaniSwitch

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Switch
import com.lekhani.android.theme.ChromaMode
import com.lekhani.android.theme.ChromaStyle
import com.lekhani.android.theme.KeySurfaceStyle
import com.lekhani.android.theme.ThemeCategory
import com.lekhani.android.theme.ThemeChromaUtils
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.lekhani.android.theme.KeyboardTheme

/**
 * ThemeEditorDialog
 * Interactive Material 3 theme customizer with real-time mini-keyboard canvas preview,
 * color swatches, WCAG 2.1 AA luminance contrast checker, and direct local persistence.
 */
@Composable
fun ThemeEditorDialog(
    initialTheme: KeyboardTheme,
    isEnglish: Boolean = false,
    onSave: (KeyboardTheme) -> Unit,
    onDismiss: () -> Unit,
) {
    var themeName by remember { mutableStateOf(if (isEnglish) initialTheme.nameEnglish else initialTheme.nameBengali) }
    var bgColor by remember { mutableIntStateOf(initialTheme.backgroundColor) }
    var keyColor by remember { mutableIntStateOf(initialTheme.keyNormalColor) }
    var labelColor by remember { mutableIntStateOf(initialTheme.labelColor) }
    var accentColor by remember { mutableIntStateOf(initialTheme.accentColor) }
    var spaceColor by remember { mutableIntStateOf(initialTheme.keySpaceColor) }
    var activeColorTarget by remember { mutableStateOf(ColorTarget.BACKGROUND) }
    var isRgbChroma by remember { mutableStateOf(initialTheme.isRgbChroma) }
    var chromaMode by remember { mutableStateOf(if (initialTheme.chromaMode != ChromaMode.NONE) initialTheme.chromaMode else ChromaMode.RAINBOW_FLOW) }
    var chromaStyle by remember { mutableStateOf(initialTheme.chromaStyle) }
    var surfaceStyle by remember { mutableStateOf(initialTheme.surfaceStyle) }

    // Dynamic Chroma continuous phase animation for preview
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

    // WCAG 2.1 Luminance Contrast Ratio
    val textContrast = remember(labelColor, keyColor) {
        contrastRatio(labelColor, keyColor)
    }
    val isContrastPass = textContrast >= 4.5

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

                Spacer(modifier = Modifier.height(14.dp))

                // Theme Name Input
                OutlinedTextField(
                    value = themeName,
                    onValueChange = { themeName = it },
                    label = { Text(if (isEnglish) "Theme Name" else "থিমের নাম") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(14.dp))

                // ── Live Mini-Keyboard Canvas Preview ─────────────────────────
                Text(
                    text = if (isEnglish) "Live Interactive Preview" else "লাইভ কীবোর্ড প্রিভিউ",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(6.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(bgColor)),
                    border = if (isRgbChroma) {
                        androidx.compose.foundation.BorderStroke(1.5.dp, Color(ThemeChromaUtils.getColorAtPhase(chromaMode, phase, 0.5f)))
                    } else {
                        androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Preview Row 1
                        val shouldDrawPreviewBorder = if (isRgbChroma) chromaStyle != ChromaStyle.CLEAN_MINIMAL else false
                        val previewBorderWidth = if (chromaStyle == ChromaStyle.AMBIENT_BREATHE) 0.8.dp else 1.4.dp

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val r1 = listOf("আ", "ো", "ী", "প", "ব", "ম", "দ", "ল")
                            r1.forEachIndexed { colIdx, char ->
                                val xRatio = colIdx.toFloat() / (r1.size - 1).toFloat()
                                val borderModifier = if (shouldDrawPreviewBorder) {
                                    Modifier.border(
                                        previewBorderWidth,
                                        Color(ThemeChromaUtils.getColorAtPhase(chromaMode, phase, xRatio)),
                                        RoundedCornerShape(6.dp)
                                    )
                                } else Modifier
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(28.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(keyColor))
                                        .then(borderModifier),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(char, color = Color(labelColor), fontSize = 12.sp)
                                }
                            }
                        }

                        // Preview Row 2
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val r2 = listOf("অ", "া", "ি", "র", "ত", "ন", "স", "ক")
                            r2.forEachIndexed { colIdx, char ->
                                val xRatio = colIdx.toFloat() / (r2.size - 1).toFloat()
                                val borderModifier = if (shouldDrawPreviewBorder) {
                                    Modifier.border(
                                        previewBorderWidth,
                                        Color(ThemeChromaUtils.getColorAtPhase(chromaMode, phase, xRatio)),
                                        RoundedCornerShape(6.dp)
                                    )
                                } else Modifier
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(28.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(keyColor))
                                        .then(borderModifier),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(char, color = Color(labelColor), fontSize = 12.sp)
                                }
                            }
                        }

                        // Preview Row 3 (Spacebar row)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val shiftBorderModifier = if (isRgbChroma) {
                                Modifier.border(1.4.dp, Color(ThemeChromaUtils.getColorAtPhase(chromaMode, phase, 0f)), RoundedCornerShape(6.dp))
                            } else Modifier
                            val spaceBorderModifier = if (isRgbChroma) {
                                Modifier.border(1.4.dp, Color(ThemeChromaUtils.getColorAtPhase(chromaMode, phase, 0.5f)), RoundedCornerShape(6.dp))
                            } else Modifier
                            val hasantaBorderModifier = if (isRgbChroma) {
                                Modifier.border(1.4.dp, Color(ThemeChromaUtils.getColorAtPhase(chromaMode, phase, 0.75f)), RoundedCornerShape(6.dp))
                            } else Modifier
                            val enterBorderModifier = if (isRgbChroma) {
                                Modifier.border(1.4.dp, Color(ThemeChromaUtils.getColorAtPhase(chromaMode, phase, 1.0f)), RoundedCornerShape(6.dp))
                            } else Modifier

                            Box(
                                modifier = Modifier
                                    .weight(1.3f)
                                    .height(28.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(keyColor))
                                    .then(shiftBorderModifier),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("?123", color = Color(labelColor), fontSize = 10.sp)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(3.5f)
                                    .height(28.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(spaceColor))
                                    .then(spaceBorderModifier),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(if (isEnglish) "Space" else "স্পেস", color = Color(labelColor), fontSize = 10.sp)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(28.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(accentColor).copy(alpha = 0.35f))
                                    .then(hasantaBorderModifier),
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
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(accentColor))
                                    .then(enterBorderModifier),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "↵",
                                    color = if (Color(accentColor).luminance() > 0.5f) Color(0xFF111111) else Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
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
                            text = if (isContrastPass) "WCAG AA Passed (${String.format("%.1f", textContrast)}:1)"
                                   else "Low Contrast (${String.format("%.1f", textContrast)}:1)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = badgeColor
                        )
                    }
                    if (!isContrastPass) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            onClick = {
                                val whiteContrast = contrastRatio(0xFFFFFFFF.toInt(), keyColor)
                                val blackContrast = contrastRatio(0xFF000000.toInt(), keyColor)
                                labelColor = if (whiteContrast >= blackContrast) 0xFFFFFFFF.toInt() else 0xFF000000.toInt()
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
                    } else {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isEnglish) "Clear text legibility" else "স্পষ্ট পাঠযোগ্যতা",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // ── Dynamic RGB Chroma Settings ───────────────────────────────
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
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
                                    tint = if (isRgbChroma) Color(ThemeChromaUtils.getColorAtPhase(chromaMode, phase, 0.5f)) else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = if (isEnglish) "120 FPS Dynamic RGB Chroma" else "১২০ এফপিএস আরজিবি ডাইনামিক ক্রোমা",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (isEnglish) "Live dynamic chromatic lighting wave" else "কীবোর্ডে লাইভ কালার-শিফটিং অ্যানিমেশন",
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
                            Text(
                                text = if (isEnglish) "Chroma Animation Mode" else "ক্রোমা অ্যানিমেশন প্যাটার্ন",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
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
                                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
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
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(modePreviewColor)
                                            )
                                            Text(
                                                text = if (isEnglish) mode.titleEnglish else mode.titleBengali,
                                                fontSize = 12.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = if (isEnglish) "Chroma Visual Style" else "ভিজ্যুয়াল ডিজাইন স্টাইল",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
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
                                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable { chromaStyle = style }
                                    ) {
                                        Text(
                                            text = if (isEnglish) style.titleEnglish else style.titleBengali,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                        )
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
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { surfaceStyle = sStyle }
                        ) {
                            Text(
                                text = if (isEnglish) sStyle.titleEnglish else sStyle.titleBengali,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Color Target Selector Tabs
                Text(
                    text = if (isEnglish) "Customize Color Property" else "রং পরিবর্তন করুন",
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
                        val title = when (target) {
                            ColorTarget.BACKGROUND -> if (isEnglish) "Background" else "ব্যাকগ্রাউন্ড"
                            ColorTarget.KEY -> if (isEnglish) "Buttons" else "কী-বাটন"
                            ColorTarget.TEXT -> if (isEnglish) "Text Label" else "অক্ষরের রঙ"
                            ColorTarget.ACCENT -> if (isEnglish) "Accent" else "অ্যাকসেন্ট"
                            ColorTarget.SPACE -> if (isEnglish) "Spacebar" else "স্পেসবার"
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh)
                                .border(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                    shape = CircleShape
                                )
                                .clickable { activeColorTarget = target }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = title,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Palette Swatches for Active Target
                val swatches = listOf(
                    0xFF0A111E.toInt(), 0xFF121212.toInt(), 0xFF000000.toInt(), 0xFF181419.toInt(),
                    0xFF0A1410.toInt(), 0xFF0F172A.toInt(), 0xFF17130E.toInt(), 0xFF1E293B.toInt(),
                    0xFF241E26.toInt(), 0xFF12241C.toInt(), 0xFF2D241E.toInt(), 0xFF00E5B8.toInt(),
                    0xFF00E676.toInt(), 0xFF64B5F6.toInt(), 0xFF38BDF8.toInt(), 0xFFF48FB1.toInt(),
                    0xFFFF9100.toInt(), 0xFFCFBCFF.toInt(), 0xFFFFD700.toInt(), 0xFFFFFFFF.toInt(),
                    0xFFF7F9FA.toInt(), 0xFFF3ECE4.toInt(), 0xFFFAF6F2.toInt(), 0xFF94A3B8.toInt()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isEnglish) "Select Color Swatch" else "কালার সোয়াচ নির্বাচন করুন",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))

                // Swatch Grid (6 columns for crisp circular proportions on all screen widths)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    swatches.chunked(6).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            row.forEach { colorInt ->
                                val isChosen = when (activeColorTarget) {
                                    ColorTarget.BACKGROUND -> bgColor == colorInt
                                    ColorTarget.KEY -> keyColor == colorInt
                                    ColorTarget.TEXT -> labelColor == colorInt
                                    ColorTarget.ACCENT -> accentColor == colorInt
                                    ColorTarget.SPACE -> spaceColor == colorInt
                                }
                                Box(
                                    modifier = Modifier.weight(1f),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(Color(colorInt))
                                            .border(
                                                width = if (isChosen) 2.5.dp else 1.dp,
                                                color = if (isChosen) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.4f),
                                                shape = CircleShape
                                            )
                                            .clickable {
                                                when (activeColorTarget) {
                                                    ColorTarget.BACKGROUND -> bgColor = colorInt
                                                    ColorTarget.KEY -> keyColor = colorInt
                                                    ColorTarget.TEXT -> labelColor = colorInt
                                                    ColorTarget.ACCENT -> accentColor = colorInt
                                                    ColorTarget.SPACE -> spaceColor = colorInt
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isChosen) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = if (calculateLuminance(colorInt) > 0.5) Color.Black else Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Action Buttons (Cancel / Save)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = CircleShape
                    ) {
                        Text(if (isEnglish) "Cancel" else "বাতিল")
                    }
                    Button(
                        onClick = {
                            val isDark = calculateLuminance(bgColor) < 0.5
                            val finalTheme = initialTheme.copy(
                                id = if (initialTheme.isCustom) initialTheme.id else "custom_${System.currentTimeMillis()}",
                                nameBengali = themeName.ifBlank { "কাস্টম থিম" },
                                nameEnglish = themeName.ifBlank { "Custom Theme" },
                                backgroundColor = bgColor,
                                keyNormalColor = keyColor,
                                keyShiftColor = keyColor,
                                keySpaceColor = spaceColor,
                                keyHasantaColor = accentColor,
                                keyBorderColor = if (isRgbChroma) 0xFF00E5FF.toInt() else if (isDark) 0x33FFFFFF else 0x22000000,
                                labelColor = labelColor,
                                labelDimColor = if (isDark) 0xFFA0AEC0.toInt() else 0xFF718096.toInt(),
                                accentColor = accentColor,
                                rippleColor = (accentColor and 0x00FFFFFF) or 0x40000000,
                                glideStrokeColor = accentColor,
                                glideGlowColor = (accentColor and 0x00FFFFFF) or 0x40000000,
                                isDark = isDark,
                                isCustom = true,
                                isRgbChroma = isRgbChroma,
                                chromaMode = if (isRgbChroma) chromaMode else ChromaMode.NONE,
                                chromaStyle = if (isRgbChroma) chromaStyle else ChromaStyle.FULL_BORDER,
                                surfaceStyle = surfaceStyle,
                                category = if (isRgbChroma) ThemeCategory.RGB_CHROMA else ThemeCategory.CUSTOM,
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

private enum class ColorTarget {
    BACKGROUND,
    KEY,
    TEXT,
    ACCENT,
    SPACE,
}

private fun calculateLuminance(color: Int): Double {
    val r = ((color shr 16) and 0xFF) / 255.0
    val g = ((color shr 8) and 0xFF) / 255.0
    val b = (color and 0xFF) / 255.0
    val rL = if (r <= 0.03928) r / 12.92 else Math.pow((r + 0.055) / 1.055, 2.4)
    val gL = if (g <= 0.03928) g / 12.92 else Math.pow((g + 0.055) / 1.055, 2.4)
    val bL = if (b <= 0.03928) b / 12.92 else Math.pow((b + 0.055) / 1.055, 2.4)
    return 0.2126 * rL + 0.7152 * gL + 0.0722 * bL
}

private fun contrastRatio(c1: Int, c2: Int): Double {
    val l1 = calculateLuminance(c1)
    val l2 = calculateLuminance(c2)
    val lighter = maxOf(l1, l2)
    val darker = minOf(l1, l2)
    return (lighter + 0.05) / (darker + 0.05)
}
