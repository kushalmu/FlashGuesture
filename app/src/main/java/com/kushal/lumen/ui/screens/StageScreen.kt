package com.kushal.lumen.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kushal.lumen.data.AppSettings
import com.kushal.lumen.data.GestureCatalog
import com.kushal.lumen.data.TelemetrySnapshot
import com.kushal.lumen.data.TorchMode
import com.kushal.lumen.data.TorchState
import com.kushal.lumen.ui.components.VolumetricBeamCanvas
import com.kushal.lumen.ui.theme.LumenColors
import kotlin.math.roundToInt

@Composable
fun StageScreen(
    torch: TorchState,
    telemetry: TelemetrySnapshot,
    settings: AppSettings,
    armedCount: Int,
    totalCount: Int,
    onToggle: () -> Unit,
    onDragChange: (Float, Float) -> Unit,
    onModeSelect: (TorchMode) -> Unit,
    onWarmthChange: (Float) -> Unit,
    onStrobeHzChange: (Float) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spreadDeg = (18 + torch.beamSpread * 102).roundToInt()
    val kelvin = (5600 - torch.warmth * 2900).roundToInt()
    val recentGesture = telemetry.lastTriggeredId?.let { id ->
        if (System.currentTimeMillis() - telemetry.lastTriggeredAtMs < 2400L) GestureCatalog.byId[id] else null
    }

    Box(modifier = modifier.fillMaxSize().background(LumenColors.Obsidian)) {
        // Fullscreen interactive iOS 18 x Teenage Engineering Volumetric Beam Stage
        VolumetricBeamCanvas(
            torch = torch,
            tiltRoll = telemetry.tiltRoll,
            tiltPitch = telemetry.tiltPitch,
            lastGestureEpoch = telemetry.lastTriggeredAtMs,
            onToggle = onToggle,
            onDragChange = onDragChange
        )

        // Top Nothing OS Telemetry HUD
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (torch.isOn) LumenColors.SafetyOrange else Color(0xFF474E5E))
                        )
                        Text(
                            text = "FLASHGUESTURE // 01",
                            color = Color.White,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            letterSpacing = 1.2.sp
                        )
                    }
                    Text(
                        text = if (torch.isOn) {
                            "${torch.mode.label.uppercase()} • ${torch.activePulseLabel.ifEmpty { "ACTIVE" }}"
                        } else {
                            "STANDBY • TAP OR GESTURE"
                        },
                        color = if (torch.isOn) LumenColors.SafetyOrange else LumenColors.TextMuted,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        letterSpacing = 1.1.sp,
                        modifier = Modifier.padding(top = 3.dp)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    // Armed status badge
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0xCC11141B))
                            .border(
                                1.dp,
                                if (telemetry.pocketBlocked) LumenColors.AlertRed.copy(alpha = 0.6f) else LumenColors.BorderHairline,
                                RoundedCornerShape(20.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = if (telemetry.pocketBlocked) LumenColors.AlertRed else LumenColors.SignalEmerald,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = if (telemetry.pocketBlocked) "POCKET" else "$armedCount/$totalCount",
                            color = Color.White,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                    }

                    // Settings gear button
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(0xCC11141B))
                            .border(1.dp, LumenColors.BorderHairline, CircleShape)
                            .clickable { onOpenSettings() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Settings",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Crisp Telemetry Readout Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TelemetryChip(
                    label = "POWER",
                    value = "${(torch.brightness * 100).roundToInt()}%",
                    accent = if (torch.isOn) LumenColors.beamColor(torch.warmth) else LumenColors.TextSecondary,
                    modifier = Modifier.weight(1f)
                )
                TelemetryChip(
                    label = "BEAM",
                    value = "${spreadDeg}°",
                    accent = Color.White,
                    modifier = Modifier.weight(1f)
                )
                TelemetryChip(
                    label = "TEMP",
                    value = "${kelvin}K",
                    accent = LumenColors.beamColor(torch.warmth),
                    modifier = Modifier.weight(1f)
                )
                TelemetryChip(
                    label = "RATE",
                    value = "${telemetry.sensorHz}Hz",
                    accent = LumenColors.SignalCyan,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(10.dp))

            // Live Gesture Fire Toast
            AnimatedVisibility(
                visible = recentGesture != null,
                enter = fadeIn() + slideInVertically { -it / 2 },
                exit = fadeOut() + slideOutVertically { -it / 2 }
            ) {
                recentGesture?.let { spec ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xE6141720))
                            .border(1.dp, Color(spec.category.accentHex).copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color(spec.category.accentHex))
                        )
                        Text(
                            text = "${spec.shortCode} // ${spec.name.uppercase()}",
                            color = Color.White,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "FIRED",
                            color = Color(spec.category.accentHex),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Bottom Controls Overlay (above floating dock)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = 96.dp, start = 16.dp, end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Subtle gesture hint
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    text = if (torch.isOn) "↕ DRAG INTENSITY   •   ↔ SPREAD CONE   •   TAP OFF"
                    else "TAP EMITTER OR CHOP / CLAP / WAVE TO IGNITE",
                    color = LumenColors.TextMuted.copy(alpha = 0.85f),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    letterSpacing = 0.9.sp
                )
            }

            // Conditional contextual slider (Strobe Hz OR Beam Warmth)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xCC0F1117))
                    .border(1.dp, LumenColors.BorderHairline, RoundedCornerShape(18.dp))
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (torch.mode == TorchMode.STROBE) {
                    Text(
                        text = "FREQ",
                        color = LumenColors.SafetyOrange,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                    Slider(
                        value = torch.strobeHz,
                        onValueChange = onStrobeHzChange,
                        valueRange = 1f..20f,
                        colors = SliderDefaults.colors(
                            thumbColor = LumenColors.SafetyOrange,
                            activeTrackColor = LumenColors.SafetyOrange,
                            inactiveTrackColor = LumenColors.Surface3
                        ),
                        modifier = Modifier.weight(1f).height(26.dp)
                    )
                    Text(
                        text = "${"%.1f".format(torch.strobeHz)}Hz",
                        color = Color.White,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        modifier = Modifier.width(42.dp)
                    )
                } else {
                    Text(
                        text = "COOL",
                        color = LumenColors.XenonCool,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.5.sp
                    )
                    Slider(
                        value = torch.warmth,
                        onValueChange = onWarmthChange,
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = LumenColors.beamColor(torch.warmth),
                            activeTrackColor = LumenColors.beamColor(torch.warmth),
                            inactiveTrackColor = LumenColors.Surface3
                        ),
                        modifier = Modifier.weight(1f).height(26.dp)
                    )
                    Text(
                        text = "WARM",
                        color = LumenColors.TungstenWarm,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.5.sp
                    )
                }
            }

            // Hardware Patch-Bay Mode Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TorchMode.entries.forEach { mode ->
                    val selected = torch.mode == mode
                    val accent = if (mode == TorchMode.SOS || mode == TorchMode.POLICE) LumenColors.AlertRed else LumenColors.SafetyOrange
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) accent.copy(alpha = 0.2f) else Color(0xCC0F1117))
                            .border(
                                1.dp,
                                if (selected) accent else LumenColors.BorderHairline,
                                RoundedCornerShape(14.dp)
                            )
                            .clickable { onModeSelect(mode) }
                            .padding(horizontal = 14.dp, vertical = 9.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) accent else Color(0xFF454C5C))
                            )
                            Text(
                                text = mode.label.uppercase(),
                                color = if (selected) Color.White else LumenColors.TextSecondary,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 10.sp,
                                letterSpacing = 0.9.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryChip(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xB80E1016))
            .border(1.dp, LumenColors.BorderHairline, RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            color = LumenColors.TextMuted,
            fontFamily = FontFamily.Monospace,
            fontSize = 8.5.sp,
            letterSpacing = 0.8.sp
        )
        Text(
            text = value,
            color = accent,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp
        )
    }
}
