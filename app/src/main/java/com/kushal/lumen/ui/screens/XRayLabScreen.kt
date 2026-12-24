package com.kushal.lumen.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kushal.lumen.data.AppSettings
import com.kushal.lumen.data.SignalEvent
import com.kushal.lumen.data.TelemetrySnapshot
import com.kushal.lumen.ui.theme.LumenColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun XRayLabScreen(
    telemetry: TelemetrySnapshot,
    events: List<SignalEvent>,
    settings: AppSettings,
    onSelectChannel: (Int) -> Unit,
    onThresholdChange: (Float) -> Unit,
    onClearEvents: () -> Unit,
    onRequestMic: () -> Unit,
    modifier: Modifier = Modifier
) {
    val channels = listOf(
        Triple("ACCEL", LumenColors.SafetyOrange, "${"%.1f".format(telemetry.linearMag)} m/s²"),
        Triple("GYRO", LumenColors.SignalCyan, "${"%.1f".format(telemetry.gyroMag)} rad/s"),
        Triple("AUDIO", LumenColors.SignalViolet, "${telemetry.audioDb.toInt()} dB"),
        Triple("FFT", LumenColors.SignalEmerald, "${telemetry.dominantFreqHz.toInt()} Hz")
    )
    val activeIdx = settings.selectedLabChannel.coerceIn(0, 3)
    val activeColor = channels[activeIdx].second

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LumenColors.Obsidian)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        Column(modifier = Modifier.padding(top = 14.dp)) {
            Text(
                text = "X-RAY LAB // 03",
                color = LumenColors.SignalCyan,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                letterSpacing = 1.4.sp
            )
            Text(
                text = "Live Signal Scope",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                letterSpacing = (-0.6).sp
            )
            Text(
                text = "Drag the dashed threshold line vertically to see how detectors separate real gestures from noise.",
                color = LumenColors.TextSecondary,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 3.dp)
            )
        }

        // Channel Selector
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            channels.forEachIndexed { i, (label, color, readout) ->
                val sel = i == activeIdx
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (sel) color.copy(alpha = 0.16f) else LumenColors.Surface1)
                        .border(1.dp, if (sel) color else LumenColors.BorderHairline, RoundedCornerShape(14.dp))
                        .clickable {
                            if (i >= 2 && !telemetry.micPermissionGranted) onRequestMic()
                            onSelectChannel(i)
                        }
                        .padding(horizontal = 8.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = label,
                        color = if (sel) color else LumenColors.TextMuted,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp
                    )
                    Text(
                        text = readout,
                        color = Color.White,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.5.sp,
                        maxLines = 1
                    )
                }
            }
        }

        // Main Oscilloscope / FFT Analyzer Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF0A0C11))
                .border(1.dp, activeColor.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                .pointerInput(Unit) {
                    detectVerticalDragGestures { change, dragAmount ->
                        change.consume()
                        val next = (settings.labThreshold - dragAmount / size.height).coerceIn(0.1f, 0.95f)
                        onThresholdChange(next)
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                val w = size.width
                val h = size.height

                // Precision scope grid
                for (i in 0..4) {
                    val y = h * i / 4f
                    drawLine(Color.White.copy(alpha = 0.06f), Offset(0f, y), Offset(w, y), 1.dp.toPx())
                }
                for (i in 0..6) {
                    val x = w * i / 6f
                    drawLine(Color.White.copy(alpha = 0.05f), Offset(x, 0f), Offset(x, h), 1.dp.toPx())
                }

                if (activeIdx == 3) {
                    // 32-Band Animated FFT Spectrum
                    val bands = telemetry.fftBands
                    val step = w / bands.size
                    val barW = step * 0.68f
                    for (i in bands.indices) {
                        val bh = (bands[i].coerceIn(0.02f, 1f)) * h
                        val barColor = when {
                            i in 18..28 -> LumenColors.SignalViolet // Snap high-band zone
                            i in 11..17 -> LumenColors.SignalEmerald // Whistle zone
                            else -> activeColor
                        }
                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset(i * step + (step - barW) / 2f, h - bh),
                            size = Size(barW, bh),
                            cornerRadius = CornerRadius(3.dp.toPx())
                        )
                    }
                } else {
                    // Multi-frame rolling waveform
                    val data = when (activeIdx) {
                        0 -> telemetry.accelHistory
                        1 -> telemetry.gyroHistory
                        else -> telemetry.audioHistory
                    }
                    val path = Path()
                    val fillPath = Path()
                    data.forEachIndexed { i, v ->
                        val x = w * i / (data.size - 1).coerceAtLeast(1)
                        val y = h - (v.coerceIn(0f, 1f) * h)
                        if (i == 0) {
                            path.moveTo(x, y)
                            fillPath.moveTo(x, h)
                            fillPath.lineTo(x, y)
                        } else {
                            path.lineTo(x, y)
                            fillPath.lineTo(x, y)
                        }
                    }
                    fillPath.lineTo(w, h)
                    fillPath.close()
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(activeColor.copy(alpha = 0.34f), Color.Transparent)
                        )
                    )
                    drawPath(
                        path = path,
                        color = activeColor,
                        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // Draggable Threshold Line
                val threshY = h - settings.labThreshold.coerceIn(0.1f, 0.95f) * h
                drawLine(
                    color = Color.White.copy(alpha = 0.72f),
                    start = Offset(0f, threshY),
                    end = Offset(w, threshY),
                    strokeWidth = 1.4.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                )
                drawCircle(Color.White, radius = 4.dp.toPx(), center = Offset(w - 6.dp.toPx(), threshY))
            }

            // Corner HUD label
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(activeColor))
                Text(
                    text = if (activeIdx == 3) "512-PT FFT  •  GREEN=WHISTLE  •  VIOLET=SNAP"
                    else "${channels[activeIdx].first} SCOPE  •  THR=${(settings.labThreshold * 100).toInt()}%",
                    color = LumenColors.TextSecondary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 8.5.sp,
                    letterSpacing = 0.8.sp
                )
            }
        }

        // Sensor Fusion Telemetry Grid
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LabMetric("PROXIMITY", if (telemetry.proximityNear) "NEAR" else "${"%.1f".format(telemetry.proximityCm)} cm", if (telemetry.proximityNear) LumenColors.AlertRed else LumenColors.SignalEmerald, Modifier.weight(1f))
            LabMetric("AMBIENT LUX", "${"%.0f".format(telemetry.ambientLux)} lx", LumenColors.SignalAmber, Modifier.weight(1f))
            LabMetric("CREST FACTOR", "${"%.1f".format(telemetry.crestFactor)}×", LumenColors.SignalViolet, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LabMetric("HIGH BAND %", "${(telemetry.highBandRatio * 100).toInt()}%", LumenColors.SignalViolet, Modifier.weight(1f))
            LabMetric("TONAL RATIO", "${"%.1f".format(telemetry.tonePeakRatio)}", LumenColors.SignalEmerald, Modifier.weight(1f))
            LabMetric("Z-JERK", "${"%.0f".format(telemetry.jerkMag)}", LumenColors.SafetyOrange, Modifier.weight(1f))
        }

        // Event Diagnostic Timeline
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "SIGNAL DECISION LOG (${events.size})",
                color = LumenColors.TextMuted,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 1.sp
            )
            if (events.isNotEmpty()) {
                Text(
                    text = "CLEAR",
                    color = LumenColors.SafetyOrange,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    modifier = Modifier.clickable { onClearEvents() }
                )
            }
        }

        if (events.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(LumenColors.Surface1)
                    .border(1.dp, LumenColors.BorderHairline, RoundedCornerShape(16.dp))
                    .padding(18.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Shake, chop, clap, snap, or wave your phone to see live detection & Pocket Guard reasoning here.",
                    color = LumenColors.TextSecondary,
                    fontSize = 12.sp
                )
            }
        } else {
            val fmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                events.take(16).forEach { ev ->
                    val badgeColor = if (ev.accepted) LumenColors.SignalEmerald else LumenColors.AlertRed
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(LumenColors.Surface1)
                            .border(1.dp, badgeColor.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                            .padding(11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(badgeColor.copy(alpha = 0.16f))
                                .padding(horizontal = 7.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = ev.tag,
                                color = badgeColor,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ev.title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                            Text(ev.detail, color = LumenColors.TextSecondary, fontFamily = FontFamily.Monospace, fontSize = 9.5.sp)
                        }
                        Text(
                            text = fmt.format(Date(ev.timestampMs)),
                            color = LumenColors.TextMuted,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.sp
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(104.dp))
    }
}

@Composable
private fun LabMetric(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(LumenColors.Surface1)
            .border(1.dp, LumenColors.BorderHairline, RoundedCornerShape(14.dp))
            .padding(10.dp)
    ) {
        Text(
            text = label,
            color = LumenColors.TextMuted,
            fontFamily = FontFamily.Monospace,
            fontSize = 8.5.sp
        )
        Text(
            text = value,
            color = accent,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}
