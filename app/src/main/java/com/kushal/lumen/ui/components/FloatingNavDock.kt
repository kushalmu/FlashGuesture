package com.kushal.lumen.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kushal.lumen.data.AppTab
import com.kushal.lumen.ui.theme.LocalSkin

@Composable
fun FloatingNavDock(
    selected: AppTab,
    armedCount: Int,
    torchOn: Boolean,
    onSelect: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val skin = LocalSkin.current
    val tabs = AppTab.entries
    val selectedIdx = tabs.indexOf(selected)
    val pulse by rememberInfiniteTransition(label = "dock_pulse").animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "pulse"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .height(62.dp)
            .shadow(if (skin.isLight) 16.dp else 0.dp, RoundedCornerShape(31.dp), ambientColor = Color(0x28000000))
            .clip(RoundedCornerShape(31.dp))
            .background(skin.dockBg)
            .border(1.dp, skin.borderStrong, RoundedCornerShape(31.dp))
            .padding(5.dp)
    ) {
        val pillWidth = maxWidth / tabs.size
        val pillOffset by animateDpAsState(
            targetValue = pillWidth * selectedIdx,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
            label = "pillOffset"
        )

        Box(
            modifier = Modifier
                .offset(x = pillOffset)
                .width(pillWidth)
                .fillMaxHeight()
                .clip(RoundedCornerShape(26.dp))
                .background(if (skin.isLight) skin.dockPill else skin.accent.copy(alpha = 0.22f))
                .border(
                    1.dp,
                    if (skin.isLight) Color.Transparent else skin.accent.copy(alpha = 0.55f),
                    RoundedCornerShape(26.dp)
                )
        )

        Row(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            tabs.forEach { tab ->
                val isSelected = tab == selected
                val iconTint by animateColorAsState(
                    when {
                        isSelected && skin.isLight -> Color.White
                        isSelected -> skin.accent
                        else -> skin.textMuted
                    },
                    label = "tint_${tab.name}"
                )
                val scale by animateFloatAsState(
                    if (isSelected) 1.05f else 0.94f,
                    spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
                    label = "sc_${tab.name}"
                )
                val icon = when (tab) {
                    AppTab.STAGE -> Icons.Rounded.FlashlightOn
                    AppTab.GESTURES -> Icons.Rounded.AutoAwesome
                    AppTab.LAB -> Icons.Rounded.GraphicEq
                    AppTab.SOFTBOX -> Icons.Rounded.WbSunny
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(26.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelect(tab) }
                        .scale(scale),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box {
                            Icon(icon, tab.label, tint = iconTint, modifier = Modifier.size(18.dp))
                            if (tab == AppTab.GESTURES && armedCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .align(Alignment.TopEnd)
                                        .offset(x = 2.dp, y = (-2).dp)
                                        .clip(CircleShape)
                                        .background((if (skin.isLight) Color(0xFF1E8F64) else skin.accent).copy(alpha = pulse))
                                )
                            }
                        }
                        if (isSelected) {
                            Text(
                                text = tab.label.uppercase(),
                                color = iconTint,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.5.sp,
                                letterSpacing = 0.7.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
