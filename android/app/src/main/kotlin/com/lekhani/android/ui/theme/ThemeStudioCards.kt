package com.lekhani.android.ui.theme

import android.graphics.BitmapFactory
import android.net.Uri
import android.view.HapticFeedbackConstants
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Forest
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lekhani.android.data.settings.KeyboardPreferences
import com.lekhani.android.theme.ChromaMode
import com.lekhani.android.theme.ChromaStyle
import com.lekhani.android.theme.CustomThemeManager
import com.lekhani.android.theme.KeySurfaceStyle
import com.lekhani.android.theme.KeyboardTheme
import com.lekhani.android.theme.ThemeCategory
import com.lekhani.android.theme.ThemeChromaUtils
import com.lekhani.android.theme.ThemeRegistry


@Composable
internal fun ThemeBackdropPreviewLayer(
    theme: KeyboardTheme,
    cornerRadius: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
) {
    when (theme.surfaceStyle) {
        KeySurfaceStyle.DRAGON_SCALE -> {
            val resId = when {
                theme.id == ThemeRegistry.ID_BLACK_DRAGON -> com.lekhani.android.R.drawable.bg_black_dragon
                theme.isDark -> com.lekhani.android.R.drawable.bg_fire_dragon
                else -> com.lekhani.android.R.drawable.bg_pearl_dragon
            }
            Image(
                painter = androidx.compose.ui.res.painterResource(id = resId),
                contentDescription = null,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = modifier.clip(RoundedCornerShape(cornerRadius))
            )
        }
        KeySurfaceStyle.SYNTHWAVE_GRID -> {
            androidx.compose.foundation.Canvas(modifier = modifier.clip(RoundedCornerShape(cornerRadius))) {
                val gridColor = Color(0x55FF2A85)
                val sw = 1.dp.toPx()
                drawLine(gridColor, androidx.compose.ui.geometry.Offset(0f, size.height * 0.28f), androidx.compose.ui.geometry.Offset(size.width, size.height * 0.28f), sw)
                drawLine(gridColor, androidx.compose.ui.geometry.Offset(0f, size.height * 0.54f), androidx.compose.ui.geometry.Offset(size.width, size.height * 0.54f), sw)
                drawLine(gridColor, androidx.compose.ui.geometry.Offset(0f, size.height * 0.80f), androidx.compose.ui.geometry.Offset(size.width, size.height * 0.80f), sw)
                val vx = size.width * 0.5f
                drawLine(gridColor, androidx.compose.ui.geometry.Offset(vx, 0f), androidx.compose.ui.geometry.Offset(vx, size.height), sw)
                drawLine(gridColor, androidx.compose.ui.geometry.Offset(vx, 0f), androidx.compose.ui.geometry.Offset(size.width * 0.18f, size.height), sw)
                drawLine(gridColor, androidx.compose.ui.geometry.Offset(vx, 0f), androidx.compose.ui.geometry.Offset(size.width * 0.82f, size.height), sw)
            }
        }
        KeySurfaceStyle.ORIGAMI -> {
            androidx.compose.foundation.Canvas(modifier = modifier.clip(RoundedCornerShape(cornerRadius))) {
                val path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(size.width * 0.62f, 0f)
                    lineTo(size.width, 0f)
                    lineTo(size.width, size.height)
                    lineTo(size.width * 0.30f, size.height)
                    close()
                }
                drawPath(path, Color(0x0E000000))
            }
        }
        KeySurfaceStyle.FROSTED_GLASS -> {
            Box(
                modifier = modifier
                    .clip(RoundedCornerShape(cornerRadius))
                    .background(
                        androidx.compose.ui.graphics.Brush.linearGradient(
                            listOf(Color(0x28FFFFFF), Color(0x08FFFFFF), Color(0x1CFFFFFF))
                        )
                    )
            )
        }
        KeySurfaceStyle.BRUSHED_METAL -> {
            Box(
                modifier = modifier
                    .clip(RoundedCornerShape(cornerRadius))
                    .background(
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            listOf(Color(0x16FFFFFF), Color.Transparent, Color(0x14000000))
                        )
                    )
            )
        }
        else -> Unit
    }
}

