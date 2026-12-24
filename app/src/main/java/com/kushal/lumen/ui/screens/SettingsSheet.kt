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
import com.kushal.lumen.data.TorchState
import com.kushal.lumen.ui.components.TactileSwitch
import com.kushal.lumen.ui.theme.FieldTheme
import com.kushal.lumen.ui.theme.NDotFont

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: AppSettings,
    torch: TorchState,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onDisarmAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = FieldTheme.Surface,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Column {
                Text("SYSTEM // CONFIG", color = FieldTheme.SignalOrange, fontFamily = NDotFont, fontSize = 10.sp)
                Text("Safety & Hardware", color = FieldTheme.Ink, fontWeight = FontWeight.Bold, fontSize = 21.sp)
            }

            FieldSettingRow(
                title = "Pocket Guard Fusion",
                subtitle = "Suppresses triggers when proximity=NEAR and lux < 5",
                checked = settings.pocketGuard,
                onChange = { v -> onUpdateSettings { it.copy(pocketGuard = v) } }
            )

            FieldSettingRow(
                title = "Mechanical Haptics",
                subtitle = "Crisp dial clicks, switch detents & gesture pulse",
                checked = settings.hapticsEnabled,
                onChange = { v -> onUpdateSettings { it.copy(hapticsEnabled = v) } }
            )

            FieldSettingRow(
                title = "Background Service",
                subtitle = "Keeps armed gestures listening with screen off",
                checked = settings.backgroundService,
                onChange = { v -> onUpdateSettings { it.copy(backgroundService = v) } }
            )

            Column(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(FieldTheme.Background).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("AUTO-SHUTOFF TIMER", color = FieldTheme.TextMuted, fontFamily = NDotFont, fontSize = 9.5.sp)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0 to "OFF", 1 to "1m", 5 to "5m", 15 to "15m", 30 to "30m").forEach { (mins, label) ->
                        val sel = settings.autoOffMinutes == mins
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (sel) FieldTheme.Ink else FieldTheme.Surface)
                                .border(1.dp, if (sel) FieldTheme.Ink else FieldTheme.Border, RoundedCornerShape(10.dp))
                                .clickable { onUpdateSettings { it.copy(autoOffMinutes = mins) } }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (sel) Color.White else FieldTheme.TextSecondary,
                                fontFamily = NDotFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(FieldTheme.Background)
                    .border(1.dp, FieldTheme.Border, RoundedCornerShape(14.dp))
                    .clickable { onDisarmAll() }
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("DISARM ALL 25 GESTURES", color = FieldTheme.AlertRed, fontFamily = NDotFont, fontWeight = FontWeight.Bold, fontSize = 10.5.sp)
            }

            Column(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(FieldTheme.Ink).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text("HARDWARE", color = FieldTheme.SignalOrange, fontFamily = NDotFont, fontSize = 9.sp)
                Text("LED Flash: ${if (torch.hasHardwareFlash) "DETECTED" else "SIMULATED"}", color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 10.5.sp)
                Text("API 33+ Brightness Levels: ${if (torch.supportsVariableBrightness) "${torch.maxStrengthLevel}" else "BINARY"}", color = Color.White.copy(alpha = 0.75f), fontFamily = FontFamily.Monospace, fontSize = 10.5.sp)
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun FieldSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(FieldTheme.Background)
            .border(1.dp, if (checked) FieldTheme.BorderStrong else FieldTheme.Border, RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = FieldTheme.Ink, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
            Text(subtitle, color = FieldTheme.TextSecondary, fontSize = 11.sp, lineHeight = 14.5.sp)
        }
        TactileSwitch(checked = checked, onCheckedChange = onChange)
    }
}
