package com.kushal.lumen.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kushal.lumen.data.AppSettings
import com.kushal.lumen.data.AppSkin
import com.kushal.lumen.data.AppTab
import com.kushal.lumen.data.GestureCatalog
import com.kushal.lumen.data.GestureConfig
import com.kushal.lumen.data.GestureId
import com.kushal.lumen.data.TelemetrySnapshot
import com.kushal.lumen.data.TorchMode
import com.kushal.lumen.data.TorchState
import com.kushal.lumen.ui.components.GestureMicroArt
import com.kushal.lumen.ui.components.SkinSwitcherPill
import com.kushal.lumen.ui.theme.LocalSkin
import com.kushal.lumen.ui.theme.LumenColors
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun StageScreen(
    torch: TorchState,
    telemetry: TelemetrySnapshot,
    settings: AppSettings,
    configs: Map<GestureId, GestureConfig>,
    armedCount: Int,
    totalCount: Int,
    onToggle: () -> Unit,
    onDragChange: (Float, Float) -> Unit,
    onModeSelect: (TorchMode) -> Unit,
    onWarmthChange: (Float) -> Unit,
    onStrobeHzChange: (Float) -> Unit,
    onSelectSkin: (AppSkin) -> Unit,
    onNavigateTab: (AppTab) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val skin = LocalSkin.current
    val recentGesture = telemetry.lastTriggeredId?.let { id ->
        if (System.currentTimeMillis() - telemetry.lastTriggeredAtMs < 2200L) GestureCatalog.byId[id] else null
    }

    Box(modifier = modifier.fillMaxSize().background(skin.background)) {
        // Distinct hero layout per skin!
        Crossfade(targetState = settings.skin, animationSpec = tween(260), label = "stage_skin") { activeSkin ->
            when (activeSkin) {
                AppSkin.EDITORIAL_FIELD -> EditorialFieldStage(
                    torch = torch,
                    telemetry = telemetry,
                    configs = configs,
                    armedCount = armedCount,
                    totalCount = totalCount,
                    onToggle = onToggle,
                    onDragChange = onDragChange,
                    onNavigateTab = onNavigateTab
                )

                AppSkin.OBSIDIAN_DECK -> ObsidianDeckStage(
                    torch = torch,
                    telemetry = telemetry,
                    armedCount = armedCount,
                    totalCount = totalCount,
                    onToggle = onToggle,
                    onDragChange = onDragChange,
                    onModeSelect = onModeSelect,
                    onStrobeHzChange = onStrobeHzChange
                )

                AppSkin.PORCELAIN_AURORA -> PorcelainAuroraStage(
                    torch = torch,
                    telemetry = telemetry,
                    settings = settings,
                    armedCount = armedCount,
                    totalCount = totalCount,
                    onToggle = onToggle,
                    onDragChange = onDragChange,
                    onWarmthChange = onWarmthChange,
                    onNavigateTab = onNavigateTab
                )
            }
        }

        // Persistent Top Chrome: Skin Switcher Pill + Settings Gear + Gesture Toast
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SkinSwitcherPill(current = settings.skin, onSelect = onSelectSkin)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(skin.surface1)
                            .border(1.dp, skin.border, RoundedCornerShape(16.dp))
                            .clickable { onNavigateTab(AppTab.GESTURES) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "$armedCount/$totalCount",
                            color = if (armedCount > 0) skin.success else skin.textMuted,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(skin.surface1)
                            .border(1.dp, skin.border, CircleShape)
                            .clickable { onOpenSettings() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Settings",
                            tint = skin.textPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = recentGesture != null,
                enter = fadeIn() + slideInVertically { -it / 2 },
                exit = fadeOut() + slideOutVertically { -it / 2 },
                modifier = Modifier.padding(top = 8.dp)
            ) {
                recentGesture?.let { spec ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(skin.ctaBg)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${spec.shortCode} // ${spec.name.uppercase()}",
                            color = skin.ctaText,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.5.sp
                        )
                        Text(
                            text = "FIRED",
                            color = skin.ctaText.copy(alpha = 0.72f),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.5.sp
                        )
                    }
                }
            }
        }
    }
}

