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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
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
import com.kushal.lumen.data.CustomGesture
import com.kushal.lumen.data.GestureAction
import com.kushal.lumen.data.GestureCatalog
import com.kushal.lumen.data.GestureCategory
import com.kushal.lumen.data.GestureConfig
import com.kushal.lumen.data.GestureId
import com.kushal.lumen.data.GestureSpec
import com.kushal.lumen.data.TelemetrySnapshot
import com.kushal.lumen.ui.components.CustomPathArt
import com.kushal.lumen.ui.components.GestureMicroArt
import com.kushal.lumen.ui.components.TactileSwitch
import com.kushal.lumen.ui.theme.FieldTheme
import com.kushal.lumen.ui.theme.NDotFont
import kotlin.math.roundToInt

private enum class StudioFilter { ALL, CUSTOM, MOTION, GYRO, AUDIO, SENSORS, KEYS }

/**
 * Visual-First 25 + Unlimited Custom Gestures Bento Studio.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GestureStudioScreen(
    configs: Map<GestureId, GestureConfig>,
    customGestures: List<CustomGesture>,
    telemetry: TelemetrySnapshot,
    onUpdateGesture: (GestureId, (GestureConfig) -> GestureConfig) -> Unit,
    onSimulateGesture: (GestureId) -> Unit,
    onSaveCustomGesture: (CustomGesture) -> Unit,
    onUpdateCustomGesture: (String, (CustomGesture) -> CustomGesture) -> Unit,
    onDeleteCustomGesture: (String) -> Unit,
    onSimulateCustomGesture: (String) -> Unit,
    onRequestMicPermission: () -> Unit,
    onDisarmAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    var filter by remember { mutableStateOf(StudioFilter.ALL) }
    var inspectedSpec by remember { mutableStateOf<GestureSpec?>(null) }
    var inspectedCustom by remember { mutableStateOf<CustomGesture?>(null) }
    var showRecorder by remember { mutableStateOf(false) }

    val totalCount = GestureCatalog.all.size + customGestures.size
    val armed = remember(configs, customGestures) {
        configs.values.count { it.enabled } + customGestures.count { it.enabled }
    }

    val filteredBuiltIn = remember(filter) {
        when (filter) {
            StudioFilter.ALL -> GestureCatalog.all
            StudioFilter.CUSTOM -> emptyList()
            StudioFilter.MOTION -> GestureCatalog.all.filter { it.category == GestureCategory.MOTION }
            StudioFilter.GYRO -> GestureCatalog.all.filter { it.category == GestureCategory.GYRO }
            StudioFilter.AUDIO -> GestureCatalog.all.filter { it.category == GestureCategory.ACOUSTIC }
            StudioFilter.SENSORS -> GestureCatalog.all.filter { it.category == GestureCategory.ENVIRONMENT }
            StudioFilter.KEYS -> GestureCatalog.all.filter { it.category == GestureCategory.HARDWARE }
        }
    }
    val showCustomCards = filter == StudioFilter.ALL || filter == StudioFilter.CUSTOM

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(FieldTheme.Background)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$totalCount SIGNALS",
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
                        text = "$armed/$totalCount",
                        color = if (armed > 0) FieldTheme.SignalOrange else FieldTheme.TextMuted,
                        fontFamily = NDotFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.5.sp
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            CatPill("ALL", Icons.Rounded.Bolt, filter == StudioFilter.ALL) { filter = StudioFilter.ALL }
            CatPill("CUSTOM (${customGestures.size})", Icons.Rounded.FiberManualRecord, filter == StudioFilter.CUSTOM) {
                filter = if (filter == StudioFilter.CUSTOM) StudioFilter.ALL else StudioFilter.CUSTOM
            }
            CatPill("MOTION", Icons.Rounded.Vibration, filter == StudioFilter.MOTION) {
                filter = if (filter == StudioFilter.MOTION) StudioFilter.ALL else StudioFilter.MOTION
            }
            CatPill("GYRO", Icons.AutoMirrored.Rounded.RotateRight, filter == StudioFilter.GYRO) {
                filter = if (filter == StudioFilter.GYRO) StudioFilter.ALL else StudioFilter.GYRO
            }
            CatPill("AUDIO", Icons.Rounded.GraphicEq, filter == StudioFilter.AUDIO) {
                filter = if (filter == StudioFilter.AUDIO) StudioFilter.ALL else StudioFilter.AUDIO
            }
            CatPill("SENSORS", Icons.Rounded.Sensors, filter == StudioFilter.SENSORS) {
                filter = if (filter == StudioFilter.SENSORS) StudioFilter.ALL else StudioFilter.SENSORS
            }
            CatPill("KEYS", Icons.Rounded.Keyboard, filter == StudioFilter.KEYS) {
                filter = if (filter == StudioFilter.KEYS) StudioFilter.ALL else StudioFilter.KEYS
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Hero "+ RECORD CUSTOM" Bento Tile
            if (showCustomCards) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(FieldTheme.Ink)
                            .border(1.5.dp, FieldTheme.SignalOrange, RoundedCornerShape(22.dp))
                            .clickable { showRecorder = true }
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("3-TAKE", color = FieldTheme.SignalOrange, fontFamily = NDotFont, fontWeight = FontWeight.Bold, fontSize = 9.5.sp)
                            Box(Modifier.size(8.dp).clip(CircleShape).background(FieldTheme.SignalOrange))
                        }
                        Box(
                            modifier = Modifier.size(56.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Add, "Record Custom Gesture", tint = Color.White, modifier = Modifier.size(30.dp))
                        }
                        Text("RECORD NEW", color = Color.White, fontFamily = NDotFont, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                    }
                }
            }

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

            if (showCustomCards) {
                items(customGestures, key = { "c_${it.id}" }) { cg ->
                    BentoCustomCard(
                        cg = cg,
                        onToggle = { en -> onUpdateCustomGesture(cg.id) { it.copy(enabled = en) } },
                        onInspect = { inspectedCustom = cg }
                    )
                }
            }

            items(filteredBuiltIn, key = { it.id.name }) { spec ->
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

    if (showRecorder) {
        CustomRecorderSheet(
            existingCount = customGestures.size,
            onSave = { created ->
                onSaveCustomGesture(created)
                showRecorder = false
            },
            onDismiss = { showRecorder = false }
        )
    }

    // Built-in Visual Calibration Sheet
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
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(spec.shortCode, color = FieldTheme.SignalOrange, fontFamily = NDotFont, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    TactileSwitch(checked = cfg.enabled, onCheckedChange = { en -> onUpdateGesture(spec.id) { it.copy(enabled = en) } })
                }

                Box(
                    modifier = Modifier.size(104.dp).clip(RoundedCornerShape(28.dp)).background(if (cfg.enabled) FieldTheme.Ink else FieldTheme.SurfaceMuted),
                    contentAlignment = Alignment.Center
                ) {
                    GestureMicroArt(id = spec.id, accent = if (cfg.enabled) Color.White else FieldTheme.Ink, active = true, modifier = Modifier.size(72.dp))
                }

                Text(spec.name, color = FieldTheme.Ink, fontWeight = FontWeight.Bold, fontSize = 20.sp)

                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(FieldTheme.Background).padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FlowChip(spec.category.title.uppercase())
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = FieldTheme.TextMuted, modifier = Modifier.size(14.dp))
                    FlowChip(spec.shortCode)
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = FieldTheme.TextMuted, modifier = Modifier.size(14.dp))
                    FlowChip(cfg.action.label.uppercase())
                }

                Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(FieldTheme.Background).padding(12.dp)) {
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

                FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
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

    // Custom Gesture Calibration & Delete Sheet
    inspectedCustom?.let { initialCg ->
        val liveCg = customGestures.firstOrNull { it.id == initialCg.id } ?: initialCg
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { inspectedCustom = null },
            sheetState = sheetState,
            containerColor = FieldTheme.Surface,
            dragHandle = null
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("CUSTOM", color = FieldTheme.SignalOrange, fontFamily = NDotFont, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    TactileSwitch(checked = liveCg.enabled, onCheckedChange = { en -> onUpdateCustomGesture(liveCg.id) { it.copy(enabled = en) } })
                }

                Box(
                    modifier = Modifier.size(104.dp).clip(RoundedCornerShape(28.dp)).background(if (liveCg.enabled) FieldTheme.Ink else FieldTheme.SurfaceMuted),
                    contentAlignment = Alignment.Center
                ) {
                    CustomPathArt(pathPreview = liveCg.pathPreview, accent = if (liveCg.enabled) Color.White else FieldTheme.Ink, active = true, modifier = Modifier.size(72.dp))
                }

                Text(liveCg.name, color = FieldTheme.Ink, fontWeight = FontWeight.Bold, fontSize = 20.sp)

                Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(FieldTheme.Background).padding(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("SENSITIVITY", color = FieldTheme.TextMuted, fontFamily = NDotFont, fontSize = 9.5.sp)
                        Text("${(liveCg.sensitivity * 100).roundToInt()}%", color = FieldTheme.Ink, fontFamily = NDotFont, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                    Slider(
                        value = liveCg.sensitivity,
                        onValueChange = { v -> onUpdateCustomGesture(liveCg.id) { it.copy(sensitivity = v) } },
                        valueRange = 0.1f..0.95f,
                        colors = SliderDefaults.colors(thumbColor = FieldTheme.Ink, activeTrackColor = FieldTheme.Ink, inactiveTrackColor = FieldTheme.SurfaceSubtle)
                    )
                }

                FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    GestureAction.entries.forEach { act ->
                        val picked = liveCg.action == act
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (picked) FieldTheme.Ink else FieldTheme.Background)
                                .border(1.dp, if (picked) FieldTheme.Ink else FieldTheme.Border, RoundedCornerShape(12.dp))
                                .clickable { onUpdateCustomGesture(liveCg.id) { it.copy(action = act) } }
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Text(act.label, color = if (picked) Color.White else FieldTheme.TextSecondary, fontSize = 11.sp, fontWeight = if (picked) FontWeight.SemiBold else FontWeight.Normal)
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(FieldTheme.Background)
                            .border(1.dp, FieldTheme.AlertRed.copy(alpha = 0.4f), CircleShape)
                            .clickable {
                                onDeleteCustomGesture(liveCg.id)
                                inspectedCustom = null
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, "Delete", tint = FieldTheme.AlertRed, modifier = Modifier.size(20.dp))
                    }
                    Button(
                        onClick = { onSimulateCustomGesture(liveCg.id) },
                        colors = ButtonDefaults.buttonColors(containerColor = FieldTheme.Ink, contentColor = Color.White),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.weight(1f).height(50.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("TEST FIRE", fontFamily = NDotFont, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
        }
    }
}

@Composable
private fun BentoCustomCard(
    cg: CustomGesture,
    onToggle: (Boolean) -> Unit,
    onInspect: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.94f else if (cg.enabled) 1.015f else 1f,
        spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessHigh),
        label = "bcc_${cg.id}"
    )
    val ripple = remember { Animatable(1f) }
    LaunchedEffect(cg.enabled) {
        if (cg.enabled) {
            ripple.snapTo(0f)
            ripple.animateTo(1f, tween(460))
        }
    }
    val bg by animateColorAsState(if (cg.enabled) FieldTheme.Ink else FieldTheme.Surface, tween(140), label = "cbg_${cg.id}")
    val fg = if (cg.enabled) Color.White else FieldTheme.Ink

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(22.dp))
            .background(bg)
            .border(if (cg.enabled) 1.6.dp else 1.dp, if (cg.enabled) FieldTheme.SignalOrange else FieldTheme.Border, RoundedCornerShape(22.dp))
            .clickable(interactionSource = interaction, indication = null) { onInspect() }
    ) {
        if (ripple.value < 0.99f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = FieldTheme.SignalOrange.copy(alpha = (1f - ripple.value) * 0.55f),
                    radius = 18.dp.toPx() + ripple.value * size.maxDimension * 0.72f,
                    center = Offset(size.width * 0.8f, size.height * 0.16f),
                    style = Stroke(width = (3.2f - ripple.value * 2.4f).dp.toPx())
                )
            }
        }
        Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("USR", color = if (cg.enabled) FieldTheme.SignalOrange else FieldTheme.TextMuted, fontFamily = NDotFont, fontWeight = FontWeight.Bold, fontSize = 9.5.sp)
                TactileSwitch(checked = cg.enabled, onCheckedChange = onToggle, invertedOnDark = cg.enabled)
            }
            CustomPathArt(pathPreview = cg.pathPreview, accent = fg, active = cg.enabled, modifier = Modifier.size(66.dp).align(Alignment.CenterHorizontally))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(cg.name, color = fg, fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                if (cg.triggerCount > 0) Text("${cg.triggerCount}×", color = FieldTheme.SignalOrange, fontFamily = NDotFont, fontSize = 9.5.sp)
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

    val bg by animateColorAsState(if (cfg.enabled) FieldTheme.Ink else FieldTheme.Surface, tween(140), label = "bg_${spec.id}")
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
            .border(if (cfg.enabled) 1.6.dp else 1.dp, if (cfg.enabled) FieldTheme.SignalOrange else FieldTheme.Border, RoundedCornerShape(22.dp))
            .clickable(interactionSource = interaction, indication = null) { onInspect() }
    ) {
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

        Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(if (cfg.enabled) FieldTheme.SignalOrange else FieldTheme.TextMuted.copy(alpha = 0.4f)))
                    Text(spec.shortCode, color = if (cfg.enabled) FieldTheme.SignalOrange else FieldTheme.TextMuted, fontFamily = NDotFont, fontWeight = FontWeight.Bold, fontSize = 9.5.sp)
                }
                TactileSwitch(checked = cfg.enabled, onCheckedChange = onToggle, invertedOnDark = cfg.enabled)
            }

            GestureMicroArt(id = spec.id, accent = fg, active = cfg.enabled, modifier = Modifier.size(68.dp).align(Alignment.CenterHorizontally))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(spec.name, color = fg, fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                if (cfg.triggerCount > 0) Text("${cfg.triggerCount}×", color = FieldTheme.SignalOrange, fontFamily = NDotFont, fontSize = 9.5.sp)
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
