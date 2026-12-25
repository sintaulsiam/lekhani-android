package com.lekhani.android.canvas

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.PopupWindow
import com.lekhani.android.theme.KeyboardTheme

/**
 * KeyPreviewPopupWindow
 * A lightweight [PopupWindow] that renders the key-press preview bubble
 * (the "keycap" that floats above the pressed key).
 *
 * Rendering happens in its own window layer — completely outside the
 * [KeyboardCanvasView] bounds — so the bubble is always visible on every row,
 * including row 1, without colliding with the CandidateStripView above.
 *
 * Performance: zero allocations in [PreviewView.onDraw]. All Paint and RectF
 * objects are pre-allocated at construction.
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

    // ── Content view ──────────────────────────────────────────────────────────

    private val previewView = PreviewView(context)

    // Pre-allocated coordinate buffer (zero allocation per tap)
    private val viewLocation = IntArray(2)
    private var lastOverlayX = Int.MIN_VALUE
    private var lastOverlayY = Int.MIN_VALUE
    private var lastOverlayW = -1
    private var lastOverlayH = -1

    // Auto-detach the overlay window 180 ms after the user stops touching keys so it never
    // sits above Messenger/WhatsApp's Send button (or triggers Android 12+ untrusted-touch
    // blocking), while staying alive across rapid consecutive keystrokes (zero BufferQueue churn).
    private val hideOverlayRunnable = Runnable {
        if (!previewView.isBubbleVisible && popup.isShowing) {
            popup.dismiss()
            lastOverlayX = Int.MIN_VALUE
            lastOverlayY = Int.MIN_VALUE
            lastOverlayW = -1
            lastOverlayH = -1
        }
    }

    // ── PopupWindow ───────────────────────────────────────────────────────────
    // Single stationary overlay window spanning the keyboard plus a top headroom margin
    // for row-1 popups. Individual key previews are positioned purely on Canvas inside
    // PreviewView.onDraw() so taps never trigger WindowManager move transactions (no "flying"
    // bubble across keys, no stale position flash, and zero BufferQueue teardown churn).
    private val popup = PopupWindow(
        previewView,
        1,
        1,
        false,
    ).apply {
        isClippingEnabled = false       // Allow drawing above the IME strip
        isTouchable = false             // Pass all touches through
        isFocusable = false             // Never steal input focus
        isOutsideTouchable = false
        inputMethodMode = PopupWindow.INPUT_METHOD_NOT_NEEDED
        animationStyle = 0              // Zero fade/window-transition delay on rapid typing
        setBackgroundDrawable(null)     // Prevent default rectangular window frame/shadow
        elevation = 0f                  // Shadow is drawn cleanly inside PreviewView itself
    }

    val isShowing: Boolean get() = popup.isShowing && previewView.isBubbleVisible

    // ── Public API ────────────────────────────────────────────────────────────

    fun applyTheme(theme: KeyboardTheme) {
        previewView.applyTheme(theme)
    }

    /**
     * Show or reposition the key preview bubble instantly on Canvas.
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
        previewView.removeCallbacks(hideOverlayRunnable)
        val anchorW = anchor.width
        val anchorH = anchor.height
        if (anchorW <= 0 || anchorH <= 0) return

        val keyW = keyRight - keyLeft
        val keyH = keyBottom - keyTop
        val popupW = (keyW * 1.35f).coerceAtLeast(48f * density)
        val popupH = (keyH * 1.25f).coerceAtLeast(50f * density)
        val topHeadroom = (popupH + 16f * density).toInt()

        anchor.getLocationInWindow(viewLocation)
        val overlayX = viewLocation[0]
        val overlayY = viewLocation[1] - topHeadroom
        val overlayW = anchorW
        val overlayH = anchorH + topHeadroom

        if (!popup.isShowing) {
            popup.width = overlayW
            popup.height = overlayH
            popup.showAtLocation(anchor, Gravity.NO_GRAVITY, overlayX, overlayY)
            lastOverlayX = overlayX
            lastOverlayY = overlayY
            lastOverlayW = overlayW
            lastOverlayH = overlayH
        } else if (overlayX != lastOverlayX || overlayY != lastOverlayY ||
            overlayW != lastOverlayW || overlayH != lastOverlayH
        ) {
            popup.update(overlayX, overlayY, overlayW, overlayH)
            lastOverlayX = overlayX
            lastOverlayY = overlayY
            lastOverlayW = overlayW
            lastOverlayH = overlayH
        }

        // Compute bubble bounds in overlay-local Canvas coordinates (instant, zero WM animation)
        val keyCenterX = keyLeft + keyW * 0.5f
        val bubbleLeft = (keyCenterX - popupW * 0.5f)
            .coerceIn(4f * density, (overlayW - popupW - 4f * density).coerceAtLeast(4f * density))
        val bubbleTop = topHeadroom + keyTop - popupH - 6f * density
        previewView.showBubble(
            newLabel = label,
            left = bubbleLeft,
            top = bubbleTop,
            right = bubbleLeft + popupW,
            bottom = bubbleTop + popupH,
            density = density,
        )
    }

    /**
     * Hide the preview bubble immediately on Canvas and schedule overlay detachment 180 ms later
     * so rapid typing keeps zero BufferQueue churn while Messenger/WhatsApp buttons above the
     * keyboard are never covered when idle.
     */
    fun dismiss() {
        previewView.hideBubble()
        previewView.removeCallbacks(hideOverlayRunnable)
        if (popup.isShowing) {
            previewView.postDelayed(hideOverlayRunnable, 180L)
        }
    }

    /**
     * Permanently dismiss the underlying PopupWindow when the keyboard detaches from the window
     * so no WindowLeaked exception occurs.
     */
    fun dismissPermanently() {
        previewView.removeCallbacks(hideOverlayRunnable)
        previewView.hideBubble()
        lastOverlayX = Int.MIN_VALUE
        lastOverlayY = Int.MIN_VALUE
        lastOverlayW = -1
        lastOverlayH = -1
        if (popup.isShowing) popup.dismiss()
    }

    // ── Content view implementation ───────────────────────────────────────────

    private class PreviewView(context: Context) : View(context) {

        private var label: String = ""
        private var cornerScale: Float = 1.0f
        private var drawShadow: Boolean = true
        var isBubbleVisible: Boolean = false
            private set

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
            // Subtle accent-tinted rim on dark/glass themes so the popup visually matches the pressed key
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
            textPaint.textSize = bubbleH * 0.42f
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
