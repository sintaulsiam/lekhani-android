package com.lekhani.android.ui.emoji

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SentimentSatisfied
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.lekhani.android.data.emoji.EmojiData
import com.lekhani.android.data.emoji.EmojiItem
import com.lekhani.android.data.emoji.EmojiRecentsManager
import com.lekhani.android.data.emoji.KaomojiData
import com.lekhani.android.data.emoji.SymbolData
import com.lekhani.android.theme.KeyboardTheme
import com.lekhani.android.theme.ThemeRegistry
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private data class SkinTonePopupState(
    val item: EmojiItem,
    val anchorX: Float,
    val anchorY: Float,
)

private data class EmojiActionPopupState(
    val emoji: String,
    val anchorX: Float,
    val anchorY: Float,
)

/**
 * EmojiPickerView
 * Hardware-Canvas-backed 120 FPS Unicode 15.1+ emoji, Kaomoji, and symbol palette.
 * Uses per-category [HorizontalPager] pages so horizontal swipes step through every category 1:1.
 */
@Composable
fun EmojiPickerView(
    recentsManager: EmojiRecentsManager,
    onEmojiSelected: (String) -> Unit,
    onBackspace: () -> Unit,
    onClose: () -> Unit,
    onSearchClick: (String) -> Unit = {},
    onSpace: () -> Unit = {},
    onTapFeedback: () -> Unit = {},
    isEnglish: Boolean = false,
    theme: KeyboardTheme = ThemeRegistry.THEME_FLOW_TEAL,
    paletteHeight: Dp = 304.dp,
    openEpoch: Int = 0,
    modifier: Modifier = Modifier,
) {
    val coroutineScope = rememberCoroutineScope()

    val categoryCount = EmojiData.categories.size
    val kaomojiPage = 1 + categoryCount
    val symbolsPage = 2 + categoryCount
    // Continuous vertical scroll page (0) holds all emoji categories; pages 1 & 2 hold Kaomoji & Symbols.
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 3 })
    var emojiGridView by remember { mutableStateOf<EmojiGridCanvasView?>(null) }
    var sectionIndexToTab by remember { mutableStateOf<List<Int>>(emptyList()) }
    var tabToSectionIndex by remember { mutableStateOf<Map<Int, Int>>(emptyMap()) }

    // Snapshot recents once per picker open (keyed by openEpoch) so committing an emoji from Recents
    // persists MRU immediately without shifting the visible grid under the user's thumb (Gboard/iOS behavior).
    var recents by remember(openEpoch) { mutableStateOf(recentsManager.recentsFlow.value) }
    val favorites by recentsManager.favoritesFlow.collectAsState()
    val catalogVersion by EmojiData.catalogVersion.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(Unit) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            EmojiData.ensureCatalogLoaded(context)
        }
    }
    var activeTabIndex by remember { mutableIntStateOf(if (recents.isNotEmpty() || favorites.isNotEmpty()) 0 else 1) }

    var skinTonePopup by remember { mutableStateOf<SkinTonePopupState?>(null) }
    var actionPopup by remember { mutableStateOf<EmojiActionPopupState?>(null) }
    var defaultSkinToneIndex by remember { mutableIntStateOf(recentsManager.defaultSkinToneIndex) }

    val pickerBg = Color(theme.backgroundColor)
    val tabBarBg = Color(theme.keyShiftColor)
    val activeTabPill = Color(theme.accentColor)
    val inactiveTabText = Color(theme.labelDimColor)
    val searchBg = Color(theme.keyNormalColor)
    val textColor = Color(theme.labelColor)
    val pressedBgColor = remember(theme.accentColor) {
        Color(theme.accentColor).copy(alpha = 0.22f).toArgb()
    }
    val skinToneDotColor = remember(theme.labelDimColor) {
        Color(theme.labelDimColor).copy(alpha = 0.65f).toArgb()
    }

    val tabScrollState = rememberScrollState()
    val tabPositionsPx = remember { mutableStateMapOf<Int, Pair<Int, Int>>() } // pageIdx -> (x, width)

    // Pre-build sections for each emoji category page
    val emojiCategoryPages = remember(isEnglish, defaultSkinToneIndex, catalogVersion) {
        EmojiData.categories.map { cat ->
            val title = if (isEnglish) {
                cat.title.substringAfter("(").removeSuffix(")")
            } else {
                cat.title.substringBefore(" (")
            }
            listOf(
                EmojiGridSection(
                    id = cat.id,
                    title = title,
                    items = cat.items.map { item ->
                        val displayEmoji = if (defaultSkinToneIndex in 0 until item.skinTones.size) {
                            item.skinTones[defaultSkinToneIndex]
                        } else {
                            item.emoji
                        }
                        EmojiGridCell(
                            text = displayEmoji,
                            baseEmoji = item.emoji,
                            hasSkinTones = item.skinTones.isNotEmpty(),
                            accessibilityLabel = item.name,
                        )
                    },
                )
            )
        }
    }

    val recentsSections = remember(recents, favorites, isEnglish, catalogVersion) {
        val list = mutableListOf<EmojiGridSection>()
        if (favorites.isNotEmpty()) {
            val favItems = favorites.map { glyph ->
                val meta = EmojiData.findItemForEmoji(glyph)
                EmojiGridCell(
                    text = glyph,
                    baseEmoji = meta?.emoji ?: glyph,
                    hasSkinTones = meta?.skinTones?.isNotEmpty() == true,
                    accessibilityLabel = meta?.name ?: glyph,
                )
            }
            list.add(
                EmojiGridSection(
                    id = "favorites",
                    title = if (isEnglish) "Favorites" else "পছন্দের",
                    items = favItems,
                )
            )
        }
        val recentItems = recents
            .filter { it.isNotBlank() }
            .map { glyph ->
                val meta = EmojiData.findItemForEmoji(glyph)
                EmojiGridCell(
                    text = glyph,
                    baseEmoji = meta?.emoji ?: glyph,
                    hasSkinTones = meta?.skinTones?.isNotEmpty() == true,
                    accessibilityLabel = meta?.name ?: glyph,
                )
            }
        if (recentItems.isNotEmpty()) {
            list.add(
                EmojiGridSection(
                    id = "recents",
                    title = if (isEnglish) "Recent" else "সাম্প্রতিক",
                    items = recentItems,
                )
            )
        }
        if (recentItems.size < 16) {
            val recentSet = recents.toHashSet()
            val popularCells = EmojiData.defaultPopularEmojis
                .filterNot { it in recentSet }
                .take(24)
                .map { glyph ->
                    val meta = EmojiData.findItemForEmoji(glyph)
                    EmojiGridCell(
                        text = glyph,
                        baseEmoji = meta?.emoji ?: glyph,
                        hasSkinTones = meta?.skinTones?.isNotEmpty() == true,
                        accessibilityLabel = meta?.name ?: glyph,
                    )
                }
            if (popularCells.isNotEmpty()) {
                list.add(
                    EmojiGridSection(
                        id = "popular",
                        title = if (isEnglish) "Popular" else "জনপ্রিয়",
                        items = popularCells,
                    )
                )
            }
        }
        list
    }

    val kaomojiSections = remember {
        KaomojiData.categories.map { cat ->
            EmojiGridSection(
                id = "kao_${cat.name}",
                title = cat.name,
                items = cat.items.map { EmojiGridCell(text = it) },
            )
        }
    }

    val symbolSections = remember {
        SymbolData.categories.map { cat ->
            EmojiGridSection(
                id = "sym_${cat.name}",
                title = cat.name,
                items = cat.items.map { sym ->
                    EmojiGridCell(
                        text = sym,
                        isAccentHighlighted = (sym == "৳"),
                    )
                },
            )
        }
    }

    // Unified continuous vertical scroll sections: Favorites/Recents followed by all emoji categories.
    val continuousEmojiSections = remember(recentsSections, emojiCategoryPages) {
        val all = ArrayList<EmojiGridSection>(recentsSections.size + emojiCategoryPages.size)
        val secToTab = ArrayList<Int>(recentsSections.size + emojiCategoryPages.size)
        val tabToSec = HashMap<Int, Int>(emojiCategoryPages.size + 1)
        if (recentsSections.isNotEmpty()) {
            tabToSec[0] = 0
            for (sec in recentsSections) {
                all.add(sec)
                secToTab.add(0)
            }
        }
        for ((idx, pageSecs) in emojiCategoryPages.withIndex()) {
            val tabIdx = idx + 1
            tabToSec[tabIdx] = all.size
            for (sec in pageSecs) {
                all.add(sec)
                secToTab.add(tabIdx)
            }
        }
        sectionIndexToTab = secToTab
        tabToSectionIndex = tabToSec
        all
    }

    // Keep top tab bar aligned when swiping between Emoji / Kaomoji / Symbols pages.
    LaunchedEffect(pagerState.currentPage) {
        when (pagerState.currentPage) {
            1 -> activeTabIndex = kaomojiPage
            2 -> activeTabIndex = symbolsPage
            else -> if (activeTabIndex == kaomojiPage || activeTabIndex == symbolsPage) {
                activeTabIndex = if (recentsSections.isNotEmpty()) 0 else 1
            }
        }
    }

    // Auto-scroll the top tab bar using actual measured tab positions
    LaunchedEffect(activeTabIndex) {
        val pos = tabPositionsPx[activeTabIndex] ?: return@LaunchedEffect
        val (tabX, tabWidth) = pos
        val viewportWidth = tabScrollState.viewportSize
        if (viewportWidth > 0) {
            val target = (tabX - (viewportWidth - tabWidth) / 2).coerceIn(0, tabScrollState.maxValue)
            tabScrollState.animateScrollTo(target)
        }
    }

    val recordAndEmit: (String) -> Unit = { glyph ->
        onTapFeedback()
        recentsManager.addRecent(glyph)
        onEmojiSelected(glyph)
    }

    val baseDensity = LocalDensity.current
    val clampedDensity = remember(baseDensity) {
        Density(density = baseDensity.density, fontScale = baseDensity.fontScale.coerceAtMost(1.15f))
    }
    CompositionLocalProvider(LocalDensity provides clampedDensity) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(paletteHeight)
            .background(pickerBg)
            .semantics { contentDescription = if (isEnglish) "Emoji and symbol palette" else "ইমোজি এবং প্রতীক প্যালেট" },
    ) {
        if (pagerState.currentPage == 0) {
            CategoryTabBar(
                currentPage = activeTabIndex,
                tabScrollState = tabScrollState,
                tabBarBg = tabBarBg,
                activeTabPill = activeTabPill,
                inactiveTabText = inactiveTabText,
                isEnglish = isEnglish,
                onTabPositioned = { pageIdx, x, w -> tabPositionsPx[pageIdx] = x to w },
                onTabSelect = { tabIdx ->
                    onTapFeedback()
                    activeTabIndex = tabIdx
                    coroutineScope.launch {
                        val targetSec = tabToSectionIndex[tabIdx] ?: 0
                        emojiGridView?.scrollToSection(targetSec, smooth = true)
                    }
                },
            )
        } else {
            // Mode header matching the active horizontal page (Kaomoji / Symbols)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .background(tabBarBg)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (pagerState.currentPage == 1) {
                        if (isEnglish) "Kaomoji" else "কাওমোজি"
                    } else {
                        if (isEnglish) "Symbols & Math" else "বাংলা ও গণিত প্রতীক"
                    },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = activeTabPill,
                )
                Text(
                    text = if (isEnglish) "Swipe left for Emoji" else "ইমোজির জন্য বামে সোয়াইপ করুন",
                    fontSize = 11.sp,
                    color = inactiveTabText,
                )
            }
        }

        HorizontalDivider(
            thickness = 0.5.dp,
            color = Color(theme.keyBorderColor).copy(alpha = 0.5f),
        )

        // ── Main Content Pager (1:1 Finger-Tracking per Category + Clipped 120 FPS Canvas Grids) ──
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clipToBounds(),
        ) {
            val containerWidthPx = with(LocalDensity.current) { maxWidth.toPx() }
            val containerHeightPx = with(LocalDensity.current) { maxHeight.toPx() }

            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                when (page) {
                    0 -> {
                        CanvasGridHost(
                            sections = continuousEmojiSections,
                            style = EmojiGridCanvasView.CellStyle.EMOJI,
                            showHeaders = true,
                            bgColor = pickerBg.toArgb(),
                            textColor = textColor.toArgb(),
                            accentColor = activeTabPill.toArgb(),
                            cardBgColor = searchBg.toArgb(),
                            pressedBgColor = pressedBgColor,
                            skinToneDotColor = skinToneDotColor,
                            onViewReady = { view -> emojiGridView = view },
                            onActiveSectionChanged = { secIdx ->
                                val tabIdx = sectionIndexToTab.getOrNull(secIdx)
                                if (tabIdx != null && pagerState.currentPage == 0 && activeTabIndex != tabIdx) {
                                    activeTabIndex = tabIdx
                                }
                            },
                            onCellClick = { cell -> recordAndEmit(cell.text) },
                            onCellLongClick = { cell, ax, ay ->
                                onTapFeedback()
                                val item = EmojiData.findItemForEmoji(cell.baseEmoji)
                                if (item != null && item.skinTones.isNotEmpty()) {
                                    actionPopup = null
                                    skinTonePopup = SkinTonePopupState(item, ax, ay)
                                } else {
                                    skinTonePopup = null
                                    actionPopup = EmojiActionPopupState(cell.text, ax, ay)
                                }
                            },
                        )
                    }

                    1 -> {
                        CanvasGridHost(
                            sections = kaomojiSections,
                            style = EmojiGridCanvasView.CellStyle.KAOMOJI,
                            showHeaders = true,
                            bgColor = pickerBg.toArgb(),
                            textColor = textColor.toArgb(),
                            accentColor = activeTabPill.toArgb(),
                            cardBgColor = searchBg.toArgb(),
                            pressedBgColor = pressedBgColor,
                            skinToneDotColor = skinToneDotColor,
                            onCellClick = { cell ->
                                onTapFeedback()
                                onEmojiSelected(cell.text)
                            },
                        )
                    }

                    else -> {
                        CanvasGridHost(
                            sections = symbolSections,
                            style = EmojiGridCanvasView.CellStyle.SYMBOL,
                            showHeaders = true,
                            bgColor = pickerBg.toArgb(),
                            textColor = textColor.toArgb(),
                            accentColor = activeTabPill.toArgb(),
                            cardBgColor = searchBg.toArgb(),
                            pressedBgColor = pressedBgColor,
                            skinToneDotColor = skinToneDotColor,
                            onCellClick = { cell ->
                                onTapFeedback()
                                onEmojiSelected(cell.text)
                            },
                        )
                    }
                }
            }

            // Thumb-anchored Favorite / Remove action pill for long-pressed emojis
            actionPopup?.let { popup ->
                val isFav = popup.emoji in favorites
                val isInRecents = popup.emoji in recents
                val pillWidthPx = with(LocalDensity.current) { (if (isInRecents) 104.dp else 56.dp).toPx() }
                val pillHeightPx = with(LocalDensity.current) { 44.dp.toPx() }
                val marginPx = with(LocalDensity.current) { 8.dp.toPx() }
                val x = (popup.anchorX - pillWidthPx * 0.5f)
                    .coerceIn(marginPx, (containerWidthPx - pillWidthPx - marginPx).coerceAtLeast(marginPx))
                val y = (popup.anchorY - pillHeightPx - marginPx)
                    .coerceIn(marginPx, (containerHeightPx - pillHeightPx - marginPx).coerceAtLeast(marginPx))

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(popup) {
                            detectTapGestures { actionPopup = null }
                        },
                ) {
                    Row(
                        modifier = Modifier
                            .offset { IntOffset(x.roundToInt(), y.roundToInt()) }
                            .shadow(6.dp, RoundedCornerShape(22.dp))
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(theme.keyNormalColor))
                            .border(1.dp, Color(theme.keyBorderColor), RoundedCornerShape(22.dp))
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .clickable {
                                    onTapFeedback()
                                    recentsManager.toggleFavorite(popup.emoji)
                                    actionPopup = null
                                }
                                .semantics {
                                    contentDescription = if (isFav) {
                                        if (isEnglish) "Remove from favorites" else "পছন্দ থেকে সরান"
                                    } else {
                                        if (isEnglish) "Pin to favorites" else "পছন্দে যোগ করুন"
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isFav) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                contentDescription = null,
                                tint = if (isFav) activeTabPill else textColor,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        if (isInRecents) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        onTapFeedback()
                                        recentsManager.removeRecent(popup.emoji)
                                        recents = recents.filterNot { it == popup.emoji }
                                        actionPopup = null
                                    }
                                    .semantics {
                                        contentDescription = if (isEnglish) "Remove from recents" else "সাম্প্রতিক থেকে মুছুন"
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = null,
                                    tint = textColor,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Thumb-anchored floating skin-tone selector (per-emoji pick + Favorite/Remove)
            skinTonePopup?.let { popup ->
                val isFav = popup.item.emoji in favorites
                val isInRecents = popup.item.emoji in recents
                AnchoredSkinToneSelector(
                    popup = popup,
                    defaultSkinToneIndex = defaultSkinToneIndex,
                    isFavorite = isFav,
                    isInRecents = isInRecents,
                    isEnglish = isEnglish,
                    containerWidthPx = containerWidthPx,
                    containerHeightPx = containerHeightPx,
                    theme = theme,
                    onSelect = { tone ->
                        skinTonePopup = null
                        recordAndEmit(tone)
                    },
                    onToggleFavorite = {
                        onTapFeedback()
                        recentsManager.toggleFavorite(popup.item.emoji)
                        skinTonePopup = null
                    },
                    onRemoveRecent = {
                        onTapFeedback()
                        recentsManager.removeRecent(popup.item.emoji)
                        recents = recents.filterNot { it == popup.item.emoji }
                        skinTonePopup = null
                    },
                    onDismiss = { skinTonePopup = null },
                )
            }
        }

        HorizontalDivider(
            thickness = 0.5.dp,
            color = Color(theme.keyBorderColor).copy(alpha = 0.5f),
        )

        // ── Bottom Navigation Row (Gboard-Style Keyboard Return Bar) ─────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .background(tabBarBg)
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            com.lekhani.android.ui.common.BackToKeyboardButton(
                theme = theme,
                isEnglish = isEnglish,
                onClick = {
                    onTapFeedback()
                    onClose()
                },
                modifier = Modifier.width(68.dp),
            )

            Box(
                modifier = Modifier
                    .size(width = 44.dp, height = 34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(theme.keyNormalColor))
                    .clickable {
                        onTapFeedback()
                        onSearchClick("")
                    }
                    .semantics { contentDescription = if (isEnglish) "Search emojis" else "ইমোজি অনুসন্ধান" },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = activeTabPill,
                    modifier = Modifier.size(19.dp),
                )
            }

            if (recents.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(width = 40.dp, height = 34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(theme.keyNormalColor))
                        .clickable {
                            onTapFeedback()
                            recentsManager.clearRecents()
                            recents = emptyList()
                        }
                        .semantics {
                            contentDescription = if (isEnglish) "Clear recent emojis" else "সাম্প্রতিক ইমোজি মুছুন"
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteSweep,
                        contentDescription = null,
                        tint = inactiveTabText,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            // Dual-Axis Mode Switcher (1:1 with HorizontalPager pages: Emoji | Kaomoji | Symbols)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(theme.keyNormalColor))
                    .padding(2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val modes = listOf(
                    Triple(0, if (isEnglish) "Emoji" else "ইমোজি", Icons.Outlined.SentimentSatisfied),
                    Triple(1, if (isEnglish) "Kaomoji" else "কাওমোজি", null),
                    Triple(2, if (isEnglish) "Symbols" else "প্রতীক", null),
                )
                modes.forEach { (pageIdx, label, icon) ->
                    val isSel = pagerState.currentPage == pageIdx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSel) activeTabPill.copy(alpha = 0.2f) else Color.Transparent)
                            .clickable {
                                onTapFeedback()
                                coroutineScope.launch { pagerState.animateScrollToPage(pageIdx) }
                            }
                            .semantics { contentDescription = label },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (icon != null) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (isSel) activeTabPill else inactiveTabText,
                                modifier = Modifier.size(18.dp),
                            )
                        } else {
                            Text(
                                text = if (pageIdx == 1) "^_^" else "৳",
                                fontSize = if (pageIdx == 1) 11.sp else 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSel) activeTabPill else inactiveTabText,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .size(width = 46.dp, height = 34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(theme.keyNormalColor))
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                onTapFeedback()
                                onBackspace()
                                val job = coroutineScope.launch {
                                    delay(400)
                                    while (isActive) {
                                        onTapFeedback()
                                        onBackspace()
                                        delay(60)
                                    }
                                }
                                tryAwaitRelease()
                                job.cancel()
                            }
                        )
                    }
                    .semantics { contentDescription = if (isEnglish) "Backspace" else "ডিলিট করুন" },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }
    }
}

