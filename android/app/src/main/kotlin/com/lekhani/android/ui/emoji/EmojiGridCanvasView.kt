package com.lekhani.android.ui.emoji

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Bundle
import android.text.TextPaint
import android.util.AttributeSet
import android.util.TypedValue
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.widget.OverScroller
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.customview.widget.ExploreByTouchHelper
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

/**
 * A single cell item rendered inside [EmojiGridCanvasView].
 */
data class EmojiGridCell(
    val text: String,
    val baseEmoji: String = text,
    val hasSkinTones: Boolean = false,
    val isAccentHighlighted: Boolean = false,
    val accessibilityLabel: String = text,
)

/**
 * A logical section (optional header + list of cells) inside [EmojiGridCanvasView].
 */
data class EmojiGridSection(
    val id: String,
    val title: String,
    val items: List<EmojiGridCell>,
)

/**
 * Hardware-accelerated Canvas grid for 120 FPS emoji, kaomoji, and symbol rendering.
 *
 * Guarantees:
 * - Zero object allocations inside [onDraw] and [onTouchEvent].
 * - Binary-search visible row culling so only on-screen rows are drawn.
 * - Native [OverScroller] + [VelocityTracker] fling physics.
 * - Clean horizontal/vertical touch disambiguation for [HorizontalPager] hosting.
 */
