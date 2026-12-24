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
    val lastTriggeredAtMs: Long = 0L,
    val engineRunning: Boolean = false
)

@Immutable
data class AppSettings(
    val pocketGuard: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val autoOffMinutes: Int = 0,
    val backgroundService: Boolean = false,
    val quickSlots: List<GestureId> = listOf(
        GestureId.MOTO_CHOP,
        GestureId.DOUBLE_CLAP,
        GestureId.PROXIMITY_WAVE,
        GestureId.MAGNET_SNAP
    )
)
