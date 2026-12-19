package com.lekhani.android.ime

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Icon
import android.os.Build
import android.util.Log
import android.util.Size
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InlineSuggestionsRequest
import android.view.inputmethod.InlineSuggestionsResponse
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.inline.InlinePresentationSpec
import androidx.annotation.RequiresApi
import androidx.autofill.inline.UiVersions
import androidx.autofill.inline.common.ImageViewStyle
import androidx.autofill.inline.common.TextViewStyle
import androidx.autofill.inline.common.ViewStyle
import androidx.autofill.inline.v1.InlineSuggestionUi
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import com.lekhani.android.R
import com.lekhani.android.theme.KeyboardTheme

/**
 * Self-contained Android 11+ Inline Autofill / OTP suggestion strip controller.
 *
 * Manages the horizontal suggestion strip view, theme-synced [InlineSuggestionUi] styling,
 * async inflation generation guards, and visibility across IME input modes.
 */
class InlineAutofillController(private val tag: String = "InlineAutofill") {

    private var scrollView: HorizontalScrollView? = null
    private var container: LinearLayout? = null
    private var generation: Int = 0

    fun createAndAttach(context: Context, parent: LinearLayout, backgroundColor: Int): HorizontalScrollView {
        val density = context.resources.displayMetrics.density
        val chipsContainer = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding((6 * density).toInt(), (2 * density).toInt(), (6 * density).toInt(), (2 * density).toInt())
            clipChildren = true
            clipToPadding = true
        }
        val scroller = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            isFillViewport = false
            visibility = View.GONE
            setBackgroundColor(backgroundColor)
            addView(
                chipsContainer,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.MATCH_PARENT,
                ),
            )
        }
        container = chipsContainer
        scrollView = scroller
        parent.addView(
            scroller,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (40 * density).toInt(),
            ),
        )
        return scroller
    }

    fun setBackgroundColor(color: Int) {
        scrollView?.setBackgroundColor(color)
    }

    fun hide() {
        scrollView?.visibility = View.GONE
    }

    fun showIfPopulated() {
        scrollView?.visibility = if ((container?.childCount ?: 0) > 0) View.VISIBLE else View.GONE
    }

    fun clear() {
        generation++
        container?.removeAllViews()
        scrollView?.visibility = View.GONE
    }

    fun release() {
        clear()
        container = null
        scrollView = null
    }

    @RequiresApi(Build.VERSION_CODES.R)
    fun buildRequest(context: Context, activeTheme: KeyboardTheme): InlineSuggestionsRequest? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        return try {
            val density = context.resources.displayMetrics.density
            val minW = (64 * density).toInt()
            val minH = (32 * density).toInt()
            val maxW = (240 * density).toInt()
            val maxH = (36 * density).toInt()
            val padH = (12 * density).toInt()
            val padV = (4 * density).toInt()
            val marginH = (4 * density).toInt()

            val chipColor = ColorUtils.blendARGB(activeTheme.keyNormalColor, activeTheme.accentColor, 0.14f)
            val chipBgIcon = Icon.createWithResource(context, R.drawable.bg_inline_autofill_chip).apply {
                setTint(chipColor)
            }
            val secondaryText = ColorUtils.setAlphaComponent(activeTheme.labelColor, 0xB8)

            val style = InlineSuggestionUi.newStyleBuilder()
                .setChipStyle(
                    ViewStyle.Builder()
                        .setBackground(chipBgIcon)
                        .setPadding(padH, padV, padH, padV)
                        .setLayoutMargin(marginH, 0, marginH, 0)
                        .build(),
                )
                .setStartIconStyle(
                    ImageViewStyle.Builder()
                        .setLayoutMargin(0, 0, (6 * density).toInt(), 0)
                        .build(),
                )
                .setTitleStyle(
                    TextViewStyle.Builder()
                        .setTextColor(activeTheme.labelColor)
                        .setTextSize(13f)
                        .setTypeface("sans-serif-medium", Typeface.NORMAL)
                        .build(),
                )
                .setSubtitleStyle(
                    TextViewStyle.Builder()
                        .setTextColor(secondaryText)
                        .setTextSize(11f)
                        .build(),
                )
                .setEndIconStyle(
                    ImageViewStyle.Builder()
                        .setLayoutMargin((6 * density).toInt(), 0, 0, 0)
                        .build(),
                )
                .build()

            val stylesBundle = UiVersions.newStylesBuilder()
                .addStyle(style)
                .build()

            val spec = InlinePresentationSpec.Builder(Size(minW, minH), Size(maxW, maxH))
                .setStyle(stylesBundle)
                .build()

            InlineSuggestionsRequest.Builder(listOf(spec))
                .setMaxSuggestionCount(6)
                .build()
        } catch (e: Exception) {
            Log.w(tag, "Failed to build InlineSuggestionsRequest: ${e.message}")
            null
        }
    }

    @RequiresApi(Build.VERSION_CODES.R)
    fun handleResponse(
        context: Context,
        response: InlineSuggestionsResponse,
        isKeyboardMode: () -> Boolean,
    ): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return false
        clear()
        val suggestions = response.inlineSuggestions
        if (suggestions.isEmpty()) return false

        val gen = generation
        val chipsContainer = container ?: return false
        val scroller = scrollView ?: return false
        val density = context.resources.displayMetrics.density
        val marginH = (3 * density).toInt()
        val executor = ContextCompat.getMainExecutor(context)
        val size = Size(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)

        suggestions.forEach { suggestion ->
            try {
                suggestion.inflate(context, size, executor) { inlineView ->
                    if (gen != generation || inlineView == null) return@inflate
                    inlineView.setZOrderedOnTop(false)
                    val lp = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                    ).apply {
                        leftMargin = marginH
                        rightMargin = marginH
                    }
                    chipsContainer.addView(inlineView, lp)
                    if (isKeyboardMode()) {
                        scroller.visibility = View.VISIBLE
                    }
                }
            } catch (e: Exception) {
                Log.w(tag, "Failed to inflate inline suggestion: ${e.message}")
            }
        }
        return true
    }

    companion object {
        fun resolveBackgroundColor(isFloating: Boolean, themeBackgroundColor: Int): Int =
            if (isFloating) Color.TRANSPARENT else themeBackgroundColor
    }
}