internal fun previewKeyCorner(surfaceStyle: KeySurfaceStyle, baseDp: androidx.compose.ui.unit.Dp): androidx.compose.ui.unit.Dp =
    when (surfaceStyle) {
        KeySurfaceStyle.RETRO_PIXEL, KeySurfaceStyle.BRUTALIST -> 1.dp
        KeySurfaceStyle.ART_DECO, KeySurfaceStyle.ORIGAMI -> 2.dp
        KeySurfaceStyle.CLAYMORPHIC, KeySurfaceStyle.TYPEWRITER, KeySurfaceStyle.DOT_MATRIX -> (baseDp * 2.2f)
        else -> baseDp
    }

internal fun previewKeyBrush(theme: KeyboardTheme, baseColor: Color): androidx.compose.ui.graphics.Brush =
    when (theme.surfaceStyle) {
        KeySurfaceStyle.LIQUID_CHROME -> androidx.compose.ui.graphics.Brush.verticalGradient(
            listOf(Color(0xFF4A5568), baseColor, Color(0xFF10141B), Color(0xFF2D3748))
        )
        else -> androidx.compose.ui.graphics.SolidColor(baseColor)
    }

internal fun previewKeyBorder(theme: KeyboardTheme, isSpace: Boolean, isAction: Boolean): BorderStroke? =
    when (theme.surfaceStyle) {
        KeySurfaceStyle.DRAGON_SCALE -> if (isSpace) BorderStroke(0.6.dp, Color(theme.accentColor).copy(alpha = 0.45f)) else null
        KeySurfaceStyle.BRUTALIST -> BorderStroke(1.dp, Color(0xFF000000))
        KeySurfaceStyle.SYNTHWAVE_GRID -> BorderStroke(
            0.7.dp,
            when {
                isSpace -> Color(0xFF00F0FF)
                isAction -> Color(0xFFFF2A85)
                else -> Color(theme.keyBorderColor).copy(alpha = 0.75f)
            }
        )
        KeySurfaceStyle.ART_DECO -> BorderStroke(0.6.dp, Color(theme.accentColor).copy(alpha = 0.65f))
        else -> BorderStroke(0.5.dp, Color(theme.keyBorderColor).copy(alpha = 0.35f))
    }

@Composable
private fun ensureCardContrast(foreground: Color, backgroundArgb: Int): Color {
    val opaqueBg = backgroundArgb or 0xFF000000.toInt()
    val opaqueFg = foreground.toArgb() or 0xFF000000.toInt()
    return if (androidx.core.graphics.ColorUtils.calculateContrast(opaqueFg, opaqueBg) >= 4.2) {
        foreground
    } else if (androidx.core.graphics.ColorUtils.calculateLuminance(opaqueBg) < 0.35) {
        Color(0xFFF8FAFC)
    } else {
        Color(0xFF0F172A)
    }
}

