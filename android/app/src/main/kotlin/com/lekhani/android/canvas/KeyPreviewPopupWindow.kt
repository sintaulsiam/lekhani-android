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

    // ── PopupWindow ───────────────────────────────────────────────────────────

    private val popup = PopupWindow(
        previewView,
        1,  // width set dynamically on show()
        1,  // height set dynamically on show()
        false,
    ).apply {
        isClippingEnabled = false       // Allow drawing above the IME strip
        isTouchable = false             // Pass all touches through to the keyboard
        animationStyle = 0              // Zero fade/window-transition delay on rapid typing
        setBackgroundDrawable(null)     // Prevent default rectangular window frame/shadow
        elevation = 0f                  // Shadow is drawn cleanly inside PreviewView itself
    }

    val isShowing: Boolean get() = popup.isShowing && previewView.visibility == View.VISIBLE

    // ── Public API ────────────────────────────────────────────────────────────

    fun applyTheme(theme: KeyboardTheme) {
        previewView.applyTheme(theme)
    }

    /**
     * Show or reposition the key preview bubble.
     *
     * @param anchor       The [KeyboardCanvasView] that owns this popup.
     * @param label        The character string to display (respects shift state).
     * @param keyLeft      Key left edge in view-local px.
     * @param keyTop       Key top edge in view-local px.
     * @param keyRight     Key right edge in view-local px.
     * @param keyBottom    Key bottom edge in view-local px.
     * @param density      Display density for dp→px conversions.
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
        val keyW = keyRight - keyLeft
        val keyH = keyBottom - keyTop

        val popupW = (keyW * 1.35f).coerceAtLeast(48f * density).toInt()
        val popupH = (keyH * 1.25f).coerceAtLeast(50f * density).toInt()

        // Convert key center from view-local to screen coordinates (reuse pre-allocated array)
        anchor.getLocationInWindow(viewLocation)
        val viewX = viewLocation[0]
        val viewY = viewLocation[1]

        val keyCenterX = viewX + keyLeft + keyW / 2f
        // Always place the popup ABOVE the key — no flip needed since we're in window space
        val popupScreenTop = (viewY + keyTop - popupH - 6f * density).toInt()
        val popupScreenLeft = (keyCenterX - popupW / 2f)
            .coerceAtLeast(4f * density)
            .coerceAtMost(anchor.rootView.width - popupW - 4f * density)
            .toInt()

        previewView.setLabel(label)
        if (previewView.visibility != View.VISIBLE) {
            previewView.visibility = View.VISIBLE
        }

        if (popup.isShowing) {
            popup.update(popupScreenLeft, popupScreenTop, popupW, popupH)
        } else {
            popup.width = popupW
            popup.height = popupH
            popup.showAtLocation(anchor, Gravity.NO_GRAVITY, popupScreenLeft, popupScreenTop)
        }
    }

    /**
     * Soft-hide the preview bubble without tearing down its SurfaceFlinger / BLASTBufferQueue
     * or flushing the GPU texture cache on every keystroke.
     */
    fun dismiss() {
        if (previewView.visibility != View.INVISIBLE) {
            previewView.visibility = View.INVISIBLE
        }
    }

    /**
     * Permanently dismiss the underlying PopupWindow when the keyboard detaches from the window
     * so no WindowLeaked exception occurs.
     */
    fun dismissPermanently() {
        previewView.visibility = View.INVISIBLE
        if (popup.isShowing) popup.dismiss()
    }

    // ── Content view implementation ───────────────────────────────────────────

    private class PreviewView(context: Context) : View(context) {

        private var label: String = ""
        private var cornerScale: Float = 1.0f
        private var drawShadow: Boolean = true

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
            invalidate()
        }

        fun setLabel(newLabel: String) {
            val sanitized = com.lekhani.android.model.BengaliDiacriticsFormatter.formatForDisplay(newLabel)
            if (label != sanitized) {
                label = sanitized
                invalidate()
            }
        }

        override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
            super.onSizeChanged(w, h, oldw, oldh)
            val density = resources.displayMetrics.density
            val inset = (strokePaint.strokeWidth * 0.5f).coerceAtLeast(1f)
            val shadowPad = if (drawShadow) 3f * density else inset
            textPaint.textSize = (h - shadowPad) * 0.42f
            bgRect.set(inset, inset, w - inset, h - shadowPad)
            shadowRect.set(inset, inset + 2f * density, w - inset, h - inset)
        }

        override fun onDraw(canvas: Canvas) {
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
