package com.lekhani.android.ui.candidate

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextDecoration
import com.lekhani.android.ui.theme.iconVector
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lekhani.android.data.settings.KeyboardPreferences
import com.lekhani.android.theme.KeyboardTheme
import com.lekhani.android.theme.ThemeChromaUtils
import com.lekhani.android.theme.ThemeRegistry
import kotlinx.coroutines.flow.StateFlow

// ── Design tokens ─────────────────────────────────────────────────────────────

private val StripBackground   = Color(0xFF0D1117)
private val PrimaryPillBg     = Color(0xFF00D4A0)       // teal — matches home row accent
private val PrimaryPillText   = Color(0xFF000000)
private val SecondaryText     = Color(0xFFB0B8CC)
private val DimText           = Color(0xFF606880)
private val BadgeBg           = Color(0xFF1A2540)
private val BadgeText         = Color(0xFF00AAFF)
private val DividerColor      = Color(0xFF1E2840)
private val BlacklistFlash    = Color(0x66FF4444)

internal val StripHeight       = 44.dp
private val PrimaryPillHPad   = 16.dp
private val PrimaryPillVPad   = 6.dp
private val CornerRadius      = 20.dp
private val BadgeCorner       = 6.dp
private val ItemSpacing       = 8.dp

// ── Public composable ─────────────────────────────────────────────────────────

/**
 * CandidateStripView
 * The horizontal candidate suggestion strip rendered above the keyboard canvas.
 *
 * Features (FEATURES.md §2, ROADMAP.md Phase 4 & Phase 10):
 *   ✅ Fluid slide-in / slide-out animation (spring physics)
 *   ✅ Centre-pinned primary candidate with glowing theme-accent pill
 *   ✅ Homophone disambiguation badge (*পড়া* vs *পরা*)
 *   ✅ Long-press to blacklist a candidate
 *   ✅ Customizable Quick Toolbar when idle (Emoji, Voice, Clipboard, Theme, Settings)
 *   ✅ TalkBack accessibility (WCAG 2.1 — contentDescription on each pill)
 *
 * @param stateFlow         Hot [StateFlow] of [CandidateStripState] from the IME service
 * @param onCandidateClick  Called when the user taps a candidate
 * @param onBlacklist       Called when the user long-presses a candidate
 * @param theme             Active [KeyboardTheme]
 * @param activeTools       List of enabled [KeyboardPreferences.ToolbarTool]
 * @param onToolClick       Callback when a quick tool icon is tapped
 */
