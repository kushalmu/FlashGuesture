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
import com.kushal.lumen.data.TorchState
import com.kushal.lumen.ui.theme.LumenColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: AppSettings,
    torch: TorchState,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF0E1016),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column {
                Text(
                    text = "SYSTEM // CONFIG",
                    color = LumenColors.SafetyOrange,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    letterSpacing = 1.4.sp
                )
                Text(
                    text = "Engine & Safety Guard",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 21.sp
                )
            }

            SettingToggleRow(
                title = "Pocket Guard Fusion",
                subtitle = "Suppresses IMU & clap triggers when proximity=NEAR and lux < 5",
                checked = settings.pocketGuard,
                accent = LumenColors.SignalEmerald,
                onChange = { v -> onUpdateSettings { it.copy(pocketGuard = v) } }
            )

            SettingToggleRow(
                title = "Mechanical Haptics",
                subtitle = "Hardware-style detent clicks for dials, toggles & gesture hits",
                checked = settings.hapticsEnabled,
                accent = LumenColors.SafetyOrange,
                onChange = { v -> onUpdateSettings { it.copy(hapticsEnabled = v) } }
            )

            SettingToggleRow(
                title = "Background Service (Screen Off)",
                subtitle = "Runs a lightweight foreground service so gestures keep listening",
                checked = settings.backgroundService,
                accent = LumenColors.SignalCyan,
                onChange = { v -> onUpdateSettings { it.copy(backgroundService = v) } }
            )

            // Auto-shutoff chips
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(LumenColors.Surface1)
                    .border(1.dp, LumenColors.BorderHairline, RoundedCornerShape(16.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "AUTO-SHUTOFF TIMER",
                    color = LumenColors.TextMuted,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.5.sp
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0 to "OFF", 1 to "1m", 5 to "5m", 15 to "15m", 30 to "30m").forEach { (mins, label) ->
                        val sel = settings.autoOffMinutes == mins
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (sel) LumenColors.SafetyOrange.copy(alpha = 0.22f) else LumenColors.Surface2)
                                .border(1.dp, if (sel) LumenColors.SafetyOrange else LumenColors.BorderHairline, RoundedCornerShape(10.dp))
                                .clickable { onUpdateSettings { it.copy(autoOffMinutes = mins) } }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (sel) Color.White else LumenColors.TextSecondary,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }

            // Hardware capability report
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF08090D))
                    .border(1.dp, LumenColors.BorderHairline, RoundedCornerShape(16.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "HARDWARE CAPABILITIES",
                    color = LumenColors.TextMuted,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "LED Flash: ${if (torch.hasHardwareFlash) "DETECTED" else "SIMULATED"}",
                    color = if (torch.hasHardwareFlash) LumenColors.SignalEmerald else LumenColors.SignalAmber,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.5.sp
                )
                Text(
                    text = "Variable Strength (API 33+): ${if (torch.supportsVariableBrightness) "${torch.maxStrengthLevel} LEVELS" else "BINARY ON/OFF FALLBACK"}",
                    color = LumenColors.TextSecondary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.5.sp
                )
            }

            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(LumenColors.Surface1)
            .border(1.dp, if (checked) accent.copy(alpha = 0.35f) else LumenColors.BorderHairline, RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
            Text(subtitle, color = LumenColors.TextSecondary, fontSize = 11.sp, lineHeight = 15.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = accent,
                uncheckedTrackColor = LumenColors.Surface2,
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}
