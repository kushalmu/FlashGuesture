package com.kushal.lumen.engine

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.core.content.ContextCompat
import com.kushal.lumen.data.CustomGesture
import com.kushal.lumen.data.GestureCatalog
import com.kushal.lumen.data.GestureCategory
import com.kushal.lumen.data.GestureConfig
import com.kushal.lumen.data.GestureId
import com.kushal.lumen.data.TelemetrySnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.log10
import kotlin.math.sqrt

/**
 * High-efficiency 25-gesture sensor fusion & Audio DSP engine.
 * - Dynamically starts/stops AudioRecord and adapts IMU sampling rate based ONLY on armed gestures
 *   (0/25 armed = ultra-low idle CPU so the Compose UI runs buttery smooth at 120 FPS).
 * - Value-equal TelemetrySnapshot with 120ms throttle eliminates unnecessary recompositions.
 */
class GestureEngine(
    private val context: Context,
    private val onGestureTriggered: (GestureId, Float, String) -> Unit,
    private val onCustomGestureTriggered: (String) -> Unit,
    private val onRotaryDelta: (Float) -> Unit,
    private val isTorchOn: () -> Boolean
) : SensorEventListener {

    private val sensorManager = context.getSystemService(SensorManager::class.java)
    private val fft = FftProcessor(512)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private var audioJob: Job? = null
    private var running = false
    private var highRateActive = false
    private var registeredMask = -1

    @Volatile
    var configs: Map<GestureId, GestureConfig> = GestureCatalog.all.associate {
        it.id to GestureConfig(false, it.defaultSensitivity, it.defaultAction)
    }
        set(value) {
            field = value
            if (running) reconfigureSensors()
        }

    @Volatile
    var customGestures: List<CustomGesture> = emptyList()
        set(value) {
            field = value
            if (running) reconfigureSensors()
        }

    @Volatile var pocketGuardEnabled: Boolean = true

    // Live sensor state (kept in primitives — zero GC allocation per event!)
    private val accelVec = FloatArray(3) { if (it == 2) 9.81f else 0f }
    private val magVec = FloatArray(3)
    private val gravity = FloatArray(3) { if (it == 2) 9.81f else 0f }
    private val rotMatrix = FloatArray(9)
    private val orientation = FloatArray(3)

    private var ax = 0f; private var ay = 0f; private var az = 9.81f
    private var prevAz = 9.81f
    private var prevAccelTsNs = 0L
    private var linMag = 0f
    private var gx = 0f; private var gy = 0f; private var gz = 0f
    private var tiltRoll = 0f; private var tiltPitch = 0f; private var prevTiltPitch = 0f
    private var proxCm = 5f; private var proxMaxRange = 5f; private var proxNear = false
    private var lux = 120f
    private var magUt = 45f
    private var azimuthDeg = 0f

    // Custom Gesture 3-take recording & live 32-frame matching buffers
    private val customAccelRing = FloatArray(CustomTemplateMatcher.FRAMES)
    private val customGyroRing = FloatArray(CustomTemplateMatcher.FRAMES)
    private var customCursor = 0
    private val lastCustomFireMs = mutableMapOf<String, Long>()

    @Volatile private var recordingTake = false
    private val currentTakeSamples = mutableListOf<ImuSample>()
    @Volatile private var practiceTemplate: CustomGesture? = null
    private val _liveRecordingPath = MutableStateFlow<List<Pair<Float, Float>>>(emptyList())
    val liveRecordingPath: StateFlow<List<Pair<Float, Float>>> = _liveRecordingPath.asStateFlow()
    private val _practiceMatchScore = MutableStateFlow(0f)
    val practiceMatchScore: StateFlow<Float> = _practiceMatchScore.asStateFlow()

    private var lastPublishMs = 0L
    private var sensorSamples = 0
    private var lastHzTickMs = System.currentTimeMillis()
    private var currentHz = 0

    @Volatile private var audioDb = -60
    @Volatile private var audioNoiseFloor = 0.025f
    @Volatile private var micRunning = false

    private val lastFireMs = mutableMapOf<GestureId, Long>()
    private var lastTriggeredId: GestureId? = null
    private var lastTriggeredCustomId: String? = null
    private var lastTriggeredName: String? = null
    private var lastTriggeredAtMs = 0L

    // State machines
    private var lastChopSign = 0; private var chopCount = 0; private var firstChopMs = 0L; private var lastChopPeakMs = 0L
    private val shakePeaks = ArrayDeque<Long>(); private var lastShakePeakMs = 0L
    private val knockPeaks = ArrayDeque<Long>(); private var lastKnockPeakMs = 0L
    private var freeFallStartMs = 0L; private var inFreeFall = false
    private var twistFirstSign = 0; private var twistStartMs = 0L
    private var barrelAngleRad = 0f; private var tableSpinRad = 0f; private var lastGyroTsNs = 0L
    private var faceDownStartMs = 0L; private var faceDownFired = false
    private var prevProxNear = false; private var proxNearStartMs = 0L; private var palmHoldFired = false
    private val proxWaveEdges = ArrayDeque<Long>()
    private var magnetLatched = false
    private var northLockStartMs = 0L
    private val clapPeaks = ArrayDeque<Long>(); private var lastClapPeakMs = 0L; private var lastDoubleClapMs = 0L
    private var whistleStartMs = 0L; private var voiceStartMs = 0L
    private var lastVolClickMs = 0L

    private val _telemetry = MutableStateFlow(TelemetrySnapshot())
    val telemetry: StateFlow<TelemetrySnapshot> = _telemetry.asStateFlow()

    fun hasMicPermission(): Boolean = ContextCompat.checkSelfPermission(
        context, Manifest.permission.RECORD_AUDIO
    ) == PackageManager.PERMISSION_GRANTED

    fun start() {
        if (running) return
        running = true
        reconfigureSensors()
        publishTelemetry(force = true)
    }

    fun startAudioLoopIfPermitted() {
        if (!running) return
        reconfigureSensors()
    }

    private fun needsHighRateImu(): Boolean = recordingTake || practiceTemplate != null ||
        customGestures.any { it.enabled } ||
        configs.any { (id, cfg) ->
            if (!cfg.enabled) return@any false
            val cat = GestureCatalog.byId[id]?.category
            cat == GestureCategory.MOTION || cat == GestureCategory.GYRO || id == GestureId.DARK_PICKUP
        }

    private fun needsMic(): Boolean = configs.any { (id, cfg) ->
        cfg.enabled && GestureCatalog.byId[id]?.category == GestureCategory.ACOUSTIC
    }

    private fun reconfigureSensors() {
        val sm = sensorManager ?: return
        val wantHighRate = needsHighRateImu()
        val needMag = enabled(GestureId.MAGNET_SNAP) || enabled(GestureId.COMPASS_NORTH_LOCK)
        val needProx = enabled(GestureId.PROXIMITY_WAVE) || enabled(GestureId.PALM_HOLD_DIM) ||
            enabled(GestureId.CLAP_WAVE_COMBO) || enabled(GestureId.DARK_PICKUP) || pocketGuardEnabled
        val mask = (if (wantHighRate) 1 else 0) or (if (needMag) 2 else 0) or (if (needProx) 4 else 0)

        if (mask != registeredMask) {
            sm.unregisterListener(this)
            highRateActive = wantHighRate
            registeredMask = mask
            val imuRate = if (wantHighRate) SensorManager.SENSOR_DELAY_GAME else SensorManager.SENSOR_DELAY_UI
            sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let { sm.registerListener(this, it, imuRate) }
            if (wantHighRate) {
                sm.getDefaultSensor(Sensor.TYPE_GYROSCOPE)?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
            }
            if (needMag) {
                sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
            }
            if (needProx) {
                sm.getDefaultSensor(Sensor.TYPE_PROXIMITY)?.let {
                    proxMaxRange = it.maximumRange.coerceAtLeast(1f)
                    sm.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
                }
            }
            sm.getDefaultSensor(Sensor.TYPE_LIGHT)?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL) }
        }

        if (needsMic() && hasMicPermission()) {
            if (audioJob?.isActive != true) {
                audioJob = scope.launch { runAudioDsp() }
            }
        } else {
            audioJob?.cancel()
            audioJob = null
            micRunning = false
        }
    }

    fun stop() {
        running = false
        highRateActive = false
        registeredMask = -1
        sensorManager?.unregisterListener(this)
        audioJob?.cancel()
        audioJob = null
        micRunning = false
        currentHz = 0
        publishTelemetry(force = true)
    }

    fun simulateGesture(id: GestureId) {
        val now = System.currentTimeMillis()
        lastTriggeredId = id
        lastTriggeredAtMs = now
        onGestureTriggered(id, 1f, "Simulated")
        publishTelemetry(force = true)
    }

    fun startRecordingTake() {
        synchronized(currentTakeSamples) { currentTakeSamples.clear() }
        _liveRecordingPath.value = emptyList()
        recordingTake = true
        reconfigureSensors()
    }

    fun finishRecordingTake(): List<ImuSample> {
        recordingTake = false
        val copy = synchronized(currentTakeSamples) { currentTakeSamples.toList() }
        reconfigureSensors()
        return copy
    }

    fun setPracticeTemplate(custom: CustomGesture?) {
        practiceTemplate = custom
        _practiceMatchScore.value = 0f
        reconfigureSensors()
    }

    fun simulateCustomGesture(id: String) {
        onCustomGestureTriggered(id)
        val name = customGestures.firstOrNull { it.id == id }?.name ?: "Custom"
        lastTriggeredId = null
        lastTriggeredCustomId = id
        lastTriggeredName = name
        lastTriggeredAtMs = System.currentTimeMillis()
        publishTelemetry(force = true)
    }

    fun onVolumeKeyDown(): Boolean {
        val cfg = configs[GestureId.VOLUME_DOUBLE_CLICK] ?: return false
        if (!cfg.enabled) return false
        val now = System.currentTimeMillis()
        val windowMs = (480 - cfg.sensitivity * 180).toLong().coerceIn(260L, 480L)
        return if (now - lastVolClickMs in 45L..windowMs) {
            lastVolClickMs = 0L
            fireIfReady(GestureId.VOLUME_DOUBLE_CLICK, 0.98f, "Double volume tap", ignorePocket = true)
            true
        } else {
            lastVolClickMs = now
            false
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    override fun onSensorChanged(event: SensorEvent) {
        val now = System.currentTimeMillis()
        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                sensorSamples++
                ax = event.values[0]; ay = event.values[1]; az = event.values[2]
                accelVec[0] = ax; accelVec[1] = ay; accelVec[2] = az
                val alpha = 0.80f
                gravity[0] = alpha * gravity[0] + (1f - alpha) * ax
                gravity[1] = alpha * gravity[1] + (1f - alpha) * ay
                gravity[2] = alpha * gravity[2] + (1f - alpha) * az

                val lx = ax - gravity[0]
                val ly = ay - gravity[1]
                val lz = az - gravity[2]
                linMag = sqrt(lx * lx + ly * ly + lz * lz)

                val dtSec = if (prevAccelTsNs == 0L) 0.02f else ((event.timestamp - prevAccelTsNs) / 1e9f).coerceIn(0.004f, 0.2f)
                prevAccelTsNs = event.timestamp
                val rawMag = sqrt(ax * ax + ay * ay + az * az)
                val jerkZ = abs(az - prevAz) / dtSec
                prevAz = az

                prevTiltPitch = tiltPitch
                tiltRoll = atan2(ax.toDouble(), az.toDouble()).toFloat()
                tiltPitch = atan2(ay.toDouble(), sqrt((ax * ax + az * az).toDouble())).toFloat()

                if (now - lastHzTickMs >= 1000L) {
                    currentHz = sensorSamples.coerceIn(1, 240)
                    sensorSamples = 0
                    lastHzTickMs = now
                }

                if (highRateActive) {
                    detectMotoChop(lx, now)
                    detectShakes(linMag, now)
                    detectKnocks(jerkZ, linMag, now)
                    detectFreeFallCatch(rawMag, now)
                    detectDarkPickup(now)
                    processCustomWindow(lx, ly, lz, now)
                }
                detectFlipFaceDown(az, now)
                checkPalmHoldDwell(now)
                if (enabled(GestureId.COMPASS_NORTH_LOCK)) updateAzimuthAndNorth(now)
                publishTelemetry(force = false)
            }

            Sensor.TYPE_GYROSCOPE -> {
                gx = event.values[0]; gy = event.values[1]; gz = event.values[2]
                val dtSec = if (lastGyroTsNs == 0L) 0.02f else ((event.timestamp - lastGyroTsNs) / 1e9f).coerceIn(0.004f, 0.15f)
                lastGyroTsNs = event.timestamp
                detectWristTwist(gy, now)
                detectRotaryDimmer(gy, dtSec)
                detectSkyFlick(gx, now)
                detectBarrelRoll(gy, dtSec)
                detectSideTiltMode(gz, now)
                detectTableSpin(gz, dtSec)
            }

            Sensor.TYPE_MAGNETIC_FIELD -> {
                magVec[0] = event.values[0]; magVec[1] = event.values[1]; magVec[2] = event.values[2]
                magUt = sqrt(magVec[0] * magVec[0] + magVec[1] * magVec[1] + magVec[2] * magVec[2])
                if (enabled(GestureId.MAGNET_SNAP)) {
                    val threshold = 145f - sens(GestureId.MAGNET_SNAP) * 60f // 85..145 uT
                    if (!magnetLatched && magUt > threshold) {
                        magnetLatched = true
                        fireIfReady(GestureId.MAGNET_SNAP, 0.96f, "${magUt.toInt()} µT", ignorePocket = true)
                    } else if (magnetLatched && magUt < threshold * 0.72f) {
                        magnetLatched = false
                    }
                }
            }

            Sensor.TYPE_PROXIMITY -> {
                proxCm = event.values[0]
                proxNear = proxCm < (proxMaxRange * 0.65f).coerceAtLeast(1.5f) && proxCm < 4.5f
                if (proxNear && !prevProxNear) {
                    proxNearStartMs = now
                    palmHoldFired = false
                }
                if (prevProxNear && !proxNear) {
                    // Check Clap + Wave fusion combo first!
                    if (enabled(GestureId.CLAP_WAVE_COMBO) && now - lastDoubleClapMs in 80L..2800L) {
                        lastDoubleClapMs = 0L
                        fireIfReady(GestureId.CLAP_WAVE_COMBO, 0.97f, "Clap + Wave unlock", ignorePocket = true)
                    }
                    // Standard IR Double-Wave
                    proxWaveEdges.addLast(now)
                    while (proxWaveEdges.isNotEmpty() && now - proxWaveEdges.first() > 1300L) proxWaveEdges.removeFirst()
                    if (enabled(GestureId.PROXIMITY_WAVE) && proxWaveEdges.size >= 2) {
                        proxWaveEdges.clear()
                        fireIfReady(GestureId.PROXIMITY_WAVE, 0.94f, "Double IR wave", ignorePocket = true)
                    }
                }
                prevProxNear = proxNear
                publishTelemetry(force = true)
            }

            Sensor.TYPE_LIGHT -> {
                lux = event.values[0].coerceAtLeast(0f)
            }
        }
    }

    private fun isPocketBlocked(): Boolean = pocketGuardEnabled && proxNear && lux < 5f
    private fun sens(id: GestureId): Float = configs[id]?.sensitivity ?: 0.55f
    private fun enabled(id: GestureId): Boolean = configs[id]?.enabled == true

    private fun detectMotoChop(lx: Float, now: Long) {
        if (!enabled(GestureId.MOTO_CHOP)) return
        val t = 13.5f - sens(GestureId.MOTO_CHOP) * 5.8f
        if (abs(lx) > t && abs(gy) > 1.2f && now - lastChopPeakMs > 120L) {
            val sign = if (lx > 0f) 1 else -1
            lastChopPeakMs = now
            if (chopCount == 0 || now - firstChopMs > 720L) {
                chopCount = 1; firstChopMs = now; lastChopSign = sign
            } else if (sign != lastChopSign && now - firstChopMs >= 140L) {
                chopCount = 0
                fireIfReady(GestureId.MOTO_CHOP, 0.92f, "Chop")
            }
        }
    }

    private fun detectShakes(mag: Float, now: Long) {
        val dbl = enabled(GestureId.DOUBLE_SHAKE)
        val tri = enabled(GestureId.TRIPLE_SHAKE_SOS)
        if (!dbl && !tri) return
        val baseT = 15.5f - sens(GestureId.DOUBLE_SHAKE) * 6.5f
        if (mag > baseT && now - lastShakePeakMs > 135L) {
            lastShakePeakMs = now
            shakePeaks.addLast(now)
            while (shakePeaks.isNotEmpty() && now - shakePeaks.first() > 1200L) shakePeaks.removeFirst()
            if (tri && shakePeaks.size >= 3 && mag > baseT * 1.05f) {
                shakePeaks.clear()
                fireIfReady(GestureId.TRIPLE_SHAKE_SOS, 0.96f, "Triple shake SOS")
                return
            }
            if (dbl && shakePeaks.size >= 2) {
                val span = now - shakePeaks.first()
                if (span in 160L..700L && (!tri || mag < baseT * 1.38f)) {
                    fireIfReady(GestureId.DOUBLE_SHAKE, 0.88f, "Double shake")
                    if (!tri) shakePeaks.clear()
                }
            }
        }
    }

    private fun detectKnocks(jerkZ: Float, mag: Float, now: Long) {
        val dbl = enabled(GestureId.DOUBLE_KNOCK)
        val quad = enabled(GestureId.QUAD_KNOCK_SOS)
        if (!dbl && !quad) return
        val thresh = 210f - sens(if (dbl) GestureId.DOUBLE_KNOCK else GestureId.QUAD_KNOCK_SOS) * 105f
        if (jerkZ > thresh && mag < 14f && now - lastKnockPeakMs > 95L) {
            lastKnockPeakMs = now
            knockPeaks.addLast(now)
            while (knockPeaks.isNotEmpty() && now - knockPeaks.first() > 1250L) knockPeaks.removeFirst()
            if (quad && knockPeaks.size >= 4) {
                knockPeaks.clear()
                fireIfReady(GestureId.QUAD_KNOCK_SOS, 0.94f, "Quad knock SOS")
                return
            }
            if (dbl && knockPeaks.size >= 2 && now - knockPeaks.first() <= 520L) {
                if (!quad) knockPeaks.clear()
                fireIfReady(GestureId.DOUBLE_KNOCK, 0.86f, "Back knock")
            }
        }
    }

    private fun detectFreeFallCatch(rawMag: Float, now: Long) {
        if (!enabled(GestureId.FREE_FALL_CATCH)) return
        val lowG = 2.6f + sens(GestureId.FREE_FALL_CATCH) * 1.4f
        if (!inFreeFall && rawMag < lowG) {
            inFreeFall = true; freeFallStartMs = now
        } else if (inFreeFall) {
            val elapsed = now - freeFallStartMs
            if (elapsed > 420L) inFreeFall = false
            else if (rawMag > 13.5f && elapsed >= 65L) {
                inFreeFall = false
                fireIfReady(GestureId.FREE_FALL_CATCH, 0.92f, "Catch flare")
            }
        }
    }

    private fun detectWristTwist(omegaY: Float, now: Long) {
        if (!enabled(GestureId.WRIST_TWIST)) return
        val t = 6.2f - sens(GestureId.WRIST_TWIST) * 2.8f
        if (abs(omegaY) > t) {
            val sign = if (omegaY > 0f) 1 else -1
            if (twistFirstSign == 0 || now - twistStartMs > 480L) {
                twistFirstSign = sign; twistStartMs = now
            } else if (sign != twistFirstSign && now - twistStartMs in 70L..480L) {
                twistFirstSign = 0
                fireIfReady(GestureId.WRIST_TWIST, 0.9f, "Wrist twist")
            }
        }
    }

    private fun detectRotaryDimmer(omegaY: Float, dtSec: Float) {
        if (!enabled(GestureId.ROTARY_DIMMER) || !isTorchOn()) return
        if (abs(omegaY) in 0.65f..3.1f) {
            val gain = 0.28f + sens(GestureId.ROTARY_DIMMER) * 0.34f
            onRotaryDelta(-omegaY * dtSec * gain)
        }
    }

    private fun detectSkyFlick(omegaX: Float, now: Long) {
        if (!enabled(GestureId.SKY_FLICK)) return
        val t = 6.0f - sens(GestureId.SKY_FLICK) * 2.6f
        if (abs(omegaX) > t && now - (lastFireMs[GestureId.SKY_FLICK] ?: 0L) > 950L) {
            fireIfReady(GestureId.SKY_FLICK, 0.88f, if (omegaX > 0f) "UP" else "DOWN")
        }
    }

    private fun detectBarrelRoll(omegaY: Float, dtSec: Float) {
        if (!enabled(GestureId.BARREL_ROLL)) return
        barrelAngleRad = (barrelAngleRad + omegaY * dtSec) * 0.985f
        val targetRad = Math.toRadians(280.0 - sens(GestureId.BARREL_ROLL) * 80.0).toFloat()
        if (abs(barrelAngleRad) >= targetRad) {
            barrelAngleRad = 0f
            fireIfReady(GestureId.BARREL_ROLL, 0.91f, "Barrel roll")
        }
    }

    private fun detectSideTiltMode(omegaZ: Float, now: Long) {
        if (!enabled(GestureId.SIDE_TILT_MODE)) return
        val t = 5.4f - sens(GestureId.SIDE_TILT_MODE) * 2.2f
        if (abs(omegaZ) > t && linMag < 12f && now - (lastFireMs[GestureId.SIDE_TILT_MODE] ?: 0L) > 900L) {
            fireIfReady(GestureId.SIDE_TILT_MODE, 0.88f, "Mode cycle")
        }
    }

    private fun detectTableSpin(omegaZ: Float, dtSec: Float) {
        if (!enabled(GestureId.TABLE_SPIN)) return
        if (az > 7.5f) {
            tableSpinRad = (tableSpinRad + omegaZ * dtSec) * 0.985f
            val targetRad = Math.toRadians(190.0 - sens(GestureId.TABLE_SPIN) * 60.0).toFloat()
            if (abs(tableSpinRad) >= targetRad) {
                tableSpinRad = 0f
                fireIfReady(GestureId.TABLE_SPIN, 0.92f, "Table spin", ignorePocket = true)
            }
        } else {
            tableSpinRad *= 0.85f
        }
    }

    private fun detectFlipFaceDown(azVal: Float, now: Long) {
        if (!enabled(GestureId.FLIP_FACE_DOWN)) return
        val threshold = -7.6f - (1f - sens(GestureId.FLIP_FACE_DOWN)) * 1.6f
        if (azVal < threshold) {
            if (faceDownStartMs == 0L) faceDownStartMs = now
            if (now - faceDownStartMs >= 360L && !faceDownFired && isTorchOn()) {
                faceDownFired = true
                fireIfReady(GestureId.FLIP_FACE_DOWN, 0.96f, "Face down", ignorePocket = true)
            }
        } else if (azVal > -4.5f) {
            faceDownStartMs = 0L; faceDownFired = false
        }
    }

    private fun checkPalmHoldDwell(now: Long) {
        if (!enabled(GestureId.PALM_HOLD_DIM) || !proxNear || palmHoldFired) return
        val held = now - proxNearStartMs
        if (held in 520L..1400L && lux > 3f) {
            palmHoldFired = true
            fireIfReady(GestureId.PALM_HOLD_DIM, 0.9f, "Palm hold", ignorePocket = true)
        }
    }

    private fun detectDarkPickup(now: Long) {
        if (!enabled(GestureId.DARK_PICKUP)) return
        val darkT = 6f + sens(GestureId.DARK_PICKUP) * 12f
        val dPitch = abs(tiltPitch - prevTiltPitch)
        if (lux < darkT && !proxNear && !isTorchOn() && dPitch > 0.12f && linMag > 1.8f &&
            now - (lastFireMs[GestureId.DARK_PICKUP] ?: 0L) > 4000L
        ) {
            fireIfReady(GestureId.DARK_PICKUP, 0.88f, "Dark pickup")
        }
    }

    private fun updateAzimuthAndNorth(now: Long) {
        if (SensorManager.getRotationMatrix(rotMatrix, null, accelVec, magVec)) {
            SensorManager.getOrientation(rotMatrix, orientation)
            val deg = ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
            azimuthDeg = deg
            val facingNorth = (deg <= 12f || deg >= 348f) && az > 7.5f
            if (facingNorth) {
                if (northLockStartMs == 0L) northLockStartMs = now
                if (now - northLockStartMs >= 650L) {
                    northLockStartMs = 0L
                    fireIfReady(GestureId.COMPASS_NORTH_LOCK, 0.9f, "North ${deg.toInt()}°", ignorePocket = true)
                }
            } else {
                northLockStartMs = 0L
            }
        }
    }

    private fun fireIfReady(id: GestureId, confidence: Float, detail: String, ignorePocket: Boolean = false) {
        val now = System.currentTimeMillis()
        val cooldown = when (id) {
            GestureId.ROTARY_DIMMER -> 0L
            GestureId.DOUBLE_KNOCK, GestureId.FINGER_SNAP -> 550L
            GestureId.MAGNET_SNAP -> 1400L
            else -> 780L
        }
        if (now - (lastFireMs[id] ?: 0L) < cooldown) return
        if (!ignorePocket && isPocketBlocked()) {
            lastFireMs[id] = now
            return
        }
        lastFireMs[id] = now
        lastTriggeredId = id
        lastTriggeredCustomId = null
        lastTriggeredName = GestureCatalog.byId[id]?.name
        lastTriggeredAtMs = now
        onGestureTriggered(id, confidence, detail)
        publishTelemetry(force = true)
    }

    private fun processCustomWindow(lx: Float, ly: Float, lz: Float, now: Long) {
        val gMag = sqrt(gx * gx + gy * gy + gz * gz)
        if (recordingTake) {
            synchronized(currentTakeSamples) {
                if (currentTakeSamples.size < 160) {
                    currentTakeSamples.add(ImuSample(lx, ly, lz, linMag, gMag))
                    if (currentTakeSamples.size % 2 == 0) {
                        val pts = currentTakeSamples.takeLast(32).map { (it.lx / 14f).coerceIn(-1f, 1f) to (it.ly / 14f).coerceIn(-1f, 1f) }
                        _liveRecordingPath.value = pts
                    }
                }
            }
        }

        val hasArmedCustom = customGestures.any { it.enabled }
        val practice = practiceTemplate
        if (!hasArmedCustom && practice == null) return

        val n = CustomTemplateMatcher.FRAMES
        customAccelRing[customCursor] = linMag
        customGyroRing[customCursor] = gMag
        customCursor = (customCursor + 1) % n

        val winA = FloatArray(n)
        val winG = FloatArray(n)
        for (i in 0 until n) {
            val idx = (customCursor + i) % n
            winA[i] = customAccelRing[idx]
            winG[i] = customGyroRing[idx]
        }

        if (practice != null) {
            val score = CustomTemplateMatcher.matchScore(winA, winG, practice.template, practice.minEnergy)
            _practiceMatchScore.value = score
        }

        if (hasArmedCustom) {
            for (cg in customGestures) {
                if (!cg.enabled) continue
                val cooldown = lastCustomFireMs[cg.id] ?: 0L
                if (now - cooldown < 950L) continue
                val needed = 0.86f - cg.sensitivity * 0.28f // 0.58..0.86
                val score = CustomTemplateMatcher.matchScore(winA, winG, cg.template, cg.minEnergy)
                if (score >= needed && !isPocketBlocked()) {
                    lastCustomFireMs[cg.id] = now
                    lastTriggeredId = null
                    lastTriggeredCustomId = cg.id
                    lastTriggeredName = cg.name
                    lastTriggeredAtMs = now
                    onCustomGestureTriggered(cg.id)
                    publishTelemetry(force = true)
                    break
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun runAudioDsp() {
        val sampleRate = 16000
        val frameSize = 512
        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(frameSize * 4)

        val recorder = runCatching {
            AudioRecord(MediaRecorder.AudioSource.MIC, sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, minBuf)
        }.getOrNull() ?: return
        if (recorder.state != AudioRecord.STATE_INITIALIZED) { recorder.release(); return }

        val buffer = ShortArray(frameSize)
        micRunning = true
        runCatching { recorder.startRecording() }
        try {
            while (scope.isActive && running && needsMic()) {
                val read = recorder.read(buffer, 0, frameSize)
                if (read <= 0) continue
                var sumSq = 0.0; var peak = 0
                for (i in 0 until read) {
                    val v = buffer[i].toInt(); val av = abs(v)
                    if (av > peak) peak = av
                    val n = v / 32768.0; sumSq += n * n
                }
                val rms = sqrt(sumSq / read).toFloat()
                val crest = if (rms > 1e-4f) ((peak / 32768f) / rms).coerceIn(1f, 16f) else 1f
                audioDb = (20.0 * log10(rms.coerceAtLeast(1e-4f))).toInt().coerceIn(-65, 0)
                audioNoiseFloor = if (rms < audioNoiseFloor * 2.2f) {
                    (audioNoiseFloor * 0.96f + rms * 0.04f)
                } else {
                    (audioNoiseFloor * 0.996f + rms * 0.004f)
                }.coerceIn(0.012f, 0.25f)

                val features = fft.analyze(buffer, read, sampleRate)
                val now = System.currentTimeMillis()
                evaluateAcoustic(rms, crest, features, now)
            }
        } finally {
            micRunning = false
            runCatching { recorder.stop() }
            recorder.release()
        }
    }

    private fun evaluateAcoustic(rms: Float, crest: Float, f: FftProcessor.AcousticFeatures, now: Long) {
        val ratioToFloor = rms / audioNoiseFloor.coerceAtLeast(0.015f)
        val dblClap = enabled(GestureId.DOUBLE_CLAP)
        val triClap = enabled(GestureId.TRIPLE_CLAP_TURBO)
        val combo = enabled(GestureId.CLAP_WAVE_COMBO)
        if (dblClap || triClap || combo) {
            val s = sens(GestureId.DOUBLE_CLAP)
            if (ratioToFloor > (5.4f - s * 2.5f) && crest > (3.1f - s * 0.7f) && rms > (0.14f - s * 0.07f) && now - lastClapPeakMs > 150L) {
                lastClapPeakMs = now
                clapPeaks.addLast(now)
                while (clapPeaks.isNotEmpty() && now - clapPeaks.first() > 1280L) clapPeaks.removeFirst()
                if (triClap && clapPeaks.size >= 3) {
                    clapPeaks.clear()
                    fireIfReady(GestureId.TRIPLE_CLAP_TURBO, 0.95f, "Triple clap")
                } else if (clapPeaks.size == 2 && (now - clapPeaks.first()) in 160L..700L) {
                    lastDoubleClapMs = now
                    if (dblClap) fireIfReady(GestureId.DOUBLE_CLAP, 0.9f, "Double clap")
                    if (!triClap) clapPeaks.clear()
                }
            }
        }

        if (enabled(GestureId.FINGER_SNAP)) {
            val s = sens(GestureId.FINGER_SNAP)
            if (rms > (0.11f - s * 0.05f) && crest > (3.6f - s * 0.8f) && f.highBandRatio > (0.62f - s * 0.24f) && ratioToFloor > 2.4f) {
                fireIfReady(GestureId.FINGER_SNAP, 0.88f, "Snap")
            }
        }
        if (enabled(GestureId.WHISTLE_TONE)) {
            val s = sens(GestureId.WHISTLE_TONE)
            if (f.tonePeakRatio > (8.5f - s * 3.8f) && f.dominantFreqHz in 1050f..3350f && rms > 0.045f) {
                if (whistleStartMs == 0L) whistleStartMs = now
                if (now - whistleStartMs >= 270L) {
                    whistleStartMs = 0L
                    fireIfReady(GestureId.WHISTLE_TONE, 0.92f, "Whistle")
                }
            } else whistleStartMs = 0L
        }
        if (enabled(GestureId.VOICE_BURST)) {
            val s = sens(GestureId.VOICE_BURST)
            if (ratioToFloor > (6.2f - s * 2.8f) && rms > 0.16f && crest < 3.4f) {
                if (voiceStartMs == 0L) voiceStartMs = now
                if (now - voiceStartMs in 180L..600L) {
                    voiceStartMs = 0L
                    fireIfReady(GestureId.VOICE_BURST, 0.86f, "Voice cue")
                }
            } else voiceStartMs = 0L
        }
    }

    private fun publishTelemetry(force: Boolean) {
        val now = System.currentTimeMillis()
        if (!force && now - lastPublishMs < 250L) return
        lastPublishMs = now
        val next = TelemetrySnapshot(
            proximityNear = proxNear,
            pocketBlocked = isPocketBlocked(),
            micPermissionGranted = hasMicPermission(),
            micRunning = micRunning,
            lastTriggeredId = lastTriggeredId,
            lastTriggeredCustomId = lastTriggeredCustomId,
            lastTriggeredName = lastTriggeredName,
            lastTriggeredAtMs = lastTriggeredAtMs,
            engineRunning = running
        )
        if (_telemetry.value != next) {
            _telemetry.value = next
        }
    }
}
