package com.lekhani.android.ime

import android.view.View
import android.view.animation.PathInterpolator
import com.lekhani.android.ffi.LekhaniLayoutType
import com.lekhani.android.model.KeyboardLayout
import com.lekhani.android.model.NumberSymbolsLayout

/**
 * KeyboardModeController
 *
 * Encapsulates:
 * - View crossfade animation management for mode changes
 * - Numeric / Symbols / Numpad / Phone dialpad mode state machine
 * - Layout resolution for number and symbols views
 */
class KeyboardModeController {

    var isNumericMode: Boolean = false
    var isMoreSymbolsMode: Boolean = false
    var isBengaliDigitsMode: Boolean = false
    var isNumericFieldMode: Boolean = false
    var isPhoneDialpadMode: Boolean = false
    var isPinOnlyFieldMode: Boolean = false
    var isDateTimeFieldMode: Boolean = false
    var previousLayoutBeforeNumeric: LekhaniLayoutType? = null

    private val enterInterpolator = PathInterpolator(0.2f, 0.0f, 0.0f, 1.0f)

    /**
     * Crossfades [activeView] in smoothly over [otherViews] without a 1-frame blank flash,
     * hiding [otherViews] only once the incoming transition completes.
     */
    fun crossfade(activeView: View?, vararg otherViews: View?) {
        val density = activeView?.resources?.displayMetrics?.density ?: 1f
        val slideOffsetPx = 8f * density

        activeView?.let { incoming ->
            if (incoming.visibility == View.VISIBLE && incoming.alpha == 1f && incoming.translationY == 0f) {
                for (view in otherViews) {
                    if (view != null && view !== incoming) {
                        view.animate().cancel()
                        view.visibility = View.GONE
                        view.alpha = 0f
                        view.translationY = 0f
                    }
                }
                return
            }

            incoming.animate().cancel()
            incoming.bringToFront()
            incoming.alpha = 0f
            incoming.translationY = slideOffsetPx
            incoming.visibility = View.VISIBLE
            incoming.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(140)
                .setInterpolator(enterInterpolator)
                .withEndAction {
                    for (view in otherViews) {
                        if (view != null && view !== incoming && incoming.visibility == View.VISIBLE) {
                            view.animate().cancel()
                            view.visibility = View.GONE
                            view.alpha = 0f
                            view.translationY = 0f
                        }
                    }
                }
                .start()
        } ?: run {
            for (view in otherViews) {
                view?.animate()?.cancel()
                view?.visibility = View.GONE
                view?.alpha = 0f
                view?.translationY = 0f
            }
        }
    }

    /**
     * Resolves the appropriate [KeyboardLayout] for numeric / symbols / phone dialpad states.
     */
    fun resolveNumberSymbolsLayout(currentLayoutType: LekhaniLayoutType): KeyboardLayout {
        val isEnglish = currentLayoutType == LekhaniLayoutType.ENGLISH
        return when {
            isPhoneDialpadMode -> NumberSymbolsLayout.phoneDialpadLayout
            isPinOnlyFieldMode -> NumberSymbolsLayout.pinOnlyNumpadLayout
            isDateTimeFieldMode -> NumberSymbolsLayout.dateTimeNumpadLayout
            isNumericFieldMode -> if (isBengaliDigitsMode) NumberSymbolsLayout.bengaliNumpadPinLayout else NumberSymbolsLayout.numpadPinLayout
            isMoreSymbolsMode -> NumberSymbolsLayout.moreSymbolsLayout
            isEnglish -> NumberSymbolsLayout.englishNumericLayout
            isBengaliDigitsMode -> NumberSymbolsLayout.bengaliNumericLayout
            else -> NumberSymbolsLayout.numericLayout
        }
    }

    /**
     * Resets numeric/symbol modes and returns the layout to restore.
     */
    fun restoreAlphaKeyboard(currentLayoutType: LekhaniLayoutType): LekhaniLayoutType {
        isNumericMode = false
        isMoreSymbolsMode = false
        isNumericFieldMode = false
        isPhoneDialpadMode = false
        isPinOnlyFieldMode = false
        isDateTimeFieldMode = false
        val targetLayout = previousLayoutBeforeNumeric ?: currentLayoutType
        previousLayoutBeforeNumeric = null
        return targetLayout
    }

    fun reset() {
        isNumericMode = false
        isMoreSymbolsMode = false
        isNumericFieldMode = false
        isPhoneDialpadMode = false
        isPinOnlyFieldMode = false
        isDateTimeFieldMode = false
        previousLayoutBeforeNumeric = null
    }
}
