package com.lekhani.android.canvas

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.SystemClock
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import androidx.core.view.ViewCompat
import com.lekhani.android.data.settings.KeyboardPreferences
import com.lekhani.android.feedback.LekhaniFeedbackManager
import com.lekhani.android.model.Key
import com.lekhani.android.model.KeyAction
import com.lekhani.android.model.KeyboardLayout
import com.lekhani.android.ime.EnterKeyResolver
import com.lekhani.android.theme.KeyboardTheme
import com.lekhani.android.theme.ThemeRegistry

/**
 * KeyboardCanvasView
 *
 * The 120 FPS hardware-accelerated Canvas keyboard grid for Lekhani.
 *
 * Performance guarantees:
 *   - Zero heap allocations in [onDraw] or [onTouchEvent]
 *   - All Paint, RectF, and path objects pre-allocated in [init] / [onSizeChanged]
 *   - Hardware canvas via android:hardwareAccelerated="true" on the Window
 *   - Touch-to-screen keystroke latency target: < 3 ms
 *
 * Architecture:
 *   [onSizeChanged] ─ compute pixel bounding boxes for every key → [resolvedKeys]
 *   [onDraw]        ─ iterate [resolvedKeys], draw with pre-allocated Paint objects
 *   [onTouchEvent]  ─ Gaussian nearest-key lookup → dispatch to [keyListener]
 *
 * Threading:
 *   All methods run on the main thread (View contract).
 *   The Rust session is called via [keyListener] which is implemented by
 *   [LekhaniInputMethodService] and also runs on the main thread.
 */
