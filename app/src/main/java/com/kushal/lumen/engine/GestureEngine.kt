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
import com.kushal.lumen.data.GestureCatalog
import com.kushal.lumen.data.GestureConfig
import com.kushal.lumen.data.GestureId
import com.kushal.lumen.data.SignalEvent
import com.kushal.lumen.data.TelemetrySnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.log10
import kotlin.math.sqrt

/**
 * Multi-sensor fusion & real-time Audio DSP engine implementing all 18 gestures,
 * Pocket Guard suppression, rolling X-Ray waveform buffers, and explanatory event logs.
 */
class GestureEngine(
    private val context: Context,
    private val onGestureTriggered: (GestureId, Float, String) -> Unit,
    private val onRotaryDelta: (Float) -> Unit,
    private val isTorchOn: () -> Boolean
) : SensorEventListener {

    private val sensorManager = context.getSystemService(SensorManager::class.java)
    private val fft = FftProcessor(512)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private var audioJob: Job? = null
    private var running = false
    private var eventSeq = 1L

    @Volatile var configs: Map<GestureId, GestureConfig> = GestureCatalog.all.associate {
        it.id to GestureConfig(it.defaultEnabled, it.defaultSensitivity, it.defaultAction)
    }
    @Volatile var pocketGuardEnabled: Boolean = true
    @Volatile var labThreshold: Float = 0.62f

    // Live sensor values
    private val gravity = FloatArray(3) { if (it == 2) 9.81f else 0f }
    private var ax = 0f; private var ay = 0f; private var az = 9.81f
    private var prevAz = 9.81f
    private var prevAccelTsNs = 0L
    private var linMag = 0f; private var jerkMag = 0f
    private var gx = 0f; private var gy = 0f; private var gz = 0f; private var gMag = 0f
    private var tiltRoll = 0f; private var tiltPitch = 0f; private var prevTiltPitch = 0f
    private var proxCm = 5f; private var proxMaxRange = 5f; private var proxNear = false
    private var lux = 120f

    // Rolling waveform ring buffers (72 frames)
    private val accelHist = FloatArray(72)
    private val gyroHist = FloatArray(72)
    private val audioHist = FloatArray(72)
    private var fftBands = FloatArray(32)
    private var histCursor = 0
    private var lastPublishMs = 0L
    private var sensorSamples = 0
    private var lastHzTickMs = System.currentTimeMillis()
    private var currentHz = 60

    // Audio DSP telemetry
    @Volatile private var audioRms = 0f
    @Volatile private var audioDb = -60f
    @Volatile private var audioNoiseFloor = 0.025f
    @Volatile private var crestFactor = 1f
    @Volatile private var dominantFreqHz = 0f
    @Volatile private var highBandRatio = 0f
    @Volatile private var tonePeakRatio = 0f
    @Volatile private var micRunning = false

    // Per-gesture state machines & cooldowns
    private val lastFireMs = mutableMapOf<GestureId, Long>()
    private val liveConfidence = mutableMapOf<GestureId, Float>()
    private var lastTriggeredId: GestureId? = null
    private var lastTriggeredAtMs = 0L

    // Chop state
    private var lastChopSign = 0
    private var chopCount = 0
    private var firstChopMs = 0L
    private var lastChopPeakMs = 0L

    // Shake state
    private val shakePeaks = ArrayDeque<Long>()
    private var lastShakePeakMs = 0L

    // Knock state
    private val knockPeaks = ArrayDeque<Long>()
    private var lastKnockPeakMs = 0L

    // Free-fall state
    private var freeFallStartMs = 0L
    private var inFreeFall = false

    // Wrist twist state
    private var twistFirstSign = 0
    private var twistStartMs = 0L

    // Barrel roll leaky integral
    private var barrelAngleRad = 0f
    private var lastGyroTsNs = 0L

    // Face-down hysteresis
    private var faceDownStartMs = 0L
    private var faceDownFired = false

    // Proximity wave edges
    private var prevProxNear = false
    private val proxWaveEdges = ArrayDeque<Long>()

    // Acoustic clap/snap/whistle/voice state
    private val clapPeaks = ArrayDeque<Long>()
    private var lastClapPeakMs = 0L
    private var whistleStartMs = 0L
    private var voiceStartMs = 0L

    // Hardware volume key double-click
    private var lastVolClickMs = 0L

    private val _telemetry = MutableStateFlow(TelemetrySnapshot())
    val telemetry: StateFlow<TelemetrySnapshot> = _telemetry.asStateFlow()

    private val _events = MutableStateFlow<List<SignalEvent>>(emptyList())
    val events: StateFlow<List<SignalEvent>> = _events.asStateFlow()

    fun hasMicPermission(): Boolean = ContextCompat.checkSelfPermission(
        context, Manifest.permission.RECORD_AUDIO
    ) == PackageManager.PERMISSION_GRANTED

    fun start() {
        if (running) return
        running = true
        val sm = sensorManager
        if (sm != null) {
            sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let {
                sm.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
            }
            sm.getDefaultSensor(Sensor.TYPE_GYROSCOPE)?.let {
                sm.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
            }
            sm.getDefaultSensor(Sensor.TYPE_PROXIMITY)?.let {
                proxMaxRange = it.maximumRange.coerceAtLeast(1f)
                sm.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
            }
            sm.getDefaultSensor(Sensor.TYPE_LIGHT)?.let {
                sm.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
            }
        }
        startAudioLoopIfPermitted()
        publishTelemetry(force = true)
    }

    fun startAudioLoopIfPermitted() {
        if (!running || !hasMicPermission() || audioJob?.isActive == true) return
        audioJob = scope.launch { runAudioDsp() }
    }

    fun stop() {
        running = false
        sensorManager?.unregisterListener(this)
        audioJob?.cancel()
        audioJob = null
        micRunning = false
        publishTelemetry(force = true)
    }

    fun clearEvents() {
        _events.value = emptyList()
    }

    /** Manually simulate a gesture fire from the UI "Try It" lab button. */
    fun simulateGesture(id: GestureId) {
        val now = System.currentTimeMillis()
        lastTriggeredId = id
        lastTriggeredAtMs = now
        liveConfidence[id] = 1f
        val spec = GestureCatalog.byId[id]
        recordEvent(
            gestureId = id,
            title = "${spec?.name ?: id.name} (Simulated)",
            detail = "Manual test pulse from Gesture Studio",
            accepted = true,
            confidence = 1f,
            tag = "SIM"
        )
        onGestureTriggered(id, 1f, "Manual test")
        publishTelemetry(force = true)
    }

    /** Called by MainActivity on hardware volume key presses. */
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
            liveConfidence[GestureId.VOLUME_DOUBLE_CLICK] = 0.52f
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
                jerkMag = jerkZ

                prevTiltPitch = tiltPitch
                tiltRoll = atan2(ax.toDouble(), az.toDouble()).toFloat()
                tiltPitch = atan2(ay.toDouble(), sqrt((ax * ax + az * az).toDouble())).toFloat()

                // Push waveform frame
                accelHist[histCursor] = (linMag / 22f).coerceIn(0f, 1f)
                gyroHist[histCursor] = (gMag / 9f).coerceIn(0f, 1f)
                audioHist[histCursor] = (audioRms * 5.2f).coerceIn(0f, 1f)
                histCursor = (histCursor + 1) % accelHist.size

                if (now - lastHzTickMs >= 1000L) {
                    currentHz = sensorSamples.coerceIn(1, 240)
                    sensorSamples = 0
                    lastHzTickMs = now
                }

                // Evaluate IMU detectors
                detectMotoChop(lx, now)
                detectShakes(linMag, now)
                detectDoubleKnock(jerkZ, linMag, now)
                detectFreeFallCatch(rawMag, now)
                detectFlipFaceDown(az, now)
                detectDarkPickup(now)

                // Decay confidence bars smoothly
                decayConfidences()
                publishTelemetry(force = false)
            }

            Sensor.TYPE_GYROSCOPE -> {
                gx = event.values[0]; gy = event.values[1]; gz = event.values[2]
                gMag = sqrt(gx * gx + gy * gy + gz * gz)
                val dtSec = if (lastGyroTsNs == 0L) 0.02f else ((event.timestamp - lastGyroTsNs) / 1e9f).coerceIn(0.004f, 0.15f)
                lastGyroTsNs = event.timestamp

                detectWristTwist(gy, now)
                detectRotaryDimmer(gy, dtSec)
                detectSkyFlick(gx, now)
                detectBarrelRoll(gy, dtSec, now)
            }

            Sensor.TYPE_PROXIMITY -> {
                proxCm = event.values[0]
                proxNear = proxCm < (proxMaxRange * 0.65f).coerceAtLeast(1.5f) && proxCm < 4.5f
                if (prevProxNear && !proxNear) {
                    // NEAR -> FAR wave edge
                    proxWaveEdges.addLast(now)
                    while (proxWaveEdges.isNotEmpty() && now - proxWaveEdges.first() > 1300L) {
                        proxWaveEdges.removeFirst()
                    }
                    val cfg = configs[GestureId.PROXIMITY_WAVE]
                    if (cfg?.enabled == true) {
                        liveConfidence[GestureId.PROXIMITY_WAVE] = (proxWaveEdges.size / 2f).coerceIn(0f, 1f)
                        if (proxWaveEdges.size >= 2) {
                            proxWaveEdges.clear()
                            fireIfReady(GestureId.PROXIMITY_WAVE, 0.94f, "Double IR wave detected", ignorePocket = true)
                        }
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

    private fun enabled(id: GestureId): Boolean = configs[id]?.enabled ?: false

    private fun detectMotoChop(lx: Float, now: Long) {
        if (!enabled(GestureId.MOTO_CHOP)) return
        val threshold = 13.5f - sens(GestureId.MOTO_CHOP) * 5.8f // 7.7..13.5 m/s^2
        val conf = (abs(lx) / (threshold * 1.15f)).coerceIn(0f, 1f)
        if (conf > (liveConfidence[GestureId.MOTO_CHOP] ?: 0f)) liveConfidence[GestureId.MOTO_CHOP] = conf

        if (abs(lx) > threshold && abs(gy) > 1.2f && now - lastChopPeakMs > 120L) {
            val sign = if (lx > 0f) 1 else -1
            lastChopPeakMs = now
            if (chopCount == 0 || now - firstChopMs > 720L) {
                chopCount = 1
                firstChopMs = now
                lastChopSign = sign
            } else if (sign != lastChopSign && now - firstChopMs >= 140L) {
                chopCount = 0
                fireIfReady(GestureId.MOTO_CHOP, conf.coerceAtLeast(0.86f), "Chop Δt=${now - firstChopMs}ms |aₓ|=${"%.1f".format(abs(lx))}")
            }
        }
    }

    private fun detectShakes(mag: Float, now: Long) {
        val dblEn = enabled(GestureId.DOUBLE_SHAKE)
        val triEn = enabled(GestureId.TRIPLE_SHAKE_SOS)
        if (!dblEn && !triEn) return

        val baseT = 15.5f - sens(GestureId.DOUBLE_SHAKE) * 6.5f
        if (dblEn) {
            val c = (mag / (baseT * 1.1f)).coerceIn(0f, 1f)
            if (c > (liveConfidence[GestureId.DOUBLE_SHAKE] ?: 0f)) liveConfidence[GestureId.DOUBLE_SHAKE] = c
        }
        if (triEn) {
            val c = (mag / (baseT * 1.3f)).coerceIn(0f, 1f)
            if (c > (liveConfidence[GestureId.TRIPLE_SHAKE_SOS] ?: 0f)) liveConfidence[GestureId.TRIPLE_SHAKE_SOS] = c
        }

        if (mag > baseT && now - lastShakePeakMs > 135L) {
            lastShakePeakMs = now
            shakePeaks.addLast(now)
            while (shakePeaks.isNotEmpty() && now - shakePeaks.first() > 1200L) {
                shakePeaks.removeFirst()
            }
            if (triEn && shakePeaks.size >= 3 && mag > baseT * 1.05f) {
                shakePeaks.clear()
                fireIfReady(GestureId.TRIPLE_SHAKE_SOS, 0.96f, "3 shake bursts |a|=${"%.1f".format(mag)} m/s²")
                return
            }
            if (dblEn && shakePeaks.size >= 2) {
                val span = now - shakePeaks.first()
                if (span in 160L..700L && !triEn) {
                    shakePeaks.clear()
                    fireIfReady(GestureId.DOUBLE_SHAKE, 0.88f, "2 shake peaks Δt=${span}ms")
                } else if (span in 160L..660L && shakePeaks.size == 2) {
                    // Defer slightly less when triple is enabled by checking mag ceiling
                    if (mag < baseT * 1.38f) {
                        fireIfReady(GestureId.DOUBLE_SHAKE, 0.84f, "2 shake peaks Δt=${span}ms")
                    }
                }
            }
        }
    }

    private fun detectDoubleKnock(jerkZ: Float, mag: Float, now: Long) {
        if (!enabled(GestureId.DOUBLE_KNOCK)) return
        val thresh = 210f - sens(GestureId.DOUBLE_KNOCK) * 105f
        val conf = (jerkZ / (thresh * 1.2f)).coerceIn(0f, 1f)
        if (conf > (liveConfidence[GestureId.DOUBLE_KNOCK] ?: 0f)) liveConfidence[GestureId.DOUBLE_KNOCK] = conf

        // Sharp jerk spike with modest overall swing distinguishes glass taps from shakes
        if (jerkZ > thresh && mag < 14f && now - lastKnockPeakMs > 95L) {
            lastKnockPeakMs = now
            knockPeaks.addLast(now)
            while (knockPeaks.isNotEmpty() && now - knockPeaks.first() > 520L) {
                knockPeaks.removeFirst()
            }
            if (knockPeaks.size >= 2) {
                val dt = now - knockPeaks.first()
                knockPeaks.clear()
                fireIfReady(GestureId.DOUBLE_KNOCK, conf.coerceAtLeast(0.82f), "Z-jerk=${"%.0f".format(jerkZ)} Δt=${dt}ms")
            }
        }
    }

    private fun detectFreeFallCatch(rawMag: Float, now: Long) {
        if (!enabled(GestureId.FREE_FALL_CATCH)) return
        val lowG = 2.6f + sens(GestureId.FREE_FALL_CATCH) * 1.4f
        if (!inFreeFall && rawMag < lowG) {
            inFreeFall = true
            freeFallStartMs = now
            liveConfidence[GestureId.FREE_FALL_CATCH] = 0.55f
        } else if (inFreeFall) {
            val elapsed = now - freeFallStartMs
            if (elapsed > 420L) {
                inFreeFall = false
            } else if (rawMag > 13.5f && elapsed >= 65L) {
                inFreeFall = false
                fireIfReady(GestureId.FREE_FALL_CATCH, 0.92f, "0G=${elapsed}ms + catch ${"%.1f".format(rawMag)} m/s²")
            }
        }
    }

    private fun detectWristTwist(omegaY: Float, now: Long) {
        if (!enabled(GestureId.WRIST_TWIST)) return
        val thresh = 6.2f - sens(GestureId.WRIST_TWIST) * 2.8f // 3.4..6.2 rad/s
        val conf = (abs(omegaY) / (thresh * 1.2f)).coerceIn(0f, 1f)
        if (conf > (liveConfidence[GestureId.WRIST_TWIST] ?: 0f)) liveConfidence[GestureId.WRIST_TWIST] = conf

        if (abs(omegaY) > thresh) {
            val sign = if (omegaY > 0f) 1 else -1
            if (twistFirstSign == 0 || now - twistStartMs > 480L) {
                twistFirstSign = sign
                twistStartMs = now
            } else if (sign != twistFirstSign && now - twistStartMs in 70L..480L) {
                twistFirstSign = 0
                fireIfReady(GestureId.WRIST_TWIST, conf.coerceAtLeast(0.87f), "ω_y flip Δt=${now - twistStartMs}ms")
            }
        }
    }

    private fun detectRotaryDimmer(omegaY: Float, dtSec: Float) {
        if (!enabled(GestureId.ROTARY_DIMMER) || !isTorchOn()) return
        // Only engage inside gentle deliberate dial speed band
        if (abs(omegaY) in 0.65f..3.1f) {
            val gain = 0.28f + sens(GestureId.ROTARY_DIMMER) * 0.34f
            val delta = -omegaY * dtSec * gain
            liveConfidence[GestureId.ROTARY_DIMMER] = (abs(omegaY) / 3.0f).coerceIn(0f, 1f)
            onRotaryDelta(delta)
        }
    }

    private fun detectSkyFlick(omegaX: Float, now: Long) {
        if (!enabled(GestureId.SKY_FLICK)) return
        val thresh = 6.0f - sens(GestureId.SKY_FLICK) * 2.6f
        val conf = (abs(omegaX) / (thresh * 1.15f)).coerceIn(0f, 1f)
        if (conf > (liveConfidence[GestureId.SKY_FLICK] ?: 0f)) liveConfidence[GestureId.SKY_FLICK] = conf

        if (abs(omegaX) > thresh && now - (lastFireMs[GestureId.SKY_FLICK] ?: 0L) > 950L) {
            val upward = omegaX > 0f
            fireIfReady(
                GestureId.SKY_FLICK,
                conf.coerceAtLeast(0.85f),
                if (upward) "Pitch flick UP → Turbo" else "Pitch flick DOWN → Night"
            )
        }
    }

    private fun detectBarrelRoll(omegaY: Float, dtSec: Float, now: Long) {
        if (!enabled(GestureId.BARREL_ROLL)) return
        barrelAngleRad = (barrelAngleRad + omegaY * dtSec) * 0.985f
        val targetRad = Math.toRadians(280.0 - sens(GestureId.BARREL_ROLL) * 80.0).toFloat()
        val conf = (abs(barrelAngleRad) / targetRad).coerceIn(0f, 1f)
        liveConfidence[GestureId.BARREL_ROLL] = conf
        if (abs(barrelAngleRad) >= targetRad) {
            val deg = Math.toDegrees(abs(barrelAngleRad).toDouble()).toInt()
            barrelAngleRad = 0f
            fireIfReady(GestureId.BARREL_ROLL, 0.91f, "Integrated roll ${deg}°")
        }
    }

    private fun detectFlipFaceDown(azVal: Float, now: Long) {
        if (!enabled(GestureId.FLIP_FACE_DOWN)) return
        val threshold = -7.6f - (1f - sens(GestureId.FLIP_FACE_DOWN)) * 1.6f
        if (azVal < threshold) {
            if (faceDownStartMs == 0L) faceDownStartMs = now
            val held = now - faceDownStartMs
            liveConfidence[GestureId.FLIP_FACE_DOWN] = (held / 380f).coerceIn(0f, 1f)
            if (held >= 360L && !faceDownFired && isTorchOn()) {
                faceDownFired = true
                fireIfReady(GestureId.FLIP_FACE_DOWN, 0.96f, "Face-down held ${held}ms", ignorePocket = true)
            }
        } else if (azVal > -4.5f) {
            faceDownStartMs = 0L
            faceDownFired = false
        }
    }

    private fun detectDarkPickup(now: Long) {
        if (!enabled(GestureId.DARK_PICKUP)) return
        val darkThreshold = 6f + sens(GestureId.DARK_PICKUP) * 12f
        val dPitch = abs(tiltPitch - prevTiltPitch)
        val darkReady = lux < darkThreshold && !proxNear && !isTorchOn()
        if (darkReady) {
            liveConfidence[GestureId.DARK_PICKUP] = (dPitch / 0.14f).coerceIn(0.18f, 1f)
            if (dPitch > 0.12f && linMag > 1.8f && now - (lastFireMs[GestureId.DARK_PICKUP] ?: 0L) > 4000L) {
                fireIfReady(GestureId.DARK_PICKUP, 0.88f, "Lux=${"%.1f".format(lux)} + pickup tilt")
            }
        }
    }

    private fun decayConfidences() {
        val it = liveConfidence.entries.iterator()
        while (it.hasNext()) {
            val e = it.next()
            val next = e.value * 0.90f
            if (next < 0.02f) it.remove() else e.setValue(next)
        }
    }

    private fun fireIfReady(id: GestureId, confidence: Float, detail: String, ignorePocket: Boolean = false) {
        val now = System.currentTimeMillis()
        val cooldown = when (id) {
            GestureId.ROTARY_DIMMER -> 0L
            GestureId.DOUBLE_KNOCK -> 550L
            GestureId.FINGER_SNAP -> 650L
            else -> 780L
        }
        if (now - (lastFireMs[id] ?: 0L) < cooldown) return

        val spec = GestureCatalog.byId[id]
        if (!ignorePocket && isPocketBlocked()) {
            lastFireMs[id] = now
            recordEvent(
                gestureId = id,
                title = "${spec?.name ?: id.name} blocked",
                detail = "Pocket Guard active (PROX=NEAR, ${"%.1f".format(lux)} lux)",
                accepted = false,
                confidence = confidence,
                tag = "GUARD"
            )
            return
        }

        lastFireMs[id] = now
        lastTriggeredId = id
        lastTriggeredAtMs = now
        liveConfidence[id] = 1f
        recordEvent(
            gestureId = id,
            title = spec?.name ?: id.name,
            detail = detail,
            accepted = true,
            confidence = confidence,
            tag = spec?.shortCode ?: "EVT"
        )
        onGestureTriggered(id, confidence, detail)
        publishTelemetry(force = true)
    }

    private fun recordEvent(
        gestureId: GestureId?,
        title: String,
        detail: String,
        accepted: Boolean,
        confidence: Float,
        tag: String
    ) {
        val entry = SignalEvent(
            id = eventSeq++,
            timestampMs = System.currentTimeMillis(),
            gestureId = gestureId,
            title = title,
            detail = detail,
            accepted = accepted,
            confidence = confidence,
            tag = tag
        )
        _events.update { (listOf(entry) + it).take(32) }
    }

    @SuppressLint("MissingPermission")
    private fun runAudioDsp() {
        val sampleRate = 16000
        val frameSize = 512
        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(frameSize * 4)

        val recorder = runCatching {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf
            )
        }.getOrNull() ?: return

        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            return
        }

        val buffer = ShortArray(frameSize)
        micRunning = true
        runCatching { recorder.startRecording() }

        try {
            while (scope.isActive && running) {
                val read = recorder.read(buffer, 0, frameSize)
                if (read <= 0) continue

                var sumSq = 0.0
                var peak = 0
                for (i in 0 until read) {
                    val v = buffer[i].toInt()
                    val av = abs(v)
                    if (av > peak) peak = av
                    val n = v / 32768.0
                    sumSq += n * n
                }
                val rms = sqrt(sumSq / read).toFloat()
                val peakNorm = peak / 32768f
                val crest = if (rms > 1e-4f) (peakNorm / rms).coerceIn(1f, 16f) else 1f
                val db = (20.0 * log10(rms.coerceAtLeast(1e-4f))).toFloat().coerceIn(-65f, 0f)

                // Adaptive noise floor (rises slowly, drops gently)
                if (rms < audioNoiseFloor * 2.2f) {
                    audioNoiseFloor = audioNoiseFloor * 0.96f + rms * 0.04f
                } else {
                    audioNoiseFloor = audioNoiseFloor * 0.996f + rms * 0.004f
                }
                audioNoiseFloor = audioNoiseFloor.coerceIn(0.012f, 0.25f)

                val features = fft.analyze(buffer, read, sampleRate)
                audioRms = rms
                audioDb = db
                crestFactor = crest
                dominantFreqHz = features.dominantFreqHz
                highBandRatio = features.highBandRatio
                tonePeakRatio = features.tonePeakRatio
                fftBands = features.bands32

                val now = System.currentTimeMillis()
                evaluateAcousticGestures(rms, crest, features, now)
            }
        } finally {
            micRunning = false
            runCatching { recorder.stop() }
            recorder.release()
        }
    }

    private fun evaluateAcousticGestures(
        rms: Float,
        crest: Float,
        features: FftProcessor.AcousticFeatures,
        now: Long
    ) {
        val ratioToFloor = rms / audioNoiseFloor.coerceAtLeast(0.015f)

        // 1) Double / Triple Clap
        val dblClap = enabled(GestureId.DOUBLE_CLAP)
        val triClap = enabled(GestureId.TRIPLE_CLAP_TURBO)
        if (dblClap || triClap) {
            val s = sens(GestureId.DOUBLE_CLAP)
            val neededRatio = 5.4f - s * 2.5f // 2.9..5.4x floor
            val neededCrest = 3.1f - s * 0.7f
            val minRms = 0.14f - s * 0.07f
            if (dblClap) {
                val c = ((ratioToFloor / (neededRatio * 1.1f)) * (crest / 3.2f)).coerceIn(0f, 1f)
                if (c > (liveConfidence[GestureId.DOUBLE_CLAP] ?: 0f)) liveConfidence[GestureId.DOUBLE_CLAP] = c
            }
            if (ratioToFloor > neededRatio && crest > neededCrest && rms > minRms && now - lastClapPeakMs > 150L) {
                lastClapPeakMs = now
                clapPeaks.addLast(now)
                while (clapPeaks.isNotEmpty() && now - clapPeaks.first() > 1280L) {
                    clapPeaks.removeFirst()
                }
                if (triClap && clapPeaks.size >= 3) {
                    clapPeaks.clear()
                    fireIfReady(GestureId.TRIPLE_CLAP_TURBO, 0.95f, "3 claps crest=${"%.1f".format(crest)}")
                } else if (dblClap && clapPeaks.size == 2) {
                    val span = now - clapPeaks.first()
                    if (span in 160L..700L) {
                        fireIfReady(GestureId.DOUBLE_CLAP, 0.90f, "2 claps Δt=${span}ms crest=${"%.1f".format(crest)}")
                        if (!triClap) clapPeaks.clear()
                    }
                }
            }
        }

        // 2) Crisp Finger Snap (high-frequency FFT ratio 2.2-6.5 kHz)
        if (enabled(GestureId.FINGER_SNAP)) {
            val s = sens(GestureId.FINGER_SNAP)
            val minHighRatio = 0.62f - s * 0.24f
            val minCrest = 3.6f - s * 0.8f
            val minRms = 0.11f - s * 0.05f
            val snapConf = ((features.highBandRatio / minHighRatio) * (crest / minCrest) * 0.65f).coerceIn(0f, 1f)
            if (snapConf > (liveConfidence[GestureId.FINGER_SNAP] ?: 0f)) {
                liveConfidence[GestureId.FINGER_SNAP] = snapConf
            }
            if (rms > minRms && crest > minCrest && features.highBandRatio > minHighRatio && ratioToFloor > 2.4f) {
                fireIfReady(
                    GestureId.FINGER_SNAP,
                    snapConf.coerceAtLeast(0.84f),
                    "HF=${(features.highBandRatio * 100).toInt()}% f=${features.dominantFreqHz.toInt()}Hz"
                )
            }
        }

        // 3) Sustained Whistle (narrowband tonal peak 1.1-3.2 kHz)
        if (enabled(GestureId.WHISTLE_TONE)) {
            val s = sens(GestureId.WHISTLE_TONE)
            val toneThresh = 8.5f - s * 3.8f
            val isTonal = features.tonePeakRatio > toneThresh &&
                features.dominantFreqHz in 1050f..3350f &&
                rms > 0.045f
            if (isTonal) {
                if (whistleStartMs == 0L) whistleStartMs = now
                val held = now - whistleStartMs
                liveConfidence[GestureId.WHISTLE_TONE] = (held / 300f).coerceIn(0f, 1f)
                if (held >= 270L) {
                    whistleStartMs = 0L
                    fireIfReady(GestureId.WHISTLE_TONE, 0.93f, "Whistle ${features.dominantFreqHz.toInt()}Hz (${held}ms)")
                }
            } else {
                whistleStartMs = 0L
            }
        }

        // 4) Voice Burst / Loud Cue
        if (enabled(GestureId.VOICE_BURST)) {
            val s = sens(GestureId.VOICE_BURST)
            val needRatio = 6.2f - s * 2.8f
            if (ratioToFloor > needRatio && rms > 0.16f && crest < 3.4f) {
                if (voiceStartMs == 0L) voiceStartMs = now
                val held = now - voiceStartMs
                liveConfidence[GestureId.VOICE_BURST] = (held / 220f).coerceIn(0f, 1f)
                if (held in 180L..600L) {
                    voiceStartMs = 0L
                    fireIfReady(GestureId.VOICE_BURST, 0.86f, "Voice cue ${audioDb.toInt()} dB (${held}ms)")
                }
            } else {
                voiceStartMs = 0L
            }
        }
    }

    private fun publishTelemetry(force: Boolean) {
        val now = System.currentTimeMillis()
        if (!force && now - lastPublishMs < 33L) return
        lastPublishMs = now

        // Unroll ring buffer into chronological order
        val n = accelHist.size
        val aOrdered = FloatArray(n)
        val gOrdered = FloatArray(n)
        val uOrdered = FloatArray(n)
        for (i in 0 until n) {
            val idx = (histCursor + i) % n
            aOrdered[i] = accelHist[idx]
            gOrdered[i] = gyroHist[idx]
            uOrdered[i] = audioHist[idx]
        }

        _telemetry.value = TelemetrySnapshot(
            accelX = ax,
            accelY = ay,
            accelZ = az,
            linearMag = linMag,
            jerkMag = jerkMag,
            gyroX = gx,
            gyroY = gy,
            gyroZ = gz,
            gyroMag = gMag,
            tiltRoll = tiltRoll,
            tiltPitch = tiltPitch,
            proximityCm = proxCm,
            proximityNear = proxNear,
            ambientLux = lux,
            pocketBlocked = isPocketBlocked(),
            audioRms = audioRms,
            audioDb = audioDb,
            audioNoiseFloor = audioNoiseFloor,
            crestFactor = crestFactor,
            dominantFreqHz = dominantFreqHz,
            highBandRatio = highBandRatio,
            tonePeakRatio = tonePeakRatio,
            micPermissionGranted = hasMicPermission(),
            micRunning = micRunning,
            accelHistory = aOrdered,
            gyroHistory = gOrdered,
            audioHistory = uOrdered,
            fftBands = fftBands.copyOf(),
            liveConfidence = liveConfidence.toMap(),
            lastTriggeredId = lastTriggeredId,
            lastTriggeredAtMs = lastTriggeredAtMs,
            sensorHz = currentHz,
            engineRunning = running
        )
    }
}
