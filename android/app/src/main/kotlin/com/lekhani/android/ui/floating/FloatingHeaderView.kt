package com.lekhani.android.ui.floating

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lekhani.android.theme.KeyboardTheme

/**
 * Material 3 Expressive drag header bar for Floating Keyboard Mode.
 *
 * Provides:
 *  - Full header drag gesture area for smooth 360° repositioning anywhere on screen.
 *  - Centered drag handle pill.
 *  - Quick "Dock / Expand" button to return to standard docked keyboard mode.
 *  - High-contrast visual styling adapted dynamically to the active Lekhani theme.
 */
@Composable
fun FloatingHeaderView(
    theme: KeyboardTheme,
    isEnglish: Boolean,
    onDragDelta: (dx: Float, dy: Float) -> Unit,
    onDragEnd: () -> Unit,
    onDockToStandard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val barBg = Color(theme.backgroundColor)
    val contentColor = if (barBg.luminance() > 0.5f) Color(0xFF1F242D) else Color(0xFFF3F5F8)
    val accentColor = Color(theme.accentColor)
    val view = androidx.compose.ui.platform.LocalView.current
    val isDragging = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(26.dp)
            .background(barBg)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = {
                        isDragging.value = true
                        view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                    },
                    onDragEnd = {
                        isDragging.value = false
                        onDragEnd()
                    },
                    onDragCancel = {
                        isDragging.value = false
                        onDragEnd()
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onDragDelta(dragAmount.x, dragAmount.y)
                    }
                )
            }
            .padding(horizontal = 8.dp),
    ) {
        // Clean centered drag handle pill
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .width(if (isDragging.value) 52.dp else 44.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (isDragging.value) accentColor else contentColor.copy(alpha = 0.48f))
        )

        // Right dock / fullscreen restore action (isolated from drag detector)
        IconButton(
            onClick = {
                view.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                onDockToStandard()
            },
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(26.dp)
        ) {
            Icon(
                imageVector = Icons.Default.FitScreen,
                contentDescription = if (isEnglish) "Dock Keyboard" else "কীবোর্ড ডক করুন",
                tint = contentColor.copy(alpha = 0.86f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
