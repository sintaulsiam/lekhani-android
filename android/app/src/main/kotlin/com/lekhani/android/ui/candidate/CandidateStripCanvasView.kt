package com.lekhani.android.ui.candidate

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.widget.OverScroller
import com.lekhani.android.theme.KeyboardTheme
import com.lekhani.android.theme.ThemeContrastUtils
import com.lekhani.android.theme.ThemeRegistry
import kotlin.math.abs

/**
 * Hardware-accelerated zero-alloc candidate strip view for active typing mode.
 *
 * Keeps all Paint, RectF, and slot buffers pre-allocated so every keystroke update
 * finishes in < 0.2 ms without Jetpack Compose recomposition or GC jitter.
 */
class CandidateStripCanvasView(context: Context) : View(context) {

    var onCandidateClick: ((CandidateItem) -> Unit)? = null
    var onCandidateLongClick: ((CandidateItem) -> Unit)? = null
    var onShowToolbarClick: (() -> Unit)? = null

    private val density = resources.displayMetrics.density
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val longPressTimeoutMs = ViewConfiguration.getLongPressTimeout().toLong()
    private val scroller = OverScroller(context)
    private var velocityTracker: VelocityTracker? = null

    private val maxSlots = 16
    private val slotItems = arrayOfNulls<CandidateItem>(maxSlots)
    private val slotRects = Array(maxSlots) { RectF() }
    private val slotWidths = FloatArray(maxSlots)
    private var slotCount = 0
    private var totalContentWidth = 0f
    private var scrollXOffset = 0f
    private var pressedIndex = -1
    private var downX = 0f
    private var lastTouchX = 0f
    private var isDragging = false
    private var longPressFired = false
    private val longPressRunnable = Runnable {
        if (pressedIndex in 0 until slotCount && !isDragging) {
            longPressFired = true
            slotItems[pressedIndex]?.let { onCandidateLongClick?.invoke(it) }
        }
    }

