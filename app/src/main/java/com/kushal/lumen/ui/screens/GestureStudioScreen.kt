package com.kushal.lumen.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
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
import com.kushal.lumen.ui.theme.LumenColors
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GestureStudioScreen(
    configs: Map<GestureId, GestureConfig>,
    telemetry: TelemetrySnapshot,
    onUpdateGesture: (GestureId, (GestureConfig) -> GestureConfig) -> Unit,
    onSimulateGesture: (GestureId) -> Unit,
    onRequestMicPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCategory by remember { mutableStateOf<GestureCategory?>(null) }
    var inspectedSpec by remember { mutableStateOf<GestureSpec?>(null) }

    val filtered = remember(selectedCategory) {
        if (selectedCategory == null) GestureCatalog.all
        else GestureCatalog.all.filter { it.category == selectedCategory }
    }
    val armedCount = configs.values.count { it.enabled }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LumenColors.Obsidian)
            .statusBarsPadding()
    ) {
        // Header
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = "GESTURE STUDIO // 02",
                        color = LumenColors.SafetyOrange,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        letterSpacing = 1.4.sp
                    )
                    Text(
                        text = "${GestureCatalog.all.size} Neural Triggers",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        letterSpacing = (-0.6).sp
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(LumenColors.Surface2)
                        .border(1.dp, LumenColors.BorderHairline, RoundedCornerShape(14.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "$armedCount ARMED",
                        color = LumenColors.SignalEmerald,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                }
            }
            Text(
                text = "Tap any card to inspect the math formula, calibrate sensitivity, or test fire.",
                color = LumenColors.TextSecondary,
                fontSize = 12.5.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        // Category Filter Ribbon
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterPill(
                label = "ALL ${GestureCatalog.all.size}",
                selected = selectedCategory == null,
                accent = LumenColors.SafetyOrange,
                onClick = { selectedCategory = null }
            )
            GestureCategory.entries.forEach { cat ->
                val count = GestureCatalog.all.count { it.category == cat }
                FilterPill(
                    label = "${cat.title.uppercase()} $count",
                    selected = selectedCategory == cat,
                    accent = Color(cat.accentHex),
                    onClick = { selectedCategory = cat }
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 108.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Mic permission prompt banner when not yet granted
            if (!telemetry.micPermissionGranted) {
                item(span = { GridItemSpan(2) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(LumenColors.SignalViolet.copy(alpha = 0.14f))
                            .border(1.dp, LumenColors.SignalViolet.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                            .clickable { onRequestMicPermission() }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(LumenColors.SignalViolet.copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Mic, null, tint = LumenColors.SignalViolet, modifier = Modifier.size(20.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ENABLE ACOUSTIC DSP (5 GESTURES)",
                                color = Color.White,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp
                            )
                            Text(
                                text = "Grants on-device mic access for Claps, Finger Snap, Whistle & FFT Visualizer. Zero audio saved.",
                                color = LumenColors.TextSecondary,
                                fontSize = 11.5.sp,
                                lineHeight = 15.sp
                            )
                        }
                    }
                }
            }

            items(filtered, key = { it.id.name }) { spec ->
                val cfg = configs[spec.id] ?: GestureConfig(spec.defaultEnabled, spec.defaultSensitivity, spec.defaultAction)
                val conf = telemetry.liveConfidence[spec.id] ?: 0f
                val accent = Color(spec.category.accentHex)
                val borderColor by animateColorAsState(
                    when {
                        conf > 0.6f -> accent
                        cfg.enabled -> accent.copy(alpha = 0.34f)
                        else -> LumenColors.BorderHairline
                    },
                    label = "gb_${spec.id}"
                )
                val confAnim by animateFloatAsState(
                    targetValue = conf,
                    animationSpec = spring(stiffness = Spring.StiffnessMedium),
                    label = "cf_${spec.id}"
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (cfg.enabled) LumenColors.Surface1 else Color(0xFF0B0C10))
                        .border(1.dp, borderColor, RoundedCornerShape(20.dp))
                        .clickable { inspectedSpec = spec }
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        GestureMicroArt(
                            id = spec.id,
                            accent = accent,
                            active = cfg.enabled,
                            confidence = confAnim,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(LumenColors.Surface2)
                        )
                        Switch(
                            checked = cfg.enabled,
                            onCheckedChange = { en -> onUpdateGesture(spec.id) { it.copy(enabled = en) } },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = accent,
                                uncheckedThumbColor = LumenColors.TextMuted,
                                uncheckedTrackColor = LumenColors.Surface2,
                                uncheckedBorderColor = Color.Transparent
                            ),
                            modifier = Modifier.height(26.dp)
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = spec.shortCode,
                            color = if (cfg.enabled) accent else LumenColors.TextMuted,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp
                        )
                        Text(
                            text = "• ${spec.difficultyTag}",
                            color = LumenColors.TextMuted,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 8.5.sp
                        )
                    }

                    Text(
                        text = spec.name,
                        color = if (cfg.enabled) Color.White else LumenColors.TextSecondary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    Text(
                        text = spec.tagline,
                        color = LumenColors.TextMuted,
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp).height(29.dp)
                    )

                    Spacer(Modifier.height(8.dp))

                    // Live confidence meter bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(LumenColors.Surface3)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(confAnim.coerceIn(0f, 1f))
                                .height(4.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(accent)
                        )
                    }

                    Spacer(Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = cfg.action.label.uppercase(),
                            color = LumenColors.TextSecondary,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 8.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${cfg.triggerCount}×",
                            color = if (cfg.triggerCount > 0) accent else LumenColors.TextMuted,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp
                        )
                    }
                }
            }
        }
    }

    // "Under the Hood" Learning & Calibration Sheet
    inspectedSpec?.let { spec ->
        val cfg = configs[spec.id] ?: GestureConfig(spec.defaultEnabled, spec.defaultSensitivity, spec.defaultAction)
        val accent = Color(spec.category.accentHex)
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

        ModalBottomSheet(
            onDismissRequest = { inspectedSpec = null },
            sheetState = sheetState,
            containerColor = Color(0xFF0E1016),
            dragHandle = null
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    GestureMicroArt(
                        id = spec.id,
                        accent = accent,
                        active = true,
                        confidence = telemetry.liveConfidence[spec.id] ?: 0.25f,
                        modifier = Modifier
                            .size(68.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(LumenColors.Surface2)
                            .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${spec.shortCode} // ${spec.sensorLabel}",
                            color = accent,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                        Text(
                            text = spec.name,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                        Text(
                            text = spec.tagline,
                            color = LumenColors.TextSecondary,
                            fontSize = 12.5.sp
                        )
                    }
                }

                // How it works card
                InfoBlock("HOW IT WORKS", spec.howItWorks, accent)

                // Exact Math Formula card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF07080B))
                        .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        text = "DETECTION PIPELINE",
                        color = accent,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = spec.mathFormula,
                        color = Color.White,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.5.sp,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }

                InfoBlock("FALSE-POSITIVE GUARD", spec.falsePositiveGuard, LumenColors.SignalEmerald)

                // Sensitivity Calibration Slider
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(LumenColors.Surface1)
                        .border(1.dp, LumenColors.BorderHairline, RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "SENSITIVITY",
                            color = LumenColors.TextMuted,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.5.sp
                        )
                        Text(
                            text = "${(cfg.sensitivity * 100).roundToInt()}%",
                            color = accent,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                    Slider(
                        value = cfg.sensitivity,
                        onValueChange = { v -> onUpdateGesture(spec.id) { it.copy(sensitivity = v) } },
                        valueRange = 0.1f..0.95f,
                        colors = SliderDefaults.colors(
                            thumbColor = accent,
                            activeTrackColor = accent,
                            inactiveTrackColor = LumenColors.Surface3
                        )
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("STRICT", color = LumenColors.TextMuted, fontFamily = FontFamily.Monospace, fontSize = 8.5.sp)
                        Text("HAIR-TRIGGER", color = LumenColors.TextMuted, fontFamily = FontFamily.Monospace, fontSize = 8.5.sp)
                    }
                }

                // Action mapping chips
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "MAPPED ACTION",
                        color = LumenColors.TextMuted,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.5.sp
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GestureAction.entries.forEach { act ->
                            val picked = cfg.action == act
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (picked) accent.copy(alpha = 0.22f) else LumenColors.Surface2)
                                    .border(1.dp, if (picked) accent else LumenColors.BorderHairline, RoundedCornerShape(12.dp))
                                    .clickable { onUpdateGesture(spec.id) { it.copy(action = act) } }
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = act.label,
                                    color = if (picked) Color.White else LumenColors.TextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = if (picked) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }

                // Simulate button
                Button(
                    onClick = { onSimulateGesture(spec.id) },
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF060608)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "TEST FIRE GESTURE",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        letterSpacing = 1.sp
                    )
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) accent.copy(alpha = 0.2f) else LumenColors.Surface1)
            .border(1.dp, if (selected) accent else LumenColors.BorderHairline, RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else LumenColors.TextSecondary,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 9.5.sp,
            letterSpacing = 0.6.sp
        )
    }
}

@Composable
private fun InfoBlock(title: String, body: String, accent: Color) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(LumenColors.Surface1)
            .border(1.dp, LumenColors.BorderHairline, RoundedCornerShape(14.dp))
            .padding(12.dp)
    ) {
        Text(
            text = title,
            color = accent,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            letterSpacing = 1.sp
        )
        Text(
            text = body,
            color = LumenColors.TextPrimary.copy(alpha = 0.9f),
            fontSize = 12.5.sp,
            lineHeight = 18.sp,
            modifier = Modifier.padding(top = 5.dp)
        )
    }
}
