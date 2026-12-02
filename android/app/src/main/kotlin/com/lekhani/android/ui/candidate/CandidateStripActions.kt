package com.lekhani.android.ui.candidate

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lekhani.android.theme.KeyboardTheme

@Composable
internal fun SwipeDeletePreviewStrip(
    state: CandidateStripState.SwipeDeletePreview,
    theme: KeyboardTheme,
    isEnglish: Boolean,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(StripHeight)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(
                onClick = state.onCopy,
                shape = RoundedCornerShape(12.dp),
                color = Color(theme.keyNormalColor),
                border = BorderStroke(1.dp, Color(theme.accentColor).copy(alpha = 0.35f)),
                modifier = Modifier.height(30.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = if (isEnglish) "Copy" else "কপি",
                        tint = Color(theme.accentColor),
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = if (isEnglish) "Copy" else "কপি",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(theme.labelColor),
                    )
                }
            }

            Surface(
                onClick = state.onCut,
                shape = RoundedCornerShape(12.dp),
                color = Color(theme.keyNormalColor),
                border = BorderStroke(1.dp, Color(0xFFFF5252).copy(alpha = 0.35f)),
                modifier = Modifier.height(30.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentCut,
                        contentDescription = if (isEnglish) "Cut" else "কাট",
                        tint = Color(0xFFFF5252),
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = if (isEnglish) "Cut" else "কাট",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(theme.labelColor),
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .weight(1f)
                .padding(start = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End,
        ) {
            Text(
                text = state.previewText,
                style = TextStyle(
                    textDecoration = TextDecoration.LineThrough,
                    color = Color(0xFFFF5252),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.width(6.dp))
            Surface(
                shape = CircleShape,
                color = Color(0x33FF5252),
                modifier = Modifier.size(22.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "-${state.wordCount}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFF5252),
                    )
                }
            }
        }
    }
}

@Composable
internal fun CandidateSelectionStrip(
    state: CandidateStripState.Selection,
    theme: KeyboardTheme,
    isEnglish: Boolean,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(StripHeight)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        SelectionActionButton(
            icon = Icons.Filled.ContentCut,
            label = if (isEnglish) "Cut" else "কাট",
            theme = theme,
            onClick = state.onCut,
        )
        SelectionActionButton(
            icon = Icons.Filled.ContentCopy,
            label = if (isEnglish) "Copy" else "কপি",
            theme = theme,
            onClick = state.onCopy,
        )
        SelectionActionButton(
            icon = Icons.Filled.ContentPaste,
            label = if (isEnglish) "Paste" else "পেস্ট",
            theme = theme,
            onClick = state.onPaste,
        )
        SelectionActionButton(
            icon = Icons.Filled.SelectAll,
            label = if (isEnglish) "Select All" else "সব নির্বাচন",
            theme = theme,
            onClick = state.onSelectAll,
        )
        SelectionActionButton(
            icon = Icons.Filled.Delete,
            label = if (isEnglish) "Delete" else "মুছুন",
            theme = theme,
            isDestructive = true,
            onClick = state.onDelete,
        )
        SelectionActionButton(
            icon = Icons.Filled.Close,
            label = if (isEnglish) "Deselect" else "বাতিল",
            theme = theme,
            onClick = state.onDeselect,
        )
    }
}

@Composable
private fun SelectionActionButton(
    icon: ImageVector,
    label: String,
    theme: KeyboardTheme,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isDestructive: Boolean = false,
) {
    val activeColor = if (isDestructive) Color(0xFFFF5252) else Color(theme.accentColor)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = Color(theme.keyNormalColor),
        border = BorderStroke(1.dp, activeColor.copy(alpha = 0.25f)),
        modifier = modifier
            .height(32.dp)
            .padding(horizontal = 2.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = activeColor,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(theme.labelColor),
            )
        }
    }
}
