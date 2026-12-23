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
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Forest
import androidx.compose.material.icons.filled.KeyboardArrowUp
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.lekhani.android.theme.KeyboardTheme
import com.lekhani.android.theme.ThemeCategory
import com.lekhani.android.theme.ThemeChromaUtils
import com.lekhani.android.theme.ThemeRegistry


@Composable
internal fun LiveKeyboardMiniPreview(
    theme: KeyboardTheme,
    isEnglish: Boolean = false,
    prefs: KeyboardPreferences,
    showKeyBordersOverride: Boolean = prefs.showKeyBorders,
) {
    val context = LocalContext.current
    val view = LocalView.current
    var testInput by remember { mutableStateOf("") }
    var previewEnglish by remember(isEnglish) { mutableStateOf(isEnglish) }
    var previewShifted by remember { mutableStateOf(false) }

    val isReactiveRipple = theme.isRgbChroma && theme.chromaMode == ChromaMode.REACTIVE_RIPPLE
    val isContinuousChroma = theme.isRgbChroma && !isReactiveRipple

    val phase = if (theme.isRgbChroma) {
        val speedScale = theme.chromaSpeedScale.coerceIn(0.4f, 2.2f)
        val duration = (ThemeChromaUtils.getCycleDuration(theme.chromaMode) / speedScale).toInt().coerceAtLeast(600)
        val infiniteTransition = rememberInfiniteTransition(label = "ChromaFlow")
        val animatedPhase by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = duration, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "PhaseAnim"
        )
        animatedPhase
    } else {
        0f
    }

    val animatedBorderColor = if (theme.isRgbChroma) {
        remember(phase, theme.chromaMode) {
            computeChromaComposeColor(theme.chromaMode, phase, 0.5f)
        }
    } else {
        Color(theme.keyBorderColor)
    }

    val liveAccentColor = if (isContinuousChroma) animatedBorderColor else Color(theme.accentColor)

    // Load custom wallpaper if active in preferences
    val wallpaperBitmap = remember(prefs.customWallpaperUri) {
        if (prefs.customWallpaperUri.isNotBlank()) {
            com.lekhani.android.data.settings.WallpaperImageHelper.loadWallpaperBitmap(
                context = context,
                uriString = prefs.customWallpaperUri,
                maxDim = 720,
            )?.asImageBitmap()
        } else null
    }

    val keyCorner = previewKeyCorner(theme.surfaceStyle, 4.dp)
    val keyShape = RoundedCornerShape(keyCorner)

    // Border calculator matching KeyboardCanvasView exactly
    fun getKeyBorder(
        xRatio: Float,
        isSpaceOrEnter: Boolean,
        isShiftOrAction: Boolean = false,
        yRatio: Float = 0.45f,
    ): BorderStroke? {
        return if (isReactiveRipple) {
            val t = (phase * 2f) % 1f
            val inv = 1f - t
            val dx = xRatio - 0.5f
            val dy = yRatio - 0.45f
            val dist = kotlin.math.hypot(dx, dy)
            val strength = when (theme.rippleStyle) {
                com.lekhani.android.theme.RippleStyle.RING -> {
                    val waveR = t * 0.62f
                    val u = (dist - waveR) / 0.11f
                    kotlin.math.exp(-u * u * 2.8f) * (inv * 0.85f + 0.15f)
                }
                com.lekhani.android.theme.RippleStyle.KEY_FADE -> {
                    if (kotlin.math.abs(dx) < 0.06f && kotlin.math.abs(dy) < 0.12f) inv * inv else 0f
                }
                com.lekhani.android.theme.RippleStyle.BLOOM -> {
                    val u = dist / 0.24f
                    if (u < 1.2f) kotlin.math.exp(-u * u * 2.4f) * inv else 0f
                }
                com.lekhani.android.theme.RippleStyle.CROSS -> {
                    val wavePos = t * 0.60f
                    val rowHit = if (kotlin.math.abs(dy) < 0.12f) {
                        val u = (kotlin.math.abs(dx) - wavePos) / 0.12f
                        kotlin.math.exp(-u * u * 2.8f) * inv
                    } else 0f
                    val colHit = if (kotlin.math.abs(dx) < 0.07f) {
                        val u = (kotlin.math.abs(dy) - wavePos * 0.9f) / 0.16f
                        kotlin.math.exp(-u * u * 2.8f) * inv
                    } else 0f
                    maxOf(rowHit, colHit)
                }
                com.lekhani.android.theme.RippleStyle.SWEEP -> {
                    val wavePos = t * 0.58f
                    val u = (kotlin.math.abs(dx) - wavePos) / 0.10f
                    kotlin.math.exp(-u * u * 2.8f) * (inv * 0.85f + 0.15f)
                }
                com.lekhani.android.theme.RippleStyle.BORDER_WAVE -> {
                    val waveR = t * 0.62f
                    val u = (dist - waveR) / 0.10f
                    kotlin.math.exp(-u * u * 3.0f) * (inv * 0.9f + 0.1f)
                }
                com.lekhani.android.theme.RippleStyle.BEHIND_KEY_WAVE -> {
                    val waveR = t * 0.60f
                    val u = (dist - waveR) / 0.12f
                    kotlin.math.exp(-u * u * 2.8f) * (inv * 0.85f)
                }
            }
            if (strength > 0.12f) {
                val glowScale = theme.glowIntensity.coerceIn(0.3f, 1.6f)
                val color = if (theme.rippleHueStep <= 0.01f) {
                    Color(theme.accentColor)
                } else {
                    computeChromaComposeColor(theme.chromaMode, phase, xRatio)
                }
                BorderStroke(
                    (1.2f * glowScale).coerceIn(0.8f, 1.9f).dp,
                    color.copy(alpha = (strength * 0.90f * glowScale).coerceIn(0.18f, 0.98f)),
                )
            } else {
                BorderStroke(0.7.dp, Color(theme.keyBorderColor).copy(alpha = 0.7f))
            }
        } else if (isContinuousChroma) {
            when (theme.chromaStyle) {
                ChromaStyle.FULL_BORDER -> {
                    val color = computeChromaComposeColor(theme.chromaMode, phase, xRatio)
                    BorderStroke(1.dp, color)
                }
                ChromaStyle.AMBIENT_BREATHE -> {
                    val color = computeChromaComposeColor(theme.chromaMode, phase, xRatio)
                    BorderStroke(0.8.dp, color.copy(alpha = 0.65f))
                }
                ChromaStyle.CLEAN_MINIMAL -> {
                    if (isSpaceOrEnter) {
                        val color = computeChromaComposeColor(theme.chromaMode, phase, xRatio)
                        BorderStroke(1.2.dp, color)
                    } else null
                }
                ChromaStyle.LABEL_WAVE -> null
            }
        } else if (theme.surfaceStyle != com.lekhani.android.theme.KeySurfaceStyle.STANDARD) {
            previewKeyBorder(theme, isSpace = isSpaceOrEnter && xRatio < 0.8f, isAction = isShiftOrAction || (isSpaceOrEnter && xRatio >= 0.8f))
        } else if (showKeyBordersOverride) {
            BorderStroke(0.8.dp, Color(theme.keyBorderColor).copy(alpha = 0.45f))
        } else null
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (theme.hasGradient()) {
                    Modifier.background(
                        androidx.compose.ui.graphics.Brush.linearGradient(
                            colors = listOf(Color(theme.bgGradStart), Color(theme.bgGradEnd)),
                        ),
                        shape = RoundedCornerShape(12.dp),
                    )
                } else Modifier
            ),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (theme.hasGradient()) Color.Transparent else Color(theme.backgroundColor)
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (isContinuousChroma) {
                liveAccentColor.copy(alpha = 0.6f)
            } else {
                Color(theme.keyBorderColor).copy(alpha = 0.35f)
            }
        )
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Background wallpaper layer + dim scrim
            if (wallpaperBitmap != null) {
                Image(
                    bitmap = wallpaperBitmap,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = prefs.wallpaperOpacity.coerceIn(0.1f, 1f),
                    modifier = Modifier
                        .matchParentSize()
                        .clip(RoundedCornerShape(12.dp))
                )
                if (prefs.wallpaperDim > 0.01f) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black.copy(alpha = prefs.wallpaperDim.coerceIn(0f, 0.85f)))
                    )
                }
            } else {
                ThemeBackdropPreviewLayer(
                    theme = theme,
                    cornerRadius = 12.dp,
                    modifier = Modifier
                        .matchParentSize()
                        .then(
                            if (theme.surfaceStyle == com.lekhani.android.theme.KeySurfaceStyle.DRAGON_SCALE) {
                                Modifier.alpha(theme.artworkOpacity.coerceIn(0.25f, 1f))
                            } else Modifier
                        )
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Interactive Text Test Strip + Clear
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(24.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(theme.keyShiftColor))
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (testInput.isNotBlank()) testInput else (if (isEnglish) "Tap keys to test..." else "টাইপিং টেস্ট করুন..."),
                        color = if (testInput.isNotBlank()) Color(theme.labelColor) else Color(theme.labelDimColor),
                        fontSize = 11.sp,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (testInput.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(theme.keyNormalColor))
                                    .clickable { testInput = "" }
                                    .padding(horizontal = 5.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (isEnglish) "Clear" else "মুছুন",
                                    fontSize = 9.sp,
                                    color = Color(theme.labelColor),
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(theme.keyNormalColor))
                                .clickable { previewEnglish = !previewEnglish }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (previewEnglish) "EN" else "বাং",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = liveAccentColor,
                            )
                        }
                    }
                }

                // Candidate & Suggestion Strip (Authentic Lekhani Candidate Strip)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(24.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Toolbar indicator icon
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(theme.keyShiftColor).copy(alpha = 0.6f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Apps,
                            contentDescription = null,
                            tint = Color(theme.labelDimColor).copy(alpha = 0.8f),
                            modifier = Modifier.size(11.dp)
                        )
                    }

                    // Primary center-glowing candidate
                    val primaryBg = if (isContinuousChroma) animatedBorderColor else Color(theme.accentColor)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(primaryBg)
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                testInput += if (testInput.isEmpty()) "বাংলা" else " বাংলা"
                            }
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "বাংলা",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = com.lekhani.android.theme.ThemeContrastUtils.bestForeground(primaryBg),
                        )
                    }

                    // Secondary candidates
                    listOf("লেখনী", "প্রবাহ").forEach { word ->
                        val secBorder = getKeyBorder(0.5f, false)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(Color(theme.keyNormalColor))
                                .then(if (secBorder != null) Modifier.border(secBorder.width, secBorder.brush, RoundedCornerShape(5.dp)) else Modifier)
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    testInput += if (testInput.isEmpty()) word else " $word"
                                }
                                .padding(horizontal = 7.dp, vertical = 3.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = word,
                                fontSize = 10.5.sp,
                                color = Color(theme.labelColor)
                            )
                        }
                    }
                }

                // ── Row 1: Top Alpha Row (10 keys) ────────────────────────
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.5.dp)
                ) {
                    val r1Keys = if (previewEnglish) {
                        val base = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p")
                        if (previewShifted) base.map { it.uppercase() } else base
                    } else {
                        listOf("অ", "আ", "ই", "ঈ", "উ", "প", "ফ", "ব", "ভ", "ম")
                    }
                    r1Keys.forEachIndexed { colIdx, ch ->
                        val xRatio = colIdx / 9f
                        val border = getKeyBorder(xRatio, false, yRatio = 0.15f)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(28.dp)
                                .clip(keyShape)
                                .background(previewKeyBrush(theme, Color(theme.keyNormalColor)))
                                .then(if (border != null) Modifier.border(border.width, border.brush, keyShape) else Modifier)
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    testInput += ch
                                    if (previewShifted) previewShifted = false
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(ch, color = Color(theme.labelColor), fontSize = 11.sp)
                        }
                    }
                }

                // ── Row 2: Home Row (9 keys) ──────────────────────────────
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.5.dp)
                ) {
                    val r2Keys = if (previewEnglish) {
                        val base = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l")
                        if (previewShifted) base.map { it.uppercase() } else base
                    } else {
                        listOf("এ", "ঐ", "ও", "র", "ত", "থ", "দ", "ধ", "ন")
                    }
                    r2Keys.forEachIndexed { colIdx, ch ->
                        val xRatio = (colIdx + 0.5f) / 9f
                        val border = getKeyBorder(xRatio, false, yRatio = 0.45f)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(28.dp)
                                .clip(keyShape)
                                .background(previewKeyBrush(theme, Color(theme.keyNormalColor)))
                                .then(if (border != null) Modifier.border(border.width, border.brush, keyShape) else Modifier)
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    testInput += ch
                                    if (previewShifted) previewShifted = false
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(ch, color = Color(theme.labelColor), fontSize = 11.sp)
                        }
                    }
                }

                // ── Row 3: Shift, Alpha & Backspace (9 keys) ──────────────
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.5.dp)
                ) {
                    val shiftBorder = getKeyBorder(0f, false, isShiftOrAction = true, yRatio = 0.72f)
                    // Shift (interactive toggle)
                    Box(
                        modifier = Modifier
                            .weight(1.3f)
                            .height(28.dp)
                            .clip(keyShape)
                            .background(
                                if (previewShifted)
                                    androidx.compose.ui.graphics.SolidColor(liveAccentColor)
                                else
                                    previewKeyBrush(theme, Color(theme.keyShiftColor))
                            )
                            .then(if (shiftBorder != null) Modifier.border(shiftBorder.width, shiftBorder.brush, keyShape) else Modifier)
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                previewShifted = !previewShifted
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowUp,
                            contentDescription = "Shift",
                            tint = if (previewShifted) {
                                com.lekhani.android.theme.ThemeContrastUtils.bestForeground(liveAccentColor)
                            } else {
                                Color(theme.labelColor)
                            },
                            modifier = Modifier.size(16.dp),
                        )
                    }

                    val r3Keys = if (previewEnglish) {
                        val base = listOf("z", "x", "c", "v", "b", "n", "m")
                        if (previewShifted) base.map { it.uppercase() } else base
                    } else {
                        listOf("ক", "খ", "গ", "ঘ", "ঙ", "স", "হ")
                    }
                    r3Keys.forEachIndexed { colIdx, ch ->
                        val xRatio = (colIdx + 1.5f) / 9f
                        val border = getKeyBorder(xRatio, false, yRatio = 0.72f)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(28.dp)
                                .clip(keyShape)
                                .background(previewKeyBrush(theme, Color(theme.keyNormalColor)))
                                .then(if (border != null) Modifier.border(border.width, border.brush, keyShape) else Modifier)
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    testInput += ch
                                    if (previewShifted) previewShifted = false
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(ch, color = Color(theme.labelColor), fontSize = 11.sp)
                        }
                    }

                    // Backspace — colored with keyShiftColor, NOT fake neon accent!
                    val bsBorder = getKeyBorder(1f, false, isShiftOrAction = true, yRatio = 0.72f)
                    Box(
                        modifier = Modifier
                            .weight(1.3f)
                            .height(28.dp)
                            .clip(keyShape)
                            .background(previewKeyBrush(theme, Color(theme.keyShiftColor)))
                            .then(if (bsBorder != null) Modifier.border(bsBorder.width, bsBorder.brush, keyShape) else Modifier)
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                if (testInput.isNotEmpty()) testInput = testInput.dropLast(1)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Backspace,
                            contentDescription = "Backspace",
                            tint = Color(theme.labelColor),
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }

                // ── Row 4: Symbols, Hasanta, Space & Enter ────────────────
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.5.dp)
                ) {
                    val symBorder = getKeyBorder(0f, false, isShiftOrAction = true, yRatio = 0.95f)
                    // Symbols switch
                    Box(
                        modifier = Modifier
                            .weight(1.3f)
                            .height(28.dp)
                            .clip(keyShape)
                            .background(previewKeyBrush(theme, Color(theme.keyShiftColor)))
                            .then(if (symBorder != null) Modifier.border(symBorder.width, symBorder.brush, keyShape) else Modifier),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("!#1", color = Color(theme.labelColor).copy(alpha = 0.85f), fontSize = 9.sp)
                    }

                    // Punctuation / Dari
                    val hasantaBorder = getKeyBorder(0.2f, false, yRatio = 0.95f)
                    Box(
                        modifier = Modifier
                            .weight(1.1f)
                            .height(28.dp)
                            .clip(keyShape)
                            .background(previewKeyBrush(theme, Color(theme.keyNormalColor)))
                            .then(if (hasantaBorder != null) Modifier.border(hasantaBorder.width, hasantaBorder.brush, keyShape) else Modifier)
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                testInput += if (previewEnglish) "." else "।"
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (previewEnglish) "." else "।",
                            color = Color(theme.labelColor),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Spacebar
                    val spaceBorder = getKeyBorder(0.5f, true, yRatio = 0.95f)
                    Box(
                        modifier = Modifier
                            .weight(4.2f)
                            .height(28.dp)
                            .clip(keyShape)
                            .background(previewKeyBrush(theme, Color(theme.keySpaceColor)))
                            .then(if (spaceBorder != null) Modifier.border(spaceBorder.width, spaceBorder.brush, keyShape) else Modifier)
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                testInput += " "
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (previewEnglish) "English" else "বাংলা",
                            color = Color(theme.labelColor).copy(alpha = 0.90f),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }

                    // Enter Key — matches KeycapPaintPipeline action accent!
                    val enterBorder = getKeyBorder(1f, true, yRatio = 0.95f)
                    val isCraftEnter = theme.surfaceStyle != com.lekhani.android.theme.KeySurfaceStyle.STANDARD &&
                        theme.surfaceStyle != com.lekhani.android.theme.KeySurfaceStyle.DRAGON_SCALE
                    val enterBg = if (isCraftEnter) {
                        androidx.compose.ui.graphics.SolidColor(
                            if (theme.surfaceStyle == com.lekhani.android.theme.KeySurfaceStyle.FROSTED_GLASS)
                                liveAccentColor.copy(alpha = 0.92f)
                            else
                                liveAccentColor
                        )
                    } else {
                        previewKeyBrush(theme, Color(theme.keyShiftColor))
                    }
                    val enterTint = when {
                        theme.surfaceStyle == com.lekhani.android.theme.KeySurfaceStyle.DRAGON_SCALE -> liveAccentColor
                        isCraftEnter -> com.lekhani.android.theme.ThemeContrastUtils.bestForeground(liveAccentColor)
                        else -> liveAccentColor
                    }
                    Box(
                        modifier = Modifier
                            .weight(1.4f)
                            .height(28.dp)
                            .clip(keyShape)
                            .background(enterBg)
                            .then(if (enterBorder != null) Modifier.border(enterBorder.width, enterBorder.brush, keyShape) else Modifier)
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                testInput += "\n"
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardReturn,
                            contentDescription = "Enter",
                            tint = enterTint,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            } // end Column
        } // end Box
    } // end Card
}