@Composable
internal fun ThemeGridThumbnailCard(
    theme: KeyboardTheme,
    isSelected: Boolean,
    isPreviewing: Boolean = false,
    isEnglish: Boolean = false,
    onSelect: () -> Unit,
    onApply: (() -> Unit)? = null,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
) {
    val liveChromaColor = if (theme.isRgbChroma) {
        val infiniteTransition = rememberInfiniteTransition(label = "CardChroma_${theme.id}")
        val phase by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "CardHue_${theme.id}"
        )
        remember(phase, theme.chromaMode) {
            computeChromaComposeColor(theme.chromaMode, phase, 0.5f)
        }
    } else {
        Color(theme.accentColor)
    }

    val cardAccentColor = if (theme.isRgbChroma) liveChromaColor else Color(theme.accentColor)
    val cardBorderColor = when {
        isPreviewing -> MaterialTheme.colorScheme.primary
        isSelected -> cardAccentColor
        theme.isRgbChroma -> liveChromaColor.copy(alpha = 0.5f)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    }
    val cardBorderWidth = when {
        isPreviewing -> 2.5.dp
        isSelected -> 2.dp
        theme.isRgbChroma -> 1.5.dp
        else -> 1.dp
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .border(cardBorderWidth, cardBorderColor, RoundedCornerShape(12.dp))
            .clickable(onClick = onSelect),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(theme.backgroundColor))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(6.dp)
        ) {
            val keyShape = RoundedCornerShape(previewKeyCorner(theme.surfaceStyle, 2.5.dp))
            val keyBorder = previewKeyBorder(theme, isSpace = false, isAction = false)
            val spaceBorder = previewKeyBorder(theme, isSpace = true, isAction = false)
            val actionBorder = previewKeyBorder(theme, isSpace = false, isAction = true)

            // Miniature Keyboard Mockup Area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(theme.backgroundColor))
            ) {
                ThemeBackdropPreviewLayer(
                    theme = theme,
                    cornerRadius = 8.dp,
                    modifier = Modifier.matchParentSize()
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 4.dp, vertical = 3.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Mini Candidate Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(32.dp)
                                .height(5.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(cardAccentColor)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Box(
                            modifier = Modifier
                                .width(18.dp)
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color(theme.labelDimColor).copy(alpha = 0.35f))
                        )
                    }

                    // Mini Key Row 1 (7 keys)
                    val row1Glyphs = listOf("অ", "আ", "প", "ব", "ম", "দ", "ন")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        row1Glyphs.forEach { glyph ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(12.dp)
                                    .clip(keyShape)
                                    .background(previewKeyBrush(theme, Color(theme.keyNormalColor)))
                                    .then(if (keyBorder != null) Modifier.border(keyBorder, keyShape) else Modifier),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = glyph,
                                    fontSize = 6.5.sp,
                                    color = Color(theme.labelColor).copy(alpha = 0.78f),
                                    lineHeight = 7.sp,
                                )
                            }
                        }
                    }

                    // Mini Key Row 2 (7 keys)
                    val row2Glyphs = listOf("ক", "খ", "গ", "র", "ত", "স", "হ")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        row2Glyphs.forEach { glyph ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(12.dp)
                                    .clip(keyShape)
                                    .background(previewKeyBrush(theme, Color(theme.keyNormalColor)))
                                    .then(if (keyBorder != null) Modifier.border(keyBorder, keyShape) else Modifier),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = glyph,
                                    fontSize = 6.5.sp,
                                    color = Color(theme.labelColor).copy(alpha = 0.78f),
                                    lineHeight = 7.sp,
                                )
                            }
                        }
                    }

                    // Mini Key Row 3 (Shift, Space, Enter)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(14.dp)
                                .height(12.dp)
                                .clip(keyShape)
                                .background(previewKeyBrush(theme, Color(theme.keyShiftColor)))
                                .then(if (actionBorder != null) Modifier.border(actionBorder, keyShape) else Modifier)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(12.dp)
                                .clip(keyShape)
                                .background(previewKeyBrush(theme, Color(theme.keySpaceColor)))
                                .then(if (spaceBorder != null) Modifier.border(spaceBorder, keyShape) else Modifier),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "বাংলা",
                                fontSize = 6.sp,
                                color = Color(theme.labelColor).copy(alpha = 0.55f),
                                lineHeight = 7.sp,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(16.dp)
                                .height(12.dp)
                                .clip(keyShape)
                                .background(
                                    if (theme.surfaceStyle == KeySurfaceStyle.DRAGON_SCALE)
                                        previewKeyBrush(theme, Color(theme.keyShiftColor))
                                    else
                                        androidx.compose.ui.graphics.SolidColor(cardAccentColor)
                                )
                                .then(if (actionBorder != null) Modifier.border(actionBorder, keyShape) else Modifier)
                        )
                    }
                }

                // Selected Checkmark Badge
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(2.dp)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(cardAccentColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = if (theme.isDark) Color.Black else Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Card Footer: Title & Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isEnglish) theme.nameEnglish else theme.nameBengali,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = ensureCardContrast(Color(theme.labelColor), theme.backgroundColor),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (theme.isRgbChroma) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(liveChromaColor)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = if (isEnglish) "Chroma" else "ক্রোমা",
                                fontSize = 9.sp,
                                color = ensureCardContrast(liveChromaColor, theme.backgroundColor),
                                fontWeight = FontWeight.Medium
                            )
                        } else if (theme.surfaceStyle != KeySurfaceStyle.STANDARD) {
                            Text(
                                text = if (isEnglish) theme.surfaceStyle.titleEnglish else theme.surfaceStyle.titleBengali,
                                fontSize = 9.sp,
                                color = ensureCardContrast(Color(theme.accentColor), theme.backgroundColor),
                                fontWeight = FontWeight.Medium
                            )
                        } else {
                            Text(
                                text = if (theme.isDark) "Dark" else "Light",
                                fontSize = 9.sp,
                                color = ensureCardContrast(Color(theme.labelDimColor), theme.backgroundColor)
                            )
                        }
                    }
                }

                if (onEdit != null || onDelete != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (onEdit != null) {
                            IconButton(onClick = onEdit, modifier = Modifier.size(20.dp)) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = null,
                                    tint = Color(theme.labelDimColor),
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                        if (onDelete != null) {
                            IconButton(onClick = onDelete, modifier = Modifier.size(20.dp)) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Bottom-anchored on-demand live theme preview bar.
 * Slides up from the bottom when a theme card is tapped.
 * Shows the full interactive mini keyboard + apply / dismiss actions.
 */
@Composable
internal fun ThemePreviewBottomBar(
    theme: KeyboardTheme,
    isApplied: Boolean,
    isEnglish: Boolean = false,
    prefs: KeyboardPreferences,
    onApply: () -> Unit,
    onDismiss: () -> Unit,
) {
    var previewInEnglish by remember(isEnglish) { mutableStateOf(isEnglish) }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 12.dp,
        shadowElevation = 16.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Drag handle
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f))
            )

            // Header: theme name + close
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = if (isEnglish) theme.nameEnglish else theme.nameBengali,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isEnglish) "Live Preview" else "লাইভ প্রিভিউ",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(
                        onClick = { previewInEnglish = !previewInEnglish },
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Text(
                            text = if (previewInEnglish) "EN" else "বাংলা",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (isApplied) {
                        var previewInEnglish by remember(isEnglish) { mutableStateOf(isEnglish) }
    Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = if (isEnglish) "Applied" else "সেট",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    } else {
                        Button(
                            onClick = onApply,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (isEnglish) "Apply" else "সেট করুন",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = if (isEnglish) "Close" else "বন্ধ করুন",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Live interactive mini keyboard preview (authentic 4-row layout)
            LiveKeyboardMiniPreview(theme = theme, isEnglish = previewInEnglish, prefs = prefs)

            Spacer(modifier = Modifier.height(2.dp))
        }
    }
}


/**
 * Authentic Interactive Live Keyboard Miniature Sandbox:
 * - Faithful 4-row mobile layout (10 top, 9 home, Shift + 7 letters + Backspace, Symbols + Hasanta + Spacebar + Enter)
 * - Exact color matching: Backspace uses [keyShiftColor] with [labelColor] icon; Enter with [liveAccentColor]
 * - Honors [showKeyBorders] preference for solid themes
 * - Honors [ChromaStyle.CLEAN_MINIMAL] (borderless keys, glowing Space + Enter only)
 * - Composites custom wallpaper bitmap + opacity behind keys
 * - Authentic candidate strip with toolbar indicator + primary glowing candidate
 */
