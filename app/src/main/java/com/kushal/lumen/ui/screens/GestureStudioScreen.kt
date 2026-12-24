package com.kushal.lumen.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kushal.lumen.data.GestureAction
import com.kushal.lumen.data.GestureCatalog
import com.kushal.lumen.data.GestureCategory
import com.kushal.lumen.data.GestureConfig
import com.kushal.lumen.data.GestureId
import com.kushal.lumen.data.GestureSpec
import com.kushal.lumen.data.TelemetrySnapshot
import com.kushal.lumen.ui.components.GestureMicroArt
import com.kushal.lumen.ui.components.TactileSwitch
import com.kushal.lumen.ui.theme.FieldTheme
import com.kushal.lumen.ui.theme.NDotFont
import kotlin.math.roundToInt

/**
 * Visual-First 25-Gesture Bento Studio:
 * - Single-axis LazyVerticalGrid (zero nested scrollables = 120 FPS!)
 * - Minimal text: large 70dp live animated illustrations + short name + spring TactileSwitch
 * - Category icon pills at top + visual 3-step calibration sheet (zero reading walls)
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GestureStudioScreen(
    configs: Map<GestureId, GestureConfig>,
    telemetry: TelemetrySnapshot,
    onUpdateGesture: (GestureId, (GestureConfig) -> GestureConfig) -> Unit,
    onSimulateGesture: (GestureId) -> Unit,
    onRequestMicPermission: () -> Unit,
    onDisarmAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCat by remember { mutableStateOf<GestureCategory?>(null) }
    var inspectedSpec by remember { mutableStateOf<GestureSpec?>(null) }
    val armed = remember(configs) { configs.values.count { it.enabled } }
    val filtered = remember(selectedCat) {
        if (selectedCat == null) GestureCatalog.all else GestureCatalog.all.filter { it.category == selectedCat }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(FieldTheme.Background)
            .statusBarsPadding()
    ) {
        // Minimal Visual Header + Category Icon Strip
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "25 SIGNALS",
                color = FieldTheme.Ink,
                fontFamily = NDotFont,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (armed > 0) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(FieldTheme.Surface)
                            .border(1.dp, FieldTheme.Border, RoundedCornerShape(14.dp))
                            .clickable { onDisarmAll() }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text("RESET", color = FieldTheme.AlertRed, fontFamily = NDotFont, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (armed > 0) FieldTheme.Ink else FieldTheme.Surface)
                        .border(1.dp, FieldTheme.Border, RoundedCornerShape(14.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "$armed/25",
                        color = if (armed > 0) FieldTheme.SignalOrange else FieldTheme.TextMuted,
                        fontFamily = NDotFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.5.sp
                    )
                }
            }
        }

        // Category Icon Filter Pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            CatPill(
                label = "ALL",
                icon = Icons.Rounded.Bolt,
                selected = selectedCat == null,
                onClick = { selectedCat = null }
            )
            GestureCategory.entries.forEach { cat ->
                val icon = when (cat) {
                    GestureCategory.MOTION -> Icons.Rounded.Vibration
                    GestureCategory.GYRO -> Icons.AutoMirrored.Rounded.RotateRight
                    GestureCategory.ACOUSTIC -> Icons.Rounded.GraphicEq
                    GestureCategory.ENVIRONMENT -> Icons.Rounded.Sensors
                    GestureCategory.HARDWARE -> Icons.Rounded.Keyboard
                }
                CatPill(
                    label = cat.title.uppercase(),
                    icon = icon,
                    selected = selectedCat == cat,
                    onClick = { selectedCat = if (selectedCat == cat) null else cat }
                )
            }
        }

        // Single-axis 2-Column Visual Bento Grid (120 FPS!)
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!telemetry.micPermissionGranted) {
                item(span = { GridItemSpan(2) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(FieldTheme.Ink)
                            .clickable { onRequestMicPermission() }
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(Modifier.size(30.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Mic, null, tint = FieldTheme.Ink, modifier = Modifier.size(16.dp))
                        }
                        Text("TAP TO UNLOCK 6 AUDIO TRIGGERS", color = Color.White, fontFamily = NDotFont, fontSize = 10.sp)
                    }
                }
            }

            items(filtered, key = { it.id.name }) { spec ->
                val cfg = configs[spec.id] ?: GestureConfig(false, spec.defaultSensitivity, spec.defaultAction)
                BentoGestureCard(
                    spec = spec,
                    cfg = cfg,
                    onToggle = { en -> onUpdateGesture(spec.id) { it.copy(enabled = en) } },
                    onInspect = { inspectedSpec = spec }
                )
            }
        }
    }

    // Visual-First Calibration Sheet (minimal text, visual 3-step icon flow + large live illustration!)
    inspectedSpec?.let { spec ->
        val cfg = configs[spec.id] ?: GestureConfig(false, spec.defaultSensitivity, spec.defaultAction)
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { inspectedSpec = null },
            sheetState = sheetState,
            containerColor = FieldTheme.Surface,
            dragHandle = null
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Hero live animated illustration + switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(spec.shortCode, color = FieldTheme.SignalOrange, fontFamily = NDotFont, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    TactileSwitch(
                        checked = cfg.enabled,
                        onCheckedChange = { en -> onUpdateGesture(spec.id) { it.copy(enabled = en) } }
                    )
                }

                Box(
                    modifier = Modifier
                        .size(104.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(if (cfg.enabled) FieldTheme.Ink else FieldTheme.SurfaceMuted),
                    contentAlignment = Alignment.Center
                ) {
                    GestureMicroArt(
                        id = spec.id,
                        accent = if (cfg.enabled) Color.White else FieldTheme.Ink,
                        active = true,
                        modifier = Modifier.size(72.dp)
                    )
                }

                Text(spec.name, color = FieldTheme.Ink, fontWeight = FontWeight.Bold, fontSize = 20.sp)

                // Visual 3-Chip Flow instead of walls of text!
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(FieldTheme.Background)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FlowChip(spec.category.title.uppercase())
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = FieldTheme.TextMuted, modifier = Modifier.size(14.dp))
                    FlowChip(spec.shortCode)
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = FieldTheme.TextMuted, modifier = Modifier.size(14.dp))
                    FlowChip(cfg.action.label.uppercase())
                }

                // Sensitivity Slider
                Column(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(FieldTheme.Background).padding(12.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("SENSITIVITY", color = FieldTheme.TextMuted, fontFamily = NDotFont, fontSize = 9.5.sp)
                        Text("${(cfg.sensitivity * 100).roundToInt()}%", color = FieldTheme.Ink, fontFamily = NDotFont, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                    Slider(
                        value = cfg.sensitivity,
                        onValueChange = { v -> onUpdateGesture(spec.id) { it.copy(sensitivity = v) } },
                        valueRange = 0.1f..0.95f,
                        colors = SliderDefaults.colors(thumbColor = FieldTheme.Ink, activeTrackColor = FieldTheme.Ink, inactiveTrackColor = FieldTheme.SurfaceSubtle)
                    )
                }

                // Compact Action Chips
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    GestureAction.entries.forEach { act ->
                        val picked = cfg.action == act
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (picked) FieldTheme.Ink else FieldTheme.Background)
                                .border(1.dp, if (picked) FieldTheme.Ink else FieldTheme.Border, RoundedCornerShape(12.dp))
                                .clickable { onUpdateGesture(spec.id) { it.copy(action = act) } }
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Text(act.label, color = if (picked) Color.White else FieldTheme.TextSecondary, fontSize = 11.sp, fontWeight = if (picked) FontWeight.SemiBold else FontWeight.Normal)
                        }
                    }
                }

                Button(
                    onClick = { onSimulateGesture(spec.id) },
                    colors = ButtonDefaults.buttonColors(containerColor = FieldTheme.Ink, contentColor = Color.White),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("TEST FIRE", fontFamily = NDotFont, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                Spacer(Modifier.height(6.dp))
            }
        }
    }
}

@Composable
private fun BentoGestureCard(
    spec: GestureSpec,
    cfg: GestureConfig,
    onToggle: (Boolean) -> Unit,
    onInspect: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.94f else if (cfg.enabled) 1.015f else 1f,
        spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessHigh),
        label = "bgc_${spec.id}"
    )
    val pop = remember { Animatable(0f) }
    val ripple = remember { Animatable(1f) }
    LaunchedEffect(cfg.enabled) {
        if (cfg.enabled) {
            pop.snapTo(1f)
            ripple.snapTo(0f)
            pop.animateTo(0f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessHigh))
            ripple.animateTo(1f, tween(460))
        }
    }

    val bg by animateColorAsState(
        if (cfg.enabled) FieldTheme.Ink else FieldTheme.Surface,
        tween(140),
        label = "bg_${spec.id}"
    )
    val fg = if (cfg.enabled) Color.White else FieldTheme.Ink

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp)
            .graphicsLayer {
                val s = scale + pop.value * 0.035f
                scaleX = s
                scaleY = s
            }
            .clip(RoundedCornerShape(22.dp))
            .background(bg)
            .border(
                width = if (cfg.enabled) 1.6.dp else 1.dp,
                color = if (cfg.enabled) FieldTheme.SignalOrange else FieldTheme.Border,
                shape = RoundedCornerShape(22.dp)
            )
            .clickable(interactionSource = interaction, indication = null) { onInspect() }
    ) {
        // Expressive card ripple-shockwave when toggled ON
        if (ripple.value < 0.99f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val rad = 18.dp.toPx() + ripple.value * size.maxDimension * 0.72f
                drawCircle(
                    color = FieldTheme.SignalOrange.copy(alpha = (1f - ripple.value) * 0.55f),
                    radius = rad,
                    center = Offset(size.width * 0.8f, size.height * 0.16f),
                    style = Stroke(width = (3.2f - ripple.value * 2.4f).dp.toPx())
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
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
                        .background(if (cfg.enabled) FieldTheme.SignalOrange else FieldTheme.TextMuted.copy(alpha = 0.4f))
                )
                Text(
                    text = spec.shortCode,
                    color = if (cfg.enabled) FieldTheme.SignalOrange else FieldTheme.TextMuted,
                    fontFamily = NDotFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.5.sp
                )
            }
            TactileSwitch(
                checked = cfg.enabled,
                onCheckedChange = onToggle,
                invertedOnDark = cfg.enabled
            )
        }

        // Large visual animated illustration (zero reading clutter!)
        GestureMicroArt(
            id = spec.id,
            accent = fg,
            active = cfg.enabled,
            modifier = Modifier.size(68.dp).align(Alignment.CenterHorizontally)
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
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (cfg.triggerCount > 0) {
                Text("${cfg.triggerCount}×", color = FieldTheme.SignalOrange, fontFamily = NDotFont, fontSize = 9.5.sp)
            }
        }
        }
    }
}

@Composable
private fun CatPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) FieldTheme.Ink else FieldTheme.Surface)
            .border(1.dp, if (selected) FieldTheme.Ink else FieldTheme.Border, RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(horizontal = 11.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(icon, null, tint = if (selected) Color.White else FieldTheme.Ink, modifier = Modifier.size(14.dp))
        Text(label, color = if (selected) Color.White else FieldTheme.Ink, fontFamily = NDotFont, fontWeight = FontWeight.Bold, fontSize = 9.5.sp)
    }
}

@Composable
private fun FlowChip(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(FieldTheme.Surface)
            .border(1.dp, FieldTheme.Border, RoundedCornerShape(10.dp))
            .padding(horizontal = 9.dp, vertical = 5.dp)
    ) {
        Text(text, color = FieldTheme.Ink, fontFamily = NDotFont, fontWeight = FontWeight.Bold, fontSize = 9.5.sp)
    }
}
