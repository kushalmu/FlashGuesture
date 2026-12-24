package com.kushal.lumen.data

import androidx.compose.runtime.Immutable

enum class AppSkin(val label: String, val tagline: String, val isLight: Boolean) {
    EDITORIAL_FIELD("Field", "Swiss Gallery Light", true),
    OBSIDIAN_DECK("Deck", "OLED Pastel 3D", false),
    PORCELAIN_AURORA("Aurora", "Frosted Clay Glow", true)
}

enum class AppTab(val label: String, val code: String) {
    STAGE("Beam", "01"),
    GESTURES("Gestures", "02"),
    LAB("X-Ray", "03"),
    SOFTBOX("Softbox", "04")
}

enum class TorchMode(val label: String, val shortCode: String) {
    SOLID("Solid", "SLD"),
    STROBE("Strobe", "STR"),
    SOS("SOS", "SOS"),
    BREATH("Breath", "BRH"),
    CANDLE("Candle", "CND"),
    BEACON("Beacon", "BCN"),
    POLICE("Alert", "ALT")
}

enum class GestureCategory(val title: String, val subtitle: String, val accentHex: Long) {
    MOTION("Motion & IMU", "Accelerometer + jerk physics", 0xFFFF5C1A),
    GYRO("Gyroscope", "Angular rate & rotation", 0xFF38BDF8),
    ACOUSTIC("Acoustic DSP", "Real-time FFT & transients", 0xFFA78BFA),
    ENVIRONMENT("Proximity & Lux", "IR wave & light fusion", 0xFF34D399),
    HARDWARE("Hardware & Touch", "Tactile keys & posture", 0xFFFBBF24)
}

enum class GestureAction(val label: String) {
    TOGGLE("Toggle Torch"),
    MAX_TURBO("Max Turbo"),
    DIM_NIGHT("Night Dim (20%)"),
    TOGGLE_STROBE("Toggle Strobe"),
    TRIGGER_SOS("Emergency SOS"),
    FLASH_PULSE("Quick Pulse"),
    BRIGHTNESS_DIAL("Smooth Dimmer"),
    TURN_OFF("Force Off"),
    TOGGLE_SOFTBOX("Open Softbox")
}

enum class GestureId {
    // Motion & IMU (5)
    MOTO_CHOP,
    DOUBLE_SHAKE,
    TRIPLE_SHAKE_SOS,
    DOUBLE_KNOCK,
    FREE_FALL_CATCH,
    // Gyroscope (4)
    WRIST_TWIST,
    ROTARY_DIMMER,
    SKY_FLICK,
    BARREL_ROLL,
    // Acoustic DSP (5)
    DOUBLE_CLAP,
    TRIPLE_CLAP_TURBO,
    FINGER_SNAP,
    WHISTLE_TONE,
    VOICE_BURST,
    // Proximity & Lux (3)
    FLIP_FACE_DOWN,
    PROXIMITY_WAVE,
    DARK_PICKUP,
    // Hardware & Touch (1)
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
    val defaultEnabled: Boolean,
    val defaultSensitivity: Float, // 0f (strict) .. 1f (hair-trigger)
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
    val colorHex: Long,
    val description: String
)

@Immutable
data class SignalEvent(
    val id: Long,
    val timestampMs: Long,
    val gestureId: GestureId?,
    val title: String,
    val detail: String,
    val accepted: Boolean,
    val confidence: Float,
    val tag: String
)

@Immutable
data class TorchState(
    val isOn: Boolean = false,
    val mode: TorchMode = TorchMode.SOLID,
    val brightness: Float = 0.85f,       // 0.05..1.0
    val beamSpread: Float = 0.55f,       // 0.0 (18 deg spot) .. 1.0 (120 deg flood)
    val warmth: Float = 0.35f,           // 0.0 (xenon cool) .. 1.0 (tungsten warm)
    val strobeHz: Float = 6.0f,          // 1..20 Hz
    val ledActuallyLit: Boolean = false,
    val maxStrengthLevel: Int = 1,
    val currentStrengthLevel: Int = 1,
    val hasHardwareFlash: Boolean = true,
    val supportsVariableBrightness: Boolean = false,
    val activePulseLabel: String = "",
    val ignitionEpoch: Long = 0L,
    val softboxActive: Boolean = false,
    val softboxPresetIndex: Int = 0,
    val softboxBrightness: Float = 1.0f
)

@Immutable
data class TelemetrySnapshot(
    val accelX: Float = 0f,
    val accelY: Float = 0f,
    val accelZ: Float = 9.8f,
    val linearMag: Float = 0f,
    val jerkMag: Float = 0f,
    val gyroX: Float = 0f,
    val gyroY: Float = 0f,
    val gyroZ: Float = 0f,
    val gyroMag: Float = 0f,
    val tiltRoll: Float = 0f,
    val tiltPitch: Float = 0f,
    val proximityCm: Float = 5f,
    val proximityNear: Boolean = false,
    val ambientLux: Float = 120f,
    val pocketBlocked: Boolean = false,
    val audioRms: Float = 0f,
    val audioDb: Float = -60f,
    val audioNoiseFloor: Float = 0.02f,
    val crestFactor: Float = 1f,
    val dominantFreqHz: Float = 0f,
    val highBandRatio: Float = 0f,
    val tonePeakRatio: Float = 0f,
    val micPermissionGranted: Boolean = false,
    val micRunning: Boolean = false,
    val accelHistory: FloatArray = FloatArray(72),
    val gyroHistory: FloatArray = FloatArray(72),
    val audioHistory: FloatArray = FloatArray(72),
    val fftBands: FloatArray = FloatArray(32),
    val liveConfidence: Map<GestureId, Float> = emptyMap(),
    val lastTriggeredId: GestureId? = null,
    val lastTriggeredAtMs: Long = 0L,
    val sensorHz: Int = 60,
    val engineRunning: Boolean = false
) {
    override fun equals(other: Any?): Boolean = false
    override fun hashCode(): Int = System.identityHashCode(this)
}

@Immutable
data class AppSettings(
    val pocketGuard: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val soundFxEnabled: Boolean = false,
    val autoOffMinutes: Int = 0,          // 0 = never
    val backgroundService: Boolean = false,
    val reduceMotion: Boolean = false,
    val labThreshold: Float = 0.62f,
    val selectedLabChannel: Int = 0,      // 0=Accel, 1=Gyro, 2=Audio, 3=FFT
    val skin: AppSkin = AppSkin.OBSIDIAN_DECK
)
