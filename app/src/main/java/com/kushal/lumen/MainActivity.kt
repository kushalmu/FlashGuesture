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
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kushal.lumen.data.AppTab
import com.kushal.lumen.engine.LumenRuntime
import com.kushal.lumen.ui.components.FloatingNavDock
import com.kushal.lumen.ui.screens.GestureStudioScreen
import com.kushal.lumen.ui.screens.SettingsSheet
import com.kushal.lumen.ui.screens.SoftboxScreen
import com.kushal.lumen.ui.screens.StageScreen
import com.kushal.lumen.ui.screens.XRayLabScreen
import com.kushal.lumen.ui.theme.LocalSkin
import com.kushal.lumen.ui.theme.LumenTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LumenRuntime.init(applicationContext)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.Transparent.toArgb(), Color.Transparent.toArgb()),
            navigationBarStyle = SystemBarStyle.auto(Color.Transparent.toArgb(), Color.Transparent.toArgb())
        )
        setContent {
            val settings by LumenRuntime.settings.collectAsStateWithLifecycle()
            // Flip status/navigation bar icon brightness automatically to match Light vs OLED skin
            LaunchedEffect(settings.skin.isLight) {
                val controller = WindowInsetsControllerCompat(window, window.decorView)
                controller.isAppearanceLightStatusBars = settings.skin.isLight
                controller.isAppearanceLightNavigationBars = settings.skin.isLight
            }
            LumenTheme(skin = settings.skin) {
                LumenRootScreen(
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

@Composable
private fun LumenRootScreen(
    onUpdateWindowBrightness: (Float?) -> Unit
) {
    val skin = LocalSkin.current
    val torch by LumenRuntime.torchState.collectAsStateWithLifecycle()
    val telemetry by LumenRuntime.telemetry.collectAsStateWithLifecycle()
    val configs by LumenRuntime.configs.collectAsStateWithLifecycle()
    val events by LumenRuntime.events.collectAsStateWithLifecycle()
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

    val armedCount = configs.values.count { it.enabled }

    Box(modifier = Modifier.fillMaxSize().background(skin.background)) {
        Crossfade(
            targetState = currentTab,
            animationSpec = tween(durationMillis = 220),
            label = "tab_fade"
        ) { tab ->
            when (tab) {
                AppTab.STAGE -> StageScreen(
                    torch = torch,
                    telemetry = telemetry,
                    settings = settings,
                    configs = configs,
                    armedCount = armedCount,
                    totalCount = configs.size,
                    onToggle = { LumenRuntime.torch.toggle(fromGesture = false) },
                    onDragChange = { bDelta, sDelta ->
                        if (!torch.isOn && bDelta > 0.01f) {
                            LumenRuntime.torch.turnOn(brightness = 0.25f)
                        }
                        LumenRuntime.torch.setBrightness(torch.brightness + bDelta)
                        LumenRuntime.torch.setBeamSpread(torch.beamSpread + sDelta)
                    },
                    onModeSelect = { mode -> LumenRuntime.torch.setMode(mode) },
                    onWarmthChange = { w -> LumenRuntime.torch.setWarmth(w) },
                    onStrobeHzChange = { hz -> LumenRuntime.torch.setStrobeHz(hz) },
                    onSelectSkin = { next ->
                        LumenRuntime.haptics.detent()
                        LumenRuntime.updateSettings { it.copy(skin = next) }
                    },
                    onNavigateTab = { next ->
                        LumenRuntime.haptics.tick()
                        currentTab = next
                    },
                    onOpenSettings = { showSettings = true }
                )

                AppTab.GESTURES -> GestureStudioScreen(
                    configs = configs,
                    telemetry = telemetry,
                    onUpdateGesture = { id, fn -> LumenRuntime.updateGesture(id, fn) },
                    onSimulateGesture = { id -> LumenRuntime.gestures.simulateGesture(id) },
                    onRequestMicPermission = requestMic,
                    onDisarmAll = { LumenRuntime.disarmAllGestures() }
                )

                AppTab.LAB -> XRayLabScreen(
                    telemetry = telemetry,
                    events = events,
                    settings = settings,
                    onSelectChannel = { ch -> LumenRuntime.updateSettings { it.copy(selectedLabChannel = ch) } },
                    onThresholdChange = { th -> LumenRuntime.updateSettings { it.copy(labThreshold = th) } },
                    onClearEvents = { LumenRuntime.gestures.clearEvents() },
                    onRequestMic = requestMic
                )

                AppTab.SOFTBOX -> SoftboxScreen(
                    torch = torch,
                    onSelectPreset = { idx -> LumenRuntime.torch.setSoftboxPreset(idx) },
                    onBrightnessChange = { b -> LumenRuntime.torch.setSoftboxBrightness(b) },
                    onToggleFullscreen = { active -> LumenRuntime.torch.setSoftboxActive(active) }
                )
            }
        }

        if (!torch.softboxActive) {
            FloatingNavDock(
                selected = currentTab,
                armedCount = armedCount,
                torchOn = torch.isOn,
                onSelect = { tab ->
                    LumenRuntime.haptics.tick()
                    currentTab = tab
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
            )
        }

        if (showSettings) {
            SettingsSheet(
                settings = settings,
                torch = torch,
                onUpdateSettings = { fn -> LumenRuntime.updateSettings(fn) },
                onDismiss = { showSettings = false }
            )
        }
    }
}
