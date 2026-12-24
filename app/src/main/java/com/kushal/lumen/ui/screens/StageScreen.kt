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
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kushal.lumen.data.AppSettings
import com.kushal.lumen.data.GestureCatalog
import com.kushal.lumen.data.GestureConfig
import com.kushal.lumen.data.GestureId
import com.kushal.lumen.data.TelemetrySnapshot
import com.kushal.lumen.data.TorchMode
import com.kushal.lumen.data.TorchState
import com.kushal.lumen.ui.components.GestureMicroArt
import com.kushal.lumen.ui.theme.FieldTheme
import com.kushal.lumen.ui.theme.NDotFont
import kotlin.math.roundToInt

/**
 * FIELD Home Screen — Clean Swiss Gallery Light layout with:
 * - Zero overlap (structured vertical layout with generous padding above dock)
 * - NDot dot-matrix display typography
 * - 4 customizable quick-access gesture widgets (tap card to toggle ON/OFF, tap swap icon to reassign)
 * - Immersive radial iris-bloom ON/OFF aura animation & tactile CTA press physics
 * - 120fps-optimized rendering (zero idle infinite loops, value-equal snapshots)
 */
@OptIn(ExperimentalMaterial3Api::class)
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
    onToggleGesture: (GestureId) -> Unit,
    onAssignQuickSlot: (Int, GestureId) -> Unit,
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
            torch.isOn && (torch.mode == TorchMode.SOS || torch.mode == TorchMode.POLICE) -> FieldTheme.AlertRed
            torch.isOn -> FieldTheme.BeamAmber
            else -> FieldTheme.Ink
        },
        animationSpec = tween(360),
        label = "auraColor"
    )

    // Immersive one-shot iris shockwave whenever torch flips ON or OFF or gesture fires
    val irisBurst = remember { Animatable(1f) }
    LaunchedEffect(torch.isOn, torch.ignitionEpoch, telemetry.lastTriggeredAtMs) {
        irisBurst.snapTo(0f)
        irisBurst.animateTo(1f, tween(680, easing = FastOutSlowInEasing))
    }

    val kelvin = (5600 - torch.warmth * 2900).roundToInt()
    val slots = settings.quickSlots.take(4).let {
        if (it.size == 4) it else listOf(GestureId.MOTO_CHOP, GestureId.DOUBLE_CLAP, GestureId.PROXIMITY_WAVE, GestureId.MAGNET_SNAP)
    }
    val recentSpec = telemetry.lastTriggeredId?.let { id ->
        if (System.currentTimeMillis() - telemetry.lastTriggeredAtMs < 2200L) GestureCatalog.byId[id] else null
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(FieldTheme.Background)
            .pointerInput(Unit) {
                detectDragGestures { change, drag ->
                    change.consume()
                    onDragChange(-drag.y / (size.height * 0.65f), drag.x / (size.width * 0.75f))
                }
            }
    ) {
        // Lightweight single-pass blurred radial aura mist + iris shockwave
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height * 0.44f
            val r = size.width * (0.56f + powerAnim * 0.34f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        auraColor.copy(alpha = if (torch.isOn) 0.56f else 0.72f),
                        auraColor.copy(alpha = if (torch.isOn) 0.18f else 0.28f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = r
                ),
                radius = r,
                center = Offset(cx, cy)
            )
            if (irisBurst.value < 0.99f) {
                val expand = 60.dp.toPx() + irisBurst.value * size.width * 0.62f
                drawCircle(
                    color = auraColor.copy(alpha = (1f - irisBurst.value) * 0.45f),
                    radius = expand,
                    center = Offset(cx, cy),
                    style = Stroke(width = (3.2f - irisBurst.value * 2.4f).dp.toPx())
                )
            }
        }

        // Main structured vertical flow — GUARANTEED ZERO OVERLAP on every screen height!
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 10.dp, bottom = 92.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Minimal Top Bar (Brand dot mark + Armed pill + Settings)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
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
                        letterSpacing = 0.8.sp
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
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

            Spacer(Modifier.height(14.dp))

            // 2. Hero NDot Display Title & Live Readout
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
                    fontSize = 32.sp,
                    letterSpacing = 0.5.sp
                )
            }
            Text(
                text = if (torch.isOn) {
                    "${(torch.brightness * 100).roundToInt()}%  •  ${kelvin}K  •  ${torch.mode.label.uppercase()}"
                } else {
                    "STANDBY  •  ${kelvin}K  •  TAP SWAP TO CUSTOMIZE"
                },
                color = FieldTheme.TextSecondary,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                letterSpacing = 0.8.sp,
                modifier = Modifier.padding(top = 2.dp)
            )

            // Optional gesture fired toast
            AnimatedVisibility(
                visible = recentSpec != null,
                enter = fadeIn() + scaleIn(initialScale = 0.92f),
                exit = fadeOut() + scaleOut(targetScale = 0.92f)
            ) {
                recentSpec?.let { spec ->
                    Row(
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(FieldTheme.Ink)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(6.dp).clip(CircleShape).background(FieldTheme.SignalOrange))
                        Text(
                            text = "${spec.shortCode} • ${spec.name.uppercase()}",
                            color = Color.White,
                            fontFamily = NDotFont,
                            fontSize = 10.sp
                        )
                    }
                }
            }

            // 3. Responsive 2x2 Customizable Quick-Access Gesture Widgets (ZERO overlap!)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    QuickGestureWidget(
                        spec = GestureCatalog.byId[slots[0]] ?: GestureCatalog.all[0],
                        config = configs[slots[0]],
                        darkStyle = false,
                        onToggle = { onToggleGesture(slots[0]) },
                        onSwap = { editingSlot = 0 },
                        modifier = Modifier.weight(1f)
                    )
                    QuickGestureWidget(
                        spec = GestureCatalog.byId[slots[1]] ?: GestureCatalog.all[1],
                        config = configs[slots[1]],
                        darkStyle = true,
                        onToggle = { onToggleGesture(slots[1]) },
                        onSwap = { editingSlot = 1 },
                        modifier = Modifier.weight(1f).offset(y = 10.dp)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    QuickGestureWidget(
                        spec = GestureCatalog.byId[slots[2]] ?: GestureCatalog.all[2],
                        config = configs[slots[2]],
                        darkStyle = true,
                        onToggle = { onToggleGesture(slots[2]) },
                        onSwap = { editingSlot = 2 },
                        modifier = Modifier.weight(1f).offset(y = (-4).dp)
                    )
                    QuickGestureWidget(
                        spec = GestureCatalog.byId[slots[3]] ?: GestureCatalog.all[3],
                        config = configs[slots[3]],
                        darkStyle = false,
                        onToggle = { onToggleGesture(slots[3]) },
                        onSwap = { editingSlot = 3 },
                        modifier = Modifier.weight(1f).offset(y = 6.dp)
                    )
                }
            }

            // 4. Compact Mode Selector Strip (cleanly positioned above Ignite button)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                TorchMode.entries.forEach { mode ->
                    val sel = torch.mode == mode
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (sel) FieldTheme.Ink else Color(0xE8FFFFFF))
                            .border(1.dp, if (sel) FieldTheme.Ink else FieldTheme.Border, RoundedCornerShape(14.dp))
                            .clickable { onModeSelect(mode) }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = mode.label.uppercase(),
                            color = if (sel) Color.White else FieldTheme.TextSecondary,
                            fontFamily = NDotFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 0.5.sp
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // 5. Primary Tactile Ignite Flashlight CTA (NEVER overlaps widgets or dock!)
            val ctaInteraction = remember { MutableInteractionSource() }
            val ctaPressed by ctaInteraction.collectIsPressedAsState()
            val ctaScale by animateFloatAsState(
                if (ctaPressed) 0.96f else 1f,
                spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
                label = "cta_sc"
            )
            val ctaBg by animateColorAsState(
                if (torch.isOn) FieldTheme.AlertRed else FieldTheme.Ink,
                tween(240),
                label = "cta_bg"
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .graphicsLayer {
                        scaleX = ctaScale
                        scaleY = ctaScale
                    }
                    .shadow(10.dp, RoundedCornerShape(27.dp), ambientColor = Color(0x38000000))
                    .clip(RoundedCornerShape(27.dp))
                    .background(ctaBg)
                    .clickable(interactionSource = ctaInteraction, indication = null) { onToggle() },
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

    // Customizable Quick-Slot Picker Bottom Sheet (pick ANY of the 25 gestures!)
    editingSlot?.let { slotIdx ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { editingSlot = null },
            sheetState = sheetState,
            containerColor = FieldTheme.Surface,
            dragHandle = null
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 18.dp)
            ) {
                Text(
                    text = "SLOT 0${slotIdx + 1} // ASSIGN GESTURE",
                    color = FieldTheme.TextMuted,
                    fontFamily = NDotFont,
                    fontSize = 10.sp
                )
                Text(
                    text = "Pick any of ${GestureCatalog.all.size} triggers",
                    color = FieldTheme.Ink,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    modifier = Modifier.padding(top = 2.dp, bottom = 12.dp)
                )
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(420.dp),
                    contentPadding = PaddingValues(bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(GestureCatalog.all, key = { it.id.name }) { spec ->
                        val selected = slots[slotIdx] == spec.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (selected) FieldTheme.Ink else FieldTheme.Background)
                                .border(1.dp, if (selected) FieldTheme.Ink else FieldTheme.Border, RoundedCornerShape(16.dp))
                                .clickable {
                                    onAssignQuickSlot(slotIdx, spec.id)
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
                                Text(
                                    text = spec.name,
                                    color = if (selected) Color.White else FieldTheme.Ink,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = "${spec.category.title} • ${spec.sensorLabel}",
                                    color = if (selected) Color.White.copy(alpha = 0.7f) else FieldTheme.TextMuted,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 9.5.sp
                                )
                            }
                            if (selected) {
                                Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickGestureWidget(
    spec: com.kushal.lumen.data.GestureSpec,
    config: GestureConfig?,
    darkStyle: Boolean,
    onToggle: () -> Unit,
    onSwap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val active = config?.enabled == true
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.94f else if (active) 1.02f else 1f,
        spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMedium),
        label = "qw_sc"
    )

    val bg by animateColorAsState(
        when {
            active && darkStyle -> FieldTheme.Ink
            active -> FieldTheme.Ink
            darkStyle -> Color(0xFF1A1A1E)
            else -> Color.White
        },
        tween(240),
        label = "qw_bg"
    )
    val fg = if (active || darkStyle) Color.White else FieldTheme.Ink
    val borderCol = if (active) FieldTheme.SignalOrange else FieldTheme.Border

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(126.dp)
                .shadow(if (active) 12.dp else 6.dp, RoundedCornerShape(22.dp), ambientColor = Color(0x24000000))
                .clip(RoundedCornerShape(22.dp))
                .background(bg)
                .border(if (active) 1.6.dp else 1.dp, borderCol, RoundedCornerShape(22.dp))
                .clickable(interactionSource = interaction, indication = null) { onToggle() }
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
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
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(fg.copy(alpha = 0.1f))
                        .clickable { onSwap() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.SwapHoriz, "Change widget gesture", tint = fg, modifier = Modifier.size(13.dp))
                }
            }

            GestureMicroArt(
                id = spec.id,
                accent = fg,
                active = active,
                modifier = Modifier.size(44.dp).align(Alignment.CenterHorizontally)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = spec.name,
                    color = fg,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${config?.triggerCount ?: 0}",
                    color = fg.copy(alpha = 0.6f),
                    fontFamily = NDotFont,
                    fontSize = 10.sp
                )
            }
        }
    }
}
