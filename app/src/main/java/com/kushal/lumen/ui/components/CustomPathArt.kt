package com.kushal.lumen.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.kushal.lumen.ui.theme.FieldTheme

/**
 * Renders the 2D trajectory squiggle of a user-recorded custom gesture.
 */
@Composable
fun CustomPathArt(
    pathPreview: FloatArray,
    accent: Color,
    active: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (pathPreview.size < 4) return@Canvas
        val cx = size.width / 2f
        val cy = size.height / 2f
        val rx = size.width * 0.36f
        val ry = size.height * 0.36f

        val p = Path()
        val count = pathPreview.size / 2
        for (i in 0 until count) {
            val x = cx + pathPreview[i * 2].coerceIn(-1f, 1f) * rx
            val y = cy + pathPreview[i * 2 + 1].coerceIn(-1f, 1f) * ry
            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        drawPath(
            path = p,
            color = accent,
            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        // Start dot + end highlight LED
        val sx = cx + pathPreview[0] * rx
        val sy = cy + pathPreview[1] * ry
        val ex = cx + pathPreview[(count - 1) * 2] * rx
        val ey = cy + pathPreview[(count - 1) * 2 + 1] * ry
        drawCircle(accent.copy(alpha = 0.45f), radius = 3.dp.toPx(), center = Offset(sx, sy))
        drawCircle(if (active) FieldTheme.SignalOrange else accent, radius = 3.6.dp.toPx(), center = Offset(ex, ey))
    }
}
