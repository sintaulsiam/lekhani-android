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
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Forest
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.focusRequester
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
import com.lekhani.android.theme.RippleStyle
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
        KeySurfaceStyle.AURORA_BLOBS -> {
            androidx.compose.foundation.Canvas(modifier = modifier.clip(RoundedCornerShape(cornerRadius))) {
                drawCircle(
                    brush = androidx.compose.ui.graphics.Brush.radialGradient(
                        listOf(Color(0xB038BDF8), Color.Transparent),
                        center = androidx.compose.ui.geometry.Offset(size.width * 0.28f, size.height * 0.45f),
                        radius = size.maxDimension * 0.42f,
                    ),
                    radius = size.maxDimension * 0.42f,
                    center = androidx.compose.ui.geometry.Offset(size.width * 0.28f, size.height * 0.45f),
                )
                drawCircle(
                    brush = androidx.compose.ui.graphics.Brush.radialGradient(
                        listOf(Color(0xAA9333EA), Color.Transparent),
                        center = androidx.compose.ui.geometry.Offset(size.width * 0.68f, size.height * 0.52f),
                        radius = size.maxDimension * 0.40f,
                    ),
                    radius = size.maxDimension * 0.40f,
                    center = androidx.compose.ui.geometry.Offset(size.width * 0.68f, size.height * 0.52f),
                )
                drawCircle(
                    brush = androidx.compose.ui.graphics.Brush.radialGradient(
                        listOf(Color(0x9810B981), Color.Transparent),
                        center = androidx.compose.ui.geometry.Offset(size.width * 0.52f, size.height * 0.72f),
                        radius = size.maxDimension * 0.36f,
                    ),
                    radius = size.maxDimension * 0.36f,
                    center = androidx.compose.ui.geometry.Offset(size.width * 0.52f, size.height * 0.72f),
                )
            }
        }
        KeySurfaceStyle.TOPO_CONTOUR -> {
            androidx.compose.foundation.Canvas(modifier = modifier.clip(RoundedCornerShape(cornerRadius))) {
                val strokeColor = Color(0x4A2DD4BF)
                val sw = 1.dp.toPx()
                for (band in 0 until 5) {
                    val y = size.height * (0.15f + band * 0.18f)
                    val path = androidx.compose.ui.graphics.Path().apply {
                        moveTo(0f, y)
                        cubicTo(
                            size.width * 0.3f, y - size.height * 0.12f,
                            size.width * 0.7f, y + size.height * 0.12f,
                            size.width, y,
                        )
                    }
                    drawPath(path, strokeColor, style = androidx.compose.ui.graphics.drawscope.Stroke(sw))
                }
            }
        }
        KeySurfaceStyle.ALPONA_NAKSHA -> {
            androidx.compose.foundation.Canvas(modifier = modifier.clip(RoundedCornerShape(cornerRadius))) {
                val gold = Color(0x70FACC15)
                val sw = 1.dp.toPx()
                val c = androidx.compose.ui.geometry.Offset(size.width * 0.5f, size.height * 0.52f)
                val r = size.minDimension * 0.42f
                drawCircle(gold, radius = r, center = c, style = androidx.compose.ui.graphics.drawscope.Stroke(sw))
                drawCircle(gold, radius = r * 0.64f, center = c, style = androidx.compose.ui.graphics.drawscope.Stroke(sw))
                drawCircle(gold, radius = r * 0.28f, center = c, style = androidx.compose.ui.graphics.drawscope.Stroke(sw))
            }
        }
        KeySurfaceStyle.CONSTELLATION_DRIFT -> {
            androidx.compose.foundation.Canvas(modifier = modifier.clip(RoundedCornerShape(cornerRadius))) {
                val pts = listOf(
                    androidx.compose.ui.geometry.Offset(size.width * 0.20f, size.height * 0.30f),
                    androidx.compose.ui.geometry.Offset(size.width * 0.42f, size.height * 0.22f),
                    androidx.compose.ui.geometry.Offset(size.width * 0.58f, size.height * 0.54f),
                    androidx.compose.ui.geometry.Offset(size.width * 0.80f, size.height * 0.36f),
                    androidx.compose.ui.geometry.Offset(size.width * 0.34f, size.height * 0.74f),
                )
                val lineCol = Color(0x4593C5FD)
                val starCol = Color(0xCCE0F2FE)
                val sw = 0.8.dp.toPx()
                for (i in 0 until pts.size - 1) {
                    drawLine(lineCol, pts[i], pts[i + 1], sw)
                }
                drawLine(lineCol, pts[0], pts[4], sw)
                pts.forEach { p ->
                    drawCircle(starCol, radius = 2.dp.toPx(), center = p)
                }
            }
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
        KeySurfaceStyle.LIQUID_CRYSTAL -> {
            androidx.compose.foundation.Canvas(modifier = modifier.clip(RoundedCornerShape(cornerRadius))) {
                drawRect(
                    brush = androidx.compose.ui.graphics.Brush.linearGradient(
                        listOf(Color(0x3838BDF8), Color(0x10A855F7), Color(0x2822D3EE)),
                    )
                )
                drawCircle(
                    brush = androidx.compose.ui.graphics.Brush.radialGradient(
                        listOf(Color(0x45FFFFFF), Color.Transparent),
                        center = androidx.compose.ui.geometry.Offset(size.width * 0.22f, size.height * 0.18f),
                        radius = size.maxDimension * 0.45f,
                    ),
                    radius = size.maxDimension * 0.45f,
                    center = androidx.compose.ui.geometry.Offset(size.width * 0.22f, size.height * 0.18f),
                )
            }
        }
        KeySurfaceStyle.DOT_MATRIX -> {
            androidx.compose.foundation.Canvas(modifier = modifier.clip(RoundedCornerShape(cornerRadius))) {
                val step = 9.dp.toPx()
                val dotColor = Color(theme.labelDimColor).copy(alpha = 0.22f)
                val r = 1.dp.toPx()
                var y = step * 0.5f
                while (y < size.height) {
                    var x = step * 0.5f
                    while (x < size.width) {
                        drawCircle(dotColor, radius = r, center = androidx.compose.ui.geometry.Offset(x, y))
                        x += step
                    }
                    y += step
                }
            }
        }
        KeySurfaceStyle.E_INK_PAPER, KeySurfaceStyle.CRAYON_SKETCH -> {
            androidx.compose.foundation.Canvas(modifier = modifier.clip(RoundedCornerShape(cornerRadius))) {
                val grain = Color(if (theme.isDark) 0x0AFFFFFF else 0x0C000000)
                val step = 6.dp.toPx()
                var y = step * 0.5f
                while (y < size.height) {
                    drawLine(
                        grain,
                        androidx.compose.ui.geometry.Offset(0f, y),
                        androidx.compose.ui.geometry.Offset(size.width, y),
                        strokeWidth = 0.6.dp.toPx(),
                    )
                    y += step
                }
            }
        }
        KeySurfaceStyle.TYPEWRITER -> {
            Box(
                modifier = modifier
                    .clip(RoundedCornerShape(cornerRadius))
                    .background(
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            listOf(Color(0x14FFFFFF), Color(0x00000000), Color(0x1A5C4E3A))
                        )
                    )
            )
        }
        KeySurfaceStyle.ART_DECO -> {
            androidx.compose.foundation.Canvas(modifier = modifier.clip(RoundedCornerShape(cornerRadius))) {
                val gold = Color(theme.accentColor).copy(alpha = 0.35f)
                val sw = 0.8.dp.toPx()
                val inset = 4.dp.toPx()
                drawRect(
                    color = gold,
                    topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
                    size = androidx.compose.ui.geometry.Size(
                        (size.width - inset * 2f).coerceAtLeast(0f),
                        (size.height - inset * 2f).coerceAtLeast(0f),
                    ),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(sw),
                )
            }
        }
        KeySurfaceStyle.RETRO_PIXEL -> {
            androidx.compose.foundation.Canvas(modifier = modifier.clip(RoundedCornerShape(cornerRadius))) {
                val scan = Color(0x14000000)
                val step = 4.dp.toPx()
                var y = 0f
                while (y < size.height) {
                    drawLine(
                        scan,
                        androidx.compose.ui.geometry.Offset(0f, y),
                        androidx.compose.ui.geometry.Offset(size.width, y),
                        strokeWidth = 1.dp.toPx(),
                    )
                    y += step
                }
            }
        }
        else -> Unit
    }
}