class EmojiGridCanvasView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    enum class CellStyle {
        EMOJI,
        KAOMOJI,
        SYMBOL,
    }

    private sealed class GridRow(
        val yTop: Float,
        val height: Float,
        val sectionIndex: Int,
    )

    private class HeaderRow(
        val title: String,
        yTop: Float,
        height: Float,
        sectionIndex: Int,
    ) : GridRow(yTop, height, sectionIndex)

    private class CellRow(
        sectionIndex: Int,
        val cells: List<EmojiGridCell>,
        val startIndex: Int,
        val count: Int,
        val columns: Int,
        val style: CellStyle,
        yTop: Float,
        height: Float,
    ) : GridRow(yTop, height, sectionIndex)

    private val density = resources.displayMetrics.density
    private fun spToPx(sp: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp, resources.displayMetrics)
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val minFlingVelocity = ViewConfiguration.get(context).scaledMinimumFlingVelocity
    private val maxFlingVelocity = ViewConfiguration.get(context).scaledMaximumFlingVelocity
    private val longPressTimeoutMs = ViewConfiguration.getLongPressTimeout().toLong()

    private val scroller = OverScroller(context)
    private var velocityTracker: VelocityTracker? = null

    // Pre-allocated paints & geometry (never allocated in onDraw / onTouchEvent)
    private val cellTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = spToPx(22f)
        color = Color.WHITE
    }
    private val headerTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.LEFT
        textSize = spToPx(11.5f)
        typeface = Typeface.DEFAULT_BOLD
        color = Color.CYAN
    }
    private val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.DKGRAY
    }
    private val pressedBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0x33FFFFFF
    }
    private val skinToneDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.GRAY
    }
    private val stickyHeaderBgPaint = Paint().apply {
        style = Paint.Style.FILL
        color = Color.BLACK
    }
    private val scrollbarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.GRAY
    }
    private val previewBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.DKGRAY
    }
    private val previewBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.25f * density
        color = Color.CYAN
    }
    private val previewTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = spToPx(34f)
        color = Color.WHITE
    }
    private val skinToneWedgePath = Path()
    private val tempRectF = RectF()
    private val previewRectF = RectF()
    private val cellFontMetrics = Paint.FontMetrics()
    private val headerFontMetrics = Paint.FontMetrics()
    private val previewFontMetrics = Paint.FontMetrics()
    private val previewSizePx = 56f * density
    private val previewCornerRadiusPx = 14f * density
    private val previewGapPx = 6f * density

    // Configuration state
    private var sections: List<EmojiGridSection> = emptyList()
    private var cellStyle: CellStyle = CellStyle.EMOJI
    private var showHeaders: Boolean = true
    private var bgColor: Int = Color.BLACK
    private var textColor: Int = Color.WHITE
    private var accentColor: Int = Color.CYAN
    private var cardBgColor: Int = Color.DKGRAY
    private var pressedBgColor: Int = 0x33FFFFFF
    private var skinToneDotColor: Int = 0x88888888.toInt()

    // Computed layout state
    private val rows = ArrayList<GridRow>(256)
    private val sectionTopOffsets = ArrayList<Float>(16)
    private var totalContentHeight = 0f
    private var currentScrollY = 0f
    private var lastReportedSection = -1
    private var isProgrammaticScroll = false
    private var scrollbarAlpha = 0f
    private var lastScrollEventTimeMs = 0L

    // Dimensions in px
    private val horizontalPaddingPx = 6f * density
    private val topPaddingPx = 4f * density
    private val bottomExtraPaddingPx = 12f * density
    private val cellCornerRadiusPx = 8f * density
    private val cardInsetPx = 3f * density
    private val headerHeightPx = 22f * density
    private val headerStartPaddingPx = 8f * density
    private val skinWedgeSizePx = 4.5f * density
    private val skinWedgeInsetPx = 3.5f * density
    private val scrollbarWidthPx = 3f * density
    private val scrollbarMarginEndPx = 2f * density
    private val scrollbarMinThumbPx = 24f * density

    // Touch tracking state
    private var activePointerId = MotionEvent.INVALID_POINTER_ID
    private var downX = 0f
    private var downY = 0f
    private var lastY = 0f
    private var isVerticalDragging = false
    private var isHorizontalDragging = false
    private var lastX = 0f
    private var pressedRowIndex = -1
    private var pressedColIndex = -1
    private var longPressTriggered = false
    private val horizontalSwipeThresholdPx = 36f * density

    private val longPressRunnable = Runnable {
        if (pressedRowIndex >= 0 && pressedColIndex >= 0 && !isVerticalDragging) {
            val row = rows.getOrNull(pressedRowIndex) as? CellRow ?: return@Runnable
            val cell = row.cells.getOrNull(row.startIndex + pressedColIndex) ?: return@Runnable
            if (row.style == CellStyle.EMOJI) {
                longPressTriggered = true
                val colWidth = (width - horizontalPaddingPx * 2f) / row.columns.coerceAtLeast(1)
                val centerX = horizontalPaddingPx + (pressedColIndex + 0.5f) * colWidth
                val topY = row.yTop - currentScrollY
                onCellLongClick?.invoke(cell, centerX, topY)
                clearPressedCell()
            }
        }
    }

    var onCellClick: ((EmojiGridCell) -> Unit)? = null
    var onCellLongClick: ((cell: EmojiGridCell, anchorX: Float, anchorY: Float) -> Unit)? = null
    var onActiveSectionChanged: ((Int) -> Unit)? = null
    /** Called on a deliberate horizontal swipe (+1 = swipe left / next tab, -1 = swipe right / prev tab). */
    var onHorizontalSwipe: ((direction: Int) -> Unit)? = null

    private val accessibilityHelper = object : ExploreByTouchHelper(this) {
        private val tempBounds = Rect()

        override fun getVirtualViewAt(x: Float, y: Float): Int {
            val contentY = y + currentScrollY
            val rowIdx = findFirstVisibleRowIndex(contentY)
            val row = rows.getOrNull(rowIdx) as? CellRow ?: return INVALID_ID
            if (contentY < row.yTop || contentY > row.yTop + row.height) return INVALID_ID
            val contentWidth = (width - horizontalPaddingPx * 2f).coerceAtLeast(1f)
            val colWidth = contentWidth / row.columns
            val col = ((x - horizontalPaddingPx) / colWidth).toInt()
            if (col !in 0 until row.count) return INVALID_ID
            return (rowIdx shl 8) or col
        }

        override fun getVisibleVirtualViews(virtualViewIds: MutableList<Int>) {
            if (rows.isEmpty() || height <= 0) return
            val scrollTop = currentScrollY
            val scrollBottom = scrollTop + height
            val startRow = findFirstVisibleRowIndex(scrollTop)
            for (rowIdx in startRow until rows.size) {
                val row = rows[rowIdx]
                if (row.yTop > scrollBottom) break
                if (row is CellRow) {
                    for (col in 0 until row.count) {
                        virtualViewIds.add((rowIdx shl 8) or col)
                    }
                }
            }
        }

        override fun onPopulateNodeForVirtualView(
            virtualViewId: Int,
            node: AccessibilityNodeInfoCompat,
        ) {
            val rowIdx = virtualViewId ushr 8
            val col = virtualViewId and 0xFF
            val row = rows.getOrNull(rowIdx) as? CellRow
            val cell = row?.cells?.getOrNull(row.startIndex + col)
            if (row == null || cell == null) {
                node.contentDescription = ""
                tempBounds.setEmpty()
                // ExploreByTouchHelper (androidx.customview:1.1.0) requires boundsInParent on virtual nodes.
                @Suppress("DEPRECATION")
                node.setBoundsInParent(tempBounds)
                return
            }
            val contentWidth = (width - horizontalPaddingPx * 2f).coerceAtLeast(1f)
            val colWidth = contentWidth / row.columns
            val left = (horizontalPaddingPx + col * colWidth).toInt()
            val right = (horizontalPaddingPx + (col + 1) * colWidth).toInt()
            val top = (row.yTop - currentScrollY).toInt()
            val bottom = (row.yTop + row.height - currentScrollY).toInt()
            tempBounds.set(left, top, right, bottom)
            node.contentDescription = cell.accessibilityLabel
            @Suppress("DEPRECATION")
            node.setBoundsInParent(tempBounds)
            node.isClickable = true
            node.addAction(AccessibilityNodeInfoCompat.ACTION_CLICK)
            if (cell.hasSkinTones) {
                node.isLongClickable = true
                node.addAction(AccessibilityNodeInfoCompat.ACTION_LONG_CLICK)
            }
        }

        override fun onPerformActionForVirtualView(
            virtualViewId: Int,
            action: Int,
            arguments: Bundle?,
        ): Boolean {
            val rowIdx = virtualViewId ushr 8
            val col = virtualViewId and 0xFF
            val row = rows.getOrNull(rowIdx) as? CellRow ?: return false
            val cell = row.cells.getOrNull(row.startIndex + col) ?: return false
            return when (action) {
                AccessibilityNodeInfoCompat.ACTION_CLICK -> {
                    onCellClick?.invoke(cell)
                    sendEventForVirtualView(
                        virtualViewId,
                        android.view.accessibility.AccessibilityEvent.TYPE_VIEW_CLICKED,
                    )
                    true
                }
                AccessibilityNodeInfoCompat.ACTION_LONG_CLICK -> {
                    if (cell.hasSkinTones) {
                        val contentWidth = (width - horizontalPaddingPx * 2f).coerceAtLeast(1f)
                        val colWidth = contentWidth / row.columns
                        val centerX = horizontalPaddingPx + (col + 0.5f) * colWidth
                        val topY = row.yTop - currentScrollY
                        onCellLongClick?.invoke(cell, centerX, topY)
                        true
                    } else {
                        false
                    }
                }
                else -> false
            }
        }
    }

    init {
        isClickable = true
        isFocusable = true
        setWillNotDraw(false)
        updatePaintMetrics()
        ViewCompat.setAccessibilityDelegate(this, accessibilityHelper)
    }

    override fun dispatchHoverEvent(event: MotionEvent): Boolean {
        return accessibilityHelper.dispatchHoverEvent(event) || super.dispatchHoverEvent(event)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        return accessibilityHelper.dispatchKeyEvent(event) || super.dispatchKeyEvent(event)
    }

    override fun onFocusChanged(gainFocus: Boolean, direction: Int, previouslyFocusedRect: Rect?) {
        super.onFocusChanged(gainFocus, direction, previouslyFocusedRect)
        accessibilityHelper.onFocusChanged(gainFocus, direction, previouslyFocusedRect)
    }

    fun setThemeColors(
        bgColor: Int,
        textColor: Int,
        accentColor: Int,
        cardBgColor: Int,
        pressedBgColor: Int,
        skinToneDotColor: Int,
    ) {
        if (
            this.bgColor == bgColor &&
            this.textColor == textColor &&
            this.accentColor == accentColor &&
            this.cardBgColor == cardBgColor &&
            this.pressedBgColor == pressedBgColor &&
            this.skinToneDotColor == skinToneDotColor
        ) {
            return
        }
        this.bgColor = bgColor
        this.textColor = textColor
        this.accentColor = accentColor
        this.cardBgColor = cardBgColor
        this.pressedBgColor = pressedBgColor
        this.skinToneDotColor = skinToneDotColor
        stickyHeaderBgPaint.color = bgColor
        headerTextPaint.color = accentColor
        cardBgPaint.color = cardBgColor
        pressedBgPaint.color = pressedBgColor
        skinToneDotPaint.color = skinToneDotColor
        scrollbarPaint.color = skinToneDotColor
        previewBgPaint.color = cardBgColor
        previewBorderPaint.color = accentColor
        previewTextPaint.color = textColor
        previewTextPaint.getFontMetrics(previewFontMetrics)
        invalidate()
    }

    fun setEmojiTypeface(typeface: Typeface?) {
        val next = typeface ?: Typeface.DEFAULT
        if (cellTextPaint.typeface === next) return
        cellTextPaint.typeface = next
        previewTextPaint.typeface = next
        previewTextPaint.getFontMetrics(previewFontMetrics)
        updatePaintMetrics()
        rebuildRows()
        invalidate()
    }

    private val emojiTextSizePx = spToPx(23f)
    private val kaomojiTextSizePx = spToPx(13f)
    private val symbolTextSizePx = spToPx(18f)

    private fun resolveSectionStyle(section: EmojiGridSection): CellStyle = when {
        section.id.startsWith("kao_") -> CellStyle.KAOMOJI
        section.id.startsWith("sym_") -> CellStyle.SYMBOL
        else -> cellStyle
    }

    fun setData(
        sections: List<EmojiGridSection>,
        style: CellStyle,
        showHeaders: Boolean = true,
    ) {
        if (this.sections == sections && this.cellStyle == style && this.showHeaders == showHeaders) {
            return
        }
        val styleChanged = this.cellStyle != style
        // Filter unsupported emoji glyphs once on data load (never in onDraw) to prevent tofu boxes.
        // Skip hasGlyph() on Kaomoji/Symbol sections because multi-char strings like "(^_^)" return false.
        this.sections = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            sections.map { sec ->
                val secStyle = when {
                    sec.id.startsWith("kao_") -> CellStyle.KAOMOJI
                    sec.id.startsWith("sym_") -> CellStyle.SYMBOL
                    else -> style
                }
                if (secStyle == CellStyle.EMOJI) {
                    val supported = sec.items.filter { cell -> cellTextPaint.hasGlyph(cell.text) }
                    if (supported.size == sec.items.size) sec else sec.copy(items = supported)
                } else {
                    sec
                }
            }
        } else {
            sections
        }
        this.cellStyle = style
        this.showHeaders = showHeaders
        if (styleChanged) {
            cellTextPaint.textSize = when (style) {
                CellStyle.EMOJI -> emojiTextSizePx
                CellStyle.KAOMOJI -> kaomojiTextSizePx
                CellStyle.SYMBOL -> symbolTextSizePx
            }
            updatePaintMetrics()
        }
        rebuildRows()
        currentScrollY = currentScrollY.coerceIn(0f, maxScrollY())
        invalidate()
    }

    fun scrollToSection(sectionIndex: Int, smooth: Boolean = true) {
        val targetY = sectionTopOffsets.getOrElse(sectionIndex) { 0f }.coerceIn(0f, maxScrollY())
        scroller.forceFinished(true)
        if (smooth && abs(targetY - currentScrollY) > 1f) {
            isProgrammaticScroll = true
            val dy = (targetY - currentScrollY).toInt()
            scroller.startScroll(0, currentScrollY.toInt(), 0, dy, 220)
            postInvalidateOnAnimation()
        } else {
            isProgrammaticScroll = false
            currentScrollY = targetY
            reportVisibleSection()
            invalidate()
        }
    }

    private fun updatePaintMetrics() {
        cellTextPaint.getFontMetrics(cellFontMetrics)
        headerTextPaint.getFontMetrics(headerFontMetrics)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w != oldw) {
            rebuildRows()
            currentScrollY = currentScrollY.coerceIn(0f, maxScrollY())
        }
    }

    private fun rebuildRows() {
        rows.clear()
        sectionTopOffsets.clear()
        val availableWidth = (width - horizontalPaddingPx * 2f).coerceAtLeast(1f)
        if (width <= 0) {
            totalContentHeight = 0f
            return
        }

        var y = topPaddingPx
        sections.forEachIndexed { secIdx, section ->
            sectionTopOffsets.add(y)
            val secStyle = resolveSectionStyle(section)
            val minCellWidthPx = when (secStyle) {
                CellStyle.EMOJI -> 42f * density
                CellStyle.KAOMOJI -> 104f * density
                CellStyle.SYMBOL -> 46f * density
            }
            val columns = max(1, (availableWidth / minCellWidthPx).toInt())
            val rowHeightPx = when (secStyle) {
                CellStyle.EMOJI -> 42f * density
                CellStyle.KAOMOJI -> 40f * density
                CellStyle.SYMBOL -> 44f * density
            }
            if (showHeaders && section.title.isNotEmpty() && section.items.isNotEmpty()) {
                rows.add(HeaderRow(section.title, y, headerHeightPx, secIdx))
                y += headerHeightPx
            }
            val items = section.items
            var idx = 0
            while (idx < items.size) {
                val count = min(columns, items.size - idx)
                rows.add(
                    CellRow(
                        sectionIndex = secIdx,
                        cells = items,
                        startIndex = idx,
                        count = count,
                        columns = columns,
                        style = secStyle,
                        yTop = y,
                        height = rowHeightPx,
                    )
                )
                y += rowHeightPx
                idx += count
            }
        }
        totalContentHeight = y + bottomExtraPaddingPx
    }

    private fun maxScrollY(): Float = max(0f, totalContentHeight - height)

    private fun wakeScrollbar() {
        scrollbarAlpha = 1f
        lastScrollEventTimeMs = android.os.SystemClock.uptimeMillis()
    }

    override fun computeScroll() {
        if (scroller.computeScrollOffset()) {
            currentScrollY = scroller.currY.toFloat().coerceIn(0f, maxScrollY())
            wakeScrollbar()
            if (!isProgrammaticScroll) {
                reportVisibleSection()
            }
            postInvalidateOnAnimation()
        } else if (isProgrammaticScroll) {
            isProgrammaticScroll = false
        }
    }

    private fun reportVisibleSection() {
        if (rows.isEmpty()) return
        val firstRowIdx = findFirstVisibleRowIndex(currentScrollY + 4f * density)
        val secIdx = rows.getOrNull(firstRowIdx)?.sectionIndex ?: 0
        if (secIdx != lastReportedSection) {
            lastReportedSection = secIdx
            onActiveSectionChanged?.invoke(secIdx)
        }
    }

    private fun findFirstVisibleRowIndex(scrollTop: Float): Int {
        var low = 0
        var high = rows.size - 1
        var result = 0
        while (low <= high) {
            val mid = (low + high) ushr 1
            val row = rows[mid]
            if (row.yTop + row.height >= scrollTop) {
                result = mid
                high = mid - 1
            } else {
                low = mid + 1
            }
        }
        return result
    }

    override fun onDraw(canvas: Canvas) {
        if (rows.isEmpty()) return

        val viewWidth = width.toFloat()
        val viewHeight = height.toFloat()
        val saveCount = canvas.save()
        canvas.clipRect(0f, 0f, viewWidth, viewHeight)
        val scrollTop = currentScrollY
        val scrollBottom = scrollTop + viewHeight
        val contentWidth = (viewWidth - horizontalPaddingPx * 2f).coerceAtLeast(1f)

        val startRow = findFirstVisibleRowIndex(scrollTop)
        val cellTextOffset = -(cellFontMetrics.ascent + cellFontMetrics.descent) * 0.5f
        val headerTextOffset = -(headerFontMetrics.ascent + headerFontMetrics.descent) * 0.5f

        for (i in startRow until rows.size) {
            val row = rows[i]
            if (row.yTop > scrollBottom) break

            val drawTop = row.yTop - scrollTop
            when (row) {
                is HeaderRow -> {
                    val centerY = drawTop + row.height * 0.55f + headerTextOffset
                    canvas.drawText(row.title, horizontalPaddingPx + headerStartPaddingPx, centerY, headerTextPaint)
                }
                is CellRow -> {
                    val colWidth = contentWidth / row.columns
                    val targetSize = when (row.style) {
                        CellStyle.EMOJI -> emojiTextSizePx
                        CellStyle.KAOMOJI -> kaomojiTextSizePx
                        CellStyle.SYMBOL -> symbolTextSizePx
                    }
                    if (cellTextPaint.textSize != targetSize) {
                        cellTextPaint.textSize = targetSize
                        cellTextPaint.getFontMetrics(cellFontMetrics)
                    }
                    val rowTextOffset = -(cellFontMetrics.ascent + cellFontMetrics.descent) * 0.5f
                    val textCenterY = drawTop + row.height * 0.5f + rowTextOffset
                    for (col in 0 until row.count) {
                        val cell = row.cells[row.startIndex + col]
                        val cellLeft = horizontalPaddingPx + col * colWidth
                        val cellRight = cellLeft + colWidth
                        val cellBottom = drawTop + row.height
                        val isPressed = (i == pressedRowIndex && col == pressedColIndex)

                        if (row.style != CellStyle.EMOJI) {
                            tempRectF.set(
                                cellLeft + cardInsetPx,
                                drawTop + cardInsetPx,
                                cellRight - cardInsetPx,
                                cellBottom - cardInsetPx,
                            )
                            canvas.drawRoundRect(tempRectF, cellCornerRadiusPx, cellCornerRadiusPx, cardBgPaint)
                        }

                        if (isPressed) {
                            tempRectF.set(
                                cellLeft + cardInsetPx,
                                drawTop + cardInsetPx,
                                cellRight - cardInsetPx,
                                cellBottom - cardInsetPx,
                            )
                            canvas.drawRoundRect(tempRectF, cellCornerRadiusPx, cellCornerRadiusPx, pressedBgPaint)
                        }

                        cellTextPaint.color = if (cell.isAccentHighlighted) accentColor else textColor
                        val textCenterX = (cellLeft + cellRight) * 0.5f
                        canvas.drawText(cell.text, textCenterX, textCenterY, cellTextPaint)

                        if (cell.hasSkinTones && row.style == CellStyle.EMOJI) {
                            val wx = cellRight - skinWedgeInsetPx
                            val wy = cellBottom - skinWedgeInsetPx
                            skinToneWedgePath.reset()
                            skinToneWedgePath.moveTo(wx, wy)
                            skinToneWedgePath.lineTo(wx - skinWedgeSizePx, wy)
                            skinToneWedgePath.lineTo(wx, wy - skinWedgeSizePx)
                            skinToneWedgePath.close()
                            canvas.drawPath(skinToneWedgePath, skinToneDotPaint)
                        }
                    }
                }
            }
        }

        // Subtle sticky section header so users always know their current category while scrolling
        if (showHeaders && scrollTop > topPaddingPx) {
            val topRow = rows.getOrNull(startRow)
            val activeSecIdx = topRow?.sectionIndex ?: -1
            val activeTitle = if (activeSecIdx in sections.indices) sections[activeSecIdx].title else ""
            if (activeTitle.isNotEmpty()) {
                stickyHeaderBgPaint.alpha = 242
                canvas.drawRect(0f, 0f, viewWidth, headerHeightPx, stickyHeaderBgPaint)
                val centerY = headerHeightPx * 0.55f + headerTextOffset
                canvas.drawText(activeTitle, horizontalPaddingPx + headerStartPaddingPx, centerY, headerTextPaint)
            }
        }

        // Zero-alloc magnified press preview bubble above the user's thumb
        if (
            !isVerticalDragging &&
            !longPressTriggered &&
            pressedRowIndex in rows.indices &&
            pressedColIndex >= 0
        ) {
            val pRow = rows[pressedRowIndex] as? CellRow
            val pCell = if (pRow?.style == CellStyle.EMOJI) pRow.cells.getOrNull(pRow.startIndex + pressedColIndex) else null
            if (pRow != null && pCell != null) {
                val colWidth = contentWidth / pRow.columns
                val centerX = horizontalPaddingPx + (pressedColIndex + 0.5f) * colWidth
                val rowDrawTop = pRow.yTop - scrollTop
                val half = previewSizePx * 0.5f
                val minX = 4f * density
                val maxX = (viewWidth - previewSizePx - minX).coerceAtLeast(minX)
                val left = (centerX - half).coerceIn(minX, maxX)
                val rawTop = rowDrawTop - previewSizePx - previewGapPx
                val top = if (rawTop >= minX) rawTop else (rowDrawTop + pRow.height + previewGapPx).coerceAtMost((viewHeight - previewSizePx - minX).coerceAtLeast(minX))
                previewRectF.set(left, top, left + previewSizePx, top + previewSizePx)
                canvas.drawRoundRect(previewRectF, previewCornerRadiusPx, previewCornerRadiusPx, previewBgPaint)
                canvas.drawRoundRect(previewRectF, previewCornerRadiusPx, previewCornerRadiusPx, previewBorderPaint)
                val pTextY = previewRectF.centerY() - (previewFontMetrics.ascent + previewFontMetrics.descent) * 0.5f
                canvas.drawText(pCell.text, previewRectF.centerX(), pTextY, previewTextPaint)
            }
        }

        // Thin auto-fading vertical scrollbar thumb
        val scrollableRange = maxScrollY()
        if (scrollableRange > 1f && scrollbarAlpha > 0.01f) {
            val thumbHeight = max(
                scrollbarMinThumbPx,
                (viewHeight / totalContentHeight) * viewHeight,
            )
            val scrollFraction = (scrollTop / scrollableRange).coerceIn(0f, 1f)
            val thumbTop = scrollFraction * (viewHeight - thumbHeight)
            val thumbRight = viewWidth - scrollbarMarginEndPx
            val thumbLeft = thumbRight - scrollbarWidthPx
            tempRectF.set(thumbLeft, thumbTop, thumbRight, thumbTop + thumbHeight)
            scrollbarPaint.alpha = (scrollbarAlpha * 165f).toInt().coerceIn(0, 255)
            canvas.drawRoundRect(tempRectF, scrollbarWidthPx * 0.5f, scrollbarWidthPx * 0.5f, scrollbarPaint)

            val elapsed = android.os.SystemClock.uptimeMillis() - lastScrollEventTimeMs
            if (elapsed > 500L && scroller.isFinished && !isVerticalDragging) {
                scrollbarAlpha = (scrollbarAlpha - 0.08f).coerceAtLeast(0f)
                postInvalidateOnAnimation()
            } else if (scroller.isFinished && !isVerticalDragging) {
                postInvalidateOnAnimation()
            }
        }
        canvas.restoreToCount(saveCount)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (velocityTracker == null) {
            velocityTracker = VelocityTracker.obtain()
        }
        velocityTracker?.addMovement(event)

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (!scroller.isFinished) {
                    scroller.abortAnimation()
                }
                isProgrammaticScroll = false
                activePointerId = event.getPointerId(0)
                downX = event.x
                downY = event.y
                lastX = event.x
                lastY = event.y
                isVerticalDragging = false
                isHorizontalDragging = false
                longPressTriggered = false
                updatePressedCell(event.x, event.y)
                if (pressedRowIndex >= 0 && pressedColIndex >= 0) {
                    postDelayed(longPressRunnable, longPressTimeoutMs)
                }
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                val ptrIdx = event.findPointerIndex(activePointerId)
                if (ptrIdx < 0) return true
                val x = event.getX(ptrIdx)
                val y = event.getY(ptrIdx)
                val dx = x - downX
                val dy = y - downY

                if (!isVerticalDragging && !isHorizontalDragging) {
                    if (abs(dy) > touchSlop && abs(dy) >= abs(dx)) {
                        isVerticalDragging = true
                        parent?.requestDisallowInterceptTouchEvent(true)
                        removeCallbacks(longPressRunnable)
                        clearPressedCell()
                    } else if (abs(dx) > touchSlop * 2f && abs(dx) > abs(dy) * 1.5f) {
                        if (onHorizontalSwipe != null) {
                            // Deliberate horizontal swipe: jump cleanly to next/prev category
                            isHorizontalDragging = true
                            parent?.requestDisallowInterceptTouchEvent(true)
                            removeCallbacks(longPressRunnable)
                            clearPressedCell()
                        } else {
                            removeCallbacks(longPressRunnable)
                            clearPressedCell()
                            return false
                        }
                    }
                }

                if (isVerticalDragging) {
                    val deltaY = lastY - y
                    val nextScroll = (currentScrollY + deltaY).coerceIn(0f, maxScrollY())
                    if (nextScroll != currentScrollY) {
                        currentScrollY = nextScroll
                        wakeScrollbar()
                        reportVisibleSection()
                        invalidate()
                    }
                } else if (isHorizontalDragging) {
                    // Subtle rubber-band horizontal feedback while dragging
                    val rubber = (dx * 0.18f).coerceIn(-28f * density, 28f * density)
                    translationX = rubber
                }
                lastX = x
                lastY = y
                return true
            }

            MotionEvent.ACTION_UP -> {
                removeCallbacks(longPressRunnable)
                if (isHorizontalDragging) {
                    val dx = lastX - downX
                    if (abs(dx) >= horizontalSwipeThresholdPx) {
                        val dir = if (dx < 0f) 1 else -1
                        onHorizontalSwipe?.invoke(dir)
                        animate().cancel()
                        translationX = dir * 26f * density
                        alpha = 0.78f
                        animate().translationX(0f).alpha(1f).setDuration(170L).start()
                    } else {
                        animate().cancel()
                        animate().translationX(0f).setDuration(120L).start()
                    }
                } else if (isVerticalDragging) {
                    velocityTracker?.computeCurrentVelocity(1000, maxFlingVelocity.toFloat())
                    val vy = velocityTracker?.getYVelocity(activePointerId) ?: 0f
                    if (abs(vy) >= minFlingVelocity) {
                        scroller.fling(
                            0,
                            currentScrollY.toInt(),
                            0,
                            (-vy).toInt(),
                            0,
                            0,
                            0,
                            maxScrollY().toInt(),
                        )
                        postInvalidateOnAnimation()
                    }
                } else if (!longPressTriggered && pressedRowIndex >= 0 && pressedColIndex >= 0) {
                    val row = rows.getOrNull(pressedRowIndex) as? CellRow
                    val cell = row?.cells?.getOrNull(row.startIndex + pressedColIndex)
                    if (cell != null) {
                        announceForAccessibility(cell.text)
                        onCellClick?.invoke(cell)
                    }
                }
                clearPressedCell()
                recycleVelocityTracker()
                activePointerId = MotionEvent.INVALID_POINTER_ID
                isVerticalDragging = false
                isHorizontalDragging = false
                parent?.requestDisallowInterceptTouchEvent(false)
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                removeCallbacks(longPressRunnable)
                if (isHorizontalDragging) {
                    animate().cancel()
                    animate().translationX(0f).alpha(1f).setDuration(120L).start()
                }
                clearPressedCell()
                recycleVelocityTracker()
                activePointerId = MotionEvent.INVALID_POINTER_ID
                isVerticalDragging = false
                isHorizontalDragging = false
                parent?.requestDisallowInterceptTouchEvent(false)
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun updatePressedCell(x: Float, y: Float) {
        val contentY = y + currentScrollY
        val rowIdx = findFirstVisibleRowIndex(contentY)
        val row = rows.getOrNull(rowIdx) as? CellRow
        if (row == null || contentY < row.yTop || contentY > row.yTop + row.height) {
            clearPressedCell()
            return
        }
        val contentWidth = (width - horizontalPaddingPx * 2f).coerceAtLeast(1f)
        val colWidth = contentWidth / row.columns
        val col = ((x - horizontalPaddingPx) / colWidth).toInt()
        if (col in 0 until row.count) {
            pressedRowIndex = rowIdx
            pressedColIndex = col
            invalidate()
        } else {
            clearPressedCell()
        }
    }

    private fun clearPressedCell() {
        if (pressedRowIndex != -1 || pressedColIndex != -1) {
            pressedRowIndex = -1
            pressedColIndex = -1
            invalidate()
        }
    }

    private fun recycleVelocityTracker() {
        velocityTracker?.recycle()
        velocityTracker = null
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(longPressRunnable)
        recycleVelocityTracker()
        scroller.forceFinished(true)
        super.onDetachedFromWindow()
    }
}
