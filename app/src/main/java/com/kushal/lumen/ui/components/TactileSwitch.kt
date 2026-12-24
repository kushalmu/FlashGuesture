package com.kushal.lumen.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.kushal.lumen.ui.theme.FieldTheme

/**
 * Custom mechanical tactile toggle switch with:
 * - Overshoot spring slide
 * - Squash-and-stretch elongated pill knob during transition
 * - Radiating ink pulse ring on activation
 * - Embedded glowing LED indicator dot
 */
@Composable
fun TactileSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    invertedOnDark: Boolean = false,
    modifier: Modifier = Modifier
) {
    val trackColor by animateColorAsState(
        targetValue = when {
            invertedOnDark && checked -> Color.White
            invertedOnDark && !checked -> Color.White.copy(alpha = 0.2f)
            checked -> FieldTheme.Ink
            else -> FieldTheme.SurfaceSubtle
        },
        animationSpec = tween(220),
        label = "sw_track"
    )
    val knobColor by animateColorAsState(
        targetValue = if (invertedOnDark && checked) FieldTheme.Ink else Color.White,
        animationSpec = tween(180),
        label = "sw_knob"
    )
    val knobOffset by animateDpAsState(
        targetValue = if (checked) 21.dp else 3.dp,
        animationSpec = spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMedium),
        label = "sw_offset"
    )

    val stretch = remember { Animatable(0f) }
    val ripple = remember { Animatable(1f) }
    LaunchedEffect(checked) {
        stretch.snapTo(1f)
        stretch.animateTo(0f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow))
        if (checked) {
            ripple.snapTo(0f)
            ripple.animateTo(1f, tween(420))
        }
    }

    val knobWidth = 20.dp + (6f * stretch.value).dp

    Box(
        modifier = modifier
            .width(46.dp)
            .height(26.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart
    ) {
        // Expanding activation ripple ring
        if (ripple.value < 0.99f) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val expand = ripple.value * 10.dp.toPx()
                drawCircle(
                    color = (if (invertedOnDark) Color.White else FieldTheme.SignalOrange).copy(alpha = (1f - ripple.value) * 0.55f),
                    radius = size.height * 0.5f + expand,
                    center = center.copy(x = if (checked) size.width - 13.dp.toPx() else 13.dp.toPx()),
                    style = Stroke(width = 1.6.dp.toPx())
                )
            }
        }

        // Track
        Box(
            modifier = Modifier
                .width(46.dp)
                .height(26.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(trackColor)
                .border(1.dp, if (checked && !invertedOnDark) FieldTheme.Ink else Color.Transparent, RoundedCornerShape(13.dp))
        )

        // Gliding squash-and-stretch knob with micro LED dot
        Box(
            modifier = Modifier
                .offset(x = knobOffset - (if (checked) (3f * stretch.value).dp else 0.dp))
                .width(knobWidth)
                .height(20.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(knobColor),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(4.5.dp)
                    .clip(CircleShape)
                    .background(if (checked) FieldTheme.SignalOrange else FieldTheme.TextMuted.copy(alpha = 0.45f))
            )
        }
    }
}
