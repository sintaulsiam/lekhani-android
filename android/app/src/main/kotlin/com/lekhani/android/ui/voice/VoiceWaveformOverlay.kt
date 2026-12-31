package com.lekhani.android.ui.voice

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lekhani.android.theme.KeyboardTheme
import com.lekhani.android.theme.ThemeContrastUtils
import com.lekhani.android.voice.VoiceTypingState
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.PI
import kotlin.math.sin

private val RecordingRed = Color(0xFFFF453A)

/**
 * Alive, theme-matched inline Voice Typing bar rendered inside the 44dp toolbar/candidate strip.
 * Features a breathing accent glow border, 9-bar staggered equalizer with subtle idle motion,
 * BN/EN chip, live single-line transcript, and polished inline Error recovery pill.
 */
@Composable
fun VoiceWaveformOverlay(
    voiceStateFlow: StateFlow<VoiceTypingState>,
    onDone: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    rmsLevelFlow: StateFlow<Float>? = null,
    isEnglish: Boolean = false,
    languageBadge: String = "BN",
    theme: KeyboardTheme? = null,
    onRetry: (() -> Unit)? = null,
    onDownloadPack: (() -> Unit)? = null,
    onLanguageToggle: (() -> Unit)? = null,
) {
    val state by voiceStateFlow.collectAsState()
    val visible = state is VoiceTypingState.Listening ||
        state is VoiceTypingState.Processing ||
        state is VoiceTypingState.Error

    val bgColor = theme?.let { Color(it.backgroundColor) } ?: Color(0xFF161B22)
    val accentColor = theme?.let { Color(it.accentColor) } ?: Color(0xFF00D4A0)
    val textPrimary = theme?.let { Color(it.labelColor) } ?: Color(0xFFF0F6FC)
    val textSecondary = theme?.let { Color(it.labelDimColor) } ?: Color(0xFF8B949E)
    val buttonBg = theme?.let { Color(it.keyShiftColor) } ?: Color(0xFF21262D)
    val onAccent = ThemeContrastUtils.bestForeground(accentColor)

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(130)),
        exit = fadeOut(tween(100)),
        modifier = modifier,
    ) {
        when (val current = state) {
            is VoiceTypingState.Listening -> {
                val pulseTransition = rememberInfiniteTransition(label = "voiceAlive")
                // Keep animated State objects unread in composition; sample only inside draw phase (AGENTS.md §7.4).
                val glowAlphaState = pulseTransition.animateFloat(
                    initialValue = 0.35f,
                    targetValue = 0.88f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(950, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse,
                    ),
                    label = "glowAlpha",
                )
                val wavePhaseState = pulseTransition.animateFloat(
                    initialValue = 0f,
                    targetValue = (2.0 * PI).toFloat(),
                    animationSpec = infiniteRepeatable(
                        animation = tween(1100),
                        repeatMode = RepeatMode.Restart,
                    ),
                    label = "wavePhase",
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .background(bgColor)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .semantics {
                            contentDescription = if (isEnglish) "Voice typing active. Speak now." else "ভয়েস টাইপিং চলছে। কথা বলুন।"
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Single-button breathing live pill (smooth flat tint — avoids harsh 8-bit gradient banding)
                    val pillFillColor = Color(
                        androidx.core.graphics.ColorUtils.blendARGB(
                            theme?.keyShiftColor ?: 0xFF21262D.toInt(),
                            theme?.accentColor ?: 0xFF00D4A0.toInt(),
                            0.12f,
                        )
                    )
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(17.dp))
                            .background(pillFillColor)
                            .drawWithContent {
                                drawContent()
                                val strokePx = 1.2.dp.toPx()
                                val inset = strokePx * 0.5f
                                val r = (size.height - strokePx) * 0.5f
                                drawRoundRect(
                                    color = accentColor.copy(alpha = glowAlphaState.value),
                                    topLeft = Offset(inset, inset),
                                    size = Size(size.width - strokePx, size.height - strokePx),
                                    cornerRadius = CornerRadius(r, r),
                                    style = Stroke(width = strokePx),
                                )
                            }
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = accentColor.copy(alpha = 0.22f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .then(
                                    if (onLanguageToggle != null) {
                                        Modifier.clickable { onLanguageToggle() }
                                    } else {
                                        Modifier
                                    }
                                ),
                        ) {
                            Text(
                                text = languageBadge,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = accentColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                        AudioWaveformBars(
                            fallbackRmsLevel = current.rmsLevel,
                            rmsLevelFlow = rmsLevelFlow,
                            wavePhaseProvider = { wavePhaseState.value },
                            accentColor = accentColor,
                        )
                        Spacer(Modifier.width(1.dp))
                        Text(
                            text = if (current.partialTranscript.isNotBlank()) {
                                tailPreview(current.partialTranscript)
                            } else {
                                if (isEnglish) "Listening..." else "শুনছি..."
                            },
                            fontSize = 13.5.sp,
                            fontWeight = if (current.partialTranscript.isNotBlank()) FontWeight.Medium else FontWeight.Normal,
                            color = if (current.partialTranscript.isNotBlank()) textPrimary else textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    // Single glowing Voice / Mic button — tap to stop & commit
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                            .drawWithContent {
                                drawContent()
                                val strokePx = 1.5.dp.toPx()
                                drawCircle(
                                    color = accentColor.copy(alpha = (glowAlphaState.value * 0.65f).coerceIn(0.2f, 0.7f)),
                                    radius = (size.minDimension - strokePx) * 0.5f,
                                    style = Stroke(width = strokePx),
                                )
                            }
                            .clickable { onDone() }
                            .semantics {
                                contentDescription = if (isEnglish) "Stop voice typing" else "ভয়েস টাইপিং বন্ধ করুন"
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = null,
                            tint = onAccent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            is VoiceTypingState.Processing -> {
                val pillFillColor = Color(
                    androidx.core.graphics.ColorUtils.blendARGB(
                        theme?.keyShiftColor ?: 0xFF21262D.toInt(),
                        theme?.accentColor ?: 0xFF00D4A0.toInt(),
                        0.12f,
                    )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .background(bgColor)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .semantics {
                            contentDescription = if (isEnglish) "Finalizing voice transcript" else "ভয়েস লেখা সম্পন্ন হচ্ছে"
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Keep the exact same pill geometry + right Mic button as Listening so pauses never jump.
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(17.dp))
                            .background(pillFillColor)
                            .border(
                                width = 1.2.dp,
                                color = accentColor.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(17.dp),
                            )
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = accentColor.copy(alpha = 0.22f),
                        ) {
                            Text(
                                text = languageBadge,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = accentColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = accentColor,
                            trackColor = accentColor.copy(alpha = 0.18f),
                        )
                        Spacer(Modifier.width(1.dp))
                        Text(
                            text = if (current.partialTranscript.isNotBlank()) {
                                tailPreview(current.partialTranscript)
                            } else {
                                if (isEnglish) "Processing..." else "প্রক্রিয়াকরণ হচ্ছে..."
                            },
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (current.partialTranscript.isNotBlank()) textPrimary else textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                            .clickable { onCancel() }
                            .semantics {
                                contentDescription = if (isEnglish) "Stop voice typing" else "ভয়েস টাইপিং বন্ধ করুন"
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = null,
                            tint = onAccent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            is VoiceTypingState.Error -> {
                val isPackMissing = current.message.contains("pack", ignoreCase = true) ||
                    current.message.contains("unavailable", ignoreCase = true) ||
                    current.message.contains("প্যাক") ||
                    current.message.contains("পাওয়া যাচ্ছে না")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .background(bgColor)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(buttonBg)
                            .clickable { onCancel() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            tint = textSecondary,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(17.dp))
                            .background(buttonBg.copy(alpha = 0.72f))
                            .border(1.dp, RecordingRed.copy(alpha = 0.36f), RoundedCornerShape(17.dp))
                            .padding(start = 8.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(RecordingRed.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MicOff,
                                contentDescription = null,
                                tint = RecordingRed,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                        Text(
                            text = current.message,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        val actionClick = if (isPackMissing && onDownloadPack != null) onDownloadPack else onRetry
                        if (actionClick != null) {
                            Surface(
                                onClick = actionClick,
                                shape = CircleShape,
                                color = accentColor.copy(alpha = 0.20f),
                                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = if (isPackMissing) Icons.Rounded.Download else Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        tint = accentColor,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(
                                        text = if (isPackMissing) {
                                            if (isEnglish) "Pack" else "প্যাক"
                                        } else {
                                            if (isEnglish) "Retry" else "আবার"
                                        },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = accentColor,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            else -> Unit
        }
    }
}

private const val CHIP_PREVIEW_MAX_CHARS = 34

/**
 * Tail-anchors long live transcripts so the user always sees the newest spoken words
 * inside the narrow toolbar pill instead of clipping them behind a trailing ellipsis.
 */
private fun tailPreview(text: String): String {
    val trimmed = text.trim()
    if (trimmed.length <= CHIP_PREVIEW_MAX_CHARS) return trimmed
    val slice = trimmed.takeLast(CHIP_PREVIEW_MAX_CHARS)
    val wordStart = slice.indexOf(' ')
    val cleanTail = if (wordStart in 1 until slice.lastIndex) slice.substring(wordStart + 1) else slice
    return "…$cleanTail"
}

@Composable
private fun AudioWaveformBars(
    fallbackRmsLevel: Float,
    rmsLevelFlow: StateFlow<Float>?,
    wavePhaseProvider: () -> Float,
    accentColor: Color,
) {
    val barCount = 9
    // Keep rmsLevel in a MutableFloatState unread during composition so 20Hz audio energy updates
    // only invalidate the Canvas draw phase (zero Compose tree recomposition).
    val rmsState = remember { mutableFloatStateOf(fallbackRmsLevel) }
    LaunchedEffect(rmsLevelFlow, fallbackRmsLevel) {
        if (rmsLevelFlow == null) {
            rmsState.floatValue = fallbackRmsLevel
        } else {
            rmsLevelFlow.collect { level ->
                rmsState.floatValue = level
            }
        }
    }
    Canvas(
        modifier = Modifier
            .width(36.dp)
            .height(20.dp),
    ) {
        val wavePhase = wavePhaseProvider()
        val rmsLevel = rmsState.floatValue
        val barWidthPx = 2.2.dp.toPx()
        val gapPx = 2.dp.toPx()
        val totalWidth = barCount * barWidthPx + (barCount - 1) * gapPx
        val startX = (size.width - totalWidth) * 0.5f
        val minBarH = 4.dp.toPx()
        val maxBarH = size.height - 1.dp.toPx()
        val cornerRadius = CornerRadius(barWidthPx * 0.5f, barWidthPx * 0.5f)
        val energy = (rmsLevel * 1.15f).coerceIn(0.18f, 1f)

        for (idx in 0 until barCount) {
            val wave = ((sin(wavePhase + idx * 0.72f) + 1f) * 0.5f)
            val barH = (minBarH + wave * energy * (maxBarH - minBarH)).coerceIn(minBarH, maxBarH)
            val left = startX + idx * (barWidthPx + gapPx)
            val top = (size.height - barH) * 0.5f
            drawRoundRect(
                color = accentColor.copy(alpha = (0.55f + wave * 0.45f).coerceIn(0.55f, 1f)),
                topLeft = Offset(left, top),
                size = Size(barWidthPx, barH),
                cornerRadius = cornerRadius,
            )
        }
    }
}