    private var activeTheme: KeyboardTheme = ThemeRegistry.THEME_FLOW_TEAL
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val primaryPillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val primaryPillBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.2f * density
    }
    private val pressedPillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeWidth = 1f * density
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = 15.5f * density
        typeface = Typeface.create("sans-serif", Typeface.NORMAL)
    }
    private val primaryTextPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = 15.5f * density
        typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
    }
    private val subLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        textAlign = Paint.Align.LEFT
        textSize = 11.5f * density
        typeface = Typeface.create("sans-serif", Typeface.NORMAL)
    }
    private val chevronPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.9f * density
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val chevronPath = android.graphics.Path()
    private val toolbarBtnW = 36f * density
    private var toolbarBtnPressed = false
    private val slotSubLabels = arrayOfNulls<String>(maxSlots)
    private val slotTextWidths = FloatArray(maxSlots)
    private val slotSubWidths = FloatArray(maxSlots)
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val scratchRect = RectF()
    private val hPad = 14f * density
    private val inlineSubGap = 5f * density
    private val minSlotW = 54f * density
    private val pillInsetV = 6f * density
    private val pillInsetH = 3f * density
    private val pillCorner = 10f * density
    private val dotRadius = 2.4f * density

    init {
        isClickable = true
        isFocusable = false
        applyTheme(activeTheme)
    }

    fun applyTheme(theme: KeyboardTheme, transparentBackground: Boolean = false) {
        activeTheme = theme
        val baseStripColor = if (theme.hasGradient()) theme.bgGradStart else theme.backgroundColor
        val useTransparent = transparentBackground ||
            (!theme.hasGradient() && theme.surfaceStyle == com.lekhani.android.theme.KeySurfaceStyle.FROSTED_GLASS)
        bgPaint.color = if (useTransparent) android.graphics.Color.TRANSPARENT else baseStripColor
        primaryPillPaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(theme.accentColor, 0x2E)
        primaryPillBorderPaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(theme.accentColor, 0xAA)
        pressedPillPaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(theme.labelColor, 0x1A)
        dividerPaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(theme.labelColor, 0x18)
        textPaint.color = theme.labelColor
        val primaryBg = androidx.core.graphics.ColorUtils.compositeColors(primaryPillPaint.color, baseStripColor)
        primaryTextPaint.color = ThemeContrastUtils.bestForegroundArgb(primaryBg)
        subLabelPaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(theme.labelColor, 0xA8)
        chevronPaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(theme.labelColor, 0xCC)
        dotPaint.color = theme.accentColor
        invalidate()
    }

    fun setCandidates(items: List<CandidateItem>) {
        val prevPrimary = slotItems[0]?.text
        val nextPrimary = items.firstOrNull()?.text
        val count = items.size.coerceAtMost(maxSlots)
        slotCount = count
        var x = 6f * density
        for (i in 0 until count) {
            val item = items[i]
            slotItems[i] = item
            val sub = item.homophones?.takeIf { it.isNotBlank() }
                ?: item.domainHint?.takeIf { it.isNotBlank() }
            slotSubLabels[i] = sub
            val paint = if (item.isPrimary) primaryTextPaint else textPaint
            val textW = paint.measureText(item.text)
            val subW = if (sub != null) subLabelPaint.measureText(sub) else 0f
            slotTextWidths[i] = textW
            slotSubWidths[i] = subW
            val contentW = if (sub != null) textW + inlineSubGap + subW else textW
            val w = (contentW + hPad * 2f).coerceAtLeast(minSlotW)
            slotWidths[i] = w
            slotRects[i].set(x, 0f, x + w, height.toFloat())
            x += w
        }
        for (i in count until maxSlots) {
            slotItems[i] = null
            slotSubLabels[i] = null
            slotTextWidths[i] = 0f
            slotSubWidths[i] = 0f
        }
        totalContentWidth = x + 6f * density
        val viewportW = (width - toolbarBtnW).coerceAtLeast(0f)
        val maxScroll = (totalContentWidth - viewportW).coerceAtLeast(0f)
        scrollXOffset = if (prevPrimary != nextPrimary) 0f else scrollXOffset.coerceIn(0f, maxScroll)
        scroller.forceFinished(true)
        pressedIndex = -1
        contentDescription = if (count > 0) slotItems[0]?.text else null
        invalidate()
    }

    fun removeCandidateText(text: String) {
        var writeIdx = 0
        var x = 6f * density
        for (readIdx in 0 until slotCount) {
            val item = slotItems[readIdx] ?: continue
            if (item.text == text) continue
            slotItems[writeIdx] = item
            slotSubLabels[writeIdx] = slotSubLabels[readIdx]
            val w = slotWidths[readIdx]
            slotWidths[writeIdx] = w
            slotRects[writeIdx].set(x, 0f, x + w, height.toFloat())
            x += w
            writeIdx++
        }
        for (i in writeIdx until maxSlots) {
            slotItems[i] = null
            slotSubLabels[i] = null
        }
        slotCount = writeIdx
        totalContentWidth = x + 6f * density
        val viewportW = (width - toolbarBtnW).coerceAtLeast(0f)
        val maxScroll = (totalContentWidth - viewportW).coerceAtLeast(0f)
        scrollXOffset = scrollXOffset.coerceIn(0f, maxScroll)
        scroller.forceFinished(true)
        pressedIndex = -1
        contentDescription = if (writeIdx > 0) slotItems[0]?.text else null
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val h = (44f * density).toInt()
        setMeasuredDimension(w, h)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        for (i in 0 until slotCount) {
            slotRects[i].top = 0f
            slotRects[i].bottom = h.toFloat()
        }
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.drawRect(0f, 0f, w, h, bgPaint)

        if (slotCount == 0) return

        val textBaselineY = h * 0.5f - (textPaint.ascent() + textPaint.descent()) * 0.5f
        val primaryBaselineY = h * 0.5f - (primaryTextPaint.ascent() + primaryTextPaint.descent()) * 0.5f
        val subBaselineY = h * 0.5f - (subLabelPaint.ascent() + subLabelPaint.descent()) * 0.5f

        // Fixed left toolbar-expand chevron button
        val btnCx = toolbarBtnW * 0.5f
        val btnCy = h * 0.5f
        if (toolbarBtnPressed) {
            canvas.drawCircle(btnCx, btnCy, 14f * density, pressedPillPaint)
        }
        val arrowHalf = 4.5f * density
        chevronPath.reset()
        chevronPath.moveTo(btnCx - arrowHalf * 0.55f, btnCy - arrowHalf)
        chevronPath.lineTo(btnCx + arrowHalf * 0.55f, btnCy)
        chevronPath.lineTo(btnCx - arrowHalf * 0.55f, btnCy + arrowHalf)
        canvas.drawPath(chevronPath, chevronPaint)

        // Subtle separator after toolbar button
        canvas.drawLine(toolbarBtnW, h * 0.28f, toolbarBtnW, h * 0.72f, dividerPaint)

        // Horizontally scrollable single-line candidate slots clipped past the toolbar button
        val viewportW = (w - toolbarBtnW).coerceAtLeast(0f)
        canvas.save()
        canvas.clipRect(toolbarBtnW, 0f, w, h)
        canvas.translate(toolbarBtnW - scrollXOffset, 0f)

        for (i in 0 until slotCount) {
            val item = slotItems[i] ?: continue
            val subLabel = slotSubLabels[i]
            val rect = slotRects[i]
            val rightScreen = rect.right - scrollXOffset
            val leftScreen = rect.left - scrollXOffset
            if (rightScreen < 0f || leftScreen > viewportW) continue

            if (item.isPrimary) {
                scratchRect.set(
                    rect.left + pillInsetH,
                    pillInsetV,
                    rect.right - pillInsetH,
                    h - pillInsetV,
                )
                val r = (h - pillInsetV * 2f) * 0.5f
                canvas.drawRoundRect(scratchRect, r, r, primaryPillPaint)
                canvas.drawRoundRect(scratchRect, r, r, primaryPillBorderPaint)
            } else if (i == pressedIndex) {
                scratchRect.set(
                    rect.left + pillInsetH,
                    pillInsetV,
                    rect.right - pillInsetH,
                    h - pillInsetV,
                )
                canvas.drawRoundRect(scratchRect, pillCorner, pillCorner, pressedPillPaint)
            }

            if (i > 0 && !item.isPrimary && slotItems[i - 1]?.isPrimary != true) {
                canvas.drawLine(rect.left, h * 0.28f, rect.left, h * 0.72f, dividerPaint)
            }

            val cx = rect.centerX()
            if (subLabel != null) {
                val mainW = slotTextWidths[i]
                val subW = slotSubWidths[i]
                val totalW = mainW + inlineSubGap + subW
                val startX = cx - totalW * 0.5f
                val mainCx = startX + mainW * 0.5f
                val subStartX = startX + mainW + inlineSubGap
                if (item.isPrimary) {
                    canvas.drawText(item.text, mainCx, primaryBaselineY, primaryTextPaint)
                } else {
                    canvas.drawText(item.text, mainCx, textBaselineY, textPaint)
                }
                canvas.drawText(subLabel, subStartX, subBaselineY, subLabelPaint)
            } else {
                if (item.isPrimary) {
                    canvas.drawText(item.text, cx, primaryBaselineY, primaryTextPaint)
                } else {
                    canvas.drawText(item.text, cx, textBaselineY, textPaint)
                }
            }

            if (item.hasVerbParadigm) {
                canvas.drawCircle(rect.right - 9f * density, pillInsetV + 6f * density, dotRadius, dotPaint)
            }
        }

        canvas.restore()
    }

    override fun computeScroll() {
        if (scroller.computeScrollOffset()) {
            val viewportW = (width - toolbarBtnW).coerceAtLeast(0f)
            val maxScroll = (totalContentWidth - viewportW).coerceAtLeast(0f)
            scrollXOffset = scroller.currX.toFloat().coerceIn(0f, maxScroll)
            postInvalidateOnAnimation()
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (slotCount == 0) return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                scroller.forceFinished(true)
                downX = event.x
                lastTouchX = event.x
                isDragging = false
                longPressFired = false
                if (event.x <= toolbarBtnW) {
                    toolbarBtnPressed = true
                    pressedIndex = -1
                    invalidate()
                    return true
                }
                toolbarBtnPressed = false
                val tracker = velocityTracker ?: VelocityTracker.obtain().also { velocityTracker = it }
                tracker.clear()
                tracker.addMovement(event)
                pressedIndex = hitTest(event.x - toolbarBtnW + scrollXOffset)
                if (pressedIndex >= 0) {
                    postDelayed(longPressRunnable, longPressTimeoutMs)
                }
                invalidate()
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (toolbarBtnPressed) {
                    if (event.x > toolbarBtnW) toolbarBtnPressed = false
                    invalidate()
                    return true
                }
                velocityTracker?.addMovement(event)
                val dx = event.x - lastTouchX
                lastTouchX = event.x
                if (!isDragging && abs(event.x - downX) > touchSlop) {
                    isDragging = true
                    parent?.requestDisallowInterceptTouchEvent(true)
                    removeCallbacks(longPressRunnable)
                    pressedIndex = -1
                }
                if (isDragging) {
                    val viewportW = (width - toolbarBtnW).coerceAtLeast(0f)
                    val maxScroll = (totalContentWidth - viewportW).coerceAtLeast(0f)
                    scrollXOffset = (scrollXOffset - dx).coerceIn(0f, maxScroll)
                    invalidate()
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                if (toolbarBtnPressed) {
                    toolbarBtnPressed = false
                    invalidate()
                    if (event.x <= toolbarBtnW) {
                        onShowToolbarClick?.invoke()
                    }
                    return true
                }
                removeCallbacks(longPressRunnable)
                velocityTracker?.addMovement(event)
                if (isDragging) {
                    velocityTracker?.computeCurrentVelocity(1000)
                    val vx = -(velocityTracker?.xVelocity ?: 0f).toInt()
                    val viewportW = (width - toolbarBtnW).coerceAtLeast(0f)
                    val maxScroll = (totalContentWidth - viewportW).coerceAtLeast(0f).toInt()
                    scroller.fling(scrollXOffset.toInt(), 0, vx, 0, 0, maxScroll, 0, 0)
                    postInvalidateOnAnimation()
                } else if (!longPressFired && pressedIndex in 0 until slotCount) {
                    slotItems[pressedIndex]?.let { onCandidateClick?.invoke(it) }
                }
                pressedIndex = -1
                velocityTracker?.clear()
                invalidate()
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                removeCallbacks(longPressRunnable)
                toolbarBtnPressed = false
                pressedIndex = -1
                isDragging = false
                velocityTracker?.clear()
                invalidate()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun hitTest(contentX: Float): Int {
        for (i in 0 until slotCount) {
            val r = slotRects[i]
            if (contentX >= r.left && contentX <= r.right) {
                return i
            }
        }
        return -1
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(longPressRunnable)
        velocityTracker?.recycle()
        velocityTracker = null
        super.onDetachedFromWindow()
    }
}
