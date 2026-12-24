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
import com.kushal.lumen.data.AppSkin
import com.kushal.lumen.data.SignalEvent
import com.kushal.lumen.data.TelemetrySnapshot
import com.kushal.lumen.ui.theme.LocalSkin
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
    val skin = LocalSkin.current
    val scopeAccent = when (skin.skin) {
        AppSkin.OBSIDIAN_DECK -> LumenColors.PastelLavender
        AppSkin.PORCELAIN_AURORA -> Color(0xFFE87A3E)
        AppSkin.EDITORIAL_FIELD -> Color(0xFF0A0A0A)
    }
    val channels = listOf(
        Triple("ACCEL", "${"%.2f".format(telemetry.linearMag)} m/s²", scopeAccent),
        Triple("GYRO", "${"%.1f".format(telemetry.gyroMag)} rad/s", if (skin.isLight) Color(0xFF0284C7) else LumenColors.PastelCyan),
        Triple("AUDIO", "${telemetry.audioDb.toInt()} dB", if (skin.isLight) Color(0xFF7C3AED) else LumenColors.PastelMint),
        Triple("FFT", "${telemetry.dominantFreqHz.toInt()} Hz", if (skin.isLight) Color(0xFF059669) else LumenColors.PastelPeach)
    )
    val activeIdx = settings.selectedLabChannel.coerceIn(0, 3)
    val activeColor = channels[activeIdx].third

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(skin.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.padding(top = 14.dp)) {
            Text(
                text = "X-RAY LAB // ${skin.skin.label.uppercase()}",
                color = skin.textMuted,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                letterSpacing = 1.4.sp
            )
            Text(
                text = channels[activeIdx].second,
                color = skin.textPrimary,
                fontWeight = FontWeight.Black,
                fontSize = 32.sp,
                letterSpacing = (-1).sp
            )
            Text(
                text = "Drag the dashed threshold line vertically inside the scope to calibrate triggers.",
                color = skin.textSecondary,
                fontSize = 12.sp
            )
        }

        // Segmented Pill Channel Selector (Ref 2 right phone homage!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(skin.surface2)
                .border(1.dp, skin.border, RoundedCornerShape(20.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            channels.forEachIndexed { i, (label, _, c) ->
                val sel = i == activeIdx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (sel) c else Color.Transparent)
                        .clickable {
                            if (i >= 2 && !telemetry.micPermissionGranted) onRequestMic()
                            onSelectChannel(i)
                        }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (sel) (if (skin.skin == AppSkin.OBSIDIAN_DECK) Color(0xFF140D1C) else Color.White) else skin.textMuted,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                }
            }
        }

        // Silky Oscilloscope / 32-Band FFT Canvas with Peak Highlight Node!
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(226.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(skin.surface1)
                .border(1.dp, skin.borderStrong, RoundedCornerShape(24.dp))
                .pointerInput(Unit) {
                    detectVerticalDragGestures { change, drag ->
                        change.consume()
                        onThresholdChange((settings.labThreshold - drag / size.height).coerceIn(0.1f, 0.95f))
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                val w = size.width
                val h = size.height
                val gridColor = if (skin.isLight) Color(0x12000000) else Color(0x14FFFFFF)
                for (i in 0..4) {
                    val y = h * i / 4f
                    drawLine(gridColor, Offset(0f, y), Offset(w, y), 1.dp.toPx())
                }

                if (activeIdx == 3) {
                    val bands = telemetry.fftBands
                    val step = w / bands.size
                    val barW = step * 0.66f
                    for (i in bands.indices) {
                        val bh = (bands[i].coerceIn(0.03f, 1f)) * h
                        val barColor = when {
                            i in 18..28 -> if (skin.isLight) Color(0xFF7C3AED) else LumenColors.PastelLavender
                            i in 11..17 -> if (skin.isLight) Color(0xFF059669) else LumenColors.PastelMint
                            else -> activeColor
                        }
                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset(i * step + (step - barW) / 2f, h - bh),
                            size = Size(barW, bh),
                            cornerRadius = CornerRadius(4.dp.toPx())
                        )
                    }
                } else {
                    val data = when (activeIdx) {
                        0 -> telemetry.accelHistory
                        1 -> telemetry.gyroHistory
                        else -> telemetry.audioHistory
                    }
                    val path = Path()
                    val fillPath = Path()
                    var peakIdx = 0
                    var peakVal = -1f
                    data.forEachIndexed { i, v ->
                        val cv = v.coerceIn(0f, 1f)
                        if (cv > peakVal) { peakVal = cv; peakIdx = i }
                        val x = w * i / (data.size - 1).coerceAtLeast(1)
                        val y = h - cv * h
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
                        brush = Brush.verticalGradient(listOf(activeColor.copy(alpha = 0.28f), Color.Transparent))
                    )
                    drawPath(path, activeColor, style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round))

                    // Peak highlight node (Ref 2 right phone!)
                    val px = w * peakIdx / (data.size - 1).coerceAtLeast(1)
                    val py = h - peakVal.coerceAtLeast(0f) * h
                    drawCircle(activeColor.copy(alpha = 0.35f), radius = 10.dp.toPx(), center = Offset(px, py))
                    drawCircle(skin.surface1, radius = 5.dp.toPx(), center = Offset(px, py))
                    drawCircle(activeColor, radius = 5.dp.toPx(), center = Offset(px, py), style = Stroke(2.dp.toPx()))
                }

                // Draggable Threshold Line
                val ty = h - settings.labThreshold.coerceIn(0.1f, 0.95f) * h
                drawLine(
                    color = skin.textSecondary.copy(alpha = 0.65f),
                    start = Offset(0f, ty),
                    end = Offset(w, ty),
                    strokeWidth = 1.3.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )
            }

            Text(
                text = if (activeIdx == 3) "512-PT FFT  •  WHISTLE / SNAP BANDS" else "THR ${(settings.labThreshold * 100).toInt()}%  •  ${telemetry.sensorHz} Hz",
                color = skin.textMuted,
                fontFamily = FontFamily.Monospace,
                fontSize = 8.5.sp,
                modifier = Modifier.align(Alignment.TopStart).padding(14.dp)
            )
        }

        // Metric Summary Grid
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LabStat("PROX", if (telemetry.proximityNear) "NEAR" else "${"%.1f".format(telemetry.proximityCm)}cm", if (telemetry.proximityNear) skin.danger else skin.success, Modifier.weight(1f))
            LabStat("LUX", "${"%.0f".format(telemetry.ambientLux)} lx", skin.textPrimary, Modifier.weight(1f))
            LabStat("CREST", "${"%.1f".format(telemetry.crestFactor)}×", skin.textPrimary, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LabStat("HIGH BAND", "${(telemetry.highBandRatio * 100).toInt()}%", skin.textPrimary, Modifier.weight(1f))
            LabStat("TONALITY", "${"%.1f".format(telemetry.tonePeakRatio)}", skin.textPrimary, Modifier.weight(1f))
            LabStat("Z-JERK", "${"%.0f".format(telemetry.jerkMag)}", skin.textPrimary, Modifier.weight(1f))
        }

        Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("DECISION LOG (${events.size})", color = skin.textMuted, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 10.sp)
            if (events.isNotEmpty()) {
                Text("CLEAR", color = skin.textPrimary, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 10.sp, modifier = Modifier.clickable { onClearEvents() })
            }
        }

        if (events.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(skin.surface1)
                    .border(1.dp, skin.border, RoundedCornerShape(18.dp))
                    .padding(16.dp)
            ) {
                Text("Arm any gesture and trigger it to inspect live detection confidence and Pocket Guard decisions here.", color = skin.textSecondary, fontSize = 12.sp)
            }
        } else {
            val fmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                events.take(16).forEach { ev ->
                    val badge = if (ev.accepted) skin.success else skin.danger
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(skin.surface1)
                            .border(1.dp, skin.border, RoundedCornerShape(16.dp))
                            .padding(11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(badge.copy(alpha = 0.16f)).padding(horizontal = 7.dp, vertical = 4.dp)) {
                            Text(ev.tag, color = badge, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 9.sp)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ev.title, color = skin.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                            Text(ev.detail, color = skin.textSecondary, fontFamily = FontFamily.Monospace, fontSize = 9.5.sp)
                        }
                        Text(fmt.format(Date(ev.timestampMs)), color = skin.textMuted, fontFamily = FontFamily.Monospace, fontSize = 9.sp)
                    }
                }
            }
        }

        Spacer(Modifier.height(106.dp))
    }
}

@Composable
private fun LabStat(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    val skin = LocalSkin.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(skin.surface1)
            .border(1.dp, skin.border, RoundedCornerShape(16.dp))
            .padding(10.dp)
    ) {
        Text(label, color = skin.textMuted, fontFamily = FontFamily.Monospace, fontSize = 8.5.sp)
        Text(value, color = color, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp))
    }
}
