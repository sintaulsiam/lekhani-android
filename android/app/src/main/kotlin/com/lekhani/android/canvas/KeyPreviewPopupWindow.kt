package com.lekhani.android.canvas

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import com.lekhani.android.theme.KeyboardTheme

/**
 * KeyPreviewPopupWindow
 *
 * Gboard-style **in-window** key preview renderer.
 * Draws directly inside a lightweight, zero-touch overlay [View] attached to the IME's own
 * root [FrameLayout] — **no `PopupWindow` is ever created**.
 *
 * Benefits:
 *   - 100% impossible to block Messenger/WhatsApp's Send button or trigger Android 12+
 *     cross-app untrusted-touch blocking (even for 1 ms).
 *   - Zero `SurfaceFlinger` / `BufferQueue` churn, zero flying/sliding animations, zero stale flash.
 *   - Strictly zero runtime allocations inside `onDraw()` / `show()`.
 */
internal data class PopupSurfaceColors(
    val background: Int,
    val stroke: Int,
    val label: Int,
)

/**
 * Composites translucent key/background colors (e.g. Frosted Glass, Midnight Rune, Dragon Scale)
 * before lifting them for elevated popup cards so `Color.rgb()` never strips alpha and turns
 * `0x1EFFFFFF` into solid white behind white text.
 */
internal fun resolvePopupSurfaceColors(theme: KeyboardTheme): PopupSurfaceColors {
    val fallbackBase = if (theme.isDark) 0xFF0B1220.toInt() else 0xFFF8FAFC.toInt()
    val effectiveBg = androidx.core.graphics.ColorUtils.compositeColors(theme.backgroundColor, fallbackBase)
    val compositedKey = androidx.core.graphics.ColorUtils.compositeColors(theme.keyNormalColor, effectiveBg)
    val popupBg = if (theme.isDark) {
        Color.rgb(
            (Color.red(compositedKey) + 20).coerceAtMost(255),
            (Color.green(compositedKey) + 24).coerceAtMost(255),
            (Color.blue(compositedKey) + 32).coerceAtMost(255),
        )
    } else {
        0xFFFFFFFF.toInt()
    }
    val labelColor = if (
        com.lekhani.android.theme.ThemeContrastUtils.contrastRatio(theme.labelColor, popupBg) >= 4.5
    ) {
        theme.labelColor
    } else {
        com.lekhani.android.theme.ThemeContrastUtils.bestForegroundArgb(popupBg)
    }
    val strokeColor = if (theme.isDark) 0x33FFFFFF else 0x1A000000
    return PopupSurfaceColors(background = popupBg, stroke = strokeColor, label = labelColor)
}

internal class KeyPreviewPopupWindow(context: Context) {

    // ── In-window overlay view (never a PopupWindow) ──────────────────────────
    private val previewView = PreviewView(context)
    private val anchorLoc = IntArray(2)
    private val overlayLoc = IntArray(2)
    private var attachedParent: FrameLayout? = null

    val isShowing: Boolean get() = previewView.isBubbleVisible

