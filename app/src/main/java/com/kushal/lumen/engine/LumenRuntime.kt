package com.kushal.lumen.engine

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.kushal.lumen.data.AppSettings
import com.kushal.lumen.data.GestureAction
import com.kushal.lumen.data.GestureConfig
import com.kushal.lumen.data.GestureId
import com.kushal.lumen.data.PreferencesStore
import com.kushal.lumen.data.SignalEvent
import com.kushal.lumen.data.TelemetrySnapshot
import com.kushal.lumen.data.TorchMode
import com.kushal.lumen.data.TorchState
import com.kushal.lumen.service.LumenGestureService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Shared singleton runtime keeping MainActivity, the Quick Settings Tile,
 * and the Foreground Gesture Service synchronized around a single source of truth.
 */
object LumenRuntime {
    @Volatile private var initialized = false
    private lateinit var appContext: Context
    private lateinit var store: PreferencesStore
    lateinit var haptics: HapticEngine
        private set
    lateinit var torch: TorchController
        private set
    lateinit var gestures: GestureEngine
        private set

    private val _configs = MutableStateFlow<Map<GestureId, GestureConfig>>(emptyMap())
    val configs: StateFlow<Map<GestureId, GestureConfig>> = _configs.asStateFlow()

    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    val torchState: StateFlow<TorchState> get() = torch.state
    val telemetry: StateFlow<TelemetrySnapshot> get() = gestures.telemetry
    val events: StateFlow<List<SignalEvent>> get() = gestures.events

    fun init(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            appContext = context.applicationContext
            store = PreferencesStore(appContext)
            haptics = HapticEngine(appContext)
            torch = TorchController(appContext, haptics)
            val loadedConfigs = store.loadGestureConfigs()
            val loadedSettings = store.loadSettings()
            _configs.value = loadedConfigs
            _settings.value = loadedSettings
            haptics.enabled = loadedSettings.hapticsEnabled
            torch.autoOffMinutes = loadedSettings.autoOffMinutes

            gestures = GestureEngine(
                context = appContext,
                onGestureTriggered = { id, _, detail -> handleGestureAction(id, detail) },
                onRotaryDelta = { delta ->
                    val target = (torch.state.value.brightness + delta).coerceIn(0.08f, 1.0f)
                    torch.setBrightness(target)
                },
                isTorchOn = { torch.state.value.isOn }
            )
            gestures.configs = loadedConfigs
            gestures.pocketGuardEnabled = loadedSettings.pocketGuard
            gestures.labThreshold = loadedSettings.labThreshold
            initialized = true
        }
    }

    private fun handleGestureAction(id: GestureId, detail: String) {
        val current = _configs.value[id] ?: return
        val updated = current.copy(triggerCount = current.triggerCount + 1)
        _configs.update { it + (id to updated) }
        gestures.configs = _configs.value
        store.saveGestureConfig(id, updated)

        // Special directional handling for Sky Pitch Flick
        if (id == GestureId.SKY_FLICK) {
            if (detail.contains("DOWN")) {
                torch.turnOn(brightness = 0.2f, mode = TorchMode.SOLID, fromGesture = true)
            } else {
                torch.turnOn(brightness = 1.0f, mode = TorchMode.SOLID, fromGesture = true)
            }
            return
        }

        when (current.action) {
            GestureAction.TOGGLE -> torch.toggle(fromGesture = true)
            GestureAction.MAX_TURBO -> torch.turnOn(brightness = 1.0f, mode = TorchMode.SOLID, fromGesture = true)
            GestureAction.DIM_NIGHT -> torch.turnOn(brightness = 0.2f, mode = TorchMode.SOLID, fromGesture = true)
            GestureAction.TOGGLE_STROBE -> {
                if (torch.state.value.isOn && torch.state.value.mode == TorchMode.STROBE) {
                    torch.setMode(TorchMode.SOLID)
                } else {
                    torch.turnOn(mode = TorchMode.STROBE, fromGesture = true)
                }
            }
            GestureAction.TRIGGER_SOS -> torch.turnOn(brightness = 1.0f, mode = TorchMode.SOS, fromGesture = true)
            GestureAction.FLASH_PULSE -> torch.flashPulse(420L)
            GestureAction.BRIGHTNESS_DIAL -> Unit
            GestureAction.TURN_OFF -> torch.turnOff(fromGesture = true)
            GestureAction.TOGGLE_SOFTBOX -> torch.setSoftboxActive(!torch.state.value.softboxActive)
        }
    }

    fun updateGesture(id: GestureId, transform: (GestureConfig) -> GestureConfig) {
        val cur = _configs.value[id] ?: return
        val next = transform(cur)
        _configs.update { it + (id to next) }
        gestures.configs = _configs.value
        store.saveGestureConfig(id, next)
        haptics.tick()
    }

    fun disarmAllGestures() {
        val nextMap = _configs.value.mapValues { (id, cfg) ->
            val updated = cfg.copy(enabled = false)
            store.saveGestureConfig(id, updated)
            updated
        }
        _configs.value = nextMap
        gestures.configs = nextMap
        haptics.detent()
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        haptics.enabled = next.hapticsEnabled
        torch.autoOffMinutes = next.autoOffMinutes
        gestures.pocketGuardEnabled = next.pocketGuard
        gestures.labThreshold = next.labThreshold
        store.saveSettings(next)

        val svcIntent = Intent(appContext, LumenGestureService::class.java)
        if (next.backgroundService) {
            runCatching { ContextCompat.startForegroundService(appContext, svcIntent) }
        } else {
            runCatching { appContext.stopService(svcIntent) }
        }
    }

    fun onForegroundStart() {
        gestures.start()
        gestures.startAudioLoopIfPermitted()
    }

    fun onForegroundStop() {
        if (!_settings.value.backgroundService) {
            gestures.stop()
        }
    }
}