internal fun previewKeyCorner(surfaceStyle: KeySurfaceStyle, baseDp: androidx.compose.ui.unit.Dp): androidx.compose.ui.unit.Dp =
    when (surfaceStyle) {
        KeySurfaceStyle.RETRO_PIXEL, KeySurfaceStyle.BRUTALIST -> 1.dp
        KeySurfaceStyle.ART_DECO, KeySurfaceStyle.ORIGAMI -> 2.dp
        KeySurfaceStyle.CLAYMORPHIC, KeySurfaceStyle.TYPEWRITER, KeySurfaceStyle.DOT_MATRIX -> (baseDp * 2.2f)
        KeySurfaceStyle.NEUMORPHIC, KeySurfaceStyle.CERAMIC -> (baseDp * 1.45f)
        else -> baseDp
    }

internal fun previewKeyBrush(theme: KeyboardTheme, baseColor: Color): androidx.compose.ui.graphics.Brush {
    val isGlassOrGrad = theme.surfaceStyle == KeySurfaceStyle.FROSTED_GLASS ||
        theme.surfaceStyle == KeySurfaceStyle.LIQUID_CRYSTAL ||
        theme.hasGradient()
    val effectiveBase = if (isGlassOrGrad) {
        val scaledAlpha = (baseColor.alpha * theme.glassOpacity.coerceIn(0.4f, 1.4f)).coerceIn(0.18f, 1f)
        baseColor.copy(alpha = scaledAlpha)
    } else {
        baseColor
    }
    return when (theme.surfaceStyle) {
        KeySurfaceStyle.LIQUID_CHROME -> androidx.compose.ui.graphics.Brush.verticalGradient(
            listOf(Color(0xFF4A5568), effectiveBase, Color(0xFF10141B), Color(0xFF2D3748))
        )
        KeySurfaceStyle.LIQUID_CRYSTAL -> androidx.compose.ui.graphics.Brush.verticalGradient(
            listOf(effectiveBase.copy(alpha = (effectiveBase.alpha * 0.96f).coerceIn(0.18f, 1f)), effectiveBase.copy(alpha = (effectiveBase.alpha * 0.72f).coerceIn(0.14f, 1f)))
        )
        KeySurfaceStyle.CLAYMORPHIC -> androidx.compose.ui.graphics.Brush.verticalGradient(
            listOf(
                androidx.compose.ui.graphics.lerp(effectiveBase, Color.White, 0.14f),
                effectiveBase,
                androidx.compose.ui.graphics.lerp(effectiveBase, Color.Black, 0.10f),
            )
        )
        KeySurfaceStyle.MECHANICAL_KEYCAP -> androidx.compose.ui.graphics.Brush.verticalGradient(
            listOf(
                androidx.compose.ui.graphics.lerp(effectiveBase, Color.White, 0.10f),
                effectiveBase,
                androidx.compose.ui.graphics.lerp(effectiveBase, Color.Black, 0.18f),
            )
        )
        KeySurfaceStyle.CERAMIC -> androidx.compose.ui.graphics.Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.98f),
                effectiveBase,
                androidx.compose.ui.graphics.lerp(effectiveBase, Color.Black, 0.08f),
            )
        )
        KeySurfaceStyle.NEUMORPHIC -> androidx.compose.ui.graphics.Brush.linearGradient(
            listOf(
                androidx.compose.ui.graphics.lerp(effectiveBase, Color.White, if (theme.isDark) 0.08f else 0.35f),
                effectiveBase,
                androidx.compose.ui.graphics.lerp(effectiveBase, Color.Black, if (theme.isDark) 0.28f else 0.09f),
            )
        )
        KeySurfaceStyle.ACRYLIC_BLOCK -> androidx.compose.ui.graphics.Brush.verticalGradient(
            listOf(
                androidx.compose.ui.graphics.lerp(effectiveBase, Color.White, 0.16f),
                effectiveBase,
                androidx.compose.ui.graphics.lerp(effectiveBase, Color.Black, 0.35f),
            )
        )
        KeySurfaceStyle.ANODIZED_CNC -> androidx.compose.ui.graphics.Brush.verticalGradient(
            listOf(
                androidx.compose.ui.graphics.lerp(effectiveBase, Color.White, if (theme.isDark) 0.08f else 0.22f),
                effectiveBase,
                androidx.compose.ui.graphics.lerp(effectiveBase, Color.Black, if (theme.isDark) 0.16f else 0.08f),
            )
        )
        else -> androidx.compose.ui.graphics.SolidColor(effectiveBase)
    }
}

