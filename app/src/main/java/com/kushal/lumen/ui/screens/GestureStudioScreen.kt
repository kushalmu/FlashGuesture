package com.kushal.lumen.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.graphicsLayer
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
import com.kushal.lumen.ui.components.TactileSwitch
import com.kushal.lumen.ui.theme.FieldTheme
import com.kushal.lumen.ui.theme.NDotFont
import kotlin.math.roundToInt

/**
 * FIELD Gesture Studio — All 25 real hardware & DSP triggers organized in crisp
 * Swiss editorial horizontal carousels with custom spring TactileSwitch controls
 * and tap-to-open "Under the Hood" math calibration sheets.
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
    var inspectedSpec by remember { mutableStateOf<GestureSpec?>(null) }
    val armed = configs.values.count { it.enabled }

    Box(modifier = modifier.fillMaxSize().background(FieldTheme.Background).statusBarsPadding()) {
        LazyColumn(
            contentPadding = PaddingValues(top = 14.dp, bottom = 152.dp, start = 16.dp, end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Text("FLASHGUESTURE", color = FieldTheme.TextMuted, fontFamily = NDotFont, fontSize = 10.sp)
                        Text(
                            text = "${GestureCatalog.all.size} SIGNALS",
                            color = FieldTheme.Ink,
                            fontFamily = NDotFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 28.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(FieldTheme.Surface)
                            .border(1.dp, FieldTheme.Border, RoundedCornerShape(14.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "$armed/${GestureCatalog.all.size} ARMED",
                            color = if (armed > 0) FieldTheme.SignalGreen else FieldTheme.TextMuted,
                            fontFamily = NDotFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                    }
                }
                Text(
                    text = "All gestures start OFF. Toggle any trigger or tap its card to inspect the physics formula.",
                    color = FieldTheme.TextSecondary,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 3.dp)
                )
            }

            if (!telemetry.micPermissionGranted) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(FieldTheme.Ink)
                            .clickable { onRequestMicPermission() }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(Modifier.size(36.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Mic, null, tint = FieldTheme.Ink, modifier = Modifier.size(18.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("ENABLE MIC DSP (6 AUDIO GESTURES)", color = Color.White, fontFamily = NDotFont, fontWeight = FontWeight.Bold, fontSize = 10.5.sp)
                            Text("On-device only for Claps, Snap, Whistle & Clap+Wave Lock.", color = Color.White.copy(alpha = 0.72f), fontSize = 11.sp)
                        }
                    }
                }
            }

            items(GestureCategory.entries, key = { it.name }) { cat ->
                val list = remember(cat) { GestureCatalog.all.filter { it.category == cat } }
                val catArmed = list.count { configs[it.id]?.enabled == true }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(FieldTheme.Surface)
                        .border(1.dp, FieldTheme.Border, RoundedCornerShape(22.dp))
                        .padding(vertical = 13.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${cat.title} signal ›",
                            color = FieldTheme.Ink,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "$catArmed/${list.size}",
                            color = if (catArmed > 0) FieldTheme.SignalOrange else FieldTheme.TextMuted,
                            fontFamily = NDotFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        list.forEachIndexed { idx, spec ->
                            val cfg = configs[spec.id] ?: GestureConfig(false, spec.defaultSensitivity, spec.defaultAction)
                            val dark = cfg.enabled || idx % 2 == 1
                            val bg by animateColorAsState(
                                when {
                                    cfg.enabled -> FieldTheme.Ink
                                    idx % 2 == 1 -> Color(0xFF1C1C20)
                                    else -> FieldTheme.SurfaceMuted
                                },
                                tween(220),
                                label = "gc_${spec.id}"
                            )
                            val fg = if (dark) Color.White else FieldTheme.Ink
                            val cardScale by animateFloatAsState(
                                if (cfg.enabled) 1.02f else 1f,
                                spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
                                label = "gcs_${spec.id}"
                            )

                            Column(
                                modifier = Modifier
                                    .width(126.dp)
                                    .graphicsLayer {
                                        scaleX = cardScale
                                        scaleY = cardScale
                                    }
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(bg)
                                    .border(
                                        width = if (cfg.enabled) 1.5.dp else 0.dp,
                                        color = if (cfg.enabled) FieldTheme.SignalOrange else Color.Transparent,
                                        shape = RoundedCornerShape(18.dp)
                                    )
                                    .clickable { inspectedSpec = spec }
                                    .padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = spec.shortCode,
                                        color = if (cfg.enabled) FieldTheme.SignalOrange else fg.copy(alpha = 0.55f),
                                        fontFamily = NDotFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp
                                    )
                                    Text(
                                        text = "${cfg.triggerCount}×",
                                        color = fg.copy(alpha = 0.55f),
                                        fontFamily = NDotFont,
                                        fontSize = 9.sp
                                    )
                                }

                                GestureMicroArt(
                                    id = spec.id,
                                    accent = fg,
                                    active = cfg.enabled,
                                    modifier = Modifier.size(54.dp).padding(vertical = 4.dp)
                                )

                                Text(
                                    text = spec.name,
                                    color = fg,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp,
                                    lineHeight = 13.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.fillMaxWidth().height(28.dp)
                                )
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (cfg.enabled) "ON" else "OFF",
                                        color = if (cfg.enabled) FieldTheme.SignalOrange else fg.copy(alpha = 0.55f),
                                        fontFamily = NDotFont,
                                        fontSize = 9.sp
                                    )
                                    TactileSwitch(
                                        checked = cfg.enabled,
                                        onCheckedChange = { en -> onUpdateGesture(spec.id) { it.copy(enabled = en) } },
                                        invertedOnDark = dark
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Fixed clean bottom action pill strip (positioned cleanly ABOVE the 3-tab dock!)
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 86.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StudioPill("ALL OFF", onClick = onDisarmAll, modifier = Modifier.weight(1f))
            StudioPill("MIC DSP", onClick = onRequestMicPermission, modifier = Modifier.weight(1f))
            StudioPill("TEST", onClick = { onSimulateGesture(GestureId.MOTO_CHOP) }, modifier = Modifier.weight(1f))
        }
    }

    // "Under the Hood" Learning & Calibration Sheet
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
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (cfg.enabled) FieldTheme.Ink else FieldTheme.SurfaceMuted),
                        contentAlignment = Alignment.Center
                    ) {
                        GestureMicroArt(
                            id = spec.id,
                            accent = if (cfg.enabled) Color.White else FieldTheme.Ink,
                            active = true,
                            modifier = Modifier.size(46.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${spec.shortCode} // ${spec.sensorLabel}", color = FieldTheme.SignalOrange, fontFamily = NDotFont, fontSize = 10.sp)
                        Text(spec.name, color = FieldTheme.Ink, fontWeight = FontWeight.Bold, fontSize = 19.sp)
                        Text(spec.tagline, color = FieldTheme.TextSecondary, fontSize = 12.sp)
                    }
                    TactileSwitch(
                        checked = cfg.enabled,
                        onCheckedChange = { en -> onUpdateGesture(spec.id) { it.copy(enabled = en) } }
                    )
                }

                SheetBlock("HOW IT WORKS", spec.howItWorks)

                Column(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(FieldTheme.Ink).padding(12.dp)
                ) {
                    Text("DETECTION MATH", color = FieldTheme.SignalOrange, fontFamily = NDotFont, fontSize = 9.sp)
                    Text(spec.mathFormula, color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 11.5.sp, modifier = Modifier.padding(top = 5.dp))
                }

                SheetBlock("FALSE-POSITIVE GUARD", spec.falsePositiveGuard)

                Column(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(FieldTheme.Background).padding(12.dp)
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

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("MAPPED ACTION", color = FieldTheme.TextMuted, fontFamily = NDotFont, fontSize = 9.5.sp)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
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
                }

                Button(
                    onClick = { onSimulateGesture(spec.id) },
                    colors = ButtonDefaults.buttonColors(containerColor = FieldTheme.Ink, contentColor = Color.White),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("TEST FIRE GESTURE", fontFamily = NDotFont, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun StudioPill(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(FieldTheme.Ink)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Color.White, fontFamily = NDotFont, fontWeight = FontWeight.Bold, fontSize = 10.sp)
    }
}

@Composable
private fun SheetBlock(title: String, body: String) {
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(FieldTheme.Background).padding(12.dp)
    ) {
        Text(title, color = FieldTheme.TextMuted, fontFamily = NDotFont, fontSize = 9.sp)
        Text(body, color = FieldTheme.Ink, fontSize = 12.5.sp, lineHeight = 18.sp, modifier = Modifier.padding(top = 4.dp))
    }
}