@Composable
fun CandidateStripView(
    stateFlow: StateFlow<CandidateStripState>,
    onCandidateClick: (String) -> Unit,
    onBlacklist: (String) -> Unit,
    theme: KeyboardTheme = ThemeRegistry.THEME_FLOW_TEAL,
    activeTools: List<KeyboardPreferences.ToolbarTool> = KeyboardPreferences.DEFAULT_TOOL_LIST,
    isEnglish: Boolean = false,
    isToolsMenuOpen: Boolean = false,
    isPhoneticClassicActive: Boolean = false,
    isPhoneticModeApplicable: Boolean = true,
    onToolClick: ((KeyboardPreferences.ToolbarTool) -> Unit)? = null,
    onOpenToolsMenu: (() -> Unit)? = null,
    onEmojiSearchClose: (() -> Unit)? = null,
    onEmojiSearchClear: (() -> Unit)? = null,
    onEmojiSearchExitToKeyboard: (() -> Unit)? = null,
    onUndoClick: ((UndoInfo) -> Unit)? = null,
    onGetVerbParadigm: ((String) -> List<String>)? = null,
    onLpsChipClick: ((Int, String) -> Unit)? = null,
) {
    val state by stateFlow.collectAsState()
    val hasItems = state is CandidateStripState.Candidates && !isToolsMenuOpen
    var showToolbarOverride by remember { mutableStateOf(false) }
    var activeVerbParadigm by remember { mutableStateOf<Pair<String, List<String>>?>(null) }

    val currentTopCandidate = (state as? CandidateStripState.Candidates)?.items?.firstOrNull()?.text
    var lastCandidateText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(currentTopCandidate, hasItems) {
        if (!hasItems || (currentTopCandidate != null && currentTopCandidate != lastCandidateText)) {
            showToolbarOverride = false
            activeVerbParadigm = null
        }
        lastCandidateText = currentTopCandidate
    }

    val isEmojiSearch = state is CandidateStripState.EmojiSearch
    val targetStripHeight = if (isEmojiSearch) 88.dp else StripHeight
    val animatedStripHeight by animateDpAsState(
        targetValue = targetStripHeight,
        animationSpec = tween(120),
        label = "StripHeightAnim"
    )

    val stripBgColor = Color(theme.resolvedStripBgColor())
    val stripHairlineColor = Color(theme.resolvedStripTextColor()).copy(alpha = 0.14f)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(animatedStripHeight)
            .background(stripBgColor)
            .drawBehind {
                if (!theme.stripShowHairline) return@drawBehind
                val stroke = (0.75.dp.toPx()).coerceAtLeast(1f)
                val y = size.height - stroke * 0.5f
                drawLine(
                    color = stripHairlineColor,
                    start = androidx.compose.ui.geometry.Offset(0f, y),
                    end = androidx.compose.ui.geometry.Offset(size.width, y),
                    strokeWidth = stroke,
                )
            },
    ) {
        val mode = CandidateStripMode.resolve(
            state = state,
            hasItems = hasItems,
            isToolsMenuOpen = isToolsMenuOpen,
            showToolbarOverride = showToolbarOverride,
        )

        AnimatedContent(
            targetState = mode,
            transitionSpec = {
                // Only animate when actually switching between major modes (toolbar ⇔ candidates).
                // When updating candidates list within the same mode, use a fast cross-fade
                // so the strip never visually collapses between keystrokes.
                if (initialState is CandidateStripMode.Candidates && targetState is CandidateStripMode.Candidates) {
                    fadeIn(animationSpec = tween(40)) togetherWith fadeOut(animationSpec = tween(40))
                } else {
                    fadeIn(animationSpec = tween(80)) togetherWith fadeOut(animationSpec = tween(80))
                }
            },
            label = "CandidateStripModeTransition"
        ) { currentMode ->
            when (currentMode) {
                is CandidateStripMode.EmojiSearch -> {
                    EmojiSearchStrip(
                        query = currentMode.search.query,
                        emojis = currentMode.search.emojis,
                        onEmojiClick = onCandidateClick,
                        onBack = { onEmojiSearchClose?.invoke() },
                        onClearQuery = { onEmojiSearchClear?.invoke() },
                        onExitToKeyboard = { onEmojiSearchExitToKeyboard?.invoke() },
                        theme = theme,
                        isEnglish = isEnglish,
                    )
                }
                is CandidateStripMode.Candidates -> {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Persistent toolbar expand button on far left (matches CandidateStripCanvasView)
                        Box(
                            modifier = Modifier
                                .width(40.dp)
                                .height(StripHeight)
                                .clickable { showToolbarOverride = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(27.dp)
                                    .clip(CircleShape)
                                    .background(stripForegroundColor(theme).copy(alpha = 0.08f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = if (isEnglish) "Show Toolbar" else "টুলবার প্রদর্শন",
                                    tint = stripForegroundColor(theme).copy(alpha = 0.87f),
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }

                        currentMode.candidates.undoInfo?.let { undo: UndoInfo ->
                            UndoChip(
                                undoInfo = undo,
                                onUndoClick = { onUndoClick?.invoke(undo) },
                                theme = theme,
                                isEnglish = isEnglish,
                            )
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            val activeParadigm = activeVerbParadigm
                            if (activeParadigm != null) {
                                VerbParadigmStrip(
                                    baseVerb = activeParadigm.first,
                                    paradigm = activeParadigm.second,
                                    onSelect = { choice ->
                                        activeVerbParadigm = null
                                        onCandidateClick(choice)
                                    },
                                    onDismiss = { activeVerbParadigm = null },
                                    theme = theme,
                                    isEnglish = isEnglish,
                                )
                            } else {
                                StripContent(
                                    items = currentMode.candidates.items,
                                    onCandidateClick = onCandidateClick,
                                    onBlacklist = onBlacklist,
                                    onFlickUp = { word ->
                                        val p = onGetVerbParadigm?.invoke(word)
                                        if (!p.isNullOrEmpty() && p.size > 1) {
                                            activeVerbParadigm = Pair(word, p)
                                        }
                                    },
                                    theme = theme,
                                    isEnglish = isEnglish,
                                )
                            }
                        }

                        if (currentMode.candidates.lpsChips.isNotEmpty()) {
                            LpsChipsGroup(
                                chips = currentMode.candidates.lpsChips,
                                candidates = currentMode.candidates.items,
                                onCandidateClick = onCandidateClick,
                                onLpsChipClick = onLpsChipClick,
                                theme = theme,
                                isEnglish = isEnglish,
                            )
                        }
                    }
                }
                is CandidateStripMode.Undo -> {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        UndoChip(
                            undoInfo = currentMode.undo.undoInfo,
                            onUndoClick = { onUndoClick?.invoke(currentMode.undo.undoInfo) },
                            theme = theme,
                            isEnglish = isEnglish,
                        )

                        Box(modifier = Modifier.weight(1f)) {
                            ToolbarContent(
                                tools = activeTools,
                                onToolClick = onToolClick,
                                onOpenToolsMenu = onOpenToolsMenu,
                                theme = theme,
                                isEnglish = isEnglish,
                                isToolsMenuOpen = isToolsMenuOpen,
                                isPhoneticClassicActive = isPhoneticClassicActive,
                                isPhoneticModeApplicable = isPhoneticModeApplicable,
                            )
                        }
                    }
                }
                is CandidateStripMode.QuickChip -> {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(StripHeight)
                                .clip(CircleShape)
                                .clickable { showToolbarOverride = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = if (isEnglish) "Show Toolbar" else "টুলবার প্রদর্শন",
                                tint = stripForegroundColor(theme).copy(alpha = 0.7f),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Spacer(Modifier.width(6.dp))
                        QuickChipPill(
                            chip = currentMode.chip,
                            onClick = { onCandidateClick(currentMode.chip.pasteText) },
                            theme = theme,
                        )
                    }
                }
                is CandidateStripMode.SwipeDeletePreview -> {
                    SwipeDeletePreviewStrip(
                        state = currentMode.preview,
                        theme = theme,
                        isEnglish = isEnglish,
                    )
                }
                is CandidateStripMode.Selection -> {
                    CandidateSelectionStrip(
                        state = currentMode.selection,
                        theme = theme,
                        isEnglish = isEnglish,
                    )
                }
                is CandidateStripMode.Notice -> {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            if (currentMode.notice.icon != null) {
                                Icon(
                                    imageVector = currentMode.notice.icon,
                                    contentDescription = null,
                                    tint = stripAccentColor(theme),
                                    modifier = Modifier
                                        .size(18.dp)
                                        .padding(end = 8.dp)
                                )
                            }
                            Text(
                                text = currentMode.notice.message,
                                color = Color(theme.labelColor),
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .clickable { currentMode.notice.onDismiss() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = if (isEnglish) "Dismiss" else "বাতিল করুন",
                                tint = Color(theme.labelDimColor),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                is CandidateStripMode.RetroCorrection -> {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(StripHeight)
                                .clip(CircleShape)
                                .clickable { showToolbarOverride = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = if (isEnglish) "Show Toolbar" else "টুলবার প্রদর্শন",
                                tint = stripForegroundColor(theme).copy(alpha = 0.7f),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Spacer(Modifier.width(6.dp))
                        RetroCorrectionPill(
                            chip = currentMode.chip,
                            onClick = currentMode.chip.onApply,
                            theme = theme,
                            isEnglish = isEnglish,
                        )
                    }
                }
                CandidateStripMode.Toolbar -> {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (hasItems && !isToolsMenuOpen) {
                            // Collapse toolbar button back to candidates
                            Box(
                                modifier = Modifier
                                    .size(StripHeight)
                                    .clip(CircleShape)
                                    .clickable { showToolbarOverride = false },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = if (isEnglish) "Show Candidates" else "পরামর্শ প্রদর্শন",
                                    tint = stripAccentColor(theme),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            ToolbarContent(
                                tools = activeTools,
                                onToolClick = onToolClick,
                                onOpenToolsMenu = onOpenToolsMenu,
                                theme = theme,
                                isEnglish = isEnglish,
                                isToolsMenuOpen = isToolsMenuOpen,
                                isPhoneticClassicActive = isPhoneticClassicActive,
                                isPhoneticModeApplicable = isPhoneticModeApplicable,
                            )
                        }
                    }
                }
            }
        }
    }
}


// ── Internal composables (EmojiSearchStrip/ToolbarContent in CandidateStripOverlays.kt) ──

/**
 * 3-Tier Sociolinguistic Verb Paradigm Disambiguation Strip.
 * Triggered on gestural micro-flick upward over a candidate pill.
 */
@Composable
private fun VerbParadigmStrip(
    baseVerb: String,
    paradigm: List<String>,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
    theme: KeyboardTheme,
    isEnglish: Boolean = false,
) {
    val scrollState = rememberScrollState()
    val accentColor = Color(theme.accentColor)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(StripHeight)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Dismiss / back button
        Box(
            modifier = Modifier
                .size(StripHeight)
                .clip(CircleShape)
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = if (isEnglish) "Back" else "ফিরে যান",
                tint = accentColor,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(Modifier.width(4.dp))

        // Title badge / indicator
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = accentColor.copy(alpha = 0.15f),
            modifier = Modifier.height(28.dp),
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isEnglish) "Honorifics" else "ক্রিয়ার রূপ",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                )
            }
        }

        Spacer(Modifier.width(6.dp))

        // Horizontal list of paradigm options
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(scrollState),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val registerHints = if (isEnglish) {
                listOf("Formal", "Familiar", "Intimate")
            } else {
                listOf("আপনি", "তুমি", "তুই")
            }

            paradigm.forEachIndexed { index, verbOption ->
                val hint = registerHints.getOrNull(index)
                val isCurrent = (verbOption == baseVerb)

                Surface(
                    onClick = { onSelect(verbOption) },
                    shape = RoundedCornerShape(16.dp),
                    color = if (isCurrent) accentColor.copy(alpha = 0.22f) else Color(theme.keyNormalColor),
                    border = BorderStroke(
                        1.dp,
                        if (isCurrent) accentColor.copy(alpha = 0.8f) else Color(theme.labelColor).copy(alpha = 0.2f)
                    ),
                    modifier = Modifier.height(34.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = verbOption,
                            fontSize = 15.sp,
                            fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isCurrent) (if (theme.isDark) Color(0xFFFFFFFF) else Color(0xFF000000)) else Color(theme.labelColor),
                        )
                        if (hint != null) {
                            Text(
                                text = "($hint)",
                                fontSize = 11.sp,
                                color = accentColor.copy(alpha = 0.85f),
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StripContent(
    items: List<CandidateItem>,
    onCandidateClick: (String) -> Unit,
    onBlacklist: (String) -> Unit,
    onFlickUp: ((String) -> Unit)? = null,
    theme: KeyboardTheme,
    isEnglish: Boolean = false,
) {
    val scrollState = rememberScrollState()
    // Only reset scroll when the PRIMARY candidate changes (new word being typed),
    // not on every keystroke that updates secondary candidates — avoids scroll jitter.
    val primaryKey = items.firstOrNull()?.text
    LaunchedEffect(primaryKey) {
        scrollState.scrollTo(0)
    }

    val stripBg = Color(theme.resolvedStripBgColor())
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(StripHeight)
            .background(stripBg),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .horizontalScroll(scrollState)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ItemSpacing),
        ) {
            items.forEachIndexed { idx, item ->
                if (idx > 0 && theme.stripShowDividers && !item.isPrimary && !items[idx - 1].isPrimary) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(18.dp)
                            .background(Color(theme.resolvedStripTextColor()).copy(alpha = 0.14f))
                    )
                }
                CandidatePill(
                    item = item,
                    onClick = { onCandidateClick(item.text) },
                    onLongClick = { onBlacklist(item.text) },
                    onFlickUp = { onFlickUp?.invoke(item.text) },
                    theme = theme,
                    isEnglish = isEnglish,
                )
            }
        }

        // Fade-out edges to hint at horizontal scroll
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(24.dp)
                .height(StripHeight)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, stripBg)
                    )
                )
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CandidatePill(
    item: CandidateItem,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onFlickUp: (() -> Unit)? = null,
    theme: KeyboardTheme,
    isEnglish: Boolean = false,
) {
    var isFlashingBlacklist by remember { mutableStateOf(false) }
    val pillAlpha by animateFloatAsState(
        targetValue = if (isFlashingBlacklist) 0.3f else 1f,
        animationSpec = tween(200),
        label = "pillAlpha",
    )

    val semanticDesc = buildString {
        append(item.text)
        if (item.isPrimary) {
            append(if (isEnglish) ", primary suggestion" else ", প্রধান পরামর্শ")
        }
        if (item.homophones != null) {
            append(
                if (isEnglish) ", tap to distinguish from ${item.homophones}"
                else ", ${item.homophones} থেকে আলাদা করতে ট্যাপ করুন"
            )
        }
        append(
            if (isEnglish) ", long-press to remove from suggestions"
            else ", পরামর্শ থেকে সরাতে চেপে ধরে রাখুন"
        )
    }

    val isContinuousChroma = theme.isRgbChroma && theme.chromaMode != com.lekhani.android.theme.ChromaMode.REACTIVE_RIPPLE
    val useChromaDraw = isContinuousChroma && item.isPrimary
    val chromaPhaseState = if (useChromaDraw) {
        val duration = ThemeChromaUtils.getCycleDuration(theme.chromaMode).toInt()
        val infiniteTransition = rememberInfiniteTransition(label = "PillChroma")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = duration, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "PillChromaPhase"
        )
    } else null

    val primaryBg = Color(theme.resolvedStripAccentColor())
    val stripBgResolved = Color(theme.resolvedStripBgColor())
    val stripBgLum = (stripBgResolved.red * 0.299f + stripBgResolved.green * 0.587f + stripBgResolved.blue * 0.114f)
    val stripStyle = theme.stripStyle

    // Blend secondary pills with keycap background of active theme
    val secondaryBg = if (stripStyle == com.lekhani.android.theme.StripStyle.FLAT ||
        stripStyle == com.lekhani.android.theme.StripStyle.UNDERLINE
    ) {
        Color.Transparent
    } else {
        Color(theme.keyNormalColor)
    }
    val normalText = Color(theme.resolvedStripTextColor())

    val pillBorder = when {
        useChromaDraw -> null
        item.isVerbatimPreview -> BorderStroke(1.dp, normalText.copy(alpha = 0.28f))
        item.isPrimary && (stripStyle == com.lekhani.android.theme.StripStyle.PILL ||
            stripStyle == com.lekhani.android.theme.StripStyle.OUTLINE) ->
            BorderStroke(1.2.dp, primaryBg.copy(alpha = 0.80f))
        else -> null
    }

    val pillBg = when {
        useChromaDraw -> Color.Transparent
        item.isPrimary && stripStyle == com.lekhani.android.theme.StripStyle.PILL -> primaryBg.copy(alpha = 0.18f)
        item.isPrimary -> Color.Transparent
        else -> secondaryBg
    }

    val itemTextColor = when {
        useChromaDraw -> if (stripBgLum < 0.5f) Color(0xFFFFFFFF) else Color(0xFF000000)
        item.isPrimary && stripStyle == com.lekhani.android.theme.StripStyle.PILL ->
            if (stripBgLum < 0.5f) Color(0xFFFFFFFF) else Color(0xFF000000)
        item.isPrimary -> normalText
        item.isVerbatimPreview -> normalText.copy(alpha = 0.88f)
        else -> normalText
    }

    Box(
        modifier = Modifier
            .semantics { contentDescription = semanticDesc }
            .alpha(pillAlpha)
            .height(34.dp)
            .clip(RoundedCornerShape(17.dp))
            .then(
                if (item.isPrimary && !useChromaDraw && stripStyle == com.lekhani.android.theme.StripStyle.UNDERLINE) {
                    Modifier.drawBehind {
                        val barW = size.width * 0.62f
                        val barH = 2.5.dp.toPx()
                        val left = (size.width - barW) * 0.5f
                        drawRoundRect(
                            color = primaryBg,
                            topLeft = androidx.compose.ui.geometry.Offset(left, size.height - barH - 2.dp.toPx()),
                            size = androidx.compose.ui.geometry.Size(barW, barH),
                            cornerRadius = CornerRadius(barH * 0.5f, barH * 0.5f),
                        )
                    }
                } else Modifier
            )
            .then(
                if (chromaPhaseState != null) {
                    Modifier.drawBehind {
                        val liveColor = Color(
                            ThemeChromaUtils.getColorAtPhase(
                                theme.chromaMode,
                                chromaPhaseState.value,
                                0.5f,
                            )
                        )
                        val radius = CornerRadius(17.dp.toPx(), 17.dp.toPx())
                        drawRoundRect(color = liveColor, cornerRadius = radius)
                        drawRoundRect(
                            color = liveColor.copy(alpha = 0.85f),
                            cornerRadius = radius,
                            style = Stroke(width = 1.2.dp.toPx()),
                        )
                    }
                } else {
                    val borderMod = if (pillBorder != null) {
                        Modifier.border(pillBorder, RoundedCornerShape(17.dp))
                    } else {
                        Modifier
                    }
                    borderMod.background(pillBg)
                }
            )
            .draggable(
                state = rememberDraggableState { },
                orientation = Orientation.Vertical,
                onDragStopped = { velocity ->
                    if (velocity < -100f) {
                        onFlickUp?.invoke()
                    }
                }
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    if (!item.isVerbatimPreview) {
                        isFlashingBlacklist = true
                        onLongClick()
                    }
                },
            )
            .padding(horizontal = if (item.isEmoji) 10.dp else if (item.isPrimary) 16.dp else if (item.isVerbatimPreview) 12.dp else 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.offset(y = (-1.0).dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            val displayText = com.lekhani.android.model.BengaliDiacriticsFormatter.formatForDisplay(item.text)
            Text(
                text = displayText,
                fontSize = if (item.isEmoji) 18.sp else if (item.isVerbatimPreview) 14.sp else 15.sp,
                fontWeight = if (item.isPrimary) FontWeight.SemiBold else FontWeight.Normal,
                color = itemTextColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(
                    lineHeight = if (item.isEmoji) 20.sp else 18.sp,
                    platformStyle = PlatformTextStyle(
                        includeFontPadding = false
                    ),
                    lineHeightStyle = LineHeightStyle(
                        alignment = LineHeightStyle.Alignment.Center,
                        trim = LineHeightStyle.Trim.Both
                    )
                )
            )
            // Homophone disambiguation badge
            if (item.homophones != null) {
                Spacer(Modifier.width(4.dp))
                HomophoneBadge(
                    alternate = item.homophones,
                    domainHint = item.domainHint,
                    isTopicWinner = item.isTopicWinner,
                    theme = theme,
                )
            }
            // Verb honorific paradigm flick indicator
            if (item.hasVerbParadigm) {
                Spacer(Modifier.width(2.dp))
                val infiniteTransition = rememberInfiniteTransition(label = "VerbFlickBounce")
                val bounceOffset by infiniteTransition.animateFloat(
                    initialValue = 0f,
                    targetValue = -2.5f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 650, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "VerbFlickBounceOffset"
                )
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowUp,
                    contentDescription = if (isEnglish) "Verb honorific paradigm available on flick up" else "উপরে স্লাইড করে ক্রিয়ার রূপ দেখুন",
                    tint = if (useChromaDraw || item.isPrimary) itemTextColor.copy(alpha = 0.85f) else primaryBg.copy(alpha = 0.90f),
                    modifier = Modifier
                        .size(12.dp)
                        .graphicsLayer { translationY = bounceOffset.dp.toPx() }
                )
            }
        }
    }
}