@Composable
private fun CanvasGridHost(
    sections: List<EmojiGridSection>,
    style: EmojiGridCanvasView.CellStyle,
    showHeaders: Boolean,
    bgColor: Int,
    textColor: Int,
    accentColor: Int,
    cardBgColor: Int,
    pressedBgColor: Int,
    skinToneDotColor: Int,
    onCellClick: (EmojiGridCell) -> Unit,
    onCellLongClick: ((EmojiGridCell, Float, Float) -> Unit)? = null,
    onViewReady: ((EmojiGridCanvasView) -> Unit)? = null,
    onActiveSectionChanged: ((Int) -> Unit)? = null,
) {
    AndroidView(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds(),
        factory = { ctx ->
            EmojiGridCanvasView(ctx).apply {
                setThemeColors(bgColor, textColor, accentColor, cardBgColor, pressedBgColor, skinToneDotColor)
                setData(sections, style, showHeaders)
                this.onCellClick = onCellClick
                this.onCellLongClick = onCellLongClick
                this.onActiveSectionChanged = onActiveSectionChanged
                onViewReady?.invoke(this)
            }
        },
        update = { view ->
            view.setThemeColors(bgColor, textColor, accentColor, cardBgColor, pressedBgColor, skinToneDotColor)
            view.setData(sections, style, showHeaders)
            view.onCellClick = onCellClick
            view.onCellLongClick = onCellLongClick
            view.onActiveSectionChanged = onActiveSectionChanged
            onViewReady?.invoke(view)
        },
    )
}

