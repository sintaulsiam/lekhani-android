package com.lekhani.android.ui.candidate

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lekhani.android.data.settings.KeyboardPreferences
import com.lekhani.android.theme.KeyboardTheme
import com.lekhani.android.ui.theme.iconVector

@Composable
internal fun EmojiSearchStrip(
    query: String,
    emojis: List<String>,
    onEmojiClick: (String) -> Unit,
    onBack: () -> Unit,
    onClearQuery: () -> Unit,
    onExitToKeyboard: () -> Unit,
    theme: KeyboardTheme,
    isEnglish: Boolean = false,
) {
    val accentColor = Color(theme.accentColor)
    val labelColor = Color(theme.labelColor)
    val labelDimColor = Color(theme.labelDimColor)
    val keyBg = Color(theme.keyNormalColor)
    val borderColor = Color(theme.keyBorderColor)
    val barBg = Color(theme.keyShiftColor)

    val infiniteTransition = rememberInfiniteTransition(label = "SearchCursorBlink")
    val cursorAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 530, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "CursorAlpha"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(88.dp)
            .background(barBg)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (emojis.isEmpty() && query.isNotBlank()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (isEnglish) "No emojis matching \"$query\""
                        else "\"$query\"-এর জন্য কোনো ইমোজি পাওয়া যায়নি",
                        fontSize = 12.sp,
                        color = labelDimColor,
                    )
                }
            } else {
                val listState = rememberLazyListState()
                LaunchedEffect(query) {
                    listState.scrollToItem(0)
                }
                LazyRow(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp)
                ) {
                    items(emojis, key = { it }) { emoji ->
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(keyBg.copy(alpha = 0.55f))
                                .clickable { onEmojiClick(emoji) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = emoji,
                                fontSize = 22.sp,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
                // Subtle horizontal edge fades so off-screen emojis don't clip harshly.
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxHeight()
                        .width(14.dp)
                        .background(
                            androidx.compose.ui.graphics.Brush.horizontalGradient(
                                colors = listOf(barBg, barBg.copy(alpha = 0f))
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                        .width(18.dp)
                        .background(
                            androidx.compose.ui.graphics.Brush.horizontalGradient(
                                colors = listOf(barBg.copy(alpha = 0f), barBg)
                            )
                        )
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .background(barBg)
                .padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(keyBg)
                    .clickable { onBack() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = if (isEnglish) "Back to emojis" else "ইমোজিতে ফিরে যান",
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .clip(RoundedCornerShape(17.dp))
                    .background(keyBg)
                    .border(1.dp, borderColor.copy(alpha = 0.5f), RoundedCornerShape(17.dp))
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = if (query.isEmpty()) labelDimColor else accentColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                val queryScrollState = rememberScrollState()
                LaunchedEffect(query) {
                    queryScrollState.scrollTo(queryScrollState.maxValue)
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(queryScrollState),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (query.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .height(16.dp)
                                .alpha(cursorAlpha)
                                .background(accentColor, RoundedCornerShape(1.dp))
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = if (isEnglish) "Search emojis..." else "ইমোজি খুঁজুন...",
                            fontSize = 13.sp,
                            color = labelDimColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                        )
                    } else {
                        Text(
                            text = query,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = labelColor,
                            maxLines = 1,
                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .height(16.dp)
                                .alpha(cursorAlpha)
                                .background(accentColor, RoundedCornerShape(1.dp))
                        )
                    }
                }
                if (query.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .clickable { onClearQuery() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Clear",
                            tint = labelDimColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .height(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(keyBg)
                    .clickable { onExitToKeyboard() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "ABC",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = labelColor,
                    modifier = Modifier.padding(horizontal = 10.dp)
                )
            }
        }
    }
}

@Composable
internal fun ToolbarContent(
    tools: List<KeyboardPreferences.ToolbarTool>,
    onToolClick: ((KeyboardPreferences.ToolbarTool) -> Unit)?,
    onOpenToolsMenu: (() -> Unit)?,
    theme: KeyboardTheme,
    isEnglish: Boolean = false,
    isToolsMenuOpen: Boolean = false,
    isPhoneticClassicActive: Boolean = false,
    isPhoneticModeApplicable: Boolean = true,
) {
    val scrollState = rememberScrollState()
    val iconTint = stripForegroundColor(theme).copy(alpha = 0.85f)
    val gridTint = stripAccentColor(theme)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(StripHeight)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(44.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { onOpenToolsMenu?.invoke() }
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(gridTint.copy(alpha = if (isToolsMenuOpen) 0.25f else 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isToolsMenuOpen) Icons.Filled.Close else Icons.Filled.GridView,
                    contentDescription = if (isToolsMenuOpen) {
                        if (isEnglish) "Close tools" else "টুলস বন্ধ করুন"
                    } else {
                        if (isEnglish) "More tools" else "আরও টুলস"
                    },
                    modifier = Modifier.size(19.dp),
                    tint = gridTint
                )
            }
        }

        Spacer(modifier = Modifier.width(4.dp))

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            val totalWidth = maxWidth
            val toolCount = tools.size
            val itemWidth = if (toolCount > 0) totalWidth / toolCount else 48.dp
            // Fit all icons evenly down to 32dp (e.g. Floating mode) before falling back to horizontal scroll.
            val needsScroll = itemWidth < 32.dp

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (needsScroll) Modifier.horizontalScroll(scrollState) else Modifier),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (needsScroll) Arrangement.spacedBy(4.dp) else Arrangement.SpaceEvenly,
            ) {
                for (tool in tools) {
                    val isPhoneticToggle = tool == KeyboardPreferences.ToolbarTool.PHONETIC_MODE
                    val showClassicBadge = isPhoneticToggle && isPhoneticModeApplicable && isPhoneticClassicActive
                    val resolvedIcon = if (isPhoneticToggle && isPhoneticModeApplicable && !isPhoneticClassicActive) {
                        Icons.Filled.AutoAwesome
                    } else {
                        tool.iconVector
                    }
                    val resolvedTint = when {
                        isPhoneticToggle && !isPhoneticModeApplicable -> iconTint.copy(alpha = 0.30f)
                        showClassicBadge -> gridTint
                        else -> iconTint
                    }
                    val resolvedDesc = when {
                        isPhoneticToggle && !isPhoneticModeApplicable ->
                            if (isEnglish) "Classic/Smart (Avro & Lekhani Phonetic only)" else "ক্লাসিক/স্মার্ট (শুধু অভ্র ও লেখনী ফোনেটিক)"
                        isPhoneticToggle && isPhoneticClassicActive ->
                            if (isEnglish) "Classic Mode (tap for Smart)" else "ক্লাসিক মোড (স্মার্ট করতে ট্যাপ করুন)"
                        isPhoneticToggle ->
                            if (isEnglish) "Smart Mode (tap for Classic)" else "স্মার্ট মোড (ক্লাসিক করতে ট্যাপ করুন)"
                        else -> if (isEnglish) tool.titleEnglish else tool.titleBengali
                    }
                    Box(
                        modifier = (if (needsScroll) Modifier.width(44.dp) else Modifier.weight(1f))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onToolClick?.invoke(tool) },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (showClassicBadge) gridTint.copy(alpha = 0.16f) else Color.Transparent
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = resolvedIcon,
                                contentDescription = resolvedDesc,
                                modifier = Modifier.size(20.dp),
                                tint = resolvedTint
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Computes a legible foreground color for icons/text drawn directly on [KeyboardTheme.backgroundColor].
 * Prevents invisible icons on mixed themes (e.g. Typewriter) that pair a light board background
 * with dark keys and light key labels.
 */
internal fun stripForegroundColor(theme: KeyboardTheme): Color {
    val bgLum = Color(theme.resolvedStripBgColor()).luminance()
    val labelColor = Color(theme.resolvedStripTextColor())
    if (theme.stripTextColor == 0 && bgLum > 0.45f && labelColor.luminance() > 0.45f) {
        val keyColor = Color(theme.keyNormalColor)
        return if (keyColor.luminance() < 0.35f) keyColor else Color(0xFF1F2937)
    }
    return labelColor
}

/**
 * Ensures accent-tinted strip icons (e.g. tools grid, back arrow) maintain >= 3:1 contrast
 * against [KeyboardTheme.resolvedStripBgColor].
 */
internal fun stripAccentColor(theme: KeyboardTheme): Color {
    val bgLum = Color(theme.resolvedStripBgColor()).luminance()
    val accent = Color(theme.resolvedStripAccentColor())
    val accLum = accent.luminance()
    val ratio = (maxOf(bgLum, accLum) + 0.05f) / (minOf(bgLum, accLum) + 0.05f)
    return if (ratio >= 3.0f) accent else stripForegroundColor(theme)
}
