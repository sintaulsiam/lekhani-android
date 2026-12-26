package com.lekhani.android.canvas

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Lightweight, zero-alloc, lifecycle-bound gravity/tilt tracker for motion-reactive
 * keyboard effects (`LIQUID_FLUID`, `GLASS_GLINT`, `DEPTH_PARALLAX`, `PRISM_FOIL`,
 * `DRIFT_PARTICLES`).
 *
 * - Uses [Sensor.TYPE_GRAVITY] with fallback to low-pass filtered [Sensor.TYPE_ACCELEROMETER].
 * - Registered ONLY while the keyboard view is visible AND the active theme enables at
 *   least one bit in [com.lekhani.android.theme.PressEffect.SENSOR_MASK].
 * - Unregistered immediately on detach/hide so static themes pay 0% CPU/battery overhead.
 * - Falls back to a gentle synthetic figure-8 tilt inside Theme Studio preview / emulators
 *   when [useSyntheticFallback] is enabled and no real sensor motion has been received.
 */
class DeviceTiltTracker(context: Context) : SensorEventListener {

    private val sensorManager = context.applicationContext
        .getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val gravitySensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
        ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    // Optional linear acceleration sensor solely for crisp real-phone shake response
    // (TYPE_GRAVITY is heavily low-pass filtered by Android and dampens fast shakes).
    private val linearAccelSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)

    private var registered = false
    private var hasSensorSample = false
    private var lastSensorMs = 0L

    // Raw smoothed gravity normalized to [-1f, 1f]
    var tiltX: Float = 0f
        private set
    var tiltY: Float = 0.25f
        private set

    // Velocity delta for slosh/splash & particle scatter
    var velX: Float = 0f
        private set
    var velY: Float = 0f
        private set

    // Spring-damped slosh wave state for LIQUID_FLUID & SHAKE_JIGGLE
    var sloshPhase: Float = 0f
        private set
    var sloshAmp: Float = 0f
        private set
    // Signed lateral shake direction so shaking left sloshes right first
    var sloshDirX: Float = 1f
        private set

    // Spring-damped vertical bounce state for top-to-bottom shakes
    // Positive = water lags upward (higher fill / taller central crest);
    // Negative = water compresses downward against the bottom wall.
    var bounceY: Float = 0f
        private set
    var bounceVelY: Float = 0f
        private set
    // Signed vertical shake energy for central dome crest & splash spray
    var vertSloshAmp: Float = 0f
        private set

    // Hooke's-law damped spring state for real liquid momentum & overshoot
    var springTiltX: Float = 0f
        private set
    var springTiltY: Float = 0.25f
        private set
    private var springVelX: Float = 0f
    private var springVelY: Float = 0f

    // Flatness from Z-axis gravity: 0f = upright, 1f = resting flat on a desk
    var flatness: Float = 0f
        private set

    // Screen orientation (Surface.ROTATION_0 / 90 / 180 / 270) for accurate landscape gravity
    var screenRotation: Int = android.view.Surface.ROTATION_0

    // Tap-origin splash wave (latest tap kept for other effects + 3-slot zero-alloc ring buffer)
    var splashX: Float = 0.5f
        private set
    var splashY: Float = 0.5f
        private set
    var splashStartMs: Long = 0L
        private set
    var splashStrength: Float = 0f
        private set

    val splashSlotX = FloatArray(3) { 0.5f }
    val splashSlotY = FloatArray(3) { 0.5f }
    val splashSlotStartMs = LongArray(3) { 0L }
    val splashSlotStrength = FloatArray(3) { 0f }
    private var splashCursor: Int = 0

    // Zero-alloc fixed pool of 24 ballistic spray droplets for LIQUID_FLUID hard shakes
    val sprayKeyIdx = IntArray(SPRAY_POOL_SIZE) { -1 }
    val sprayNormX = FloatArray(SPRAY_POOL_SIZE)
    val sprayOffYDp = FloatArray(SPRAY_POOL_SIZE)
    private val sprayVxNorm = FloatArray(SPRAY_POOL_SIZE)
    private val sprayVyDp = FloatArray(SPRAY_POOL_SIZE)
    val sprayLife = FloatArray(SPRAY_POOL_SIZE)
    val sprayMaxLife = FloatArray(SPRAY_POOL_SIZE) { 1f }
    val sprayRadiusDp = FloatArray(SPRAY_POOL_SIZE) { 1.4f }
    private var sprayCooldown: Float = 0f
    private var sprayRngState: Int = 0x5A3C9E1B
    private var lastKeyCount: Int = 40
    var hasActiveSpray: Boolean = false
        private set

    private var prevRawX: Float = 0f
    private var prevRawY: Float = 0.25f
    private var lastStepMs: Long = 0L

    /** When true (Theme Studio preview / demo), plays a smooth figure-8 tilt if idle. */
    var useSyntheticFallback: Boolean = false

    /** User-selected intensity preset for `LIQUID_FLUID` water themes (zero-alloc lookup). */
    @Volatile
    var liquidMotionMode: com.lekhani.android.data.settings.KeyboardPreferences.LiquidMotionMode =
        com.lekhani.android.data.settings.KeyboardPreferences.LiquidMotionMode.BALANCED

    fun setActive(active: Boolean) {
        if (active == registered) return
        val sm = sensorManager ?: return
        val sensor = gravitySensor ?: return
        if (active) {
            registered = sm.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME)
            linearAccelSensor?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
            lastStepMs = SystemClock.uptimeMillis()
        } else {
            sm.unregisterListener(this)
            registered = false
            velX = 0f
            velY = 0f
        }
    }

    /** Injects a soft impulse (e.g. on key press) so liquid/particles subtly react to typing. */
    fun impulse(strength: Float = 0.28f) {
        sloshAmp = (sloshAmp + strength).coerceAtMost(1.0f)
    }

    /** Seeds a directional outward splash wave at normalized keyboard coordinates (0..1). */
    fun splashAt(normX: Float, normY: Float, strength: Float = 0.65f) {
        val nx = normX.coerceIn(0f, 1f)
        val ny = normY.coerceIn(0f, 1f)
        val now = SystemClock.uptimeMillis()
        val s = strength.coerceIn(0.1f, 1.0f)
        splashX = nx
        splashY = ny
        splashStartMs = now
        splashStrength = s
        // Store in 3-slot zero-alloc ring buffer so rapid two-thumb taps overlap smoothly
        val slot = splashCursor
        splashSlotX[slot] = nx
        splashSlotY[slot] = ny
        splashSlotStartMs[slot] = now
        splashSlotStrength[slot] = s
        splashCursor = (slot + 1) % 3
        // Gentle ripple scaled by user's Calm / Balanced / Playful liquid preset
        sloshAmp = (sloshAmp + strength * liquidMotionMode.tapSloshMul).coerceAtMost(1.0f)
    }

    /** Updates key count hint used when distributing ballistic spray droplets. */
    fun updateKeyCount(count: Int) {
        if (count > 0) lastKeyCount = count
    }

    private fun nextUnitFloat(): Float {
        // Zero-alloc xorshift32 PRNG in [0f, 1f)
        var x = sprayRngState
        x = x xor (x shl 13)
        x = x xor (x ushr 17)
        x = x xor (x shl 5)
        sprayRngState = x
        return ((x ushr 8) and 0xFFFFFF) / 16777216f
    }

    /**
     * Advances spring-damped slosh & optional synthetic preview tilt.
     * Strictly zero allocations; safe to call once per frame from `onDraw()`.
     * Returns true if the view should keep animating on the next frame.
     */
    fun step(nowMs: Long, animatorsEnabled: Boolean): Boolean {
        if (!animatorsEnabled) return false
        val dtSec = if (lastStepMs == 0L) 0.016f
        else ((nowMs - lastStepMs).coerceIn(1L, 50L)) / 1000f
        lastStepMs = nowMs

        val sensorFresh = hasSensorSample && (nowMs - lastSensorMs) < 1500L
        if (!sensorFresh && useSyntheticFallback) {
            val t = nowMs / 1000f
            val targetX = sin(t * 0.95f) * 0.58f
            val targetY = 0.18f + cos(t * 1.35f) * 0.26f
            velX = (targetX - tiltX) * 6f
            velY = (targetY - tiltY) * 6f
            tiltX = targetX
            tiltY = targetY
            sloshPhase += dtSec * 4.8f
            sloshAmp = 0.22f + 0.14f * abs(sin(t * 1.1f))
            springTiltX = targetX
            springTiltY = targetY
            bounceY = sin(t * 1.7f) * 0.04f
            return true
        }

        // Decay velocity & slosh oscillation naturally
        val velDecay = (1f - dtSec * 5.0f).coerceIn(0f, 1f)
        velX *= velDecay
        velY *= velDecay

        // Hooke's-law damped spring so liquid overshoots and settles with real weight
        val stiffness = 38f
        val damping = 5.4f
        val ax = (tiltX - springTiltX) * stiffness - springVelX * damping
        val ay = (tiltY - springTiltY) * stiffness - springVelY * damping
        springVelX += ax * dtSec
        springVelY += ay * dtSec
        springTiltX = (springTiltX + springVelX * dtSec).coerceIn(-1.25f, 1.25f)
        springTiltY = (springTiltY + springVelY * dtSec).coerceIn(-1.25f, 1.25f)

        // Couple smooth tilt-spring velocity into trailing wave curvature so slow tilts
        // roll like liquid instead of rotating as a stiff flat plane (capped below spray).
        val mode = liquidMotionMode
        val absSvx = abs(springVelX)
        val absSvy = abs(springVelY)
        if (absSvx > 0.06f) {
            val tiltSlosh = (absSvx * mode.tiltWaveGain).coerceAtMost(mode.tiltWaveCap)
            if (tiltSlosh > sloshAmp) {
                sloshAmp = sloshAmp + (tiltSlosh - sloshAmp) * (dtSec * 8f).coerceIn(0f, 1f)
                sloshDirX = if (springVelX >= 0f) -1f else 1f
            }
        }
        if (absSvy > 0.06f) {
            val tiltVert = (absSvy * mode.tiltWaveGain * 0.85f).coerceAtMost(mode.tiltWaveCap)
            if (tiltVert > vertSloshAmp) {
                vertSloshAmp = vertSloshAmp + (tiltVert - vertSloshAmp) * (dtSec * 8f).coerceIn(0f, 1f)
            }
        }

        // Hooke's-law damped spring for snappy vertical top-bottom water jump & rebound
        val bStiffness = 96f
        val bDamping = 4.6f
        val abY = -bounceY * bStiffness - bounceVelY * bDamping
        bounceVelY += abY * dtSec
        bounceY = (bounceY + bounceVelY * dtSec).coerceIn(-0.42f, 0.48f)
        if (abs(bounceY) < 0.002f && abs(bounceVelY) < 0.01f) {
            bounceY = 0f
            bounceVelY = 0f
        }

        // Amplitude-scaled slosh frequency: heavy waves roll slower, tiny ripples shimmer faster
        val waveEnergy = maxOf(sloshAmp, vertSloshAmp)
        if (sloshAmp > 0.008f || vertSloshAmp > 0.008f) {
            val sloshFreq = 11.2f - waveEnergy * 3.4f
            sloshPhase += dtSec * sloshFreq
        }
        if (sloshAmp > 0.008f) {
            sloshAmp *= (1f - dtSec * 1.9f).coerceIn(0f, 1f)
        } else {
            sloshAmp = 0f
        }
        if (vertSloshAmp > 0.008f) {
            vertSloshAmp *= (1f - dtSec * 2.1f).coerceIn(0f, 1f)
        } else {
            vertSloshAmp = 0f
        }

        // Step zero-alloc ballistic spray pool (spawn from wave crest + gravity pull)
        sprayCooldown = (sprayCooldown - dtSec).coerceAtLeast(0f)
        if (waveEnergy > mode.sprayThreshold && sprayCooldown <= 0f && lastKeyCount > 0) {
            sprayCooldown = 0.045f
            var spawned = 0
            for (p in 0 until SPRAY_POOL_SIZE) {
                if (spawned >= 3) break
                if (sprayLife[p] <= 0f) {
                    sprayKeyIdx[p] = (nextUnitFloat() * lastKeyCount).toInt().coerceIn(0, lastKeyCount - 1)
                    sprayNormX[p] = (nextUnitFloat() - 0.5f) * 0.62f
                    sprayOffYDp[p] = 0f
                    sprayVxNorm[p] = (nextUnitFloat() - 0.5f) * 0.65f + sloshDirX * 0.35f * waveEnergy
                    sprayVyDp[p] = -(38f + nextUnitFloat() * 42f) * (0.65f + waveEnergy * 0.55f)
                    val maxL = 0.34f + nextUnitFloat() * 0.24f
                    sprayMaxLife[p] = maxL
                    sprayLife[p] = maxL
                    sprayRadiusDp[p] = 1.05f + nextUnitFloat() * 1.0f
                    spawned++
                }
            }
        }
        var anySpray = false
        for (p in 0 until SPRAY_POOL_SIZE) {
            val l = sprayLife[p]
            if (l > 0f) {
                val nl = l - dtSec
                sprayLife[p] = nl
                if (nl > 0f) {
                    anySpray = true
                    sprayNormX[p] += sprayVxNorm[p] * dtSec
                    sprayOffYDp[p] += sprayVyDp[p] * dtSec
                    sprayVyDp[p] += 185f * dtSec
                } else {
                    sprayKeyIdx[p] = -1
                }
            }
        }
        hasActiveSpray = anySpray

        val springMoving = abs(springVelX) + abs(springVelY) > 0.01f ||
            abs(bounceY) > 0.005f || abs(bounceVelY) > 0.02f || anySpray
        return registered || sloshAmp > 0.008f || vertSloshAmp > 0.008f || springMoving
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event ?: return
        if (event.sensor.type == Sensor.TYPE_LINEAR_ACCELERATION) {
            // Crisp shake impulse unaffected by TYPE_GRAVITY's low-pass filter,
            // remapped for current display rotation so portrait & landscape feel identical.
            val lx: Float
            val ly: Float
            when (screenRotation) {
                android.view.Surface.ROTATION_90 -> {
                    lx = event.values[1]
                    ly = event.values[0]
                }
                android.view.Surface.ROTATION_180 -> {
                    lx = -event.values[0]
                    ly = -event.values[1]
                }
                android.view.Surface.ROTATION_270 -> {
                    lx = -event.values[1]
                    ly = -event.values[0]
                }
                else -> {
                    lx = event.values[0]
                    ly = event.values[1]
                }
            }
            val lMag = kotlin.math.sqrt(lx * lx + ly * ly)
            val mode = liquidMotionMode
            // Scale shake sensitivity and impulse by user's Calm / Balanced / Playful preset
            if (lMag > mode.shakeMagThreshold) {
                if (abs(lx) > mode.shakeAxisThreshold) {
                    val hBoost = ((abs(lx) - mode.shakeAxisThreshold) / mode.shakeDivisorX).coerceIn(0f, 0.85f)
                    sloshAmp = (sloshAmp + hBoost).coerceAtMost(1.0f)
                    sloshDirX = if (lx > 0f) -1f else 1f
                    springVelX = (springVelX + (-lx * mode.shakeVelMul)).coerceIn(-mode.springClampX, mode.springClampX)
                }
                if (abs(ly) > mode.shakeAxisThreshold) {
                    bounceVelY = (bounceVelY + (-ly * mode.shakeVelMul)).coerceIn(-mode.springClampY, mode.springClampY)
                    val vBoost = ((abs(ly) - mode.shakeAxisThreshold) / mode.shakeDivisorY).coerceIn(0f, 0.85f)
                    vertSloshAmp = (vertSloshAmp + vBoost).coerceAtMost(1.0f)
                }
            }
            return
        }
        val g = 9.80665f
        val az = if (event.values.size > 2) event.values[2] else 0f
        flatness = (abs(az) / g).coerceIn(0f, 1f)
        // Remap gravity vector for current display rotation (portrait & landscape accurate)
        val ax: Float
        val ay: Float
        when (screenRotation) {
            android.view.Surface.ROTATION_90 -> {
                ax = event.values[1]
                ay = event.values[0]
            }
            android.view.Surface.ROTATION_180 -> {
                ax = -event.values[0]
                ay = -event.values[1]
            }
            android.view.Surface.ROTATION_270 -> {
                ax = -event.values[1]
                ay = -event.values[0]
            }
            else -> {
                ax = event.values[0]
                ay = event.values[1]
            }
        }
        // Convert phone roll/pitch to keyboard-friendly normalized [-1, 1] without any
        // artificial offset that would put normal ~20° typing posture at the atan2(0,0) singularity.
        val rawX = (-ax / g).coerceIn(-1f, 1f)
        val rawYRaw = (ay / g).coerceIn(-1f, 1f)
        val inPlaneMag = kotlin.math.sqrt(rawX * rawX + rawYRaw * rawYRaw)
        // When the phone rests nearly flat on a desk/hand, bias smoothly toward upright bottom
        // instead of letting sensor noise flip the water 180° upside down.
        val rawY = if (inPlaneMag < 0.22f) {
            val blend = (inPlaneMag / 0.22f).coerceIn(0f, 1f)
            0.32f * (1f - blend) + rawYRaw * blend
        } else {
            rawYRaw
        }

        val now = SystemClock.uptimeMillis()
        val alpha = 0.16f
        val newX = tiltX + (rawX - tiltX) * alpha
        val newY = tiltY + (rawY - tiltY) * alpha

        val dx = rawX - prevRawX
        val dy = rawY - prevRawY
        prevRawX = rawX
        prevRawY = rawY

        velX = velX * 0.6f + (dx * 8f).coerceIn(-1.5f, 1.5f) * 0.4f
        velY = velY * 0.6f + (dy * 8f).coerceIn(-1.5f, 1.5f) * 0.4f

        val shake = abs(dx) + abs(dy)
        if (shake > 0.06f) {
            sloshAmp = (sloshAmp + shake * 1.1f).coerceAtMost(1.0f)
            if (abs(dx) > 0.02f) sloshDirX = if (dx > 0f) -1f else 1f
        }

        tiltX = newX
        tiltY = newY
        hasSensorSample = true
        lastSensorMs = now
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    companion object {
        const val SPRAY_POOL_SIZE: Int = 24
    }
}