@Composable
private fun CategoryTabIcon(
    categoryId: String,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    val icon = when (categoryId) {
        "smileys" -> Icons.Outlined.SentimentSatisfied
        "people" -> Icons.Outlined.Person
        "nature", "animals" -> Icons.Outlined.Pets
        "food" -> Icons.Outlined.LocalCafe
        "activities" -> Icons.Outlined.SportsSoccer
        "travel" -> Icons.Outlined.Explore
        "objects" -> Icons.Outlined.Lightbulb
        "symbols" -> Icons.Outlined.Tag
        "flags" -> Icons.Outlined.Flag
        else -> Icons.Outlined.SentimentSatisfied
    }
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = tint,
        modifier = modifier.size(17.dp),
    )
}

@Composable
private fun TabItem(
    pageIdx: Int,
    isSelected: Boolean,
    onClick: () -> Unit,
    onPositioned: (Int, Int, Int) -> Unit,
    desc: String,
    activePill: Color = Color(0xFF00E5B8),
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxHeight()
            .defaultMinSize(minWidth = 40.dp)
            .onGloballyPositioned { coords ->
                onPositioned(pageIdx, coords.positionInParent().x.roundToInt(), coords.size.width)
            }
            .clip(RoundedCornerShape(10.dp))
            .background(if (isSelected) activePill.copy(alpha = 0.16f) else Color.Transparent)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 9.dp)
            .semantics { contentDescription = desc },
        contentAlignment = Alignment.Center,
    ) {
        content()
        if (isSelected) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .width(16.dp)
                    .height(2.5.dp)
                    .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                    .background(activePill),
            )
        }
    }
}

