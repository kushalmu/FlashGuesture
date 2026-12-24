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
 * 18 bespoke real-time procedural micro-animations — one signature icon motion graphic
 * for every gesture in LUMEN. Powered purely by Compose Canvas so they stay silky at 120fps.
 */
@Composable
fun GestureMicroArt(
    id: GestureId,
    accent: Color,
    active: Boolean,
    confidence: Float,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "micro_${id.name}")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (active) 1900 else 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    val tint = if (active) accent else Color(0xFF565E70)
    val glowAlpha = (0.18f + confidence * 0.55f).coerceIn(0f, 0.8f)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val r = minOf(w, h) * 0.44f
        val tau = (2.0 * PI).toFloat()
        val p = t * tau

        // Subtle sensor halo
        drawCircle(
            color = tint.copy(alpha = if (active) glowAlpha * 0.25f else 0.06f),
            radius = r * (0.95f + 0.08f * sin(p))
        )

        when (id) {
            GestureId.MOTO_CHOP -> {
                // Swinging phone blade + chop arcs
                val angle = sin(p * 2f) * 34f
                drawArc(
                    color = tint.copy(alpha = 0.4f),
                    startAngle = 215f, sweepAngle = 110f, useCenter = false,
                    topLeft = Offset(cx - r * 0.85f, cy - r * 0.85f),
                    size = Size(r * 1.7f, r * 1.7f),
                    style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round)
                )
                rotate(angle, pivot = Offset(cx, cy + r * 0.4f)) {
                    drawRoundRect(
                        color = tint.copy(alpha = 0.92f),
                        topLeft = Offset(cx - r * 0.22f, cy - r * 0.62f),
                        size = Size(r * 0.44f, r * 0.92f),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                        style = Stroke(2.dp.toPx())
                    )
                    drawCircle(tint, radius = 2.2.dp.toPx(), center = Offset(cx, cy - r * 0.42f))
                }
            }

            GestureId.DOUBLE_SHAKE -> {
                val dx = sin(p * 4f) * r * 0.28f
                repeat(2) { i ->
                    val s = if (i == 0) -1f else 1f
                    val alpha = (0.35f + 0.5f * abs(sin(p * 4f)))
                    drawLine(
                        color = tint.copy(alpha = alpha),
                        start = Offset(cx + s * r * 0.72f + dx * 0.35f, cy - r * 0.34f),
                        end = Offset(cx + s * r * 0.72f + dx * 0.35f, cy + r * 0.34f),
                        strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round
                    )
                }
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(cx - r * 0.28f + dx, cy - r * 0.48f),
                    size = Size(r * 0.56f, r * 0.96f),
                    cornerRadius = CornerRadius(4.dp.toPx()),
                    style = Stroke(2.dp.toPx())
                )
            }

            GestureId.TRIPLE_SHAKE_SOS -> {
                // Morse ... --- ... pulse blocks
                val step = ((t * 9f).toInt()) % 9
                for (i in 0 until 3) {
                    val lit = i == step % 3 && active
                    val bx = cx - r * 0.62f + i * r * 0.62f
                    val barW = if (i == 1) r * 0.42f else r * 0.22f
                    drawRoundRect(
                        color = if (lit) tint else tint.copy(alpha = 0.32f),
                        topLeft = Offset(bx - barW / 2f, cy - r * 0.14f),
                        size = Size(barW, r * 0.28f),
                        cornerRadius = CornerRadius(3.dp.toPx())
                    )
                }
                drawCircle(
                    color = tint.copy(alpha = 0.18f + 0.35f * abs(sin(p * 3f))),
                    radius = r * (0.45f + 0.45f * t),
                    style = Stroke(1.6.dp.toPx())
                )
            }

            GestureId.DOUBLE_KNOCK -> {
                // Expanding concentric tap ripples
                for (k in 0..1) {
                    val ph = (t + k * 0.5f) % 1f
                    drawCircle(
                        color = tint.copy(alpha = (1f - ph) * 0.85f),
                        radius = r * (0.22f + ph * 0.72f),
                        style = Stroke(1.8.dp.toPx())
                    )
                }
                val tapY = cy - r * 0.28f + abs(sin(p * 2f)) * r * 0.26f
                drawCircle(color = tint, radius = r * 0.18f, center = Offset(cx, tapY))
            }

            GestureId.FREE_FALL_CATCH -> {
                // Falling comet dot into catch arc
                val fall = if (t < 0.72f) t / 0.72f else 1f - (t - 0.72f) / 0.28f * 0.18f
                val ballY = cy - r * 0.62f + fall * r * 1.05f
                drawLine(
                    color = tint.copy(alpha = 0.4f),
                    start = Offset(cx, ballY - r * 0.45f),
                    end = Offset(cx, ballY),
                    strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round
                )
                drawCircle(tint, radius = r * 0.18f, center = Offset(cx, ballY))
                drawArc(
                    color = tint.copy(alpha = 0.85f),
                    startAngle = 25f, sweepAngle = 130f, useCenter = false,
                    topLeft = Offset(cx - r * 0.55f, cy - r * 0.05f),
                    size = Size(r * 1.1f, r * 0.82f),
                    style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            GestureId.WRIST_TWIST -> {
                // Rotating barbell + directional sweep arc
                val ang = sin(p * 2f) * 58f
                drawArc(
                    color = tint.copy(alpha = 0.45f),
                    startAngle = -140f, sweepAngle = 280f, useCenter = false,
                    topLeft = Offset(cx - r * 0.75f, cy - r * 0.75f),
                    size = Size(r * 1.5f, r * 1.5f),
                    style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round)
                )
                rotate(ang) {
                    drawLine(tint, Offset(cx - r * 0.5f, cy), Offset(cx + r * 0.5f, cy), strokeWidth = 2.4.dp.toPx(), cap = StrokeCap.Round)
                    drawCircle(tint, radius = r * 0.14f, center = Offset(cx - r * 0.5f, cy))
                    drawCircle(tint, radius = r * 0.14f, center = Offset(cx + r * 0.5f, cy))
                }
            }

            GestureId.ROTARY_DIMMER -> {
                val sweep = 60f + (sin(p) * 0.5f + 0.5f) * 240f
                drawArc(
                    color = tint.copy(alpha = 0.25f),
                    startAngle = 135f, sweepAngle = 270f, useCenter = false,
                    topLeft = Offset(cx - r * 0.74f, cy - r * 0.74f),
                    size = Size(r * 1.48f, r * 1.48f),
                    style = Stroke(3.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = tint,
                    startAngle = 135f, sweepAngle = sweep * 0.9f, useCenter = false,
                    topLeft = Offset(cx - r * 0.74f, cy - r * 0.74f),
                    size = Size(r * 1.48f, r * 1.48f),
                    style = Stroke(3.dp.toPx(), cap = StrokeCap.Round)
                )
                val needle = (135f + sweep * 0.9f) * (PI / 180.0)
                drawLine(
                    color = tint,
                    start = Offset(cx, cy),
                    end = Offset(cx + (cos(needle) * r * 0.52f).toFloat(), cy + (sin(needle) * r * 0.52f).toFloat()),
                    strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round
                )
            }

            GestureId.SKY_FLICK -> {
                val pitch = sin(p) * r * 0.42f
                drawLine(tint.copy(alpha = 0.28f), Offset(cx - r * 0.75f, cy), Offset(cx + r * 0.75f, cy), 1.2.dp.toPx())
                drawLine(tint, Offset(cx - r * 0.4f, cy + pitch * 0.4f), Offset(cx + r * 0.52f, cy - pitch), 2.8.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(tint, r * 0.14f, Offset(cx + r * 0.52f, cy - pitch))
            }

            GestureId.BARREL_ROLL -> {
                rotate(t * 360f) {
                    drawOval(
                        color = tint,
                        topLeft = Offset(cx - r * 0.7f, cy - r * 0.34f),
                        size = Size(r * 1.4f, r * 0.68f),
                        style = Stroke(1.8.dp.toPx())
                    )
                    drawCircle(tint, r * 0.13f, Offset(cx + r * 0.7f, cy))
                }
                rotate(-t * 360f * 0.7f) {
                    drawOval(
                        color = tint.copy(alpha = 0.45f),
                        topLeft = Offset(cx - r * 0.34f, cy - r * 0.7f),
                        size = Size(r * 0.68f, r * 1.4f),
                        style = Stroke(1.5.dp.toPx())
                    )
                }
            }

            GestureId.DOUBLE_CLAP -> {
                val sep = abs(sin(p * 2f)) * r * 0.38f + r * 0.1f
                drawLine(tint, Offset(cx - sep, cy - r * 0.48f), Offset(cx - sep * 0.4f, cy + r * 0.42f), 2.6.dp.toPx(), cap = StrokeCap.Round)
                drawLine(tint, Offset(cx + sep, cy - r * 0.48f), Offset(cx + sep * 0.4f, cy + r * 0.42f), 2.6.dp.toPx(), cap = StrokeCap.Round)
                val ring = ((t * 2f) % 1f)
                drawCircle(tint.copy(alpha = (1f - ring) * 0.75f), r * (0.18f + ring * 0.7f), style = Stroke(1.6.dp.toPx()))
            }

            GestureId.TRIPLE_CLAP_TURBO -> {
                for (i in 0..2) {
                    val ph = (t + i / 3f) % 1f
                    drawCircle(
                        color = tint.copy(alpha = (1f - ph) * 0.85f),
                        radius = r * (0.16f + ph * 0.78f),
                        style = Stroke(1.7.dp.toPx())
                    )
                }
                drawCircle(tint, r * 0.14f)
            }

            GestureId.FINGER_SNAP -> {
                // Crisp radiating sparkle diamond
                val burst = (t * 2f) % 1f
                for (i in 0 until 8) {
                    val a = i * (PI / 4.0)
                    val inner = r * (0.2f + burst * 0.32f)
                    val outer = r * (0.45f + burst * 0.45f)
                    drawLine(
                        color = tint.copy(alpha = 1f - burst * 0.7f),
                        start = Offset(cx + (cos(a) * inner).toFloat(), cy + (sin(a) * inner).toFloat()),
                        end = Offset(cx + (cos(a) * outer).toFloat(), cy + (sin(a) * outer).toFloat()),
                        strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round
                    )
                }
                drawCircle(tint, r * 0.15f)
            }

            GestureId.WHISTLE_TONE -> {
                val path = Path()
                val steps = 26
                for (i in 0..steps) {
                    val x = cx - r * 0.78f + (r * 1.56f) * i / steps
                    val env = sin(PI * i / steps).toFloat()
                    val y = cy + sin(p * 2f + i * 0.55f) * r * 0.48f * env
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path, tint, style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round))
            }

            GestureId.VOICE_BURST -> {
                for (i in -2..2) {
                    val bh = r * (0.24f + 0.52f * abs(sin(p * 2f + i * 0.8f)))
                    val bx = cx + i * r * 0.3f
                    drawLine(tint, Offset(bx, cy - bh), Offset(bx, cy + bh), 2.8.dp.toPx(), cap = StrokeCap.Round)
                }
            }

            GestureId.FLIP_FACE_DOWN -> {
                val squeeze = cos(p).coerceAtLeast(-1f)
                val slabH = (abs(squeeze) * r * 0.88f).coerceAtLeast(3.dp.toPx())
                drawRoundRect(
                    color = if (squeeze >= 0f) tint else tint.copy(alpha = 0.45f),
                    topLeft = Offset(cx - r * 0.42f, cy - slabH / 2f),
                    size = Size(r * 0.84f, slabH),
                    cornerRadius = CornerRadius(4.dp.toPx()),
                    style = Stroke(2.2.dp.toPx())
                )
            }

            GestureId.PROXIMITY_WAVE -> {
                // Hand waving smoothly across IR cone
                val wx = cx + sin(p) * r * 0.62f
                drawArc(
                    color = tint.copy(alpha = 0.4f),
                    startAngle = 215f, sweepAngle = 110f, useCenter = false,
                    topLeft = Offset(cx - r * 0.65f, cy - r * 0.1f),
                    size = Size(r * 1.3f, r * 1.2f),
                    style = Stroke(1.6.dp.toPx())
                )
                drawCircle(tint, r * 0.12f, Offset(cx, cy + r * 0.48f))
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(wx - r * 0.2f, cy - r * 0.42f),
                    size = Size(r * 0.4f, r * 0.24f),
                    cornerRadius = CornerRadius(6.dp.toPx())
                )
            }

            GestureId.DARK_PICKUP -> {
                // Crescent moon + glowing rising rays
                drawCircle(tint, r * 0.42f, Offset(cx - r * 0.08f, cy - r * 0.14f))
                drawCircle(Color(0xFF101218), r * 0.34f, Offset(cx + r * 0.12f, cy - r * 0.24f))
                drawArc(
                    color = tint.copy(alpha = 0.55f + 0.35f * sin(p)),
                    startAngle = 200f, sweepAngle = 140f, useCenter = false,
                    topLeft = Offset(cx - r * 0.62f, cy + r * 0.12f),
                    size = Size(r * 1.24f, r * 0.72f),
                    style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            GestureId.VOLUME_DOUBLE_CLICK -> {
                val press = if (sin(p * 3f) > 0.5f) 3.dp.toPx() else 0f
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(cx - r * 0.2f + press * 0.4f, cy - r * 0.62f),
                    size = Size(r * 0.4f, r * 0.52f),
                    cornerRadius = CornerRadius(3.dp.toPx()),
                    style = Stroke(2.dp.toPx())
                )
                drawRoundRect(
                    color = tint.copy(alpha = 0.65f),
                    topLeft = Offset(cx - r * 0.2f, cy + r * 0.1f),
                    size = Size(r * 0.4f, r * 0.52f),
                    cornerRadius = CornerRadius(3.dp.toPx()),
                    style = Stroke(2.dp.toPx())
                )
            }
        }
    }
}
