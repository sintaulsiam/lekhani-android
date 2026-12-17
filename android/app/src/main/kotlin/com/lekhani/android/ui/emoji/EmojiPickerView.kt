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
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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

/**
 * EmojiPickerView
 * Hardware-Canvas-backed 120 FPS Unicode 15.1+ emoji, Kaomoji, and symbol palette.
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
    modifier: Modifier = Modifier,
) {
    val coroutineScope = rememberCoroutineScope()

    var recents by remember { mutableStateOf(recentsManager.getRecents()) }
    val initialPage = remember { if (recents.isNotEmpty()) 0 else 1 }
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { 4 })

    var skinTonePopup by remember { mutableStateOf<SkinTonePopupState?>(null) }
    var defaultSkinToneIndex by remember { mutableIntStateOf(recentsManager.defaultSkinToneIndex) }
    var activeCategoryIdx by remember { mutableIntStateOf(0) }
    var emojiCanvasRef by remember { mutableStateOf<EmojiGridCanvasView?>(null) }
    var pendingScrollCategory by remember { mutableStateOf<Int?>(null) }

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
    val tabPositionsPx = remember { mutableStateMapOf<Int, Pair<Int, Int>>() } // tabKey -> (x, width)

    // Pre-build sections for each page
    val emojiSections = remember(isEnglish, defaultSkinToneIndex) {
        EmojiData.categories.map { cat ->
            val title = if (isEnglish) {
                cat.title.substringAfter("(").removeSuffix(")")
            } else {
                cat.title.substringBefore(" (")
            }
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
                    )
                },
            )
        }
    }

    val recentsSections = remember(recents, isEnglish) {
        if (recents.isEmpty()) {
            emptyList()
        } else {
            val recentItems = recents.map { glyph ->
                val meta = EmojiData.findItemForEmoji(glyph)
                EmojiGridCell(
                    text = glyph,
                    baseEmoji = meta?.emoji ?: glyph,
                    hasSkinTones = meta?.skinTones?.isNotEmpty() == true,
                )
            }
            val list = mutableListOf(
                EmojiGridSection(
                    id = "recents",
                    title = if (isEnglish) "Recently Used" else "সাম্প্রতিক",
                    items = recentItems,
                )
            )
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

    // Auto-scroll the top tab bar using actual measured tab positions
    val selectedTabKey = when (pagerState.currentPage) {
        0 -> -1 // Recents
        1 -> activeCategoryIdx // 0..N-1
        2 -> 100 // Kaomoji
        else -> 101 // Symbols
    }
    LaunchedEffect(selectedTabKey) {
        val pos = tabPositionsPx[selectedTabKey] ?: return@LaunchedEffect
        val (tabX, tabWidth) = pos
        val viewportWidth = tabScrollState.viewportSize
        if (viewportWidth > 0) {
            val target = (tabX - (viewportWidth - tabWidth) / 2).coerceIn(0, tabScrollState.maxValue)
            tabScrollState.animateScrollTo(target)
        }
    }

    // Execute pending category jump once Emojis page settles
    LaunchedEffect(pagerState.currentPage, pendingScrollCategory) {
        val target = pendingScrollCategory
        if (pagerState.currentPage == 1 && target != null) {
            pendingScrollCategory = null
            activeCategoryIdx = target
            emojiCanvasRef?.scrollToSection(target, smooth = false)
        }
    }

    val onCategoryClick: (Int) -> Unit = { catIndex ->
        onTapFeedback()
        activeCategoryIdx = catIndex
        if (pagerState.currentPage != 1) {
            pendingScrollCategory = catIndex
            coroutineScope.launch { pagerState.animateScrollToPage(1) }
        } else {
            emojiCanvasRef?.scrollToSection(catIndex, smooth = true)
        }
    }

    val recordAndEmit: (String) -> Unit = { glyph ->
        recentsManager.addRecent(glyph)
        recents = recentsManager.getRecents()
        onEmojiSelected(glyph)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(paletteHeight)
            .background(pickerBg)
            .semantics { contentDescription = if (isEnglish) "Emoji and symbol palette" else "ইমোজি এবং প্রতীক প্যালেট" },
    ) {
        CategoryTabBar(
            currentPage = pagerState.currentPage,
            currentCategoryIdx = activeCategoryIdx,
            tabScrollState = tabScrollState,
            tabBarBg = tabBarBg,
            activeTabPill = activeTabPill,
            inactiveTabText = inactiveTabText,
            isEnglish = isEnglish,
            onTabPositioned = { key, x, w -> tabPositionsPx[key] = x to w },
            onTabSelect = { page ->
                onTapFeedback()
                coroutineScope.launch { pagerState.animateScrollToPage(page) }
            },
            onCategoryClick = onCategoryClick,
        )

        HorizontalDivider(
            thickness = 0.5.dp,
            color = Color(theme.keyBorderColor).copy(alpha = 0.5f),
        )

        // ── Main Content Pager (1:1 Finger-Tracking HorizontalPager + 120 FPS Canvas Grids) ──
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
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
                        if (recentsSections.isEmpty()) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (isEnglish) "No recently used emojis" else "সম্প্রতি ব্যবহৃত কোনো ইমোজি নেই",
                                    color = inactiveTabText,
                                    fontSize = 13.sp,
                                )
                            }
                        } else {
                            CanvasGridHost(
                                sections = recentsSections,
                                style = EmojiGridCanvasView.CellStyle.EMOJI,
                                showHeaders = true,
                                bgColor = pickerBg.toArgb(),
                                textColor = textColor.toArgb(),
                                accentColor = activeTabPill.toArgb(),
                                cardBgColor = searchBg.toArgb(),
                                pressedBgColor = pressedBgColor,
                                skinToneDotColor = skinToneDotColor,
                                onCellClick = { cell -> recordAndEmit(cell.text) },
                                onCellLongClick = { cell, ax, ay ->
                                    val item = EmojiData.findItemForEmoji(cell.baseEmoji)
                                    if (item != null && item.skinTones.isNotEmpty()) {
                                        onTapFeedback()
                                        skinTonePopup = SkinTonePopupState(item, ax, ay)
                                    }
                                },
                            )
                        }
                    }

                    1 -> {
                        CanvasGridHost(
                            sections = emojiSections,
                            style = EmojiGridCanvasView.CellStyle.EMOJI,
                            showHeaders = true,
                            bgColor = pickerBg.toArgb(),
                            textColor = textColor.toArgb(),
                            accentColor = activeTabPill.toArgb(),
                            cardBgColor = searchBg.toArgb(),
                            pressedBgColor = pressedBgColor,
                            skinToneDotColor = skinToneDotColor,
                            onViewReady = { view -> emojiCanvasRef = view },
                            onActiveSectionChanged = { secIdx -> activeCategoryIdx = secIdx },
                            onCellClick = { cell -> recordAndEmit(cell.text) },
                            onCellLongClick = { cell, ax, ay ->
                                val item = EmojiData.findItemForEmoji(cell.baseEmoji)
                                if (item != null && item.skinTones.isNotEmpty()) {
                                    onTapFeedback()
                                    skinTonePopup = SkinTonePopupState(item, ax, ay)
                                }
                            },
                        )
                    }

                    2 -> {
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

                    3 -> {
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

            // Thumb-anchored floating skin-tone selector
            skinTonePopup?.let { popup ->
                AnchoredSkinToneSelector(
                    popup = popup,
                    defaultSkinToneIndex = defaultSkinToneIndex,
                    containerWidthPx = containerWidthPx,
                    containerHeightPx = containerHeightPx,
                    theme = theme,
                    onSelect = { tone ->
                        skinTonePopup = null
                        if (tone == popup.item.emoji) {
                            defaultSkinToneIndex = -1
                            recentsManager.defaultSkinToneIndex = -1
                        } else {
                            val toneIdx = popup.item.skinTones.indexOf(tone)
                            if (toneIdx >= 0) {
                                defaultSkinToneIndex = toneIdx
                                recentsManager.defaultSkinToneIndex = toneIdx
                            }
                        }
                        recordAndEmit(tone)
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
                .height(44.dp)
                .background(tabBarBg)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(60.dp)
                    .height(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(theme.keyNormalColor))
                    .clickable {
                        onTapFeedback()
                        onClose()
                    }
                    .semantics { contentDescription = if (isEnglish) "Return to keyboard" else "কীবোর্ডে ফিরে যান" },
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Keyboard,
                        contentDescription = null,
                        tint = textColor,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "ABC",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                    )
                }
            }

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

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(theme.keySpaceColor))
                    .clickable {
                        onTapFeedback()
                        onSpace()
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (isEnglish) "Space" else "স্পেস",
                    fontSize = 12.sp,
                    color = inactiveTabText,
                )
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
    onViewReady: ((EmojiGridCanvasView) -> Unit)? = null,
    onActiveSectionChanged: ((Int) -> Unit)? = null,
    onCellClick: (EmojiGridCell) -> Unit,
    onCellLongClick: ((EmojiGridCell, Float, Float) -> Unit)? = null,
) {
    AndroidView(
        modifier = Modifier.fillMaxSize(),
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
    tabKey: Int,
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
                onPositioned(tabKey, coords.positionInParent().x.roundToInt(), coords.size.width)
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
    currentCategoryIdx: Int,
    tabScrollState: androidx.compose.foundation.ScrollState,
    tabBarBg: Color,
    activeTabPill: Color,
    inactiveTabText: Color,
    isEnglish: Boolean,
    onTabPositioned: (Int, Int, Int) -> Unit,
    onTabSelect: (Int) -> Unit,
    onCategoryClick: (Int) -> Unit,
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
            val activeContentColor = activeTabPill

            // Tab 0: Recents
            TabItem(
                tabKey = -1,
                isSelected = currentPage == 0,
                onClick = { onTabSelect(0) },
                onPositioned = onTabPositioned,
                desc = if (isEnglish) "Recent Emojis" else "সাম্প্রতিক ইমোজি",
                activePill = activeTabPill,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = null,
                    tint = if (currentPage == 0) activeContentColor else inactiveTabText,
                    modifier = Modifier.size(17.dp),
                )
            }

            // Tab 1..N: Emoji Categories
            EmojiData.categories.forEachIndexed { index, cat ->
                val isCatSelected = (currentPage == 1 && currentCategoryIdx == index)
                TabItem(
                    tabKey = index,
                    isSelected = isCatSelected,
                    onClick = { onCategoryClick(index) },
                    onPositioned = onTabPositioned,
                    desc = cat.title,
                    activePill = activeTabPill,
                ) {
                    CategoryTabIcon(
                        categoryId = cat.id,
                        tint = if (isCatSelected) activeContentColor else inactiveTabText,
                    )
                }
            }

            // Kaomoji Tab
            TabItem(
                tabKey = 100,
                isSelected = currentPage == 2,
                onClick = { onTabSelect(2) },
                onPositioned = onTabPositioned,
                desc = if (isEnglish) "Kaomoji Emoticons" else "কাওমোজি ইমোটিকন",
                activePill = activeTabPill,
            ) {
                Text(
                    text = "(^_^)",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (currentPage == 2) activeContentColor else inactiveTabText,
                )
            }

            // Symbols Tab
            TabItem(
                tabKey = 101,
                isSelected = currentPage == 3,
                onClick = { onTabSelect(3) },
                onPositioned = onTabPositioned,
                desc = if (isEnglish) "Symbols & Math" else "বাংলা ও গণিত প্রতীক",
                activePill = activeTabPill,
            ) {
                Text(
                    text = "৳",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (currentPage == 3) activeContentColor else inactiveTabText,
                )
            }
        }

        // Subtle right-edge fade cue when more tabs are scrollable off-screen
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
    containerWidthPx: Float,
    containerHeightPx: Float,
    theme: KeyboardTheme,
    onSelect: (String) -> Unit,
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
        }
    }
}
