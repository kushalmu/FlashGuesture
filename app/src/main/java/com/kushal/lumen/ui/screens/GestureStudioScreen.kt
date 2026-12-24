package com.kushal.lumen.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.kushal.lumen.data.AppSkin
import com.kushal.lumen.data.GestureAction
import com.kushal.lumen.data.GestureCatalog
import com.kushal.lumen.data.GestureCategory
import com.kushal.lumen.data.GestureConfig
import com.kushal.lumen.data.GestureId
import com.kushal.lumen.data.GestureSpec
import com.kushal.lumen.data.TelemetrySnapshot
import com.kushal.lumen.ui.components.GestureMicroArt
import com.kushal.lumen.ui.theme.LocalSkin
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
    onDisarmAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val skin = LocalSkin.current
    var inspectedSpec by remember { mutableStateOf<GestureSpec?>(null) }

    Box(modifier = modifier.fillMaxSize().background(skin.background)) {
        when (skin.skin) {
            AppSkin.EDITORIAL_FIELD -> EditorialGestureStudio(
                configs = configs,
                telemetry = telemetry,
                onUpdateGesture = onUpdateGesture,
                onInspect = { inspectedSpec = it },
                onRequestMic = onRequestMicPermission,
                onDisarmAll = onDisarmAll
            )

            AppSkin.OBSIDIAN_DECK -> ObsidianDeckGestureStudio(
                configs = configs,
                telemetry = telemetry,
                onUpdateGesture = onUpdateGesture,
                onInspect = { inspectedSpec = it },
                onRequestMic = onRequestMicPermission
            )

            AppSkin.PORCELAIN_AURORA -> PorcelainAuroraGestureStudio(
                configs = configs,
                telemetry = telemetry,
                onUpdateGesture = onUpdateGesture,
                onInspect = { inspectedSpec = it },
                onRequestMic = onRequestMicPermission,
                onDisarmAll = onDisarmAll
            )
        }
    }

    // Shared "Under the Hood" Learning & Calibration Sheet (styled with active skin!)
    inspectedSpec?.let { spec ->
        val cfg = configs[spec.id] ?: GestureConfig(spec.defaultEnabled, spec.defaultSensitivity, spec.defaultAction)
        val accent = if (skin.skin == AppSkin.OBSIDIAN_DECK) Color(spec.category.accentHex) else skin.ctaBg
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

        ModalBottomSheet(
            onDismissRequest = { inspectedSpec = null },
            sheetState = sheetState,
            containerColor = skin.surface1,
            dragHandle = null
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(13.dp)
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
                            .size(66.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(skin.surface2)
                            .border(1.dp, skin.border, RoundedCornerShape(18.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${spec.shortCode} // ${spec.sensorLabel}",
                            color = skin.textMuted,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                        Text(
                            text = spec.name,
                            color = skin.textPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                        Text(
                            text = spec.tagline,
                            color = skin.textSecondary,
                            fontSize = 12.5.sp
                        )
                    }
                    Switch(
                        checked = cfg.enabled,
                        onCheckedChange = { en -> onUpdateGesture(spec.id) { it.copy(enabled = en) } },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = skin.ctaText,
                            checkedTrackColor = skin.ctaBg,
                            uncheckedTrackColor = skin.surface3,
                            uncheckedBorderColor = Color.Transparent
                        )
                    )
                }

                SheetInfoBlock("HOW IT WORKS", spec.howItWorks)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (skin.isLight) Color(0xFF0E0F12) else Color(0xFF060609))
                        .padding(12.dp)
                ) {
                    Text(
                        text = "DETECTION PIPELINE",
                        color = LumenColors.PastelLavender,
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

                SheetInfoBlock("FALSE-POSITIVE GUARD", spec.falsePositiveGuard)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(skin.surface2)
                        .padding(12.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("SENSITIVITY", color = skin.textMuted, fontFamily = FontFamily.Monospace, fontSize = 9.5.sp)
                        Text("${(cfg.sensitivity * 100).roundToInt()}%", color = skin.textPrimary, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                    Slider(
                        value = cfg.sensitivity,
                        onValueChange = { v -> onUpdateGesture(spec.id) { it.copy(sensitivity = v) } },
                        valueRange = 0.1f..0.95f,
                        colors = SliderDefaults.colors(
                            thumbColor = skin.ctaBg,
                            activeTrackColor = skin.ctaBg,
                            inactiveTrackColor = skin.surface3
                        )
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("MAPPED ACTION", color = skin.textMuted, fontFamily = FontFamily.Monospace, fontSize = 9.5.sp)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GestureAction.entries.forEach { act ->
                            val picked = cfg.action == act
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (picked) skin.ctaBg else skin.surface2)
                                    .border(1.dp, if (picked) skin.ctaBg else skin.border, RoundedCornerShape(12.dp))
                                    .clickable { onUpdateGesture(spec.id) { it.copy(action = act) } }
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = act.label,
                                    color = if (picked) skin.ctaText else skin.textSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = if (picked) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = { onSimulateGesture(spec.id) },
                    colors = ButtonDefaults.buttonColors(containerColor = skin.ctaBg, contentColor = skin.ctaText),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("TEST FIRE GESTURE", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

// ============================================================================
// OPTION A — EDITORIAL HORIZONTAL CAROUSELS (Ref 1 Left Phone!)
// ============================================================================
@Composable
private fun EditorialGestureStudio(
    configs: Map<GestureId, GestureConfig>,
    telemetry: TelemetrySnapshot,
    onUpdateGesture: (GestureId, (GestureConfig) -> GestureConfig) -> Unit,
    onInspect: (GestureSpec) -> Unit,
    onRequestMic: () -> Unit,
    onDisarmAll: () -> Unit
) {
    val skin = LocalSkin.current
    val armed = configs.values.count { it.enabled }

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        LazyColumn(
            contentPadding = PaddingValues(top = 14.dp, bottom = 148.dp, start = 16.dp, end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Text("FLASHGUESTURE", color = skin.textMuted, fontFamily = FontFamily.Monospace, fontSize = 9.5.sp, letterSpacing = 1.4.sp)
                        Text("Signals", color = skin.textPrimary, fontWeight = FontWeight.Black, fontSize = 28.sp, letterSpacing = (-0.8).sp)
                    }
                    Text("$armed/${GestureCatalog.all.size} armed", color = skin.textSecondary, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                }
            }

            if (!telemetry.micPermissionGranted) {
                item { MicBanner(onRequestMic) }
            }

            items(GestureCategory.entries) { cat ->
                val list = GestureCatalog.all.filter { it.category == cat }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(skin.surface1)
                        .border(1.dp, skin.border, RoundedCornerShape(22.dp))
                        .padding(vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${cat.title} signal ›",
                            color = skin.textPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "${list.count { configs[it.id]?.enabled == true }}/${list.size}",
                            color = skin.textMuted,
                            fontFamily = FontFamily.Monospace,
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
                            val dark = idx % 2 == 1 && !cfg.enabled
                            val cardBg = when {
                                cfg.enabled -> Color(0xFF0A0A0A)
                                dark -> Color(0xFF1A1A1E)
                                else -> Color(0xFFF2F1EE)
                            }
                            val fg = if (cfg.enabled || dark) Color.White else Color(0xFF0A0A0A)
                            Column(
                                modifier = Modifier
                                    .width(108.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(cardBg)
                                    .clickable { onInspect(spec) }
                                    .padding(9.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                GestureMicroArt(
                                    id = spec.id,
                                    accent = fg,
                                    active = cfg.enabled,
                                    confidence = telemetry.liveConfidence[spec.id] ?: 0f,
                                    modifier = Modifier.size(54.dp)
                                )
                                Text(
                                    text = spec.name.substringBefore(" ") + "\n" + spec.name.substringAfter(" ", ""),
                                    color = fg,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 10.sp,
                                    lineHeight = 12.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                                )
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (cfg.enabled) "ON" else "OFF",
                                        color = fg.copy(alpha = 0.7f),
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Switch(
                                        checked = cfg.enabled,
                                        onCheckedChange = { en -> onUpdateGesture(spec.id) { it.copy(enabled = en) } },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color(0xFF0A0A0A),
                                            checkedTrackColor = Color.White,
                                            uncheckedThumbColor = Color.White,
                                            uncheckedTrackColor = fg.copy(alpha = 0.25f),
                                            uncheckedBorderColor = Color.Transparent
                                        ),
                                        modifier = Modifier.height(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom black action strip (Ref 1 signature!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .offset(y = (-84).dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            EditorialActionPill("All Off", onClick = onDisarmAll, modifier = Modifier.weight(1f))
            EditorialActionPill("Mic DSP", onClick = onRequestMic, modifier = Modifier.weight(1f))
            EditorialActionPill("Inspect", onClick = { onInspect(GestureCatalog.all.first()) }, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun EditorialActionPill(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF0A0A0A))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
    }
}

// ============================================================================
// OPTION B — INTERACTIVE 3D FANNED PASTEL CARD DECK (Ref 2 Center Phone!)
// ============================================================================
@Composable
private fun ObsidianDeckGestureStudio(
    configs: Map<GestureId, GestureConfig>,
    telemetry: TelemetrySnapshot,
    onUpdateGesture: (GestureId, (GestureConfig) -> GestureConfig) -> Unit,
    onInspect: (GestureSpec) -> Unit,
    onRequestMic: () -> Unit
) {
    val skin = LocalSkin.current
    val featuredDeck = remember {
        listOf(
            GestureId.MOTO_CHOP to Brush.linearGradient(listOf(Color(0xFFF7B5FF), Color(0xFFCA7DF5))),
            GestureId.WRIST_TWIST to Brush.linearGradient(listOf(Color(0xFFB3F2BF), Color(0xFF56C98C))),
            GestureId.DOUBLE_CLAP to Brush.linearGradient(listOf(Color(0xFF91ECFF), Color(0xFF47B8E0))),
            GestureId.PROXIMITY_WAVE to Brush.linearGradient(listOf(Color(0xFF7CA4FF), Color(0xFF4E6EF2))),
            GestureId.FINGER_SNAP to Brush.linearGradient(listOf(Color(0xFFFFD3AE), Color(0xFFFF9A62)))
        )
    }
    var focusedIdx by remember { mutableIntStateOf(0) }
    val armed = configs.values.count { it.enabled }

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(top = 14.dp, bottom = 108.dp, start = 16.dp, end = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Gestures", color = skin.textPrimary, fontWeight = FontWeight.Bold, fontSize = 26.sp, letterSpacing = (-0.6).sp)
                    Text("$armed / ${GestureCatalog.all.size} Armed • Tap a card to fan or toggle", color = skin.textSecondary, fontSize = 12.sp)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(skin.surface2)
                        .border(1.dp, skin.border, RoundedCornerShape(14.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text("$armed ARMED", color = if (armed > 0) LumenColors.PastelMint else skin.textMuted, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 9.5.sp)
                }
            }
        }

        // 3D Fanned Pastel Gradient Card Deck!
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(255.dp)
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                featuredDeck.forEachIndexed { idx, (gid, brush) ->
                    val spec = GestureCatalog.byId[gid] ?: return@forEachIndexed
                    val cfg = configs[gid] ?: GestureConfig(false, spec.defaultSensitivity, spec.defaultAction)
                    val rel = idx - focusedIdx
                    val isFront = idx == focusedIdx
                    val offsetX by animateDpAsState(
                        targetValue = (rel * 22).dp,
                        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow),
                        label = "dx_$idx"
                    )
                    val offsetY by animateDpAsState(
                        targetValue = (rel * 16).dp,
                        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow),
                        label = "dy_$idx"
                    )
                    val rot by animateFloatAsState(
                        targetValue = -16f + rel * 7.5f,
                        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow),
                        label = "rot_$idx"
                    )
                    val scale by animateFloatAsState(
                        targetValue = if (isFront) 1.04f else (0.94f - kotlin.math.abs(rel) * 0.04f).coerceAtLeast(0.78f),
                        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
                        label = "sc_$idx"
                    )

                    Box(
                        modifier = Modifier
                            .zIndex(if (isFront) 10f else (5f - kotlin.math.abs(rel)))
                            .offset(x = offsetX, y = offsetY)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                rotationZ = rot
                                shadowElevation = if (isFront) 28f else 8f
                            }
                            .width(236.dp)
                            .height(142.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(brush)
                            .border(
                                width = if (cfg.enabled) 2.dp else 0.dp,
                                color = if (cfg.enabled) Color.White else Color.Transparent,
                                shape = RoundedCornerShape(22.dp)
                            )
                            .clickable {
                                if (isFront) onInspect(spec) else focusedIdx = idx
                            }
                            .padding(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${spec.shortCode} • ${if (cfg.enabled) "ON" else "OFF"}",
                                    color = Color(0xFF14101A),
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                                Switch(
                                    checked = cfg.enabled,
                                    onCheckedChange = { en -> onUpdateGesture(gid) { it.copy(enabled = en) } },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = Color(0xFF14101A),
                                        uncheckedThumbColor = Color(0xFF14101A),
                                        uncheckedTrackColor = Color.Black.copy(alpha = 0.16f),
                                        uncheckedBorderColor = Color.Transparent
                                    ),
                                    modifier = Modifier.height(22.dp)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Column {
                                    Text(
                                        text = spec.name,
                                        color = Color(0xFF110D16),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 17.sp
                                    )
                                    Text(
                                        text = spec.sensorLabel,
                                        color = Color(0xFF110D16).copy(alpha = 0.65f),
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 9.5.sp
                                    )
                                }
                                GestureMicroArt(
                                    id = gid,
                                    accent = Color(0xFF110D16),
                                    active = cfg.enabled,
                                    confidence = telemetry.liveConfidence[gid] ?: 0f,
                                    modifier = Modifier.size(40.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (!telemetry.micPermissionGranted) {
            item { MicBanner(onRequestMic) }
        }

        item {
            Text(
                text = "ALL 18 GESTURES",
                color = skin.textMuted,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        items(GestureCatalog.all, key = { it.id.name }) { spec ->
            val cfg = configs[spec.id] ?: GestureConfig(false, spec.defaultSensitivity, spec.defaultAction)
            val accent = Color(spec.category.accentHex)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(skin.surface1)
                    .border(1.dp, if (cfg.enabled) accent.copy(alpha = 0.55f) else skin.border, RoundedCornerShape(18.dp))
                    .clickable { onInspect(spec) }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GestureMicroArt(
                    id = spec.id,
                    accent = accent,
                    active = cfg.enabled,
                    confidence = telemetry.liveConfidence[spec.id] ?: 0f,
                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(skin.surface2)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(spec.name, color = skin.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                    Text("${spec.category.title} • ${cfg.action.label}", color = skin.textSecondary, fontSize = 11.sp)
                }
                Switch(
                    checked = cfg.enabled,
                    onCheckedChange = { en -> onUpdateGesture(spec.id) { it.copy(enabled = en) } },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFF140D1C),
                        checkedTrackColor = LumenColors.PastelLavender,
                        uncheckedTrackColor = skin.surface3,
                        uncheckedBorderColor = Color.Transparent
                    )
                )
            }
        }
    }
}

// ============================================================================
// OPTION C — TACTILE PORCELAIN AURORA (2x2 Frosted Tiles + Clean Toggle List)
// ============================================================================
@Composable
private fun PorcelainAuroraGestureStudio(
    configs: Map<GestureId, GestureConfig>,
    telemetry: TelemetrySnapshot,
    onUpdateGesture: (GestureId, (GestureConfig) -> GestureConfig) -> Unit,
    onInspect: (GestureSpec) -> Unit,
    onRequestMic: () -> Unit,
    onDisarmAll: () -> Unit
) {
    val skin = LocalSkin.current
    var filterCat by remember { mutableStateOf<GestureCategory?>(null) }
    val shown = remember(filterCat) {
        if (filterCat == null) GestureCatalog.all else GestureCatalog.all.filter { it.category == filterCat }
    }
    val armed = configs.values.count { it.enabled }

    Box(modifier = Modifier.fillMaxSize()) {
        // Subtle ambient aurora glow behind frosted cards
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(LumenColors.AuroraSky.copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(size.width * 0.2f, size.height * 0.24f),
                    radius = size.width * 0.65f
                ),
                radius = size.width * 0.65f,
                center = Offset(size.width * 0.2f, size.height * 0.24f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(LumenColors.AuroraPeach.copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(size.width * 0.82f, size.height * 0.3f),
                    radius = size.width * 0.62f
                ),
                radius = size.width * 0.62f,
                center = Offset(size.width * 0.82f, size.height * 0.3f)
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().statusBarsPadding(),
            contentPadding = PaddingValues(top = 18.dp, bottom = 112.dp, start = 18.dp, end = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text("18 Gestures", color = LumenColors.Charcoal, fontWeight = FontWeight.Bold, fontSize = 27.sp, letterSpacing = (-0.6).sp)
                    Text(
                        text = if (armed == 0) "Every trigger starts off — arm your favorites" else "$armed triggers currently armed",
                        color = skin.textSecondary,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 3.dp)
                    )
                }
            }

            // 2x2 Frosted Category Grid (Ref 3 right phone!)
            item {
                val mainCats = listOf(
                    GestureCategory.MOTION,
                    GestureCategory.GYRO,
                    GestureCategory.ACOUSTIC,
                    GestureCategory.ENVIRONMENT
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(14.dp, RoundedCornerShape(24.dp), ambientColor = Color(0x18000000))
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xDDFDFCFA))
                        .border(1.dp, Color.White, RoundedCornerShape(24.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    mainCats.chunked(2).forEach { pair ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { cat ->
                                val count = GestureCatalog.all.count { it.category == cat }
                                val sel = filterCat == cat
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(if (sel) LumenColors.Charcoal else Color(0xF5F6F3EE))
                                        .clickable { filterCat = if (sel) null else cat }
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = "${cat.title.substringBefore(" ")} • $count",
                                        color = if (sel) Color.White else LumenColors.Charcoal,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.5.sp
                                    )
                                    Text(
                                        text = "${GestureCatalog.all.count { it.category == cat && configs[it.id]?.enabled == true }} armed",
                                        color = if (sel) Color.White.copy(alpha = 0.7f) else skin.textMuted,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (!telemetry.micPermissionGranted) {
                item { MicBanner(onRequestMic) }
            }

            // Frosted list container rows
            items(shown, key = { it.id.name }) { spec ->
                val cfg = configs[spec.id] ?: GestureConfig(false, spec.defaultSensitivity, spec.defaultAction)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(6.dp, RoundedCornerShape(18.dp), ambientColor = Color(0x14000000))
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xE8FDFCFA))
                        .border(1.dp, Color.White, RoundedCornerShape(18.dp))
                        .clickable { onInspect(spec) }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GestureMicroArt(
                        id = spec.id,
                        accent = LumenColors.Charcoal,
                        active = cfg.enabled,
                        confidence = telemetry.liveConfidence[spec.id] ?: 0f,
                        modifier = Modifier.size(36.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(spec.name, color = LumenColors.Charcoal, fontWeight = FontWeight.Medium, fontSize = 13.5.sp)
                        Text(spec.tagline, color = skin.textMuted, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Switch(
                        checked = cfg.enabled,
                        onCheckedChange = { en -> onUpdateGesture(spec.id) { it.copy(enabled = en) } },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = LumenColors.Charcoal,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = Color(0xFFD9D5CC),
                            uncheckedBorderColor = Color.Transparent
                        )
                    )
                }
            }

            if (armed > 0) {
                item {
                    Button(
                        onClick = onDisarmAll,
                        colors = ButtonDefaults.buttonColors(containerColor = LumenColors.Charcoal, contentColor = Color.White),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Disarm All ($armed)", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun MicBanner(onRequestMic: () -> Unit) {
    val skin = LocalSkin.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(skin.surface2)
            .border(1.dp, skin.borderStrong, RoundedCornerShape(18.dp))
            .clickable { onRequestMic() }
            .padding(13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier.size(36.dp).clip(CircleShape).background(skin.ctaBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Mic, null, tint = skin.ctaText, modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text("Enable Mic DSP (5 Audio Gestures)", color = skin.textPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Text("On-device only for Clap, Snap, Whistle & FFT Scope.", color = skin.textSecondary, fontSize = 11.sp)
        }
    }
}

@Composable
private fun SheetInfoBlock(title: String, body: String) {
    val skin = LocalSkin.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(skin.surface2)
            .padding(12.dp)
    ) {
        Text(title, color = skin.textMuted, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 9.sp, letterSpacing = 1.sp)
        Text(body, color = skin.textPrimary, fontSize = 12.5.sp, lineHeight = 18.sp, modifier = Modifier.padding(top = 4.dp))
    }
}