// ============================================================================
// OPTION A — EDITORIAL LIGHT FIELD (Swiss Gallery + Mist Aura + Cluster Cards)
// ============================================================================
@Composable
private fun EditorialFieldStage(
    torch: TorchState,
    telemetry: TelemetrySnapshot,
    configs: Map<GestureId, GestureConfig>,
    armedCount: Int,
    totalCount: Int,
    onToggle: () -> Unit,
    onDragChange: (Float, Float) -> Unit,
    onNavigateTab: (AppTab) -> Unit
) {
    val skin = LocalSkin.current
    val inf = rememberInfiniteTransition(label = "editorial_aura")
    val phase by inf.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(7200, easing = LinearEasing), RepeatMode.Reverse),
        label = "aura_phase"
    )
    val power by animateFloatAsState(
        if (torch.isOn) torch.brightness else 0.15f,
        spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow),
        label = "ed_pow"
    )
    val kelvin = (5600 - torch.warmth * 2900).roundToInt()
    val spreadLabel = if (torch.beamSpread > 0.65f) "Flood" else if (torch.beamSpread < 0.35f) "Spot" else "Beam"

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(skin.background)
            .pointerInput(Unit) {
                detectDragGestures { change, drag ->
                    change.consume()
                    onDragChange(-drag.y / (size.height * 0.6f), drag.x / (size.width * 0.7f))
                }
            }
    ) {
        // Diffused monochrome radial aura mist behind floating cluster cards
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * (0.48f + (phase - 0.5f) * 0.12f) + telemetry.tiltRoll * 18f
            val cy = size.height * (0.47f + (sin(phase * 3.14f)) * 0.04f)
            val r = size.width * (0.58f + power * 0.34f)
            val mistColor = if (torch.isOn) {
                if (torch.mode == TorchMode.SOS) Color(0xFFD92D20) else Color(0xFFFFB247)
            } else {
                Color(0xFF0A0A0A)
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        mistColor.copy(alpha = if (torch.isOn) 0.55f * power else 0.85f),
                        Color(0xFF141416).copy(alpha = if (torch.isOn) 0.32f else 0.48f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = r
                ),
                radius = r,
                center = Offset(cx, cy)
            )
            // Secondary drifting shadow blob
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF0A0A0A).copy(alpha = 0.25f), Color.Transparent),
                    center = Offset(size.width * (0.72f - phase * 0.2f), size.height * 0.62f),
                    radius = size.width * 0.48f
                ),
                radius = size.width * 0.48f,
                center = Offset(size.width * (0.72f - phase * 0.2f), size.height * 0.62f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(top = 66.dp, bottom = 104.dp, start = 20.dp, end = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "YOUR BEAM",
                color = skin.textPrimary,
                fontWeight = FontWeight.Black,
                fontSize = 31.sp,
                letterSpacing = (-1.1).sp
            )
            Text(
                text = "${(torch.brightness * 100).roundToInt()}% • ${kelvin}K • $spreadLabel • $armedCount/$totalCount armed",
                color = skin.textSecondary,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.5.sp,
                modifier = Modifier.padding(top = 4.dp)
            )

            // Asymmetric floating cluster collage (direct Ref 1 tribute)
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val drift = (sin(phase * 3.14f) * 8f).roundToInt()
                val roll = (telemetry.tiltRoll * 12f).roundToInt()

                ClusterTile(
                    title = "Moto Chop",
                    badge = "${configs[GestureId.MOTO_CHOP]?.triggerCount ?: 0}",
                    id = GestureId.MOTO_CHOP,
                    active = configs[GestureId.MOTO_CHOP]?.enabled == true,
                    darkTile = false,
                    onClick = { onNavigateTab(AppTab.GESTURES) },
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset { IntOffset(6 + roll, 42 + drift) }
                )
                ClusterTile(
                    title = "Double Clap",
                    badge = "${configs[GestureId.DOUBLE_CLAP]?.triggerCount ?: 0}",
                    id = GestureId.DOUBLE_CLAP,
                    active = configs[GestureId.DOUBLE_CLAP]?.enabled == true,
                    darkTile = true,
                    onClick = { onNavigateTab(AppTab.GESTURES) },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset { IntOffset(-8 - roll, 118 - drift) }
                )
                ClusterTile(
                    title = "IR Wave",
                    badge = "${configs[GestureId.PROXIMITY_WAVE]?.triggerCount ?: 0}",
                    id = GestureId.PROXIMITY_WAVE,
                    active = configs[GestureId.PROXIMITY_WAVE]?.enabled == true,
                    darkTile = true,
                    onClick = { onNavigateTab(AppTab.GESTURES) },
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .offset { IntOffset(16 + roll, -56 - drift) }
                )
                ClusterTile(
                    title = "X-Ray Lab",
                    badge = "${telemetry.sensorHz}Hz",
                    id = GestureId.WHISTLE_TONE,
                    active = true,
                    darkTile = false,
                    onClick = { onNavigateTab(AppTab.LAB) },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset { IntOffset(-10 - roll, -26 + drift) }
                )
            }

            // Bold Stark Black Pill CTA
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .shadow(14.dp, RoundedCornerShape(27.dp), ambientColor = Color(0x40000000))
                    .clip(RoundedCornerShape(27.dp))
                    .background(if (torch.isOn) Color(0xFFD92D20) else Color(0xFF0A0A0A))
                    .clickable { onToggle() },
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (torch.isOn) Icons.Rounded.FlashlightOff else Icons.Rounded.FlashlightOn,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (torch.isOn) "Kill Flashlight (${(torch.brightness * 100).roundToInt()}%)" else "Ignite Flashlight",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        letterSpacing = (-0.2).sp
                    )
                }
            }
        }
    }
}

