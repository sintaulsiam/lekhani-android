package com.lekhani.android.ui.voice

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lekhani.android.theme.KeyboardTheme
import com.lekhani.android.voice.VoiceTypingState
import kotlinx.coroutines.flow.StateFlow

private val RecordingRed = Color(0xFFFF453A)

/**
 * Compact inline Voice Typing bar rendered directly inside the 44dp toolbar/candidate strip.
 * Matches the active [KeyboardTheme], uses Material 3 vector icons only (zero emojis),
 * and never pushes the keyboard layout vertically.
 */
@Composable
fun VoiceWaveformOverlay(
    voiceStateFlow: StateFlow<VoiceTypingState>,
    onDone: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    isEnglish: Boolean = false,
    theme: KeyboardTheme? = null,
) {
    val state by voiceStateFlow.collectAsState()
    val isListening = state is VoiceTypingState.Listening

    val bgColor = theme?.let { Color(it.backgroundColor) } ?: Color(0xFF161B22)
    val accentColor = theme?.let { Color(it.accentColor) } ?: Color(0xFF00D4A0)
    val textPrimary = theme?.let { Color(it.labelColor) } ?: Color(0xFFF0F6FC)
    val textSecondary = theme?.let { Color(it.labelDimColor) } ?: Color(0xFF8B949E)
    val buttonBg = theme?.let { Color(it.keyShiftColor) } ?: Color(0xFF21262D)
    val onAccent = if (theme != null && !theme.isDark) Color.White else Color(0xFF090B0E)

    AnimatedVisibility(
        visible = isListening,
        enter = fadeIn(tween(120)),
        exit = fadeOut(tween(100)),
        modifier = modifier,
    ) {
        val listeningState = state as? VoiceTypingState.Listening ?: return@AnimatedVisibility

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .background(bgColor)
                .padding(horizontal = 8.dp)
                .semantics {
                    contentDescription = if (isEnglish) "Voice typing active. Speak now." else "ভয়েস টাইপিং চলছে। কথা বলুন।"
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Cancel button
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(buttonBg)
                    .clickable { onCancel() }
                    .semantics {
                        contentDescription = if (isEnglish) "Cancel voice typing" else "বাতিল করুন"
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = null,
                    tint = textSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }

            // Pulsing indicator + compact RMS waveform
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                PulsingRecordingDot()
                Spacer(Modifier.width(2.dp))
                AudioWaveformBars(rmsLevel = listeningState.rmsLevel, accentColor = accentColor)
            }

            // Single-line live partial transcript
            Text(
                text = if (listeningState.partialTranscript.isNotBlank()) {
                    listeningState.partialTranscript
                } else {
                    if (isEnglish) "Listening..." else "শুনছি..."
                },
                fontSize = 14.sp,
                fontWeight = if (listeningState.partialTranscript.isNotBlank()) FontWeight.Medium else FontWeight.Normal,
                color = if (listeningState.partialTranscript.isNotBlank()) textPrimary else textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )

            // Done / commit button
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(accentColor)
                    .clickable { onDone() }
                    .semantics {
                        contentDescription = if (isEnglish) "Done voice typing" else "সম্পন্ন করুন"
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = onAccent,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun PulsingRecordingDot() {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulseScale",
    )

    Box(
        modifier = Modifier
            .size(8.dp)
            .scale(scale)
            .clip(CircleShape)
            .background(RecordingRed),
    )
}

@Composable
private fun AudioWaveformBars(rmsLevel: Float, accentColor: Color) {
    val weights = listOf(0.45f, 0.85f, 1.0f, 0.72f, 0.42f)
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.height(22.dp),
    ) {
        weights.forEachIndexed { idx, weight ->
            val targetHeightDp = (5f + (rmsLevel * weight * 15f)).coerceIn(5f, 20f)
            val animatedHeight by animateDpAsState(
                targetValue = targetHeightDp.dp,
                animationSpec = tween(durationMillis = 80),
                label = "bar$idx",
            )
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(animatedHeight)
                    .clip(CircleShape)
                    .background(accentColor),
            )
        }
    }
}
