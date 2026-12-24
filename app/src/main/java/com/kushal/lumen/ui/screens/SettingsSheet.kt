package com.kushal.lumen.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.kushal.lumen.data.AppSkin
import com.kushal.lumen.data.TorchState
import com.kushal.lumen.ui.theme.LocalSkin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: AppSettings,
    torch: TorchState,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onDismiss: () -> Unit
) {
    val skin = LocalSkin.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = skin.surface1,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column {
                Text("SYSTEM // CONFIG", color = skin.textMuted, fontFamily = FontFamily.Monospace, fontSize = 10.sp, letterSpacing = 1.4.sp)
                Text("Theme & Safety Guard", color = skin.textPrimary, fontWeight = FontWeight.Bold, fontSize = 21.sp)
            }

            // Full 3-Skin Picker
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(skin.surface2)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("INTERFACE THEME (3 DESIGNS)", color = skin.textMuted, fontFamily = FontFamily.Monospace, fontSize = 9.5.sp)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppSkin.entries.forEach { option ->
                        val sel = settings.skin == option
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (sel) skin.ctaBg else skin.surface1)
                                .border(1.dp, if (sel) skin.ctaBg else skin.border, RoundedCornerShape(12.dp))
                                .clickable { onUpdateSettings { it.copy(skin = option) } }
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = option.label,
                                color = if (sel) skin.ctaText else skin.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            Text(
                                text = if (option.isLight) "Light" else "OLED",
                                color = if (sel) skin.ctaText.copy(alpha = 0.72f) else skin.textMuted,
                                fontSize = 9.5.sp
                            )
                        }
                    }
                }
            }

            SkinToggleRow(
                title = "Pocket Guard Fusion",
                subtitle = "Blocks accidental triggers when proximity=NEAR and lux < 5",
                checked = settings.pocketGuard,
                onChange = { v -> onUpdateSettings { it.copy(pocketGuard = v) } }
            )

            SkinToggleRow(
                title = "Mechanical Haptics",
                subtitle = "Hardware-style detent clicks for dials, toggles & gesture hits",
                checked = settings.hapticsEnabled,
                onChange = { v -> onUpdateSettings { it.copy(hapticsEnabled = v) } }
            )

            SkinToggleRow(
                title = "Background Service (Screen Off)",
                subtitle = "Foreground service keeps armed gestures alive with screen off",
                checked = settings.backgroundService,
                onChange = { v -> onUpdateSettings { it.copy(backgroundService = v) } }
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(skin.surface2)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("AUTO-SHUTOFF TIMER", color = skin.textMuted, fontFamily = FontFamily.Monospace, fontSize = 9.5.sp)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0 to "OFF", 1 to "1m", 5 to "5m", 15 to "15m", 30 to "30m").forEach { (mins, label) ->
                        val sel = settings.autoOffMinutes == mins
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (sel) skin.ctaBg else skin.surface1)
                                .clickable { onUpdateSettings { it.copy(autoOffMinutes = mins) } }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (sel) skin.ctaText else skin.textSecondary,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(skin.surface2)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text("HARDWARE", color = skin.textMuted, fontFamily = FontFamily.Monospace, fontSize = 9.sp)
                Text("Flash LED: ${if (torch.hasHardwareFlash) "DETECTED" else "SIMULATED"}", color = skin.textPrimary, fontFamily = FontFamily.Monospace, fontSize = 10.5.sp)
                Text("API 33+ Brightness Levels: ${if (torch.supportsVariableBrightness) "${torch.maxStrengthLevel}" else "BINARY"}", color = skin.textSecondary, fontFamily = FontFamily.Monospace, fontSize = 10.5.sp)
            }

            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun SkinToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    val skin = LocalSkin.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(skin.surface2)
            .border(1.dp, if (checked) skin.borderStrong else Color.Transparent, RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = skin.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
            Text(subtitle, color = skin.textSecondary, fontSize = 11.sp, lineHeight = 15.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = skin.ctaText,
                checkedTrackColor = skin.ctaBg,
                uncheckedTrackColor = skin.surface3,
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}