@Composable
private fun ClusterTile(
    title: String,
    badge: String,
    id: GestureId,
    active: Boolean,
    darkTile: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (darkTile) Color(0xFF141418) else Color(0xFFFFFFFF)
    val fg = if (darkTile) Color.White else Color(0xFF0A0A0A)
    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .width(126.dp)
                .shadow(10.dp, RoundedCornerShape(18.dp), ambientColor = Color(0x28000000))
                .clip(RoundedCornerShape(18.dp))
                .background(bg)
                .border(1.dp, if (active) Color(0xFF0A0A0A) else Color(0x16000000), RoundedCornerShape(18.dp))
                .clickable { onClick() }
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            GestureMicroArt(
                id = id,
                accent = fg,
                active = active,
                confidence = if (active) 0.4f else 0f,
                modifier = Modifier.size(56.dp)
            )
            Box(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (darkTile) Color.White.copy(alpha = 0.14f) else Color(0xFFF1F0ED))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = title,
                    color = fg,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp
                )
            }
        }
        // Floating corner badge
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 8.dp, y = (-8).dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color.White)
                .border(1.dp, Color(0x22000000), RoundedCornerShape(10.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Text(
                text = badge,
                color = Color(0xFF0A0A0A),
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp
            )
        }
    }
}

// ============================================================================
// OPTION B — OBSIDIAN PASTEL DECK (OLED Black + Sonar Rings + Chevron Beam)
// ============================================================================
@Composable
private fun ObsidianDeckStage(
    torch: TorchState,
    telemetry: TelemetrySnapshot,
    armedCount: Int,
    totalCount: Int,
    onToggle: () -> Unit,
    onDragChange: (Float, Float) -> Unit,
    onModeSelect: (TorchMode) -> Unit,
    onStrobeHzChange: (Float) -> Unit
) {
    val skin = LocalSkin.current
    val inf = rememberInfiniteTransition(label = "sonar")
    val ringPhase by inf.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "ring"
    )
    val powerAnim by animateFloatAsState(
        if (torch.isOn && torch.ledActuallyLit) torch.brightness else if (torch.isOn) 0.18f else 0f,
        spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "deck_pow"
    )
    val coreAccent = if (torch.mode == TorchMode.SOS || torch.mode == TorchMode.POLICE) {
        Color(0xFFFF4D6D)
    } else {
        LumenColors.PastelLavender
    }

    val shock = remember { Animatable(1f) }
    LaunchedEffect(torch.ignitionEpoch, telemetry.lastTriggeredAtMs) {
        if (torch.ignitionEpoch > 0L || telemetry.lastTriggeredAtMs > 0L) {
            shock.snapTo(0f)
            shock.animateTo(1f, tween(700))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(skin.background)
            .pointerInput(Unit) {
                detectTapGestures { onToggle() }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, drag ->
                    change.consume()
                    onDragChange(-drag.y / (size.height * 0.55f), drag.x / (size.width * 0.65f))
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f + (telemetry.tiltRoll * 20f).coerceIn(-28f, 28f)
            val cy = size.height * 0.44f

            // Concentric sonar verification rings (Ref 2 left phone!)
            for (i in 1..6) {
                val r = 46.dp.toPx() + i * 28.dp.toPx() + (if (torch.isOn) ringPhase * 12.dp.toPx() else 0f)
                val alpha = ((1f - i / 7.2f) * (if (torch.isOn) 0.45f else 0.18f)).coerceIn(0.03f, 0.5f)
                drawCircle(
                    color = coreAccent.copy(alpha = alpha),
                    radius = r,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.1.dp.toPx())
                )
            }

            // Shockwave pulse on ignite/gesture
            if (shock.value < 0.99f) {
                drawCircle(
                    color = coreAccent.copy(alpha = (1f - shock.value) * 0.65f),
                    radius = 48.dp.toPx() + shock.value * size.width * 0.55f,
                    center = Offset(cx, cy),
                    style = Stroke(width = (3f - shock.value * 2f).dp.toPx())
                )
            }

            // Ambient radial glow behind emitter
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        coreAccent.copy(alpha = 0.16f + powerAnim * 0.44f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = 160.dp.toPx() + powerAnim * 120.dp.toPx()
                ),
                radius = 280.dp.toPx(),
                center = Offset(cx, cy)
            )

            // Geometric upward chevron beam (direct Ref 2 homage!)
            val chevTopY = size.height * (0.64f - powerAnim * 0.08f)
            val chevW = 46.dp.toPx() + torch.beamSpread * 36.dp.toPx()
            val chevPath = Path().apply {
                moveTo(cx - chevW, size.height)
                lineTo(cx - chevW, chevTopY + 26.dp.toPx())
                lineTo(cx, chevTopY)
                lineTo(cx + chevW, chevTopY + 26.dp.toPx())
                lineTo(cx + chevW, size.height)
                close()
            }
            drawPath(
                path = chevPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        coreAccent.copy(alpha = 0.18f + powerAnim * 0.48f),
                        coreAccent.copy(alpha = 0.06f),
                        Color.Transparent
                    ),
                    startY = chevTopY,
                    endY = size.height * 0.94f
                )
            )

            // Solid luminous pastel power button core
            val btnR = 46.dp.toPx()
            drawCircle(
                color = if (torch.isOn) coreAccent else Color(0xFF1F1B29),
                radius = btnR,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = coreAccent.copy(alpha = 0.72f),
                radius = btnR + 1.5.dp.toPx(),
                center = Offset(cx, cy),
                style = Stroke(1.5.dp.toPx())
            )
        }

        // Center power icon aligned over emitter
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 86.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (torch.isOn) Icons.Rounded.FlashlightOn else Icons.Rounded.PowerSettingsNew,
                contentDescription = "Toggle flashlight",
                tint = if (torch.isOn) Color(0xFF140D1C) else LumenColors.PastelLavender,
                modifier = Modifier
                    .offset(
                        x = (telemetry.tiltRoll * 20f).coerceIn(-28f, 28f).dp,
                        y = (-6).dp
                    )
                    .size(34.dp)
            )
        }

        // Header Copy
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 68.dp, start = 22.dp, end = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "FlashGuesture",
                color = skin.textPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 26.sp,
                letterSpacing = (-0.7).sp
            )
            Text(
                text = if (torch.isOn) {
                    "${(torch.brightness * 100).roundToInt()}% power • ${torch.mode.label} • drag ↕ intensity"
                } else {
                    "Tap emitter or arm a gesture ($armedCount/$totalCount)"
                },
                color = skin.textSecondary,
                fontSize = 12.5.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        // Mode Chips + conditional Strobe slider above dock
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = 98.dp, start = 16.dp, end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (torch.mode == TorchMode.STROBE) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(skin.surface1.copy(alpha = 0.9f))
                        .border(1.dp, skin.border, RoundedCornerShape(18.dp))
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("STROBE", color = coreAccent, fontFamily = FontFamily.Monospace, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                    Slider(
                        value = torch.strobeHz,
                        onValueChange = onStrobeHzChange,
                        valueRange = 1f..20f,
                        colors = SliderDefaults.colors(thumbColor = coreAccent, activeTrackColor = coreAccent),
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp).height(26.dp)
                    )
                    Text("${"%.1f".format(torch.strobeHz)}Hz", color = skin.textPrimary, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TorchMode.entries.forEach { mode ->
                    val sel = torch.mode == mode
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (sel) coreAccent else skin.surface1.copy(alpha = 0.88f))
                            .border(1.dp, if (sel) coreAccent else skin.border, RoundedCornerShape(16.dp))
                            .clickable { onModeSelect(mode) }
                            .padding(horizontal = 14.dp, vertical = 9.dp)
                    ) {
                        Text(
                            text = mode.label,
                            color = if (sel) Color(0xFF140D1C) else skin.textSecondary,
                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 11.5.sp
                        )
                    }
                }
            }
        }
    }
}