internal fun previewKeyBorder(theme: KeyboardTheme, isSpace: Boolean, isAction: Boolean): BorderStroke? =
    when (theme.surfaceStyle) {
        KeySurfaceStyle.DRAGON_SCALE -> if (isSpace) BorderStroke(0.6.dp, Color(theme.accentColor).copy(alpha = 0.45f)) else null
        KeySurfaceStyle.BRUTALIST -> BorderStroke(1.2.dp, Color(0xFF000000))
        KeySurfaceStyle.TYPEWRITER -> BorderStroke(0.8.dp, Color(theme.accentColor).copy(alpha = 0.55f))
        KeySurfaceStyle.RETRO_PIXEL -> BorderStroke(0.8.dp, Color(theme.accentColor).copy(alpha = 0.45f))
        KeySurfaceStyle.CRAYON_SKETCH -> BorderStroke(0.9.dp, Color(theme.labelColor).copy(alpha = 0.55f))
        KeySurfaceStyle.SYNTHWAVE_GRID -> BorderStroke(
            0.7.dp,
            when {
                isSpace -> Color(0xFF00F0FF)
                isAction -> Color(0xFFFF2A85)
                else -> Color(theme.keyBorderColor).copy(alpha = 0.75f)
            }
        )
        KeySurfaceStyle.ART_DECO -> BorderStroke(0.6.dp, Color(theme.accentColor).copy(alpha = 0.65f))
        KeySurfaceStyle.NEUMORPHIC -> null
        KeySurfaceStyle.ACRYLIC_BLOCK -> BorderStroke(0.7.dp, Color(0x66CBD5E1))
        KeySurfaceStyle.ANODIZED_CNC -> BorderStroke(0.6.dp, Color(theme.keyBorderColor).copy(alpha = 0.65f))
        else -> BorderStroke(0.5.dp, Color(theme.keyBorderColor).copy(alpha = 0.35f))
    }

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ThemeGridThumbnailCard(
    theme: KeyboardTheme,
    isSelected: Boolean,
    isPreviewing: Boolean = false,
    isEnglish: Boolean = false,
    sharedChromaPhase: Float = 0f,
    activeRippleStyle: RippleStyle? = null,
    onSelect: () -> Unit,
    onApply: (() -> Unit)? = null,
    onFork: (() -> Unit)? = null,
    onShare: (() -> Unit)? = null,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
) {
    var showContextMenu by remember { mutableStateOf(false) }
    val isContinuousChroma = theme.isRgbChroma && theme.chromaMode != ChromaMode.REACTIVE_RIPPLE
    val isMonoReactive = theme.isRgbChroma && theme.chromaMode == ChromaMode.REACTIVE_RIPPLE && theme.rippleHueStep <= 0.01f
    val liveChromaColor = if (theme.isRgbChroma && !isMonoReactive) {
        remember(sharedChromaPhase, theme.chromaMode) {
            computeChromaComposeColor(theme.chromaMode, sharedChromaPhase, 0.5f)
        }
    } else {
        Color(theme.accentColor)
    }

    val cardAccentColor = if (isContinuousChroma) liveChromaColor else Color(theme.accentColor)
    val cardBorderColor = when {
        isPreviewing -> MaterialTheme.colorScheme.primary
        isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
    }
    val cardBorderWidth = when {
        isPreviewing -> 1.6.dp
        isSelected -> 1.4.dp
        else -> 0.75.dp
    }

    Box(modifier = Modifier.fillMaxWidth()) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(cardBorderWidth, cardBorderColor, RoundedCornerShape(14.dp))
            .combinedClickable(
                onClick = onSelect,
                onLongClick = { showContextMenu = true },
            ),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(7.dp)
        ) {
            val keyShape = RoundedCornerShape(previewKeyCorner(theme.surfaceStyle, 3.dp))
            val keyBorder = previewKeyBorder(theme, isSpace = false, isAction = false)
            val spaceBorder = previewKeyBorder(theme, isSpace = true, isAction = false)
            val actionBorder = previewKeyBorder(theme, isSpace = false, isAction = true)

            // Framed Miniature Keyboard Mockup Area (clean keycap silhouettes, zero 6.5sp clutter)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .then(
                        if (theme.hasGradient()) {
                            Modifier.background(
                                androidx.compose.ui.graphics.Brush.linearGradient(
                                    colors = listOf(Color(theme.bgGradStart), Color(theme.bgGradEnd)),
                                )
                            )
                        } else {
                            Modifier.background(Color(theme.backgroundColor))
                        }
                    )
            ) {
                ThemeBackdropPreviewLayer(
                    theme = theme,
                    cornerRadius = 10.dp,
                    modifier = Modifier.matchParentSize()
                )
                if (theme.isRgbChroma && theme.chromaMode == ChromaMode.REACTIVE_RIPPLE &&
                    theme.rippleStyle == com.lekhani.android.theme.RippleStyle.BEHIND_KEY_WAVE
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(62.dp)
                            .clip(CircleShape)
                            .background(
                                androidx.compose.ui.graphics.Brush.radialGradient(
                                    colors = listOf(
                                        Color(theme.accentColor).copy(alpha = 0.0f),
                                        Color(theme.accentColor).copy(alpha = 0.42f),
                                        Color(theme.accentColor).copy(alpha = 0.0f),
                                    )
                                )
                            )
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp, vertical = 5.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Mini Candidate Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(28.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(cardAccentColor)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Box(
                            modifier = Modifier
                                .width(18.dp)
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color(theme.labelDimColor).copy(alpha = 0.4f))
                        )
                    }

                    // Mini Key Row 1 (5 spacious keycaps)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        repeat(5) { idx ->
                            val isLabelWave = isContinuousChroma && theme.chromaStyle == com.lekhani.android.theme.ChromaStyle.LABEL_WAVE
                            val keyWaveColor = if (isLabelWave) {
                                val raw = computeChromaComposeColor(theme.chromaMode, (sharedChromaPhase + idx * 0.14f) % 1f, idx / 4f)
                                androidx.compose.ui.graphics.lerp(raw, Color.White, 0.32f)
                            } else Color.Unspecified
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(16.dp)
                                    .clip(keyShape)
                                    .background(
                                        if (isLabelWave && theme.backgroundColor == 0xFF000000.toInt()) {
                                            androidx.compose.ui.graphics.SolidColor(Color(0xFF141518))
                                        } else {
                                            previewKeyBrush(theme, Color(theme.keyNormalColor))
                                        }
                                    )
                                    .then(if (keyBorder != null && !isLabelWave) Modifier.border(keyBorder, keyShape) else Modifier),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isLabelWave) {
                                    Box(
                                        modifier = Modifier
                                            .width(7.dp)
                                            .height(2.5.dp)
                                            .clip(CircleShape)
                                            .background(keyWaveColor)
                                    )
                                }
                            }
                        }
                    }

                    // Mini Key Row 2 (5 spacious keycaps)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        repeat(5) { idx ->
                            val isLabelWave = isContinuousChroma && theme.chromaStyle == com.lekhani.android.theme.ChromaStyle.LABEL_WAVE
                            val keyWaveColor = if (isLabelWave) {
                                val raw = computeChromaComposeColor(theme.chromaMode, (sharedChromaPhase + idx * 0.14f) % 1f, idx / 4f)
                                androidx.compose.ui.graphics.lerp(raw, Color.White, 0.32f)
                            } else Color.Unspecified
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(16.dp)
                                    .clip(keyShape)
                                    .background(
                                        if (isLabelWave && theme.backgroundColor == 0xFF000000.toInt()) {
                                            androidx.compose.ui.graphics.SolidColor(Color(0xFF141518))
                                        } else {
                                            previewKeyBrush(theme, Color(theme.keyNormalColor))
                                        }
                                    )
                                    .then(if (keyBorder != null && !isLabelWave) Modifier.border(keyBorder, keyShape) else Modifier),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isLabelWave) {
                                    Box(
                                        modifier = Modifier
                                            .width(7.dp)
                                            .height(2.5.dp)
                                            .clip(CircleShape)
                                            .background(keyWaveColor)
                                    )
                                }
                            }
                        }
                    }

                    // Mini Key Row 3 (Shift, Space, Enter)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(20.dp)
                                .height(16.dp)
                                .clip(keyShape)
                                .background(previewKeyBrush(theme, Color(theme.keyShiftColor)))
                                .then(if (actionBorder != null) Modifier.border(actionBorder, keyShape) else Modifier)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(16.dp)
                                .clip(keyShape)
                                .background(previewKeyBrush(theme, Color(theme.keySpaceColor)))
                                .then(if (spaceBorder != null) Modifier.border(spaceBorder, keyShape) else Modifier)
                        )
                        val isReactive = theme.isRgbChroma && theme.chromaMode == ChromaMode.REACTIVE_RIPPLE
                        Box(
                            modifier = Modifier
                                .width(22.dp)
                                .height(16.dp)
                                .clip(keyShape)
                                .background(
                                    when {
                                        theme.surfaceStyle == KeySurfaceStyle.FROSTED_GLASS ->
                                            androidx.compose.ui.graphics.SolidColor(cardAccentColor.copy(alpha = 0.65f))
                                        isReactive ->
                                            androidx.compose.ui.graphics.SolidColor(cardAccentColor.copy(alpha = 0.90f))
                                        else ->
                                            androidx.compose.ui.graphics.SolidColor(cardAccentColor)
                                    }
                                )
                                .then(if (actionBorder != null) Modifier.border(actionBorder, keyShape) else Modifier)
                        )
                    }
                }

                // Subtle corner check badge when selected (never covers keys)
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = if (isEnglish) "Active" else "সক্রিয়",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(11.dp)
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
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (theme.isRgbChroma) {
                            val modeLabel = if (theme.chromaMode == ChromaMode.REACTIVE_RIPPLE) {
                                val base = if (isEnglish) "Reactive" else "রিপল"
                                if (activeRippleStyle != null) {
                                    "$base · ${if (isEnglish) activeRippleStyle.titleEnglish else activeRippleStyle.titleBengali}"
                                } else {
                                    base
                                }
                            } else {
                                if (isEnglish) "Animated" else "অ্যানিমেটেড"
                            }
                            Text(
                                text = modeLabel,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        } else if (theme.surfaceStyle != KeySurfaceStyle.STANDARD) {
                            Text(
                                text = if (isEnglish) theme.surfaceStyle.titleEnglish else theme.surfaceStyle.titleBengali,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        } else {
                            Text(
                                text = if (theme.isDark) "Dark" else "Light",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
    DropdownMenu(
        expanded = showContextMenu,
        onDismissRequest = { showContextMenu = false },
        shape = RoundedCornerShape(16.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        shadowElevation = 8.dp,
    ) {
        if (!isSelected && onApply != null) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = if (isEnglish) "Apply" else "সেট করুন",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                },
                leadingIcon = {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                },
                onClick = {
                    showContextMenu = false
                    onApply()
                },
            )
        }
        if (onEdit != null) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = if (isEnglish) "Edit" else "এডিট করুন",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    )
                },
                leadingIcon = {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                },
                onClick = {
                    showContextMenu = false
                    onEdit()
                },
            )
        } else if (onFork != null) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = if (isEnglish) "Customize copy" else "কপি এডিট করুন",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    )
                },
                leadingIcon = {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                },
                onClick = {
                    showContextMenu = false
                    onFork()
                },
            )
        }
        if (onShare != null || onDelete != null) {
            androidx.compose.material3.HorizontalDivider(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
            )
        }
        if (onShare != null) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = if (isEnglish) "Share" else "শেয়ার করুন",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    )
                },
                leadingIcon = {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                },
                onClick = {
                    showContextMenu = false
                    onShare()
                },
            )
        }
        if (onDelete != null) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = if (isEnglish) "Delete" else "মুছুন",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.error,
                    )
                },
                leadingIcon = {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                },
                onClick = {
                    showContextMenu = false
                    onDelete()
                },
            )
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
    selectedRippleStyle: RippleStyle = theme.rippleStyle,
    onRippleStyleSelected: (RippleStyle) -> Unit = {},
    selectedEffectsMask: Int = theme.pressEffectsMask,
    onEffectsMaskChanged: (Int) -> Unit = {},
    isTestingLive: Boolean = false,
    onToggleTestingLive: () -> Unit = {},
    testInput: String = "",
    onTestInputChange: (String) -> Unit = {},
    onPrevTheme: (() -> Unit)? = null,
    onNextTheme: (() -> Unit)? = null,
    onApply: () -> Unit,
    onFork: (() -> Unit)? = null,
    onShare: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val testFocusRequester = remember { androidx.compose.ui.focus.FocusRequester() }
    val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current

    var glowOvr by remember(theme.id) { mutableFloatStateOf(prefs.themeGlowOverride) }
    var speedOvr by remember(theme.id) { mutableFloatStateOf(prefs.themeChromaSpeedOverride) }
    var glassOvr by remember(theme.id) { mutableFloatStateOf(prefs.themeGlassOverride) }
    var artOvr by remember(theme.id) { mutableFloatStateOf(prefs.themeArtworkOverride) }
    var bordersEnabled by remember(theme.id) { mutableStateOf(prefs.showKeyBorders) }
    var flatOvr by remember(theme.id) { mutableStateOf(prefs.themeFlatOverride) }
    var showTweaks by remember(theme.id) { mutableStateOf(false) }
    var showOverflowMenu by remember(theme.id) { mutableStateOf(false) }

    val effectivePreviewTheme = remember(theme, selectedRippleStyle, glowOvr, speedOvr, glassOvr, artOvr, flatOvr) {
        theme.copy(
            rippleStyle = selectedRippleStyle,
            glowIntensity = if (glowOvr > 0f) glowOvr else theme.glowIntensity,
            chromaSpeedScale = if (speedOvr > 0f) speedOvr else theme.chromaSpeedScale,
            glassOpacity = if (glassOvr > 0f) glassOvr else theme.glassOpacity,
            artworkOpacity = if (artOvr > 0f) artOvr else theme.artworkOpacity,
            isFlat = when (flatOvr) {
                "flat" -> true
                "elevated" -> false
                else -> theme.isFlat
            },
            keyShadowDp = when (flatOvr) {
                "flat" -> 0f
                "elevated" -> if (theme.keyShadowDp < 1.2f) 1.5f else theme.keyShadowDp
                else -> theme.keyShadowDp
            },
        )
    }

    androidx.compose.runtime.LaunchedEffect(isTestingLive) {
        if (isTestingLive) {
            testFocusRequester.requestFocus()
            keyboardController?.show()
        } else {
            keyboardController?.hide()
        }
    }

    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose {
            keyboardController?.hide()
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shadowElevation = 12.dp,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = 14.dp,
                    end = 14.dp,
                    top = if (isTestingLive) 9.dp else 10.dp,
                    bottom = if (isTestingLive) 12.dp else 14.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(if (isTestingLive) 8.dp else 10.dp)
        ) {
            // Drag handle (hidden while compact live test is open to reclaim vertical space)
            if (!isTestingLive) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(36.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f))
                )
            }

            // Header: theme name + close
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = if (isEnglish) theme.nameEnglish else theme.nameBengali,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = buildString {
                            append(if (theme.isDark) (if (isEnglish) "Dark" else "ডার্ক") else (if (isEnglish) "Light" else "লাইট"))
                            if (theme.surfaceStyle != KeySurfaceStyle.STANDARD) {
                                append(" · ")
                                append(if (isEnglish) theme.surfaceStyle.titleEnglish else theme.surfaceStyle.titleBengali)
                            }
                            if (!isApplied) {
                                append(" · ")
                                append(if (isEnglish) "Preview" else "প্রিভিউ")
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { showTweaks = !showTweaks },
                        modifier = Modifier.size(30.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = if (isEnglish) "Customize effects" else "ইফেক্ট কাস্টমাইজ করুন",
                            tint = if (showTweaks || selectedEffectsMask != theme.pressEffectsMask) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Box {
                        IconButton(
                            onClick = { showOverflowMenu = true },
                            modifier = Modifier.size(30.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = if (isEnglish) "More actions" else "আরও অপশন",
                                tint = if (isTestingLive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false },
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (isTestingLive) {
                                            if (isEnglish) "Hide live keyboard" else "আসল কীবোর্ড লুকান"
                                        } else {
                                            if (isEnglish) "Test on real keyboard" else "আসল কীবোর্ড পরীক্ষা"
                                        }
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Filled.Keyboard, contentDescription = null, modifier = Modifier.size(18.dp))
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    onToggleTestingLive()
                                },
                            )
                            if (onFork != null) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (theme.isCustom) {
                                                if (isEnglish) "Edit theme" else "এডিট করুন"
                                            } else {
                                                if (isEnglish) "Customize copy" else "কপি এডিট করুন"
                                            }
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            if (theme.isCustom) Icons.Filled.Edit else Icons.Filled.ContentCopy,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    },
                                    onClick = {
                                        showOverflowMenu = false
                                        onFork()
                                    },
                                )
                            }
                            if (onShare != null) {
                                DropdownMenuItem(
                                    text = { Text(if (isEnglish) "Share theme" else "শেয়ার করুন") },
                                    leadingIcon = {
                                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                    },
                                    onClick = {
                                        showOverflowMenu = false
                                        onShare()
                                    },
                                )
                            }
                        }
                    }
                    if (isApplied) {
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
                            modifier = Modifier.height(34.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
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

            if (!isTestingLive) {
                // Live interactive mini keyboard preview (authentic 4-row layout)
                LiveKeyboardMiniPreview(
                    theme = effectivePreviewTheme,
                    isEnglish = isEnglish,
                    prefs = prefs,
                    showKeyBordersOverride = bordersEnabled,
                )
            }

            // Quick tap feedback & per-theme tweak rows (collapsed by default behind Tune button)
            AnimatedVisibility(visible = showTweaks) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (theme.isRgbChroma && theme.chromaMode == ChromaMode.REACTIVE_RIPPLE) {
                val glowKey = if (effectivePreviewTheme.glowIntensity < 0.9f) 0.65f else 1.25f
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        listOf(
                            RippleStyle.RING,
                            RippleStyle.KEY_FADE,
                            RippleStyle.BLOOM,
                            RippleStyle.BEHIND_KEY_WAVE,
                        ).forEach { style ->
                            val active = selectedRippleStyle == style
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (active) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerHighest,
                                border = if (active) BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                                else BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        onRippleStyleSelected(style)
                                    },
                            ) {
                                Text(
                                    text = if (isEnglish) style.titleEnglish else style.titleBengali,
                                    fontSize = 11.sp,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (active) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                    com.lekhani.android.ui.components.SettingsSegmentedRow(
                        label = if (isEnglish) "Glow" else "গ্লো",
                        options = listOf(
                            0.65f to (if (isEnglish) "Subtle" else "হালকা"),
                            1.25f to (if (isEnglish) "Rich" else "উজ্জ্বল"),
                        ),
                        selectedValue = glowKey,
                        onSelect = { value ->
                            glowOvr = value
                            prefs.themeGlowOverride = value
                        },
                    )
                }
            } else if (theme.isRgbChroma) {
                var chromaTap by remember { mutableStateOf(prefs.chromaTapEffect) }
                val speedKey = when {
                    effectivePreviewTheme.chromaSpeedScale < 0.85f -> 0.65f
                    effectivePreviewTheme.chromaSpeedScale > 1.2f -> 1.45f
                    else -> 1.0f
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    com.lekhani.android.ui.components.SettingsSegmentedRow(
                        label = if (isEnglish) "Tap" else "ট্যাপ",
                        options = listOf(
                            KeyboardPreferences.CHROMA_TAP_SHOCKWAVE to (if (isEnglish) "Shockwave" else "শকওয়েভ"),
                            KeyboardPreferences.CHROMA_TAP_KEY_GLOW to (if (isEnglish) "Glow" else "গ্লো"),
                            KeyboardPreferences.CHROMA_TAP_OFF to (if (isEnglish) "Off" else "বন্ধ"),
                        ),
                        selectedValue = chromaTap,
                        onSelect = { key ->
                            chromaTap = key
                            prefs.chromaTapEffect = key
                        },
                    )
                    com.lekhani.android.ui.components.SettingsSegmentedRow(
                        label = if (isEnglish) "Speed" else "গতি",
                        options = listOf(
                            0.65f to (if (isEnglish) "Calm" else "ধীর"),
                            1.0f to (if (isEnglish) "Normal" else "স্বাভাবিক"),
                            1.45f to (if (isEnglish) "Fast" else "দ্রুত"),
                        ),
                        selectedValue = speedKey,
                        onSelect = { value ->
                            speedOvr = value
                            prefs.themeChromaSpeedOverride = value
                        },
                    )
                }
            } else if (
                theme.surfaceStyle == KeySurfaceStyle.FROSTED_GLASS ||
                theme.surfaceStyle == KeySurfaceStyle.LIQUID_CRYSTAL ||
                theme.hasGradient()
            ) {
                val glassKey = when {
                    effectivePreviewTheme.glassOpacity < 0.85f -> 0.65f
                    effectivePreviewTheme.glassOpacity > 1.15f -> 1.3f
                    else -> 1.0f
                }
                com.lekhani.android.ui.components.SettingsSegmentedRow(
                    label = if (isEnglish) "Glass" else "গ্লাস",
                    options = listOf(
                        0.65f to (if (isEnglish) "Airy" else "হালকা"),
                        1.0f to (if (isEnglish) "Balanced" else "সুষম"),
                        1.3f to (if (isEnglish) "Solid" else "ঘন"),
                    ),
                    selectedValue = glassKey,
                    onSelect = { value ->
                        glassOvr = value
                        prefs.themeGlassOverride = value
                    },
                )
            } else if (theme.surfaceStyle == KeySurfaceStyle.DRAGON_SCALE) {
                val artKey = when {
                    effectivePreviewTheme.artworkOpacity < 0.7f -> 0.5f
                    effectivePreviewTheme.artworkOpacity > 1.05f -> 1.2f
                    else -> 0.85f
                }
                com.lekhani.android.ui.components.SettingsSegmentedRow(
                    label = if (isEnglish) "Artwork" else "আর্ট",
                    options = listOf(
                        0.5f to (if (isEnglish) "Subtle" else "হালকা"),
                        0.85f to (if (isEnglish) "Medium" else "মাঝারি"),
                        1.2f to (if (isEnglish) "Bold" else "স্পষ্ট"),
                    ),
                    selectedValue = artKey,
                    onSelect = { value ->
                        artOvr = value
                        prefs.themeArtworkOverride = value
                    },
                )
            } else if (theme.surfaceStyle == KeySurfaceStyle.STANDARD) {
                val effectiveFlat = when (flatOvr) {
                    "flat" -> "flat"
                    "elevated" -> "elevated"
                    else -> if (theme.isFlat) "flat" else "elevated"
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    com.lekhani.android.ui.components.SettingsSegmentedRow(
                        label = if (isEnglish) "Borders" else "বর্ডার",
                        options = listOf(
                            true to (if (isEnglish) "On" else "চালু"),
                            false to (if (isEnglish) "Off" else "বন্ধ"),
                        ),
                        selectedValue = bordersEnabled,
                        onSelect = { enabled ->
                            bordersEnabled = enabled
                            prefs.showKeyBorders = enabled
                        },
                    )
                    com.lekhani.android.ui.components.SettingsSegmentedRow(
                        label = if (isEnglish) "Depth" else "উচ্চতা",
                        options = listOf(
                            "flat" to (if (isEnglish) "Flat" else "ফ্ল্যাট"),
                            "elevated" to (if (isEnglish) "Elevated" else "উঁচু"),
                        ),
                        selectedValue = effectiveFlat,
                        onSelect = { value ->
                            flatOvr = value
                            prefs.themeFlatOverride = value
                        },
                    )
                }
            }

            // Composable Press Effects (compact single scrollable row aligned with SettingsSegmentedRow)
            var lastTappedEffect by remember(theme.id) { mutableStateOf<com.lekhani.android.theme.PressEffect?>(null) }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.width(if (selectedEffectsMask != theme.pressEffectsMask) 66.dp else 46.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = if (isEnglish) "Effects" else "ইফেক্ট",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                    if (selectedEffectsMask != theme.pressEffectsMask) {
                        Icon(
                            imageVector = Icons.Filled.RestartAlt,
                            contentDescription = if (isEnglish) "Reset effects" else "ইফেক্ট রিসেট",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .clickable { onEffectsMaskChanged(theme.pressEffectsMask) },
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val allEffects = remember {
                        listOf(
                            com.lekhani.android.theme.PressEffect.JELLY_SQUASH to ("Jelly" to "জেলি"),
                            com.lekhani.android.theme.PressEffect.KEY_TILT to ("Tilt" to "টিল্ট"),
                            com.lekhani.android.theme.PressEffect.LENGTH_METER to ("Meter" to "মিটার"),
                            com.lekhani.android.theme.PressEffect.KEY_TRAIL to ("Trail" to "ট্রেইল"),
                            com.lekhani.android.theme.PressEffect.HEATMAP to ("Heat" to "হিট"),
                            com.lekhani.android.theme.PressEffect.GOLD_SEAM_FLASH to ("Gold" to "গোল্ড"),
                            com.lekhani.android.theme.PressEffect.LIQUID_FLUID to ("Liquid" to "তরল"),
                            com.lekhani.android.theme.PressEffect.GLASS_GLINT to ("Glint" to "গ্লিন্ট"),
                            com.lekhani.android.theme.PressEffect.DEPTH_PARALLAX to ("Parallax" to "প্যারালাক্স"),
                            com.lekhani.android.theme.PressEffect.PRISM_FOIL to ("Prism" to "প্রিজম"),
                            com.lekhani.android.theme.PressEffect.DRIFT_PARTICLES to ("Drift" to "কণা"),
                        )
                    }
                    for ((idx, pair) in allEffects.withIndex()) {
                        val effect = pair.first
                        val labels = pair.second
                        if (idx == 6) {
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 3.dp)
                                    .width(1.dp)
                                    .height(16.dp)
                                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            )
                        }
                        val active = (selectedEffectsMask and effect.bit) != 0
                        Surface(
                            onClick = {
                                lastTappedEffect = effect
                                onEffectsMaskChanged(
                                    com.lekhani.android.theme.PressEffect.toggleInMask(selectedEffectsMask, effect)
                                )
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(
                                1.dp,
                                if (active) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            ),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                if (active) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(11.dp),
                                    )
                                }
                                Text(
                                    text = if (isEnglish) labels.first else labels.second,
                                    fontSize = 10.5.sp,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (active) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            } // end Effects Row
            lastTappedEffect?.let { eff ->
                val hint = pressEffectHint(eff, isEnglish)
                val status = if ((selectedEffectsMask and eff.bit) != 0) {
                    if (isEnglish) "On" else "চালু"
                } else {
                    if (isEnglish) "Off" else "বন্ধ"
                }
                Text(
                    text = "${if (isEnglish) eff.titleEnglish else eff.titleBengali} ($status) — $hint",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            // Contextual paused-by-OS notice — shown ONLY when global Motion=Auto actually pauses effects
            run {
                val motionCtx = androidx.compose.ui.platform.LocalContext.current
                val motionPrefs = remember(motionCtx) {
                    com.lekhani.android.data.settings.KeyboardPreferences.get(motionCtx)
                }
                var motionMode by remember { mutableStateOf(motionPrefs.motionMode) }
                val isPowerSave = remember(motionCtx, motionMode) {
                    runCatching {
                        motionCtx.getSystemService(android.os.PowerManager::class.java)?.isPowerSaveMode == true
                    }.getOrDefault(false)
                }
                val sysAnimEnabled = remember(motionMode) {
                    runCatching { android.animation.ValueAnimator.areAnimatorsEnabled() }.getOrDefault(true)
                }
                if (motionMode == KeyboardPreferences.MotionMode.AUTO && (isPowerSave || !sysAnimEnabled)) {
                    val reason = when {
                        isPowerSave -> if (isEnglish) "Animations paused by Battery Saver" else "ব্যাটারি সেভার চালু থাকায় অ্যানিমেশন থামানো আছে"
                        else -> if (isEnglish) "System animations are off" else "সিস্টেম অ্যানিমেশন বন্ধ আছে"
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = if (isPowerSave) Icons.Filled.Bolt else Icons.Filled.Animation,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = reason,
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = if (isEnglish) "Keep On" else "চালু রাখুন",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable {
                                        motionMode = KeyboardPreferences.MotionMode.ON
                                        motionPrefs.motionMode = KeyboardPreferences.MotionMode.ON
                                    }
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }
            // Contextual Heatmap controls — shown ONLY when Heat effect is enabled
            if ((selectedEffectsMask and com.lekhani.android.theme.PressEffect.HEATMAP.bit) != 0) {
                val heatCtx = androidx.compose.ui.platform.LocalContext.current
                val heatPrefs = remember(heatCtx) {
                    com.lekhani.android.data.settings.KeyboardPreferences.get(heatCtx)
                }
                var heatPersist by remember { mutableStateOf(heatPrefs.heatmapPersistEnabled) }
                var heatCleared by remember { mutableStateOf(false) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .border(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = if (isEnglish) "Save heatmap counts" else "হিটম্যাপ হিসাব সংরক্ষণ",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    androidx.compose.material3.Switch(
                        checked = heatPersist,
                        onCheckedChange = {
                            heatPersist = it
                            heatPrefs.heatmapPersistEnabled = it
                            if (!it) heatPrefs.clearHeatmapData()
                        },
                        modifier = Modifier.scale(0.82f),
                    )
                    Surface(
                        onClick = {
                            heatPrefs.clearHeatmapData()
                            heatCleared = true
                        },
                        shape = RoundedCornerShape(7.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    ) {
                        Text(
                            text = if (heatCleared) {
                                if (isEnglish) "Cleared" else "মুছেছে"
                            } else {
                                if (isEnglish) "Clear" else "মুছুন"
                            },
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }
            } // end tweak Column
            } // end AnimatedVisibility(showTweaks)

            // Bottom-anchored unified live test & theme switcher strip (never jumps vertically across themes)
            if (isTestingLive) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (onPrevTheme != null) {
                            IconButton(
                                onClick = onPrevTheme,
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ChevronLeft,
                                    contentDescription = if (isEnglish) "Previous theme" else "আগের থিম",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .width(0.75.dp)
                                    .height(20.dp)
                                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            )
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                if (testInput.isEmpty()) {
                                    Text(
                                        text = if (isEnglish) "Type to test theme..." else "থিম পরীক্ষা করতে লিখুন...",
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                androidx.compose.foundation.text.BasicTextField(
                                    value = testInput,
                                    onValueChange = onTestInputChange,
                                    singleLine = true,
                                    textStyle = androidx.compose.ui.text.TextStyle(
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    ),
                                    cursorBrush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(testFocusRequester),
                                )
                            }
                            if (testInput.isNotEmpty()) {
                                IconButton(
                                    onClick = { onTestInputChange("") },
                                    modifier = Modifier.size(24.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = if (isEnglish) "Clear" else "মুছুন",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }
                        if (onNextTheme != null) {
                            Box(
                                modifier = Modifier
                                    .width(0.75.dp)
                                    .height(20.dp)
                                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            )
                            IconButton(
                                onClick = onNextTheme,
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ChevronRight,
                                    contentDescription = if (isEnglish) "Next theme" else "পরের থিম",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(2.dp))
            }
        }
    }
}


internal fun pressEffectHint(effect: com.lekhani.android.theme.PressEffect, isEnglish: Boolean): String =
    when (effect) {
        com.lekhani.android.theme.PressEffect.NONE -> if (isEnglish) "Standard key press" else "সাধারণ কী প্রেস"
        com.lekhani.android.theme.PressEffect.JELLY_SQUASH -> if (isEnglish) "Bouncy squash when tapping keys" else "ট্যাপ করলে নরম বাউন্স"
        com.lekhani.android.theme.PressEffect.KEY_TILT -> if (isEnglish) "Key pivots gently when pressed" else "চাপলে কী হালকা কাত হয়"
        com.lekhani.android.theme.PressEffect.LENGTH_METER -> if (isEnglish) "Spacebar shows typed word length" else "স্পেসবারে শব্দের দৈর্ঘ্য দেখায়"
        com.lekhani.android.theme.PressEffect.KEY_TRAIL -> if (isEnglish) "Glowing outline on recent keys" else "সদ্য চাপা কী-তে হালকা আভা"
        com.lekhani.android.theme.PressEffect.HEATMAP -> if (isEnglish) "Warms up frequently typed keys" else "বেশি চাপা কী উষ্ণ রঙে দেখায়"
        com.lekhani.android.theme.PressEffect.GOLD_SEAM_FLASH -> if (isEnglish) "Golden flash seam on press" else "চাপলে সোনালি রেখা ঝলকায়"
        com.lekhani.android.theme.PressEffect.LIQUID_FLUID -> if (isEnglish) "Waves inside keys react to tilt & taps" else "কী-এর ভেতর পানি কাত হলে দোলে"
        com.lekhani.android.theme.PressEffect.GLASS_GLINT -> if (isEnglish) "Light sheen glides across glass on tilt" else "কাত করলে গ্লাসে আলো ঝলকায়"
        com.lekhani.android.theme.PressEffect.DEPTH_PARALLAX -> if (isEnglish) "Floating shadows & shifting wallpaper" else "ভাসমান ছায়া ও নড়াচড়া ওয়ালপেপার"
        com.lekhani.android.theme.PressEffect.PRISM_FOIL -> if (isEnglish) "Holographic border shifts on tilt" else "কাত করলে প্রিজম বর্ডার রঙ বদলায়"
        com.lekhani.android.theme.PressEffect.DRIFT_PARTICLES -> if (isEnglish) "Soft particles drift with gravity" else "হালকা কণা মাধ্যাকর্ষণে ভেসে চলে"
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