@Composable
private fun QuickChipPill(
    chip: CandidateStripState.QuickChip,
    onClick: () -> Unit,
    theme: KeyboardTheme,
) {
    val accentColor = Color(theme.accentColor)
    val keyBg = Color(theme.keyNormalColor)
    val labelColor = Color(theme.labelColor)

    Box(
        modifier = Modifier
            .height(34.dp)
            .clip(RoundedCornerShape(17.dp))
            .background(keyBg)
            .border(1.dp, accentColor.copy(alpha = 0.5f), RoundedCornerShape(17.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            val chipIcon = when (chip.chipType) {
                com.lekhani.android.data.smart.SmartAssistant.QuickChipType.OTP -> Icons.Filled.Lock
                com.lekhani.android.data.smart.SmartAssistant.QuickChipType.URL -> Icons.Filled.Link
                com.lekhani.android.data.smart.SmartAssistant.QuickChipType.EMAIL -> Icons.Filled.Email
                com.lekhani.android.data.smart.SmartAssistant.QuickChipType.PHONE -> Icons.Filled.Phone
                com.lekhani.android.data.smart.SmartAssistant.QuickChipType.RECENT -> Icons.Filled.ContentPaste
            }
            Icon(
                imageVector = chipIcon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = chip.label,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun RetroCorrectionPill(
    chip: CandidateStripState.RetroCorrectionChip,
    onClick: () -> Unit,
    theme: KeyboardTheme,
    isEnglish: Boolean = false,
) {
    val accentColor = Color(theme.accentColor)
    val keyBg = Color(theme.keyNormalColor)
    val labelColor = Color(theme.labelColor)

    Box(
        modifier = Modifier
            .height(34.dp)
            .clip(RoundedCornerShape(17.dp))
            .background(keyBg)
            .border(1.dp, accentColor.copy(alpha = 0.6f), RoundedCornerShape(17.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = if (isEnglish) "Retro Correction" else "সংশোধন",
                tint = accentColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = chip.replacementWord,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (chip.reason.isNotEmpty()) {
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "(${chip.reason})",
                    fontSize = 11.sp,
                    color = labelColor.copy(alpha = 0.7f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (chip.onDismiss != null) {
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = if (isEnglish) "Dismiss" else "বাতিল করুন",
                    tint = labelColor.copy(alpha = 0.5f),
                    modifier = Modifier
                        .size(16.dp)
                        .clickable { chip.onDismiss.invoke() }
                )
            }
        }
    }
}

/**
 * A small badge shown below the candidate text when a known homophone exists.
 * Example: "পড়া" shows a badge "≠ পরা" to help the user pick the right spelling.
 */
@Composable
private fun HomophoneBadge(
    alternate: String,
    domainHint: String?,
    isTopicWinner: Boolean,
    theme: KeyboardTheme,
) {
    val badgeBg = if (isTopicWinner) {
        Color(theme.accentColor).copy(alpha = 0.20f)
    } else {
        Color(theme.keyShiftColor)
    }
    val badgeText = Color(theme.accentColor)
    val text = if (!domainHint.isNullOrBlank()) {
        "≠ $alternate • $domainHint"
    } else {
        "≠ $alternate"
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(BadgeCorner))
            .background(badgeBg)
            .padding(horizontal = 6.dp, vertical = 1.dp),
    ) {
        Text(
            text = text,
            fontSize = 9.sp,
            color = badgeText,
            fontWeight = if (isTopicWinner) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
        )
    }
}

/**
 * A sleek chip shown when a word was autocorrected or transliterated,
 * allowing single-tap rollback to the verbatim original text.
 */
@Composable
private fun UndoChip(
    undoInfo: UndoInfo,
    onUndoClick: () -> Unit,
    theme: KeyboardTheme,
    isEnglish: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onUndoClick,
        shape = RoundedCornerShape(16.dp),
        color = Color(theme.accentColor).copy(alpha = 0.18f),
        border = BorderStroke(1.dp, Color(theme.accentColor).copy(alpha = 0.50f)),
        modifier = modifier
            .padding(start = 6.dp, end = 6.dp)
            .height(32.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = if (isEnglish) "Undo deletion" else "পূর্বাবস্থায় ফেরান",
                tint = Color(theme.accentColor),
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = if (isEnglish) "Undo" else "পূর্বাবস্থা",
                color = Color(theme.labelColor),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun LpsChipsGroup(
    chips: List<com.lekhani.android.ffi.LpsLetterChipItem>,
    candidates: List<CandidateItem>,
    onCandidateClick: (String) -> Unit,
    onLpsChipClick: ((Int, String) -> Unit)? = null,
    theme: KeyboardTheme,
    modifier: Modifier = Modifier,
    isEnglish: Boolean = false,
) {
    val actionableChips = remember(chips) {
        chips.filter { c -> c.siblings.any { it != c.active } }.asReversed()
    }
    var selectedOffset by remember(actionableChips) { mutableIntStateOf(0) }
    val safeOffset = if (actionableChips.isNotEmpty()) selectedOffset % actionableChips.size else 0
    val targetChip = actionableChips.getOrNull(safeOffset)
    Row(
        modifier = modifier.padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (targetChip != null) {
            val accent = stripAccentColor(theme)
            val otherSiblings = targetChip.siblings.filter { it != targetChip.active }
            for (sib in otherSiblings.take(2)) {
                val match = candidates.firstOrNull { it.text.contains(sib) }
                Surface(
                    onClick = {
                        if (onLpsChipClick != null) {
                            onLpsChipClick(targetChip.charIndex.toInt(), sib)
                        } else if (match != null) {
                            onCandidateClick(match.text)
                        } else {
                            val top = candidates.firstOrNull()?.text
                            if (top != null && targetChip.charIndex.toInt() < top.length) {
                                val replaced = top.substring(0, targetChip.charIndex.toInt()) +
                                        sib +
                                        top.substring((targetChip.charIndex.toInt() + 1).coerceAtMost(top.length))
                                onCandidateClick(replaced)
                            }
                        }
                    },
                    shape = RoundedCornerShape(8.dp),
                    color = accent.copy(alpha = 0.16f),
                    modifier = Modifier.height(28.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    ) {
                        Text(
                            text = sib,
                            color = accent,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                }
            }
            if (actionableChips.size > 1) {
                Surface(
                    onClick = { selectedOffset = (safeOffset + 1) % actionableChips.size },
                    shape = CircleShape,
                    color = accent.copy(alpha = 0.10f),
                    modifier = Modifier.size(26.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = if (isEnglish) "Next ambiguous letter" else "পরবর্তী বিকল্প অক্ষর",
                            tint = accent,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Mid-gesture preview strip for swipe-to-delete.
 * Displays live strikethrough text preview and two-thumb multi-touch action chips (Copy / Cut).
 */
// ── Preview (SwipeDeletePreviewStrip/CandidateSelectionStrip in CandidateStripActions.kt) ──

@Preview(showBackground = true, backgroundColor = 0xFF0D1117)
@Composable
private fun CandidateStripPreview() {
    val items = listOf(
        CandidateItem("আমাদের", isPrimary = true),
        CandidateItem("আমি"),
        CandidateItem("পড়া", homophones = "পরা"),
        CandidateItem("বাংলাদেশ"),
        CandidateItem("ভালো"),
        CandidateItem("খুব"),
    )
    StripContent(
        items = items,
        onCandidateClick = {},
        onBlacklist = {},
        theme = ThemeRegistry.THEME_FLOW_TEAL,
    )
}