// ============================================================================
// OPTION C — TACTILE PORCELAIN AURORA (Peach/Sky Glow + Dual-LED Pill Switch)
// ============================================================================
@Composable
private fun PorcelainAuroraStage(
    torch: TorchState,
    telemetry: TelemetrySnapshot,
    settings: AppSettings,
    armedCount: Int,
    totalCount: Int,
    onToggle: () -> Unit,
    onDragChange: (Float, Float) -> Unit,
    onWarmthChange: (Float) -> Unit,
    onNavigateTab: (AppTab) -> Unit
) {
    val skin = LocalSkin.current
    val inf = rememberInfiniteTransition(label = "aurora")
    val drift by inf.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(5200, easing = LinearEasing), RepeatMode.Reverse),
        label = "drift"
    )
    val blink by inf.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(3400, easing = LinearEasing), RepeatMode.Restart),
        label = "blink"
    )
    val eyeScaleY = if (blink > 0.92f) 0.22f else 1f
    val pow by animateFloatAsState(
        if (torch.isOn) torch.brightness else 0.45f,
        spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "au_pow"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(skin.background)
            .pointerInput(Unit) {
                detectDragGestures { change, drag ->
                    change.consume()
                    onDragChange(-drag.y / (size.height * 0.6f), drag.x / (size.width * 0.7f))
                }
            }
    ) {
        // Soft diffused sky-blue & warm peach-amber aurora clouds (Ref 3 centerpiece!)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        LumenColors.AuroraSky.copy(alpha = 0.45f + 0.15f * drift),
                        Color.Transparent
                    ),
                    center = Offset(w * (0.28f + drift * 0.08f), h * 0.42f),
                    radius = w * 0.64f
                ),
                radius = w * 0.64f,
                center = Offset(w * (0.28f + drift * 0.08f), h * 0.42f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        LumenColors.AuroraPeach.copy(alpha = 0.36f + pow * 0.36f),
                        Color.Transparent
                    ),
                    center = Offset(w * (0.74f - drift * 0.08f), h * 0.48f),
                    radius = w * (0.58f + pow * 0.16f)
                ),
                radius = w * 0.72f,
                center = Offset(w * (0.74f - drift * 0.08f), h * 0.48f)
            )
            // Soft concentric clay rings around central frosted orb
            for (i in 1..3) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.58f - i * 0.14f),
                    radius = 60.dp.toPx() + i * 24.dp.toPx() + drift * 6.dp.toPx(),
                    center = Offset(w / 2f, h * 0.42f),
                    style = Stroke(width = 1.6.dp.toPx())
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(top = 74.dp, bottom = 104.dp, start = 22.dp, end = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top subtle status pills
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FrostedPill("${torch.mode.label} • ${(5600 - torch.warmth * 2900).roundToInt()}K")
                FrostedPill("$armedCount/$totalCount ${if (armedCount == 0) "Off" else "Armed"}")
            }

            // Central frosted tactile emitter + serene title
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(116.dp)
                        .shadow(24.dp, CircleShape, ambientColor = LumenColors.AuroraPeach, spotColor = LumenColors.AuroraSky)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = if (torch.isOn) listOf(Color.White, Color(0xFFFFE1BF))
                                else listOf(Color(0xFFFFFFFF), Color(0xFFF2EFE9))
                            )
                        )
                        .border(1.5.dp, Color.White, CircleShape)
                        .clickable { onToggle() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (torch.isOn) Icons.Rounded.FlashlightOn else Icons.Rounded.WbSunny,
                        contentDescription = "Toggle flashlight",
                        tint = if (torch.isOn) Color(0xFFE87A3E) else LumenColors.Charcoal,
                        modifier = Modifier.size(38.dp)
                    )
                }

                Spacer(Modifier.height(22.dp))
                Text(
                    text = if (torch.isOn) "Illuminating at ${(torch.brightness * 100).roundToInt()}%" else "Ready to illuminate\nyour night",
                    color = LumenColors.Charcoal,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 25.sp,
                    lineHeight = 30.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    letterSpacing = (-0.6).sp
                )

                Spacer(Modifier.height(18.dp))

                // Signature Matte-Charcoal Dual-LED Pill Switch (Ref 3 bottom phone hero!)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FrostedPill(if (settings.pocketGuard) "Pocket Guard" else "Guard Off")
                    Box(
                        modifier = Modifier
                            .width(104.dp)
                            .height(54.dp)
                            .shadow(18.dp, RoundedCornerShape(28.dp), ambientColor = Color(0x601C1C1F))
                            .clip(RoundedCornerShape(28.dp))
                            .background(LumenColors.Charcoal)
                            .clickable { onToggle() },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.offset(
                                x = (telemetry.tiltRoll * 10f).coerceIn(-8f, 8f).dp,
                                y = (telemetry.tiltPitch * 6f).coerceIn(-4f, 4f).dp
                            )
                        ) {
                            repeat(2) {
                                Box(
                                    modifier = Modifier
                                        .width(if (torch.isOn) 9.dp else 7.dp)
                                        .height((if (torch.isOn) 20f else 15f).dp * eyeScaleY)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(if (torch.isOn) Color(0xFFFFD8A6) else Color.White)
                                )
                            }
                        }
                    }
                    FrostedPill(if (settings.hapticsEnabled) "Haptics On" else "Silent")
                }
            }

            // Frosted bottom control bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(16.dp, RoundedCornerShape(26.dp), ambientColor = Color(0x20000000))
                    .clip(RoundedCornerShape(26.dp))
                    .background(Color(0xEEFCFBF8))
                    .border(1.dp, Color.White, RoundedCornerShape(26.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFF0ECE4))
                        .clickable { onNavigateTab(AppTab.LAB) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.GraphicEq, null, tint = LumenColors.Charcoal, modifier = Modifier.size(18.dp))
                }
                Slider(
                    value = torch.warmth,
                    onValueChange = onWarmthChange,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = LumenColors.Charcoal,
                        activeTrackColor = LumenColors.AuroraPeach,
                        inactiveTrackColor = Color(0xFFE6E0D6)
                    ),
                    modifier = Modifier.weight(1f).height(26.dp)
                )
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (torch.isOn) Color(0xFFE87A3E) else LumenColors.Charcoal)
                        .clickable { onToggle() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.PowerSettingsNew, null, tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun FrostedPill(label: String) {
    Box(
        modifier = Modifier
            .shadow(6.dp, RoundedCornerShape(16.dp), ambientColor = Color(0x18000000))
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xEBFFFFFF))
            .border(1.dp, Color.White, RoundedCornerShape(16.dp))
            .padding(horizontal = 11.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            color = LumenColors.Charcoal,
            fontWeight = FontWeight.Medium,
            fontSize = 10.5.sp
        )
    }
}
