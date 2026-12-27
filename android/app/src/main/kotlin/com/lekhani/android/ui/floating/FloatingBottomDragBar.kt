package com.lekhani.android.ui.floating

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.lekhani.android.theme.KeyboardTheme

/**
 * Material 3 Expressive bottom drag bar for Floating Keyboard Mode.
 * Allows effortless one-thumb 360° repositioning from the bottom edge.
 */
@Composable
fun FloatingBottomDragBar(
    theme: KeyboardTheme,
    onDragDelta: (dx: Float, dy: Float) -> Unit,
    onDragEnd: () -> Unit,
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
            .height(18.dp)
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
            .padding(bottom = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(if (isDragging.value) 56.dp else 48.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (isDragging.value) accentColor else contentColor.copy(alpha = 0.44f))
        )
    }
}