    /**
     * Attaches the zero-touch preview overlay [View] directly inside the IME root [FrameLayout]
     * so previews render over the candidate strip & keys while remaining 100% inside the IME window.
     */
    fun attachToRoot(root: FrameLayout) {
        if (attachedParent === root && previewView.parent === root) return
        (previewView.parent as? FrameLayout)?.removeView(previewView)
        attachedParent = root
        root.addView(
            previewView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            ),
        )
    }

    /** Returns the underlying overlay view (used by service layer if re-ordering children). */
    fun getOverlayView(): View = previewView

    fun applyTheme(theme: KeyboardTheme) {
        previewView.applyTheme(theme)
    }

    /**
     * Show or reposition the key preview bubble instantly inside the IME's own window.
     */
    fun show(
        anchor: View,
        label: String,
        keyLeft: Float,
        keyTop: Float,
        keyRight: Float,
        keyBottom: Float,
        density: Float,
    ) {
        val parent = attachedParent ?: return
        if (previewView.parent !== parent) return
        val overlayW = previewView.width
        val overlayH = previewView.height
        if (overlayW <= 0 || overlayH <= 0) return

        val keyW = keyRight - keyLeft
        val keyH = keyBottom - keyTop
        val popupW = (keyW * 1.32f).coerceAtLeast(44f * density)
        val popupH = (keyH * 1.15f).coerceAtLeast(44f * density)

        anchor.getLocationInWindow(anchorLoc)
        previewView.getLocationInWindow(overlayLoc)
        val offsetX = (anchorLoc[0] - overlayLoc[0]).toFloat()
        val offsetY = (anchorLoc[1] - overlayLoc[1]).toFloat()

        val keyCenterX = offsetX + keyLeft + keyW * 0.5f
        val bubbleLeft = (keyCenterX - popupW * 0.5f)
            .coerceIn(3f * density, (overlayW - popupW - 3f * density).coerceAtLeast(3f * density))
        // Clamp cleanly inside the IME window (rises into the candidate strip for Row 1, never outside).
        val rawTop = offsetY + keyTop - popupH - 4f * density
        val bubbleTop = rawTop.coerceAtLeast(2f * density)
        val bubbleBottom = (bubbleTop + popupH).coerceAtMost(overlayH - 2f * density)

        previewView.bringToFront()
        previewView.showBubble(
            newLabel = label,
            left = bubbleLeft,
            top = bubbleTop,
            right = bubbleLeft + popupW,
            bottom = bubbleBottom,
            density = density,
        )
    }

    fun dismiss() {
        previewView.hideBubble()
    }

    fun dismissPermanently() {
        previewView.hideBubble()
        (previewView.parent as? FrameLayout)?.removeView(previewView)
        attachedParent = null
    }

    // ── Content view implementation ───────────────────────────────────────────

    private class PreviewView(context: Context) : View(context) {

        private var label: String = ""
        private var cornerScale: Float = 1.0f
        private var drawShadow: Boolean = true
        var isBubbleVisible: Boolean = false
            private set

        init {
            isClickable = false
            isFocusable = false
            isFocusableInTouchMode = false
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        }

        // Always pass every touch straight through to underlying IME views.
        override fun onTouchEvent(event: MotionEvent): Boolean = false

        // Pre-allocated paints (zero allocation in onDraw)
        private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = 0xFF243048.toInt()
        }
        private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
            style = Paint.Style.FILL
            color = 0x4D000000
        }
        private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
            color = 0x33FFFFFF.toInt()
        }
        private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.DITHER_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            color = Color.WHITE
        }

        private val bgRect = RectF()
        private val shadowRect = RectF()

        fun applyTheme(theme: KeyboardTheme) {
            val density = resources.displayMetrics.density
            val colors = resolvePopupSurfaceColors(theme)
            bgPaint.color = colors.background
            strokePaint.color = if (theme.isDark) {
                androidx.core.graphics.ColorUtils.setAlphaComponent(theme.accentColor, 0x88)
            } else {
                colors.stroke
            }
            strokePaint.strokeWidth = (theme.borderWidthDp.coerceIn(0.75f, 1.5f) * density)
            textPaint.color = colors.label
            cornerScale = theme.cornerRadiusScale.coerceIn(0.25f, 1.45f)
            drawShadow = !theme.isFlat && theme.keyShadowDp > 0f
            if (isBubbleVisible) invalidate()
        }

        fun showBubble(
            newLabel: String,
            left: Float,
            top: Float,
            right: Float,
            bottom: Float,
            density: Float,
        ) {
            label = com.lekhani.android.model.BengaliDiacriticsFormatter.formatForDisplay(newLabel)
            val inset = (strokePaint.strokeWidth * 0.5f).coerceAtLeast(1f)
            val shadowPad = if (drawShadow) 3f * density else inset
            val bubbleH = (bottom - top - shadowPad).coerceAtLeast(1f)
            textPaint.textSize = bubbleH * 0.44f
            bgRect.set(left + inset, top + inset, right - inset, bottom - shadowPad)
            shadowRect.set(left + inset, top + inset + 2f * density, right - inset, bottom - inset)
            isBubbleVisible = true
            invalidate()
        }

        fun hideBubble() {
            if (isBubbleVisible) {
                isBubbleVisible = false
                invalidate()
            }
        }

        override fun onDraw(canvas: Canvas) {
            if (!isBubbleVisible || label.isEmpty()) return
            val r = (bgRect.height() * 0.22f * cornerScale).coerceIn(2f, bgRect.height() * 0.42f)
            if (drawShadow) {
                canvas.drawRoundRect(shadowRect, r, r, shadowPaint)
            }
            canvas.drawRoundRect(bgRect, r, r, bgPaint)
            canvas.drawRoundRect(bgRect, r, r, strokePaint)
            val ty = bgRect.centerY() - (textPaint.ascent() + textPaint.descent()) / 2f
            canvas.drawText(label, bgRect.centerX(), ty, textPaint)
        }
    }
}
