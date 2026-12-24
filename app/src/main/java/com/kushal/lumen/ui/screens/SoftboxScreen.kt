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
import com.kushal.lumen.ui.theme.LocalSkin
import kotlin.math.roundToInt

@Composable
fun SoftboxScreen(
    torch: TorchState,
    onSelectPreset: (Int) -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onToggleFullscreen: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val skin = LocalSkin.current
    val preset = GestureCatalog.softboxPresets.getOrElse(torch.softboxPresetIndex) {
        GestureCatalog.softboxPresets.first()
    }
    val glowColor by animateColorAsState(Color(preset.colorHex), label = "softboxColor")

    if (torch.softboxActive) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(glowColor.copy(alpha = torch.softboxBrightness.coerceIn(0.15f, 1f)))
                .clickable { onToggleFullscreen(false) },
            contentAlignment = Alignment.BottomCenter
        ) {
            Text(
                text = "${preset.name.uppercase()} • TAP TO EXIT",
                color = if (preset.colorHex == 0xFFE62020L) Color.White.copy(alpha = 0.72f) else Color.Black.copy(alpha = 0.45f),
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
            .background(skin.background)
            .statusBarsPadding()
            .padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(modifier = Modifier.padding(top = 14.dp)) {
            Text("SCREEN SOFTBOX // 04", color = skin.textMuted, fontFamily = FontFamily.Monospace, fontSize = 10.sp, letterSpacing = 1.4.sp)
            Text("Front Studio Fill", color = skin.textPrimary, fontWeight = FontWeight.Bold, fontSize = 26.sp, letterSpacing = (-0.6).sp)
            Text("Turns your OLED display into a calibrated diffused studio fill light.", color = skin.textSecondary, fontSize = 12.sp)
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(206.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(
                    Brush.radialGradient(
                        listOf(glowColor.copy(alpha = torch.softboxBrightness), glowColor.copy(alpha = 0.48f), skin.surface1)
                    )
                )
                .border(1.dp, skin.borderStrong, RoundedCornerShape(26.dp))
                .clickable { onToggleFullscreen(true) },
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(preset.code, color = if (preset.colorHex == 0xFFE62020L) Color.White else Color(0xFF0E0E10), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, fontSize = 32.sp)
                Text(preset.name.uppercase(), color = if (preset.colorHex == 0xFFE62020L) Color.White.copy(alpha = 0.85f) else Color(0xFF0E0E10).copy(alpha = 0.72f), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                Text("TAP TO LAUNCH FULLSCREEN", color = if (preset.colorHex == 0xFFE62020L) Color.White.copy(alpha = 0.7f) else Color(0xFF0E0E10).copy(alpha = 0.55f), fontFamily = FontFamily.Monospace, fontSize = 9.sp, modifier = Modifier.padding(top = 8.dp))
            }
        }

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
                            .background(skin.surface1)
                            .border(1.dp, if (sel) skin.textPrimary else skin.border, RoundedCornerShape(16.dp))
                            .clickable { onSelectPreset(idx) }
                            .padding(11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(modifier = Modifier.size(24.dp).clip(CircleShape).background(c).border(1.dp, skin.border, CircleShape))
                        Column {
                            Text(item.name, color = skin.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                            Text(item.code, color = skin.textMuted, fontFamily = FontFamily.Monospace, fontSize = 9.sp)
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(skin.surface1)
                .border(1.dp, skin.border, RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("OUTPUT INTENSITY", color = skin.textMuted, fontFamily = FontFamily.Monospace, fontSize = 9.5.sp)
                Text("${(torch.softboxBrightness * 100).roundToInt()}%", color = skin.textPrimary, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 11.sp)
            }
            Slider(
                value = torch.softboxBrightness,
                onValueChange = onBrightnessChange,
                valueRange = 0.15f..1f,
                colors = SliderDefaults.colors(thumbColor = skin.ctaBg, activeTrackColor = skin.ctaBg, inactiveTrackColor = skin.surface3)
            )
        }

        Button(
            onClick = { onToggleFullscreen(true) },
            colors = ButtonDefaults.buttonColors(containerColor = skin.ctaBg, contentColor = skin.ctaText),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Text("IGNITE FULLSCREEN SOFTBOX", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
        }
        Spacer(Modifier.height(80.dp))
    }
}
