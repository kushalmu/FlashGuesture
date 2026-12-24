package com.kushal.lumen.data

import androidx.compose.runtime.Immutable

enum class AppTab(val label: String, val code: String) {
    STAGE("Beam", "01"),
    GESTURES("Gestures", "02"),
    SOFTBOX("Softbox", "03")
}

enum class TorchMode(val label: String) {
    SOLID("Solid"),
    SOS("SOS")
}

enum class GestureCategory(val title: String, val subtitle: String, val accentHex: Long) {
    MOTION("Motion", "Accelerometer + jerk physics", 0xFF0A0A0A),
    GYRO("Gyro", "Angular rate & rotation", 0xFF1F2937),
    ACOUSTIC("Audio", "Real-time FFT & transients", 0xFF18181B),
    ENVIRONMENT("Sensors", "IR, Lux & Magnetometer", 0xFF111827),
    HARDWARE("Hardware", "Tactile physical keys", 0xFF0A0A0A)
}

enum class GestureAction(val label: String) {
    TOGGLE("Toggle Torch"),
    MAX_TURBO("Max Brightness"),
    DIM_NIGHT("Night Dim (20%)"),
    FLASH_PULSE("Quick Pulse"),
    TRIGGER_SOS("Emergency SOS"),
    BRIGHTNESS_DIAL("Smooth Dimmer"),
    TURN_OFF("Turn Off")
}

enum class GestureId {
    // Motion & IMU (6)
    MOTO_CHOP,
    DOUBLE_SHAKE,
    TRIPLE_SHAKE_SOS,
    DOUBLE_KNOCK,
    QUAD_KNOCK_SOS,
    FREE_FALL_CATCH,
    // Gyroscope (6)
    WRIST_TWIST,
    ROTARY_DIMMER,
    SKY_FLICK,
    BARREL_ROLL,
    SIDE_TILT_MODE,
    TABLE_SPIN,
    // Acoustic DSP (6)
    DOUBLE_CLAP,
    TRIPLE_CLAP_TURBO,
    FINGER_SNAP,
    WHISTLE_TONE,
    VOICE_BURST,
    CLAP_WAVE_COMBO,
    // Proximity, Lux & Magnetometer (6)
    FLIP_FACE_DOWN,
    PROXIMITY_WAVE,
    PALM_HOLD_DIM,
    DARK_PICKUP,
    MAGNET_SNAP,
    COMPASS_NORTH_LOCK,
    // Hardware (1)
    VOLUME_DOUBLE_CLICK
}

@Immutable
data class GestureSpec(
    val id: GestureId,
    val name: String,
    val shortCode: String,
    val category: GestureCategory,
    val sensorLabel: String,
    val tagline: String,
    val defaultAction: GestureAction,
    val defaultEnabled: Boolean = false,
    val defaultSensitivity: Float,
    val howItWorks: String,
    val mathFormula: String,
    val falsePositiveGuard: String,
    val difficultyTag: String
)

@Immutable
data class CustomGesture(
    val id: String,
    val name: String,
    val template: FloatArray,      // 32 averaged normalized linear-accel + gyro frames (64 floats: 32 mag + 32 gyro)
    val pathPreview: FloatArray,   // 32 x/y normalized points (64 floats) for crisp vector icon rendering
    val minEnergy: Float,          // energy gate so resting phone never matches
    val enabled: Boolean = false,
    val sensitivity: Float = 0.60f,
    val action: GestureAction = GestureAction.TOGGLE,
    val triggerCount: Int = 0
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is CustomGesture) return false
        return id == other.id &&
            name == other.name &&
            enabled == other.enabled &&
            sensitivity == other.sensitivity &&
            action == other.action &&
            triggerCount == other.triggerCount &&
            minEnergy == other.minEnergy &&
            template.contentEquals(other.template) &&
            pathPreview.contentEquals(other.pathPreview)
    }

    override fun hashCode(): Int {
        var r = id.hashCode()
        r = 31 * r + enabled.hashCode()
        r = 31 * r + sensitivity.hashCode()
        r = 31 * r + action.hashCode()
        r = 31 * r + triggerCount
        return r
    }
}

@Immutable
data class GestureConfig(
    val enabled: Boolean,
    val sensitivity: Float,
    val action: GestureAction,
    val triggerCount: Int = 0
)

@Immutable
data class SoftboxPreset(
    val name: String,
    val code: String,
    val kelvin: Int,
    val colorHex: Long,
    val description: String
)

@Immutable
data class TorchState(
    val isOn: Boolean = false,
    val mode: TorchMode = TorchMode.SOLID,
    val brightness: Float = 0.90f,
    val warmth: Float = 0.35f,
    val ledActuallyLit: Boolean = false,
    val maxStrengthLevel: Int = 1,
    val currentStrengthLevel: Int = 1,
    val hasHardwareFlash: Boolean = true,
    val supportsVariableBrightness: Boolean = false,
    val activePulseLabel: String = "",
    val ignitionEpoch: Long = 0L,
    val softboxActive: Boolean = false,
    val softboxPresetIndex: Int = 0,
    val softboxBrightness: Float = 1.0f,
    val softboxClickIndex: Int = 42
)

@Immutable
data class TelemetrySnapshot(
    val proximityNear: Boolean = false,
    val pocketBlocked: Boolean = false,
    val micPermissionGranted: Boolean = false,
    val micRunning: Boolean = false,
    val lastTriggeredId: GestureId? = null,
    val lastTriggeredCustomId: String? = null,
    val lastTriggeredName: String? = null,
    val lastTriggeredAtMs: Long = 0L,
    val engineRunning: Boolean = false
)

@Immutable
data class AppSettings(
    val pocketGuard: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val autoOffMinutes: Int = 0,
    val backgroundService: Boolean = false,
    val quickSlots: List<String> = listOf(
        "B:${GestureId.MOTO_CHOP.name}",
        "B:${GestureId.DOUBLE_CLAP.name}",
        "B:${GestureId.PROXIMITY_WAVE.name}",
        "B:${GestureId.MAGNET_SNAP.name}"
    )
)
