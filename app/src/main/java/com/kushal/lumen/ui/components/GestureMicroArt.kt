package com.kushal.lumen.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.kushal.lumen.data.GestureId
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * 25 bespoke Swiss-minimal dot-matrix gesture icons.
 * PERFORMANCE: Runs an infinite animation ONLY when active == true;
 * idle OFF icons render statically with ZERO wasted GPU redraws!
 */
@Composable
fun GestureMicroArt(
    id: GestureId,
    accent: Color,
    active: Boolean,
    modifier: Modifier = Modifier
) {
    val phase = if (active) {
        val transition = rememberInfiniteTransition(label = "m_${id.name}")
        val t by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "p"
        )
        t
    } else {
        0.18f
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val r = minOf(w, h) * 0.42f
        val p = phase * (2.0 * PI).toFloat()
        val stroke = 2.dp.toPx()

        when (id) {
            GestureId.MOTO_CHOP -> {
                rotate(sin(p * 2f) * 28f, pivot = Offset(cx, cy + r * 0.42f)) {
                    drawRoundRect(accent, Offset(cx - r * 0.22f, cy - r * 0.6f), Size(r * 0.44f, r * 0.92f), CornerRadius(4.dp.toPx()), style = Stroke(stroke))
                    drawCircle(accent, 2.dp.toPx(), Offset(cx, cy - r * 0.36f))
                }
                drawArc(accent.copy(alpha = 0.45f), 215f, 110f, false, Offset(cx - r * 0.85f, cy - r * 0.85f), Size(r * 1.7f, r * 1.7f), style = Stroke(1.4.dp.toPx(), cap = StrokeCap.Round))
            }

            GestureId.DOUBLE_SHAKE -> {
                val dx = sin(p * 4f) * r * 0.22f
                drawRoundRect(accent, Offset(cx - r * 0.26f + dx, cy - r * 0.48f), Size(r * 0.52f, r * 0.96f), CornerRadius(4.dp.toPx()), style = Stroke(stroke))
                listOf(-1f, 1f).forEach { s ->
                    drawLine(accent.copy(alpha = 0.55f), Offset(cx + s * r * 0.68f, cy - r * 0.32f), Offset(cx + s * r * 0.68f, cy + r * 0.32f), 1.8.dp.toPx(), cap = StrokeCap.Round)
                }
            }

            GestureId.TRIPLE_SHAKE_SOS -> {
                val step = (phase * 6f).toInt() % 3
                for (i in 0..2) {
                    val bx = cx - r * 0.58f + i * r * 0.58f
                    val bw = if (i == 1) r * 0.42f else r * 0.22f
                    drawRoundRect(accent.copy(alpha = if (active && i == step) 1f else 0.45f), Offset(bx - bw / 2f, cy - r * 0.14f), Size(bw, r * 0.28f), CornerRadius(3.dp.toPx()))
                }
            }

            GestureId.DOUBLE_KNOCK -> {
                repeat(2) { k ->
                    val ph = (phase + k * 0.5f) % 1f
                    drawCircle(accent.copy(alpha = (1f - ph) * 0.85f), r * (0.2f + ph * 0.7f), style = Stroke(1.5.dp.toPx()))
                }
                drawCircle(accent, r * 0.16f)
            }

            GestureId.QUAD_KNOCK_SOS -> {
                val activeDot = (phase * 4f).toInt() % 4
                for (i in 0..3) {
                    val dx = cx - r * 0.6f + i * r * 0.4f
                    val lit = !active || i <= activeDot
                    drawCircle(accent.copy(alpha = if (lit) 1f else 0.22f), r * 0.14f, Offset(dx, cy))
                }
                drawLine(accent.copy(alpha = 0.35f), Offset(cx - r * 0.75f, cy + r * 0.42f), Offset(cx + r * 0.75f, cy + r * 0.42f), 1.5.dp.toPx(), cap = StrokeCap.Round)
            }

            GestureId.FREE_FALL_CATCH -> {
                val y = cy - r * 0.52f + phase * r * 0.82f
                drawCircle(accent, r * 0.16f, Offset(cx, y))
                drawArc(accent, 25f, 130f, false, Offset(cx - r * 0.55f, cy - r * 0.05f), Size(r * 1.1f, r * 0.78f), style = Stroke(stroke, cap = StrokeCap.Round))
            }

            GestureId.WRIST_TWIST -> {
                drawArc(accent.copy(alpha = 0.4f), -135f, 270f, false, Offset(cx - r * 0.72f, cy - r * 0.72f), Size(r * 1.44f, r * 1.44f), style = Stroke(1.4.dp.toPx(), cap = StrokeCap.Round))
                rotate(sin(p * 2f) * 52f) {
                    drawLine(accent, Offset(cx - r * 0.48f, cy), Offset(cx + r * 0.48f, cy), stroke, cap = StrokeCap.Round)
                    drawCircle(accent, r * 0.13f, Offset(cx - r * 0.48f, cy))
                    drawCircle(accent, r * 0.13f, Offset(cx + r * 0.48f, cy))
                }
            }

            GestureId.ROTARY_DIMMER -> {
                val sweep = 90f + (sin(p) * 0.5f + 0.5f) * 180f
                drawArc(accent.copy(alpha = 0.22f), 135f, 270f, false, Offset(cx - r * 0.7f, cy - r * 0.7f), Size(r * 1.4f, r * 1.4f), style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round))
                drawArc(accent, 135f, sweep, false, Offset(cx - r * 0.7f, cy - r * 0.7f), Size(r * 1.4f, r * 1.4f), style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round))
                val rad = (135f + sweep) * (PI / 180.0)
                drawLine(accent, Offset(cx, cy), Offset(cx + (cos(rad) * r * 0.48f).toFloat(), cy + (sin(rad) * r * 0.48f).toFloat()), 1.8.dp.toPx(), cap = StrokeCap.Round)
            }

            GestureId.SKY_FLICK -> {
                val dy = sin(p) * r * 0.36f
                drawLine(accent.copy(alpha = 0.25f), Offset(cx - r * 0.7f, cy), Offset(cx + r * 0.7f, cy), 1.2.dp.toPx())
                drawLine(accent, Offset(cx - r * 0.4f, cy + dy * 0.4f), Offset(cx + r * 0.5f, cy - dy), 2.4.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(accent, r * 0.13f, Offset(cx + r * 0.5f, cy - dy))
            }

            GestureId.BARREL_ROLL -> {
                rotate(phase * 360f) {
                    drawOval(accent, Offset(cx - r * 0.68f, cy - r * 0.32f), Size(r * 1.36f, r * 0.64f), style = Stroke(1.6.dp.toPx()))
                    drawCircle(accent, r * 0.12f, Offset(cx + r * 0.68f, cy))
                }
            }

            GestureId.SIDE_TILT_MODE -> {
                rotate(sin(p * 2f) * 38f) {
                    drawLine(accent, Offset(cx - r * 0.65f, cy), Offset(cx + r * 0.65f, cy), 2.2.dp.toPx(), cap = StrokeCap.Round)
                    drawCircle(accent, r * 0.18f, Offset(cx, cy))
                }
                drawCircle(accent.copy(alpha = 0.4f), r * 0.1f, Offset(cx - r * 0.6f, cy - r * 0.5f))
                drawCircle(accent.copy(alpha = 0.4f), r * 0.1f, Offset(cx + r * 0.6f, cy - r * 0.5f))
            }

            GestureId.TABLE_SPIN -> {
                rotate(phase * 360f) {
                    drawRoundRect(accent, Offset(cx - r * 0.18f, cy - r * 0.65f), Size(r * 0.36f, r * 1.3f), CornerRadius(5.dp.toPx()), style = Stroke(stroke))
                    drawCircle(accent, r * 0.08f, Offset(cx, cy - r * 0.42f))
                }
            }

            GestureId.DOUBLE_CLAP -> {
                val sep = abs(sin(p * 2f)) * r * 0.34f + r * 0.12f
                drawLine(accent, Offset(cx - sep, cy - r * 0.46f), Offset(cx - sep * 0.4f, cy + r * 0.4f), 2.4.dp.toPx(), cap = StrokeCap.Round)
                drawLine(accent, Offset(cx + sep, cy - r * 0.46f), Offset(cx + sep * 0.4f, cy + r * 0.4f), 2.4.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(accent.copy(alpha = 0.38f), r * (0.28f + (phase * 2f % 1f) * 0.55f), style = Stroke(1.3.dp.toPx()))
            }

            GestureId.TRIPLE_CLAP_TURBO -> {
                for (i in 0..2) {
                    val ph = (phase + i / 3f) % 1f
                    drawCircle(accent.copy(alpha = (1f - ph) * 0.85f), r * (0.16f + ph * 0.72f), style = Stroke(1.5.dp.toPx()))
                }
                drawCircle(accent, r * 0.13f)
            }

            GestureId.FINGER_SNAP -> {
                val b = (phase * 2f) % 1f
                for (i in 0 until 8) {
                    val a = i * (PI / 4.0)
                    val inner = r * (0.2f + b * 0.28f)
                    val outer = r * (0.5f + b * 0.38f)
                    drawLine(accent.copy(alpha = 1f - b * 0.6f), Offset(cx + (cos(a) * inner).toFloat(), cy + (sin(a) * inner).toFloat()), Offset(cx + (cos(a) * outer).toFloat(), cy + (sin(a) * outer).toFloat()), 1.8.dp.toPx(), cap = StrokeCap.Round)
                }
                drawCircle(accent, r * 0.13f)
            }

            GestureId.WHISTLE_TONE -> {
                val path = Path()
                for (i in 0..22) {
                    val x = cx - r * 0.76f + r * 1.52f * i / 22f
                    val env = sin(PI * i / 22.0).toFloat()
                    val y = cy + sin(p * 2f + i * 0.55f) * r * 0.45f * env
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path, accent, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
            }

            GestureId.VOICE_BURST -> {
                for (i in -2..2) {
                    val bh = r * (0.2f + 0.5f * abs(sin(p * 2f + i * 0.8f)))
                    val bx = cx + i * r * 0.28f
                    drawLine(accent, Offset(bx, cy - bh), Offset(bx, cy + bh), 2.5.dp.toPx(), cap = StrokeCap.Round)
                }
            }

            GestureId.CLAP_WAVE_COMBO -> {
                drawLine(accent, Offset(cx - r * 0.45f, cy - r * 0.4f), Offset(cx - r * 0.2f, cy + r * 0.3f), 2.dp.toPx(), cap = StrokeCap.Round)
                drawLine(accent, Offset(cx + r * 0.45f, cy - r * 0.4f), Offset(cx + r * 0.2f, cy + r * 0.3f), 2.dp.toPx(), cap = StrokeCap.Round)
                drawArc(accent, 210f, 120f, false, Offset(cx - r * 0.65f, cy - r * 0.85f), Size(r * 1.3f, r * 0.8f), style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round))
            }

            GestureId.FLIP_FACE_DOWN -> {
                val squeeze = cos(p)
                val sh = (abs(squeeze) * r * 0.88f).coerceAtLeast(3.dp.toPx())
                drawRoundRect(accent.copy(alpha = if (squeeze >= 0f) 1f else 0.45f), Offset(cx - r * 0.4f, cy - sh / 2f), Size(r * 0.8f, sh), CornerRadius(4.dp.toPx()), style = Stroke(stroke))
            }

            GestureId.PROXIMITY_WAVE -> {
                val wx = cx + sin(p) * r * 0.55f
                drawArc(accent.copy(alpha = 0.4f), 215f, 110f, false, Offset(cx - r * 0.62f, cy - r * 0.08f), Size(r * 1.24f, r * 1.15f), style = Stroke(1.5.dp.toPx()))
                drawCircle(accent, r * 0.11f, Offset(cx, cy + r * 0.48f))
                drawRoundRect(accent, Offset(wx - r * 0.2f, cy - r * 0.4f), Size(r * 0.4f, r * 0.22f), CornerRadius(5.dp.toPx()))
            }

            GestureId.PALM_HOLD_DIM -> {
                drawCircle(accent.copy(alpha = 0.2f + 0.35f * abs(sin(p))), r * 0.65f)
                drawRoundRect(accent, Offset(cx - r * 0.36f, cy - r * 0.28f), Size(r * 0.72f, r * 0.56f), CornerRadius(8.dp.toPx()), style = Stroke(stroke))
            }

            GestureId.DARK_PICKUP -> {
                drawCircle(accent, r * 0.42f, Offset(cx - r * 0.08f, cy - r * 0.12f))
                drawCircle(if (accent == Color.White) Color(0xFF141418) else Color(0xFFF6F6F3), r * 0.33f, Offset(cx + r * 0.12f, cy - r * 0.22f))
                drawArc(accent.copy(alpha = 0.65f), 200f, 140f, false, Offset(cx - r * 0.6f, cy + r * 0.12f), Size(r * 1.2f, r * 0.68f), style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round))
            }

            GestureId.MAGNET_SNAP -> {
                // Classic crisp U-magnet + flux arcs
                drawArc(accent, 0f, 180f, false, Offset(cx - r * 0.48f, cy - r * 0.22f), Size(r * 0.96f, r * 0.85f), style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                drawLine(accent, Offset(cx - r * 0.48f, cy - r * 0.48f), Offset(cx - r * 0.48f, cy + r * 0.22f), 3.dp.toPx(), cap = StrokeCap.Round)
                drawLine(accent, Offset(cx + r * 0.48f, cy - r * 0.48f), Offset(cx + r * 0.48f, cy + r * 0.22f), 3.dp.toPx(), cap = StrokeCap.Round)
                drawLine(accent.copy(alpha = 0.45f), Offset(cx - r * 0.22f, cy - r * 0.56f), Offset(cx + r * 0.22f, cy - r * 0.56f), 1.4.dp.toPx(), cap = StrokeCap.Round)
            }

            GestureId.COMPASS_NORTH_LOCK -> {
                drawCircle(accent.copy(alpha = 0.35f), r * 0.72f, style = Stroke(1.4.dp.toPx()))
                rotate(sin(p) * 18f) {
                    val needle = Path().apply {
                        moveTo(cx, cy - r * 0.56f)
                        lineTo(cx + r * 0.18f, cy)
                        lineTo(cx, cy + r * 0.56f)
                        lineTo(cx - r * 0.18f, cy)
                        close()
                    }
                    drawPath(needle, accent, style = Stroke(1.8.dp.toPx()))
                    drawCircle(accent, r * 0.12f, Offset(cx, cy - r * 0.36f))
                }
            }

            GestureId.VOLUME_DOUBLE_CLICK -> {
                val press = if (active && sin(p * 3f) > 0.5f) 2.5.dp.toPx() else 0f
                drawRoundRect(accent, Offset(cx - r * 0.2f + press, cy - r * 0.6f), Size(r * 0.4f, r * 0.5f), CornerRadius(3.dp.toPx()), style = Stroke(stroke))
                drawRoundRect(accent.copy(alpha = 0.55f), Offset(cx - r * 0.2f, cy + r * 0.1f), Size(r * 0.4f, r * 0.5f), CornerRadius(3.dp.toPx()), style = Stroke(stroke))
            }
        }
    }
}
