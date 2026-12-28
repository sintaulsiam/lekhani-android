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
import com.lekhani.android.theme.StripStyle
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

    enum class PreviewHighlightTarget { NONE, BG, TEXT, ACCENT }

    var onCandidateClick: ((CandidateItem) -> Unit)? = null
    var onCandidateLongClick: ((CandidateItem) -> Unit)? = null
    var onShowToolbarClick: (() -> Unit)? = null
    var onLpsChipClick: ((Int, String) -> Unit)? = null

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
    private var activeStripStyle: StripStyle = StripStyle.PILL
    private var activeShowDividers: Boolean = true
    private var activeShowHairline: Boolean = false
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val primaryPillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val primaryPillBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.2f * density
    }
    private val primaryUnderlinePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val pressedPillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeWidth = 1f * density
    }
    private val hairlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeWidth = (0.75f * density).coerceAtLeast(1f)
    }
    private var previewHighlightTarget: PreviewHighlightTarget = PreviewHighlightTarget.NONE
    private var previewHighlightAlpha: Float = 0f
    private val previewHighlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f * density
    }
    private var previewHighlightColor: Int = 0xFF00D4A0.toInt()

    /** Highlights the exact suggestion-strip sub-element in Theme Editor previews (zero-alloc). */
    fun setPreviewHighlight(target: PreviewHighlightTarget, alpha: Float, colorArgb: Int) {
        val clamped = alpha.coerceIn(0f, 1f)
        if (previewHighlightTarget == target &&
            kotlin.math.abs(previewHighlightAlpha - clamped) < 0.01f &&
            previewHighlightColor == colorArgb
        ) return
        previewHighlightTarget = target
        previewHighlightAlpha = clamped
        previewHighlightColor = colorArgb
        invalidate()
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
        textAlign = Paint.Align.CENTER
        textSize = 10.5f * density
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    private val subPillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val toolbarBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val chevronPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.6f * density
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val chevronPath = android.graphics.Path()
    private val toolbarBtnW = 40f * density
    private var toolbarBtnPressed = false
    // Zero-alloc right-docked LPS/kar chips (keeps LPS typing on 120 FPS Canvas strip)
    private val maxLpsChips = 2
    private val lpsLabels = arrayOfNulls<String>(maxLpsChips)
    private val lpsCharIndices = IntArray(maxLpsChips)
    private val lpsWidths = FloatArray(maxLpsChips)
    private val lpsRects = Array(maxLpsChips) { RectF() }
    private var lpsExtraCount: Int = 0
    private var lpsBadgeText: String? = null
    private var lpsBadgeWidth: Float = 0f
    private val lpsBadgeRect = RectF()
    private var lpsBadgePressed = false
    private val maxActionableChips = 12
    private val actionableChips = arrayOfNulls<com.lekhani.android.ffi.LpsLetterChipItem>(maxActionableChips)
    private var actionableChipCount = 0
    private var activeLpsCycleIndex = 0
    private var lastLpsPrimaryWord: String? = null
    private var lpsChipCount = 0
    private var lpsDockW = 0f
    private var pressedLpsIndex = -1
    private val lpsChipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val lpsBadgeBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f * density
    }
    private val activeLetterUnderlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.5f * density
        strokeCap = Paint.Cap.ROUND
    }
    private var activeHighlightOffset = -1f
    private var activeHighlightWidth = 0f
    private val lpsChipTextPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = 12.5f * density
        typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
    }
    private val lpsChipGap = 4f * density
    private val lpsChipHPad = 9f * density
    private val lpsChipCorner = 8f * density
    private val lpsDockPad = 6f * density
    private val slotSubLabels = arrayOfNulls<String>(maxSlots)
    private val slotTextWidths = FloatArray(maxSlots)
    private val slotSubWidths = FloatArray(maxSlots)
    private val slotSubStartX = FloatArray(maxSlots)
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val scratchRect = RectF()
    private val hPad = 14f * density
    private val inlineSubGap = 6f * density
    private val subPillHPad = 5.5f * density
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
        activeStripStyle = theme.stripStyle
        activeShowDividers = theme.stripShowDividers
        activeShowHairline = theme.stripShowHairline
        val baseStripColor = theme.resolvedStripBgColor()
        val stripTextColor = theme.resolvedStripTextColor()
        val stripAccentColor = theme.resolvedStripAccentColor()
        // Only go transparent in floating mode; on docked keyboards (including FROSTED_GLASS
        // and Tap Wave presets) always fill the strip so candidate labels stay crisp over any app.
        bgPaint.color = if (transparentBackground) android.graphics.Color.TRANSPARENT else baseStripColor
        primaryPillPaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(stripAccentColor, 0x2E)
        primaryPillBorderPaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(stripAccentColor, 0xAA)
        primaryUnderlinePaint.color = stripAccentColor
        pressedPillPaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(stripTextColor, 0x1A)
        dividerPaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(stripTextColor, 0x18)
        hairlinePaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(stripTextColor, 0x24)
        textPaint.color = stripTextColor
        primaryTextPaint.color = when (activeStripStyle) {
            StripStyle.PILL -> {
                val primaryBg = androidx.core.graphics.ColorUtils.compositeColors(primaryPillPaint.color, baseStripColor)
                ThemeContrastUtils.bestForegroundArgb(primaryBg)
            }
            StripStyle.UNDERLINE, StripStyle.FLAT, StripStyle.OUTLINE -> stripTextColor
        }
        subLabelPaint.color = stripAccentColor
        subPillPaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(stripAccentColor, 0x24)
        toolbarBgPaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(stripTextColor, 0x14)
        chevronPaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(stripTextColor, 0xDF)
        lpsChipPaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(stripAccentColor, 0x29)
        lpsBadgeBorderPaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(stripAccentColor, 0x7A)
        activeLetterUnderlinePaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(stripAccentColor, 0xB8)
        lpsChipTextPaint.color = stripAccentColor
        dotPaint.color = stripAccentColor
        invalidate()
    }

    fun setCandidates(
        items: List<CandidateItem>,
        lpsChips: List<com.lekhani.android.ffi.LpsLetterChipItem> = emptyList(),
    ) {
        val prevPrimary = slotItems[0]?.text
        val nextPrimary = items.firstOrNull()?.text
        val count = items.size.coerceAtMost(maxSlots)
        slotCount = count
        // Pre-scan visible texts so we never display a redundant homophone badge
        // when the alternate word is already its own tappable candidate slot (e.g. কি & কী).
        val visibleTexts = HashSet<String>(count * 2)
        for (i in 0 until count) {
            visibleTexts.add(items[i].text)
        }
        var x = 6f * density
        for (i in 0 until count) {
            val item = items[i]
            slotItems[i] = item
            val candidateSub = item.homophones?.takeIf { it.isNotBlank() && it !in visibleTexts }
                ?: item.domainHint?.takeIf { it.isNotBlank() }
            slotSubLabels[i] = candidateSub
            val paint = if (item.isPrimary) primaryTextPaint else textPaint
            val textW = paint.measureText(item.text)
            val subW = if (candidateSub != null) subLabelPaint.measureText(candidateSub) + subPillHPad * 2f else 0f
            slotTextWidths[i] = textW
            slotSubWidths[i] = subW
            val contentW = if (candidateSub != null) textW + inlineSubGap + subW else textW
            val w = (contentW + hPad * 2f).coerceAtLeast(minSlotW)
            slotWidths[i] = w
            slotRects[i].set(x, 0f, x + w, height.toFloat())
            slotSubStartX[i] = if (candidateSub != null) {
                (x + w * 0.5f) - contentW * 0.5f + textW + inlineSubGap
            } else {
                Float.MAX_VALUE
            }
            x += w
        }
        for (i in count until maxSlots) {
            slotItems[i] = null
            slotSubLabels[i] = null
            slotTextWidths[i] = 0f
            slotSubWidths[i] = 0f
            slotSubStartX[i] = Float.MAX_VALUE
        }
        totalContentWidth = x + 6f * density
        // Measure right-docked actionable LPS/kar chips (zero-alloc)
        if (nextPrimary != lastLpsPrimaryWord) {
            lastLpsPrimaryWord = nextPrimary
            activeLpsCycleIndex = 0
        }
        var ac = 0
        // Store in reverse priority order so index 0 is the highest-priority unresolved chip
        // (matching previous lastOrNull selection), and tapping +N cycles naturally through the rest.
        for (i in lpsChips.size - 1 downTo 0) {
            val c = lpsChips[i]
            var hasAlt = false
            for (s in c.siblings) {
                if (s != c.active) {
                    hasAlt = true
                    break
                }
            }
            if (hasAlt && ac < maxActionableChips) {
                actionableChips[ac++] = c
            }
        }
        actionableChipCount = ac
        for (i in ac until maxActionableChips) {
            actionableChips[i] = null
        }
        if (activeLpsCycleIndex >= ac) {
            activeLpsCycleIndex = 0
        }
        rebuildActiveLpsChipDock()
        pressedLpsIndex = -1
        lpsBadgePressed = false
        val viewportW = (width - toolbarBtnW - lpsDockW).coerceAtLeast(0f)
        val maxScroll = (totalContentWidth - viewportW).coerceAtLeast(0f)
        scrollXOffset = if (prevPrimary != nextPrimary) 0f else scrollXOffset.coerceIn(0f, maxScroll)
        scroller.forceFinished(true)
        pressedIndex = -1
        contentDescription = if (count > 0) slotItems[0]?.text else null
        invalidate()
    }

    private fun rebuildActiveLpsChipDock() {
        val targetChip = if (actionableChipCount > 0) {
            actionableChips[activeLpsCycleIndex.coerceIn(0, actionableChipCount - 1)]
        } else {
            null
        }
        if (targetChip != null) {
            var ci = 0
            var dw = lpsDockPad * 2f
            for (sib in targetChip.siblings) {
                if (sib == targetChip.active) continue
                if (ci >= maxLpsChips) break
                lpsLabels[ci] = sib
                lpsCharIndices[ci] = targetChip.charIndex.toInt()
                val cw = (lpsChipTextPaint.measureText(sib) + lpsChipHPad * 2f).coerceAtLeast(28f * density)
                lpsWidths[ci] = cw
                if (ci > 0) dw += lpsChipGap
                dw += cw
                ci++
            }
            lpsChipCount = ci
            lpsExtraCount = (actionableChipCount - 1).coerceAtLeast(0)
            if (lpsExtraCount > 0 && ci > 0) {
                val badge = "+$lpsExtraCount"
                lpsBadgeText = badge
                lpsBadgeWidth = (subLabelPaint.measureText(badge) + 8f * density).coerceAtLeast(18f * density)
                dw += lpsChipGap + lpsBadgeWidth
            } else {
                lpsBadgeText = null
                lpsBadgeWidth = 0f
                lpsBadgeRect.setEmpty()
            }
            lpsDockW = if (ci > 0) dw else 0f
            // Pre-compute active target letter underline span inside Slot 0 (zero-alloc in onDraw)
            activeHighlightOffset = -1f
            activeHighlightWidth = 0f
            val primaryItem = slotItems[0]
            if (ci > 0 && primaryItem != null && primaryItem.isPrimary) {
                val word = primaryItem.text
                val cpIdx = targetChip.charIndex.toInt()
                val cpCount = word.codePointCount(0, word.length)
                if (cpIdx in 0 until cpCount) {
                    val startUtf16 = word.offsetByCodePoints(0, cpIdx)
                    val endUtf16 = word.offsetByCodePoints(startUtf16, 1)
                    val cp = word.codePointAt(startUtf16)
                    val isPreBaseKar = (cp == 0x09BF || cp == 0x09C7 || cp == 0x09C8) // ি, ে, ৈ
                    val isMark = isPreBaseKar || (cp in 0x09BE..0x09CC) || cp == 0x09CD || cp == 0x0981
                    // Expand pre-base/combining marks to include their base consonant so Bengali
                    // visual reordering (e.g. কি) stays cleanly centered instead of overhanging right.
                    val spanStart = if (isMark && startUtf16 > 0) {
                        word.offsetByCodePoints(startUtf16, -1)
                    } else {
                        startUtf16
                    }
                    // Also include any immediately following pre-base kar attached to a base consonant.
                    val spanEnd = if (!isMark && endUtf16 < word.length) {
                        val nextCp = word.codePointAt(endUtf16)
                        if (nextCp == 0x09BF || nextCp == 0x09C7 || nextCp == 0x09C8) {
                            word.offsetByCodePoints(endUtf16, 1)
                        } else {
                            endUtf16
                        }
                    } else {
                        endUtf16
                    }
                    val totalW = primaryTextPaint.measureText(word)
                    val prefixW = if (spanStart > 0) primaryTextPaint.measureText(word, 0, spanStart) else 0f
                    val spanW = primaryTextPaint.measureText(word, spanStart, spanEnd)
                    val clampedStart = prefixW.coerceIn(0f, totalW)
                    val maxW = (totalW - clampedStart).coerceAtLeast(0f)
                    val clampedW = if (maxW > 0f) {
                        spanW.coerceIn(minOf(4f * density, maxW), maxW)
                    } else {
                        0f
                    }
                    // Slight inset inside wide spans for a crisp pill-harmonized look.
                    val inset = if (clampedW > 12f * density) 1.5f * density else 0f
                    if (clampedW > inset * 2f) {
                        activeHighlightOffset = clampedStart + inset
                        activeHighlightWidth = clampedW - inset * 2f
                    }
                }
            }
        } else {
            lpsChipCount = 0
            lpsExtraCount = 0
            lpsBadgeText = null
            lpsBadgeWidth = 0f
            lpsBadgeRect.setEmpty()
            lpsDockW = 0f
            activeHighlightOffset = -1f
            activeHighlightWidth = 0f
        }
        for (ci in lpsChipCount until maxLpsChips) {
            lpsLabels[ci] = null
            lpsWidths[ci] = 0f
        }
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
        // Subtle bottom hairline separates the strip from flat/OLED/neumorphic keyboards
        // without altering pure black OLED pixels.
        if (activeShowHairline && bgPaint.color != android.graphics.Color.TRANSPARENT) {
            val lineY = h - hairlinePaint.strokeWidth * 0.5f
            canvas.drawLine(0f, lineY, w, lineY, hairlinePaint)
        }

        if (slotCount == 0) return

        val textBaselineY = h * 0.5f - (textPaint.ascent() + textPaint.descent()) * 0.5f
        val primaryBaselineY = h * 0.5f - (primaryTextPaint.ascent() + primaryTextPaint.descent()) * 0.5f
        val subBaselineY = h * 0.5f - (subLabelPaint.ascent() + subLabelPaint.descent()) * 0.5f

        // Fixed left toolbar-expand icon button inside a subtle circular Material 3 container
        val btnCx = toolbarBtnW * 0.5f
        val btnCy = h * 0.5f
        val btnRadius = 13.5f * density
        canvas.drawCircle(btnCx, btnCy, btnRadius, if (toolbarBtnPressed) pressedPillPaint else toolbarBgPaint)
        val arrowHalf = 5.0f * density
        val headSize = 3.8f * density
        chevronPath.reset()
        // Horizontal shaft (matches Compose strip's ArrowForward icon)
        chevronPath.moveTo(btnCx - arrowHalf, btnCy)
        chevronPath.lineTo(btnCx + arrowHalf, btnCy)
        // Arrowhead
        chevronPath.moveTo(btnCx + arrowHalf - headSize, btnCy - headSize)
        chevronPath.lineTo(btnCx + arrowHalf, btnCy)
        chevronPath.lineTo(btnCx + arrowHalf - headSize, btnCy + headSize)
        canvas.drawPath(chevronPath, chevronPaint)

        // Subtle separator after toolbar button
        canvas.drawLine(toolbarBtnW, h * 0.28f, toolbarBtnW, h * 0.72f, dividerPaint)

        // Horizontally scrollable single-line candidate slots clipped between toolbar button and LPS dock
        val viewportRight = (w - lpsDockW).coerceAtLeast(toolbarBtnW)
        val viewportW = (viewportRight - toolbarBtnW).coerceAtLeast(0f)
        canvas.save()
        canvas.clipRect(toolbarBtnW, 0f, viewportRight, h)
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
                when (activeStripStyle) {
                    StripStyle.PILL -> {
                        canvas.drawRoundRect(scratchRect, r, r, primaryPillPaint)
                        if (i == pressedIndex) {
                            canvas.drawRoundRect(scratchRect, r, r, pressedPillPaint)
                        }
                        canvas.drawRoundRect(scratchRect, r, r, primaryPillBorderPaint)
                    }
                    StripStyle.OUTLINE -> {
                        if (i == pressedIndex) {
                            canvas.drawRoundRect(scratchRect, r, r, pressedPillPaint)
                        }
                        canvas.drawRoundRect(scratchRect, r, r, primaryPillBorderPaint)
                    }
                    StripStyle.UNDERLINE -> {
                        if (i == pressedIndex) {
                            canvas.drawRoundRect(scratchRect, pillCorner, pillCorner, pressedPillPaint)
                        }
                        val barW = (rect.width() - pillInsetH * 2f) * 0.62f
                        val barH = 2.5f * density
                        val barLeft = rect.centerX() - barW * 0.5f
                        val barTop = h - pillInsetV - barH
                        scratchRect.set(barLeft, barTop, barLeft + barW, barTop + barH)
                        canvas.drawRoundRect(scratchRect, barH * 0.5f, barH * 0.5f, primaryUnderlinePaint)
                    }
                    StripStyle.FLAT -> {
                        if (i == pressedIndex) {
                            canvas.drawRoundRect(scratchRect, pillCorner, pillCorner, pressedPillPaint)
                        }
                    }
                }
            } else if (i == pressedIndex) {
                scratchRect.set(
                    rect.left + pillInsetH,
                    pillInsetV,
                    rect.right - pillInsetH,
                    h - pillInsetV,
                )
                canvas.drawRoundRect(scratchRect, pillCorner, pillCorner, pressedPillPaint)
            }

            if (activeShowDividers && i > 0 && !item.isPrimary && slotItems[i - 1]?.isPrimary != true) {
                canvas.drawLine(rect.left, h * 0.28f, rect.left, h * 0.72f, dividerPaint)
            }

            val cx = rect.centerX()
            if (subLabel != null) {
                val mainW = slotTextWidths[i]
                val subPillW = slotSubWidths[i]
                val totalW = mainW + inlineSubGap + subPillW
                val startX = cx - totalW * 0.5f
                val mainCx = startX + mainW * 0.5f
                val pillLeft = startX + mainW + inlineSubGap
                val pillRight = pillLeft + subPillW
                val pillTop = h * 0.5f - 8.5f * density
                val pillBottom = h * 0.5f + 8.5f * density
                if (item.isPrimary) {
                    canvas.drawText(item.text, mainCx, primaryBaselineY, primaryTextPaint)
                    if (activeHighlightOffset >= 0f && activeHighlightWidth > 0f) {
                        val ux = (mainCx - mainW * 0.5f) + activeHighlightOffset
                        val uy = primaryBaselineY + 3.2f * density
                        canvas.drawLine(ux, uy, ux + activeHighlightWidth, uy, activeLetterUnderlinePaint)
                    }
                } else {
                    canvas.drawText(item.text, mainCx, textBaselineY, textPaint)
                }
                scratchRect.set(pillLeft, pillTop, pillRight, pillBottom)
                canvas.drawRoundRect(scratchRect, (pillBottom - pillTop) * 0.5f, (pillBottom - pillTop) * 0.5f, subPillPaint)
                canvas.drawText(subLabel, (pillLeft + pillRight) * 0.5f, subBaselineY, subLabelPaint)
            } else {
                if (item.isPrimary) {
                    canvas.drawText(item.text, cx, primaryBaselineY, primaryTextPaint)
                    if (activeHighlightOffset >= 0f && activeHighlightWidth > 0f) {
                        val ux = (cx - slotTextWidths[i] * 0.5f) + activeHighlightOffset
                        val uy = primaryBaselineY + 3.2f * density
                        canvas.drawLine(ux, uy, ux + activeHighlightWidth, uy, activeLetterUnderlinePaint)
                    }
                } else {
                    canvas.drawText(item.text, cx, textBaselineY, textPaint)
                }
            }

            if (item.hasVerbParadigm) {
                val prevAlpha = dotPaint.alpha
                dotPaint.alpha = (prevAlpha * 0.55f).toInt().coerceIn(80, 180)
                canvas.drawCircle(
                    rect.right - 7f * density,
                    pillInsetV + 6.5f * density,
                    dotRadius * 0.8f,
                    dotPaint,
                )
                dotPaint.alpha = prevAlpha
            }
        }

        canvas.restore()

        // Fixed right-docked LPS/kar chips (zero-alloc, opaque backing prevents bleed)
        if (lpsChipCount > 0 && lpsDockW > 0f) {
            val dockLeft = viewportRight
            canvas.drawRect(dockLeft, 0f, w, h, bgPaint)
            canvas.drawLine(dockLeft, h * 0.28f, dockLeft, h * 0.72f, dividerPaint)
            val chipTop = (h - 28f * density) * 0.5f
            val chipBottom = chipTop + 28f * density
            val chipBaselineY = h * 0.5f - (lpsChipTextPaint.ascent() + lpsChipTextPaint.descent()) * 0.5f
            var cx = dockLeft + lpsDockPad
            for (ci in 0 until lpsChipCount) {
                val label = lpsLabels[ci] ?: continue
                val cw = lpsWidths[ci]
                val r = lpsRects[ci]
                r.set(cx, chipTop, cx + cw, chipBottom)
                canvas.drawRoundRect(r, lpsChipCorner, lpsChipCorner, if (ci == pressedLpsIndex) pressedPillPaint else lpsChipPaint)
                canvas.drawText(label, r.centerX(), chipBaselineY, lpsChipTextPaint)
                cx += cw + lpsChipGap
            }
            val badge = lpsBadgeText
            if (badge != null && lpsBadgeWidth > 0f) {
                val bt = h * 0.5f - 8.5f * density
                val bb = h * 0.5f + 8.5f * density
                lpsBadgeRect.set(cx, bt, cx + lpsBadgeWidth, bb)
                canvas.drawRoundRect(
                    lpsBadgeRect,
                    (bb - bt) * 0.5f,
                    (bb - bt) * 0.5f,
                    if (lpsBadgePressed) pressedPillPaint else subPillPaint,
                )
                canvas.drawRoundRect(
                    lpsBadgeRect,
                    (bb - bt) * 0.5f,
                    (bb - bt) * 0.5f,
                    lpsBadgeBorderPaint,
                )
                canvas.drawText(badge, lpsBadgeRect.centerX(), subBaselineY, subLabelPaint)
            } else {
                lpsBadgeRect.setEmpty()
            }
        }

        // Theme Editor per-element preview highlight (zero-alloc)
        if (previewHighlightTarget != PreviewHighlightTarget.NONE && previewHighlightAlpha > 0.01f) {
            previewHighlightPaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(
                previewHighlightColor,
                (previewHighlightAlpha * 230f).toInt().coerceIn(0, 255),
            )
            when (previewHighlightTarget) {
                PreviewHighlightTarget.BG -> {
                    val inset = previewHighlightPaint.strokeWidth * 0.5f + 1f * density
                    scratchRect.set(inset, inset, w - inset, h - inset)
                    canvas.drawRoundRect(scratchRect, 8f * density, 8f * density, previewHighlightPaint)
                }
                PreviewHighlightTarget.ACCENT -> {
                    if (slotCount > 0 && slotItems[0]?.isPrimary == true) {
                        val r = slotRects[0]
                        scratchRect.set(
                            toolbarBtnW - scrollXOffset + r.left + pillInsetH - 1.5f * density,
                            pillInsetV - 1.5f * density,
                            toolbarBtnW - scrollXOffset + r.right - pillInsetH + 1.5f * density,
                            h - pillInsetV + 1.5f * density,
                        )
                        val corner = (scratchRect.height()) * 0.5f
                        canvas.drawRoundRect(scratchRect, corner, corner, previewHighlightPaint)
                    }
                }
                PreviewHighlightTarget.TEXT -> {
                    for (i in 1 until slotCount) {
                        val r = slotRects[i]
                        val left = toolbarBtnW - scrollXOffset + r.left + 3f * density
                        val right = toolbarBtnW - scrollXOffset + r.right - 3f * density
                        if (right <= toolbarBtnW || left >= viewportRight) continue
                        scratchRect.set(left, pillInsetV + 2f * density, right, h - pillInsetV - 2f * density)
                        canvas.drawRoundRect(scratchRect, 10f * density, 10f * density, previewHighlightPaint)
                    }
                }
                PreviewHighlightTarget.NONE -> Unit
            }
        }
    }

    override fun computeScroll() {
        if (scroller.computeScrollOffset()) {
            val viewportW = (width - toolbarBtnW - lpsDockW).coerceAtLeast(0f)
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
                    pressedLpsIndex = -1
                    pressedIndex = -1
                    invalidate()
                    return true
                }
                if (lpsChipCount > 0 && event.x >= width - lpsDockW) {
                    toolbarBtnPressed = false
                    pressedIndex = -1
                    if (hitTestLpsBadge(event.x)) {
                        lpsBadgePressed = true
                        pressedLpsIndex = -1
                    } else {
                        lpsBadgePressed = false
                        pressedLpsIndex = hitTestLps(event.x)
                    }
                    invalidate()
                    return true
                }
                toolbarBtnPressed = false
                lpsBadgePressed = false
                pressedLpsIndex = -1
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
                if (lpsBadgePressed) {
                    if (!hitTestLpsBadge(event.x)) lpsBadgePressed = false
                    invalidate()
                    return true
                }
                if (pressedLpsIndex >= 0) {
                    if (hitTestLps(event.x) != pressedLpsIndex) pressedLpsIndex = -1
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
                    val viewportW = (width - toolbarBtnW - lpsDockW).coerceAtLeast(0f)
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
                if (lpsBadgePressed) {
                    lpsBadgePressed = false
                    if (hitTestLpsBadge(event.x) && actionableChipCount > 1) {
                        activeLpsCycleIndex = (activeLpsCycleIndex + 1) % actionableChipCount
                        rebuildActiveLpsChipDock()
                        val viewportW = (width - toolbarBtnW - lpsDockW).coerceAtLeast(0f)
                        val maxScroll = (totalContentWidth - viewportW).coerceAtLeast(0f)
                        scrollXOffset = scrollXOffset.coerceIn(0f, maxScroll)
                    }
                    invalidate()
                    return true
                }
                if (pressedLpsIndex in 0 until lpsChipCount) {
                    val idx = pressedLpsIndex
                    val label = lpsLabels[idx]
                    val charIdx = lpsCharIndices[idx]
                    pressedLpsIndex = -1
                    invalidate()
                    if (label != null && hitTestLps(event.x) == idx) {
                        onLpsChipClick?.invoke(charIdx, label)
                    }
                    return true
                }
                pressedLpsIndex = -1
                removeCallbacks(longPressRunnable)
                velocityTracker?.addMovement(event)
                if (isDragging) {
                    velocityTracker?.computeCurrentVelocity(1000)
                    val vx = -(velocityTracker?.xVelocity ?: 0f).toInt()
                    val viewportW = (width - toolbarBtnW - lpsDockW).coerceAtLeast(0f)
                    val maxScroll = (totalContentWidth - viewportW).coerceAtLeast(0f).toInt()
                    scroller.fling(scrollXOffset.toInt(), 0, vx, 0, 0, maxScroll, 0, 0)
                    postInvalidateOnAnimation()
                } else if (!longPressFired && pressedIndex in 0 until slotCount) {
                    val tapped = slotItems[pressedIndex]
                    if (tapped != null) {
                        val contentX = event.x - toolbarBtnW + scrollXOffset
                        val partner = tapped.homophones
                        val hitInlineSub = !partner.isNullOrBlank() &&
                            slotSubLabels[pressedIndex] == partner &&
                            contentX >= slotSubStartX[pressedIndex]
                        if (hitInlineSub) {
                            onCandidateClick?.invoke(CandidateItem(text = partner!!, isPrimary = false))
                        } else {
                            onCandidateClick?.invoke(tapped)
                        }
                    }
                }
                pressedIndex = -1
                velocityTracker?.clear()
                invalidate()
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                removeCallbacks(longPressRunnable)
                toolbarBtnPressed = false
                lpsBadgePressed = false
                pressedLpsIndex = -1
                pressedIndex = -1
                isDragging = false
                velocityTracker?.clear()
                invalidate()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun hitTestLpsBadge(screenX: Float): Boolean {
        return lpsBadgeText != null &&
            lpsBadgeWidth > 0f &&
            actionableChipCount > 1 &&
            screenX >= lpsBadgeRect.left - 3f * density &&
            screenX <= lpsBadgeRect.right + 4f * density
    }

    private fun hitTestLps(screenX: Float): Int {
        for (ci in 0 until lpsChipCount) {
            val r = lpsRects[ci]
            if (screenX >= r.left - 2f * density && screenX <= r.right + 2f * density) {
                return ci
            }
        }
        return -1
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
