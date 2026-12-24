package com.kushal.lumen.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kushal.lumen.data.GestureCatalog
import com.kushal.lumen.data.TorchState
import com.kushal.lumen.ui.theme.LumenColors
import kotlin.math.roundToInt

@Composable
fun SoftboxScreen(
    torch: TorchState,
    onSelectPreset: (Int) -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onToggleFullscreen: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val preset = GestureCatalog.softboxPresets.getOrElse(torch.softboxPresetIndex) {
        GestureCatalog.softboxPresets.first()
    }
    val glowColor by animateColorAsState(Color(preset.colorHex), label = "softboxColor")

    if (torch.softboxActive) {
        // Pure edge-to-edge studio fill screen — tap anywhere to exit
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(glowColor.copy(alpha = torch.softboxBrightness.coerceIn(0.15f, 1f)))
                .clickable { onToggleFullscreen(false) },
            contentAlignment = Alignment.BottomCenter
        ) {
            Text(
                text = "${preset.name.uppercase()} • TAP TO EXIT",
                color = if (preset.colorHex == 0xFFE62020L) Color.White.copy(alpha = 0.7f) else Color.Black.copy(alpha = 0.45f),
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 1.4.sp,
                modifier = Modifier.padding(bottom = 42.dp)
            )
        }
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LumenColors.Obsidian)
            .statusBarsPadding()
            .padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(modifier = Modifier.padding(top = 14.dp)) {
            Text(
                text = "SCREEN SOFTBOX // 04",
                color = glowColor,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                letterSpacing = 1.4.sp
            )
            Text(
                text = "Front Studio Fill",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                letterSpacing = (-0.6).sp
            )
            Text(
                text = "Turns your OLED display into a calibrated diffused light panel for portraits or dark-adapted night vision.",
                color = LumenColors.TextSecondary,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 3.dp)
            )
        }

        // Live preview card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            glowColor.copy(alpha = torch.softboxBrightness),
                            glowColor.copy(alpha = torch.softboxBrightness * 0.45f),
                            LumenColors.Surface1
                        )
                    )
                )
                .border(1.dp, glowColor.copy(alpha = 0.6f), RoundedCornerShape(26.dp))
                .clickable { onToggleFullscreen(true) },
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = preset.code,
                    color = if (preset.colorHex == 0xFFE62020L) Color.White else Color(0xFF0A0B0F),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    fontSize = 32.sp,
                    letterSpacing = 2.sp
                )
                Text(
                    text = preset.name.uppercase(),
                    color = if (preset.colorHex == 0xFFE62020L) Color.White.copy(alpha = 0.85f) else Color(0xFF0A0B0F).copy(alpha = 0.7f),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
                Text(
                    text = "TAP TO LAUNCH FULLSCREEN",
                    color = if (preset.colorHex == 0xFFE62020L) Color.White.copy(alpha = 0.7f) else Color(0xFF0A0B0F).copy(alpha = 0.55f),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }

        // Preset Swatches
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "CALIBRATED GELS",
                color = LumenColors.TextMuted,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.5.sp,
                letterSpacing = 1.sp
            )
            GestureCatalog.softboxPresets.chunked(2).forEachIndexed { rowIdx, pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEachIndexed { colIdx, item ->
                        val idx = rowIdx * 2 + colIdx
                        val sel = idx == torch.softboxPresetIndex
                        val c = Color(item.colorHex)
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (sel) c.copy(alpha = 0.16f) else LumenColors.Surface1)
                                .border(1.dp, if (sel) c else LumenColors.BorderHairline, RoundedCornerShape(16.dp))
                                .clickable { onSelectPreset(idx) }
                                .padding(11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(modifier = Modifier.size(24.dp).clip(CircleShape).background(c))
                            Column {
                                Text(item.name, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                Text(item.code, color = LumenColors.TextMuted, fontFamily = FontFamily.Monospace, fontSize = 9.sp)
                            }
                        }
                    }
                }
            }
        }

        // Screen Brightness Slider
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(LumenColors.Surface1)
                .border(1.dp, LumenColors.BorderHairline, RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("OUTPUT INTENSITY", color = LumenColors.TextMuted, fontFamily = FontFamily.Monospace, fontSize = 9.5.sp)
                Text("${(torch.softboxBrightness * 100).roundToInt()}%", color = glowColor, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 11.sp)
            }
            Slider(
                value = torch.softboxBrightness,
                onValueChange = onBrightnessChange,
                valueRange = 0.15f..1f,
                colors = SliderDefaults.colors(thumbColor = glowColor, activeTrackColor = glowColor, inactiveTrackColor = LumenColors.Surface3)
            )
        }

        Button(
            onClick = { onToggleFullscreen(true) },
            colors = ButtonDefaults.buttonColors(containerColor = glowColor, contentColor = if (preset.colorHex == 0xFFE62020L) Color.White else Color(0xFF060608)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Text(
                text = "IGNITE FULLSCREEN SOFTBOX",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                letterSpacing = 1.sp
            )
        }
    }
}
