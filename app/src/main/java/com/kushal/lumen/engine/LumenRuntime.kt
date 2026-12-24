package com.kushal.lumen.engine

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.kushal.lumen.data.AppSettings
import com.kushal.lumen.data.CustomGesture
import com.kushal.lumen.data.GestureAction
import com.kushal.lumen.data.GestureConfig
import com.kushal.lumen.data.GestureId
import com.kushal.lumen.data.PreferencesStore
import com.kushal.lumen.data.TelemetrySnapshot
import com.kushal.lumen.data.TorchMode
import com.kushal.lumen.data.TorchState
import com.kushal.lumen.service.LumenGestureService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Shared singleton runtime keeping MainActivity, Quick Settings Tile,
 * and Foreground Gesture Service synchronized around all 25 built-in + unlimited custom gestures.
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

    private val _customGestures = MutableStateFlow<List<CustomGesture>>(emptyList())
    val customGestures: StateFlow<List<CustomGesture>> = _customGestures.asStateFlow()

    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    val torchState: StateFlow<TorchState> get() = torch.state
    val telemetry: StateFlow<TelemetrySnapshot> get() = gestures.telemetry

    fun init(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            appContext = context.applicationContext
            store = PreferencesStore(appContext)
            haptics = HapticEngine(appContext)
            torch = TorchController(appContext, haptics)
            val loadedConfigs = store.loadGestureConfigs()
            val loadedCustom = store.loadCustomGestures()
            val loadedSettings = store.loadSettings()
            _configs.value = loadedConfigs
            _customGestures.value = loadedCustom
            _settings.value = loadedSettings
            haptics.enabled = loadedSettings.hapticsEnabled
            torch.autoOffMinutes = loadedSettings.autoOffMinutes

            gestures = GestureEngine(
                context = appContext,
                onGestureTriggered = { id, _, detail -> handleGestureAction(id, detail) },
                onCustomGestureTriggered = { customId -> handleCustomGestureAction(customId) },
                onRotaryDelta = { delta ->
                    val target = (torch.state.value.brightness + delta).coerceIn(0.08f, 1.0f)
                    torch.setBrightness(target)
                },
                isTorchOn = { torch.state.value.isOn }
            )
            gestures.pocketGuardEnabled = loadedSettings.pocketGuard
            gestures.configs = loadedConfigs
            gestures.customGestures = loadedCustom
            initialized = true
        }
    }

    private fun handleGestureAction(id: GestureId, detail: String) {
        val current = _configs.value[id] ?: return
        val updated = current.copy(triggerCount = current.triggerCount + 1)
        _configs.update { it + (id to updated) }
        gestures.configs = _configs.value
        store.saveGestureConfig(id, updated)

        if (id == GestureId.SKY_FLICK) {
            if (detail.contains("DOWN")) {
                torch.turnOn(brightness = 0.2f, mode = TorchMode.SOLID, fromGesture = true)
            } else {
                torch.turnOn(brightness = 1.0f, mode = TorchMode.SOLID, fromGesture = true)
            }
            return
        }
        executeAction(current.action)
    }

    private fun handleCustomGestureAction(customId: String) {
        val target = _customGestures.value.firstOrNull { it.id == customId } ?: return
        val nextList = _customGestures.value.map {
            if (it.id == customId) it.copy(triggerCount = it.triggerCount + 1) else it
        }
        _customGestures.value = nextList
        gestures.customGestures = nextList
        store.saveCustomGestures(nextList)
        executeAction(target.action)
    }

    private fun executeAction(action: GestureAction) {
        when (action) {
            GestureAction.TOGGLE -> torch.toggle(fromGesture = true)
            GestureAction.MAX_TURBO -> torch.turnOn(brightness = 1.0f, mode = TorchMode.SOLID, fromGesture = true)
            GestureAction.DIM_NIGHT -> torch.turnOn(brightness = 0.2f, mode = TorchMode.SOLID, fromGesture = true)
            GestureAction.TRIGGER_SOS -> torch.turnOn(brightness = 1.0f, mode = TorchMode.SOS, fromGesture = true)
            GestureAction.FLASH_PULSE -> torch.flashPulse(420L)
            GestureAction.BRIGHTNESS_DIAL -> Unit
            GestureAction.TURN_OFF -> torch.turnOff(fromGesture = true)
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

    fun addCustomGesture(custom: CustomGesture) {
        val nextList = listOf(custom) + _customGestures.value
        _customGestures.value = nextList
        gestures.customGestures = nextList
        store.saveCustomGestures(nextList)
        haptics.gestureAccepted()
    }

    fun updateCustomGesture(id: String, transform: (CustomGesture) -> CustomGesture) {
        val nextList = _customGestures.value.map { if (it.id == id) transform(it) else it }
        _customGestures.value = nextList
        gestures.customGestures = nextList
        store.saveCustomGestures(nextList)
        haptics.tick()
    }

    fun deleteCustomGesture(id: String) {
        val nextList = _customGestures.value.filterNot { it.id == id }
        _customGestures.value = nextList
        gestures.customGestures = nextList
        store.saveCustomGestures(nextList)
        // Reset any Home quick-slot pointing to this deleted custom gesture
        val fallback = "B:${GestureId.MOTO_CHOP.name}"
        val slots = _settings.value.quickSlots.map { if (it == "C:$id") fallback else it }
        updateSettings { it.copy(quickSlots = slots) }
        haptics.detent()
    }

    fun setQuickSlot(slotIndex: Int, slotKey: String) {
        val idx = slotIndex.coerceIn(0, 3)
        val cur = _settings.value.quickSlots.toMutableList()
        while (cur.size < 4) cur.add("B:${GestureId.MOTO_CHOP.name}")
        cur[idx] = slotKey
        updateSettings { it.copy(quickSlots = cur) }
        haptics.detent()
    }

    fun disarmAllGestures() {
        val nextMap = _configs.value.mapValues { (id, cfg) ->
            val updated = cfg.copy(enabled = false)
            store.saveGestureConfig(id, updated)
            updated
        }
        val nextCustom = _customGestures.value.map { it.copy(enabled = false) }
        _configs.value = nextMap
        _customGestures.value = nextCustom
        gestures.configs = nextMap
        gestures.customGestures = nextCustom
        store.saveCustomGestures(nextCustom)
        haptics.detent()
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        haptics.enabled = next.hapticsEnabled
        torch.autoOffMinutes = next.autoOffMinutes
        gestures.pocketGuardEnabled = next.pocketGuard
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