class KeyboardCanvasView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    // ── Public interface ──────────────────────────────────────────────────────

    /** Callback interface implemented by LekhaniInputMethodService */
    interface KeyListener {
        fun onKey(key: Key, action: KeyAction)
        fun onKeyWithTouch(key: Key, action: KeyAction, touchX: Float, touchY: Float) {}
        fun clearTouchCoordinates() {}
        fun onGeometryChanged(geometries: List<com.lekhani.android.ffi.KeyGeometryConfig>) {}
        fun onSpaceSwipe(direction: Int) // -1 for previous layout, +1 for next layout
        fun onSpaceSwipeUp() {}
        fun onSpaceLongPress()
        fun onGlideGesture(keys: List<String>)
        fun onCursorMove(deltaChars: Int)
        fun onSwipeDelete(wordCount: Int)
        fun onSwipeDeletePreview(wordCount: Int)
        fun canSwipeDelete(): Boolean = true
        fun canSwipeSwitchLayout(): Boolean = true
        fun onFormFactorChange(newFormFactor: KeyboardPreferences.FormFactor)
    }

    var keyListener: KeyListener? = null

    // ── Theme, Ergonomics & Form Factor state ──────────────────────────────────

    var activeTheme: KeyboardTheme = ThemeRegistry.THEME_FLOW_TEAL
        private set

    var feedbackManager: LekhaniFeedbackManager? = null

    var heightScale: Float = 1.0f
    var marginHDp: Float = 3.0f
    var marginVDp: Float = 4.0f
    var bottomChinPaddingDp: Float = 0f
    var navBarBottomInsetPx: Int = 0
        private set
    var fontScale: Float = 1.0f
    var showKeyBorders: Boolean = false
    var showHomeRowAccents: Boolean = false
    var spacebarSwipeMode: KeyboardPreferences.SpacebarSwipeMode = KeyboardPreferences.SpacebarSwipeMode.LAYOUT_SWITCH
    var spacebarHoldAction: KeyboardPreferences.SpacebarHoldAction = KeyboardPreferences.SpacebarHoldAction.DUAL_GESTURE
    var bottomRowKeyMode: KeyboardPreferences.BottomRowKeyMode = KeyboardPreferences.BottomRowKeyMode.SMART
    var enabledLayoutsCount: Int = 2

    val isBottomRowKeyEmoji: Boolean
        get() = when (bottomRowKeyMode) {
            KeyboardPreferences.BottomRowKeyMode.EMOJI -> true
            KeyboardPreferences.BottomRowKeyMode.LANGUAGE_SWITCH -> false
            KeyboardPreferences.BottomRowKeyMode.SMART -> {
                spacebarSwipeMode == KeyboardPreferences.SpacebarSwipeMode.LAYOUT_SWITCH || enabledLayoutsCount <= 1
            }
        }

    var longPressDelayMs: Long = 300L

    var formFactor: KeyboardPreferences.FormFactor = KeyboardPreferences.FormFactor.STANDARD
        set(value) {
            if (field != value) {
                field = value
                if (width > 0 && height > 0) {
                    computeKeyBounds()
                    invalidate()
                }
            }
        }

    var spaceCursorSlideEnabled: Boolean = true
    var swipeToDeleteEnabled: Boolean = true
    var keyGlowRippleEnabled: Boolean = true
    var glideTypingEnabled: Boolean = false
    var showKeyPreviews: Boolean = true
    var isUiLanguageEnglish: Boolean = false
    var showLayoutNameOnSpacebar: Boolean = true
    var showKeyHints: Boolean = true
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }

    var isResizeVisualGuide: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }
    // Side Dock buttons for One-Handed mode
    private val sideDockButtons = arrayOf(
        SideDockButton(SideDockAction.EXPAND_STANDARD),
        SideDockButton(SideDockAction.SWAP_SIDE),
        SideDockButton(SideDockAction.TOGGLE_FLOATING),
    )
    private var isSideDockVisible: Boolean = false

    // Swipe flick gestures (Probaho 2.0 / rapid shifted & subscript access)
    var swipeUpFlickEnabled: Boolean = true

    // Power-user long-press clipboard shortcuts (C=Copy, V=Paste, X=Cut, A=SelectAll) on Latin layouts
    private var longPressClipboardShortcuts: Boolean = true

    // Bilateral Thumb Aura (Probaho 2.0 vowel-consonant realm tint)
    private var showBilateralAura: Boolean = false

    // ── PopupWindow-based Key Preview & Alternate Popups ──────────────────────
    // Both live in their own window layer so they're never clipped by this view's
    // bounds — consistently visible on row 1 without overlapping the candidate strip.
    private val keyPreviewPopup = KeyPreviewPopupWindow(context)
    private val alternatePopup = AlternatePopupWindow(context)

    private var wallpaperBitmap: Bitmap? = null
    private var themeBackdropBitmap: Bitmap? = null
    private var themeBackdropLoadGen: Long = 0L
    private var loadedThemeBackdropId: String = ""
    private var notoBengaliTypeface: Typeface? = null
    private var cachedFontStyleId: String = ""
    private var cachedFontTypeface: Typeface? = null
    private var loadedWallpaperUri: String = ""
    private var wallpaperOpacity: Float = 0.35f
    private var wallpaperDim: Float = 0.25f
    private var wallpaperZoomOverride: Float = -1f

    // ── Layout state ──────────────────────────────────────────────────────────

    private var layout: KeyboardLayout? = null
    private var layoutType: com.lekhani.android.ffi.LekhaniLayoutType = com.lekhani.android.ffi.LekhaniLayoutType.PROBAHO
    private var isClassicVariant: Boolean = false

    fun setClassicVariant(classic: Boolean) {
        if (isClassicVariant != classic) {
            isClassicVariant = classic
            invalidate()
        }
    }
    private var isShifted: Boolean = false
    private var isCapsLock: Boolean = false
    private var lastShiftTapTime: Long = 0L

    val currentLayoutType: com.lekhani.android.ffi.LekhaniLayoutType
        get() = layoutType

    private var enterActionIcon: EnterKeyResolver.ActionIcon = EnterKeyResolver.ActionIcon.NEWLINE
    private var fieldType: EnterKeyResolver.FieldType = EnterKeyResolver.FieldType.NORMAL

    val isShiftLocked: Boolean
        get() = isCapsLock

    val isShiftActive: Boolean
        get() = isShifted || isCapsLock

    // ── Dedicated Collaborators (Strategy / Painter & Touch decomposition) ───
    private val keyboardPainter = KeyboardPainter()
    private val keyboardTouchTracker = KeyboardTouchTracker()
    private val keyboardGeometryEngine = KeyboardGeometryEngine()

    /** Flat list of all keys with pixel bounds. Rebuilt only in [onSizeChanged]. */
    private val resolvedKeys = ArrayList<ResolvedKey>(50)

    // ── Keycap & Hardware Canvas Rendering Pipeline ───────────────────────────
    private var heatmapLoadedOnce: Boolean = false
    private var lastHeatmapResetToken: Long = -1L

    fun syncHeatmapPrefs(prefs: KeyboardPreferences) {
        val token = prefs.heatmapResetToken
        if (lastHeatmapResetToken != -1L && token != lastHeatmapResetToken) {
            keycapPaintPipeline.resetHeatmap()
            lastHeatmapResetToken = token
            heatmapLoadedOnce = true
            invalidate()
            return
        }
        lastHeatmapResetToken = token
        if (!prefs.heatmapPersistEnabled) {
            heatmapLoadedOnce = true
            return
        }
        if (!heatmapLoadedOnce) {
            keycapPaintPipeline.importHeatmapState(prefs.heatmapCountsRaw)
            heatmapLoadedOnce = true
        }
    }

    fun persistHeatmapIfDirty(prefs: KeyboardPreferences) {
        if (!prefs.heatmapPersistEnabled) return
        if (!keycapPaintPipeline.isHeatmapDirty()) return
        prefs.heatmapCountsRaw = keycapPaintPipeline.exportHeatmapState()
    }

    fun resetHeatmap() {
        keycapPaintPipeline.resetHeatmap()
        invalidate()
    }

    private val keycapPaintPipeline = KeycapPaintPipeline(keyboardPainter)

    private val paintHost = object : KeycapPaintPipeline.Host {
        override val width: Float get() = this@KeyboardCanvasView.width.toFloat()
        override val height: Float get() = this@KeyboardCanvasView.height.toFloat()
        override val density: Float get() = this@KeyboardCanvasView.cachedDensity.takeIf { it > 0f } ?: this@KeyboardCanvasView.resources.displayMetrics.density
        override val activeTheme: KeyboardTheme get() = this@KeyboardCanvasView.activeTheme
        override val isThemeApplied: Boolean get() = this@KeyboardCanvasView.isThemeApplied
        override val formFactor: KeyboardPreferences.FormFactor get() = this@KeyboardCanvasView.formFactor
        override val isShifted: Boolean get() = this@KeyboardCanvasView.isShifted
        override val isCapsLock: Boolean get() = this@KeyboardCanvasView.isCapsLock
        override val isShiftActive: Boolean get() = this@KeyboardCanvasView.isShiftActive
        override val isBottomRowKeyEmoji: Boolean get() = this@KeyboardCanvasView.isBottomRowKeyEmoji
        override val layoutType: com.lekhani.android.ffi.LekhaniLayoutType get() = this@KeyboardCanvasView.layoutType
        override val isClassicVariant: Boolean get() = this@KeyboardCanvasView.isClassicVariant
        override val isNumpad: Boolean get() = this@KeyboardCanvasView.isNumpadLayout()
        override val spacebarSwipeMode: KeyboardPreferences.SpacebarSwipeMode get() = this@KeyboardCanvasView.spacebarSwipeMode
        override val enabledLayoutsCount: Int get() = this@KeyboardCanvasView.enabledLayoutsCount
        override val showKeyBorders: Boolean get() = this@KeyboardCanvasView.showKeyBorders
        override val showHomeRowAccents: Boolean get() = this@KeyboardCanvasView.showHomeRowAccents
        override val showKeyHints: Boolean get() = this@KeyboardCanvasView.showKeyHints
        override val showBilateralAura: Boolean get() = this@KeyboardCanvasView.showBilateralAura
        override val showLayoutNameOnSpacebar: Boolean get() = this@KeyboardCanvasView.showLayoutNameOnSpacebar
        override val isUiLanguageEnglish: Boolean get() = this@KeyboardCanvasView.isUiLanguageEnglish
        override val keyGlowRippleEnabled: Boolean get() = this@KeyboardCanvasView.keyGlowRippleEnabled
        override val keyShadowLip: Float get() = this@KeyboardCanvasView.keyShadowLip
        override val keyCornerRadius: Float get() = this@KeyboardCanvasView.keyCornerRadius
        override val homeRowAccentHeight: Float get() = this@KeyboardCanvasView.homeRowAccentHeight
        override val enterActionIcon: EnterKeyResolver.ActionIcon get() = this@KeyboardCanvasView.enterActionIcon
        override val isResizeVisualGuide: Boolean get() = this@KeyboardCanvasView.isResizeVisualGuide
        override val isSideDockVisible: Boolean get() = this@KeyboardCanvasView.isSideDockVisible
        override val sideDockButtons: Array<SideDockButton> get() = this@KeyboardCanvasView.sideDockButtons
        override val resolvedKeys: List<ResolvedKey> get() = this@KeyboardCanvasView.resolvedKeys
        override val wallpaperBitmap: Bitmap? get() = this@KeyboardCanvasView.wallpaperBitmap
        override val themeBackdropBitmap: Bitmap? get() = this@KeyboardCanvasView.themeBackdropBitmap
        override val wallpaperOpacity: Float get() = this@KeyboardCanvasView.wallpaperOpacity
        override val wallpaperDim: Float get() = this@KeyboardCanvasView.wallpaperDim
        override val wallpaperZoom: Float
            get() = if (wallpaperZoomOverride >= 1.0f) wallpaperZoomOverride
            else com.lekhani.android.data.settings.KeyboardPreferences.get(context).wallpaperZoom
        override val tiltTracker: DeviceTiltTracker get() = this@KeyboardCanvasView.deviceTiltTracker

        override val pressedKeyIndex: Int get() = this@KeyboardCanvasView.pressedKeyIndex
        override val pressStartTime: Long get() = this@KeyboardCanvasView.pressStartTime
        override val glideTypingEnabled: Boolean get() = this@KeyboardCanvasView.glideTypingEnabled
        override val isGliding: Boolean get() = this@KeyboardCanvasView.isGliding
        override val glidePointsX: FloatArray get() = this@KeyboardCanvasView.glidePointsX
        override val glidePointsY: FloatArray get() = this@KeyboardCanvasView.glidePointsY
        override val glidePointCount: Int get() = this@KeyboardCanvasView.glidePointCount
        override val glideCurX: Float get() = this@KeyboardCanvasView.glideCurX
        override val glideCurY: Float get() = this@KeyboardCanvasView.glideCurY
        override val isSpaceCursorMoving: Boolean get() = this@KeyboardCanvasView.isSpaceCursorMoving
        override val spaceSlideLastX: Float get() = this@KeyboardCanvasView.spaceSlideLastX
        override val isBackspaceSwiping: Boolean get() = this@KeyboardCanvasView.isBackspaceSwiping
        override val backspaceDeletedWordCount: Int get() = this@KeyboardCanvasView.backspaceDeletedWordCount

        override fun applyInitialTheme(theme: KeyboardTheme) = this@KeyboardCanvasView.applyTheme(theme)
        override fun invalidate() = this@KeyboardCanvasView.invalidate()
        override fun postInvalidateOnAnimation() = this@KeyboardCanvasView.postInvalidateOnAnimation()
        override fun postInvalidateDelayed(delayMs: Long) = this@KeyboardCanvasView.postInvalidateDelayed(delayMs)
        override val isPowerSaveMode: Boolean get() = this@KeyboardCanvasView.cachedPowerSaveMode
        override val isLowRamDevice: Boolean get() = this@KeyboardCanvasView.cachedLowRamDevice
        override val isSystemBlurEnabled: Boolean get() = this@KeyboardCanvasView.isSystemBlurEnabled
        override val motionMode: KeyboardPreferences.MotionMode get() = this@KeyboardCanvasView.motionMode
        override val liquidMotionMode: KeyboardPreferences.LiquidMotionMode get() = this@KeyboardCanvasView.liquidMotionMode
        override val isPasswordField: Boolean get() = this@KeyboardCanvasView.isPasswordField
        override val textLengthBeforeCursor: Int get() = this@KeyboardCanvasView.cachedTextLength
        override val lengthMeterLimit: Int get() = com.lekhani.android.data.settings.KeyboardPreferences.get(context).lengthMeterLimit
        override val isSpaceLayoutCarouselActive: Boolean get() = touchGestureDispatcher.isSpaceLayoutCarouselActive
        override val spaceLayoutDragOffsetPx: Float get() = touchGestureDispatcher.spaceLayoutDragOffsetPx
        override val spaceLayoutStepIndex: Int get() = touchGestureDispatcher.spaceLayoutStepIndex
        override val enabledLayoutLabels: List<String> get() = this@KeyboardCanvasView.enabledLayoutLabels
        override val enabledLayoutIndex: Int get() = this@KeyboardCanvasView.enabledLayoutIndex
    }

    var enabledLayoutLabels: List<String> = emptyList()
    var enabledLayoutIndex: Int = 0

    @Volatile var isSystemBlurEnabled: Boolean = true
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }
    @Volatile var isPasswordField: Boolean = false
        private set
    @Volatile var cachedTextLength: Int = -1
        private set

    fun setPasswordField(enabled: Boolean) {
        if (isPasswordField != enabled) {
            isPasswordField = enabled
            invalidate()
        }
    }

    fun updateTextLength(length: Int) {
        if (cachedTextLength != length) {
            cachedTextLength = length
            if (activeTheme.hasPressEffect(com.lekhani.android.theme.PressEffect.LENGTH_METER)) {
                invalidate()
            }
        }
    }

    private val powerManager by lazy {
        context.getSystemService(android.content.Context.POWER_SERVICE) as? android.os.PowerManager
    }
    private val activityManager by lazy {
        context.getSystemService(android.content.Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
    }
    private val cachedLowRamDevice: Boolean by lazy {
        try {
            activityManager?.isLowRamDevice == true
        } catch (_: Exception) {
            false
        }
    }
    @Volatile private var cachedPowerSaveMode: Boolean = false
    @Volatile private var motionMode: KeyboardPreferences.MotionMode = KeyboardPreferences.MotionMode.AUTO
    @Volatile private var liquidMotionMode: KeyboardPreferences.LiquidMotionMode = KeyboardPreferences.LiquidMotionMode.BALANCED
    private var lastPowerSavePollMs: Long = 0L

    private fun refreshPowerSaveStateIfNeeded() {
        val now = android.os.SystemClock.uptimeMillis()
        if (now - lastPowerSavePollMs >= 2000L || lastPowerSavePollMs == 0L) {
            lastPowerSavePollMs = now
            cachedPowerSaveMode = try {
                powerManager?.isPowerSaveMode == true
            } catch (_: Exception) {
                false
            }
        }
    }

    // Delegate touch state to TouchGestureDispatcher
    private val touchHost = object : TouchGestureDispatcher.Host {
        override val view: View get() = this@KeyboardCanvasView
        override val resolvedKeys: List<ResolvedKey> get() = this@KeyboardCanvasView.resolvedKeys
        override val isShifted: Boolean get() = this@KeyboardCanvasView.isShifted
        override val isCapsLock: Boolean get() = this@KeyboardCanvasView.isCapsLock
        override val isBottomRowKeyEmoji: Boolean get() = this@KeyboardCanvasView.isBottomRowKeyEmoji
        override val layoutType: com.lekhani.android.ffi.LekhaniLayoutType get() = this@KeyboardCanvasView.layoutType
        override val isNumpad: Boolean get() = this@KeyboardCanvasView.isNumpadLayout()
        override val spacebarSwipeMode: KeyboardPreferences.SpacebarSwipeMode get() = this@KeyboardCanvasView.spacebarSwipeMode
        override val spacebarHoldAction: KeyboardPreferences.SpacebarHoldAction get() = this@KeyboardCanvasView.spacebarHoldAction
        override val swipeToDeleteEnabled: Boolean get() = this@KeyboardCanvasView.swipeToDeleteEnabled
        override val swipeUpFlickEnabled: Boolean get() = this@KeyboardCanvasView.swipeUpFlickEnabled
        override val glideTypingEnabled: Boolean get() = this@KeyboardCanvasView.glideTypingEnabled
        override val showKeyPreviews: Boolean get() = this@KeyboardCanvasView.showKeyPreviews
        override val longPressDelayMs: Long get() = this@KeyboardCanvasView.longPressDelayMs
        override val longPressClipboardShortcuts: Boolean get() = this@KeyboardCanvasView.longPressClipboardShortcuts
        override val isSideDockVisible: Boolean get() = this@KeyboardCanvasView.isSideDockVisible
        override val sideDockButtons: Array<SideDockButton> get() = this@KeyboardCanvasView.sideDockButtons
        override val formFactor: KeyboardPreferences.FormFactor get() = this@KeyboardCanvasView.formFactor
        override val keyMarginH: Float get() = this@KeyboardCanvasView.keyMarginH
        override val density: Float get() = this@KeyboardCanvasView.cachedDensity.takeIf { it > 0f } ?: this@KeyboardCanvasView.resources.displayMetrics.density
        override val feedbackManager: LekhaniFeedbackManager? get() = this@KeyboardCanvasView.feedbackManager
        override val keyListener: KeyListener? get() = this@KeyboardCanvasView.keyListener

        override fun findKeyIndex(x: Float, y: Float): Int =
            this@KeyboardCanvasView.findKeyIndex(x, y)

        override fun dispatchKey(key: Key, touchX: Float, touchY: Float) =
            this@KeyboardCanvasView.dispatchKey(key, touchX, touchY)

        override fun resetOneShotShift() {
            if (this@KeyboardCanvasView.isShifted && !this@KeyboardCanvasView.isCapsLock) {
                this@KeyboardCanvasView.setShifted(false)
            }
        }

        override fun showKeyPreview(key: Key, bounds: RectF) {
            val densityVal = density
            keyPreviewPopup.show(
                anchor = this@KeyboardCanvasView,
                label = key.displayLabel(isShifted),
                keyLeft = bounds.left,
                keyTop = bounds.top,
                keyRight = bounds.right,
                keyBottom = bounds.bottom,
                density = densityVal,
            )
        }

        override fun showFlickKeyPreview(label: String, bounds: RectF) {
            val densityVal = density
            keyPreviewPopup.show(
                anchor = this@KeyboardCanvasView,
                label = label,
                keyLeft = bounds.left,
                keyTop = bounds.top,
                keyRight = bounds.right,
                keyBottom = bounds.bottom,
                density = densityVal,
            )
        }

        override fun dismissKeyPreview() = keyPreviewPopup.dismiss()

        override fun showAlternatePopup(resolvedKey: ResolvedKey, alts: Array<String>) {
            this@KeyboardCanvasView.showAlternatePopup(resolvedKey, alts)
        }

        override fun dismissAlternatePopup() = alternatePopup.dismiss()

        override fun isAlternatePopupShowing(): Boolean = alternatePopup.isShowing

        override fun onAlternatePopupTouchMove(x: Float, y: Float, viewLocationX: Int): Boolean =
            alternatePopup.onTouchMove(x, y, viewLocationX)

        override val alternatePopupSelectedLabel: String? get() = alternatePopup.selectedLabel

        override fun getResolvedAlternates(key: Key, isShifted: Boolean): Array<String> =
            this@KeyboardCanvasView.getResolvedAlternates(key, isShifted)

        override fun invalidate() = this@KeyboardCanvasView.invalidate()
    }

    private val touchGestureDispatcher = TouchGestureDispatcher(touchHost)

    private val pressedKeyIndex get() = touchGestureDispatcher.pressedKeyIndex
    private val pressStartTime get() = touchGestureDispatcher.pressStartTime
    private val isGliding get() = touchGestureDispatcher.isGliding
    private val glidePointsX get() = touchGestureDispatcher.glidePointsX
    private val glidePointsY get() = touchGestureDispatcher.glidePointsY
    private val glidePointCount get() = touchGestureDispatcher.glidePointCount
    private val glideCurX get() = touchGestureDispatcher.glideCurX
    private val glideCurY get() = touchGestureDispatcher.glideCurY
    private val isBackspaceSwiping get() = touchGestureDispatcher.isBackspaceSwiping
    private val backspaceDeletedWordCount get() = touchGestureDispatcher.backspaceDeletedWordCount
    private val isSpaceCursorMoving get() = touchGestureDispatcher.isSpaceCursorMoving
    private val spaceSlideLastX get() = touchGestureDispatcher.spaceSlideLastX
    private val isFlickGestureActive get() = touchGestureDispatcher.isFlickGestureActive
    private val isFlickDownActive get() = touchGestureDispatcher.isFlickDownActive

    /** Ripple RectF — reused each frame, never reallocated */
    private val rippleRect = RectF()

    /** Reusable scratch RectF for hit-testing math */
    private val scratchRect = RectF()

    private fun getResolvedAlternates(key: Key, isShifted: Boolean): Array<String> {
        if (layoutType == com.lekhani.android.ffi.LekhaniLayoutType.GBOARD && !gboardAlternatePopups) {
            return emptyArray()
        }
        return LongPressAlternatesResolver.resolve(key, isShifted)
    }

    private fun showAlternatePopup(resolvedKey: ResolvedKey, alts: Array<String>) {
        val density = cachedDensity.takeIf { it > 0f } ?: resources.displayMetrics.density
        alternatePopup.show(
            anchor = this,
            alts = alts,
            keyLeft = resolvedKey.bounds.left,
            keyTop = resolvedKey.bounds.top,
            keyRight = resolvedKey.bounds.right,
            keyBottom = resolvedKey.bounds.bottom,
            density = density,
        )
    }
    // ── Dimensions (set in onSizeChanged) ────────────────────────────────────

    /** Cached display density — set once in [onSizeChanged], never in [onDraw] or [onTouchEvent]. */
    private var cachedDensity: Float = 0f

    /** Pre-computed 3D shadow lip height in pixels — set once in [onSizeChanged]. */
    private var keyShadowLip: Float = 0f

    private var keyHeight: Float = 0f
    private var spacebarRowHeight: Float = 0f
    private var keyMarginH: Float = 0f
    private var keyMarginV: Float = 0f
    private var keyCornerRadius: Float = 0f
    private var homeRowAccentHeight: Float = 0f
    private var labelSize: Float = 0f
    private var labelSizeSmall: Float = 0f
    private var zoneDividerX: Float = 0f  // x-center of the gap between left/right halves

    // ── Dedicated Number Row Definitions (10 keys) ──────────────────────────
    var showDedicatedNumberRow: Boolean = false
        private set
    var avroNumeralsBengali: Boolean = false
        private set
    var nationalNumeralsBengali: Boolean = true
        private set
    var gboardAlternatePopups: Boolean = true
        private set
    var gboardDynamicPhalaRow: Boolean = true
        private set

    private val bengaliDedicatedNumberRow get() = com.lekhani.android.model.NumberSymbolsLayout.bengaliDedicatedNumberRow

    private val englishDedicatedNumberRow get() = com.lekhani.android.model.NumberSymbolsLayout.englishDedicatedNumberRow

    private fun isNumberSymbolsActive(): Boolean =
        com.lekhani.android.model.NumberSymbolsLayout.isNumberSymbolsActive(layout)

    private fun isNumpadLayout(): Boolean =
        com.lekhani.android.model.NumberSymbolsLayout.isNumpadLayout(layout)

    private val accessibilityHost = object : KeyboardAccessibilityDelegate.Host {
        override val view: View get() = this@KeyboardCanvasView
        override val resolvedKeys: List<ResolvedKey> get() = this@KeyboardCanvasView.resolvedKeys
        override val isShifted: Boolean get() = this@KeyboardCanvasView.isShifted
        override val isCapsLock: Boolean get() = this@KeyboardCanvasView.isCapsLock
        override val isShiftActive: Boolean get() = this@KeyboardCanvasView.isShiftActive
        override val isBottomRowKeyEmoji: Boolean get() = this@KeyboardCanvasView.isBottomRowKeyEmoji
        override val enterActionIcon: EnterKeyResolver.ActionIcon get() = this@KeyboardCanvasView.enterActionIcon
        override val feedbackManager: LekhaniFeedbackManager? get() = this@KeyboardCanvasView.feedbackManager
        override val keyListener: KeyListener? get() = this@KeyboardCanvasView.keyListener
        override fun findKeyIndex(x: Float, y: Float): Int = this@KeyboardCanvasView.findKeyIndex(x, y)
    }

    private val accessibilityHelper = KeyboardAccessibilityDelegate(accessibilityHost)

    // Initialization

    private var isThemeApplied: Boolean = false

    init {
        // Hardware canvas is required for 120 FPS
        setLayerType(LAYER_TYPE_HARDWARE, null)
        isClickable = true
        isFocusable = false
        isHapticFeedbackEnabled = true
        ViewCompat.setAccessibilityDelegate(this, accessibilityHelper)
        try {
            val initialTheme = com.lekhani.android.ime.ThemeSyncController.resolveActiveTheme(
                context,
                KeyboardPreferences.get(context),
            )
            applyTheme(initialTheme)
        } catch (_: Exception) {}
    }

    override fun dispatchHoverEvent(event: MotionEvent): Boolean {
        return accessibilityHelper.dispatchHoverEvent(event) || super.dispatchHoverEvent(event)
    }

    // Layout & Theme Management

    /**
     * Applies full configuration and theme from [KeyboardPreferences].
     * Zero-allocation in draw/touch hot paths.
     */
    fun applyPreferences(prefs: KeyboardPreferences, feedbackMgr: LekhaniFeedbackManager? = null) {
        if (feedbackMgr != null) {
            this.feedbackManager = feedbackMgr
            feedbackMgr.updateCache()
        }
        this.longPressDelayMs = prefs.longPressDelayMs
        this.showKeyBorders = prefs.showKeyBorders
        this.showDedicatedNumberRow = prefs.isNumberRowActive(layoutType)
        this.avroNumeralsBengali = prefs.avroNumeralsBengali
        this.nationalNumeralsBengali = prefs.nationalNumeralsBengali
        this.gboardAlternatePopups = prefs.gboardAlternatePopups
        this.gboardDynamicPhalaRow = prefs.gboardDynamicPhalaRow
        this.heightScale = prefs.getHeightScaleForOrientation(resources.configuration.orientation)
        this.marginHDp = prefs.keyMarginH
        this.marginVDp = prefs.keyMarginV
        this.bottomChinPaddingDp = prefs.bottomChinPadding
        this.fontScale = prefs.fontScale
        this.formFactor = prefs.formFactor
        this.spacebarSwipeMode = prefs.spacebarSwipeMode
        this.spacebarHoldAction = prefs.spacebarHoldAction
        this.bottomRowKeyMode = prefs.bottomRowKeyMode
        this.spaceCursorSlideEnabled = (prefs.spacebarSwipeMode == KeyboardPreferences.SpacebarSwipeMode.CURSOR_NAV)
        this.showHomeRowAccents = prefs.showHomeRowAccents
        this.swipeToDeleteEnabled = prefs.swipeToDeleteEnabled
        this.keyGlowRippleEnabled = prefs.keyGlowRippleEnabled
        this.glideTypingEnabled = prefs.glideTypingEnabled
        this.showKeyPreviews = prefs.showKeyPreviews
        this.isUiLanguageEnglish = (prefs.uiLanguage == "en")
        this.showLayoutNameOnSpacebar = prefs.showLayoutNameOnSpacebar
        this.showBilateralAura = prefs.showBilateralAura
        this.showKeyHints = prefs.showKeyHints
        this.swipeUpFlickEnabled = prefs.isSwipeUpFlickActive(layoutType)
        this.longPressClipboardShortcuts = prefs.longPressClipboardShortcuts
        this.motionMode = prefs.motionMode
        this.liquidMotionMode = prefs.liquidMotionMode
        this.deviceTiltTracker.liquidMotionMode = prefs.liquidMotionMode
        syncHeatmapPrefs(prefs)

        val styleId = prefs.fontStyle
        val tf = if (styleId == cachedFontStyleId && cachedFontTypeface != null) {
            cachedFontTypeface!!
        } else {
            val loaded = when (styleId) {
                KeyboardPreferences.FONT_SERIF -> Typeface.SERIF
                KeyboardPreferences.FONT_SANS_SERIF -> Typeface.SANS_SERIF
                KeyboardPreferences.FONT_MONOSPACE -> Typeface.MONOSPACE
                KeyboardPreferences.FONT_HIND_SILIGURI -> runCatching {
                    androidx.core.content.res.ResourcesCompat.getFont(context, com.lekhani.android.R.font.hind_siliguri)
                }.getOrNull()
                KeyboardPreferences.FONT_BALOO_DA_2 -> runCatching {
                    androidx.core.content.res.ResourcesCompat.getFont(context, com.lekhani.android.R.font.baloo_da_2)
                }.getOrNull()
                KeyboardPreferences.FONT_NOTO_SERIF_BENGALI -> runCatching {
                    androidx.core.content.res.ResourcesCompat.getFont(context, com.lekhani.android.R.font.noto_serif_bengali)
                }.getOrNull()
                KeyboardPreferences.FONT_TIRO_BANGLA -> runCatching {
                    androidx.core.content.res.ResourcesCompat.getFont(context, com.lekhani.android.R.font.tiro_bangla)
                }.getOrNull()
                KeyboardPreferences.FONT_JETBRAINS_MONO -> runCatching {
                    androidx.core.content.res.ResourcesCompat.getFont(context, com.lekhani.android.R.font.jetbrains_mono)
                }.getOrNull()
                KeyboardPreferences.FONT_SPACE_MONO -> runCatching {
                    androidx.core.content.res.ResourcesCompat.getFont(context, com.lekhani.android.R.font.space_mono)
                }.getOrNull()
                else -> {
                    if (notoBengaliTypeface == null) {
                        notoBengaliTypeface = runCatching {
                            androidx.core.content.res.ResourcesCompat.getFont(context, com.lekhani.android.R.font.noto_sans_bengali)
                        }.getOrNull()
                    }
                    notoBengaliTypeface
                }
            } ?: Typeface.DEFAULT
            cachedFontStyleId = styleId
            cachedFontTypeface = loaded
            loaded
        }
        keycapPaintPipeline.setTypeface(tf)

        val theme = com.lekhani.android.ime.ThemeSyncController.resolveActiveTheme(context, prefs)
        applyTheme(theme)

        if (theme.wallpaperUri.isBlank()) {
            loadWallpaper(prefs.customWallpaperUri, prefs.wallpaperOpacity, prefs.wallpaperDim)
        }

        if (width > 0 && height > 0) {
            computeKeyBounds()
            invalidate()
        }
        requestLayout()
    }

    /**
     * Dynamically updates the keyboard height scale in real time during visual resizing.
     * Triggers requestLayout and redraw without allocations.
     */
    fun setLiveHeightScale(scale: Float) {
        val clamped = scale.coerceIn(0.70f, 1.35f)
        if (Math.abs(this.heightScale - clamped) > 0.001f) {
            this.heightScale = clamped
            requestLayout()
            invalidate()
        }
    }

    /**
     * Dynamically updates the bottom chin padding in real time during visual resizing.
     * Triggers requestLayout and redraw without allocations.
     */
    fun setLiveBottomChin(chinDp: Float) {
        val clamped = chinDp.coerceIn(0f, 32f)
        if (Math.abs(this.bottomChinPaddingDp - clamped) > 0.001f) {
            this.bottomChinPaddingDp = clamped
            requestLayout()
            invalidate()
        }
    }

    /**
     * Sets the unreserved bottom navigation-bar inset so backgrounds, custom wallpapers,
     * and frosted glass tints bleed edge-to-edge behind the pill while keys stay above it.
     */
    fun setNavBarBottomInsetPx(insetPx: Int) {
        val clamped = insetPx.coerceAtLeast(0)
        if (this.navBarBottomInsetPx != clamped) {
            this.navBarBottomInsetPx = clamped
            requestLayout()
            if (width > 0 && height > 0) {
                computeKeyBounds()
            }
            invalidate()
        }
    }

    /**
     * Applies a [KeyboardTheme] to all pre-allocated Paint objects.
     */
    fun applyTheme(theme: KeyboardTheme) {
        activeTheme = theme
        isThemeApplied = true
        if (theme.surfaceStyle == com.lekhani.android.theme.KeySurfaceStyle.DRAGON_SCALE) {
            val targetKey = when {
                theme.id == ThemeRegistry.ID_BLACK_DRAGON -> "black_dragon"
                theme.isDark -> "fire_dragon"
                else -> "pearl_dragon"
            }
            if (loadedThemeBackdropId != targetKey || themeBackdropBitmap?.isRecycled != false) {
                val resId = when {
                    theme.id == ThemeRegistry.ID_BLACK_DRAGON -> com.lekhani.android.R.drawable.bg_black_dragon
                    theme.isDark -> com.lekhani.android.R.drawable.bg_fire_dragon
                    else -> com.lekhani.android.R.drawable.bg_pearl_dragon
                }
                val gen = ++themeBackdropLoadGen
                loadedThemeBackdropId = targetKey
                val res = resources
                Thread {
                    val decoded = runCatching {
                        android.graphics.BitmapFactory.decodeResource(res, resId)
                    }.getOrNull()
                    post {
                        if (gen == themeBackdropLoadGen && loadedThemeBackdropId == targetKey) {
                            themeBackdropBitmap?.recycle()
                            themeBackdropBitmap = decoded
                            invalidate()
                        } else {
                            decoded?.recycle()
                        }
                    }
                }.start()
            }
        } else if (themeBackdropBitmap != null) {
            themeBackdropBitmap?.recycle()
            themeBackdropBitmap = null
            loadedThemeBackdropId = ""
        }
        keycapPaintPipeline.applyTheme(theme)
        keyPreviewPopup.applyTheme(theme)
        alternatePopup.applyTheme(theme)
        if (theme.wallpaperUri.isNotBlank()) {
            loadWallpaper(
                uriString = theme.wallpaperUri,
                opacity = theme.wallpaperOpacity,
                dim = theme.wallpaperDim,
                blurOverride = theme.wallpaperBlur,
                zoomOverride = theme.wallpaperZoom,
                ignoreGlobalToggle = true,
            )
        } else {
            val wpPrefs = com.lekhani.android.data.settings.KeyboardPreferences.get(context)
            wallpaperZoomOverride = -1f
            loadWallpaper(wpPrefs.customWallpaperUri, wpPrefs.wallpaperOpacity, wpPrefs.wallpaperDim)
        }
        updateSensorState()
        invalidate()
    }

    /** Updates tap feedback mode for continuous chroma themes (SHOCKWAVE / KEY_GLOW / OFF). */
    fun setChromaTapEffect(modeName: String) {
        keycapPaintPipeline.setChromaTapEffect(modeName)
        invalidate()
    }

    /** Attaches the Gboard-style in-window key preview overlay directly inside the IME root. */
    fun attachKeyPreviewOverlay(root: android.widget.FrameLayout) {
        keyPreviewPopup.attachToRoot(root)
    }

    /**
     * Loads a background wallpaper image with memory-safe downsampling.
     */
    @Volatile
    private var wallpaperLoadGen: Long = 0L

    fun loadWallpaper(
        uriString: String,
        opacity: Float,
        dim: Float = 0.25f,
        blurOverride: Float = -1f,
        zoomOverride: Float = -1f,
        ignoreGlobalToggle: Boolean = false,
    ) {
        val wpPrefs = com.lekhani.android.data.settings.KeyboardPreferences.get(context)
        wallpaperOpacity = opacity.coerceIn(0f, 1f)
        wallpaperDim = dim.coerceIn(0f, 0.85f)
        wallpaperZoomOverride = if (zoomOverride >= 1.0f) zoomOverride.coerceIn(1.0f, 2.5f) else -1f
        if ((!ignoreGlobalToggle && !wpPrefs.wallpaperEnabled) || uriString.isBlank()) {
            wallpaperLoadGen++
            loadedWallpaperUri = ""
            wallpaperBitmap = null
            invalidate()
            return
        }
        val blurAmount = if (blurOverride >= 0f) blurOverride.coerceIn(0f, 1f) else wpPrefs.wallpaperBlur
        val cacheKey = "$uriString|$blurAmount"
        if (cacheKey == loadedWallpaperUri && wallpaperBitmap?.isRecycled == false) {
            invalidate()
            return
        }
        val gen = ++wallpaperLoadGen
        loadedWallpaperUri = cacheKey
        val appCtx = context.applicationContext
        Thread {
            val decoded = try {
                com.lekhani.android.data.settings.WallpaperImageHelper.loadWallpaperBitmap(
                    context = appCtx,
                    uriString = uriString,
                    blurAmount = blurAmount,
                )
            } catch (_: Exception) {
                null
            }
            post {
                if (gen == wallpaperLoadGen && loadedWallpaperUri == cacheKey) {
                    wallpaperBitmap = decoded
                    invalidate()
                }
            }
        }.start()
    }

    /**
     * Set the active keyboard layout.
     * Triggers a re-computation of pixel bounds and a redraw.
     * Called from LekhaniInputMethodService on layout switch.
     */
    var isGboardKarsActive: Boolean = false
        private set
    var gboardActiveConsonant: String = ""
        private set

    fun setGboardKarsActive(active: Boolean, consonant: String = "") {
        if (isGboardKarsActive != active || gboardActiveConsonant != consonant) {
            isGboardKarsActive = active
            gboardActiveConsonant = consonant
            if (layoutType == com.lekhani.android.ffi.LekhaniLayoutType.GBOARD) {
                if (width > 0 && height > 0) {
                    val isDedicatedNumberRow = showDedicatedNumberRow && !isNumberSymbolsActive()
                    val row0StartIndex = if (isDedicatedNumberRow) 10 else 0
                    val row4StartIndex = if (isDedicatedNumberRow) 51 else 41
                    val newRow0 = if (active) com.lekhani.android.model.GboardBengaliLayout.getDynamicVowelsRow(consonant) else com.lekhani.android.model.GboardBengaliLayout.vowelsRow
                    val newRow4 = if (active) com.lekhani.android.model.GboardBengaliLayout.getDynamicRow5(consonant) else layout?.rows?.getOrNull(4)

                    if (newRow4 != null &&
                        resolvedKeys.size > row4StartIndex + 10 &&
                        newRow0.size == 11 &&
                        newRow4.size == 11
                    ) {
                        for (i in 0 until 11) {
                            resolvedKeys[row0StartIndex + i].key = newRow0[i]
                            if (gboardDynamicPhalaRow) {
                                resolvedKeys[row4StartIndex + i].key = newRow4[i]
                            }
                        }
                        invalidate()
                    } else {
                        computeKeyBounds()
                        invalidate()
                    }
                }
            }
        }
    }

    /**
     * Disarms and cancels any active swipe-to-delete gesture (e.g. when user taps Copy in the preview strip).
     */
    fun cancelSwipeDelete() {
        touchGestureDispatcher.cancelSwipeDelete()
    }

    fun setLayout(
        newLayout: KeyboardLayout,
        newLayoutType: com.lekhani.android.ffi.LekhaniLayoutType,
        shifted: Boolean = false,
    ) {
        layout = newLayout
        layoutType = newLayoutType
        val prefs = KeyboardPreferences.get(context)
        this.isClassicVariant = prefs.isPhoneticClassicActive(newLayoutType)
        this.showDedicatedNumberRow = prefs.isNumberRowActive(newLayoutType)
        this.swipeUpFlickEnabled = prefs.isSwipeUpFlickActive(newLayoutType)
        isShifted = shifted
        isCapsLock = false
        isGboardKarsActive = false
        gboardActiveConsonant = ""
        touchGestureDispatcher.resetTouchState()
        keyPreviewPopup.dismiss()
        alternatePopup.dismiss()
        accessibilityHelper.invalidateRoot()
        if (width > 0 && height > 0) {
            requestLayout()
            computeKeyBounds()
            invalidate()
        }
    }

    fun setShifted(shifted: Boolean) {
        if (!shifted) {
            isCapsLock = false
        }
        if (isShifted != shifted) {
            isShifted = shifted
            accessibilityHelper.invalidateRoot()
            invalidate()
        }
    }

    fun toggleShift(): Boolean {
        val now = android.os.SystemClock.uptimeMillis()
        if (isCapsLock) {
            isCapsLock = false
            isShifted = false
        } else if (isShifted) {
            // Double-tap shift within 500ms activates Caps Lock
            if (now - lastShiftTapTime <= 500) {
                isCapsLock = true
                isShifted = true
            } else {
                isShifted = false
            }
        } else {
            isShifted = true
        }
        lastShiftTapTime = now
        accessibilityHelper.invalidateRoot()
        invalidate()
        return isShifted
    }

    fun setEnterActionIcon(icon: EnterKeyResolver.ActionIcon) {
        if (enterActionIcon != icon) {
            enterActionIcon = icon
            accessibilityHelper.invalidateRoot()
            invalidate()
        }
    }

    fun setFieldType(type: EnterKeyResolver.FieldType) {
        if (fieldType != type) {
            fieldType = type
            if (width > 0 && height > 0) {
                computeKeyBounds()
                invalidate()
            }
        }
    }

    // Measurement & Size change

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val density = resources.displayMetrics.density
        val isLandscape = resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
        val hasExtraNumberRow = showDedicatedNumberRow && !isNumberSymbolsActive()
        val rowCount = (layout?.rows?.size ?: 3) + 1 + (if (hasExtraNumberRow) 1 else 0)
        val isSixRow = rowCount >= 6
        val isFloating = formFactor == KeyboardPreferences.FormFactor.FLOATING
        val screenHeightDp = if (density > 0f) resources.displayMetrics.heightPixels / density else 411f
        val baseHeightDp = if (isLandscape) {
            when {
                screenHeightDp > 480f -> if (isSixRow) 230f else 210f
                screenHeightDp < 380f -> (screenHeightDp * 0.42f).coerceIn(if (isSixRow) 156f else 144f, if (isSixRow) 174f else 160f)
                else -> if (isSixRow) 184f else 168f
            }
        } else {
            val portraitBase = when {
                rowCount >= 6 -> 256f
                rowCount == 5 -> 236f
                else -> 218f
            }
            if (isFloating) portraitBase * 0.88f else portraitBase
        }
        val effectiveChinPx = if (isLandscape || isFloating) 0f else bottomChinPaddingDp * density
        val effectiveNavInsetPx = if (isFloating) 0 else navBarBottomInsetPx.coerceAtLeast(0)
        val defaultHeightDp = baseHeightDp * heightScale
        val rawDesiredHeight = (defaultHeightDp * density).toInt()
        val desiredBaseHeight = if (isLandscape) {
            val capFraction = if (screenHeightDp > 480f) 0.42f else 0.48f
            val maxLandscapeHeight = (resources.displayMetrics.heightPixels * capFraction).toInt()
            minOf(rawDesiredHeight, maxLandscapeHeight)
        } else {
            rawDesiredHeight
        }
        val desiredBottomPadPx = maxOf(effectiveChinPx.toInt(), effectiveNavInsetPx)
        val desiredHeight = desiredBaseHeight + desiredBottomPadPx

        val height = when (MeasureSpec.getMode(heightMeasureSpec)) {
            MeasureSpec.EXACTLY -> MeasureSpec.getSize(heightMeasureSpec)
            MeasureSpec.AT_MOST -> minOf(desiredHeight, MeasureSpec.getSize(heightMeasureSpec))
            else -> desiredHeight
        }
        setMeasuredDimension(width, height)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)

        // ── Dimension derivations ──────────────────────────────────────────
        val density = resources.displayMetrics.density
        cachedDensity = density
        keyShadowLip  = 1.6f * density  // pre-computed — never recomputed in onDraw
        keyMarginH = marginHDp * density
        keyMarginV = marginVDp * density
        keyCornerRadius = 7.5f * density
        homeRowAccentHeight = 2.5f * density
        touchGestureDispatcher.updateDimensions(density)
        keycapPaintPipeline.updateDimensions(density)

        val currentLayout = layout ?: return
        val hasExtraNumberRow = showDedicatedNumberRow && !isNumberSymbolsActive()
        val rowCount = currentLayout.rows.size + (if (hasExtraNumberRow) 1 else 0)
        val isLandscape = resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
        val effectiveChinDp = if (isLandscape || formFactor == KeyboardPreferences.FormFactor.FLOATING) 0f else bottomChinPaddingDp
        val chinPx = effectiveChinDp * density
        val effectiveNavInsetPx = if (formFactor == KeyboardPreferences.FormFactor.FLOATING) 0f else navBarBottomInsetPx.coerceAtLeast(0).toFloat()
        val availableH = (h - maxOf(chinPx, effectiveNavInsetPx)).coerceAtLeast(100f)
        val totalRows = rowCount + 1
        val effectiveMarginV = if (availableH / totalRows < 40f * density) {
            (keyMarginV * 0.5f).coerceAtLeast(1.5f * density)
        } else {
            keyMarginV
        }
        val totalMarginsV = (totalRows + 1) * effectiveMarginV
        keyHeight = ((availableH - totalMarginsV) / totalRows).coerceAtLeast(18f * density)
        spacebarRowHeight = keyHeight
        labelSize = (keyHeight * 0.36f * fontScale).coerceAtLeast(9.5f * density)
        labelSizeSmall = (keyHeight * 0.21f * fontScale).coerceAtLeast(7.5f * density)
        keycapPaintPipeline.updateTextSizes(labelSize, labelSizeSmall)
        // Popup text sizes are set inside KeyPreviewPopupWindow and AlternatePopupWindow

        // Zone divider: exactly at x = width / 2 (5 keys left, 5 keys right)
        zoneDividerX = w / 2f

        computeKeyBounds()
    }

    /**
     * Compute pixel [RectF] for every key in the current layout according to [formFactor].
     * Result stored in [resolvedKeys]. Called from [onSizeChanged], [applyPreferences], and [setLayout].
     * Must NOT be called from [onDraw] or [onTouchEvent].
     */
    private fun computeKeyBounds() {
        accessibilityHelper.invalidateRoot()
        val currentLayout = layout ?: return
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val density = cachedDensity.takeIf { it > 0f } ?: resources.displayMetrics.density
        val isLandscape = resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE

        val params = KeyboardGeometryEngine.Params(
            layout = currentLayout,
            layoutType = layoutType,
            formFactor = formFactor,
            width = w,
            height = h,
            density = density,
            isLandscape = isLandscape,
            bottomChinPaddingDp = bottomChinPaddingDp,
            navBarBottomInsetPx = if (formFactor == KeyboardPreferences.FormFactor.FLOATING) 0 else navBarBottomInsetPx.coerceAtLeast(0),
            keyMarginH = keyMarginH,
            keyMarginV = keyMarginV,
            showDedicatedNumberRow = showDedicatedNumberRow,
            isNumberSymbolsActive = isNumberSymbolsActive(),
            isNumpad = isNumpadLayout(),
            avroNumeralsBengali = avroNumeralsBengali,
            nationalNumeralsBengali = nationalNumeralsBengali,
            englishDedicatedNumberRow = englishDedicatedNumberRow,
            bengaliDedicatedNumberRow = bengaliDedicatedNumberRow,
            isGboardKarsActive = isGboardKarsActive,
            gboardActiveConsonant = gboardActiveConsonant,
            gboardDynamicPhalaRow = gboardDynamicPhalaRow,
            fieldType = fieldType,
        )

        keyboardGeometryEngine.computeKeyBounds(
            params = params,
            resolvedKeys = resolvedKeys,
            sideDockButtons = sideDockButtons,
            onSideDockVisibilityChange = { isSideDockVisible = it },
            onGeometryCalculated = { keyListener?.onGeometryChanged(it) }
        )
    }

    // ── Hardware Canvas Rendering ─────────────────────────────────────────────


    enum class PreviewHighlightTarget {
        NONE, BACKGROUND, KEY, SHIFT, SPACE, SPECIAL, ACCENT
    }

    private var previewHighlightTarget: PreviewHighlightTarget = PreviewHighlightTarget.NONE
    private var previewHighlightAlpha: Float = 0f
    private var previewHighlightColor: Int = 0xFF00D4A0.toInt()
    private val previewHighlightPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.STROKE
        strokeWidth = 2.2f * context.resources.displayMetrics.density
    }
    private val previewHighlightRect = RectF()
    private val previewHighlightInset = 1.5f * context.resources.displayMetrics.density
    private val previewHighlightCorner = 8f * context.resources.displayMetrics.density

    /** Highlights the exact keycap(s) or board frame during Theme Editor previews (zero-alloc). */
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

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        refreshPowerSaveStateIfNeeded()
        keycapPaintPipeline.render(canvas, paintHost)
        drawPreviewHighlight(canvas)
    }

    private fun drawPreviewHighlight(canvas: Canvas) {
        val target = previewHighlightTarget
        val alpha = previewHighlightAlpha
        if (target == PreviewHighlightTarget.NONE || alpha <= 0.01f) return
        previewHighlightPaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(
            previewHighlightColor,
            (alpha * 235f).toInt().coerceIn(0, 255),
        )
        if (target == PreviewHighlightTarget.BACKGROUND) {
            val inset = previewHighlightPaint.strokeWidth * 0.5f + 1f
            previewHighlightRect.set(inset, inset, width - inset, height - inset)
            canvas.drawRoundRect(previewHighlightRect, previewHighlightCorner, previewHighlightCorner, previewHighlightPaint)
            return
        }
        var highlightedAny = false
        for (i in 0 until resolvedKeys.size) {
            val rk = resolvedKeys[i]
            val matches = when (target) {
                PreviewHighlightTarget.SHIFT -> rk.key.action is KeyAction.Shift
                PreviewHighlightTarget.SPACE -> rk.key.action is KeyAction.Space
                PreviewHighlightTarget.ACCENT -> rk.key.action is KeyAction.Enter
                PreviewHighlightTarget.SPECIAL -> rk.key.action is KeyAction.Backspace ||
                    rk.key.action is KeyAction.SwitchNumeric ||
                    rk.key.action is KeyAction.SwitchEmoji
                PreviewHighlightTarget.KEY -> rk.key.action is KeyAction.Character &&
                    (rk.key.label.equals("g", true) || rk.key.label.equals("h", true) ||
                        rk.key.label.equals("f", true) || rk.key.label.equals("ত") ||
                        rk.key.label.equals("গ") || rk.key.label.equals("হ"))
                else -> false
            }
            if (matches) {
                previewHighlightRect.set(
                    rk.bounds.left + previewHighlightInset,
                    rk.bounds.top + previewHighlightInset,
                    rk.bounds.right - previewHighlightInset,
                    rk.bounds.bottom - previewHighlightInset,
                )
                canvas.drawRoundRect(previewHighlightRect, previewHighlightCorner, previewHighlightCorner, previewHighlightPaint)
                highlightedAny = true
            }
        }
        // Fallback for KEY on layouts without the exact sample labels: highlight first 3 middle-row keys
        if (!highlightedAny && target == PreviewHighlightTarget.KEY && resolvedKeys.size > 15) {
            for (i in 12..14) {
                val b = resolvedKeys[i].bounds
                previewHighlightRect.set(
                    b.left + previewHighlightInset,
                    b.top + previewHighlightInset,
                    b.right - previewHighlightInset,
                    b.bottom - previewHighlightInset,
                )
                canvas.drawRoundRect(previewHighlightRect, previewHighlightCorner, previewHighlightCorner, previewHighlightPaint)
            }
        }
    }

    // Touch handling — ZERO allocations permitted here

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (touchGestureDispatcher.onTouchEvent(event)) {
            return true
        }
        return super.onTouchEvent(event)
    }

    val deviceTiltTracker = DeviceTiltTracker(context)
    private var motionDemoPreview: Boolean = false

    /** Enables gentle synthetic figure-8 tilt for Theme Studio previews & emulators. */
    fun setMotionDemoPreview(enabled: Boolean) {
        motionDemoPreview = enabled
        deviceTiltTracker.useSyntheticFallback = enabled
        updateSensorState()
        if (enabled) invalidate()
    }

    private fun updateSensorState() {
        deviceTiltTracker.screenRotation = display?.rotation ?: android.view.Surface.ROTATION_0
        val needsSensor = isAttachedToWindow &&
            windowVisibility == VISIBLE &&
            (activeTheme.pressEffectsMask and com.lekhani.android.theme.PressEffect.SENSOR_MASK) != 0 &&
            !isPasswordField
        deviceTiltTracker.setActive(needsSensor)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        updateSensorState()
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        updateSensorState()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        deviceTiltTracker.setActive(false)
        touchGestureDispatcher.onDetachedFromWindow()
        // Dismiss both PopupWindows to avoid "window leaked" exceptions when IME hides
        keyPreviewPopup.dismissPermanently()
        alternatePopup.dismiss()
    }

    /** Triggers a gentle one-shot demo effect on the specified key label (for Theme Studio previews). */
    /** Immediately applies a changed `LIQUID_FLUID` preset without reloading unrelated prefs. */
    fun setLiquidMotionMode(mode: KeyboardPreferences.LiquidMotionMode) {
        this.liquidMotionMode = mode
        this.deviceTiltTracker.liquidMotionMode = mode
        invalidate()
    }

    fun triggerPreviewDemoPulse(keyLabel: String = "g") {
        deviceTiltTracker.impulse(0.55f)
        val target = resolvedKeys.firstOrNull {
            it.key.label.equals(keyLabel, ignoreCase = true)
        } ?: resolvedKeys.getOrNull(resolvedKeys.size / 2) ?: return
        val idx = resolvedKeys.indexOf(target)
        if (idx >= 0) {
            if (width > 0 && height > 0) {
                deviceTiltTracker.splashAt(
                    target.bounds.centerX() / width.toFloat(),
                    target.bounds.centerY() / height.toFloat(),
                    0.70f,
                )
            }
            keycapPaintPipeline.triggerDemoPulse(idx, target.bounds.centerX(), target.bounds.centerY(), activeTheme)
            postInvalidateOnAnimation()
        }
    }

    /** Immediately halts all in-flight canvas ripples, shockwaves, jelly squash, and key trails. */
    fun clearTransientEffects() {
        keycapPaintPipeline.clearTransientEffects()
        keyPreviewPopup.dismiss()
        alternatePopup.dismiss()
    }

    private fun findKeyIndex(x: Float, y: Float): Int {
        return keyboardTouchTracker.findKeyIndex(x, y, resolvedKeys, width.toFloat(), height.toFloat())
    }

    private fun dispatchKey(key: Key, touchX: Float, touchY: Float) {
        var action = key.activeAction(isShifted)
        if (action == KeyAction.SwitchLayout && isBottomRowKeyEmoji) {
            action = KeyAction.SwitchEmoji
        }
        keyListener?.onKeyWithTouch(key, action, touchX, touchY)
        keyListener?.onKey(key, action)

        // Auto-release shift after one character (one-shot shift), unless Caps Lock is active
        if (isShifted && !isCapsLock && action !is KeyAction.Shift) {
            isShifted = false
            invalidate()
        }
    }

    private fun dispatchKey(key: Key) {
        dispatchKey(key, touchGestureDispatcher.touchStartX, touchGestureDispatcher.touchStartY)
    }
}


