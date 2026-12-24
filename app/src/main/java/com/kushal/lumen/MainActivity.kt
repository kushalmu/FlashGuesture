package com.kushal.lumen

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kushal.lumen.data.AppTab
import com.kushal.lumen.data.GestureId
import com.kushal.lumen.engine.LumenRuntime
import com.kushal.lumen.ui.components.FloatingNavDock
import com.kushal.lumen.ui.screens.GestureStudioScreen
import com.kushal.lumen.ui.screens.SettingsSheet
import com.kushal.lumen.ui.screens.SoftboxScreen
import com.kushal.lumen.ui.screens.StageScreen
import com.kushal.lumen.ui.theme.FieldTheme
import com.kushal.lumen.ui.theme.LumenTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LumenRuntime.init(applicationContext)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.Transparent.toArgb(), Color.Transparent.toArgb()),
            navigationBarStyle = SystemBarStyle.light(Color.Transparent.toArgb(), Color.Transparent.toArgb())
        )
        setContent {
            val controller = WindowInsetsControllerCompat(window, window.decorView)
            controller.isAppearanceLightStatusBars = true
            controller.isAppearanceLightNavigationBars = true

            LumenTheme {
                FlashGuestureRoot(
                    onUpdateWindowBrightness = { override ->
                        val lp = window.attributes
                        lp.screenBrightness = override ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                        window.attributes = lp
                    }
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        LumenRuntime.onForegroundStart()
    }

    override fun onStop() {
        LumenRuntime.onForegroundStop()
        super.onStop()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN || keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
            if (LumenRuntime.gestures.onVolumeKeyDown()) {
                return true
            }
        }
        return super.onKeyDown(keyCode, event)
    }
}

/**
 * Root shell uses a strict vertical Column(weight(1f) + NavDock) so the bottom navigation dock
 * can NEVER overlap Ignite Flashlight, Gestures controls, or Softbox gel selectors on any device.
 */
@Composable
fun FlashGuestureRoot(
    onUpdateWindowBrightness: (Float?) -> Unit
) {
    val torch by LumenRuntime.torchState.collectAsStateWithLifecycle()
    val telemetry by LumenRuntime.telemetry.collectAsStateWithLifecycle()
    val configs by LumenRuntime.configs.collectAsStateWithLifecycle()
    val customGestures by LumenRuntime.customGestures.collectAsStateWithLifecycle()
    val settings by LumenRuntime.settings.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(AppTab.STAGE) }
    var showSettings by remember { mutableStateOf(false) }

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        LumenRuntime.gestures.startAudioLoopIfPermitted()
    }

    val requestMic: () -> Unit = {
        val perms = buildList {
            add(Manifest.permission.RECORD_AUDIO)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()
        micLauncher.launch(perms)
    }

    LaunchedEffect(torch.softboxActive, torch.softboxBrightness) {
        onUpdateWindowBrightness(if (torch.softboxActive) torch.softboxBrightness else null)
    }
    DisposableEffect(Unit) {
        onDispose { onUpdateWindowBrightness(null) }
    }

    val armedCount = remember(configs, customGestures) {
        configs.values.count { it.enabled } + customGestures.count { it.enabled }
    }

    Column(modifier = Modifier.fillMaxSize().background(FieldTheme.Background)) {
        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
            AnimatedContent(
                targetState = currentTab,
                transitionSpec = { fadeIn(tween(80)) togetherWith fadeOut(tween(50)) },
                label = "tab_snap"
            ) { tab ->
                when (tab) {
                    AppTab.STAGE -> StageScreen(
                        torch = torch,
                        telemetry = telemetry,
                        settings = settings,
                        configs = configs,
                        customGestures = customGestures,
                        armedCount = armedCount,
                        totalCount = configs.size + customGestures.size,
                        onToggle = { LumenRuntime.torch.toggle(fromGesture = false) },
                        onToggleSos = { LumenRuntime.torch.toggleSos() },
                        onBrightnessChange = { b -> LumenRuntime.torch.setBrightness(b) },
                        onToggleSlot = { key ->
                            if (key.startsWith("C:")) {
                                val cid = key.removePrefix("C:")
                                LumenRuntime.updateCustomGesture(cid) { it.copy(enabled = !it.enabled) }
                            } else {
                                val gid = runCatching { GestureId.valueOf(key.removePrefix("B:")) }.getOrDefault(GestureId.MOTO_CHOP)
                                LumenRuntime.updateGesture(gid) { it.copy(enabled = !it.enabled) }
                            }
                        },
                        onAssignQuickSlot = { slot, key ->
                            LumenRuntime.setQuickSlot(slot, key)
                        },
                        onOpenSettings = { showSettings = true }
                    )

                    AppTab.GESTURES -> GestureStudioScreen(
                        configs = configs,
                        customGestures = customGestures,
                        telemetry = telemetry,
                        onUpdateGesture = { id, fn -> LumenRuntime.updateGesture(id, fn) },
                        onSimulateGesture = { id -> LumenRuntime.gestures.simulateGesture(id) },
                        onSaveCustomGesture = { cg -> LumenRuntime.addCustomGesture(cg) },
                        onUpdateCustomGesture = { cid, fn -> LumenRuntime.updateCustomGesture(cid, fn) },
                        onDeleteCustomGesture = { cid -> LumenRuntime.deleteCustomGesture(cid) },
                        onSimulateCustomGesture = { cid -> LumenRuntime.gestures.simulateCustomGesture(cid) },
                        onRequestMicPermission = requestMic,
                        onDisarmAll = { LumenRuntime.disarmAllGestures() }
                    )

                    AppTab.SOFTBOX -> SoftboxScreen(
                        torch = torch,
                        onClickIndexChange = { click -> LumenRuntime.torch.setSoftboxClickIndex(click) },
                        onSelectPreset = { idx -> LumenRuntime.torch.setSoftboxPreset(idx) },
                        onToggleFullscreen = { active -> LumenRuntime.torch.setSoftboxActive(active) }
                    )
                }
            }
        }

        if (!torch.softboxActive) {
            Box(
                modifier = Modifier
                    .background(if (currentTab == AppTab.SOFTBOX) Color(0xFFE7E9EC) else FieldTheme.Background)
                    .navigationBarsPadding()
            ) {
                FloatingNavDock(
                    selected = currentTab,
                    armedCount = armedCount,
                    onSelect = { tab ->
                        LumenRuntime.haptics.tick()
                        currentTab = tab
                    }
                )
            }
        }
    }

    if (showSettings) {
        SettingsSheet(
            settings = settings,
            torch = torch,
            onUpdateSettings = { fn -> LumenRuntime.updateSettings(fn) },
            onDisarmAll = { LumenRuntime.disarmAllGestures() },
            onDismiss = { showSettings = false }
        )
    }
}
