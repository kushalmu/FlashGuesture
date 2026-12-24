package com.kushal.lumen.engine

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import com.kushal.lumen.data.TorchMode
import com.kushal.lumen.data.TorchState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Hardware camera LED torch controller supporting Android 13+ variable strength levels,
 * real-time Morse SOS, tactical strobe, breathing pulse, candle flicker, beacon, and alert patterns.
 */
class TorchController(context: Context, private val haptics: HapticEngine) {
    private val cameraManager = context.getSystemService(CameraManager::class.java)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private var cameraId: String? = null
    private var maxStrength = 1
    private var patternJob: Job? = null
    private var autoOffJob: Job? = null
    private var lastHardwareLit = false

    private val _state = MutableStateFlow(TorchState())
    val state: StateFlow<TorchState> = _state.asStateFlow()

    var autoOffMinutes: Int = 0
        set(value) {
            field = value
            if (_state.value.isOn) scheduleAutoOff() else autoOffJob?.cancel()
        }

    init {
        discoverCamera()
    }

    private fun discoverCamera() {
        val cm = cameraManager ?: return
        runCatching {
            for (id in cm.cameraIdList) {
                val chars = cm.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val lensFacing = chars.get(CameraCharacteristics.LENS_FACING)
                if (hasFlash && lensFacing == CameraCharacteristics.LENS_FACING_BACK) {
                    cameraId = id
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        maxStrength = (chars.get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL) ?: 1).coerceAtLeast(1)
                    }
                    break
                }
            }
            if (cameraId == null) {
                for (id in cm.cameraIdList) {
                    if (cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true) {
                        cameraId = id
                        break
                    }
                }
            }
        }
        _state.update {
            it.copy(
                hasHardwareFlash = cameraId != null,
                maxStrengthLevel = maxStrength,
                supportsVariableBrightness = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && maxStrength > 1
            )
        }
    }

    fun toggle(fromGesture: Boolean = false) {
        val current = _state.value
        if (current.isOn) turnOff(fromGesture) else turnOn(mode = current.mode, fromGesture = fromGesture)
    }

    fun turnOn(
        brightness: Float = _state.value.brightness,
        mode: TorchMode = _state.value.mode,
        fromGesture: Boolean = false
    ) {
        val clamped = brightness.coerceIn(0.05f, 1.0f)
        _state.update {
            it.copy(
                isOn = true,
                brightness = clamped,
                mode = mode,
                ignitionEpoch = System.currentTimeMillis(),
                currentStrengthLevel = computeStrengthLevel(clamped)
            )
        }
        if (fromGesture) haptics.gestureAccepted() else haptics.igniteOn()
        restartPattern()
        scheduleAutoOff()
    }

    fun turnOff(fromGesture: Boolean = false) {
        patternJob?.cancel()
        autoOffJob?.cancel()
        applyHardwareTorch(false, 0f)
        _state.update {
            it.copy(
                isOn = false,
                ledActuallyLit = false,
                activePulseLabel = ""
            )
        }
        if (fromGesture) haptics.igniteOff() else haptics.igniteOff()
    }

    fun setBrightness(brightness: Float) {
        val clamped = brightness.coerceIn(0.05f, 1.0f)
        val prevLevel = (_state.value.brightness * 10).roundToInt()
        val nextLevel = (clamped * 10).roundToInt()
        _state.update {
            it.copy(
                brightness = clamped,
                currentStrengthLevel = computeStrengthLevel(clamped)
            )
        }
        if (prevLevel != nextLevel) haptics.detent()
        if (_state.value.isOn && _state.value.mode == TorchMode.SOLID) {
            applyHardwareTorch(true, clamped)
        }
    }

    fun setWarmth(warmth: Float) {
        _state.update { it.copy(warmth = warmth.coerceIn(0f, 1f)) }
    }

    fun setMode(mode: TorchMode) {
        val isOn = _state.value.isOn
        _state.update { it.copy(mode = mode) }
        if (mode == TorchMode.SOS) haptics.sosBurst() else haptics.detent()
        if (isOn) restartPattern()
    }

    fun flashPulse(durationMs: Long = 380L) {
        val wasOn = _state.value.isOn
        if (wasOn) {
            scope.launch {
                applyHardwareTorch(false, 0f)
                delay(110)
                applyHardwareTorch(true, _state.value.brightness)
            }
            return
        }
        haptics.gestureAccepted()
        scope.launch {
            _state.update { it.copy(isOn = true, ledActuallyLit = true, activePulseLabel = "PULSE", ignitionEpoch = System.currentTimeMillis()) }
            applyHardwareTorch(true, 1.0f)
            delay(durationMs)
            applyHardwareTorch(false, 0f)
            _state.update { it.copy(isOn = false, ledActuallyLit = false, activePulseLabel = "") }
        }
    }

    fun setSoftboxActive(active: Boolean) {
        _state.update { it.copy(softboxActive = active) }
        haptics.detent()
    }

    fun setSoftboxPreset(index: Int) {
        _state.update { it.copy(softboxPresetIndex = index.coerceIn(0, 5)) }
        haptics.tick()
    }

    fun setSoftboxBrightness(value: Float) {
        _state.update { it.copy(softboxBrightness = value.coerceIn(0.1f, 1f)) }
    }

    fun setSoftboxClickIndex(click: Int) {
        val clamped = click.coerceIn(0, 100)
        val prev = _state.value.softboxClickIndex
        if (clamped == prev) return
        val presetIdx = (clamped / 17).coerceIn(0, 5)
        val brightness = 0.22f + (clamped / 100f) * 0.78f
        _state.update {
            it.copy(
                softboxClickIndex = clamped,
                softboxPresetIndex = presetIdx,
                softboxBrightness = brightness
            )
        }
        if (clamped % 10 == 0) haptics.detent() else haptics.tick()
    }

    private fun scheduleAutoOff() {
        autoOffJob?.cancel()
        val mins = autoOffMinutes
        if (mins <= 0) return
        autoOffJob = scope.launch {
            delay(mins * 60_000L)
            turnOff(fromGesture = false)
        }
    }

    private fun restartPattern() {
        patternJob?.cancel()
        val mode = _state.value.mode
        patternJob = scope.launch {
            when (mode) {
                TorchMode.SOLID -> {
                    _state.update { it.copy(activePulseLabel = "CONTINUOUS") }
                    applyHardwareTorch(true, _state.value.brightness)
                }

                TorchMode.SOS -> {
                    val unit = 165L
                    val sequence = listOf(
                        true to unit, false to unit, true to unit, false to unit, true to unit,
                        false to unit * 3,
                        true to unit * 3, false to unit, true to unit * 3, false to unit, true to unit * 3,
                        false to unit * 3,
                        true to unit, false to unit, true to unit, false to unit, true to unit,
                        false to unit * 7
                    )
                    val labels = listOf(
                        "• · ·", "", "· • ·", "", "· · •", "",
                        "— · ·", "", "· — ·", "", "· · —", "",
                        "• · ·", "", "· • ·", "", "· · •", "GAP"
                    )
                    while (isActive && _state.value.isOn && _state.value.mode == TorchMode.SOS) {
                        for (i in sequence.indices) {
                            if (!isActive || !_state.value.isOn || _state.value.mode != TorchMode.SOS) break
                            val (lit, dur) = sequence[i]
                            applyHardwareTorch(lit, _state.value.brightness)
                            _state.update {
                                it.copy(
                                    ledActuallyLit = lit,
                                    activePulseLabel = labels.getOrElse(i) { "SOS" }.ifEmpty { "SOS" }
                                )
                            }
                            delay(dur)
                        }
                    }
                }
            }
        }
    }

    fun toggleSos() {
        val cur = _state.value
        if (cur.isOn && cur.mode == TorchMode.SOS) {
            turnOff(fromGesture = false)
        } else {
            turnOn(brightness = 1.0f, mode = TorchMode.SOS, fromGesture = false)
        }
    }

    private fun computeStrengthLevel(brightness: Float): Int {
        if (maxStrength <= 1) return 1
        return (brightness * maxStrength).roundToInt().coerceIn(1, maxStrength)
    }

    private fun applyHardwareTorch(lit: Boolean, brightness: Float) {
        val id = cameraId
        val cm = cameraManager
        if (id == null || cm == null) {
            _state.update { it.copy(ledActuallyLit = lit) }
            lastHardwareLit = lit
            return
        }
        runCatching {
            if (lit) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && maxStrength > 1) {
                    val lvl = computeStrengthLevel(brightness)
                    cm.turnOnTorchWithStrengthLevel(id, lvl)
                } else {
                    cm.setTorchMode(id, true)
                }
            } else {
                cm.setTorchMode(id, false)
            }
        }
        lastHardwareLit = lit
        if (_state.value.ledActuallyLit != lit) {
            _state.update { it.copy(ledActuallyLit = lit) }
        }
    }

    fun release() {
        patternJob?.cancel()
        autoOffJob?.cancel()
        if (lastHardwareLit) applyHardwareTorch(false, 0f)
    }
}