@Composable
private fun CategoryTabBar(
    currentPage: Int,
    tabScrollState: androidx.compose.foundation.ScrollState,
    tabBarBg: Color,
    activeTabPill: Color,
    inactiveTabText: Color,
    isEnglish: Boolean,
    onTabPositioned: (Int, Int, Int) -> Unit,
    onTabSelect: (Int) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .background(tabBarBg),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .horizontalScroll(tabScrollState)
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            // Page 0: Recents
            TabItem(
                pageIdx = 0,
                isSelected = currentPage == 0,
                onClick = { onTabSelect(0) },
                onPositioned = onTabPositioned,
                desc = if (isEnglish) "Recent Emojis" else "সাম্প্রতিক ইমোজি",
                activePill = activeTabPill,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = null,
                    tint = if (currentPage == 0) activeTabPill else inactiveTabText,
                    modifier = Modifier.size(17.dp),
                )
            }

            // Pages 1..N: Emoji Categories (1:1 with vertical scroll sections)
            EmojiData.categories.forEachIndexed { index, cat ->
                val pageIdx = 1 + index
                val isCatSelected = (currentPage == pageIdx)
                TabItem(
                    pageIdx = pageIdx,
                    isSelected = isCatSelected,
                    onClick = { onTabSelect(pageIdx) },
                    onPositioned = onTabPositioned,
                    desc = cat.title,
                    activePill = activeTabPill,
                ) {
                    CategoryTabIcon(
                        categoryId = cat.id,
                        tint = if (isCatSelected) activeTabPill else inactiveTabText,
                    )
                }
            }
        }

        if (tabScrollState.canScrollForward) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(24.dp)
                    .fillMaxHeight()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, tabBarBg),
                        )
                    ),
            )
        }
    }
}

