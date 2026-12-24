package com.kushal.lumen.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kushal.lumen.data.AppSettings
import com.kushal.lumen.data.CustomGesture
import com.kushal.lumen.data.GestureCatalog
import com.kushal.lumen.data.GestureConfig
import com.kushal.lumen.data.GestureId
import com.kushal.lumen.data.TelemetrySnapshot
import com.kushal.lumen.data.TorchMode
import com.kushal.lumen.data.TorchState
import com.kushal.lumen.ui.components.CustomPathArt
import com.kushal.lumen.ui.components.GestureMicroArt
import com.kushal.lumen.ui.theme.FieldTheme
import com.kushal.lumen.ui.theme.NDotFont
import kotlin.math.roundToInt

/**
 * FIELD Home Screen — Clean, zero-lag, gesture-first flashlight control:
 * - Simple ON/OFF + Brightness + SOS (no confusing flash-mode clutter)
 * - 4 customizable quick-access gesture widgets (tap card to arm/disarm, tap ⇄ to assign any of 25 gestures)
 * - Rich GPU-accelerated micro-animations (iris-bloom shockwave, rotating torch icon, widget spring bounce)
 * - Rendered inside Column(weight(1f)) above FloatingNavDock so overlap is mathematically impossible.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StageScreen(
    torch: TorchState,
    telemetry: TelemetrySnapshot,
    settings: AppSettings,
    configs: Map<GestureId, GestureConfig>,
    customGestures: List<CustomGesture>,
    armedCount: Int,
    totalCount: Int,
    onToggle: () -> Unit,
    onToggleSos: () -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onToggleSlot: (String) -> Unit,
    onAssignQuickSlot: (Int, String) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var editingSlot by remember { mutableStateOf<Int?>(null) }

    val powerAnim by animateFloatAsState(
        targetValue = if (torch.isOn) torch.brightness else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow),
        label = "pow"
    )
    val auraColor by animateColorAsState(
        targetValue = when {
            torch.isOn && torch.mode == TorchMode.SOS -> FieldTheme.AlertRed
            torch.isOn -> FieldTheme.BeamAmber
            else -> FieldTheme.Ink
        },
        animationSpec = tween(320),
        label = "auraColor"
    )

    // One-shot iris shockwave on ON/OFF or gesture fire (idle = 0 GPU cost!)
    val irisBurst = remember { Animatable(1f) }
    LaunchedEffect(torch.isOn, torch.ignitionEpoch, telemetry.lastTriggeredAtMs) {
        irisBurst.snapTo(0f)
        irisBurst.animateTo(1f, tween(580, easing = FastOutSlowInEasing))
    }

    val slots = settings.quickSlots.take(4).let {
        if (it.size == 4) it else listOf(
            "B:${GestureId.MOTO_CHOP.name}",
            "B:${GestureId.DOUBLE_CLAP.name}",
            "B:${GestureId.PROXIMITY_WAVE.name}",
            "B:${GestureId.MAGNET_SNAP.name}"
        )
    }
    var showToast by remember { mutableStateOf(false) }
    LaunchedEffect(telemetry.lastTriggeredAtMs) {
        if (telemetry.lastTriggeredAtMs > 0L && System.currentTimeMillis() - telemetry.lastTriggeredAtMs < 2400L) {
            showToast = true
            kotlinx.coroutines.delay(2200L)
            showToast = false
        }
    }
    val recentTitle = if (showToast) {
        telemetry.lastTriggeredId?.let { GestureCatalog.byId[it]?.let { s -> "${s.shortCode} • ${s.name.uppercase()}" } }
            ?: telemetry.lastTriggeredName?.let { "USR • ${it.uppercase()}" }
    } else null

    Box(modifier = modifier.fillMaxSize().background(FieldTheme.Background)) {
        // Lightweight single-pass blurred aura + shockwave ring
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height * 0.44f
            val r = size.width * (0.55f + powerAnim * 0.34f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        auraColor.copy(alpha = if (torch.isOn) 0.52f else 0.65f),
                        auraColor.copy(alpha = if (torch.isOn) 0.16f else 0.22f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = r
                ),
                radius = r,
                center = Offset(cx, cy)
            )
            if (irisBurst.value < 0.99f) {
                val expand = 50.dp.toPx() + irisBurst.value * size.width * 0.58f
                drawCircle(
                    color = auraColor.copy(alpha = (1f - irisBurst.value) * 0.42f),
                    radius = expand,
                    center = Offset(cx, cy),
                    style = Stroke(width = (3f - irisBurst.value * 2.2f).dp.toPx())
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Minimal Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(if (torch.isOn) FieldTheme.SignalOrange else FieldTheme.Ink)
                    )
                    Text(
                        text = "FLASHGUESTURE",
                        color = FieldTheme.Ink,
                        fontFamily = NDotFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        letterSpacing = 0.7.sp
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(FieldTheme.Surface)
                            .border(1.dp, FieldTheme.Border, RoundedCornerShape(16.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "$armedCount/$totalCount",
                            color = if (armedCount > 0) FieldTheme.SignalGreen else FieldTheme.TextMuted,
                            fontFamily = NDotFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(FieldTheme.Surface)
                            .border(1.dp, FieldTheme.Border, CircleShape)
                            .clickable { onOpenSettings() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Tune, "Settings", tint = FieldTheme.Ink, modifier = Modifier.size(16.dp))
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // 2. Hero NDot Display Title
            AnimatedContent(
                targetState = if (torch.isOn) "BEAM ACTIVE" else "YOUR BEAM",
                transitionSpec = { (fadeIn() + slideInVertically { it / 3 }) togetherWith (fadeOut() + slideOutVertically { -it / 3 }) },
                label = "hero_title"
            ) { title ->
                Text(
                    text = title,
                    color = FieldTheme.Ink,
                    fontFamily = NDotFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 30.sp,
                    letterSpacing = 0.4.sp
                )
            }
            Text(
                text = if (torch.isOn) {
                    "${(torch.brightness * 100).roundToInt()}% • ${torch.mode.label.uppercase()}"
                } else {
                    "TAP TO ARM  •  ⇄ TO SWAP"
                },
                color = FieldTheme.TextSecondary,
                fontFamily = NDotFont,
                fontSize = 10.sp,
                letterSpacing = 0.7.sp,
                modifier = Modifier.padding(top = 2.dp)
            )

            AnimatedVisibility(
                visible = recentTitle != null,
                enter = fadeIn() + scaleIn(initialScale = 0.92f),
                exit = fadeOut() + scaleOut(targetScale = 0.92f)
            ) {
                recentTitle?.let { label ->
                    Row(
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(FieldTheme.Ink)
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(6.dp).clip(CircleShape).background(FieldTheme.SignalOrange))
                        Text(label, color = Color.White, fontFamily = NDotFont, fontSize = 10.sp)
                    }
                }
            }

            // 3. Responsive 2x2 Customizable Quick-Access Gesture Widgets (supports built-in + custom!)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickSlotWidget(slots[0], configs, customGestures, darkStyle = false, onToggle = { onToggleSlot(slots[0]) }, onSwap = { editingSlot = 0 }, modifier = Modifier.weight(1f).testTag("quick_slot_0"))
                    QuickSlotWidget(slots[1], configs, customGestures, darkStyle = true, onToggle = { onToggleSlot(slots[1]) }, onSwap = { editingSlot = 1 }, modifier = Modifier.weight(1f).testTag("quick_slot_1"))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickSlotWidget(slots[2], configs, customGestures, darkStyle = true, onToggle = { onToggleSlot(slots[2]) }, onSwap = { editingSlot = 2 }, modifier = Modifier.weight(1f).testTag("quick_slot_2"))
                    QuickSlotWidget(slots[3], configs, customGestures, darkStyle = false, onToggle = { onToggleSlot(slots[3]) }, onSwap = { editingSlot = 3 }, modifier = Modifier.weight(1f).testTag("quick_slot_3"))
                }
            }

            // 4. Clean Brightness + SOS Strip (Zero confusing flash mode clutter)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White)
                    .border(1.dp, FieldTheme.Border, RoundedCornerShape(18.dp))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("DIM", color = FieldTheme.TextMuted, fontFamily = NDotFont, fontSize = 9.5.sp)
                Slider(
                    value = torch.brightness,
                    onValueChange = onBrightnessChange,
                    valueRange = 0.1f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = FieldTheme.Ink,
                        activeTrackColor = FieldTheme.Ink,
                        inactiveTrackColor = FieldTheme.SurfaceSubtle
                    ),
                    modifier = Modifier.weight(1f).height(26.dp)
                )
                val sosActive = torch.isOn && torch.mode == TorchMode.SOS
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (sosActive) FieldTheme.AlertRed else FieldTheme.SurfaceMuted)
                        .clickable { onToggleSos() }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "SOS",
                        color = if (sosActive) Color.White else FieldTheme.Ink,
                        fontFamily = NDotFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // 5. Primary Tactile Ignite Flashlight CTA (animated icon rotation + spring press!)
            val ctaInteraction = remember { MutableInteractionSource() }
            val ctaPressed by ctaInteraction.collectIsPressedAsState()
            val ctaScale by animateFloatAsState(
                if (ctaPressed) 0.96f else 1f,
                spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
                label = "cta_sc"
            )
            val ctaBg by animateColorAsState(
                if (torch.isOn) FieldTheme.AlertRed else FieldTheme.Ink,
                tween(220),
                label = "cta_bg"
            )
            val iconRot by animateFloatAsState(
                if (torch.isOn) -18f else 0f,
                spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
                label = "icon_rot"
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("ignite_cta")
                    .graphicsLayer {
                        scaleX = ctaScale
                        scaleY = ctaScale
                    }
                    .clip(RoundedCornerShape(26.dp))
                    .background(ctaBg)
                    .clickable(interactionSource = ctaInteraction, indication = null) { onToggle() },
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = if (torch.isOn) Icons.Rounded.FlashlightOff else Icons.Rounded.FlashlightOn,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier
                            .size(18.dp)
                            .graphicsLayer { rotationZ = iconRot }
                    )
                    Text(
                        text = if (torch.isOn) "KILL BEAM • ${(torch.brightness * 100).roundToInt()}%" else "IGNITE FLASHLIGHT",
                        color = Color.White,
                        fontFamily = NDotFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        letterSpacing = 0.8.sp
                    )
                }
            }
        }
    }

    // Quick-Slot Picker Bottom Sheet
    editingSlot?.let { slotIdx ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { editingSlot = null },
            sheetState = sheetState,
            containerColor = FieldTheme.Surface,
            dragHandle = null
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 18.dp)) {
                Text("SLOT 0${slotIdx + 1} // ASSIGN GESTURE", color = FieldTheme.TextMuted, fontFamily = NDotFont, fontSize = 10.sp)
                Text("Pick any of ${GestureCatalog.all.size + customGestures.size} triggers", color = FieldTheme.Ink, fontWeight = FontWeight.Bold, fontSize = 20.sp, modifier = Modifier.padding(top = 2.dp, bottom = 12.dp))
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(420.dp),
                    contentPadding = PaddingValues(bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(customGestures, key = { "sc_${it.id}" }) { cg ->
                        val key = "C:${cg.id}"
                        val selected = slots[slotIdx] == key
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (selected) FieldTheme.Ink else FieldTheme.Background)
                                .border(1.dp, if (selected) FieldTheme.Ink else FieldTheme.Border, RoundedCornerShape(16.dp))
                                .clickable {
                                    onAssignQuickSlot(slotIdx, key)
                                    editingSlot = null
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CustomPathArt(cg.pathPreview, accent = if (selected) Color.White else FieldTheme.Ink, active = selected, modifier = Modifier.size(34.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(cg.name, color = if (selected) Color.White else FieldTheme.Ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                Text("CUSTOM • ${cg.action.label}", color = if (selected) Color.White.copy(alpha = 0.7f) else FieldTheme.TextMuted, fontFamily = FontFamily.Monospace, fontSize = 9.5.sp)
                            }
                            if (selected) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                    items(GestureCatalog.all, key = { it.id.name }) { spec ->
                        val key = "B:${spec.id.name}"
                        val selected = slots[slotIdx] == key
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (selected) FieldTheme.Ink else FieldTheme.Background)
                                .border(1.dp, if (selected) FieldTheme.Ink else FieldTheme.Border, RoundedCornerShape(16.dp))
                                .clickable {
                                    onAssignQuickSlot(slotIdx, key)
                                    editingSlot = null
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            GestureMicroArt(
                                id = spec.id,
                                accent = if (selected) Color.White else FieldTheme.Ink,
                                active = selected,
                                modifier = Modifier.size(34.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(spec.name, color = if (selected) Color.White else FieldTheme.Ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                Text("${spec.category.title} • ${spec.sensorLabel}", color = if (selected) Color.White.copy(alpha = 0.7f) else FieldTheme.TextMuted, fontFamily = FontFamily.Monospace, fontSize = 9.5.sp)
                            }
                            if (selected) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickSlotWidget(
    slotKey: String,
    configs: Map<GestureId, GestureConfig>,
    customGestures: List<CustomGesture>,
    darkStyle: Boolean,
    onToggle: () -> Unit,
    onSwap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val custom = if (slotKey.startsWith("C:")) customGestures.firstOrNull { it.id == slotKey.removePrefix("C:") } else null
    val spec = if (custom == null) {
        val gid = runCatching { GestureId.valueOf(slotKey.removePrefix("B:")) }.getOrDefault(GestureId.MOTO_CHOP)
        GestureCatalog.byId[gid] ?: GestureCatalog.all[0]
    } else null

    val active = custom?.enabled ?: (configs[spec?.id]?.enabled == true)
    val title = custom?.name ?: spec?.name ?: "Gesture"
    val count = custom?.triggerCount ?: (configs[spec?.id]?.triggerCount ?: 0)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.94f else if (active) 1.02f else 1f,
        spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessHigh),
        label = "qw_sc"
    )
    val bg by animateColorAsState(
        when {
            active -> FieldTheme.Ink
            darkStyle -> Color(0xFF1A1A1E)
            else -> Color.White
        },
        tween(150),
        label = "qw_bg"
    )
    val fg = if (active || darkStyle) Color.White else FieldTheme.Ink

    // Expanding micro-ripple when card is armed
    val pulse = remember { Animatable(1f) }
    LaunchedEffect(active) {
        if (active) {
            pulse.snapTo(0f)
            pulse.animateTo(1f, tween(420))
        }
    }

    Box(
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(118.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(bg)
                .border(if (active) 1.6.dp else 1.dp, if (active) FieldTheme.SignalOrange else FieldTheme.Border, RoundedCornerShape(20.dp))
                .clickable(interactionSource = interaction, indication = null) { onToggle() }
        ) {
            if (pulse.value < 0.99f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        color = FieldTheme.SignalOrange.copy(alpha = (1f - pulse.value) * 0.5f),
                        radius = 14.dp.toPx() + pulse.value * size.maxDimension * 0.7f,
                        center = Offset(size.width * 0.2f, size.height * 0.2f),
                        style = Stroke(width = (2.8f - pulse.value * 2f).dp.toPx())
                    )
                }
            }
            Column(
                modifier = Modifier.fillMaxSize().padding(11.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (active) FieldTheme.SignalOrange else fg.copy(alpha = 0.25f))
                    )
                    Text(
                        text = if (active) "ARMED" else "OFF",
                        color = if (active) FieldTheme.SignalOrange else fg.copy(alpha = 0.55f),
                        fontFamily = NDotFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(fg.copy(alpha = 0.12f))
                        .border(1.dp, fg.copy(alpha = 0.16f), CircleShape)
                        .clickable { onSwap() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.SwapHoriz, "Change widget gesture", tint = fg, modifier = Modifier.size(16.dp))
                }
            }

            if (custom != null) {
                CustomPathArt(pathPreview = custom.pathPreview, accent = fg, active = active, modifier = Modifier.size(42.dp).align(Alignment.CenterHorizontally))
            } else if (spec != null) {
                GestureMicroArt(id = spec.id, accent = fg, active = active, modifier = Modifier.size(42.dp).align(Alignment.CenterHorizontally))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    color = fg,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "$count",
                    color = fg.copy(alpha = 0.6f),
                    fontFamily = NDotFont,
                    fontSize = 10.sp
                )
            }
            }
        }
    }
}
