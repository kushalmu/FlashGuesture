package com.kushal.lumen.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kushal.lumen.data.AppTab
import com.kushal.lumen.ui.theme.FieldTheme
import com.kushal.lumen.ui.theme.NDotFont

/**
 * Clean 3-tab Field navigation dock (Beam | Gestures | Softbox — X-Ray completely removed!).
 * Styled with NDot dot-matrix typography and spring-sliding ink capsule.
 */
@Composable
fun FloatingNavDock(
    selected: AppTab,
    armedCount: Int,
    onSelect: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = AppTab.entries
    val selectedIdx = tabs.indexOf(selected)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .height(60.dp)
            .shadow(14.dp, RoundedCornerShape(30.dp), ambientColor = Color(0x22000000))
            .clip(RoundedCornerShape(30.dp))
            .background(Color(0xF6FFFFFF))
            .border(1.dp, FieldTheme.BorderStrong, RoundedCornerShape(30.dp))
            .padding(5.dp)
    ) {
        val pillWidth = maxWidth / tabs.size
        val pillOffset by animateDpAsState(
            targetValue = pillWidth * selectedIdx,
            animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium),
            label = "pillOffset"
        )

        Box(
            modifier = Modifier
                .offset(x = pillOffset)
                .width(pillWidth)
                .fillMaxHeight()
                .clip(RoundedCornerShape(25.dp))
                .background(FieldTheme.Ink)
        )

        Row(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            tabs.forEach { tab ->
                val isSelected = tab == selected
                val tint by animateColorAsState(
                    if (isSelected) Color.White else FieldTheme.TextSecondary,
                    label = "dt_${tab.name}"
                )
                val scale by animateFloatAsState(
                    if (isSelected) 1.04f else 0.95f,
                    spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
                    label = "ds_${tab.name}"
                )
                val icon = when (tab) {
                    AppTab.STAGE -> Icons.Rounded.FlashlightOn
                    AppTab.GESTURES -> Icons.Rounded.AutoAwesome
                    AppTab.SOFTBOX -> Icons.Rounded.Tune
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(25.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelect(tab) }
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(icon, tab.label, tint = tint, modifier = Modifier.size(16.dp))
                        Text(
                            text = if (tab == AppTab.GESTURES && armedCount > 0) "${tab.label.uppercase()}·$armedCount" else tab.label.uppercase(),
                            color = tint,
                            fontFamily = NDotFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 0.5.sp
                        )
                    }
                }
            }
        }
    }
}