@Composable
private fun AnchoredSkinToneSelector(
    popup: SkinTonePopupState,
    defaultSkinToneIndex: Int,
    isFavorite: Boolean,
    isInRecents: Boolean,
    isEnglish: Boolean,
    containerWidthPx: Float,
    containerHeightPx: Float,
    theme: KeyboardTheme,
    onSelect: (String) -> Unit,
    onToggleFavorite: () -> Unit,
    onRemoveRecent: () -> Unit,
    onDismiss: () -> Unit,
) {
    val density = LocalDensity.current
    val marginPx = with(density) { 8.dp.toPx() }
    var popupWidthPx by remember { mutableIntStateOf(0) }
    var popupHeightPx by remember { mutableIntStateOf(0) }

    val animProgress = remember(popup) { Animatable(0f) }
    LaunchedEffect(popup) {
        animProgress.animateTo(1f, animationSpec = tween(durationMillis = 100))
    }

    val offsetX = remember(popup.anchorX, popupWidthPx, containerWidthPx) {
        val maxX = (containerWidthPx - popupWidthPx - marginPx).coerceAtLeast(marginPx)
        (popup.anchorX - popupWidthPx / 2f).coerceIn(marginPx, maxX).roundToInt()
    }
    val offsetY = remember(popup.anchorY, popupHeightPx, containerHeightPx) {
        val aboveY = popup.anchorY - popupHeightPx - marginPx
        val finalY = if (aboveY >= marginPx) aboveY else (popup.anchorY + with(density) { 46.dp.toPx() })
        val maxY = (containerHeightPx - popupHeightPx - marginPx).coerceAtLeast(marginPx)
        finalY.coerceIn(marginPx, maxY).roundToInt()
    }
    val accent = Color(theme.accentColor)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.30f * animProgress.value))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
    ) {
        Row(
            modifier = Modifier
                .offset { IntOffset(offsetX, offsetY) }
                .onGloballyPositioned { coords ->
                    popupWidthPx = coords.size.width
                    popupHeightPx = coords.size.height
                }
                .graphicsLayer {
                    val s = 0.90f + 0.10f * animProgress.value
                    scaleX = s
                    scaleY = s
                    alpha = animProgress.value
                }
                .shadow(8.dp, RoundedCornerShape(20.dp))
                .clip(RoundedCornerShape(20.dp))
                .background(Color(theme.keyNormalColor))
                .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val isBaseSelected = (defaultSkinToneIndex == -1)
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (isBaseSelected) accent.copy(alpha = 0.18f) else Color(theme.backgroundColor))
                    .then(if (isBaseSelected) Modifier.border(1.5.dp, accent, CircleShape) else Modifier)
                    .clickable { onSelect(popup.item.emoji) }
                    .padding(6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = popup.item.emoji, fontSize = 22.sp)
            }
            popup.item.skinTones.forEachIndexed { idx, tone ->
                val isSelected = (idx == defaultSkinToneIndex)
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (isSelected) accent.copy(alpha = 0.18f) else Color.Transparent)
                        .then(if (isSelected) Modifier.border(1.5.dp, accent, CircleShape) else Modifier)
                        .clickable { onSelect(tone) }
                        .padding(6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = tone, fontSize = 22.sp)
                }
            }
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(22.dp)
                    .background(Color(theme.keyBorderColor)),
            )
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onToggleFavorite)
                    .semantics {
                        contentDescription = if (isFavorite) {
                            if (isEnglish) "Remove from favorites" else "পছন্দ থেকে সরান"
                        } else {
                            if (isEnglish) "Pin to favorites" else "পছন্দে যোগ করুন"
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                    contentDescription = null,
                    tint = if (isFavorite) accent else Color(theme.labelColor),
                    modifier = Modifier.size(18.dp),
                )
            }
            if (isInRecents) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onRemoveRecent)
                        .semantics {
                            contentDescription = if (isEnglish) "Remove from recents" else "সাম্প্রতিক থেকে মুছুন"
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = null,
                        tint = Color(theme.labelColor),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}
