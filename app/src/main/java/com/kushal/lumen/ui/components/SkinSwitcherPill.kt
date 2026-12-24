package com.kushal.lumen.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kushal.lumen.data.AppSkin
import com.kushal.lumen.ui.theme.LocalSkin

/**
 * Compact 1-tap theme switcher letting the user jump instantly between
 * Option A (Editorial Field), Option B (Obsidian Pastel Deck), and Option C (Porcelain Aurora).
 */
@Composable
fun SkinSwitcherPill(
    current: AppSkin,
    onSelect: (AppSkin) -> Unit,
    modifier: Modifier = Modifier
) {
    val skin = LocalSkin.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(skin.surface1)
            .border(1.dp, skin.border, RoundedCornerShape(20.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppSkin.entries.forEach { option ->
            val selected = option == current
            val bg by animateColorAsState(
                if (selected) skin.ctaBg else skin.surface1.copy(alpha = 0f),
                label = "skin_bg_${option.name}"
            )
            val fg by animateColorAsState(
                if (selected) skin.ctaText else skin.textMuted,
                label = "skin_fg_${option.name}"
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(bg)
                    .clickable { onSelect(option) }
                    .padding(horizontal = 9.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = option.label.uppercase(),
                    color = fg,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 9.sp,
                    letterSpacing = 0.6.sp
                )
            }
        }
    }
}
