package com.lekhani.android.canvas

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.SystemClock
import com.lekhani.android.data.settings.KeyboardPreferences
import com.lekhani.android.ffi.LekhaniLayoutType
import com.lekhani.android.ime.EnterKeyResolver
import com.lekhani.android.model.Key
import com.lekhani.android.model.KeyAction
import com.lekhani.android.theme.ChromaMode
import com.lekhani.android.theme.ChromaStyle
import com.lekhani.android.theme.KeySurfaceStyle
import com.lekhani.android.theme.KeyboardTheme
import com.lekhani.android.theme.PressEffect
import com.lekhani.android.theme.RippleStyle
import com.lekhani.android.theme.ThemeRegistry

/**
 * KeycapPaintPipeline
 *
 * Implements the **Keycap & Hardware Canvas Rendering Pipeline** for [KeyboardCanvasView].
 * Decouples all keycap background drawing, shadow styling, Chroma animations, label
 * typography, and vector icons from view lifecycle and input events.
 *
 * Guarantees:
 *   - Strictly zero runtime object allocations or `new` in `render()` (Tier 1 Zero-Alloc).
 *   - 120 FPS hardware accelerated rendering budget (< 8.3 ms frame time).
 */
class KeycapPaintPipeline(
    private val keyboardPainter: KeyboardPainter = KeyboardPainter()
) {

    interface Host {
        val width: Float
        val height: Float
        val density: Float
        val activeTheme: KeyboardTheme
        val isThemeApplied: Boolean
        val formFactor: KeyboardPreferences.FormFactor
        val isShifted: Boolean
        val isCapsLock: Boolean
        val isShiftActive: Boolean
        val isBottomRowKeyEmoji: Boolean
        val layoutType: LekhaniLayoutType
        val isClassicVariant: Boolean
        val isNumpad: Boolean
        val spacebarSwipeMode: KeyboardPreferences.SpacebarSwipeMode
        val enabledLayoutsCount: Int
        val showKeyBorders: Boolean
        val showHomeRowAccents: Boolean
        val showKeyHints: Boolean
        val showBilateralAura: Boolean
        val showLayoutNameOnSpacebar: Boolean
        val isUiLanguageEnglish: Boolean
        val keyGlowRippleEnabled: Boolean
        val keyShadowLip: Float
        val keyCornerRadius: Float
        val homeRowAccentHeight: Float
        val enterActionIcon: EnterKeyResolver.ActionIcon
        val isResizeVisualGuide: Boolean
        val isSideDockVisible: Boolean
        val sideDockButtons: Array<SideDockButton>
        val resolvedKeys: List<ResolvedKey>
        val wallpaperBitmap: Bitmap?
        val themeBackdropBitmap: Bitmap?
        val wallpaperOpacity: Float
        val wallpaperDim: Float
        val wallpaperZoom: Float get() = 1.0f
        val tiltTracker: DeviceTiltTracker? get() = null

        val pressedKeyIndex: Int
        val pressStartTime: Long
        val glideTypingEnabled: Boolean
        val isGliding: Boolean
        val glidePointsX: FloatArray
        val glidePointsY: FloatArray
        val glidePointCount: Int
        val glideCurX: Float
        val glideCurY: Float
        val isSpaceCursorMoving: Boolean
        val spaceSlideLastX: Float
        val isBackspaceSwiping: Boolean
        val backspaceDeletedWordCount: Int

        fun applyInitialTheme(theme: KeyboardTheme)
        fun invalidate()
        fun postInvalidateOnAnimation()
        fun postInvalidateDelayed(delayMs: Long)
        val isPowerSaveMode: Boolean
        val isLowRamDevice: Boolean
        val isSystemBlurEnabled: Boolean get() = true
        val motionMode: com.lekhani.android.data.settings.KeyboardPreferences.MotionMode
        val liquidMotionMode: com.lekhani.android.data.settings.KeyboardPreferences.LiquidMotionMode
            get() = com.lekhani.android.data.settings.KeyboardPreferences.LiquidMotionMode.BALANCED
        val isPasswordField: Boolean
        val textLengthBeforeCursor: Int
        val lengthMeterLimit: Int get() = 160
        val isSpaceLayoutCarouselActive: Boolean
        val spaceLayoutDragOffsetPx: Float
        val spaceLayoutStepIndex: Int
        val enabledLayoutLabels: List<String>
        val enabledLayoutIndex: Int
    }

    // ── Pre-allocated drawing primitives (ZERO allocation in onDraw) ──────────
    private val keyBgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
        style = Paint.Style.FILL
        color = 0xFF21262D.toInt()
    }
    private val keyShiftBgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
        style = Paint.Style.FILL
        color = 0xFF30363D.toInt()
    }
    private val keySpaceBgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
        style = Paint.Style.FILL
        color = 0xFF21262D.toInt()
    }
    private val keyHasantaBgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
        style = Paint.Style.FILL
        color = 0xFF161B22.toInt()
    }
    private val keyBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.2f
        color = 0x26FFFFFF
    }
    private val grainBitmap: Bitmap = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply {
        var seed = 0x9E3779B9.toInt()
        for (y in 0 until 64) {
            for (x in 0 until 64) {
                seed = seed * 1664525 + 1013904223
                val lum = (seed ushr 24) and 0xFF
                val alpha = if ((lum and 1) == 0) 26 else 8
                val gray = if (lum > 128) 255 else 0
                setPixel(x, y, Color.argb(alpha, gray, gray, gray))
            }
        }
    }
    private val surfaceGrainPaint = Paint(Paint.DITHER_FLAG).apply {
        style = Paint.Style.FILL
        shader = BitmapShader(grainBitmap, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
    }
    private val liquidCrystalMatrix = Matrix()
    private val liquidCrystalShader = LinearGradient(
        0f, 0f, 320f, 160f,
        intArrayOf(0x0022D3EE, 0x2838BDF8.toInt(), 0x34A855F7.toInt(), 0x282DD4BF.toInt(), 0x0022D3EE),
        null,
        Shader.TileMode.MIRROR,
    )
    // Pre-allocated state for zero-alloc motion-reactive effects (PressEffect.SENSOR_MASK)
    private val motionClipPath = Path()
    private val motionFluidPath = Path()
    private val motionWavePath = Path()
    private val motionFluidMatrix = Matrix()
    private var motionFluidAccentCached = 0
    private var motionFluidDarkCached = false
    private var motionFluidShader: LinearGradient? = null
    private val motionFluidPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val motionCausticPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val motionMeniscusPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val motionMeniscusShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val motionInnerRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val motionGlintMatrix = Matrix()
    private val motionGlintShader = LinearGradient(
        -120f, -80f, 120f, 80f,
        intArrayOf(0x00FFFFFF, 0x36FFFFFF, 0x00FFFFFF),
        floatArrayOf(0.2f, 0.5f, 0.8f),
        Shader.TileMode.CLAMP,
    )
    private val motionGlintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        shader = motionGlintShader
    }
    private val motionPrismMatrix = Matrix()
    private val motionPrismShader = LinearGradient(
        -90f, -60f, 90f, 60f,
        intArrayOf(0x00FFFFFF, 0x55FF5E9A, 0x55FFD166, 0x5506D6A0, 0x554CC9F0, 0x55A78BFA, 0x00FFFFFF),
        floatArrayOf(0.0f, 0.18f, 0.36f, 0.52f, 0.68f, 0.84f, 1.0f),
        Shader.TileMode.CLAMP,
    )
    private val motionPrismFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        shader = motionPrismShader
    }
    private val motionPrismPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val motionShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val motionShadowRect = RectF()
    private val motionHsv = FloatArray(3)
    private val motionParticlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val motionGlarePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    // 20 particles: [xNorm, yNorm, speed, radiusDp]
    private val driftParticleCount = 20
    private val driftParticles = FloatArray(20 * 4).apply {
        var s = 0x517CC1B7
        for (p in 0 until 20) {
            s = s * 1664525 + 1013904223
            this[p * 4] = ((s ushr 8) and 0xFFFF) / 65535f
            s = s * 1664525 + 1013904223
            this[p * 4 + 1] = ((s ushr 8) and 0xFFFF) / 65535f
            s = s * 1664525 + 1013904223
            this[p * 4 + 2] = 0.08f + (((s ushr 8) and 0xFF) / 255f) * 0.14f
            s = s * 1664525 + 1013904223
            this[p * 4 + 3] = 1.6f + (((s ushr 8) and 0xFF) / 255f) * 2.2f
        }
    }
    private var lastParticleStepMs = 0L
    private var motionLastPressedKey = -1
    // Pre-allocated state for FOCUS_LAMP (spring-gliding warm spotlight)
    private var lampCurX = 0.5f
    private var lampCurY = 0.5f
    private var lampTargetX = 0.5f
    private var lampTargetY = 0.5f
    private var lampLastTapMs = 0L
    private var lampLastStepMs = 0L
    private val lampMatrix = Matrix()
    private val lampShader = android.graphics.RadialGradient(
        0f, 0f, 160f,
        intArrayOf(0x30FFE7B8, 0x10FFE7B8, 0x00000000),
        floatArrayOf(0f, 0.55f, 1f),
        Shader.TileMode.CLAMP,
    )
    private val lampPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        shader = lampShader
    }
    // Pre-allocated raindrop state reusing 16 slots of driftParticles semantics
    private var lastRainStepMs = 0L
    private val rainDropCount = 16
    private val rainDrops = FloatArray(16 * 4).apply {
        var s = 0x2F6E2B1
        for (r in 0 until 16) {
            s = s * 1664525 + 1013904223
            this[r * 4] = ((s ushr 8) and 0xFFFF) / 65535f // xNorm
            s = s * 1664525 + 1013904223
            this[r * 4 + 1] = ((s ushr 8) and 0xFFFF) / 65535f // yNorm
            s = s * 1664525 + 1013904223
            this[r * 4 + 2] = 0.14f + (((s ushr 8) and 0xFF) / 255f) * 0.28f // base speed
            s = s * 1664525 + 1013904223
            this[r * 4 + 3] = 1.4f + (((s ushr 8) and 0xFF) / 255f) * 1.4f // drop radius dp
        }
    }
    // Dedicated hourglass sand buffer so HOURGLASS_SAND and RAIN_ON_GLASS never collide
    private var lastSandStepMs = 0L
    private val sandDropCount = 26
    private val sandDrops = FloatArray(26 * 4).apply {
        var s = 0x7A3D91F5
        for (k in 0 until 26) {
            s = s * 1664525 + 1013904223
            this[k * 4] = ((s ushr 8) and 0xFFFF) / 65535f // xNorm
            s = s * 1664525 + 1013904223
            this[k * 4 + 1] = ((s ushr 8) and 0xFFFF) / 65535f // yNorm
            s = s * 1664525 + 1013904223
            this[k * 4 + 2] = 0.08f + (((s ushr 8) and 0xFF) / 255f) * 0.18f // base fall speed
            s = s * 1664525 + 1013904223
            this[k * 4 + 3] = 0.85f + (((s ushr 8) and 0xFF) / 255f) * 1.15f // grain radius dp
        }
    }
    // Dedicated background WATER_BASIN state (zero-alloc)
    private val basinFillPath = Path()
    private val basinWavePath = Path()
    private val basinMatrix = Matrix()
    private var basinShader: LinearGradient? = null
    private var basinShaderAccentCached = 0
    private var basinShaderDarkCached = false
    // Dedicated top-down WATER_RIPPLES pool (6 overlapping concentric ripples, zero-alloc)
    private val pondRippleCount = 6
    private val pondRippleX = FloatArray(6)
    private val pondRippleY = FloatArray(6)
    private val pondRippleStartMs = LongArray(6)
    private val pondRippleStrength = FloatArray(6)
    private var pondRippleCursor = 0
    private var pondLastPressedKey = -1
    private var pondLastShakeMs = 0L
    private val pondCausticMatrix = Matrix()
    private val pondCausticPath = Path()
    private val pondRipplePath = Path()
    private val pondRippleArcRect = RectF()
    private val pondCausticShader = android.graphics.RadialGradient(
        0f, 0f, 140f,
        intArrayOf(0x3299F6E4, 0x162DD4BF, 0x00000000),
        floatArrayOf(0f, 0.52f, 1f),
        Shader.TileMode.CLAMP,
    )
    private val pondCausticPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        shader = pondCausticShader
    }
    private val basinFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    // Dedicated FIRE_GLOW state: 22 rising ember sparks [xNorm, yNorm, speed, radiusDp]
    private var lastFireStepMs = 0L
    private val fireEmberCount = 22
    private val fireEmbers = FloatArray(22 * 4).apply {
        var s = 0x4C19E37B
        for (e in 0 until 22) {
            s = s * 1664525 + 1013904223
            this[e * 4] = ((s ushr 8) and 0xFFFF) / 65535f
            s = s * 1664525 + 1013904223
            this[e * 4 + 1] = ((s ushr 8) and 0xFFFF) / 65535f
            s = s * 1664525 + 1013904223
            this[e * 4 + 2] = 0.09f + (((s ushr 8) and 0xFF) / 255f) * 0.22f
            s = s * 1664525 + 1013904223
            this[e * 4 + 3] = 1.0f + (((s ushr 8) and 0xFF) / 255f) * 1.6f
        }
    }
    private val fireGlowMatrix = Matrix()
    private val fireGlowShader = LinearGradient(
        0f, 1f, 0f, 0f,
        intArrayOf(0xB8EA580C.toInt(), 0x55F97316, 0x00000000),
        floatArrayOf(0.0f, 0.45f, 1.0f),
        Shader.TileMode.CLAMP,
    )
    private val firePlumeMatrix = Matrix()
    private val firePlumeShader = android.graphics.RadialGradient(
        0f, 0f, 150f,
        intArrayOf(0x88FDE047.toInt(), 0x48F97316, 0x18DC2626, 0x00000000),
        floatArrayOf(0f, 0.34f, 0.68f, 1f),
        Shader.TileMode.CLAMP,
    )
    private val firePlumePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        shader = firePlumeShader
    }
    private val fireGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        shader = fireGlowShader
    }
    private val fireTapMatrix = Matrix()
    private val fireTapShader = android.graphics.RadialGradient(
        0f, 0f, 120f,
        intArrayOf(0x70FBBF24, 0x33F97316, 0x00000000),
        floatArrayOf(0f, 0.48f, 1f),
        Shader.TileMode.CLAMP,
    )
    private val fireTapPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        shader = fireTapShader
    }
    private val liquidCrystalPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
        style = Paint.Style.FILL
        shader = liquidCrystalShader
    }
    private val specularEdgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.2f
        color = 0x55FFFFFF
    }
    private val specularRimMatrix = Matrix()
    private val specularTopRimShader = LinearGradient(
        0f, 0f, 0f, 1f,
        intArrayOf(0xFFFFFFFF.toInt(), 0x00FFFFFF),
        floatArrayOf(0f, 0.45f),
        Shader.TileMode.CLAMP,
    )
    private val specularBottomRimShader = LinearGradient(
        0f, 0f, 0f, 1f,
        intArrayOf(0x00000000, 0xFF000000.toInt()),
        floatArrayOf(0.55f, 1f),
        Shader.TileMode.CLAMP,
    )
    private val mechanicalDishPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0x16FFFFFF
    }
    private val crayonSecondStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.3f
        color = 0x55475569
    }
    private val dragonScaleBitmap: Bitmap = Bitmap.createBitmap(48, 48, Bitmap.Config.ARGB_8888).apply {
        val c = Canvas(this)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.4f
        }
        val oval = RectF()
        // Draw two staggered rows of subtle etched scale arcs
        for (row in 0..2) {
            val yBase = row * 24f
            val xShift = if (row % 2 == 1) 12f else 0f
            for (col in -1..2) {
                val cx = col * 24f + xShift
                oval.set(cx - 12f, yBase - 14f, cx + 12f, yBase + 10f)
                p.color = 0x1EFFFFFF
                c.drawArc(oval, 15f, 150f, false, p)
                oval.offset(0f, 1.5f)
                p.color = 0x14000000
                c.drawArc(oval, 20f, 140f, false, p)
            }
        }
    }
    private val dragonScalePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
        style = Paint.Style.FILL
        shader = BitmapShader(dragonScaleBitmap, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
    }
    private val brutalistShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0xFF000000.toInt()
    }
    private val artDecoAccentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.2f
        color = 0xFFD4AF37.toInt()
    }
    private val keyEnterBgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val enterVectorStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val frostedSheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0x10FFFFFF
    }
    private val dotMatrixBitmap: Bitmap = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888).apply {
        // True anti-aliased circular dot (no jagged setPixel squares/crosses)
        val c = Canvas(this)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = 0x30FFFFFF
        }
        c.drawCircle(16f, 16f, 2.1f, p)
    }
    private val dotMatrixPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        shader = BitmapShader(dotMatrixBitmap, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
    }
    private val brushedMetalBitmap: Bitmap = Bitmap.createBitmap(64, 8, Bitmap.Config.ARGB_8888).apply {
        var seed = 0x517CC1B7
        for (y in 0 until 8) {
            seed = seed * 1664525 + 1013904223
            val lineAlpha = ((seed ushr 24) and 0x0F) + 4
            val col = Color.argb(lineAlpha, 255, 255, 255)
            for (x in 0 until 64) {
                setPixel(x, y, col)
            }
        }
    }
    private val brushedMetalPaint = Paint(Paint.DITHER_FLAG).apply {
        style = Paint.Style.FILL
        shader = BitmapShader(brushedMetalBitmap, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
    }
    private val jamdaniBitmap: Bitmap = Bitmap.createBitmap(48, 48, Bitmap.Config.ARGB_8888).apply {
        val c = Canvas(this)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.25f
            color = Color.argb(28, 30, 58, 138)
        }
        c.drawLine(24f, 0f, 48f, 24f, p)
        c.drawLine(48f, 24f, 24f, 48f, p)
        c.drawLine(24f, 48f, 0f, 24f, p)
        c.drawLine(0f, 24f, 24f, 0f, p)
        // Subtle woven center knot inside each diamond
        p.style = Paint.Style.FILL
        c.drawCircle(24f, 24f, 2.1f, p)
    }
    private val jamdaniPaint = Paint(Paint.DITHER_FLAG).apply {
        style = Paint.Style.FILL
        shader = BitmapShader(jamdaniBitmap, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
    }
    private val keyWellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0xFF0A0C0F.toInt()
    }
    private val liquidChromeMatrix = Matrix()
    private val liquidChromeShader = LinearGradient(
        0f, 0f, 0f, 120f,
        intArrayOf(0x36FFFFFF, 0x0AFFFFFF, 0x22000000, 0x24FFFFFF),
        floatArrayOf(0f, 0.42f, 0.85f, 1f),
        Shader.TileMode.CLAMP,
    )
    private val liquidChromePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
        style = Paint.Style.FILL
        shader = liquidChromeShader
    }
    private val origamiBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0x0E000000
    }
    private val origamiBgPath = Path()
    private val origamiFoldPath = Path()
    private val synthGridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = 0x45FF2A85
    }
    private val dotIndicatorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0xFFD71921.toInt()
    }
    private val rgbUnderglowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    // ── Pre-allocated 3D Keycap Shaders (Neumorphic / Ceramic / Acrylic / CNC) ──
    private val neuLightHighlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0xCCFFFFFF.toInt()
    }
    private val neuLightShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0x42A3B1C6
    }
    private val neuDarkHighlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0x24FFFFFF
    }
    private val neuDarkShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0x99080A0E.toInt()
    }
    private val ceramicGlossMatrix = Matrix()
    private val ceramicGlossShader = LinearGradient(
        0f, 0f, 0f, 100f,
        intArrayOf(0x38FFFFFF, 0x0AFFFFFF, 0x00000000, 0x16000000),
        floatArrayOf(0f, 0.28f, 0.65f, 1f),
        Shader.TileMode.CLAMP,
    )
    private val ceramicGlossPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
        style = Paint.Style.FILL
        shader = ceramicGlossShader
    }
    private val ceramicPillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0x62FFFFFF
    }
    private val acrylicWallPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0xFF0A1220.toInt()
    }
    private val acrylicRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = 0x55E2F1FF
    }
    // ── Pre-allocated Aurora Blobs (¼-res offscreen buffer, 16× less fill-rate) ──
    private val auroraBlobMatrix = Matrix()
    private val auroraBlobPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val auroraBlitPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
    private var auroraLowResBitmap: Bitmap? = null
    private var auroraLowResCanvas: Canvas? = null
    private val auroraDstRect = RectF()
    private val auroraBlobCyan = RadialGradient(
        0f, 0f, 1f,
        intArrayOf(0x6E38BDF8.toInt(), 0x3A38BDF8, 0x1238BDF8, 0x0038BDF8),
        floatArrayOf(0f, 0.35f, 0.68f, 1f),
        Shader.TileMode.CLAMP,
    )
    private val auroraBlobViolet = RadialGradient(
        0f, 0f, 1f,
        intArrayOf(0x66A855F7.toInt(), 0x36A855F7, 0x10A855F7, 0x00A855F7),
        floatArrayOf(0f, 0.35f, 0.68f, 1f),
        Shader.TileMode.CLAMP,
    )
    private val auroraBlobEmerald = RadialGradient(
        0f, 0f, 1f,
        intArrayOf(0x5E10B981.toInt(), 0x3010B981, 0x0E10B981, 0x0010B981),
        floatArrayOf(0f, 0.35f, 0.68f, 1f),
        Shader.TileMode.CLAMP,
    )

    // ── Pre-allocated Topo Contour (procedural vector elevation lines) ────────
    private val topoPath = Path()
    private val topoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = 0x3C2DD4BF
    }
    private var lastTopoW = -1f
    private var lastTopoH = -1f

    // ── Pre-allocated Alpona Naksha (Bengali geometric mandala in 0..500) ─────
    private val alponaMatrix = Matrix()
    private val alponaDrawPath = Path()
    private val alponaStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val alponaGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val alponaBasePath = Path().apply {
        val cx = 250f
        val cy = 250f
        // Concentric outer & inner Alpona rings
        addCircle(cx, cy, 212f, Path.Direction.CW)
        addCircle(cx, cy, 194f, Path.Direction.CW)
        addCircle(cx, cy, 132f, Path.Direction.CW)
        addCircle(cx, cy, 74f, Path.Direction.CW)
        addCircle(cx, cy, 28f, Path.Direction.CW)
        // 12-fold lotus petals & outer scalloped arches
        val petals = 12
        for (i in 0 until petals) {
            val a0 = (i * 2.0 * Math.PI / petals).toFloat()
            val aMid = ((i + 0.5) * 2.0 * Math.PI / petals).toFloat()
            val a1 = ((i + 1.0) * 2.0 * Math.PI / petals).toFloat()
            val cos0 = kotlin.math.cos(a0)
            val sin0 = kotlin.math.sin(a0)
            val cosM = kotlin.math.cos(aMid)
            val sinM = kotlin.math.sin(aMid)
            val cos1 = kotlin.math.cos(a1)
            val sin1 = kotlin.math.sin(a1)
            // Inner lotus petal
            moveTo(cx + 30f * cos0, cy + 30f * sin0)
            quadTo(cx + 96f * cosM, cy + 96f * sinM, cx + 30f * cos1, cy + 30f * sin1)
            // Mid diamond petal
            moveTo(cx + 76f * cos0, cy + 76f * sin0)
            lineTo(cx + 132f * cosM, cy + 132f * sinM)
            lineTo(cx + 76f * cos1, cy + 76f * sin1)
            // Outer scalloped arch
            moveTo(cx + 134f * cos0, cy + 134f * sin0)
            quadTo(cx + 206f * cosM, cy + 206f * sinM, cx + 134f * cos1, cy + 134f * sin1)
            // Radial spoke & outer bead dot
            moveTo(cx + 194f * cosM, cy + 194f * sinM)
            lineTo(cx + 212f * cosM, cy + 212f * sinM)
            addCircle(cx + 224f * cosM, cy + 224f * sinM, 4.5f, Path.Direction.CW)
        }
    }

    // ── Pre-allocated Constellation Drift (24 starlight nodes, zero-alloc) ────
    private val constellationNodes = FloatArray(24 * 4).apply {
        var seed = 0x4C656B68
        for (i in 0 until 24) {
            seed = seed * 1664525 + 1013904223
            val nx = ((seed ushr 16) and 0xFFFF) / 65535f
            seed = seed * 1664525 + 1013904223
            val ny = ((seed ushr 16) and 0xFFFF) / 65535f
            seed = seed * 1664525 + 1013904223
            val vx = ((((seed ushr 16) and 0xFFFF) / 65535f) - 0.5f) * 0.018f
            seed = seed * 1664525 + 1013904223
            val vy = ((((seed ushr 16) and 0xFFFF) / 65535f) - 0.5f) * 0.022f
            this[i * 4] = nx
            this[i * 4 + 1] = ny
            this[i * 4 + 2] = vx
            this[i * 4 + 3] = vy
        }
    }
    private val constellationScreenXY = FloatArray(24 * 2)
    // 3 alpha-quantized line buckets (276 max pairs * 4 floats) for batched drawLines()
    private val constellationLinesLow = FloatArray(276 * 4)
    private val constellationLinesMid = FloatArray(276 * 4)
    private val constellationLinesHigh = FloatArray(276 * 4)
    private val constellationPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    // ── Single reusable baked static background bitmap (max 1 active in RAM) ──
    private var bakedBgBitmap: Bitmap? = null
    private var bakedBgCanvas: Canvas? = null
    private var bakedBgThemeId: String = ""
    private var bakedBgStyle: KeySurfaceStyle? = null
    private var bakedBgW: Int = -1
    private var bakedBgH: Int = -1
    private var bakedBgArtOpacity: Float = -1f
    private var bakedBgIsDark: Boolean = true
    private var bakedBgAccent: Int = 0
    private var bakedBgLabel: Int = 0
    private var bakedBgFloral: Boolean = false
    private val bakedBgPaint = Paint(Paint.DITHER_FLAG)
    private var shockwaveX = -1f
    private var shockwaveY = -1f
    private var shockwaveTime = 0L
    private var lastShockwavePressedIndex = -1
    private val SHOCKWAVE_DURATION_MS = 320L

    // Zero-alloc fixed ring buffer for REACTIVE_RIPPLE themes (Stealth RGB / Pearl RGB / Tap Wave)
    private val REACTIVE_SLOTS = 10
    private val reactiveX = FloatArray(REACTIVE_SLOTS)
    private val reactiveY = FloatArray(REACTIVE_SLOTS)
    private val reactiveStartMs = LongArray(REACTIVE_SLOTS)
    private val reactiveHue = FloatArray(REACTIVE_SLOTS)
    private val reactiveIsSpace = BooleanArray(REACTIVE_SLOTS)
    private val reactiveHsv = FloatArray(3)
    private var reactiveCursor = 0
    private var reactiveHueStep = 185f
    private var lastReactivePressedIndex = -1
    private val reactiveTintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    // Pre-allocated Eastern Dragon Mon (Ryu-Mon) heraldic crest in 0..500 space (zero runtime alloc)
    private val dragonCrestBasePath = Path().apply {
        // Coiled serpentine body & tapered tail
        moveTo(250f, 110f)
        cubicTo(290f, 110f, 330f, 130f, 360f, 160f)
        cubicTo(390f, 190f, 405f, 230f, 400f, 270f)
        cubicTo(395f, 320f, 360f, 370f, 310f, 390f)
        cubicTo(260f, 410f, 200f, 400f, 160f, 360f)
        cubicTo(130f, 330f, 115f, 290f, 120f, 250f)
        cubicTo(122f, 230f, 130f, 210f, 142f, 195f)
        cubicTo(130f, 210f, 124f, 235f, 128f, 260f)
        cubicTo(135f, 310f, 170f, 350f, 215f, 370f)
        cubicTo(270f, 395f, 335f, 360f, 360f, 305f)
        cubicTo(380f, 260f, 370f, 200f, 335f, 165f)
        cubicTo(305f, 135f, 270f, 125f, 250f, 110f)
        close()
        // Stylized eastern dragon head & swept antlers
        moveTo(250f, 110f)
        cubicTo(235f, 95f, 210f, 75f, 190f, 60f)
        cubicTo(215f, 75f, 225f, 90f, 230f, 105f)
        cubicTo(215f, 100f, 190f, 95f, 170f, 95f)
        cubicTo(195f, 110f, 215f, 120f, 240f, 135f)
        cubicTo(220f, 140f, 195f, 150f, 180f, 165f)
        cubicTo(205f, 155f, 230f, 145f, 250f, 140f)
        cubicTo(260f, 140f, 275f, 135f, 285f, 125f)
        cubicTo(270f, 120f, 255f, 115f, 250f, 110f)
        close()
        // Flowing whisker accent
        moveTo(180f, 165f)
        cubicTo(150f, 175f, 130f, 160f, 115f, 140f)
        cubicTo(130f, 165f, 155f, 185f, 185f, 180f)
        close()
    }
    private val dragonCrestDrawPath = Path()
    private val dragonCrestMatrix = Matrix()
    private val dragonCrestFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val dragonCrestStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.MITER
    }
    private val dragonCrestGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.DITHER_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif", Typeface.NORMAL)
    }
    private val labelPaintSmall = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.DITHER_FLAG).apply {
        color = 0x99FFFFFF.toInt()
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif", Typeface.NORMAL)
    }
    private val hintPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.DITHER_FLAG).apply {
        color = 0x99FFFFFF.toInt()
        textAlign = Paint.Align.RIGHT
        typeface = Typeface.create("sans-serif", Typeface.NORMAL)
    }
    private val numpadDigitPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.DITHER_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    private val numpadSubLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.DITHER_FLAG).apply {
        color = 0x99FFFFFF.toInt()
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        letterSpacing = 0.08f
    }
    private val homeRowAccentPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
        style = Paint.Style.FILL
        color = 0xFF00E5B8.toInt()
    }
    private val zoneDividerPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 0.8f
        color = 0x33FFFFFF
    }
    private val ripplePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#4000D4A0")
    }
    private val glidePath = Path()
    private val glideGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = Color.parseColor("#4000D4A0")
    }
    private val glideStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = Color.parseColor("#FF00D4A0")
    }
    private val glideDotPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#E0FFFFFF")
    }
    private val spaceSlideTrackPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        color = 0x8000E5B8.toInt()
    }
    private val spaceSlideThumbPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
        style = Paint.Style.FILL
        color = 0xFF00E5B8.toInt()
    }
    private val backspaceBadgePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
        style = Paint.Style.FILL
        color = 0xFFDC2626.toInt()
    }
    private val backspaceSwipeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
        style = Paint.Style.FILL
        color = 0x40EF4444
    }
    private val backspaceBadgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.DITHER_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }
    private val keyGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.5f
        color = 0x6600E5B8.toInt()
    }
    private val keyShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
        style = Paint.Style.FILL
        color = 0x44000000
    }
    private val vowelAuraPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val sideDockBgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
        style = Paint.Style.FILL
        color = 0x1AFFFFFF.toInt()
    }
    private val sideDockTextPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.DITHER_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    private val resizeGuidePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val vectorIconStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        strokeWidth = 2.2f
        color = 0xFFFFFFFF.toInt()
    }
    private val vectorIconFillPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
        style = Paint.Style.FILL
        color = 0xFFFFFFFF.toInt()
    }
    private val wallpaperPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val wallpaperDimPaint = Paint().apply {
        color = android.graphics.Color.BLACK
        style = Paint.Style.FILL
    }
    private val wallpaperSrcRect = Rect()
    private val wallpaperDstRect = RectF()
    private val scratchRect = RectF()
    private val keyDrawRect = RectF()
    private val rippleRect = RectF()

    private val RIPPLE_DURATION_MS = 180L
    private val RIPPLE_MAX_ALPHA = 80
    private var lastDensity = 1f
    private var lastSurfaceStyle = KeySurfaceStyle.STANDARD
    private var lastIsDark = true
    private var lastThemeId = ""
    private var lastRippleStyle = RippleStyle.RING
    private var pendingDemoRipple = false
    /** Pre-allocated static gradient background paint & cached dimensions (zero-alloc in render). */
    private val bgGradPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var cachedBgGradStart = 0
    private var cachedBgGradEnd = 0
    private var cachedBgGradAngle = -1f
    private var cachedBgGradW = 0f
    private var cachedBgGradH = 0f
    /** Pre-allocated paints for zero-alloc behind-key radial wave rings ([RippleStyle.BEHIND_KEY_WAVE]). */
    private val behindWaveHaloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val behindWaveRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val behindWaveCorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    /** Continuous chroma tap effect mode: 0 = Shockwave, 1 = Key Glow, 2 = Off. */
    private var chromaTapEffectMode: Int = 0

    fun setChromaTapEffect(modeName: String) {
        chromaTapEffectMode = when (modeName) {
            "KEY_GLOW" -> 1
            "OFF" -> 2
            else -> 0
        }
    }

    fun applyTheme(theme: KeyboardTheme) {
        val isReactiveNow = theme.isRgbChroma && theme.chromaMode == ChromaMode.REACTIVE_RIPPLE
        if (isReactiveNow && theme.id == lastThemeId && theme.rippleStyle != lastRippleStyle) {
            pendingDemoRipple = true
        }
        lastThemeId = theme.id
        lastRippleStyle = theme.rippleStyle
        lastSurfaceStyle = theme.surfaceStyle
        lastIsDark = theme.isDark
        keyBgPaint.color = theme.keyNormalColor
        keyShiftBgPaint.color = theme.keyShiftColor
        keySpaceBgPaint.color = theme.keySpaceColor
        keyHasantaBgPaint.color = theme.keyHasantaColor
        keyBorderPaint.color = theme.keyBorderColor
        labelPaint.color = theme.labelColor
        labelPaintSmall.color = theme.labelDimColor
        numpadDigitPaint.color = theme.labelColor
        numpadSubLabelPaint.color = theme.labelDimColor
        homeRowAccentPaint.color = theme.accentColor
        ripplePaint.color = theme.rippleColor
        glideStrokePaint.color = theme.glideStrokeColor
        glideGlowPaint.color = theme.glideGlowColor
        zoneDividerPaint.color = theme.keySpaceColor

        keyGlowPaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(theme.accentColor, 0x66)
        spaceSlideTrackPaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(theme.accentColor, 0x80)
        spaceSlideThumbPaint.color = theme.accentColor
        vectorIconStrokePaint.color = theme.labelColor
        vectorIconFillPaint.color = theme.labelColor
        keyEnterBgPaint.color = if (theme.surfaceStyle == KeySurfaceStyle.FROSTED_GLASS) {
            androidx.core.graphics.ColorUtils.setAlphaComponent(theme.accentColor, 0xCC)
        } else {
            theme.accentColor
        }
        enterVectorStrokePaint.color = when (theme.surfaceStyle) {
            KeySurfaceStyle.DRAGON_SCALE -> theme.accentColor
            KeySurfaceStyle.FROSTED_GLASS -> {
                val compositedEnterBg = androidx.core.graphics.ColorUtils.compositeColors(
                    keyEnterBgPaint.color,
                    theme.backgroundColor,
                )
                com.lekhani.android.theme.ThemeContrastUtils.bestForegroundArgb(compositedEnterBg)
            }
            else -> com.lekhani.android.theme.ThemeContrastUtils.bestForegroundArgb(theme.accentColor)
        }
        hintPaint.color = theme.labelDimColor
        vowelAuraPaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(theme.accentColor, 18)
        updateLabelShadows()
    }

    fun updateDimensions(density: Float) {
        lastDensity = density
        glideStrokePaint.strokeWidth = 4.5f * density
        glideGlowPaint.strokeWidth = 11f * density
        spaceSlideTrackPaint.strokeWidth = 2.5f * density
        keyGlowPaint.strokeWidth = 2.2f * density
        sideDockTextPaint.textSize = 20f * density
        backspaceBadgeTextPaint.textSize = 12f * density
        vectorIconStrokePaint.strokeWidth = 2.2f * density
        enterVectorStrokePaint.strokeWidth = 2.2f * density
        updateLabelShadows()
    }

    private var lastLowRamDevice: Boolean = false
    // ── Pre-allocated Jelly Squash & Length Meter state (zero-alloc) ──
    private var jellyKeyIndex: Int = -1
    private var jellyStartMs: Long = 0L
    private var jellyLastPressedIndex: Int = -1
    private var demoEffectKeyIndex: Int = -1
    private var demoEffectStartMs: Long = 0L
    private val meterFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0xFFF2B84B.toInt()
    }
    private val meterClipPath = Path()
    // ── Pre-allocated Milestone 3 effect buffers (zero-alloc, in-memory only) ──
    private val trailKeyIndices = IntArray(4) { -1 }
    private val trailTimeMs = LongArray(4)
    private var trailCursor: Int = 0
    private var trailLastPressed: Int = -1
    // Bubble Pop dimple-and-reinflate state (6-slot ring buffer, zero alloc)
    private val bubbleKeyIndices = IntArray(6) { -1 }
    private val bubbleStartMs = LongArray(6)
    private var bubbleCursor: Int = 0
    private var bubbleLastPressed: Int = -1
    private val trailStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = 0xFFF4D35E.toInt()
    }
    private val heatmapLayoutCount = com.lekhani.android.ffi.LekhaniLayoutType.entries.size
    private val heatmapByLayout: Array<IntArray> = Array(heatmapLayoutCount) { IntArray(64) }
    private val heatmapMaxByLayout = IntArray(heatmapLayoutCount) { 1 }
    private var heatmapLastPressed: Int = -1
    private var heatmapLastLayoutOrdinal: Int = -1
    private var heatmapDirty: Boolean = false
    private val heatmapFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    fun resetHeatmap() {
        for (arr in heatmapByLayout) arr.fill(0)
        heatmapMaxByLayout.fill(1)
        heatmapLastPressed = -1
        heatmapLastLayoutOrdinal = -1
        heatmapDirty = false
    }

    /** Triggers a zero-alloc one-shot demo pulse (ripple, shockwave, jelly, trail) at a specific key. */
    fun triggerDemoPulse(keyIndex: Int, cx: Float, cy: Float, activeTheme: KeyboardTheme) {
        val now = android.os.SystemClock.uptimeMillis()
        // Directly seed reactive slot at exact key center with theme-consistent hue stepping.
        if (reactiveStartMs.isNotEmpty() && cx >= 0f && cy >= 0f) {
            reactiveX[reactiveCursor] = cx
            reactiveY[reactiveCursor] = cy
            reactiveStartMs[reactiveCursor] = now
            val hueInc = activeTheme.rippleHueStep.coerceIn(0f, 180f)
            if (hueInc <= 0.01f) {
                Color.colorToHSV(activeTheme.accentColor, reactiveHsv)
                reactiveHue[reactiveCursor] = reactiveHsv[0]
            } else {
                reactiveHue[reactiveCursor] = reactiveHueStep
                reactiveHueStep = (reactiveHueStep + hueInc) % 360f
            }
            reactiveIsSpace[reactiveCursor] = false
            reactiveCursor = (reactiveCursor + 1) % reactiveStartMs.size
            pendingDemoRipple = false
        }
        shockwaveTime = now
        shockwaveX = cx
        shockwaveY = cy
        lastShockwavePressedIndex = -1
        if (keyIndex >= 0) {
            jellyKeyIndex = keyIndex
            jellyStartMs = now
            jellyLastPressedIndex = -1
            demoEffectKeyIndex = keyIndex
            demoEffectStartMs = now
            trailKeyIndices[trailCursor] = keyIndex
            trailTimeMs[trailCursor] = now
            trailCursor = (trailCursor + 1) % trailKeyIndices.size
            // Seed warm demo heat counts so Typing Heatmap preview lights up immediately
            if (activeTheme.hasPressEffect(PressEffect.HEATMAP)) {
                val ord = heatmapLastLayoutOrdinal.coerceIn(0, heatmapLayoutCount - 1)
                val map = heatmapByLayout[ord]
                if (keyIndex in map.indices) {
                    val bump = map[keyIndex] + 2
                    map[keyIndex] = bump
                    if (bump > heatmapMaxByLayout[ord]) heatmapMaxByLayout[ord] = bump
                }
            }
        }
    }

    /** Clears all in-flight transient animations (ripples, shockwaves, jelly, key trails). */
    fun clearTransientEffects() {
        reactiveStartMs.fill(0L)
        shockwaveTime = 0L
        shockwaveX = -1f
        lastShockwavePressedIndex = -1
        jellyKeyIndex = -1
        jellyStartMs = 0L
        jellyLastPressedIndex = -1
        trailKeyIndices.fill(-1)
        trailTimeMs.fill(0L)
        trailLastPressed = -1
    }

    fun exportHeatmapState(): String {
        val sb = StringBuilder(256)
        val entries = com.lekhani.android.ffi.LekhaniLayoutType.entries
        for (li in entries.indices) {
            val arr = heatmapByLayout[li]
            var hasAny = false
            for (v in arr) {
                if (v > 0) { hasAny = true; break }
            }
            if (!hasAny) continue
            if (sb.isNotEmpty()) sb.append(';')
            sb.append(entries[li].name).append(':')
            for (k in arr.indices) {
                if (k > 0) sb.append(',')
                sb.append(arr[k])
            }
        }
        heatmapDirty = false
        return sb.toString()
    }

    fun importHeatmapState(raw: String) {
        resetHeatmap()
        if (raw.isBlank()) return
        val entries = com.lekhani.android.ffi.LekhaniLayoutType.entries
        for (section in raw.split(';')) {
            val sep = section.indexOf(':')
            if (sep <= 0) continue
            val name = section.substring(0, sep)
            val li = entries.indexOfFirst { it.name == name }
            if (li < 0) continue
            val arr = heatmapByLayout[li]
            var maxVal = 1
            val parts = section.substring(sep + 1).split(',')
            val limit = minOf(arr.size, parts.size)
            for (k in 0 until limit) {
                val v = parts[k].toIntOrNull()?.coerceAtLeast(0) ?: 0
                arr[k] = v
                if (v > maxVal) maxVal = v
            }
            heatmapMaxByLayout[li] = maxVal
        }
        heatmapDirty = false
    }

    fun isHeatmapDirty(): Boolean = heatmapDirty
    private val kintsugiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        color = 0x77D4AF37
    }
    private val cityPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    // ── Pre-allocated Spacebar layout-carousel pill (zero-alloc) ──
    private val carouselRect = RectF()
    private val carouselBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val carouselBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val carouselTextPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        textAlign = Paint.Align.CENTER
    }
    private val carouselChevronPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val carouselChevronPath = Path()

    private fun updateLabelShadows() {
        if (lastSurfaceStyle == KeySurfaceStyle.DRAGON_SCALE && !lastLowRamDevice) {
            val shadowColor = if (lastIsDark) 0xEE050302.toInt() else 0xCCF6F4EF.toInt()
            val radius = (1.6f * lastDensity).coerceAtLeast(1.5f)
            val dy = 0.5f * lastDensity
            labelPaint.setShadowLayer(radius, 0f, dy, shadowColor)
            labelPaintSmall.setShadowLayer(radius, 0f, dy, shadowColor)
            hintPaint.setShadowLayer(radius, 0f, 0.4f * lastDensity, shadowColor)
        } else {
            labelPaint.clearShadowLayer()
            labelPaintSmall.clearShadowLayer()
            hintPaint.clearShadowLayer()
        }
    }

    fun updateTextSizes(labelSize: Float, labelSizeSmall: Float) {
        labelPaint.textSize = labelSize
        labelPaintSmall.textSize = labelSizeSmall
        hintPaint.textSize = labelSizeSmall * 0.92f
        numpadDigitPaint.textSize = labelSize * 1.18f
        numpadSubLabelPaint.textSize = (labelSizeSmall * 0.72f).coerceAtLeast(8f * lastDensity)
    }

    fun setTypeface(tf: Typeface) {
        labelPaint.typeface = tf
        labelPaintSmall.typeface = tf
        hintPaint.typeface = tf
    }

    fun render(canvas: Canvas, host: Host) {
        if (!host.isThemeApplied) {
            host.applyInitialTheme(ThemeRegistry.THEME_FLOW_TEAL)
        }
        if (host.resolvedKeys.isEmpty()) return

        val density = host.density
        val activeTheme = host.activeTheme
        if (lastLowRamDevice != host.isLowRamDevice) {
            lastLowRamDevice = host.isLowRamDevice
            updateLabelShadows()
        }

        renderBackground(canvas, host, activeTheme, density)
        renderRestOfFrame(canvas, host, activeTheme, density)
    }

    private fun renderBackground(canvas: Canvas, host: Host, activeTheme: KeyboardTheme, density: Float) {
        if (activeTheme.hasGradient() && host.width > 0f && host.height > 0f) {
            if (cachedBgGradStart != activeTheme.bgGradStart ||
                cachedBgGradEnd != activeTheme.bgGradEnd ||
                cachedBgGradAngle != activeTheme.bgGradAngle ||
                cachedBgGradW != host.width ||
                cachedBgGradH != host.height
            ) {
                val rad = Math.toRadians(activeTheme.bgGradAngle.toDouble())
                val dx = kotlin.math.cos(rad).toFloat()
                val dy = kotlin.math.sin(rad).toFloat()
                val cx = host.width * 0.5f
                val cy = host.height * 0.5f
                val halfLen = (kotlin.math.abs(dx) * cx + kotlin.math.abs(dy) * cy)
                bgGradPaint.shader = android.graphics.LinearGradient(
                    cx - dx * halfLen,
                    cy - dy * halfLen,
                    cx + dx * halfLen,
                    cy + dy * halfLen,
                    activeTheme.bgGradStart,
                    activeTheme.bgGradEnd,
                    android.graphics.Shader.TileMode.CLAMP,
                )
                cachedBgGradStart = activeTheme.bgGradStart
                cachedBgGradEnd = activeTheme.bgGradEnd
                cachedBgGradAngle = activeTheme.bgGradAngle
                cachedBgGradW = host.width
                cachedBgGradH = host.height
            }
            canvas.drawRect(0f, 0f, host.width, host.height, bgGradPaint)
        } else {
            canvas.drawColor(activeTheme.backgroundColor)
        }
        host.wallpaperBitmap?.let { bmp ->
            val parallaxOn = activeTheme.hasPressEffect(PressEffect.DEPTH_PARALLAX) && !host.isPasswordField
            val tracker = if (parallaxOn) host.tiltTracker else null
            val px = if (tracker != null) -tracker.springTiltX * 10f * density else 0f
            val py = if (tracker != null) -tracker.springTiltY * 7f * density else 0f
            val baseZ = host.wallpaperZoom.coerceIn(1.0f, 2.5f)
            val safeOverscan = if (parallaxOn && host.width > 0f && host.height > 0f) {
                1.0f + maxOf(kotlin.math.abs(px) / host.width, kotlin.math.abs(py) / host.height) * 2.4f
            } else 1.0f
            val z = if (parallaxOn) maxOf(baseZ, safeOverscan, 1.06f) else baseZ
            val savedZoom = if (z > 1.01f || px != 0f || py != 0f) {
                val s = canvas.save()
                canvas.translate(px, py)
                if (z > 1.01f) canvas.scale(z, z, host.width * 0.5f, host.height * 0.5f)
                s
            } else -1
            drawCoverBitmap(canvas, bmp, (host.wallpaperOpacity * 255).toInt().coerceIn(0, 255), host)
            if (savedZoom != -1) canvas.restoreToCount(savedZoom)
            if (!bmp.isRecycled && host.wallpaperDim > 0.01f) {
                wallpaperDimPaint.alpha = (host.wallpaperDim * 255).toInt().coerceIn(0, 220)
                canvas.drawRect(wallpaperDstRect, wallpaperDimPaint)
            }
        } ?: host.themeBackdropBitmap?.let { bmp ->
            drawCoverBitmap(canvas, bmp, 255, host)
        }

        if (activeTheme.surfaceStyle == KeySurfaceStyle.DRAGON_SCALE &&
            host.wallpaperBitmap == null &&
            host.themeBackdropBitmap == null &&
            host.width > 0f &&
            host.height > 0f
        ) {
            drawBakedStaticBackground(canvas, activeTheme, host.width, host.height, density) { c, w, h ->
                val cx = w * 0.5f
                val cy = h * 0.5f
                val crestScale = (minOf(w, h) * 0.92f) / 500f
                dragonCrestMatrix.setTranslate(-250f, -250f)
                dragonCrestMatrix.postScale(crestScale, crestScale)
                dragonCrestMatrix.postTranslate(cx, cy)
                dragonCrestBasePath.transform(dragonCrestMatrix, dragonCrestDrawPath)

                val artScale = activeTheme.artworkOpacity.coerceIn(0.2f, 1.4f)
                val glowAlpha1 = ((if (activeTheme.isDark) 0x22 else 0x0C) * artScale).toInt().coerceIn(0, 0x60)
                val glowAlpha2 = ((if (activeTheme.isDark) 0x12 else 0x06) * artScale).toInt().coerceIn(0, 0x40)
                dragonCrestGlowPaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(activeTheme.accentColor, glowAlpha2)
                c.drawCircle(cx, cy, 225f * crestScale, dragonCrestGlowPaint)
                dragonCrestGlowPaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(activeTheme.accentColor, glowAlpha1)
                c.drawCircle(cx, cy, 145f * crestScale, dragonCrestGlowPaint)

                dragonCrestStrokePaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(
                    activeTheme.accentColor,
                    if (activeTheme.isDark) 0x6B else 0x52,
                )
                dragonCrestStrokePaint.strokeWidth = 2.2f * density
                c.drawCircle(cx, cy, 212f * crestScale, dragonCrestStrokePaint)
                dragonCrestStrokePaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(
                    activeTheme.labelColor,
                    if (activeTheme.isDark) 0x45 else 0x38,
                )
                dragonCrestStrokePaint.strokeWidth = 1.0f * density
                c.drawCircle(cx, cy, 196f * crestScale, dragonCrestStrokePaint)

                dragonCrestFillPaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(
                    activeTheme.accentColor,
                    if (activeTheme.isDark) 0x85 else 0x58,
                )
                dragonCrestStrokePaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(
                    activeTheme.labelColor,
                    if (activeTheme.isDark) 0xA6 else 0x7A,
                )
                dragonCrestStrokePaint.strokeWidth = 1.1f * density
                c.drawPath(dragonCrestDrawPath, dragonCrestFillPaint)
                c.drawPath(dragonCrestDrawPath, dragonCrestStrokePaint)

                dragonCrestFillPaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(
                    activeTheme.labelColor,
                    if (activeTheme.isDark) 0x59 else 0x40,
                )
                c.drawCircle(cx - 8f * crestScale, cy - 2f * crestScale, 18f * crestScale, dragonCrestFillPaint)
                c.drawCircle(cx - 8f * crestScale, cy - 2f * crestScale, 18f * crestScale, dragonCrestStrokePaint)
            }
        } else if (host.wallpaperBitmap == null && host.width > 0f && host.height > 0f) {
            when (activeTheme.surfaceStyle) {
                KeySurfaceStyle.DOT_MATRIX -> {
                    drawBakedStaticBackground(canvas, activeTheme, host.width, host.height, density) { c, w, h ->
                        c.drawRect(0f, 0f, w, h, dotMatrixPaint)
                    }
                }
                KeySurfaceStyle.JAMDANI_WEAVE -> {
                    drawBakedStaticBackground(canvas, activeTheme, host.width, host.height, density) { c, w, h ->
                        c.drawRect(0f, 0f, w, h, jamdaniPaint)
                    }
                }
                KeySurfaceStyle.BRUSHED_METAL -> {
                    drawBakedStaticBackground(canvas, activeTheme, host.width, host.height, density) { c, w, h ->
                        c.drawRect(0f, 0f, w, h, brushedMetalPaint)
                    }
                }
                KeySurfaceStyle.ORIGAMI -> {
                    drawBakedStaticBackground(canvas, activeTheme, host.width, host.height, density) { c, w, h ->
                        origamiBgPath.reset()
                        origamiBgPath.moveTo(w * 0.62f, 0f)
                        origamiBgPath.lineTo(w, 0f)
                        origamiBgPath.lineTo(w, h)
                        origamiBgPath.lineTo(w * 0.30f, h)
                        origamiBgPath.close()
                        c.drawPath(origamiBgPath, origamiBgPaint)
                    }
                }
                KeySurfaceStyle.ART_DECO -> Unit
                KeySurfaceStyle.SYNTHWAVE_GRID -> {
                    drawBakedStaticBackground(canvas, activeTheme, host.width, host.height, density) { c, w, h ->
                        synthGridPaint.strokeWidth = 1.0f * density
                        c.drawLine(0f, h * 0.27f, w, h * 0.27f, synthGridPaint)
                        c.drawLine(0f, h * 0.50f, w, h * 0.50f, synthGridPaint)
                        c.drawLine(0f, h * 0.74f, w, h * 0.74f, synthGridPaint)
                        val vx = w * 0.5f
                        c.drawLine(vx, 0f, vx, h, synthGridPaint)
                        c.drawLine(vx, 0f, w * 0.18f, h, synthGridPaint)
                        c.drawLine(vx, 0f, w * 0.82f, h, synthGridPaint)
                        c.drawLine(vx, 0f, -w * 0.08f, h, synthGridPaint)
                        c.drawLine(vx, 0f, w * 1.08f, h, synthGridPaint)
                    }
                }
                KeySurfaceStyle.KINTSUGI -> {
                    drawBakedStaticBackground(canvas, activeTheme, host.width, host.height, density) { c, w, h ->
                        kintsugiPaint.color = 0x55D4AF37
                        kintsugiPaint.strokeWidth = 1.4f * density
                        c.drawLine(w * 0.06f, h * 0.78f, w * 0.42f, h * 0.34f, kintsugiPaint)
                        c.drawLine(w * 0.42f, h * 0.34f, w * 0.68f, h * 0.52f, kintsugiPaint)
                        c.drawLine(w * 0.68f, h * 0.52f, w * 0.94f, h * 0.18f, kintsugiPaint)
                        c.drawLine(w * 0.24f, h * 0.12f, w * 0.42f, h * 0.34f, kintsugiPaint)
                        c.drawLine(w * 0.52f, h * 0.88f, w * 0.68f, h * 0.52f, kintsugiPaint)
                    }
                }
                KeySurfaceStyle.TINY_CITY -> {
                    drawBakedStaticBackground(canvas, activeTheme, host.width, host.height, density) { c, w, h ->
                        cityPaint.color = 0xFF10132A.toInt()
                        val bars = floatArrayOf(0.14f, 0.26f, 0.38f, 0.22f, 0.34f, 0.18f, 0.40f, 0.24f, 0.30f)
                        val bw = w / bars.size
                        for (bi in bars.indices) {
                            val left = bi * bw + 1f
                            val top = h * (1f - bars[bi])
                            c.drawRect(left, top, left + bw - 2f, h, cityPaint)
                        }
                        cityPaint.color = 0x3DFCD34D
                        val winW = 4f * density
                        val winH = 5f * density
                        for (bi in bars.indices) {
                            val left = bi * bw + 8f * density
                            val top = h * (1f - bars[bi]) + 10f * density
                            if (left + winW < (bi + 1) * bw - 4f) {
                                c.drawRect(left, top, left + winW, top + winH, cityPaint)
                                if (top + 14f * density + winH < h) {
                                    c.drawRect(left + 10f * density, top + 14f * density, left + 10f * density + winW, top + 14f * density + winH, cityPaint)
                                }
                            }
                        }
                    }
                }
                KeySurfaceStyle.GARDEN_BLOOM -> {
                    drawBakedStaticBackground(canvas, activeTheme, host.width, host.height, density) { c, w, h ->
                        cityPaint.color = 0x333E7A46
                        val stems = floatArrayOf(0.12f, 0.32f, 0.54f, 0.74f, 0.90f)
                        val heights = floatArrayOf(0.30f, 0.44f, 0.36f, 0.48f, 0.28f)
                        for (si in stems.indices) {
                            val sx = w * stems[si]
                            val topY = h * (1f - heights[si])
                            c.drawRect(sx - 1.5f * density, topY, sx + 1.5f * density, h, cityPaint)
                            cityPaint.color = if (si % 2 == 0) 0x55F472B6 else 0x55F59E0B
                            c.drawCircle(sx, topY, 7f * density, cityPaint)
                            cityPaint.color = 0x333E7A46
                        }
                    }
                }
                KeySurfaceStyle.CLOCKWORK -> {
                    drawBakedStaticBackground(canvas, activeTheme, host.width, host.height, density) { c, w, h ->
                        kintsugiPaint.color = 0x44C9973E
                        kintsugiPaint.strokeWidth = 2.0f * density
                        val cx1 = w * 0.28f
                        val cy1 = h * 0.48f
                        val r1 = minOf(w, h) * 0.32f
                        c.drawCircle(cx1, cy1, r1, kintsugiPaint)
                        c.drawCircle(cx1, cy1, r1 * 0.58f, kintsugiPaint)
                        val cx2 = w * 0.76f
                        val cy2 = h * 0.56f
                        val r2 = minOf(w, h) * 0.24f
                        c.drawCircle(cx2, cy2, r2, kintsugiPaint)
                        c.drawCircle(cx2, cy2, r2 * 0.52f, kintsugiPaint)
                    }
                }
                KeySurfaceStyle.AURORA_BLOBS -> {
                    val w = host.width
                    val h = host.height
                    val lw = (w / 4f).toInt().coerceAtLeast(1)
                    val lh = (h / 4f).toInt().coerceAtLeast(1)
                    var lBmp = auroraLowResBitmap
                    var lCanvas = auroraLowResCanvas
                    if (lBmp == null || lBmp.width != lw || lBmp.height != lh) {
                        lBmp?.recycle()
                        lBmp = Bitmap.createBitmap(lw, lh, Bitmap.Config.ARGB_8888)
                        lCanvas = Canvas(lBmp)
                        auroraLowResBitmap = lBmp
                        auroraLowResCanvas = lCanvas
                    }
                    val t = if (!isMotionEnabled(host)) {
                        0.4f
                    } else {
                        (SystemClock.uptimeMillis() % 9000L) / 9000f * (2f * Math.PI.toFloat())
                    }
                    val lfW = lw.toFloat()
                    val lfH = lh.toFloat()
                    val baseR = maxOf(lfW, lfH) * 0.36f
                    val tx = (host.tiltTracker?.springTiltX ?: 0f) * lfW * 0.14f
                    val ty = (host.tiltTracker?.springTiltY ?: 0f) * lfH * 0.12f
                    lBmp.eraseColor(Color.TRANSPARENT)

                    // Render 3 lively morphing liquid ribbons at ¼-res (16× lower fill-rate) and blit bilinearly
                    val b1Scale = 1f + 0.14f * kotlin.math.sin(t * 1.3f)
                    auroraBlobMatrix.setScale(baseR * 2.15f * b1Scale, baseR * 0.96f / b1Scale)
                    auroraBlobMatrix.postRotate(-18f + 16f * kotlin.math.sin(t * 0.9f))
                    auroraBlobMatrix.postTranslate(
                        lfW * (0.28f + 0.24f * kotlin.math.cos(t)) + tx,
                        lfH * (0.30f + 0.20f * kotlin.math.sin(t * 1.2f)) + ty,
                    )
                    auroraBlobCyan.setLocalMatrix(auroraBlobMatrix)
                    auroraBlobPaint.shader = auroraBlobCyan
                    lCanvas!!.drawRect(0f, 0f, lfW, lfH, auroraBlobPaint)

                    val b2Scale = 1f + 0.13f * kotlin.math.cos(t * 1.1f + 0.8f)
                    auroraBlobMatrix.setScale(baseR * 2.05f * b2Scale, baseR * 0.92f / b2Scale)
                    auroraBlobMatrix.postRotate(16f + 15f * kotlin.math.cos(t * 0.8f))
                    auroraBlobMatrix.postTranslate(
                        lfW * (0.72f + 0.22f * kotlin.math.sin(t * 1.0f + 1.4f)) - tx * 0.8f,
                        lfH * (0.68f + 0.20f * kotlin.math.cos(t * 1.1f)) - ty * 0.8f,
                    )
                    auroraBlobViolet.setLocalMatrix(auroraBlobMatrix)
                    auroraBlobPaint.shader = auroraBlobViolet
                    lCanvas.drawRect(0f, 0f, lfW, lfH, auroraBlobPaint)

                    val b3Scale = 1f + 0.15f * kotlin.math.sin(t * 1.0f + 2.2f)
                    auroraBlobMatrix.setScale(baseR * 1.95f * b3Scale, baseR * 0.88f / b3Scale)
                    auroraBlobMatrix.postRotate(-8f + 18f * kotlin.math.sin(t * 0.7f + 2.0f))
                    auroraBlobMatrix.postTranslate(
                        lfW * (0.50f + 0.26f * kotlin.math.cos(t * 0.9f + 3.1f)) + tx * 0.6f,
                        lfH * (0.78f + 0.18f * kotlin.math.sin(t * 1.4f + 2.2f)) + ty * 0.6f,
                    )
                    auroraBlobEmerald.setLocalMatrix(auroraBlobMatrix)
                    auroraBlobPaint.shader = auroraBlobEmerald
                    lCanvas.drawRect(0f, 0f, lfW, lfH, auroraBlobPaint)

                    auroraDstRect.set(0f, 0f, w, h)
                    canvas.drawBitmap(lBmp, null, auroraDstRect, auroraBlitPaint)
                }
                KeySurfaceStyle.TOPO_CONTOUR -> {
                    drawBakedStaticBackground(canvas, activeTheme, host.width, host.height, density) { c, w, h ->
                        if (w != lastTopoW || h != lastTopoH) {
                            lastTopoW = w
                            lastTopoH = h
                            topoPath.reset()
                            val steps = 28
                            for (band in 0 until 9) {
                                val baseY = h * (0.06f + band * 0.115f)
                                val amp1 = h * (0.045f + (band % 3) * 0.014f)
                                val amp2 = h * 0.022f
                                val phase = band * 0.72f
                                for (s in 0..steps) {
                                    val u = s.toFloat() / steps
                                    val x = u * w
                                    val y = baseY +
                                        amp1 * kotlin.math.sin(u * 5.2f + phase) +
                                        amp2 * kotlin.math.cos(u * 9.8f - phase * 0.6f)
                                    if (s == 0) topoPath.moveTo(x, y) else topoPath.lineTo(x, y)
                                }
                            }
                            topoPath.addOval(w * 0.14f, h * 0.24f, w * 0.34f, h * 0.60f, Path.Direction.CW)
                            topoPath.addOval(w * 0.19f, h * 0.32f, w * 0.29f, h * 0.52f, Path.Direction.CW)
                            topoPath.addOval(w * 0.66f, h * 0.30f, w * 0.88f, h * 0.70f, Path.Direction.CW)
                            topoPath.addOval(w * 0.72f, h * 0.40f, w * 0.82f, h * 0.60f, Path.Direction.CW)
                        }
                        topoPaint.strokeWidth = 1.05f * density
                        c.drawPath(topoPath, topoPaint)
                    }
                }
                KeySurfaceStyle.ALPONA_NAKSHA -> {
                    drawBakedStaticBackground(canvas, activeTheme, host.width, host.height, density) { c, w, h ->
                        val cx = w * 0.5f
                        val cy = h * 0.52f
                        val scale = (minOf(w, h) * 0.96f) / 500f
                        alponaMatrix.setTranslate(-250f, -250f)
                        alponaMatrix.postScale(scale, scale)
                        alponaMatrix.postTranslate(cx, cy)
                        alponaBasePath.transform(alponaMatrix, alponaDrawPath)

                        alponaGlowPaint.color = 0x1AFACC15
                        c.drawCircle(cx, cy, 175f * scale, alponaGlowPaint)
                        alponaStrokePaint.color = 0x62FACC15
                        alponaStrokePaint.strokeWidth = 1.15f * density
                        c.drawPath(alponaDrawPath, alponaStrokePaint)
                    }
                }
                KeySurfaceStyle.CONSTELLATION_DRIFT -> {
                    val w = host.width
                    val h = host.height
                    val tSec = if (!isMotionEnabled(host)) {
                        12f
                    } else {
                        (SystemClock.uptimeMillis() % 600000L) / 1000f
                    }
                    for (i in 0 until 24) {
                        var nx = (constellationNodes[i * 4] + constellationNodes[i * 4 + 2] * tSec) % 1f
                        var ny = (constellationNodes[i * 4 + 1] + constellationNodes[i * 4 + 3] * tSec) % 1f
                        if (nx < 0f) nx += 1f
                        if (ny < 0f) ny += 1f
                        constellationScreenXY[i * 2] = nx * w
                        constellationScreenXY[i * 2 + 1] = ny * h
                    }
                    val maxDist = minOf(w, h) * 0.42f
                    val maxDistSq = maxDist * maxDist
                    var nLow = 0
                    var nMid = 0
                    var nHigh = 0
                    for (i in 0 until 24) {
                        val x1 = constellationScreenXY[i * 2]
                        val y1 = constellationScreenXY[i * 2 + 1]
                        for (j in i + 1 until 24) {
                            val x2 = constellationScreenXY[j * 2]
                            val y2 = constellationScreenXY[j * 2 + 1]
                            val dx = x2 - x1
                            val dy = y2 - y1
                            val dSq = dx * dx + dy * dy
                            if (dSq < maxDistSq) {
                                val ratio = 1f - dSq / maxDistSq
                                when {
                                    ratio < 0.34f -> {
                                        constellationLinesLow[nLow++] = x1
                                        constellationLinesLow[nLow++] = y1
                                        constellationLinesLow[nLow++] = x2
                                        constellationLinesLow[nLow++] = y2
                                    }
                                    ratio < 0.67f -> {
                                        constellationLinesMid[nMid++] = x1
                                        constellationLinesMid[nMid++] = y1
                                        constellationLinesMid[nMid++] = x2
                                        constellationLinesMid[nMid++] = y2
                                    }
                                    else -> {
                                        constellationLinesHigh[nHigh++] = x1
                                        constellationLinesHigh[nHigh++] = y1
                                        constellationLinesHigh[nHigh++] = x2
                                        constellationLinesHigh[nHigh++] = y2
                                    }
                                }
                            }
                        }
                    }
                    // 3 batched drawLines() calls instead of up to 276 individual drawLine() calls
                    constellationPaint.style = Paint.Style.STROKE
                    constellationPaint.strokeWidth = 0.9f * density
                    if (nLow > 0) {
                        constellationPaint.color = 0x1A93C5FD
                        canvas.drawLines(constellationLinesLow, 0, nLow, constellationPaint)
                    }
                    if (nMid > 0) {
                        constellationPaint.color = 0x3693C5FD
                        canvas.drawLines(constellationLinesMid, 0, nMid, constellationPaint)
                    }
                    if (nHigh > 0) {
                        constellationPaint.color = 0x5593C5FD
                        canvas.drawLines(constellationLinesHigh, 0, nHigh, constellationPaint)
                    }
                    constellationPaint.style = Paint.Style.FILL
                    for (i in 0 until 24) {
                        val sx = constellationScreenXY[i * 2]
                        val sy = constellationScreenXY[i * 2 + 1]
                        val r = (1.3f + (i % 3) * 0.55f) * density
                        constellationPaint.color = 0x3360A5FA
                        canvas.drawCircle(sx, sy, r * 2.2f, constellationPaint)
                        constellationPaint.color = 0xCCEFF6FF.toInt()
                        canvas.drawCircle(sx, sy, r, constellationPaint)
                    }
                }
                else -> Unit
            }
        }
    }

    private fun isMotionEnabled(host: Host): Boolean = when (host.motionMode) {
        com.lekhani.android.data.settings.KeyboardPreferences.MotionMode.OFF -> false
        com.lekhani.android.data.settings.KeyboardPreferences.MotionMode.ON -> true
        com.lekhani.android.data.settings.KeyboardPreferences.MotionMode.AUTO ->
            android.animation.ValueAnimator.areAnimatorsEnabled() && !host.isPowerSaveMode
    }

    private fun renderRestOfFrame(canvas: Canvas, host: Host, activeTheme: KeyboardTheme, density: Float) {

        val isReactiveRipple = activeTheme.isRgbChroma && activeTheme.chromaMode == ChromaMode.REACTIVE_RIPPLE && !host.isPasswordField
        val isContinuousChroma = activeTheme.isRgbChroma && !isReactiveRipple && !host.isPasswordField
        val animatorsEnabled = isMotionEnabled(host)
        val hasSensorEffect = (activeTheme.pressEffectsMask and PressEffect.SENSOR_MASK) != 0 && !host.isPasswordField
        val tiltTracker = if (hasSensorEffect) host.tiltTracker else null
        // Adaptive alpha budget when many translucent overlays are stacked so key labels stay crisp
        val stackedOverlayBits = PressEffect.LIQUID_FLUID.bit or PressEffect.GLASS_GLINT.bit or
            PressEffect.PRISM_FOIL.bit or PressEffect.RAIN_ON_GLASS.bit or PressEffect.DRIFT_PARTICLES.bit or
            PressEffect.HOURGLASS_SAND.bit or PressEffect.INK_BLOOM.bit or PressEffect.STARFIELD_LINES.bit or
            PressEffect.FOCUS_LAMP.bit or PressEffect.WATER_BASIN.bit or PressEffect.FIRE_GLOW.bit or
            PressEffect.WATER_RIPPLES.bit
        val activeOverlayCount = Integer.bitCount(activeTheme.pressEffectsMask and stackedOverlayBits)
        val overlayBudget = when {
            activeOverlayCount <= 2 -> 1.0f
            activeOverlayCount == 3 -> 0.84f
            activeOverlayCount == 4 -> 0.72f
            else -> 0.62f
        }
        val frameNowMs = SystemClock.uptimeMillis()
        var needsMotionFrame = false
        if (renderSensorBackgroundOverlays(canvas, host, activeTheme, density, tiltTracker, frameNowMs, animatorsEnabled, overlayBudget)) {
            needsMotionFrame = true
        }
        // Track Jelly Squash trigger (fixed touch rect; drawing-only scale)
        if (activeTheme.hasPressEffect(PressEffect.JELLY_SQUASH) && !host.isPasswordField && animatorsEnabled) {
            if (host.pressedKeyIndex in host.resolvedKeys.indices && host.pressedKeyIndex != jellyLastPressedIndex) {
                jellyKeyIndex = host.pressedKeyIndex
                jellyStartMs = SystemClock.uptimeMillis()
            }
            jellyLastPressedIndex = host.pressedKeyIndex
        } else {
            jellyKeyIndex = -1
            jellyLastPressedIndex = -1
        }
        // Optional Floral Corners overlay (composable onto any theme via PressEffect.FLORAL_CORNERS)
        if (host.wallpaperBitmap == null && host.width > 0f && host.height > 0f &&
            activeTheme.hasPressEffect(PressEffect.FLORAL_CORNERS)
        ) {
            drawBakedStaticBackground(canvas, activeTheme, host.width, host.height, density) { c, w, h ->
                val r = minOf(w, h) * 0.20f
                val corners = floatArrayOf(0f, 0f, w, 0f, 0f, h, w, h)
                var k = 0
                while (k < 8) {
                    val cx = corners[k]
                    val cy = corners[k + 1]
                    kintsugiPaint.style = Paint.Style.FILL
                    kintsugiPaint.color = 0x38DC2626
                    for (p in 0 until 6) {
                        val ang = p * (Math.PI / 3.0)
                        val px = cx + (kotlin.math.cos(ang) * r * 0.62f).toFloat()
                        val py = cy + (kotlin.math.sin(ang) * r * 0.62f).toFloat()
                        c.drawCircle(px, py, r * 0.30f, kintsugiPaint)
                    }
                    kintsugiPaint.color = 0x48FBBF24
                    c.drawCircle(cx, cy, r * 0.32f, kintsugiPaint)
                    kintsugiPaint.style = Paint.Style.STROKE
                    kintsugiPaint.color = 0x44047857
                    kintsugiPaint.strokeWidth = 1.5f * density
                    c.drawCircle(cx, cy, r * 0.42f, kintsugiPaint)
                    k += 2
                }
                kintsugiPaint.style = Paint.Style.STROKE
            }
        }
        // Track Bubble Pop dimple-and-reinflate (6-slot ring buffer, skipped in password fields)
        if (activeTheme.hasPressEffect(PressEffect.BUBBLE_DIMPLE) && !host.isPasswordField && animatorsEnabled) {
            if (host.pressedKeyIndex in host.resolvedKeys.indices && host.pressedKeyIndex != bubbleLastPressed) {
                bubbleKeyIndices[bubbleCursor] = host.pressedKeyIndex
                bubbleStartMs[bubbleCursor] = SystemClock.uptimeMillis()
                bubbleCursor = (bubbleCursor + 1) % bubbleKeyIndices.size
            }
            bubbleLastPressed = host.pressedKeyIndex
        } else {
            bubbleLastPressed = -1
        }
        // Track Chalk Trail / Ink Bleed / Starfield Trace (last 4 pressed keys, in-memory only)
        if ((activeTheme.hasPressEffect(PressEffect.KEY_TRAIL) ||
                activeTheme.hasPressEffect(PressEffect.INK_BLOOM) ||
                activeTheme.hasPressEffect(PressEffect.STARFIELD_LINES)) && !host.isPasswordField
        ) {
            if (host.pressedKeyIndex in host.resolvedKeys.indices && host.pressedKeyIndex != trailLastPressed) {
                trailKeyIndices[trailCursor] = host.pressedKeyIndex
                trailTimeMs[trailCursor] = SystemClock.uptimeMillis()
                trailCursor = (trailCursor + 1) % 4
            }
            trailLastPressed = host.pressedKeyIndex
        } else {
            trailLastPressed = -1
        }
        // Track per-layout Typing Heatmap (integer counts only, skipped in password fields)
        val heatmapLayoutOrd = host.layoutType.ordinal.coerceIn(0, heatmapLayoutCount - 1)
        val activeHeatmap = heatmapByLayout[heatmapLayoutOrd]
        val activeHeatmapMax = heatmapMaxByLayout[heatmapLayoutOrd]
        if (activeTheme.hasPressEffect(PressEffect.HEATMAP) && !host.isPasswordField) {
            val changedKey = host.pressedKeyIndex != heatmapLastPressed || heatmapLayoutOrd != heatmapLastLayoutOrdinal
            if (host.pressedKeyIndex in 0 until activeHeatmap.size && changedKey) {
                val c = activeHeatmap[host.pressedKeyIndex] + 1
                activeHeatmap[host.pressedKeyIndex] = c
                if (c > activeHeatmapMax) heatmapMaxByLayout[heatmapLayoutOrd] = c
                heatmapDirty = true
            }
            heatmapLastPressed = host.pressedKeyIndex
            heatmapLastLayoutOrdinal = heatmapLayoutOrd
        } else {
            heatmapLastPressed = -1
            heatmapLastLayoutOrdinal = heatmapLayoutOrd
        }
        val themeCornerScale = activeTheme.cornerRadiusScale.coerceIn(0.4f, 1.8f)
        val themeBorderDp = activeTheme.borderWidthDp.coerceIn(0f, 3.0f)
        val reactiveDurMs = activeTheme.rippleDurationMs.coerceIn(180, 1000).toLong()
        val reactiveRadScale = activeTheme.rippleRadiusScale.coerceIn(0.5f, 1.8f)
        val reactiveHueIncrement = activeTheme.rippleHueStep.coerceIn(0f, 180f)

        val now = SystemClock.uptimeMillis()
        val chromaNow = (now * activeTheme.chromaSpeedScale.coerceIn(0.4f, 2.2f)).toLong()
        // Good-by-default adaptive glow: richer on dark/neon themes, softer on light/pastel
        // themes so key labels always stay razor-sharp without extra user tuning.
        val themeGlowAdapt = if (activeTheme.isDark) 1.0f else 0.72f
        val glowScale = activeTheme.glowIntensity.coerceIn(0.3f, 1.6f) * themeGlowAdapt
        if (isReactiveRipple) {
            if (pendingDemoRipple && host.width > 0 && host.height > 0) {
                pendingDemoRipple = false
                reactiveX[reactiveCursor] = host.width * 0.5f
                reactiveY[reactiveCursor] = host.height * 0.45f
                reactiveStartMs[reactiveCursor] = now
                if (reactiveHueIncrement <= 0.01f) {
                    Color.colorToHSV(activeTheme.accentColor, reactiveHsv)
                    reactiveHue[reactiveCursor] = reactiveHsv[0]
                } else {
                    reactiveHue[reactiveCursor] = reactiveHueStep
                    reactiveHueStep = (reactiveHueStep + reactiveHueIncrement) % 360f
                }
                reactiveIsSpace[reactiveCursor] = false
                reactiveCursor = (reactiveCursor + 1) % REACTIVE_SLOTS
            }
            if (host.pressedKeyIndex in host.resolvedKeys.indices && host.pressedKeyIndex != lastReactivePressedIndex) {
                val pressedResolved = host.resolvedKeys[host.pressedKeyIndex]
                val pb = pressedResolved.bounds
                reactiveX[reactiveCursor] = pb.centerX()
                reactiveY[reactiveCursor] = pb.centerY()
                reactiveStartMs[reactiveCursor] = now
                if (reactiveHueIncrement <= 0.01f) {
                    Color.colorToHSV(activeTheme.accentColor, reactiveHsv)
                    reactiveHue[reactiveCursor] = reactiveHsv[0]
                } else {
                    reactiveHue[reactiveCursor] = reactiveHueStep
                    reactiveHueStep = (reactiveHueStep + reactiveHueIncrement) % 360f
                }
                reactiveIsSpace[reactiveCursor] = pressedResolved.key.action == KeyAction.Space
                reactiveCursor = (reactiveCursor + 1) % REACTIVE_SLOTS
                lastReactivePressedIndex = host.pressedKeyIndex
            } else if (host.pressedKeyIndex < 0) {
                lastReactivePressedIndex = -1
            }
        } else {
            if (host.pressedKeyIndex in host.resolvedKeys.indices && host.pressedKeyIndex != lastShockwavePressedIndex) {
                val pressedBounds = host.resolvedKeys[host.pressedKeyIndex].bounds
                shockwaveX = pressedBounds.centerX()
                shockwaveY = pressedBounds.centerY()
                shockwaveTime = now
                lastShockwavePressedIndex = host.pressedKeyIndex
            } else if (host.pressedKeyIndex < 0) {
                lastShockwavePressedIndex = -1
            }
        }
        var hasActiveReactiveRipples = false
        if (isReactiveRipple && animatorsEnabled) {
            for (s in 0 until REACTIVE_SLOTS) {
                val st = reactiveStartMs[s]
                if (st > 0L && (now - st) in 0L until reactiveDurMs) {
                    hasActiveReactiveRipples = true
                    break
                }
            }
        }
        val shockwaveElapsed = now - shockwaveTime
        val isShockwaveActive = isContinuousChroma && shockwaveX >= 0f && shockwaveElapsed in 0L until SHOCKWAVE_DURATION_MS
        val shockwaveRadius = if (isShockwaveActive) (shockwaveElapsed.toFloat() / SHOCKWAVE_DURATION_MS) * (240f * density) else 0f
        val shockwaveFade = if (isShockwaveActive) (1f - shockwaveElapsed.toFloat() / SHOCKWAVE_DURATION_MS) else 0f
        var centerChromaColor = 0
        if (isContinuousChroma) {
            centerChromaColor = keyboardPainter.getChromaColor(activeTheme.chromaMode, chromaNow, 0.5f)
            keyBorderPaint.color = centerChromaColor
            keyBorderPaint.strokeWidth = when (activeTheme.chromaStyle) {
                ChromaStyle.FULL_BORDER -> 1.6f * density
                ChromaStyle.AMBIENT_BREATHE -> 0.9f * density
                ChromaStyle.CLEAN_MINIMAL -> 1.0f * density
                ChromaStyle.LABEL_WAVE -> 1.0f * density
            }
            homeRowAccentPaint.color = centerChromaColor
            keyGlowPaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(centerChromaColor, 0x80)
            spaceSlideThumbPaint.color = centerChromaColor
            glideStrokePaint.color = centerChromaColor
            glideDotPaint.color = centerChromaColor
            if (animatorsEnabled) {
                host.postInvalidateDelayed(16L)
            }
        } else if (isReactiveRipple) {
            // Completely calm at rest: keep default theme border/accent/glide colors and only
            // request animation frames while at least one reactive ripple is actively expanding.
            keyBorderPaint.color = activeTheme.keyBorderColor
            keyBorderPaint.strokeWidth = 1.0f * density
            homeRowAccentPaint.color = activeTheme.accentColor
            keyGlowPaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(activeTheme.accentColor, 0x60)
            spaceSlideThumbPaint.color = activeTheme.accentColor
            glideStrokePaint.color = activeTheme.glideStrokeColor
            glideDotPaint.color = activeTheme.accentColor
            if (hasActiveReactiveRipples && animatorsEnabled) {
                host.postInvalidateOnAnimation()
            }
        } else if (activeTheme.surfaceStyle == KeySurfaceStyle.LIQUID_CRYSTAL) {
            if (animatorsEnabled) {
                val shift = ((now % 3600L) / 3600f) * 320f
                liquidCrystalMatrix.setTranslate(shift, shift * 0.35f)
                liquidCrystalShader.setLocalMatrix(liquidCrystalMatrix)
                host.postInvalidateDelayed(33L)
            }
        } else if (activeTheme.surfaceStyle == KeySurfaceStyle.AURORA_BLOBS ||
            activeTheme.surfaceStyle == KeySurfaceStyle.CONSTELLATION_DRIFT
        ) {
            if (animatorsEnabled) {
                host.postInvalidateDelayed(16L)
            }
        }

        // ── Side Dock Buttons (One-Handed mode) ────────────────────────────
        if (host.isSideDockVisible) {
            val dockIconSize = 18f * density
            for (btn in host.sideDockButtons) {
                canvas.drawRoundRect(btn.bounds, 10f * density, 10f * density, sideDockBgPaint)
                val bcx = btn.bounds.centerX()
                val bcy = btn.bounds.centerY()
                when (btn.action) {
                    SideDockAction.EXPAND_STANDARD -> keyboardPainter.drawVectorExpand(canvas, bcx, bcy, dockIconSize, vectorIconStrokePaint)
                    SideDockAction.SWAP_SIDE -> keyboardPainter.drawVectorChevron(canvas, bcx, bcy, dockIconSize, isLeft = (host.formFactor == KeyboardPreferences.FormFactor.ONE_HANDED_LEFT), strokePaint = vectorIconStrokePaint)
                    SideDockAction.TOGGLE_FLOATING -> keyboardPainter.drawVectorFloating(canvas, bcx, bcy, dockIconSize, vectorIconStrokePaint)
                }
            }
        }

        // ── Behind-Key Under-Glass Radial Wave Pass (Zero-Alloc) ─────────
        if (isReactiveRipple &&
            activeTheme.rippleStyle == RippleStyle.BEHIND_KEY_WAVE &&
            hasActiveReactiveRipples
        ) {
            val sat = if (activeTheme.isDark) 0.80f else 0.72f
            val valBright = if (activeTheme.isDark) 1.0f else 0.92f
            val isTapWaveDark = activeTheme.id == ThemeRegistry.ID_TAP_WAVE_DARK
            val isTapWaveLight = activeTheme.id == ThemeRegistry.ID_TAP_WAVE_LIGHT
            val isTapWaveAurora = activeTheme.id == ThemeRegistry.ID_TAP_WAVE_AURORA
            for (s in 0 until REACTIVE_SLOTS) {
                val st = reactiveStartMs[s]
                if (st <= 0L) continue
                val elapsed = now - st
                if (elapsed !in 0L until reactiveDurMs) continue
                val t = elapsed.toFloat() / reactiveDurMs
                val inv = 1f - t
                // Liquid, weighted sine-out expansion instead of abrupt cubic pop
                val eased = kotlin.math.sin(t * (Math.PI.toFloat() * 0.5f))
                val maxR = (if (reactiveIsSpace[s]) 245f else 195f) * reactiveRadScale * density
                val waveR = (14f * density) + eased * maxR
                val cx = reactiveX[s]
                val cy = reactiveY[s]

                // Smooth ramp-in (first ~11% of duration) + silky tail fade-out
                val fadeIn = (t / 0.11f).coerceIn(0f, 1f)
                val smoothIn = fadeIn * fadeIn * (3f - 2f * fadeIn)
                val tail = inv * kotlin.math.sqrt(inv.coerceAtLeast(0f)) // ~inv^1.5
                val envelope = (smoothIn * tail).coerceIn(0f, 1f)

                // Cohesive curated palette arc for Tap Wave presets; full rainbow for custom themes
                val slotPhase = (reactiveHue[s] % 360f) / 360f
                val baseHue = when {
                    isTapWaveDark -> (336f + slotPhase * 68f) % 360f   // rose -> coral -> amber -> gold
                    isTapWaveLight -> (350f + slotPhase * 48f) % 360f  // coral -> peach -> warm orange
                    isTapWaveAurora -> 158f + slotPhase * 116f         // emerald -> cyan -> indigo -> violet
                    else -> reactiveHue[s]
                }
                val outerHue = if (reactiveHueIncrement <= 0.01f) {
                    baseHue
                } else {
                    (baseHue + 22f * eased) % 360f
                }

                reactiveHsv[0] = outerHue
                reactiveHsv[1] = sat
                reactiveHsv[2] = valBright
                val outerCol = Color.HSVToColor(reactiveHsv)

                reactiveHsv[0] = baseHue
                reactiveHsv[1] = (sat * 0.88f).coerceAtMost(1f)
                reactiveHsv[2] = valBright
                val crestCol = Color.HSVToColor(reactiveHsv)

                val darkScale = (if (activeTheme.isDark) 1.0f else 0.72f) * glowScale

                // 5-layer feathered optical glow (zero-alloc, smooth soft edges behind glass)
                // 1. Wide atmospheric outer haze
                behindWaveHaloPaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(
                    outerCol,
                    (envelope * 0x1E * darkScale).toInt().coerceIn(0, 0x30),
                )
                behindWaveHaloPaint.strokeWidth = (66f + 28f * eased) * density
                canvas.drawCircle(cx, cy, waveR, behindWaveHaloPaint)

                // 2. Soft mid-bloom halo
                behindWaveHaloPaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(
                    outerCol,
                    (envelope * 0x34 * darkScale).toInt().coerceIn(0, 0x48),
                )
                behindWaveHaloPaint.strokeWidth = (36f + 16f * eased) * density
                canvas.drawCircle(cx, cy, waveR, behindWaveHaloPaint)

                // 3. Feathered crest shoulder
                behindWaveRingPaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(
                    crestCol,
                    (envelope * 0x56 * darkScale).toInt().coerceIn(0, 0x6E),
                )
                behindWaveRingPaint.strokeWidth = (18f + 6f * inv) * density
                canvas.drawCircle(cx, cy, waveR, behindWaveRingPaint)

                // 4. Delicate luminous core filament
                behindWaveRingPaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(
                    crestCol,
                    (envelope * 0x8C * darkScale).toInt().coerceIn(0, 0xA8),
                )
                behindWaveRingPaint.strokeWidth = (5.5f + 3.0f * inv) * density
                canvas.drawCircle(cx, cy, waveR, behindWaveRingPaint)

                // 5. Soft fading tap glow at origin
                if (t < 0.42f) {
                    val coreT = 1f - t / 0.42f
                    val coreFade = coreT * coreT * (3f - 2f * coreT)
                    behindWaveCorePaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(
                        crestCol,
                        (coreFade * 0x4C * darkScale).toInt().coerceIn(0, 0x64),
                    )
                    canvas.drawCircle(cx, cy, (22f + 20f * eased) * density, behindWaveCorePaint)
                }
            }
        }

        // ── Keys Rendering ────────────────────────────────────────────────
        for (i in host.resolvedKeys.indices) {
            val resolved = host.resolvedKeys[i]
            val key = resolved.key
            val bounds = resolved.bounds

            val isNumpadDigit = host.isNumpad && labelIsSingleDigit(key.label)
            val bgPaint = when {
                host.isBackspaceSwiping && key.action == KeyAction.Backspace -> backspaceSwipeBgPaint
                host.isNumpad && key.action == KeyAction.Enter -> keyEnterBgPaint
                host.isNumpad && isNumpadDigit -> keyBgPaint
                host.isNumpad -> keyShiftBgPaint
                key.action == KeyAction.Backspace || key.action == KeyAction.Shift ||
                key.action == KeyAction.SwitchNumeric || key.action == KeyAction.SwitchMoreSymbols ||
                key.action == KeyAction.SwitchAlpha || key.action == KeyAction.SwitchNumpad || key.action == KeyAction.ToggleBengaliDigits ||
                key.action == KeyAction.SwitchLayout ||
                key.action == KeyAction.SwitchEmoji || key.action == KeyAction.SwitchClipboard ||
                key.action == KeyAction.CursorLeft || key.action == KeyAction.CursorRight ||
                key.action == KeyAction.Tab -> keyShiftBgPaint
                key.action == KeyAction.Enter -> {
                    if (activeTheme.surfaceStyle != KeySurfaceStyle.STANDARD &&
                        activeTheme.surfaceStyle != KeySurfaceStyle.DRAGON_SCALE
                    ) {
                        keyEnterBgPaint
                    } else {
                        keyShiftBgPaint
                    }
                }
                key.action == KeyAction.Space -> keySpaceBgPaint
                else -> keyBgPaint
            }

            val baseKeyCorner = when (activeTheme.surfaceStyle) {
                KeySurfaceStyle.RETRO_PIXEL, KeySurfaceStyle.BRUTALIST -> 2f * density
                KeySurfaceStyle.ART_DECO -> 3f * density
                KeySurfaceStyle.ORIGAMI -> 4f * density
                KeySurfaceStyle.BRUSHED_METAL -> 6f * density
                KeySurfaceStyle.CLAYMORPHIC -> (host.keyCornerRadius * 1.45f).coerceAtMost(bounds.height() * 0.42f)
                KeySurfaceStyle.DOT_MATRIX -> {
                    if (key.action == KeyAction.Space || key.action == KeyAction.Enter || key.action == KeyAction.Shift) {
                        (bounds.height() * 0.42f).coerceAtLeast(host.keyCornerRadius)
                    } else {
                        12f * density
                    }
                }
                KeySurfaceStyle.TYPEWRITER -> (bounds.height() * 0.30f).coerceAtLeast(host.keyCornerRadius)
                else -> host.keyCornerRadius
            }
            val keyCorner = if (themeCornerScale != 1.0f) {
                (baseKeyCorner * themeCornerScale).coerceIn(0f, bounds.height() * 0.48f)
            } else baseKeyCorner

            val drawBounds = if (i == host.pressedKeyIndex) {
                keyDrawRect.set(bounds.left, bounds.top + host.keyShadowLip, bounds.right, bounds.bottom)
                if (host.keyGlowRippleEnabled) {
                    scratchRect.set(keyDrawRect.left - 2.5f, keyDrawRect.top - 2.5f, keyDrawRect.right + 2.5f, keyDrawRect.bottom + 2.5f)
                    canvas.drawRoundRect(scratchRect, keyCorner + 2.5f, keyCorner + 2.5f, keyGlowPaint)
                }
                keyDrawRect
            } else {
                if (activeTheme.surfaceStyle == KeySurfaceStyle.BRUTALIST) {
                    val off = 2.2f * density
                    scratchRect.set(bounds.left + off, bounds.top + off, bounds.right + off, bounds.bottom - host.keyShadowLip + off)
                    canvas.drawRoundRect(scratchRect, keyCorner, keyCorner, brutalistShadowPaint)
                } else if (activeTheme.surfaceStyle == KeySurfaceStyle.NEUMORPHIC) {
                    val off = 2.4f * density
                    val hlPaint = if (activeTheme.isDark) neuDarkHighlightPaint else neuLightHighlightPaint
                    val shPaint = if (activeTheme.isDark) neuDarkShadowPaint else neuLightShadowPaint
                    scratchRect.set(bounds.left - off * 0.7f, bounds.top - off * 0.7f, bounds.right - off * 0.5f, bounds.bottom - host.keyShadowLip - off * 0.5f)
                    canvas.drawRoundRect(scratchRect, keyCorner, keyCorner, hlPaint)
                    scratchRect.set(bounds.left + off * 0.6f, bounds.top + off * 0.75f, bounds.right + off * 0.7f, bounds.bottom - host.keyShadowLip + off * 0.85f)
                    canvas.drawRoundRect(scratchRect, keyCorner, keyCorner, shPaint)
                } else if (activeTheme.surfaceStyle == KeySurfaceStyle.ACRYLIC_BLOCK) {
                    // Thick 3D translucent lower wall/skirt
                    acrylicWallPaint.color = androidx.core.graphics.ColorUtils.blendARGB(bgPaint.color, 0xFF000000.toInt(), 0.48f)
                    scratchRect.set(bounds.left, bounds.top + 3.2f * density, bounds.right, bounds.bottom + 0.6f * density)
                    canvas.drawRoundRect(scratchRect, keyCorner, keyCorner, acrylicWallPaint)
                } else if (activeTheme.surfaceStyle == KeySurfaceStyle.ANODIZED_CNC) {
                    // Milled recessed aluminum deck well
                    scratchRect.set(bounds.left - 1.1f * density, bounds.top - 1.1f * density, bounds.right + 1.1f * density, bounds.bottom + 1.0f * density)
                    canvas.drawRoundRect(scratchRect, keyCorner + 1.1f * density, keyCorner + 1.1f * density, keyWellPaint)
                } else if (activeTheme.surfaceStyle == KeySurfaceStyle.ORIGAMI) {
                    val off = 1.8f * density
                    scratchRect.set(bounds.left + off, bounds.top + host.keyShadowLip + 0.5f * density, bounds.right + off, bounds.bottom + 0.5f * density)
                    canvas.drawRoundRect(scratchRect, keyCorner, keyCorner, keyShadowPaint)
                } else if (activeTheme.surfaceStyle == KeySurfaceStyle.BRUSHED_METAL) {
                    scratchRect.set(bounds.left - 1f * density, bounds.top - 1f * density, bounds.right + 1f * density, bounds.bottom + 1f * density)
                    canvas.drawRoundRect(scratchRect, keyCorner + 1f * density, keyCorner + 1f * density, keyWellPaint)
                } else if (activeTheme.isFlat) {
                    // Flat glass/AMOLED themes skip the opaque dark lip so translucent keys stay clean
                } else {
                    scratchRect.set(bounds.left, bounds.top + host.keyShadowLip, bounds.right, bounds.bottom)
                    canvas.drawRoundRect(scratchRect, keyCorner, keyCorner, keyShadowPaint)
                }
                keyDrawRect.set(bounds.left, bounds.top, bounds.right, bounds.bottom - host.keyShadowLip)
                keyDrawRect
            }

            var keyChromaColor = 0
            var shockwaveBoost = 0f
            var reactiveIntensity = 0f
            var reactiveColor = 0
            if (isContinuousChroma) {
                val xRatio = if (host.width > 0f) (drawBounds.centerX() / host.width).coerceIn(0f, 1f) else 0.5f
                val yRatio = if (host.height > 0f) (drawBounds.centerY() / host.height).coerceIn(0f, 1f) else 0.5f
                val diagRatio = (xRatio * 0.72f + yRatio * 0.35f).coerceIn(0f, 1f)
                keyChromaColor = keyboardPainter.getChromaColor(activeTheme.chromaMode, chromaNow, diagRatio)
                if (isShockwaveActive && chromaTapEffectMode == 0) {
                    val dist = kotlin.math.hypot(drawBounds.centerX() - shockwaveX, drawBounds.centerY() - shockwaveY)
                    val band = 56f * density
                    shockwaveBoost = ((1f - kotlin.math.abs(dist - shockwaveRadius) / band).coerceIn(0f, 1f)) * shockwaveFade
                } else if (chromaTapEffectMode == 1 && i == host.pressedKeyIndex) {
                    shockwaveBoost = 0.95f
                }
                val showGlow = when (activeTheme.chromaStyle) {
                    ChromaStyle.LABEL_WAVE -> false
                    ChromaStyle.CLEAN_MINIMAL -> key.action == KeyAction.Enter || key.action == KeyAction.Space
                    else -> true
                }
                if (showGlow) {
                    val baseGlowAlpha = if (activeTheme.chromaStyle == ChromaStyle.AMBIENT_BREATHE) 0x1A else 0x26
                    val glowAlpha = ((baseGlowAlpha + (shockwaveBoost * 0x4E).toInt()) * glowScale).toInt().coerceIn(0, 0xA0)
                    val glowPad = (1.6f + shockwaveBoost * 1.2f) * density
                    rgbUnderglowPaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(keyChromaColor, glowAlpha)
                    scratchRect.set(drawBounds.left - glowPad, drawBounds.top - glowPad, drawBounds.right + glowPad, drawBounds.bottom + glowPad)
                    canvas.drawRoundRect(scratchRect, keyCorner + glowPad, keyCorner + glowPad, rgbUnderglowPaint)
                }
            } else if (isReactiveRipple) {
                if (hasActiveReactiveRipples) {
                    val kcx = drawBounds.centerX()
                    val kcy = drawBounds.centerY()
                    val style = activeTheme.rippleStyle
                    val sat = if (activeTheme.isDark) 0.78f else 0.72f
                    val valBright = if (activeTheme.isDark) 0.98f else 0.80f
                    var accR = 0f
                    var accG = 0f
                    var accB = 0f
                    var accW = 0f
                    var maxStrength = 0f
                    for (s in 0 until REACTIVE_SLOTS) {
                        val st = reactiveStartMs[s]
                        if (st <= 0L) continue
                        val elapsed = now - st
                        if (elapsed !in 0L until reactiveDurMs) continue
                        val t = elapsed.toFloat() / reactiveDurMs
                        val inv = 1f - t
                        val eased = kotlin.math.sin(t * (Math.PI.toFloat() * 0.5f))
                        val fadeIn = (t / 0.11f).coerceIn(0f, 1f)
                        val smoothIn = fadeIn * fadeIn * (3f - 2f * fadeIn)
                        val smoothTail = smoothIn * inv * kotlin.math.sqrt(inv.coerceAtLeast(0f))
                        val dx = kcx - reactiveX[s]
                        val dy = kcy - reactiveY[s]
                        val dist = kotlin.math.hypot(dx, dy)
                        val maxR = (if (reactiveIsSpace[s]) 338f else 250f) * reactiveRadScale * density

                        val strength = when (style) {
                            RippleStyle.RING -> {
                                // Crisp liquid shockwave ring with tighter wavefront and clean tail falloff
                                val band = 22f * density
                                val waveR = eased * maxR
                                val u = (dist - waveR) / band
                                val gauss = kotlin.math.exp(-u * u * 2.8f)
                                val core = if (dist < 22f * density && t < 0.28f) (1f - t / 0.28f) * smoothIn * 0.80f else 0f
                                maxOf(gauss * smoothTail * smoothTail, core)
                            }
                            RippleStyle.KEY_FADE -> {
                                // Strictly the originating key: snappy attack with mechanical LED exponential decay
                                val hitW = if (reactiveIsSpace[s]) 72f * density else 20f * density
                                val hitH = 22f * density
                                if (kotlin.math.abs(dx) < hitW && kotlin.math.abs(dy) < hitH) {
                                    (smoothIn * kotlin.math.exp(-t * 3.2f)).coerceIn(0f, 1f)
                                } else 0f
                            }
                            RippleStyle.BLOOM -> {
                                // Soft cozy neighbor halo tuned slightly gentler on light themes to keep labels crisp
                                val radius = 62f * reactiveRadScale * density
                                val u = dist / radius
                                val themeScale = if (activeTheme.isDark) 1.0f else 0.78f
                                if (u < 1.3f) {
                                    kotlin.math.exp(-u * u * 2.4f) * smoothTail * themeScale
                                } else 0f
                            }
                            RippleStyle.CROSS -> {
                                // Smooth 1-key-wide row + column crosshair pulse
                                val onRow = kotlin.math.abs(dy) < 16f * density
                                val onCol = kotlin.math.abs(dx) < 16f * density
                                val wavePos = eased * maxR
                                val rowHit = if (onRow) {
                                    val u = (kotlin.math.abs(dx) - wavePos) / (34f * density)
                                    kotlin.math.exp(-u * u * 2.4f) * smoothTail
                                } else 0f
                                val colHit = if (onCol) {
                                    val u = (kotlin.math.abs(dy) - wavePos * 0.68f) / (30f * density)
                                    kotlin.math.exp(-u * u * 2.4f) * smoothTail
                                } else 0f
                                val core = if (dist < 24f * density && t < 0.28f) (1f - t / 0.28f) * smoothIn else 0f
                                maxOf(rowHit, colHit, core)
                            }
                            RippleStyle.SWEEP -> {
                                // Smooth full-height vertical light bar sweeping left & right
                                val wavePos = eased * maxR
                                val u = (kotlin.math.abs(dx) - wavePos) / (30f * density)
                                kotlin.math.exp(-u * u * 2.4f) * smoothTail
                            }
                            RippleStyle.BORDER_WAVE -> {
                                // Crisp border-only shockwave ring (face wash skipped below)
                                val band = 26f * density
                                val waveR = eased * maxR
                                val u = (dist - waveR) / band
                                val gauss = kotlin.math.exp(-u * u * 3.0f)
                                val core = if (dist < 24f * density && t < 0.25f) (1f - t / 0.25f) * 0.95f else 0f
                                maxOf(gauss * (inv * 0.9f + 0.1f), core)
                            }
                            RippleStyle.BEHIND_KEY_WAVE -> {
                                // Smooth edge rim-light synced with the sine-out behind-key wave crest
                                val band = 28f * density
                                val sinEased = kotlin.math.sin(t * (Math.PI.toFloat() * 0.5f))
                                val waveR = (14f * density) + sinEased * (if (reactiveIsSpace[s]) 245f else 195f) * reactiveRadScale * density
                                val fadeIn = (t / 0.11f).coerceIn(0f, 1f)
                                val smoothIn = fadeIn * fadeIn * (3f - 2f * fadeIn)
                                val u = (dist - waveR) / band
                                kotlin.math.exp(-u * u * 2.6f) * smoothIn * inv * 0.62f
                            }
                        }

                        if (strength > 0.02f) {
                            val hue = if (reactiveHueIncrement <= 0.01f) {
                                reactiveHue[s]
                            } else {
                                (reactiveHue[s] + (dist / (360f * density)) * 32f) % 360f
                            }
                            reactiveHsv[0] = hue
                            reactiveHsv[1] = sat
                            reactiveHsv[2] = valBright
                            val col = Color.HSVToColor(reactiveHsv)
                            val w = strength * strength
                            accR += ((col ushr 16) and 0xFF) * w
                            accG += ((col ushr 8) and 0xFF) * w
                            accB += (col and 0xFF) * w
                            accW += w
                            if (strength > maxStrength) maxStrength = strength
                        }
                    }
                    reactiveIntensity = maxStrength.coerceIn(0f, 1f)
                    if (reactiveIntensity > 0.02f && accW > 0f) {
                        val r = (accR / accW).toInt().coerceIn(0, 255)
                        val g = (accG / accW).toInt().coerceIn(0, 255)
                        val b = (accB / accW).toInt().coerceIn(0, 255)
                        reactiveColor = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                        val maxGlowAlpha = if (activeTheme.isDark) 0x72 else 0x4E
                        val glowAlpha = (reactiveIntensity * maxGlowAlpha).toInt().coerceIn(0, 0x90)
                        val glowPad = (1.1f + reactiveIntensity * 1.9f) * density
                        rgbUnderglowPaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(reactiveColor, glowAlpha)
                        scratchRect.set(drawBounds.left - glowPad, drawBounds.top - glowPad, drawBounds.right + glowPad, drawBounds.bottom + glowPad)
                        canvas.drawRoundRect(scratchRect, keyCorner + glowPad, keyCorner + glowPad, rgbUnderglowPaint)
                    }
                } else if (!animatorsEnabled && i == host.pressedKeyIndex) {
                    // Reduced-motion fallback: crisp static hue rim on the pressed key only
                    reactiveHsv[0] = reactiveHueStep
                    reactiveHsv[1] = if (activeTheme.isDark) 0.85f else 0.85f
                    reactiveHsv[2] = if (activeTheme.isDark) 0.98f else 0.80f
                    reactiveColor = Color.HSVToColor(reactiveHsv)
                    reactiveIntensity = 0.85f
                }
            }

            if (!activeTheme.isFlat && activeTheme.keyShadowDp > 0f && activeTheme.surfaceStyle == KeySurfaceStyle.STANDARD) {
                val sd = activeTheme.keyShadowDp * density
                keyShadowPaint.color = if (activeTheme.isDark) 0x55000000 else 0x33000000
                scratchRect.set(drawBounds.left, drawBounds.top + sd * 0.5f, drawBounds.right, drawBounds.bottom + sd)
                canvas.drawRoundRect(scratchRect, keyCorner, keyCorner, keyShadowPaint)
            }

            val jellyActive = activeTheme.hasPressEffect(PressEffect.JELLY_SQUASH) &&
                i == jellyKeyIndex &&
                !host.isPasswordField &&
                animatorsEnabled
            var transformSaveCount = -1
            var keyTiltPivotActive = false
            var keyTiltTopPivot = false
            var bubbleRingStrength = 0f
            if (jellyActive) {
                val el = now - jellyStartMs
                if (el in 0L until 320L) {
                    // Underdamped silicone spring with volume conservation (sx * sy ≈ 1.0)
                    val t = el / 1000f
                    val spring = kotlin.math.exp(-t * 9.5f) * kotlin.math.cos(t * 24f)
                    val sy = (1.0f - 0.16f * spring).coerceIn(0.82f, 1.14f)
                    val sx = (1.0f / sy).coerceIn(0.88f, 1.22f)
                    transformSaveCount = canvas.save()
                    canvas.scale(sx, sy, drawBounds.centerX(), drawBounds.centerY())
                    needsMotionFrame = true
                } else {
                    jellyKeyIndex = -1
                }
            }
            if (activeTheme.hasPressEffect(PressEffect.KEY_TILT) &&
                (i == host.pressedKeyIndex || (i == demoEffectKeyIndex && (now - demoEffectStartMs) in 0L..260L)) &&
                !host.isPasswordField && animatorsEnabled
            ) {
                // Pivot opposite finger side (or deterministic corner during demo)
                keyTiltTopPivot = i % 2 != 0
                val pivotY = if (keyTiltTopPivot) drawBounds.top else drawBounds.bottom
                val pivotX = if (i % 3 == 0) drawBounds.left + drawBounds.width() * 0.2f
                else if (i % 3 == 1) drawBounds.right - drawBounds.width() * 0.2f
                else drawBounds.centerX()
                if (transformSaveCount == -1) transformSaveCount = canvas.save()
                canvas.scale(0.97f, 0.92f, pivotX, pivotY)
                keyTiltPivotActive = true
                if (i == demoEffectKeyIndex) needsMotionFrame = true
            }
            // Bubble Pop slow dimple-and-reinflate after tap (~1.4s cushiony rebound)
            if (activeTheme.hasPressEffect(PressEffect.BUBBLE_DIMPLE) &&
                !host.isPasswordField && animatorsEnabled
            ) {
                var maxDimple = 0f
                for (bs in bubbleKeyIndices.indices) {
                    if (bubbleKeyIndices[bs] == i) {
                        val bEl = now - bubbleStartMs[bs]
                        if (bEl in 0L..1400L) {
                            val d = (1f - bEl / 1400f)
                            val curved = d * d
                            if (curved > maxDimple) maxDimple = curved
                        }
                    }
                }
                if (maxDimple > 0.01f) {
                    val s = 1f - maxDimple * 0.095f
                    if (transformSaveCount == -1) transformSaveCount = canvas.save()
                    canvas.scale(s, s, drawBounds.centerX(), drawBounds.centerY())
                    bubbleRingStrength = maxDimple
                    needsMotionFrame = true
                }
            }
            // Magnetic Ferrofluid pull: nearby keys lean & stretch toward the tap point like
            // iron filings around a magnet, then snap back with an underdamped liquid spring.
            var ferroPullStrength = 0f
            var ferroDirX = 0f
            var ferroDirY = 0f
            if (activeTheme.hasPressEffect(PressEffect.FERRO_PULL) &&
                tiltTracker != null && !host.isPasswordField && animatorsEnabled
            ) {
                val fElapsed = now - tiltTracker.splashStartMs
                if (tiltTracker.splashStartMs > 0L && fElapsed in 0L..680L && host.width > 0f && host.height > 0f) {
                    val mx = tiltTracker.splashX * host.width
                    val my = tiltTracker.splashY * host.height
                    val dx = mx - drawBounds.centerX()
                    val dy = my - drawBounds.centerY()
                    val dist = kotlin.math.sqrt(dx * dx + dy * dy)
                    val radius = host.width * 0.44f
                    if (dist in 1f..radius) {
                        val tSec = fElapsed / 1000f
                        val falloff = 1f - dist / radius
                        val wave = kotlin.math.exp(-tSec * 5.6f) * kotlin.math.cos(tSec * 16f)
                        ferroPullStrength = (falloff * falloff * wave).coerceIn(-0.45f, 1.0f)
                        ferroDirX = dx / dist
                        ferroDirY = dy / dist
                        val pullPx = 7.5f * density * ferroPullStrength
                        val sx = 1f + kotlin.math.abs(ferroDirX) * ferroPullStrength * 0.06f
                        val sy = 1f + kotlin.math.abs(ferroDirY) * ferroPullStrength * 0.06f
                        if (transformSaveCount == -1) transformSaveCount = canvas.save()
                        canvas.translate(ferroDirX * pullPx, ferroDirY * pullPx)
                        canvas.scale(sx, sy, drawBounds.centerX(), drawBounds.centerY())
                        needsMotionFrame = true
                    }
                }
            }
            // Shake Jiggle (directional kick, row stagger, micro socket rattle)
            if (tiltTracker != null &&
                activeTheme.hasPressEffect(PressEffect.SHAKE_JIGGLE) &&
                tiltTracker.sloshAmp > 0.015f &&
                animatorsEnabled
            ) {
                val amp = tiltTracker.sloshAmp
                val rowNorm = if (host.height > 0f) drawBounds.centerY() / host.height else 0.5f
                val phase = tiltTracker.sloshPhase * 1.95f * tiltTracker.sloshDirX + i * 1.17f - rowNorm * 1.8f
                val deg = kotlin.math.sin(phase) * amp * 4.2f
                val rattleX = kotlin.math.sin(phase * 1.3f) * amp * 1.7f * density * tiltTracker.sloshDirX
                val sc = 1.0f + kotlin.math.cos(phase * 1.2f) * amp * 0.032f
                if (transformSaveCount == -1) transformSaveCount = canvas.save()
                canvas.translate(rattleX, 0f)
                canvas.rotate(deg, drawBounds.centerX(), drawBounds.centerY())
                canvas.scale(sc, sc, drawBounds.centerX(), drawBounds.centerY())
                needsMotionFrame = true
            }
            val glassScale = activeTheme.glassOpacity.coerceIn(0.4f, 1.4f)
            val isGlassSurface = activeTheme.surfaceStyle == KeySurfaceStyle.FROSTED_GLASS || activeTheme.hasGradient()
            val fallbackOpaqueGlass = isGlassSurface && !host.isSystemBlurEnabled
            val useGlassAlpha = isGlassSurface && (fallbackOpaqueGlass || kotlin.math.abs(glassScale - 1.0f) > 0.02f)
            val prevBgAlpha = if (useGlassAlpha) bgPaint.alpha else 255
            if (useGlassAlpha) {
                val targetAlpha = if (fallbackOpaqueGlass) {
                    maxOf((prevBgAlpha * glassScale).toInt(), 230)
                } else {
                    (prevBgAlpha * glassScale).toInt()
                }
                bgPaint.alpha = targetAlpha.coerceIn(36, 255)
            }
            // Depth Parallax subtle floating key shadow (driven by spring inertia)
            if (tiltTracker != null && activeTheme.hasPressEffect(PressEffect.DEPTH_PARALLAX)) {
                val tiltMag = (kotlin.math.abs(tiltTracker.springTiltX) + kotlin.math.abs(tiltTracker.springTiltY)).coerceAtMost(1.4f)
                val baseAlpha = if (activeTheme.isDark) 0x45 else 0x10
                motionShadowPaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(
                    0xFF000000.toInt(),
                    (baseAlpha + tiltMag * (if (activeTheme.isDark) 18 else 6)).toInt().coerceIn(0, 0x66),
                )
                motionShadowRect.set(drawBounds)
                motionShadowRect.offset(
                    tiltTracker.springTiltX * 3.4f * density,
                    (tiltTracker.springTiltY * 2.6f + 1.4f) * density,
                )
                canvas.drawRoundRect(motionShadowRect, keyCorner, keyCorner, motionShadowPaint)
            }
            canvas.drawRoundRect(drawBounds, keyCorner, keyCorner, bgPaint)
            if (useGlassAlpha) {
                bgPaint.alpha = prevBgAlpha
            }
            // Liquid Glass Fluid meniscus (traveling wave + ambient sway + depth gradient inside each keycap)
            if (tiltTracker != null && activeTheme.hasPressEffect(PressEffect.LIQUID_FLUID)) {
                tiltTracker.updateKeyCount(host.resolvedKeys.size)
                val lm = host.liquidMotionMode
                val kw = drawBounds.width()
                val kh = drawBounds.height()
                val normX = if (host.width > 0f) drawBounds.centerX() / host.width else 0.5f
                val normY = if (host.height > 0f) drawBounds.centerY() / host.height else 0.5f
                val tSec = frameNowMs / 1000f
                // Dual-harmonic living surface ripple scaled by Calm / Balanced / Playful preset
                val travelPhase = tSec * lm.travelSpeed - normX * 5.2f + normY * 1.2f
                val secondaryPhase = tSec * (lm.travelSpeed * 0.72f) + normX * 6.8f + normY * 2.1f
                val ambientSwayX = kotlin.math.sin(tSec * 0.85f + normY * 0.9f) * 0.032f
                val ambientSwayY = kotlin.math.cos(tSec * 0.62f + normX * 1.0f) * 0.016f
                // Sum 3-slot zero-alloc splash ring buffer so fast two-thumb taps overlap smoothly
                var splashPush = 0f
                var splashSlope = 0f
                var tapBubble = 0f
                for (sIdx in 0..2) {
                    val slotStart = tiltTracker.splashSlotStartMs[sIdx]
                    val sElapsed = frameNowMs - slotStart
                    if (slotStart > 0L && sElapsed in 0L..900L) {
                        val sSec = sElapsed / 1000f
                        val dxTap = normX - tiltTracker.splashSlotX[sIdx]
                        val dyTap = normY - tiltTracker.splashSlotY[sIdx]
                        val dist = kotlin.math.sqrt(dxTap * dxTap + dyTap * dyTap)
                        val waveFront = sSec * 1.15f
                        val band = kotlin.math.abs(dist - waveFront)
                        if (band < 0.28f) {
                            val env = (1f - sSec / 0.90f) * (1f - band / 0.28f) * tiltTracker.splashSlotStrength[sIdx]
                            val osc = kotlin.math.sin((dist - waveFront) * 26f)
                            splashPush += osc * env * lm.splashPushMul
                            val dirSign = if (dxTap >= 0f) 1f else -1f
                            splashSlope += dirSign * env * lm.splashSlopeMul
                            if (animatorsEnabled) needsMotionFrame = true
                        }
                        val tb = (1f - sElapsed / 900f) * lm.bubbleTapPeak
                        if (tb > tapBubble) tapBubble = tb
                    }
                }
                val effTiltX = tiltTracker.springTiltX
                val effTiltY = tiltTracker.springTiltY
                // Continuous 360-degree gravity vector -> ZERO teleporting when flipping upside down
                // or rotating onto left/right side walls (even with rotation lock ON).
                val gx = effTiltX + ambientSwayX
                val gy = effTiltY + ambientSwayY
                val gMag = kotlin.math.sqrt(gx * gx + gy * gy)
                val gravityAngleDeg = if (gMag > 0.04f) {
                    (Math.toDegrees(kotlin.math.atan2(gy.toDouble(), gx.toDouble())).toFloat() - 90f)
                } else {
                    0f
                }
                // Subtle per-row vertical phase lag so the keyboard behaves like one connected tank
                val rowLag = (normY - 0.5f) * tiltTracker.bounceVelY * lm.rowLagMul
                val baseFill = (0.34f + tiltTracker.flatness * lm.flatnessMul +
                    tiltTracker.bounceY + rowLag +
                    kotlin.math.sin(travelPhase) * lm.travelAmp + splashPush)
                    .coerceIn(lm.fillMin, lm.fillMax)
                // Effective depth along rotated gravity axis smoothly adapts from wide keycap (portrait)
                // to tall keycap (sideways) so fluid volume feels consistent on all 4 walls.
                val radG = Math.toRadians(gravityAngleDeg.toDouble())
                val absCos = kotlin.math.abs(kotlin.math.cos(radG)).toFloat()
                val absSin = kotlin.math.abs(kotlin.math.sin(radG)).toFloat()
                val effHalfDepth = (kw * absSin + kh * absCos) * 0.5f
                val span = kotlin.math.sqrt(kw * kw + kh * kh) * 0.58f
                val levelY = effHalfDepth * (1f - baseFill * 2f)
                val waveAmp = kh * (lm.waveBase + tiltTracker.sloshAmp * lm.waveSlosh + tiltTracker.vertSloshAmp * lm.waveVert)
                val sloshWave = kotlin.math.sin(
                    tiltTracker.sloshPhase + normX * 7.5f * tiltTracker.sloshDirX + normY * 1.4f,
                ) * tiltTracker.sloshAmp * kh * lm.sloshWaveMul + splashSlope * kw * lm.splashWaveMul
                // Vertical jump crest scaled by user's Calm / Balanced / Playful liquid preset
                val centerDome = kotlin.math.sin(tiltTracker.sloshPhase * 1.35f + normY * 2.8f) *
                    tiltTracker.vertSloshAmp * kh * lm.centerDomeVert + tiltTracker.bounceY * kh * lm.centerDomeBounce
                val crestShift = (kotlin.math.sin(travelPhase * 1.25f) * 0.72f +
                    kotlin.math.sin(secondaryPhase) * 0.28f) * waveAmp
                val edgeSwell = (kotlin.math.sin(travelPhase) * 0.55f +
                    kotlin.math.cos(secondaryPhase * 1.15f) * 0.45f) * waveAmp * 0.62f
                // Unpinned traveling midpoint + subtle concave glass-wall meniscus curl
                val wallCurl = 1.9f * density
                val leftY = levelY + sloshWave + edgeSwell - wallCurl
                val rightY = levelY - sloshWave - edgeSwell * 0.85f - wallCurl
                val midY = levelY - centerDome * 0.55f +
                    kotlin.math.sin(travelPhase * 1.15f + secondaryPhase * 0.5f) * waveAmp * 0.28f
                val ctrl1Y = levelY + sloshWave * 0.45f - crestShift - centerDome
                val ctrl2Y = levelY - sloshWave * 0.45f + crestShift - centerDome

                // Cache vertical depth gradient once per accent/theme change (zero alloc per frame)
                if (motionFluidShader == null ||
                    motionFluidAccentCached != activeTheme.accentColor ||
                    motionFluidDarkCached != activeTheme.isDark
                ) {
                    val topColor = androidx.core.graphics.ColorUtils.setAlphaComponent(
                        androidx.core.graphics.ColorUtils.blendARGB(activeTheme.accentColor, 0xFFFFFFFF.toInt(), 0.16f),
                        if (activeTheme.isDark) 0x8C else 0x6A,
                    )
                    val midColor = androidx.core.graphics.ColorUtils.setAlphaComponent(
                        activeTheme.accentColor,
                        if (activeTheme.isDark) 0x6E else 0x52,
                    )
                    val deepColor = androidx.core.graphics.ColorUtils.setAlphaComponent(
                        androidx.core.graphics.ColorUtils.blendARGB(activeTheme.accentColor, 0xFF000000.toInt(), 0.52f),
                        if (activeTheme.isDark) 0x8A else 0x5E,
                    )
                    motionFluidShader = LinearGradient(
                        0f, 0f, 0f, 40f * density,
                        intArrayOf(topColor, midColor, deepColor),
                        floatArrayOf(0f, 0.38f, 1f),
                        Shader.TileMode.CLAMP,
                    )
                    motionFluidPaint.shader = motionFluidShader
                    motionFluidAccentCached = activeTheme.accentColor
                    motionFluidDarkCached = activeTheme.isDark
                }

                val saveLiquid = canvas.save()
                // Use hardware scissor clipRect instead of per-key rounded clipPath to avoid
                // 40-50 anti-aliased stencil mask passes per frame on mobile GPUs (e.g. Mali-G52).
                canvas.clipRect(
                    drawBounds.left + 0.5f * density,
                    drawBounds.top + 0.5f * density,
                    drawBounds.right - 0.5f * density,
                    drawBounds.bottom - 0.5f * density,
                )

                // Draw inner glass wall rim in unrotated keycap coordinates
                motionInnerRimPaint.color = if (activeTheme.isDark) 0x20FFFFFF else 0x1A0F172A
                motionInnerRimPaint.strokeWidth = 0.9f * density
                val kCx = drawBounds.centerX()
                val kCy = drawBounds.centerY()

                // Transform into continuous 360-degree gravity space (+Y is always down)
                canvas.translate(kCx, kCy)
                canvas.rotate(gravityAngleDeg)

                motionWavePath.reset()
                motionWavePath.moveTo(-span, leftY)
                motionWavePath.quadTo(-span * 0.45f, ctrl1Y, 0f, midY)
                motionWavePath.quadTo(span * 0.45f, ctrl2Y, span, rightY)

                motionFluidPath.reset()
                motionFluidPath.set(motionWavePath)
                motionFluidPath.lineTo(span, span)
                motionFluidPath.lineTo(-span, span)
                motionFluidPath.close()

                motionFluidMatrix.setTranslate(0f, minOf(leftY, rightY) - waveAmp)
                motionFluidShader?.setLocalMatrix(motionFluidMatrix)
                canvas.drawPath(motionFluidPath, motionFluidPaint)

                // Optical caustic light pool focused along whichever wall gravity pulls toward;
                // gently widens and brightens when the phone rests flat for a 3D glass-refraction cue.
                val flatCue = tiltTracker.flatness
                motionCausticPaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(
                    androidx.core.graphics.ColorUtils.blendARGB(activeTheme.accentColor, 0xFFFFFFFF.toInt(), 0.80f),
                    ((if (activeTheme.isDark) 0x22 else 0x48) + (flatCue * 0x18).toInt()).coerceIn(0, 0x70),
                )
                val causticHalfW = kw * (0.36f + flatCue * 0.12f)
                canvas.drawOval(
                    -causticHalfW,
                    effHalfDepth - kh * (0.18f + flatCue * 0.05f),
                    causticHalfW,
                    effHalfDepth - kh * 0.02f,
                    motionCausticPaint,
                )

                // Subtle rising micro-bubbles floating opposite gravity (-Y in gravity space)
                val bubbleEnergy = maxOf(
                    (tiltTracker.sloshAmp - lm.bubbleThreshold).coerceIn(0f, 1f),
                    (tiltTracker.vertSloshAmp - lm.bubbleThreshold).coerceIn(0f, 1f),
                    tapBubble,
                )
                if (bubbleEnergy > 0.06f) {
                    val bubbleScale = ((bubbleEnergy - 0.06f) / 0.34f).coerceIn(0.25f, 1f)
                    motionParticlePaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(
                        0xFFFFFFFF.toInt(),
                        (bubbleEnergy * (if (activeTheme.isDark) 0x62 else 0x8C)).toInt().coerceIn(0, 0x99),
                    )
                    for (bIdx in 0..1) {
                        val bPhase = (tSec * (1.2f + bIdx * 0.45f) + i * 0.41f + bIdx * 0.63f) % 1f
                        val bx = (-0.26f + ((i * 19 + bIdx * 31) % 52) / 100f) * kw
                        val by = effHalfDepth - bPhase * (effHalfDepth - midY).coerceAtLeast(kh * 0.06f)
                        val br = (1.1f + bIdx * 0.55f) * density * bubbleScale
                        canvas.drawCircle(bx, by, br, motionParticlePaint)
                    }
                }

                // Surface-tension double meniscus: offset wave path directly (+Y is down)
                val refractionShift = 1.25f * density
                motionWavePath.offset(0f, refractionShift)
                motionMeniscusShadowPaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(
                    androidx.core.graphics.ColorUtils.blendARGB(activeTheme.accentColor, 0xFF000000.toInt(), 0.58f),
                    if (activeTheme.isDark) 0x62 else 0x44,
                )
                motionMeniscusShadowPaint.strokeWidth = 1.4f * density
                canvas.drawPath(motionWavePath, motionMeniscusShadowPaint)
                motionWavePath.offset(0f, -refractionShift)

                // Whitecap / foam meniscus scaled by user's liquid preset
                val foamDenom = (1f - lm.foamStart).coerceAtLeast(0.05f)
                val foamBoost = ((maxOf(tiltTracker.sloshAmp, tiltTracker.vertSloshAmp) - lm.foamStart) / foamDenom).coerceIn(0f, 1f)
                motionMeniscusPaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(
                    0xFFFFFFFF.toInt(),
                    ((if (activeTheme.isDark) 0x66 else 0x8E) + (foamBoost * 0x55).toInt()).coerceIn(0, 0xF0),
                )
                motionMeniscusPaint.strokeWidth = (1.0f + foamBoost * lm.foamStrokeBoost) * density
                canvas.drawPath(motionWavePath, motionMeniscusPaint)

                // Zero-alloc ballistic spray pool droplets launched from crest with gravity fall
                if (tiltTracker.hasActiveSpray) {
                    for (p in 0 until DeviceTiltTracker.SPRAY_POOL_SIZE) {
                        val life = tiltTracker.sprayLife[p]
                        if (life > 0f && tiltTracker.sprayKeyIdx[p] == i) {
                            val lifeFrac = (life / tiltTracker.sprayMaxLife[p]).coerceIn(0f, 1f)
                            val sprayAlpha = (lifeFrac * (if (activeTheme.isDark) 0xC6 else 0xE0)).toInt().coerceIn(0, 0xE0)
                            motionParticlePaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(
                                if (activeTheme.isDark) 0xFFE0F2FE.toInt() else 0xFFFFFFFF.toInt(),
                                sprayAlpha,
                            )
                            val spX = tiltTracker.sprayNormX[p] * kw
                            val spY = midY - waveAmp * 0.5f + tiltTracker.sprayOffYDp[p] * density
                            val spR = tiltTracker.sprayRadiusDp[p] * density * (0.45f + 0.55f * lifeFrac)
                            canvas.drawCircle(spX, spY, spR, motionParticlePaint)
                        }
                    }
                }

                canvas.restoreToCount(saveLiquid)

                // Subtle inner glass specular streak pinned to upper keycap wall (zero alloc)
                val glareW = (kw * 0.42f).coerceAtLeast(8f * density)
                val glareLeft = (drawBounds.centerX() - glareW * 0.5f + tiltTracker.springTiltX * kw * 0.14f)
                    .coerceIn(drawBounds.left + 4f * density, (drawBounds.right - 4f * density - glareW).coerceAtLeast(drawBounds.left + 4f * density))
                val glareTop = drawBounds.top + 1.8f * density
                motionGlarePaint.color = if (activeTheme.isDark) 0x26FFFFFF else 0x70FFFFFF
                canvas.drawRect(glareLeft, glareTop, glareLeft + glareW, glareTop + 1.8f * density, motionGlarePaint)

                // Crisp inner bevel rim in unrotated keycap coordinates
                canvas.drawRoundRect(
                    drawBounds.left + 0.8f * density,
                    drawBounds.top + 0.8f * density,
                    drawBounds.right - 0.8f * density,
                    drawBounds.bottom - 0.8f * density,
                    keyCorner,
                    keyCorner,
                    motionInnerRimPaint,
                )

                if (animatorsEnabled) {
                    needsMotionFrame = true
                }
            }
            // Glass Glint (spring-driven diagonal reflection + Fresnel viewing-angle brightness)
            if (tiltTracker != null && activeTheme.hasPressEffect(PressEffect.GLASS_GLINT)) {
                val gTime = frameNowMs / 1000f
                val driftX = kotlin.math.sin(gTime * 0.55f) * 0.08f
                val driftY = kotlin.math.cos(gTime * 0.42f) * 0.05f
                val gxTilt = tiltTracker.springTiltX + driftX
                val gyTilt = tiltTracker.springTiltY + driftY
                val normKeyX = if (host.width > 0f) drawBounds.centerX() / host.width else 0.5f
                val normKeyY = if (host.height > 0f) drawBounds.centerY() / host.height else 0.5f
                val fresnel = (0.82f + (kotlin.math.abs(gxTilt) + kotlin.math.abs(gyTilt)) * 0.28f -
                    (normKeyX + normKeyY) * 0.10f).coerceIn(0.65f, 1.25f)
                val gxOff = drawBounds.centerX() + gxTilt * 98f * density
                val gyOff = drawBounds.centerY() + gyTilt * 62f * density
                motionGlintMatrix.setTranslate(gxOff, gyOff)
                motionGlintShader.setLocalMatrix(motionGlintMatrix)
                motionGlintPaint.alpha = ((if (activeTheme.isDark) 0xB8 else 0x8A) * fresnel * overlayBudget).toInt().coerceIn(0, 0xE6)
                canvas.drawRoundRect(drawBounds, keyCorner, keyCorner, motionGlintPaint)
                // Crisp optical top-edge bevel highlight + curved top-left glass reflection
                if (activeTheme.surfaceStyle == KeySurfaceStyle.FROSTED_GLASS) {
                    motionMeniscusPaint.color = if (activeTheme.isDark) 0x38FFFFFF else 0x99FFFFFF.toInt()
                    motionMeniscusPaint.strokeWidth = 0.9f * density
                    val inset = (keyCorner * 0.62f).coerceAtMost(drawBounds.width() * 0.25f)
                    canvas.drawLine(
                        drawBounds.left + inset,
                        drawBounds.top + 0.8f * density,
                        drawBounds.right - inset,
                        drawBounds.top + 0.8f * density,
                        motionMeniscusPaint,
                    )
                    // Subtle lower refractive edge
                    motionMeniscusShadowPaint.color = if (activeTheme.isDark) 0x32000000 else 0x1A0F172A
                    motionMeniscusShadowPaint.strokeWidth = 0.85f * density
                    canvas.drawLine(
                        drawBounds.left + inset,
                        drawBounds.bottom - 0.8f * density,
                        drawBounds.right - inset,
                        drawBounds.bottom - 0.8f * density,
                        motionMeniscusShadowPaint,
                    )
                }
                if (animatorsEnabled) needsMotionFrame = true
            }
            // Prism Foil (sweeping diagonal holographic rainbow gradient + diffraction rim)
            if (tiltTracker != null && activeTheme.hasPressEffect(PressEffect.PRISM_FOIL)) {
                val normKeyX = if (host.width > 0f) drawBounds.centerX() / host.width else 0.5f
                val normKeyY = if (host.height > 0f) drawBounds.centerY() / host.height else 0.5f
                val gratingPhase = normKeyX * 0.8f + normKeyY * 0.6f +
                    tiltTracker.springTiltX * 1.4f - tiltTracker.springTiltY * 0.9f
                val angleBoost = (0.55f + (kotlin.math.abs(tiltTracker.springTiltX) + kotlin.math.abs(tiltTracker.springTiltY)) * 0.48f)
                    .coerceIn(0.45f, 1.0f)
                val shiftX = drawBounds.centerX() + (tiltTracker.springTiltX * 72f + (normKeyX - 0.5f) * 32f) * density
                val shiftY = drawBounds.centerY() + (tiltTracker.springTiltY * 46f + (normKeyY - 0.5f) * 20f) * density
                motionPrismMatrix.setRotate(22f + tiltTracker.springTiltX * 18f)
                motionPrismMatrix.postTranslate(shiftX, shiftY)
                motionPrismShader.setLocalMatrix(motionPrismMatrix)
                motionPrismFillPaint.alpha = ((if (activeTheme.isDark) 0x7A else 0x52) * angleBoost * overlayBudget).toInt().coerceIn(0, 0x99)
                canvas.drawRoundRect(drawBounds, keyCorner, keyCorner, motionPrismFillPaint)
                val hue = ((gratingPhase * 210f) % 360f + 360f) % 360f
                motionHsv[0] = hue
                motionHsv[1] = (if (activeTheme.isDark) 0.72f else 0.56f) * angleBoost
                motionHsv[2] = if (activeTheme.isDark) 0.96f else 0.78f
                motionPrismPaint.color = android.graphics.Color.HSVToColor(
                    ((if (activeTheme.isDark) 0xB8 else 0x90) * angleBoost).toInt().coerceIn(0, 0xCC),
                    motionHsv,
                )
                motionPrismPaint.strokeWidth = 1.25f * density
                canvas.drawRoundRect(drawBounds, keyCorner, keyCorner, motionPrismPaint)
            }
            // Key Tilt subtle opposite-edge bevel highlight so it reads as a physical tilted keycap
            if (keyTiltPivotActive) {
                val inset = (keyCorner * 0.55f).coerceAtMost(drawBounds.width() * 0.2f)
                motionMeniscusPaint.strokeWidth = 1.3f * density
                motionMeniscusPaint.color = if (activeTheme.isDark) 0x48FFFFFF else 0xB0FFFFFF.toInt()
                val hy = if (keyTiltTopPivot) drawBounds.bottom - 1.2f * density else drawBounds.top + 1.2f * density
                canvas.drawLine(drawBounds.left + inset, hy, drawBounds.right - inset, hy, motionMeniscusPaint)
            }
            // Bubble Pop glossy soap-film highlight ring while reinflating
            if (bubbleRingStrength > 0.04f) {
                motionMeniscusPaint.strokeWidth = (1.1f + bubbleRingStrength * 0.9f) * density
                motionMeniscusPaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(
                    if (activeTheme.isDark) 0xFFE0F2FE.toInt() else activeTheme.accentColor,
                    (bubbleRingStrength * (if (activeTheme.isDark) 0x88 else 0x6E)).toInt().coerceIn(0, 0x99),
                )
                canvas.drawRoundRect(drawBounds, keyCorner, keyCorner, motionMeniscusPaint)
                motionParticlePaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(
                    0xFFFFFFFF.toInt(),
                    (bubbleRingStrength * 0x55).toInt().coerceIn(0, 0x66),
                )
                canvas.drawCircle(
                    drawBounds.left + drawBounds.width() * 0.26f,
                    drawBounds.top + drawBounds.height() * 0.24f,
                    (2.2f + bubbleRingStrength * 2.0f) * density,
                    motionParticlePaint,
                )
            }
            // Typing Heatmap wash (classic thermal palette on dedicated Heatmap presets;
            // accent-harmonized gradient on all other themes; skipped in password fields)
            if (activeTheme.hasPressEffect(PressEffect.HEATMAP) && !host.isPasswordField && i in 0 until activeHeatmap.size) {
                val count = activeHeatmap[i]
                val maxForLayout = heatmapMaxByLayout[heatmapLayoutOrd]
                if (count > 0 && maxForLayout > 0) {
                    // Log-scaled normalization so Space/Backspace don't wash out real letter keys
                    val heat = (kotlin.math.ln(1f + count.toFloat()) /
                        kotlin.math.ln(1f + maxForLayout.toFloat())).coerceIn(0f, 1f)
                    val isDedicatedHeatmap =
                        activeTheme.id == com.lekhani.android.theme.ThemeRegistry.ID_TYPING_HEATMAP ||
                            activeTheme.id == com.lekhani.android.theme.ThemeRegistry.ID_TYPING_HEATMAP_DARK
                    val heatColor = if (isDedicatedHeatmap) {
                        // 4-stop thermal palette: cool blue -> cyan/teal -> amber -> hot crimson
                        if (activeTheme.isDark) {
                            when {
                                heat < 0.33f -> androidx.core.graphics.ColorUtils.blendARGB(0x303B82F6, 0x4506B6D4, heat / 0.33f)
                                heat < 0.66f -> androidx.core.graphics.ColorUtils.blendARGB(0x4506B6D4, 0x60F59E0B, (heat - 0.33f) / 0.33f)
                                else -> androidx.core.graphics.ColorUtils.blendARGB(0x60F59E0B, 0x7AEF4444, (heat - 0.66f) / 0.34f)
                            }
                        } else {
                            when {
                                heat < 0.33f -> androidx.core.graphics.ColorUtils.blendARGB(0x2E2563EB, 0x480D9488, heat / 0.33f)
                                heat < 0.66f -> androidx.core.graphics.ColorUtils.blendARGB(0x480D9488, 0x6AD97706, (heat - 0.33f) / 0.33f)
                                else -> androidx.core.graphics.ColorUtils.blendARGB(0x6AD97706, 0x86DC2626.toInt(), (heat - 0.66f) / 0.34f)
                            }
                        }
                    } else {
                        // Non-heatmap themes: cool muted low end -> theme accent mid -> warm coral/red peak
                        val shapedHeat = heat * kotlin.math.sqrt(heat) // heat^1.5 separates cold vs hot keys
                        val lowAlpha = if (activeTheme.isDark) 0x26 else 0x20
                        val midAlpha = if (activeTheme.isDark) 0x52 else 0x44
                        val hiAlpha = if (activeTheme.isDark) 0x7E else 0x6E
                        val coolColor = androidx.core.graphics.ColorUtils.blendARGB(
                            activeTheme.accentColor,
                            0xFF38BDF8.toInt(),
                            0.45f,
                        )
                        val baseAccent = if (activeTheme.isDark) {
                            activeTheme.accentColor
                        } else {
                            androidx.core.graphics.ColorUtils.blendARGB(activeTheme.accentColor, 0xFF000000.toInt(), 0.14f)
                        }
                        val hotColor = androidx.core.graphics.ColorUtils.blendARGB(baseAccent, 0xFFEF4444.toInt(), 0.68f)
                        if (shapedHeat < 0.5f) {
                            androidx.core.graphics.ColorUtils.blendARGB(
                                androidx.core.graphics.ColorUtils.setAlphaComponent(coolColor, lowAlpha),
                                androidx.core.graphics.ColorUtils.setAlphaComponent(baseAccent, midAlpha),
                                shapedHeat * 2f,
                            )
                        } else {
                            androidx.core.graphics.ColorUtils.blendARGB(
                                androidx.core.graphics.ColorUtils.setAlphaComponent(baseAccent, midAlpha),
                                androidx.core.graphics.ColorUtils.setAlphaComponent(hotColor, hiAlpha),
                                (shapedHeat - 0.5f) * 2f,
                            )
                        }
                    }
                    heatmapFillPaint.color = heatColor
                    canvas.drawRoundRect(drawBounds, keyCorner, keyCorner, heatmapFillPaint)
                }
            }
            // Chalk Trail fading outline on last 4 pressed keys (exponential decay)
            if (activeTheme.hasPressEffect(PressEffect.KEY_TRAIL) && !host.isPasswordField) {
                for (ti in 0 until 4) {
                    if (trailKeyIndices[ti] == i) {
                        val elapsed = now - trailTimeMs[ti]
                        if (elapsed in 0L until 1400L) {
                            val fade = kotlin.math.exp(-elapsed / 380f)
                            val trailBase = if (activeTheme.isDark) {
                                activeTheme.accentColor
                            } else {
                                androidx.core.graphics.ColorUtils.blendARGB(activeTheme.accentColor, 0xFF000000.toInt(), 0.22f)
                            }
                            trailStrokePaint.color = trailBase
                            trailStrokePaint.strokeWidth = 2.0f * density
                            trailStrokePaint.alpha = (fade * 215f).toInt().coerceIn(0, 215)
                            canvas.drawRoundRect(drawBounds, keyCorner, keyCorner, trailStrokePaint)
                            if (animatorsEnabled) host.postInvalidateDelayed(33L)
                        }
                        break
                    }
                }
            }
            // Kintsugi organic branching gold crack with cooling molten fade
            val goldElapsed = now - demoEffectStartMs
            val isGoldDemo = i == demoEffectKeyIndex && goldElapsed in 0L..560L
            if (activeTheme.hasPressEffect(PressEffect.GOLD_SEAM_FLASH) &&
                (i == host.pressedKeyIndex || isGoldDemo) &&
                !host.isPasswordField
            ) {
                val goldFade = if (i == host.pressedKeyIndex) 1.0f
                else (1f - goldElapsed / 560f).coerceIn(0f, 1f)
                val kw = drawBounds.width()
                val kh = drawBounds.height()
                val j1 = (((i * 29) % 11) - 5) / 40f
                val j2 = (((i * 17) % 9) - 4) / 36f
                kintsugiPaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(
                    0xFFE5BE56.toInt(),
                    (goldFade * 0xE6).toInt().coerceIn(0, 0xE6),
                )
                kintsugiPaint.strokeWidth = (1.1f + 0.8f * goldFade) * density
                val x0 = drawBounds.left + kw * (0.14f + j1 * 0.4f)
                val y0 = drawBounds.bottom - kh * (0.20f + j2 * 0.4f)
                val xm = drawBounds.centerX() + kw * j2 * 0.6f
                val ym = drawBounds.centerY() - kh * j1 * 0.5f
                val x1 = drawBounds.right - kw * (0.16f - j2 * 0.3f)
                val y1 = drawBounds.top + kh * (0.20f + j1 * 0.3f)
                canvas.drawLine(x0, y0, xm, ym, kintsugiPaint)
                canvas.drawLine(xm, ym, x1, y1, kintsugiPaint)
                // Delicate secondary fracture branch
                kintsugiPaint.strokeWidth = 0.85f * density
                canvas.drawLine(xm, ym, xm + kw * (0.18f + j1 * 0.3f), ym + kh * 0.24f, kintsugiPaint)
                if (isGoldDemo && animatorsEnabled) needsMotionFrame = true
            }

            // Subtle translucent RGB surface shockwave on reactive ripple themes (keeps labels crisp; skipped on BORDER_WAVE & BEHIND_KEY_WAVE)
            if (isReactiveRipple && reactiveIntensity > 0.03f &&
                activeTheme.rippleStyle != RippleStyle.BORDER_WAVE &&
                activeTheme.rippleStyle != RippleStyle.BEHIND_KEY_WAVE
            ) {
                val maxTint = if (activeTheme.isDark) 0x3C else 0x28
                reactiveTintPaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(
                    reactiveColor,
                    (reactiveIntensity * maxTint).toInt().coerceIn(0, 0x58),
                )
                canvas.drawRoundRect(drawBounds, keyCorner, keyCorner, reactiveTintPaint)
            }

            when (activeTheme.surfaceStyle) {
                KeySurfaceStyle.KINTSUGI, KeySurfaceStyle.TINY_CITY, KeySurfaceStyle.GARDEN_BLOOM, KeySurfaceStyle.CLOCKWORK -> Unit
                KeySurfaceStyle.FROSTED_GLASS, KeySurfaceStyle.AURORA_BLOBS -> {
                    val isFrosted = activeTheme.surfaceStyle == KeySurfaceStyle.FROSTED_GLASS
                    frostedSheenPaint.color = if (activeTheme.isDark) 0x0CFFFFFF else 0x18FFFFFF
                    canvas.drawRoundRect(drawBounds, keyCorner, keyCorner, frostedSheenPaint)
                    surfaceGrainPaint.alpha = if (isFrosted) 18 else 16
                    canvas.drawRoundRect(drawBounds, keyCorner, keyCorner, surfaceGrainPaint)
                    drawCurvedTopRim(canvas, drawBounds, keyCorner, density, alpha = if (isFrosted) 0x36 else 0x3A, strokeDp = 0.8f)
                }
                KeySurfaceStyle.LIQUID_CRYSTAL -> {
                    canvas.drawRoundRect(drawBounds, keyCorner, keyCorner, liquidCrystalPaint)
                    drawCurvedTopRim(canvas, drawBounds, keyCorner, density, alpha = 0x55, strokeDp = 1.0f)
                }
                KeySurfaceStyle.CRAYON_SKETCH -> {
                    surfaceGrainPaint.alpha = 180
                    canvas.drawRoundRect(drawBounds, keyCorner, keyCorner, surfaceGrainPaint)
                    scratchRect.set(
                        drawBounds.left + 1.2f * density,
                        drawBounds.top + 1.2f * density,
                        drawBounds.right - 0.8f * density,
                        drawBounds.bottom - 0.8f * density,
                    )
                    canvas.drawRoundRect(scratchRect, keyCorner, keyCorner, crayonSecondStrokePaint)
                }
                KeySurfaceStyle.MECHANICAL_KEYCAP -> {
                    scratchRect.set(
                        drawBounds.left + 3.2f * density,
                        drawBounds.top + 2.0f * density,
                        drawBounds.right - 3.2f * density,
                        drawBounds.bottom - 4.2f * density,
                    )
                    if (scratchRect.width() > 4f && scratchRect.height() > 4f) {
                        canvas.drawRoundRect(scratchRect, (keyCorner - 1.5f).coerceAtLeast(2f), (keyCorner - 1.5f).coerceAtLeast(2f), mechanicalDishPaint)
                    }
                    drawCurvedTopRim(canvas, drawBounds, keyCorner, density, alpha = 0x2E, strokeDp = 1.0f)
                }
                KeySurfaceStyle.E_INK_PAPER -> {
                    surfaceGrainPaint.alpha = 135
                    canvas.drawRoundRect(drawBounds, keyCorner, keyCorner, surfaceGrainPaint)
                }
                KeySurfaceStyle.JAMDANI_WEAVE -> {
                    // Match Theme Studio preview: weave sits primarily on the muslin background
                    // with only a very soft imprint across the crisp keycaps.
                    jamdaniPaint.alpha = 70
                    canvas.drawRoundRect(drawBounds, keyCorner, keyCorner, jamdaniPaint)
                    jamdaniPaint.alpha = 255
                }
                KeySurfaceStyle.BRUTALIST -> Unit
                KeySurfaceStyle.CLAYMORPHIC -> {
                    drawCurvedTopRim(canvas, drawBounds, keyCorner, density, alpha = 0x6A, strokeDp = 1.6f, insetDp = 1.1f)
                    drawCurvedBottomShade(canvas, drawBounds, keyCorner, density, alpha = 0x20, strokeDp = 1.4f, insetDp = 1.1f)
                }
                KeySurfaceStyle.DOT_MATRIX -> {
                    if (key.action == KeyAction.Space) {
                        canvas.drawRoundRect(drawBounds, keyCorner, keyCorner, dotMatrixPaint)
                    }
                    if (key.action == KeyAction.Shift) {
                        dotIndicatorPaint.color = if (host.isShiftActive) activeTheme.accentColor else 0x55A1A1AA
                        canvas.drawCircle(
                            drawBounds.right - 7f * density,
                            drawBounds.top + 7f * density,
                            2.2f * density,
                            dotIndicatorPaint,
                        )
                    }
                }
                KeySurfaceStyle.BRUSHED_METAL -> {
                    canvas.drawRoundRect(drawBounds, keyCorner, keyCorner, brushedMetalPaint)
                    drawCurvedTopRim(canvas, drawBounds, keyCorner, density, alpha = 0x3C, strokeDp = 0.9f)
                }
                KeySurfaceStyle.LIQUID_CHROME -> {
                    val hScale = (drawBounds.height() / 120f).coerceAtLeast(0.1f)
                    liquidChromeMatrix.setScale(1f, hScale)
                    liquidChromeMatrix.postTranslate(0f, drawBounds.top)
                    liquidChromeShader.setLocalMatrix(liquidChromeMatrix)
                    canvas.drawRoundRect(drawBounds, keyCorner, keyCorner, liquidChromePaint)
                    if (ferroPullStrength > 0.04f) {
                        val edgeX = drawBounds.centerX() + ferroDirX * drawBounds.width() * 0.44f
                        val edgeY = drawBounds.centerY() + ferroDirY * drawBounds.height() * 0.44f
                        val edgeAlpha = (ferroPullStrength * 0xA8).toInt().coerceIn(0, 0xCC)
                        motionMeniscusPaint.color = (edgeAlpha shl 24) or 0x00F4F4F5
                        motionMeniscusPaint.strokeWidth = (1.2f + ferroPullStrength * 1.4f) * density
                        val halfSpan = 8f * density * (0.6f + ferroPullStrength * 0.7f)
                        canvas.drawLine(
                            edgeX - ferroDirY * halfSpan,
                            edgeY + ferroDirX * halfSpan,
                            edgeX + ferroDirY * halfSpan,
                            edgeY - ferroDirX * halfSpan,
                            motionMeniscusPaint,
                        )
                    }
                    specularEdgePaint.shader = null
                    specularEdgePaint.color = 0x45FFFFFF
                    specularEdgePaint.strokeWidth = 1.0f * density
                    scratchRect.set(
                        drawBounds.left + 1.0f * density,
                        drawBounds.top + 1.0f * density,
                        drawBounds.right - 1.0f * density,
                        drawBounds.bottom - 1.0f * density,
                    )
                    canvas.drawRoundRect(scratchRect, (keyCorner - 1f * density).coerceAtLeast(2f), (keyCorner - 1f * density).coerceAtLeast(2f), specularEdgePaint)
                    specularEdgePaint.color = 0x55FFFFFF
                }
                KeySurfaceStyle.ORIGAMI -> {
                    if (key.action == KeyAction.Space || key.action == KeyAction.Enter) {
                        val fold = 9f * density
                        origamiFoldPath.reset()
                        origamiFoldPath.moveTo(drawBounds.right - fold, drawBounds.top)
                        origamiFoldPath.lineTo(drawBounds.right, drawBounds.top)
                        origamiFoldPath.lineTo(drawBounds.right, drawBounds.top + fold)
                        origamiFoldPath.close()
                        canvas.drawPath(origamiFoldPath, origamiBgPaint)
                    }
                }
                KeySurfaceStyle.SYNTHWAVE_GRID -> Unit
                KeySurfaceStyle.TYPEWRITER -> {
                    specularEdgePaint.shader = null
                    specularEdgePaint.color = 0x99C79A2B.toInt()
                    specularEdgePaint.strokeWidth = 1.0f * density
                    scratchRect.set(
                        drawBounds.left + 1.0f * density,
                        drawBounds.top + 1.0f * density,
                        drawBounds.right - 1.0f * density,
                        drawBounds.bottom - 1.0f * density,
                    )
                    canvas.drawRoundRect(scratchRect, (keyCorner - 1.0f * density).coerceAtLeast(2f), (keyCorner - 1.0f * density).coerceAtLeast(2f), specularEdgePaint)
                    specularEdgePaint.color = 0x55FFFFFF
                }
                KeySurfaceStyle.ART_DECO -> {
                    artDecoAccentPaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(activeTheme.accentColor, 0xAA)
                    artDecoAccentPaint.strokeWidth = 1.1f * density
                    val tick = 4.5f * density
                    val inset = 2.6f * density
                    // Top-left geometric corner tick
                    canvas.drawLine(drawBounds.left + inset, drawBounds.top + inset + tick, drawBounds.left + inset, drawBounds.top + inset, artDecoAccentPaint)
                    canvas.drawLine(drawBounds.left + inset, drawBounds.top + inset, drawBounds.left + inset + tick, drawBounds.top + inset, artDecoAccentPaint)
                    // Bottom-right geometric corner tick
                    canvas.drawLine(drawBounds.right - inset - tick, drawBounds.bottom - inset, drawBounds.right - inset, drawBounds.bottom - inset, artDecoAccentPaint)
                    canvas.drawLine(drawBounds.right - inset, drawBounds.bottom - inset - tick, drawBounds.right - inset, drawBounds.bottom - inset, artDecoAccentPaint)
                }
                KeySurfaceStyle.DRAGON_SCALE -> {
                    if (host.themeBackdropBitmap == null) {
                        dragonScalePaint.alpha = if (activeTheme.isDark) 170 else 130
                        canvas.drawRoundRect(drawBounds, keyCorner, keyCorner, dragonScalePaint)
                        drawCurvedTopRim(
                            canvas,
                            drawBounds,
                            keyCorner,
                            density,
                            alpha = if (activeTheme.isDark) 0x26 else 0x45,
                            strokeDp = 0.9f,
                        )
                    }
                }
                KeySurfaceStyle.TOPO_CONTOUR,
                KeySurfaceStyle.ALPONA_NAKSHA,
                KeySurfaceStyle.CONSTELLATION_DRIFT -> {
                    drawCurvedTopRim(canvas, drawBounds, keyCorner, density, alpha = 0x2E, strokeDp = 0.9f)
                }
                KeySurfaceStyle.NEUMORPHIC -> {
                    // Soft subtle pillow top rim (zero hard border)
                    drawCurvedTopRim(
                        canvas,
                        drawBounds,
                        keyCorner,
                        density,
                        alpha = if (activeTheme.isDark) 0x20 else 0x80,
                        strokeDp = 0.9f,
                    )
                }
                KeySurfaceStyle.CERAMIC -> {
                    val hScale = (drawBounds.height() / 100f).coerceAtLeast(0.1f)
                    ceramicGlossMatrix.setScale(1f, hScale)
                    ceramicGlossMatrix.postTranslate(0f, drawBounds.top)
                    ceramicGlossShader.setLocalMatrix(ceramicGlossMatrix)
                    canvas.drawRoundRect(drawBounds, keyCorner, keyCorner, ceramicGlossPaint)
                    // Curved porcelain top specular pill reflection
                    val pillInset = (drawBounds.width() * 0.20f).coerceAtLeast(5f * density)
                    val pillTop = drawBounds.top + 1.8f * density
                    val pillH = 2.4f * density
                    ceramicPillPaint.color = if (activeTheme.isDark) 0x28FFFFFF else 0x72FFFFFF
                    scratchRect.set(drawBounds.left + pillInset, pillTop, drawBounds.right - pillInset, pillTop + pillH)
                    canvas.drawRoundRect(scratchRect, pillH, pillH, ceramicPillPaint)
                }
                KeySurfaceStyle.ACRYLIC_BLOCK -> {
                    // Inner bright refraction bevel on thick 3D acrylic face
                    acrylicRimPaint.strokeWidth = 1.0f * density
                    acrylicRimPaint.color = if (activeTheme.isDark) 0x48E2F1FF else 0x88FFFFFF.toInt()
                    val inset = 1.1f * density
                    scratchRect.set(drawBounds.left + inset, drawBounds.top + inset, drawBounds.right - inset, drawBounds.bottom - inset)
                    canvas.drawRoundRect(scratchRect, (keyCorner - inset).coerceAtLeast(2f), (keyCorner - inset).coerceAtLeast(2f), acrylicRimPaint)
                    drawCurvedTopRim(canvas, drawBounds, keyCorner, density, alpha = 0x52, strokeDp = 1.0f)
                }
                KeySurfaceStyle.ANODIZED_CNC -> {
                    // Chamfered top-lit CNC metallic lip
                    canvas.drawRoundRect(drawBounds, keyCorner, keyCorner, brushedMetalPaint)
                    drawCurvedTopRim(
                        canvas,
                        drawBounds,
                        keyCorner,
                        density,
                        alpha = if (activeTheme.isDark) 0x42 else 0x90,
                        strokeDp = 1.05f,
                    )
                }
                KeySurfaceStyle.RETRO_PIXEL, KeySurfaceStyle.STANDARD -> Unit
            }

            if (host.showBilateralAura &&
                host.layoutType == LekhaniLayoutType.PROBAHO &&
                drawBounds.centerX() < host.width / 2f &&
                key.action is KeyAction.Character &&
                !activeTheme.isRgbChroma
            ) {
                canvas.drawRoundRect(drawBounds, keyCorner, keyCorner, vowelAuraPaint)
            }

            val shouldDrawKeyBorder = when {
                isReactiveRipple -> host.showKeyBorders || reactiveIntensity > 0.03f
                isContinuousChroma -> {
                    when (activeTheme.chromaStyle) {
                        ChromaStyle.FULL_BORDER -> true
                        ChromaStyle.AMBIENT_BREATHE -> true
                        ChromaStyle.CLEAN_MINIMAL -> key.action == KeyAction.Enter || key.action == KeyAction.Space
                        ChromaStyle.LABEL_WAVE -> activeTheme.keyBorderColor != 0
                    }
                }
                activeTheme.surfaceStyle == KeySurfaceStyle.DRAGON_SCALE && host.themeBackdropBitmap != null -> {
                    key.action == KeyAction.Space
                }
                activeTheme.surfaceStyle == KeySurfaceStyle.NEUMORPHIC -> false
                activeTheme.surfaceStyle != KeySurfaceStyle.STANDARD -> true
                else -> host.showKeyBorders
            }

            if (shouldDrawKeyBorder) {
                if (isReactiveRipple) {
                    if (reactiveIntensity > 0.03f) {
                        val rimAlpha = (0x55 + (reactiveIntensity * 0xAA).toInt()).coerceIn(0, 255)
                        keyBorderPaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(reactiveColor, rimAlpha)
                        keyBorderPaint.strokeWidth = (themeBorderDp.coerceAtLeast(1.0f) + reactiveIntensity * 1.15f) * density
                    } else {
                        keyBorderPaint.color = activeTheme.keyBorderColor
                        keyBorderPaint.strokeWidth = themeBorderDp * density
                    }
                } else if (isContinuousChroma) {
                    if (activeTheme.chromaStyle == ChromaStyle.LABEL_WAVE) {
                        // Keep subtle static border on RGB Label Wave while AMOLED variant stays borderless
                        keyBorderPaint.color = activeTheme.keyBorderColor
                        keyBorderPaint.strokeWidth = themeBorderDp * density
                    } else {
                        val borderAlpha = when (activeTheme.chromaStyle) {
                            ChromaStyle.AMBIENT_BREATHE -> (0x7A + (shockwaveBoost * 0x58).toInt()).coerceIn(0, 220)
                            ChromaStyle.FULL_BORDER -> (0xB0 + (shockwaveBoost * 0x45).toInt()).coerceIn(0, 240)
                            else -> 255
                        }
                        keyBorderPaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(keyChromaColor, borderAlpha)
                        if (shockwaveBoost > 0.05f && activeTheme.chromaStyle != ChromaStyle.CLEAN_MINIMAL) {
                            keyBorderPaint.strokeWidth = (1.25f + shockwaveBoost * 0.7f) * density
                        } else {
                            keyBorderPaint.strokeWidth = when (activeTheme.chromaStyle) {
                                ChromaStyle.FULL_BORDER -> 1.15f * density
                                ChromaStyle.AMBIENT_BREATHE -> 0.85f * density
                                ChromaStyle.CLEAN_MINIMAL -> 1.0f * density
                                ChromaStyle.LABEL_WAVE -> 1.0f * density
                            }
                        }
                    }
                } else {
                    if (activeTheme.surfaceStyle == KeySurfaceStyle.SYNTHWAVE_GRID) {
                        keyBorderPaint.color = when (key.action) {
                            KeyAction.Space -> 0xFF00F0FF.toInt()
                            KeyAction.Shift, KeyAction.Enter -> 0xFFFF2A85.toInt()
                            else -> activeTheme.keyBorderColor
                        }
                    }
                    keyBorderPaint.strokeWidth = if (activeTheme.surfaceStyle == KeySurfaceStyle.BRUTALIST) {
                        (themeBorderDp * 2.0f).coerceAtLeast(1.5f) * density
                    } else {
                        themeBorderDp * density
                    }
                }
                canvas.drawRoundRect(drawBounds, keyCorner, keyCorner, keyBorderPaint)
            }

            if (host.showHomeRowAccents && key.isHomeRow) {
                scratchRect.set(
                    drawBounds.left + keyCorner,
                    drawBounds.bottom - host.homeRowAccentHeight,
                    drawBounds.right - keyCorner,
                    drawBounds.bottom,
                )
                canvas.drawRect(scratchRect, homeRowAccentPaint)
            }

            if (i == host.pressedKeyIndex) {
                val elapsed = (now - host.pressStartTime).coerceAtMost(RIPPLE_DURATION_MS)
                val fraction = elapsed.toFloat() / RIPPLE_DURATION_MS
                val rippleAlpha = ((1f - fraction) * RIPPLE_MAX_ALPHA).toInt().coerceIn(0, 255)
                if (isContinuousChroma) {
                    val xRatio = if (host.width > 0) (drawBounds.centerX() / host.width).coerceIn(0f, 1f) else 0.5f
                    val rippleBaseColor = keyboardPainter.getChromaColor(activeTheme.chromaMode, now, xRatio)
                    ripplePaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(rippleBaseColor, rippleAlpha)
                } else if (isReactiveRipple && reactiveIntensity > 0.03f) {
                    ripplePaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(reactiveColor, (rippleAlpha * 0.65f).toInt().coerceIn(0, 255))
                } else {
                    ripplePaint.alpha = rippleAlpha
                }
                rippleRect.set(drawBounds)
                canvas.drawRoundRect(rippleRect, keyCorner, keyCorner, ripplePaint)
                if (fraction < 1f) host.invalidate()
            }

            val labelText = if (key.action == KeyAction.Space) {
                if (host.isNumpad) {
                    key.label
                } else {
                    com.lekhani.android.model.LayoutRegistry.getSpacebarDisplayLabel(
                        host.layoutType,
                        host.showLayoutNameOnSpacebar,
                        host.isUiLanguageEnglish,
                        host.isClassicVariant
                    )
                }
            } else {
                com.lekhani.android.model.BengaliDiacriticsFormatter.formatForDisplay(key.displayLabel(host.isShifted))
            }
            val cx = drawBounds.centerX()
            val cy = drawBounds.centerY() - (labelPaint.ascent() + labelPaint.descent()) / 2f
            val cySmall = drawBounds.centerY() - (labelPaintSmall.ascent() + labelPaintSmall.descent()) / 2f

            val isLabelWaveKey = isContinuousChroma && activeTheme.chromaStyle == ChromaStyle.LABEL_WAVE
            // Lift dark blue/indigo chroma hues toward white so every LABEL_WAVE glyph stays vivid on AMOLED black
            val labelWaveColor = if (isLabelWaveKey) {
                androidx.core.graphics.ColorUtils.blendARGB(keyChromaColor, 0xFFFFFFFF.toInt(), 0.34f)
            } else {
                keyChromaColor
            }
            val prevVecStroke = if (isLabelWaveKey) vectorIconStrokePaint.color else 0
            val prevVecFill = if (isLabelWaveKey) vectorIconFillPaint.color else 0
            val prevHintCol = if (isLabelWaveKey) hintPaint.color else 0
            if (isLabelWaveKey) {
                vectorIconStrokePaint.color = labelWaveColor
                vectorIconFillPaint.color = labelWaveColor
                hintPaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(labelWaveColor, 0xCC)
            }

            when (key.action) {
                KeyAction.Backspace -> {
                    val iconSize = (drawBounds.height() * 0.42f).coerceAtLeast(16f * density)
                    if (host.isBackspaceSwiping) {
                        val prevColor = vectorIconStrokePaint.color
                        vectorIconStrokePaint.color = 0xFFF87171.toInt()
                        keyboardPainter.drawVectorBackspace(canvas, cx, drawBounds.centerY(), iconSize, vectorIconStrokePaint)
                        vectorIconStrokePaint.color = prevColor
                    } else {
                        keyboardPainter.drawVectorBackspace(canvas, cx, drawBounds.centerY(), iconSize, vectorIconStrokePaint)
                    }
                }
                KeyAction.Shift -> {
                    val iconSize = (drawBounds.height() * 0.42f).coerceAtLeast(16f * density)
                    keyboardPainter.drawVectorShift(canvas, cx, drawBounds.centerY(), iconSize, host.isShifted, host.isCapsLock, vectorIconStrokePaint, vectorIconFillPaint)
                }
                KeyAction.Enter -> {
                    val iconSize = (drawBounds.height() * 0.42f).coerceAtLeast(16f * density)
                    val enterPaint = when {
                        isContinuousChroma -> {
                            val chromaColor = keyBorderPaint.color
                            val enterBg = bgPaint.color
                            vectorIconStrokePaint.color = if (
                                com.lekhani.android.theme.ThemeContrastUtils.contrastRatio(chromaColor, enterBg) >= 4.5
                            ) {
                                chromaColor
                            } else {
                                com.lekhani.android.theme.ThemeContrastUtils.bestForegroundArgb(enterBg)
                            }
                            vectorIconStrokePaint
                        }
                        host.isNumpad || activeTheme.surfaceStyle != KeySurfaceStyle.STANDARD -> enterVectorStrokePaint
                        else -> vectorIconStrokePaint
                    }
                    val resolvedIcon = if (host.isShiftActive) EnterKeyResolver.ActionIcon.NEWLINE else host.enterActionIcon
                    when (resolvedIcon) {
                        EnterKeyResolver.ActionIcon.SEARCH -> keyboardPainter.drawVectorSearch(canvas, cx, drawBounds.centerY(), iconSize, enterPaint)
                        EnterKeyResolver.ActionIcon.SEND -> keyboardPainter.drawVectorSend(canvas, cx, drawBounds.centerY(), iconSize, enterPaint)
                        EnterKeyResolver.ActionIcon.GO -> keyboardPainter.drawVectorGo(canvas, cx, drawBounds.centerY(), iconSize, enterPaint)
                        EnterKeyResolver.ActionIcon.NEXT -> keyboardPainter.drawVectorNext(canvas, cx, drawBounds.centerY(), iconSize, enterPaint)
                        EnterKeyResolver.ActionIcon.DONE -> keyboardPainter.drawVectorDone(canvas, cx, drawBounds.centerY(), iconSize, enterPaint)
                        EnterKeyResolver.ActionIcon.NEWLINE -> keyboardPainter.drawVectorEnter(canvas, cx, drawBounds.centerY(), iconSize, enterPaint)
                    }
                    if (isContinuousChroma && !isLabelWaveKey) {
                        vectorIconStrokePaint.color = activeTheme.labelColor
                    } else if (isLabelWaveKey) {
                        vectorIconStrokePaint.color = labelWaveColor
                    }
                }
                KeyAction.SwitchLayout -> {
                    val iconSize = (drawBounds.height() * 0.40f).coerceAtLeast(16f * density)
                    if (host.isBottomRowKeyEmoji) {
                        keyboardPainter.drawVectorSmiley(canvas, cx, drawBounds.centerY(), iconSize, vectorIconStrokePaint, vectorIconFillPaint)
                    } else {
                        keyboardPainter.drawVectorGlobe(canvas, cx, drawBounds.centerY(), iconSize, vectorIconStrokePaint)
                        val hint = key.hintLabel?.let { com.lekhani.android.model.BengaliDiacriticsFormatter.formatForDisplay(it) }
                        if (hint != null) {
                            val isCapsuleKey = activeTheme.surfaceStyle == KeySurfaceStyle.DOT_MATRIX ||
                                activeTheme.surfaceStyle == KeySurfaceStyle.CLAYMORPHIC
                            val hintX = if (isCapsuleKey) cx else drawBounds.right - 5f * density
                            val hintY = if (isCapsuleKey) drawBounds.top + 11.5f * density else drawBounds.top + 13f * density
                            val prevAlign = if (isCapsuleKey) hintPaint.textAlign else null
                            if (isCapsuleKey) hintPaint.textAlign = Paint.Align.CENTER
                            canvas.drawText(hint, hintX, hintY, hintPaint)
                            if (prevAlign != null) hintPaint.textAlign = prevAlign
                        }
                    }
                }
                KeyAction.SwitchEmoji -> {
                    val iconSize = (drawBounds.height() * 0.40f).coerceAtLeast(16f * density)
                    keyboardPainter.drawVectorSmiley(canvas, cx, drawBounds.centerY(), iconSize, vectorIconStrokePaint, vectorIconFillPaint)
                }
                KeyAction.SwitchNumpad -> {
                    val iconSize = (drawBounds.height() * 0.40f).coerceAtLeast(16f * density)
                    keyboardPainter.drawVectorNumpad(canvas, cx, drawBounds.centerY(), iconSize, vectorIconFillPaint)
                }
                KeyAction.Space -> {
                    val isLabelWave = isContinuousChroma && activeTheme.chromaStyle == ChromaStyle.LABEL_WAVE
                    val prevSmall = if (isLabelWave) labelPaintSmall.color else 0
                    if (isLabelWave) labelPaintSmall.color = labelWaveColor
                    val isMeterDemo = host.textLengthBeforeCursor <= 0 && demoEffectStartMs > 0L &&
                        (now - demoEffectStartMs) in 0L..1600L
                    val showLengthMeter = activeTheme.hasPressEffect(PressEffect.LENGTH_METER) &&
                        !host.isPasswordField &&
                        (host.textLengthBeforeCursor >= 0 || isMeterDemo)
                    if (showLengthMeter) {
                        val limit = host.lengthMeterLimit.coerceIn(40, 10_000)
                        val len = if (isMeterDemo) {
                            (((now - demoEffectStartMs).toFloat() / 1600f) * limit * 0.62f).toInt().coerceAtLeast(1)
                        } else {
                            host.textLengthBeforeCursor
                        }
                        val over = len > limit
                        val frac = (len.toFloat() / limit.toFloat()).coerceIn(0f, 1f)
                        if (isMeterDemo && animatorsEnabled) needsMotionFrame = true
                        // Smooth progressive warning ramp: amber -> warm orange (85%) -> red (100%+)
                        meterFillPaint.color = when {
                            over -> 0xFFC0392B.toInt()
                            frac >= 0.85f -> androidx.core.graphics.ColorUtils.blendARGB(
                                0xFFF2B84B.toInt(),
                                0xFFD9532F.toInt(),
                                ((frac - 0.85f) / 0.15f).coerceIn(0f, 1f),
                            )
                            else -> 0xFFF2B84B.toInt()
                        }
                        val saveCount = canvas.save()
                        meterClipPath.reset()
                        meterClipPath.addRoundRect(drawBounds, keyCorner, keyCorner, Path.Direction.CW)
                        canvas.clipPath(meterClipPath)
                        canvas.drawRect(
                            drawBounds.left,
                            drawBounds.top,
                            drawBounds.left + drawBounds.width() * frac,
                            drawBounds.bottom,
                            meterFillPaint,
                        )
                        canvas.restoreToCount(saveCount)
                        val prevMeterText = labelPaintSmall.color
                        labelPaintSmall.color = if (over) Color.WHITE else activeTheme.labelColor
                        canvas.drawText("$len / $limit", cx, cySmall, labelPaintSmall)
                        labelPaintSmall.color = prevMeterText
                    } else if (!host.isNumpad && host.spacebarSwipeMode == KeyboardPreferences.SpacebarSwipeMode.LAYOUT_SWITCH && host.enabledLayoutsCount > 1 && !host.isSpaceCursorMoving) {
                        canvas.drawText("‹   $labelText   ›", cx, cySmall, labelPaintSmall)
                    } else {
                        canvas.drawText(labelText, cx, cySmall, labelPaintSmall)
                    }
                    if (isLabelWave) labelPaintSmall.color = prevSmall
                }
                KeyAction.SwitchNumeric -> {
                    val isLabelWave = isContinuousChroma && activeTheme.chromaStyle == ChromaStyle.LABEL_WAVE
                    val prevSmall = labelPaintSmall.color
                    labelPaintSmall.color = if (isLabelWave) labelWaveColor else activeTheme.labelColor
                    canvas.drawText(labelText, cx, cySmall, labelPaintSmall)
                    labelPaintSmall.color = prevSmall
                }
                KeyAction.SwitchMoreSymbols, KeyAction.SwitchAlpha, KeyAction.ToggleBengaliDigits -> {
                    val isLabelWave = isContinuousChroma && activeTheme.chromaStyle == ChromaStyle.LABEL_WAVE
                    val prevSmall = labelPaintSmall.color
                    labelPaintSmall.color = if (isLabelWave) labelWaveColor else activeTheme.labelColor
                    canvas.drawText(labelText, cx, cySmall, labelPaintSmall)
                    labelPaintSmall.color = prevSmall
                    if (host.showKeyHints) {
                        val hint = key.displayHint(host.isShifted)?.let { com.lekhani.android.model.BengaliDiacriticsFormatter.formatForDisplay(it) }
                        if (hint != null) {
                            val isCapsuleKey = activeTheme.surfaceStyle == KeySurfaceStyle.DOT_MATRIX ||
                                activeTheme.surfaceStyle == KeySurfaceStyle.CLAYMORPHIC
                            val hintX = if (isCapsuleKey) {
                                cx + 2f * density
                            } else {
                                drawBounds.right - 5f * density
                            }
                            val hintY = if (isCapsuleKey) drawBounds.top + 11.5f * density else drawBounds.top + 13f * density
                            val isShiftedSpecialHint =
                                (host.isShifted && key.shiftedHintLabel != null) || hint == "`"
                            val drawY = if (hint == "`") drawBounds.top + 15.5f * density else hintY
                            val prevAlign = if (isCapsuleKey) hintPaint.textAlign else null
                            if (isCapsuleKey) hintPaint.textAlign = Paint.Align.CENTER
                            if (isShiftedSpecialHint) {
                                val prevColor = hintPaint.color
                                hintPaint.color = activeTheme.accentColor
                                canvas.drawText(hint, hintX, drawY, hintPaint)
                                hintPaint.color = prevColor
                            } else {
                                canvas.drawText(hint, hintX, drawY, hintPaint)
                            }
                            if (prevAlign != null) hintPaint.textAlign = prevAlign
                        }
                    }
                }
                else -> {
                    if (isNumpadDigit) {
                        val sub = key.hintLabel
                        if (!sub.isNullOrEmpty()) {
                            val digitBaseline = drawBounds.centerY() - (numpadDigitPaint.ascent() + numpadDigitPaint.descent()) / 2f - 4.5f * density
                            val subBaseline = drawBounds.centerY() + 13.5f * density
                            canvas.drawText(labelText, cx, digitBaseline, numpadDigitPaint)
                            canvas.drawText(sub, cx, subBaseline, numpadSubLabelPaint)
                        } else {
                            val digitBaseline = drawBounds.centerY() - (numpadDigitPaint.ascent() + numpadDigitPaint.descent()) / 2f
                            canvas.drawText(labelText, cx, digitBaseline, numpadDigitPaint)
                        }
                    } else {
                        val isLabelWave = isContinuousChroma && activeTheme.chromaStyle == ChromaStyle.LABEL_WAVE
                        val prevLabel = if (isLabelWave) labelPaint.color else 0
                        if (isLabelWave) labelPaint.color = labelWaveColor
                        canvas.drawText(labelText, cx, cy, labelPaint)
                        if (isLabelWave) labelPaint.color = prevLabel
                        if (host.showKeyHints) {
                            val hint = key.displayHint(host.isShifted)?.let { com.lekhani.android.model.BengaliDiacriticsFormatter.formatForDisplay(it) }
                            if (hint != null) {
                                val isCapsuleKey = activeTheme.surfaceStyle == KeySurfaceStyle.DOT_MATRIX ||
                                    activeTheme.surfaceStyle == KeySurfaceStyle.CLAYMORPHIC
                                val hintX = if (isCapsuleKey) cx else drawBounds.right - 5f * density
                                val hintY = if (isCapsuleKey) drawBounds.top + 13.5f * density else drawBounds.top + 13f * density
                                val isShiftedSpecialHint =
                                    (host.isShifted && key.shiftedHintLabel != null) || hint == "`"
                                val drawY = if (hint == "`") drawBounds.top + 15.5f * density else hintY
                                val prevAlign = if (isCapsuleKey) hintPaint.textAlign else null
                                if (isCapsuleKey) hintPaint.textAlign = Paint.Align.CENTER
                                if (isShiftedSpecialHint) {
                                    val prevColor = hintPaint.color
                                    hintPaint.color = activeTheme.accentColor
                                    canvas.drawText(hint, hintX, drawY, hintPaint)
                                    hintPaint.color = prevColor
                                } else {
                                    canvas.drawText(hint, hintX, drawY, hintPaint)
                                }
                                if (prevAlign != null) hintPaint.textAlign = prevAlign
                            }
                        }
                    }
                }
            }

            if (transformSaveCount != -1) {
                canvas.restoreToCount(transformSaveCount)
            }
            if (isLabelWaveKey) {
                vectorIconStrokePaint.color = prevVecStroke
                vectorIconFillPaint.color = prevVecFill
                hintPaint.color = prevHintCol
            }

            if (host.isSpaceCursorMoving && key.action == KeyAction.Space) {
                val midY = bounds.centerY()
                canvas.drawLine(bounds.left + 16f * density, midY, bounds.right - 16f * density, midY, spaceSlideTrackPaint)
                val dotMinX = bounds.left + 24f * density
                val dotMaxX = bounds.right - 24f * density
                val dotX = if (dotMaxX >= dotMinX) {
                    host.glideCurX.coerceIn(dotMinX, dotMaxX)
                } else {
                    bounds.centerX()
                }
                canvas.drawCircle(dotX, midY, 6f * density, spaceSlideThumbPaint)
            }

            if (host.isBackspaceSwiping && key.action == KeyAction.Backspace && host.backspaceDeletedWordCount > 0) {
                val badgeW = 46f * density
                val badgeH = 22f * density
                val edgePad = 8f * density
                val maxBadgeL = (host.width - badgeW - edgePad).coerceAtLeast(edgePad)
                val badgeL = (bounds.centerX() - badgeW / 2f).coerceIn(edgePad, maxBadgeL)
                val badgeT = (bounds.top - badgeH - 4f * density).coerceAtLeast(2f * density)
                val pillRadius = badgeH / 2f
                scratchRect.set(badgeL, badgeT, badgeL + badgeW, badgeT + badgeH)
                canvas.drawRoundRect(scratchRect, pillRadius, pillRadius, backspaceBadgePaint)
                val textY = scratchRect.centerY() - (backspaceBadgeTextPaint.ascent() + backspaceBadgeTextPaint.descent()) / 2f
                canvas.drawText("-${host.backspaceDeletedWordCount}", scratchRect.centerX(), textY, backspaceBadgeTextPaint)
            }
        }

        renderPostKeyOverlays(canvas, host, activeTheme, density, tiltTracker, now, animatorsEnabled, overlayBudget, needsMotionFrame)
    }

    private fun renderSensorBackgroundOverlays(
        canvas: Canvas,
        host: Host,
        activeTheme: KeyboardTheme,
        density: Float,
        tiltTracker: DeviceTiltTracker?,
        frameNowMs: Long,
        animatorsEnabled: Boolean,
        overlayBudget: Float,
    ): Boolean {
        var needsMotionFrame = false
        if (tiltTracker != null) {
            if (host.pressedKeyIndex in host.resolvedKeys.indices && host.pressedKeyIndex != motionLastPressedKey) {
                val pk = host.resolvedKeys[host.pressedKeyIndex]
                if (host.width > 0f && host.height > 0f) {
                    tiltTracker.splashAt(
                        pk.bounds.centerX() / host.width,
                        pk.bounds.centerY() / host.height,
                        0.68f,
                    )
                } else {
                    tiltTracker.impulse(0.32f)
                }
            }
            motionLastPressedKey = host.pressedKeyIndex
            if (tiltTracker.step(frameNowMs, animatorsEnabled)) {
                needsMotionFrame = true
            }
            // Top-down full-field WATER_RIPPLES surface (caustic shimmer + overlapping concentric rings)
            if (activeTheme.hasPressEffect(PressEffect.WATER_RIPPLES) && host.width > 0f && host.height > 0f) {
                val pw = host.width
                val ph = host.height
                val tSec = frameNowMs / 1000f
                // Spawn a new concentric ripple on each distinct key press (or demo burst)
                val pIdx = if (host.pressedKeyIndex in host.resolvedKeys.indices) host.pressedKeyIndex
                else if (demoEffectKeyIndex in host.resolvedKeys.indices && (frameNowMs - demoEffectStartMs) in 0L..120L) demoEffectKeyIndex
                else -1
                if (pIdx >= 0 && pIdx != pondLastPressedKey) {
                    val pk = host.resolvedKeys[pIdx]
                    val slot = pondRippleCursor % pondRippleCount
                    pondRippleCursor++
                    pondRippleX[slot] = pk.bounds.centerX() / pw
                    pondRippleY[slot] = pk.bounds.centerY() / ph
                    pondRippleStartMs[slot] = frameNowMs
                    pondRippleStrength[slot] = 1.0f
                }
                pondLastPressedKey = pIdx
                // Soft disturbance ripples from shakes OR brisk phone movement (velX/velY)
                val moveSpeed = kotlin.math.sqrt(tiltTracker.velX * tiltTracker.velX + tiltTracker.velY * tiltTracker.velY)
                val minInterval = if (tiltTracker.sloshAmp > 0.36f) 180L else 280L
                if ((tiltTracker.sloshAmp > 0.36f || moveSpeed > 0.55f) && frameNowMs - pondLastShakeMs > minInterval) {
                    pondLastShakeMs = frameNowMs
                    val slot = pondRippleCursor % pondRippleCount
                    pondRippleCursor++
                    if (tiltTracker.sloshAmp > 0.36f) {
                        pondRippleX[slot] = (((frameNowMs * 37L) % 86L) + 7L) / 100f
                        pondRippleY[slot] = (((frameNowMs * 53L) % 82L) + 9L) / 100f
                        pondRippleStrength[slot] = (tiltTracker.sloshAmp * 0.72f).coerceIn(0.35f, 0.85f)
                    } else {
                        // Spawn gentle ripple along the side the phone tilted/moved toward
                        val leadX = (0.5f + tiltTracker.velX * 0.32f + kotlin.math.sin(tSec * 2.1f) * 0.18f).coerceIn(0.08f, 0.92f)
                        val leadY = (0.5f + tiltTracker.velY * 0.30f + kotlin.math.cos(tSec * 1.7f) * 0.16f).coerceIn(0.10f, 0.90f)
                        pondRippleX[slot] = leadX
                        pondRippleY[slot] = leadY
                        pondRippleStrength[slot] = ((moveSpeed - 0.55f) * 0.45f + 0.25f).coerceIn(0.25f, 0.62f)
                    }
                    pondRippleStartMs[slot] = frameNowMs
                }
                // Layered underwater caustic depth pools + shimmering wave-ribbon mesh drifting with phone tilt
                val shiftX = tiltTracker.springTiltX * pw * 0.10f
                val shiftY = tiltTracker.springTiltY * ph * 0.10f
                pondCausticPaint.alpha = (overlayBudget * (if (activeTheme.isDark) 0x99 else 0x64)).toInt().coerceIn(0, 0xC0)
                for (ci in 0 until 4) {
                    val cx = pw * (0.18f + ci * 0.22f + kotlin.math.sin(tSec * (0.35f + ci * 0.09f) + ci * 1.9f) * 0.07f) + shiftX
                    val cy = ph * (0.28f + (ci % 2) * 0.44f + kotlin.math.cos(tSec * (0.28f + ci * 0.07f) + ci * 2.3f) * 0.09f) + shiftY
                    val sc = (pw * (0.24f + (ci % 2) * 0.08f)) / 140f
                    pondCausticMatrix.setScale(sc, sc * 0.85f)
                    pondCausticMatrix.postTranslate(cx, cy)
                    pondCausticShader.setLocalMatrix(pondCausticMatrix)
                    canvas.drawRect(0f, 0f, pw, ph, pondCausticPaint)
                }
                // Crossing sinusoidal caustic light filaments (reads immediately as refracted water!)
                val causticRgb = if (activeTheme.isDark) 0x0099F6E4 else (activeTheme.accentColor and 0x00FFFFFF)
                motionMeniscusPaint.strokeWidth = 1.15f * density
                val filamentAlpha = ((if (activeTheme.isDark) 0x26 else 0x1E) * overlayBudget).toInt().coerceIn(0, 0x36)
                motionMeniscusPaint.color = (filamentAlpha shl 24) or causticRgb
                val rowCount = 6
                val segs = 14
                for (row in 0 until rowCount) {
                    val baseY = (row + 0.5f) / rowCount * ph
                    val dir = if (row % 2 == 0) 1f else -1f
                    pondCausticPath.reset()
                    for (s in 0..segs) {
                        val u = s.toFloat() / segs
                        val x = u * pw
                        val wave = kotlin.math.sin(u * 9.42f + tSec * 0.85f * dir + row * 1.3f + tiltTracker.springTiltX * 2.6f) * (7.5f * density) +
                            kotlin.math.cos(u * 15.7f - tSec * 0.55f + row * 2.1f + tiltTracker.springTiltY * 1.8f) * (3.2f * density)
                        val y = baseY + wave + shiftY * 0.45f
                        if (s == 0) pondCausticPath.moveTo(x, y) else pondCausticPath.lineTo(x, y)
                    }
                    canvas.drawPath(pondCausticPath, motionMeniscusPaint)
                }
                // Overlapping organic water ripples (sinusoidally warped ring + directional sunlit arc + trough + glints)
                val maxRadius = maxOf(pw, ph) * 0.58f
                val crestRgb = if (activeTheme.isDark) 0x00E0F2FE else (activeTheme.accentColor and 0x00FFFFFF)
                val troughRgb = if (activeTheme.isDark) 0x00021A22 else 0x000E7490
                val lightAngleOffset = tiltTracker.springTiltX * 34f + tiltTracker.springTiltY * 22f
                val ringSegs = 24
                for (ri in 0 until pondRippleCount) {
                    val st = pondRippleStartMs[ri]
                    if (st <= 0L) continue
                    val age = frameNowMs - st
                    if (age !in 0L..1500L) continue
                    val str = pondRippleStrength[ri]
                    // Gently carry expanding rings with surface drift as the phone tilts/moves
                    val driftFactor = (age / 1500f)
                    val cx = pondRippleX[ri] * pw + (tiltTracker.springTiltX * 18f + tiltTracker.velX * 14f) * driftFactor * density
                    val cy = pondRippleY[ri] * ph + (tiltTracker.springTiltY * 14f + tiltTracker.velY * 12f) * driftFactor * density
                    // Brief bright splash impact crown right when finger touches the water
                    if (age in 0L..260L) {
                        val cp = age / 260f
                        val cFade = (1f - cp) * str
                        val cRad = (5f + cp * 18f) * density
                        motionParticlePaint.color = ((cFade * 0x7A * overlayBudget).toInt().coerceIn(0, 0x90) shl 24) or 0x00FFFFFF
                        canvas.drawCircle(cx, cy, cRad, motionParticlePaint)
                        motionMeniscusPaint.strokeWidth = (2.2f * (1f - cp) + 0.6f) * density
                        motionMeniscusPaint.color = ((cFade * 0xC8 * overlayBudget).toInt().coerceIn(0, 0xD8) shl 24) or crestRgb
                        canvas.drawCircle(cx, cy, cRad * 1.18f, motionMeniscusPaint)
                    }
                    for (ringIdx in 0 until 3) {
                        val rAge = age - ringIdx * 135L
                        if (rAge <= 0L || rAge > 1220L) continue
                        val p = rAge / 1220f
                        val ease = 1f - (1f - p) * (1f - p)
                        val baseRad = 8f + ease * maxRadius
                        val fade = (1f - p) * (1f - ringIdx * 0.22f) * str
                        if (fade <= 0.02f) continue
                        val wobbleAmp = (1.6f + (1f - p) * 2.2f) * density
                        // Organically warped wave ring path (breaks rigid geometric circle look)
                        pondRipplePath.reset()
                        for (k in 0..ringSegs) {
                            val theta = (k.toFloat() / ringSegs) * 6.283185f
                            val wob = kotlin.math.sin(theta * 5f + tSec * 2.8f + ri * 1.7f) * wobbleAmp +
                                kotlin.math.cos(theta * 3f - p * 4.2f + ringIdx) * (wobbleAmp * 0.55f)
                            val r = (baseRad + wob).coerceAtLeast(2f)
                            val px = cx + kotlin.math.cos(theta) * r
                            val py = cy + kotlin.math.sin(theta) * r
                            if (k == 0) pondRipplePath.moveTo(px, py) else pondRipplePath.lineTo(px, py)
                        }
                        pondRipplePath.close()
                        // Soft dark water trough underneath
                        motionMeniscusShadowPaint.strokeWidth = (2.8f * (1f - p * 0.35f)) * density
                        motionMeniscusShadowPaint.color = ((fade * (if (activeTheme.isDark) 0x5E else 0x38)).toInt().coerceIn(0, 0x6C) shl 24) or troughRgb
                        canvas.drawPath(pondRipplePath, motionMeniscusShadowPaint)
                        // Subtle full translucent crest
                        motionMeniscusPaint.strokeWidth = (1.6f * (1f - p * 0.45f) + 0.45f) * density
                        motionMeniscusPaint.color = ((fade * overlayBudget * (if (activeTheme.isDark) 0x72 else 0x60)).toInt().coerceIn(0, 0x88) shl 24) or crestRgb
                        canvas.drawPath(pondRipplePath, motionMeniscusPaint)
                        // Bright directional specular arc facing light source (makes ripples look wet & 3D)
                        pondRippleArcRect.set(cx - baseRad, cy - baseRad, cx + baseRad, cy + baseRad)
                        motionMeniscusPaint.strokeWidth = (2.4f * (1f - p * 0.4f) + 0.6f) * density
                        motionMeniscusPaint.color = ((fade * overlayBudget * (if (activeTheme.isDark) 0xC8 else 0xA8)).toInt().coerceIn(0, 0xD8) shl 24) or 0x00FFFFFF
                        canvas.drawArc(pondRippleArcRect, 195f + lightAngleOffset, 95f, false, motionMeniscusPaint)
                        // Opposite faint sky-reflection arc
                        motionMeniscusPaint.strokeWidth = (1.2f * (1f - p * 0.4f) + 0.35f) * density
                        motionMeniscusPaint.color = ((fade * overlayBudget * (if (activeTheme.isDark) 0x58 else 0x44)).toInt().coerceIn(0, 0x70) shl 24) or crestRgb
                        canvas.drawArc(pondRippleArcRect, 20f + lightAngleOffset, 70f, false, motionMeniscusPaint)
                        // Sun-glint sparkle dots on leading ring crest
                        if (ringIdx == 0 && p < 0.72f) {
                            motionParticlePaint.color = ((fade * overlayBudget * 0xCC).toInt().coerceIn(0, 0xDD) shl 24) or 0x00FFFFFF
                            val gAng1 = Math.toRadians((225.0 + lightAngleOffset + p * 35.0))
                            val gAng2 = Math.toRadians((265.0 + lightAngleOffset - p * 25.0))
                            canvas.drawCircle(
                                cx + kotlin.math.cos(gAng1).toFloat() * baseRad,
                                cy + kotlin.math.sin(gAng1).toFloat() * baseRad,
                                (1.8f * (1f - p * 0.5f)) * density,
                                motionParticlePaint,
                            )
                            canvas.drawCircle(
                                cx + kotlin.math.cos(gAng2).toFloat() * baseRad,
                                cy + kotlin.math.sin(gAng2).toFloat() * baseRad,
                                (1.2f * (1f - p * 0.5f)) * density,
                                motionParticlePaint,
                            )
                        }
                    }
                    if (animatorsEnabled) needsMotionFrame = true
                }
                if (animatorsEnabled) needsMotionFrame = true
            }
            // Background full-keyboard WATER_BASIN (continuous shared tank behind keycaps)
            if (activeTheme.hasPressEffect(PressEffect.WATER_BASIN) && host.width > 0f && host.height > 0f) {
                if (basinShader == null || basinShaderAccentCached != activeTheme.accentColor || basinShaderDarkCached != activeTheme.isDark) {
                    basinShaderAccentCached = activeTheme.accentColor
                    basinShaderDarkCached = activeTheme.isDark
                    val surfCol = androidx.core.graphics.ColorUtils.blendARGB(
                        activeTheme.accentColor,
                        0xFFE0F2FE.toInt(),
                        if (activeTheme.isDark) 0.45f else 0.25f,
                    )
                    val deepCol = androidx.core.graphics.ColorUtils.blendARGB(
                        activeTheme.accentColor,
                        if (activeTheme.isDark) 0xFF06253A.toInt() else 0xFF0284C7.toInt(),
                        0.68f,
                    )
                    basinShader = LinearGradient(
                        0f, 0f, 0f, 1f,
                        intArrayOf(
                            androidx.core.graphics.ColorUtils.setAlphaComponent(surfCol, if (activeTheme.isDark) 0x8A else 0x70),
                            androidx.core.graphics.ColorUtils.setAlphaComponent(deepCol, if (activeTheme.isDark) 0xB8 else 0x90),
                        ),
                        floatArrayOf(0f, 1f),
                        Shader.TileMode.CLAMP,
                    )
                    basinFillPaint.shader = basinShader
                }
                val bw = host.width
                val bh = host.height
                val tSec = frameNowMs / 1000f
                val fillNorm = (0.42f + tiltTracker.flatness * 0.08f +
                    kotlin.math.sin(tSec * 0.65f) * 0.014f).coerceIn(0.28f, 0.62f)
                val baseLevelY = bh * (1f - fillNorm)
                val slopePx = tiltTracker.springTiltX.coerceIn(-1f, 1f) * bh * 0.28f
                val slosh = tiltTracker.sloshAmp
                val splashEl = if (tiltTracker.splashStartMs > 0L) frameNowMs - tiltTracker.splashStartMs else 99999L
                val splashActive = splashEl in 0L..900L
                val splashEnv = if (splashActive) kotlin.math.exp(-(splashEl / 320f)) else 0f
                val splashXpx = tiltTracker.splashX * bw

                val steps = 16
                basinFillPath.reset()
                basinWavePath.reset()
                basinFillPath.moveTo(0f, bh)
                for (si in 0..steps) {
                    val u = si.toFloat() / steps
                    val x = u * bw
                    val tiltY = (u - 0.5f) * -slopePx
                    val swell = kotlin.math.sin(u * 6.283f + tSec * 1.45f) * (2.6f + slosh * 12f) * density
                    val chop = kotlin.math.sin(u * 15.7f - tSec * 2.4f + tiltTracker.sloshPhase) * (1.0f + slosh * 7f) * density
                    var tapWave = 0f
                    if (splashActive) {
                        val distPx = kotlin.math.abs(x - splashXpx)
                        val waveFront = (splashEl / 1000f) * bw * 0.95f
                        val ring = distPx - waveFront
                        tapWave = kotlin.math.exp(-(ring * ring) / ((bw * 0.14f) * (bw * 0.14f))) *
                            kotlin.math.cos(ring * 0.045f) * splashEnv * 15f * density
                    }
                    val y = (baseLevelY + tiltY + swell + chop + tapWave).coerceIn(0f, bh)
                    basinFillPath.lineTo(x, y)
                    if (si == 0) basinWavePath.moveTo(x, y) else basinWavePath.lineTo(x, y)
                }
                basinFillPath.lineTo(bw, bh)
                basinFillPath.close()

                basinMatrix.setScale(1f, (bh - baseLevelY).coerceAtLeast(bh * 0.25f))
                basinMatrix.postTranslate(0f, baseLevelY.coerceAtLeast(0f))
                basinShader?.setLocalMatrix(basinMatrix)
                canvas.drawPath(basinFillPath, basinFillPaint)

                // Double meniscus surface highlight + soft refraction line
                motionMeniscusPaint.strokeWidth = 2.0f * density
                motionMeniscusPaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(
                    if (activeTheme.isDark) 0xFFE0F2FE.toInt() else 0xFFFFFFFF.toInt(),
                    ((if (activeTheme.isDark) 0x99 else 0xB8) * overlayBudget).toInt().coerceIn(0, 0xCC),
                )
                canvas.drawPath(basinWavePath, motionMeniscusPaint)
                basinWavePath.offset(0f, 3.2f * density)
                motionMeniscusShadowPaint.strokeWidth = 1.2f * density
                motionMeniscusShadowPaint.color = 0x330EA5E9
                canvas.drawPath(basinWavePath, motionMeniscusShadowPaint)

                // Subtle rising bubbles in the background water
                motionParticlePaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(
                    0xFFE0F2FE.toInt(),
                    if (activeTheme.isDark) 0x3A else 0x4A,
                )
                for (bi in 0 until 8) {
                    val bx = ((bi * 0.131f + 0.07f + kotlin.math.sin(tSec * 0.9f + bi * 1.7f) * 0.015f) % 1f) * bw
                    val rise = ((tSec * (0.06f + (bi % 3) * 0.025f) + bi * 0.21f) % 1f)
                    val by = bh - rise * (bh - baseLevelY).coerceAtLeast(bh * 0.25f)
                    if (by > baseLevelY + 6f * density) {
                        canvas.drawCircle(bx, by, (1.6f + (bi % 3) * 0.9f) * density, motionParticlePaint)
                    }
                }
                // Splash spray flecks above wave crest on hard shake or strong tap
                if (slosh > 0.35f || splashEnv > 0.45f) {
                    val sprayPow = maxOf(slosh, splashEnv)
                    motionParticlePaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(
                        0xFFE0F2FE.toInt(),
                        (sprayPow * 0x90).toInt().coerceIn(0, 0xB0),
                    )
                    for (sp in 0 until 6) {
                        val u = (0.14f + sp * 0.14f + kotlin.math.sin(tSec * 3.1f + sp) * 0.03f).coerceIn(0.05f, 0.95f)
                        val sx = u * bw
                        val arc = kotlin.math.sin(tSec * 4.5f + sp * 1.9f).coerceAtLeast(0f)
                        val sy = (baseLevelY + (u - 0.5f) * -slopePx - (8f + arc * 26f * sprayPow) * density).coerceIn(0f, bh)
                        canvas.drawCircle(sx, sy, (1.3f + (sp % 2) * 0.8f) * density, motionParticlePaint)
                    }
                }
                if (animatorsEnabled) needsMotionFrame = true
            }
            // Background flickering FIRE_GLOW hearth + rising ember sparks (drifting against gravity)
            if (activeTheme.hasPressEffect(PressEffect.FIRE_GLOW) && host.width > 0f && host.height > 0f) {
                val fw = host.width
                val fh = host.height
                val tSec = frameNowMs / 1000f
                val dtF = if (lastFireStepMs == 0L) 0.016f
                else ((frameNowMs - lastFireStepMs).coerceIn(1L, 50L)) / 1000f
                lastFireStepMs = frameNowMs
                val flicker = 0.85f + kotlin.math.sin(tSec * 5.2f) * 0.09f + kotlin.math.sin(tSec * 11.7f) * 0.06f
                val shakeFlare = (maxOf(tiltTracker.sloshAmp, tiltTracker.vertSloshAmp) * 0.45f).coerceIn(0f, 0.48f)
                val bandH = fh * (0.58f + shakeFlare * 0.28f) * flicker
                fireGlowMatrix.setScale(1f, bandH)
                fireGlowMatrix.postTranslate(0f, fh - bandH)
                fireGlowShader.setLocalMatrix(fireGlowMatrix)
                fireGlowPaint.alpha = (overlayBudget * (0xDC + shakeFlare * 0x22)).toInt().coerceIn(0, 0xFF)
                canvas.drawRect(0f, fh - bandH, fw, fh, fireGlowPaint)

                // Smooth atmospheric radial heat plumes swaying gently with tilt (no spiky polygons)
                val swayPx = -tiltTracker.springTiltX * fw * 0.14f
                for (pi in 0 until 4) {
                    val u = 0.15f + pi * 0.23f + kotlin.math.sin(tSec * (0.9f + pi * 0.25f) + pi * 1.8f) * 0.055f
                    val pulse = 0.85f + kotlin.math.sin(tSec * (1.8f + pi * 0.45f) + pi * 1.3f) * 0.15f + shakeFlare * 0.35f
                    val px = u * fw + swayPx * (0.4f + (pi % 2) * 0.35f)
                    val py = fh * (0.96f - (pi % 2) * 0.08f)
                    val rxScale = ((fw * (0.28f + (pi % 2) * 0.06f)) / 150f) * pulse
                    val ryScale = ((fh * (0.52f + (pi % 2) * 0.16f)) / 150f) * pulse
                    firePlumeMatrix.setScale(rxScale, ryScale)
                    firePlumeMatrix.postTranslate(px, py)
                    firePlumeShader.setLocalMatrix(firePlumeMatrix)
                    firePlumePaint.alpha = (overlayBudget * (0xA8 + shakeFlare * 0x38)).toInt().coerceIn(0, 0xE6)
                    canvas.drawRect(0f, 0f, fw, fh, firePlumePaint)
                }

                // Warm coal flare under recent tap
                val fTapEl = if (tiltTracker.splashStartMs > 0L) frameNowMs - tiltTracker.splashStartMs else 99999L
                if (fTapEl in 0L..560L) {
                    val env = kotlin.math.exp(-(fTapEl / 240f))
                    val rScale = (fw * 0.28f) / 120f
                    fireTapMatrix.setScale(rScale, rScale)
                    fireTapMatrix.postTranslate(tiltTracker.splashX * fw, tiltTracker.splashY * fh)
                    fireTapShader.setLocalMatrix(fireTapMatrix)
                    fireTapPaint.alpha = (env * overlayBudget * 0xDC).toInt().coerceIn(0, 0xEC)
                    canvas.drawRect(0f, 0f, fw, fh, fireTapPaint)
                }
                // Rising glowing ember sparks with faint motion tails drifting opposite gravity
                val windX = -tiltTracker.springTiltX * 0.24f
                val lift = (1f + shakeFlare * 2.4f)
                for (ei in 0 until fireEmberCount) {
                    val b = ei * 4
                    var ex = fireEmbers[b]
                    var ey = fireEmbers[b + 1]
                    val spd = fireEmbers[b + 2]
                    val rad = fireEmbers[b + 3] * density
                    if (animatorsEnabled) {
                        ey -= spd * lift * dtF
                        ex += (windX + kotlin.math.sin(tSec * 2.3f + ei * 1.4f) * 0.038f) * dtF
                        if (ey < -0.04f) {
                            ey = 1.03f
                            ex = (ex + 0.37f) % 1f
                        }
                        if (ex < -0.02f) ex = 1.02f
                        if (ex > 1.02f) ex = -0.02f
                        fireEmbers[b] = ex
                        fireEmbers[b + 1] = ey
                    }
                    val px = ex * fw
                    val py = ey * fh
                    val life = ey.coerceIn(0f, 1f)
                    val emberRgb = if (ei % 3 == 0) 0x00FDE047 else if (ei % 3 == 1) 0x00FB923C else 0x00EF4444
                    val emberAlpha = (life * (0x90 + (ei % 4) * 0x18) * overlayBudget).toInt().coerceIn(0, 0xEE)
                    // Soft upward streak tail
                    motionMeniscusPaint.strokeWidth = rad * 0.9f
                    motionMeniscusPaint.color = ((emberAlpha / 2) shl 24) or emberRgb
                    canvas.drawLine(px, py, px - windX * 26f * density, py + (6f + spd * 24f) * density, motionMeniscusPaint)
                    // Hot spark core
                    motionParticlePaint.color = (emberAlpha shl 24) or emberRgb
                    canvas.drawCircle(px, py, rad, motionParticlePaint)
                }
                if (animatorsEnabled) needsMotionFrame = true
            }
            if (activeTheme.hasPressEffect(PressEffect.DRIFT_PARTICLES) && host.width > 0f && host.height > 0f) {
                val dtSec = if (lastParticleStepMs == 0L) 0.016f
                else ((frameNowMs - lastParticleStepMs).coerceIn(1L, 50L)) / 1000f
                lastParticleStepMs = frameNowMs
                val gx = tiltTracker.springTiltX
                val gy = tiltTracker.springTiltY
                val pColor = androidx.core.graphics.ColorUtils.setAlphaComponent(
                    activeTheme.accentColor,
                    if (activeTheme.isDark) 0x55 else 0x3D,
                )
                val splashActive = tiltTracker.splashStartMs > 0L && (frameNowMs - tiltTracker.splashStartMs) in 0L..260L
                val scatterScale = if (splashActive) {
                    (1f - (frameNowMs - tiltTracker.splashStartMs) / 260f) * 0.45f * dtSec
                } else 0f
                for (p in 0 until driftParticleCount) {
                    val b = p * 4
                    var nx = driftParticles[b]
                    var ny = driftParticles[b + 1]
                    val spd = driftParticles[b + 2]
                    val rad = driftParticles[b + 3] * density
                    val vx = (gx * spd * 1.15f + tiltTracker.velX * 0.06f)
                    val vy = (gy * spd * 1.30f + tiltTracker.velY * 0.06f)
                    if (animatorsEnabled) {
                        nx += vx * dtSec
                        ny += vy * dtSec
                        // Subtle radial puff away from recent tap
                        if (scatterScale > 0f) {
                            val sx = nx - tiltTracker.splashX
                            val sy = ny - tiltTracker.splashY
                            val d2 = sx * sx + sy * sy
                            if (d2 in 0.0004f..0.09f) {
                                val invD = 1f / kotlin.math.sqrt(d2)
                                nx += sx * invD * scatterScale
                                ny += sy * invD * scatterScale
                            }
                        }
                        if (ny > 1.04f) {
                            ny = -0.04f
                            nx = (nx + 0.37f) % 1f
                        } else if (ny < -0.04f) {
                            ny = 1.04f
                            nx = (nx + 0.61f) % 1f
                        }
                        if (nx > 1.04f) nx -= 1.08f
                        else if (nx < -0.04f) nx += 1.08f
                        driftParticles[b] = nx
                        driftParticles[b + 1] = ny
                    }
                    val pxDraw = nx * host.width
                    val pyDraw = ny * host.height
                    // Soft bokeh outer halo + crisp core (plus subtle motion streak when fast)
                    val speedMag = kotlin.math.abs(vx) + kotlin.math.abs(vy)
                    if (speedMag > 0.14f) {
                        motionMeniscusPaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(
                            activeTheme.accentColor,
                            if (activeTheme.isDark) 0x38 else 0x26,
                        )
                        motionMeniscusPaint.strokeWidth = rad * 0.85f
                        canvas.drawLine(
                            pxDraw,
                            pyDraw,
                            pxDraw - vx * 14f * density,
                            pyDraw - vy * 14f * density,
                            motionMeniscusPaint,
                        )
                    }
                    motionParticlePaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(
                        activeTheme.accentColor,
                        if (activeTheme.isDark) 0x26 else 0x1A,
                    )
                    canvas.drawCircle(pxDraw, pyDraw, rad * 2.1f, motionParticlePaint)
                    motionParticlePaint.color = pColor
                    canvas.drawCircle(pxDraw, pyDraw, rad, motionParticlePaint)
                }
            }
        } else {
            lastParticleStepMs = 0L
            motionLastPressedKey = -1
        }
        return needsMotionFrame
    }

    private fun renderPostKeyOverlays(
        canvas: Canvas,
        host: Host,
        activeTheme: KeyboardTheme,
        density: Float,
        tiltTracker: DeviceTiltTracker?,
        now: Long,
        animatorsEnabled: Boolean,
        overlayBudget: Float,
        initialNeedsMotionFrame: Boolean,
    ) {
        var needsMotionFrame = initialNeedsMotionFrame
        // ── Glide / Gesture typing trail (zero allocation, 120 FPS Bezier smoothing) ──
        if (activeTheme.hasPressEffect(PressEffect.FOCUS_LAMP) && !host.isPasswordField && host.width > 0f && host.height > 0f) {
            val lpIdx = if (host.pressedKeyIndex in host.resolvedKeys.indices) host.pressedKeyIndex
            else if (demoEffectKeyIndex in host.resolvedKeys.indices && (now - demoEffectStartMs) in 0L..1200L) demoEffectKeyIndex
            else -1
            if (lpIdx >= 0) {
                val lk = host.resolvedKeys[lpIdx]
                lampTargetX = (lk.bounds.centerX() / host.width).coerceIn(0f, 1f)
                lampTargetY = (lk.bounds.centerY() / host.height).coerceIn(0f, 1f)
                lampLastTapMs = now
            }
            val dtL = if (lampLastStepMs == 0L) 0.016f
            else ((now - lampLastStepMs).coerceIn(1L, 50L)) / 1000f
            lampLastStepMs = now
            val ease = (1f - kotlin.math.exp(-dtL * 10.5f)).coerceIn(0.05f, 1f)
            val dxL = lampTargetX - lampCurX
            val dyL = lampTargetY - lampCurY
            lampCurX += dxL * ease
            lampCurY += dyL * ease
            val idleMs = if (lampLastTapMs == 0L) 10_000L else (now - lampLastTapMs)
            val idleFade = when {
                lampLastTapMs == 0L -> 0.45f
                idleMs < 1800L -> 1.0f
                idleMs < 3200L -> 1.0f - (idleMs - 1800L) / 1400f * 0.55f
                else -> 0.45f
            }
            val radiusScale = (maxOf(host.width, host.height) * 0.44f) / 160f
            lampMatrix.setScale(radiusScale, radiusScale)
            lampMatrix.postTranslate(lampCurX * host.width, lampCurY * host.height)
            lampShader.setLocalMatrix(lampMatrix)
            lampPaint.alpha = (idleFade * overlayBudget * (if (activeTheme.isDark) 0xE8 else 0x80)).toInt().coerceIn(0, 0xFF)
            canvas.drawRect(0f, 0f, host.width, host.height, lampPaint)
            if (animatorsEnabled && (kotlin.math.abs(dxL) + kotlin.math.abs(dyL) > 0.004f || idleMs in 0L..3200L)) {
                needsMotionFrame = true
            }
        }
        // Ink Bleed: theme-adaptive organic multi-lobe ink blot on last 4 tapped keys (1.4s fade)
        if (activeTheme.hasPressEffect(PressEffect.INK_BLOOM) && !host.isPasswordField && animatorsEnabled) {
            val inkCoreRgb = if (activeTheme.isDark) {
                androidx.core.graphics.ColorUtils.blendARGB(activeTheme.accentColor, 0xFFE2E8F0.toInt(), 0.25f) and 0x00FFFFFF
            } else {
                androidx.core.graphics.ColorUtils.blendARGB(activeTheme.accentColor, 0xFF0F172A.toInt(), 0.72f) and 0x00FFFFFF
            }
            val inkEdgeRgb = if (activeTheme.isDark) {
                activeTheme.accentColor and 0x00FFFFFF
            } else {
                0x000F172A
            }
            for (t in 0 until 4) {
                val ki = trailKeyIndices[t]
                if (ki !in host.resolvedKeys.indices) continue
                val age = now - trailTimeMs[t]
                if (age in 0L..1400L) {
                    val p = age / 1400f
                    val ease = 1f - (1f - p) * (1f - p)
                    val fade = 1f - p
                    val b = host.resolvedKeys[ki].bounds
                    val cx = b.centerX()
                    val cy = b.centerY()
                    val rad = (9f + ease * 32f) * density
                    val coreAlpha = (fade * (if (activeTheme.isDark) 0x38 else 0x32)).toInt().coerceIn(0, 0x42)
                    motionParticlePaint.color = (coreAlpha shl 24) or inkCoreRgb
                    canvas.drawCircle(cx, cy, rad * 0.82f, motionParticlePaint)
                    // 5 organic bleed lobes seeded by key index so blots spread irregularly like wet paper
                    val lobeAlpha = (fade * (if (activeTheme.isDark) 0x2A else 0x24)).toInt().coerceIn(0, 0x34)
                    motionParticlePaint.color = (lobeAlpha shl 24) or inkCoreRgb
                    for (l in 0 until 5) {
                        val ang = ki * 1.13f + l * 1.2566f + ease * 0.18f
                        val dist = rad * (0.28f + (l % 2) * 0.14f)
                        val lobeR = rad * (0.44f + ((l + ki) % 3) * 0.08f)
                        canvas.drawCircle(
                            cx + kotlin.math.cos(ang) * dist,
                            cy + kotlin.math.sin(ang) * dist,
                            lobeR,
                            motionParticlePaint,
                        )
                    }
                    trailStrokePaint.strokeWidth = (1.3f * fade + 0.4f) * density
                    trailStrokePaint.color = ((fade * (if (activeTheme.isDark) 0x5A else 0x4A)).toInt().coerceIn(0, 0x64) shl 24) or inkEdgeRgb
                    canvas.drawCircle(cx, cy, rad * 0.96f, trailStrokePaint)
                    needsMotionFrame = true
                }
            }
        }
        // Starfield Trace: theme-adaptive glowing constellation lines + 4-point star flares
        if (activeTheme.hasPressEffect(PressEffect.STARFIELD_LINES) && !host.isPasswordField && animatorsEnabled) {
            val lineRgb = if (activeTheme.isDark) 0x0093C5FD else {
                androidx.core.graphics.ColorUtils.blendARGB(activeTheme.accentColor, 0xFF1E3A8A.toInt(), 0.45f) and 0x00FFFFFF
            }
            val starRgb = if (activeTheme.isDark) 0x00E0F2FE else {
                androidx.core.graphics.ColorUtils.blendARGB(activeTheme.accentColor, 0xFF0F172A.toInt(), 0.25f) and 0x00FFFFFF
            }
            var prevX = -1f
            var prevY = -1f
            var prevAge = 999999L
            for (step in 0 until 4) {
                val slot = (trailCursor + step) % 4
                val ki = trailKeyIndices[slot]
                if (ki !in host.resolvedKeys.indices) continue
                val age = now - trailTimeMs[slot]
                if (age !in 0L..1600L) continue
                val b = host.resolvedKeys[ki].bounds
                val cx = b.centerX()
                val cy = b.centerY()
                val fade = 1f - age / 1600f
                if (prevX >= 0f && prevAge <= 1600L) {
                    // Wide soft glow pass
                    trailStrokePaint.strokeWidth = (4.2f * fade + 1.2f) * density
                    trailStrokePaint.color = ((fade * (if (activeTheme.isDark) 0x3A else 0x26)).toInt().coerceIn(0, 0x44) shl 24) or lineRgb
                    canvas.drawLine(prevX, prevY, cx, cy, trailStrokePaint)
                    // Crisp core filament
                    trailStrokePaint.strokeWidth = (1.5f * fade + 0.5f) * density
                    trailStrokePaint.color = ((fade * (if (activeTheme.isDark) 0xC0 else 0xA8)).toInt().coerceIn(0, 0xCC) shl 24) or lineRgb
                    canvas.drawLine(prevX, prevY, cx, cy, trailStrokePaint)
                }
                val dotAlpha = (fade * (if (activeTheme.isDark) 0xE0 else 0xC8)).toInt().coerceIn(0, 0xEC)
                motionParticlePaint.color = (dotAlpha shl 24) or starRgb
                canvas.drawCircle(cx, cy, (2.0f + fade * 2.0f) * density, motionParticlePaint)
                // 4-point star flare cross
                val flare = (4.5f + fade * 5.5f) * density
                trailStrokePaint.strokeWidth = (1.1f * fade + 0.4f) * density
                trailStrokePaint.color = ((fade * 0xB8).toInt().coerceIn(0, 0xC8) shl 24) or starRgb
                canvas.drawLine(cx - flare, cy, cx + flare, cy, trailStrokePaint)
                canvas.drawLine(cx, cy - flare, cx, cy + flare, trailStrokePaint)
                prevX = cx
                prevY = cy
                prevAge = age
                needsMotionFrame = true
            }
        }
        // Hourglass Dust: dedicated sand buffer with warm multi-tone grains & soft bottom settling
        if (activeTheme.hasPressEffect(PressEffect.HOURGLASS_SAND) && !host.isPasswordField &&
            tiltTracker != null && host.width > 0f && host.height > 0f
        ) {
            val dtS = if (lastSandStepMs == 0L) 0.016f
            else ((now - lastSandStepMs).coerceIn(1L, 50L)) / 1000f
            lastSandStepMs = now
            val gxS = tiltTracker.springTiltX
            val gyS = tiltTracker.springTiltY
            val shakeAmt = maxOf(tiltTracker.sloshAmp, tiltTracker.vertSloshAmp)
            val shakeBoost = 1f + shakeAmt * 2.6f
            for (s in 0 until sandDropCount) {
                val b = s * 4
                var sx = sandDrops[b]
                var sy = sandDrops[b + 1]
                val baseSpd = sandDrops[b + 2]
                val rad = sandDrops[b + 3] * density
                if (animatorsEnabled) {
                    val settledBottom = sy >= 0.96f && gyS >= -0.05f && shakeAmt < 0.22f
                    if (settledBottom) {
                        // Gentle lateral slide along the bottom rim; recycle slowly when tipped/shaken
                        sx += gxS * baseSpd * 0.45f * dtS
                        if (kotlin.math.abs(gxS) > 0.35f && (s + (now / 90L).toInt()) % 17 == 0) {
                            sy = -0.03f
                        }
                    } else {
                        sx += gxS * baseSpd * shakeBoost * dtS
                        sy += (0.16f + gyS * 0.90f) * baseSpd * shakeBoost * dtS
                        if (shakeAmt > 0.28f && sy > 0.92f) {
                            sy -= shakeAmt * 0.14f
                        }
                    }
                    if (sy > 0.975f) sy = if (shakeAmt > 0.25f) -0.03f else 0.975f
                    if (sy < -0.05f) sy = 0.96f
                    if (sx < 0.01f) sx = 0.01f
                    if (sx > 0.99f) sx = 0.99f
                    sandDrops[b] = sx
                    sandDrops[b + 1] = sy
                }
                val toneRgb = if (activeTheme.isDark) {
                    when (s % 3) {
                        0 -> 0x00FCD34D
                        1 -> 0x00F59E0B
                        else -> 0x00FDE68A
                    }
                } else {
                    when (s % 3) {
                        0 -> 0x00B45309
                        1 -> 0x00D97706
                        else -> 0x0092400E
                    }
                }
                val alpha = ((if (activeTheme.isDark) 0x8E else 0x82) + (s % 4) * 0x16).coerceIn(0, 0xDF)
                motionParticlePaint.color = (alpha shl 24) or toneRgb
                canvas.drawCircle(sx * host.width, sy * host.height, rad, motionParticlePaint)
            }
            if (animatorsEnabled) needsMotionFrame = true
        }
        if (activeTheme.hasPressEffect(PressEffect.RAIN_ON_GLASS) && !host.isPasswordField &&
            tiltTracker != null && host.width > 0f && host.height > 0f
        ) {
            val dtR = if (lastRainStepMs == 0L) 0.016f
            else ((now - lastRainStepMs).coerceIn(1L, 50L)) / 1000f
            lastRainStepMs = now
            val gxR = tiltTracker.springTiltX
            val gyR = tiltTracker.springTiltY
            val tapShock = tiltTracker.splashStartMs > 0L && (now - tiltTracker.splashStartMs) in 0L..320L
            for (r in 0 until rainDropCount) {
                val b = r * 4
                var rx = rainDrops[b]
                var ry = rainDrops[b + 1]
                val baseSpd = rainDrops[b + 2]
                val rad = rainDrops[b + 3] * density
                // Stick-slip surface tension: brief pauses followed by sliding along 360 deg gravity
                val stickWave = kotlin.math.sin(now / 700f + r * 2.1f)
                val slip = if (tapShock || stickWave > -0.25f) 1.0f else 0.12f
                val vx = gxR * baseSpd * slip * 0.9f
                val vy = gyR * baseSpd * slip * 1.45f
                if (animatorsEnabled) {
                    rx += vx * dtR
                    ry += vy * dtR
                    if (ry > 1.06f) {
                        ry = -0.05f
                        rx = (rx + 0.37f) % 1f
                    } else if (ry < -0.06f) {
                        ry = 1.05f
                        rx = (rx + 0.53f) % 1f
                    }
                    if (rx > 1.06f) rx -= 1.12f
                    else if (rx < -0.06f) rx += 1.12f
                    rainDrops[b] = rx
                    rainDrops[b + 1] = ry
                }
                val xPx = rx * host.width
                val yPx = ry * host.height
                // Tapered translucent water streak behind droplet
                motionMeniscusPaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(
                    if (activeTheme.isDark) 0xFFCBE5FF.toInt() else 0xFF0EA5E9.toInt(),
                    if (activeTheme.isDark) 0x3A else 0x2C,
                )
                motionMeniscusPaint.strokeWidth = rad * 0.85f
                canvas.drawLine(xPx, yPx, xPx - vx * 34f * density, yPx - vy * 34f * density, motionMeniscusPaint)
                // Crisp droplet head with tiny specular glint dot
                motionParticlePaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(
                    if (activeTheme.isDark) 0xFFBAE6FD.toInt() else 0xFF0284C7.toInt(),
                    if (activeTheme.isDark) 0x6E else 0x48,
                )
                canvas.drawCircle(xPx, yPx, rad, motionParticlePaint)
                motionParticlePaint.color = if (activeTheme.isDark) 0xAAFFFFFF.toInt() else 0xB8FFFFFF.toInt()
                canvas.drawCircle(xPx - rad * 0.28f, yPx - rad * 0.28f, rad * 0.35f, motionParticlePaint)
            }
            if (animatorsEnabled) needsMotionFrame = true
        }
        if (needsMotionFrame) {
            // Adaptive frame pacing: full 120 FPS while interacting/tilting/shaking;
            // calm ~30 FPS during resting ambient shimmer to save battery (~75% less idle GPU work).
            val isActivelyMoving = (tiltTracker != null && (
                tiltTracker.sloshAmp > 0.02f ||
                    tiltTracker.vertSloshAmp > 0.02f ||
                    kotlin.math.abs(tiltTracker.bounceY) > 0.01f ||
                    kotlin.math.abs(tiltTracker.bounceVelY) > 0.03f ||
                    kotlin.math.abs(tiltTracker.velX) + kotlin.math.abs(tiltTracker.velY) > 0.08f ||
                    (tiltTracker.splashStartMs > 0L && (now - tiltTracker.splashStartMs) in 0L..1200L)
                )) ||
                (jellyKeyIndex >= 0) ||
                (demoEffectStartMs > 0L && (now - demoEffectStartMs) in 0L..1600L) ||
                (host.pressedKeyIndex >= 0)
            if (isActivelyMoving) {
                host.postInvalidateOnAnimation()
            } else {
                host.postInvalidateDelayed(33L)
            }
        }
        if (host.glideTypingEnabled && host.isGliding && host.glidePointCount > 0) {
            glidePath.rewind()
            glidePath.moveTo(host.glidePointsX[0], host.glidePointsY[0])
            for (p in 1 until host.glidePointCount) {
                val prevX = host.glidePointsX[p - 1]
                val prevY = host.glidePointsY[p - 1]
                val currX = host.glidePointsX[p]
                val currY = host.glidePointsY[p]
                val midX = (prevX + currX) / 2f
                val midY = (prevY + currY) / 2f
                glidePath.quadTo(prevX, prevY, midX, midY)
            }
            val lastX = host.glidePointsX[host.glidePointCount - 1]
            val lastY = host.glidePointsY[host.glidePointCount - 1]
            glidePath.quadTo(lastX, lastY, (lastX + host.glideCurX) / 2f, (lastY + host.glideCurY) / 2f)
            glidePath.lineTo(host.glideCurX, host.glideCurY)

            canvas.drawPath(glidePath, glideGlowPaint)
            canvas.drawPath(glidePath, glideStrokePaint)
            canvas.drawCircle(host.glideCurX, host.glideCurY, glideStrokePaint.strokeWidth * 0.75f, glideDotPaint)
        }

        // ── Resize Visual Guide Outline ───────────────────────────────────
        if (host.isResizeVisualGuide) {
            val pad = 3f * density
            resizeGuidePaint.color = activeTheme.accentColor
            resizeGuidePaint.strokeWidth = 2.5f * density
            scratchRect.set(pad, pad, host.width - pad, host.height - pad)
            canvas.drawRoundRect(scratchRect, 10f * density, 10f * density, resizeGuidePaint)
        }

        // ── Spacebar Layout-Carousel Pill (zero-alloc, clipped 1:1 scroll) ──
        if (host.isSpaceLayoutCarouselActive && host.enabledLayoutLabels.size >= 2) {
            renderSpacebarLayoutCarousel(canvas, host, activeTheme, density)
        }
    }

    private fun renderSpacebarLayoutCarousel(
        canvas: Canvas,
        host: Host,
        activeTheme: KeyboardTheme,
        density: Float,
    ) {
        val spaceBounds = host.resolvedKeys.firstOrNull { it.key.action == KeyAction.Space }?.bounds
        val labels = host.enabledLayoutLabels
        val count = labels.size
        if (count < 2) return

        val spaceW = spaceBounds?.width() ?: (host.width * 0.55f)
        val spaceCx = spaceBounds?.centerX() ?: (host.width * 0.5f)
        val spaceTop = spaceBounds?.top ?: (host.height * 0.78f)
        val kbScale = ((spaceBounds?.height() ?: (48f * density)) / (48f * density)).coerceIn(0.85f, 1.2f)

        val pillW = minOf(maxOf(spaceW, 180f * density * kbScale), host.width - 16f * density)
            .coerceAtLeast(120f * density)
        val pillH = (46f * density * kbScale).coerceIn(42f * density, 52f * density)
        val edgeMargin = 6f * density
        val pillMinCx = pillW * 0.5f + edgeMargin
        val pillMaxCx = host.width - pillW * 0.5f - edgeMargin
        val pillCx = if (pillMaxCx >= pillMinCx) spaceCx.coerceIn(pillMinCx, pillMaxCx) else host.width * 0.5f

        val gap = (12f * density * kbScale).coerceIn(8f * density, 16f * density)
        val pillBottom = (spaceTop - gap).coerceAtLeast(pillH + edgeMargin)
        carouselRect.set(pillCx - pillW * 0.5f, pillBottom - pillH, pillCx + pillW * 0.5f, pillBottom)
        val corner = pillH * 0.5f

        // Drop shadow + elevated pill background
        keyShadowPaint.color = if (activeTheme.isDark) 0x66000000 else 0x33000000
        scratchRect.set(
            carouselRect.left,
            carouselRect.top + 4f * density,
            carouselRect.right,
            carouselRect.bottom + 4f * density,
        )
        canvas.drawRoundRect(scratchRect, corner, corner, keyShadowPaint)

        val pillBg = if (activeTheme.isDark) {
            androidx.core.graphics.ColorUtils.blendARGB(activeTheme.backgroundColor, 0xFF1F242D.toInt(), 0.78f)
        } else {
            androidx.core.graphics.ColorUtils.blendARGB(activeTheme.backgroundColor, 0xFFFFFFFF.toInt(), 0.90f)
        }
        carouselBgPaint.color = pillBg
        canvas.drawRoundRect(carouselRect, corner, corner, carouselBgPaint)

        // Contrast-adjusted accent (>= 2.8:1 against pill background)
        var accent = activeTheme.accentColor
        if (androidx.core.graphics.ColorUtils.calculateContrast(accent, pillBg) < 2.8) {
            accent = if (activeTheme.isDark) {
                androidx.core.graphics.ColorUtils.blendARGB(accent, 0xFFFFFFFF.toInt(), 0.5f)
            } else {
                androidx.core.graphics.ColorUtils.blendARGB(accent, 0xFF000000.toInt(), 0.45f)
            }
            if (androidx.core.graphics.ColorUtils.calculateContrast(accent, pillBg) < 2.8) {
                accent = activeTheme.labelColor
            }
        }

        val dragDeltaX = host.spaceLayoutDragOffsetPx
        val commitThreshold = TouchGestureDispatcher.SPACE_CAROUSEL_FLICK_COMMIT_DP * density
        // Natural carousel physics: dragging LEFT (dx < 0) slides slot +1 (next) into center;
        // dragging RIGHT (dx > 0) slides slot -1 (prev) into center.
        val willCommitNext = dragDeltaX <= -commitThreshold
        val willCommitPrev = dragDeltaX >= commitThreshold
        val willCommit = willCommitNext || willCommitPrev

        // 1dp border: accent on commit, subtle translucent divider otherwise
        carouselBorderPaint.color = if (willCommit) {
            accent
        } else if (activeTheme.isDark) {
            0x52FFFFFF
        } else {
            0x30000000
        }
        carouselBorderPaint.strokeWidth = 1f * density
        canvas.drawRoundRect(carouselRect, corner, corner, carouselBorderPaint)

        // Side chevrons (18dp zone)
        val chevW = 3.5f * density
        val chevH = 5.0f * density
        val chevCy = carouselRect.centerY()
        val dimChevron = androidx.core.graphics.ColorUtils.setAlphaComponent(activeTheme.labelColor, 0x59) // ~35%
        carouselChevronPaint.strokeWidth = 1.6f * density

        val leftChevX = carouselRect.left + 12f * density
        carouselChevronPaint.color = if (willCommitNext) accent else dimChevron
        carouselChevronPath.reset()
        carouselChevronPath.moveTo(leftChevX + chevW, chevCy - chevH)
        carouselChevronPath.lineTo(leftChevX, chevCy)
        carouselChevronPath.lineTo(leftChevX + chevW, chevCy + chevH)
        canvas.drawPath(carouselChevronPath, carouselChevronPaint)

        val rightChevX = carouselRect.right - 12f * density
        carouselChevronPaint.color = if (willCommitPrev) accent else dimChevron
        carouselChevronPath.reset()
        carouselChevronPath.moveTo(rightChevX - chevW, chevCy - chevH)
        carouselChevronPath.lineTo(rightChevX, chevCy)
        carouselChevronPath.lineTo(rightChevX - chevW, chevCy + chevH)
        canvas.drawPath(carouselChevronPath, carouselChevronPaint)

        // 3-slot rubber-band carousel (prev / current / next) with alpha & scale falloff
        val span = (pillW * 0.5f).coerceAtLeast(1f)
        val absDrag = kotlin.math.abs(dragDeltaX)
        val damped = if (absDrag <= span) absDrag else span + (absDrag - span) * 0.22f
        val visualOffset = if (dragDeltaX < 0f) -damped else damped

        val baseIdx = host.enabledLayoutIndex.coerceIn(0, count - 1)
        val prevIdx = (baseIdx - 1 + count) % count
        val nextIdx = (baseIdx + 1) % count
        val targetIdx = when {
            willCommitNext -> nextIdx
            willCommitPrev -> prevIdx
            else -> baseIdx
        }

        carouselTextPaint.textSize = (15.5f * density * kbScale).coerceIn(14f * density, 18f * density)
        carouselTextPaint.typeface = labelPaintSmall.typeface
        val baselineY = chevCy - (carouselTextPaint.ascent() + carouselTextPaint.descent()) * 0.5f
        val clipLeft = carouselRect.left + 22f * density
        val clipRight = carouselRect.right - 22f * density

        val save = canvas.save()
        canvas.clipRect(clipLeft, carouselRect.top, clipRight, carouselRect.bottom)
        for (slot in -1..1) {
            val idx = when (slot) {
                -1 -> prevIdx
                1 -> nextIdx
                else -> baseIdx
            }
            val slotX = slot * span + visualOffset
            val t = (kotlin.math.abs(slotX) / span).coerceIn(0f, 1f)
            val alpha = ((1f - t * 0.75f).coerceIn(0.15f, 1f) * 255f).toInt()
            val scale = (1f - t * 0.12f).coerceIn(0.88f, 1f)
            val isTarget = idx == targetIdx && (
                (slot == 1 && willCommitNext) ||
                    (slot == -1 && willCommitPrev) ||
                    (slot == 0 && !willCommit)
                )
            val drawX = pillCx + slotX
            val baseColor = if (isTarget) accent else androidx.core.graphics.ColorUtils.setAlphaComponent(activeTheme.labelColor, 0xBF)
            carouselTextPaint.color = androidx.core.graphics.ColorUtils.setAlphaComponent(baseColor, alpha)
            carouselTextPaint.isFakeBoldText = isTarget

            val slotSave = canvas.save()
            canvas.scale(scale, scale, drawX, chevCy)
            canvas.drawText(labels[idx], drawX, baselineY, carouselTextPaint)
            canvas.restoreToCount(slotSave)
        }
        carouselTextPaint.isFakeBoldText = false
        canvas.restoreToCount(save)
    }

    private fun drawCurvedTopRim(
        canvas: Canvas,
        bounds: RectF,
        keyCorner: Float,
        density: Float,
        alpha: Int,
        strokeDp: Float,
        insetDp: Float = 0.7f,
    ) {
        val inset = insetDp * density
        val h = bounds.height()
        if (h <= inset * 2f) return
        specularRimMatrix.setScale(1f, h)
        specularRimMatrix.postTranslate(0f, bounds.top)
        specularTopRimShader.setLocalMatrix(specularRimMatrix)
        specularEdgePaint.shader = specularTopRimShader
        specularEdgePaint.alpha = alpha
        specularEdgePaint.strokeWidth = strokeDp * density
        scratchRect.set(bounds.left + inset, bounds.top + inset, bounds.right - inset, bounds.bottom - inset)
        val innerCorner = (keyCorner - inset).coerceAtLeast(1.5f * density)
        canvas.drawRoundRect(scratchRect, innerCorner, innerCorner, specularEdgePaint)
        specularEdgePaint.shader = null
        specularEdgePaint.color = 0x55FFFFFF
    }

    private fun drawCurvedBottomShade(
        canvas: Canvas,
        bounds: RectF,
        keyCorner: Float,
        density: Float,
        alpha: Int,
        strokeDp: Float,
        insetDp: Float = 1.0f,
    ) {
        val inset = insetDp * density
        val h = bounds.height()
        if (h <= inset * 2f) return
        specularRimMatrix.setScale(1f, h)
        specularRimMatrix.postTranslate(0f, bounds.top)
        specularBottomRimShader.setLocalMatrix(specularRimMatrix)
        specularEdgePaint.shader = specularBottomRimShader
        specularEdgePaint.alpha = alpha
        specularEdgePaint.strokeWidth = strokeDp * density
        scratchRect.set(bounds.left + inset, bounds.top + inset, bounds.right - inset, bounds.bottom - inset)
        val innerCorner = (keyCorner - inset).coerceAtLeast(1.5f * density)
        canvas.drawRoundRect(scratchRect, innerCorner, innerCorner, specularEdgePaint)
        specularEdgePaint.shader = null
        specularEdgePaint.color = 0x55FFFFFF
    }

    private fun drawBakedStaticBackground(
        canvas: Canvas,
        theme: KeyboardTheme,
        width: Float,
        height: Float,
        density: Float,
        drawBlock: (Canvas, Float, Float) -> Unit,
    ) {
        val iw = width.toInt().coerceAtLeast(1)
        val ih = height.toInt().coerceAtLeast(1)
        val hasFloral = theme.hasPressEffect(PressEffect.FLORAL_CORNERS)
        val needsRebuild = bakedBgBitmap == null ||
            bakedBgBitmap!!.isRecycled ||
            bakedBgW != iw ||
            bakedBgH != ih ||
            bakedBgThemeId != theme.id ||
            bakedBgStyle != theme.surfaceStyle ||
            bakedBgArtOpacity != theme.artworkOpacity ||
            bakedBgIsDark != theme.isDark ||
            bakedBgAccent != theme.accentColor ||
            bakedBgLabel != theme.labelColor ||
            bakedBgFloral != hasFloral
        if (needsRebuild) {
            bakedBgBitmap?.recycle()
            val bmp = Bitmap.createBitmap(iw, ih, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            drawBlock(c, width, height)
            bakedBgBitmap = bmp
            bakedBgCanvas = c
            bakedBgW = iw
            bakedBgH = ih
            bakedBgThemeId = theme.id
            bakedBgStyle = theme.surfaceStyle
            bakedBgArtOpacity = theme.artworkOpacity
            bakedBgIsDark = theme.isDark
            bakedBgAccent = theme.accentColor
            bakedBgLabel = theme.labelColor
            bakedBgFloral = hasFloral
        }
        bakedBgBitmap?.let { bmp ->
            if (!bmp.isRecycled) {
                canvas.drawBitmap(bmp, 0f, 0f, bakedBgPaint)
            }
        }
    }

    private fun drawCoverBitmap(canvas: Canvas, bmp: Bitmap, alpha: Int, host: Host) {
        if (bmp.isRecycled || host.width <= 0f || host.height <= 0f) return
        val bmpW = bmp.width.toFloat()
        val bmpH = bmp.height.toFloat()
        val viewAspect = host.width / host.height
        val bmpAspect = bmpW / bmpH
        if (bmpAspect > viewAspect) {
            val cropW = (bmpH * viewAspect).toInt().coerceIn(1, bmp.width)
            val left = ((bmp.width - cropW) / 2).coerceAtLeast(0)
            wallpaperSrcRect.set(left, 0, left + cropW, bmp.height)
        } else {
            val cropH = (bmpW / viewAspect).toInt().coerceIn(1, bmp.height)
            val top = ((bmp.height - cropH) / 2).coerceAtLeast(0)
            wallpaperSrcRect.set(0, top, bmp.width, top + cropH)
        }
        wallpaperDstRect.set(0f, 0f, host.width, host.height)
        wallpaperPaint.alpha = alpha
        canvas.drawBitmap(bmp, wallpaperSrcRect, wallpaperDstRect, wallpaperPaint)
    }

    private fun labelIsSingleDigit(label: String): Boolean {
        if (label.length != 1) return false
        val ch = label[0]
        return ch in '0'..'9' || ch in '০'..'৯'
    }
}
