package com.kushal.lumen.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.kushal.lumen.data.TorchMode
import com.kushal.lumen.data.TorchState
import com.kushal.lumen.ui.theme.LumenColors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private data class DustMote(
    val xSeed: Float,
    val ySeed: Float,
    val speed: Float,
    val radius: Float,
    val drift: Float
)

/**
 * The signature hero surface of LUMEN:
 * Fuses Apple iOS 18's spatial beam manipulation (drag Y = brightness, drag X = spread)
 * with Nothing OS's illuminated dot-matrix grid and Teenage Engineering's radial tick dial,
 * layered with 48 caustic drifting dust motes and shockwave gesture rings.
 */
@Composable
fun VolumetricBeamCanvas(
    torch: TorchState,
    tiltRoll: Float,
    tiltPitch: Float,
    lastGestureEpoch: Long,
    onToggle: () -> Unit,
    onDragChange: (brightnessDelta: Float, spreadDelta: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "beam_world")
    val clock by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "clock"
    )
    val shimmer by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shimmer"
    )

    val powerAnim by animateFloatAsState(
        targetValue = if (torch.isOn && torch.ledActuallyLit) torch.brightness else if (torch.isOn) 0.14f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "power"
    )
    val spreadAnim by animateFloatAsState(
        targetValue = torch.beamSpread,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium),
        label = "spread"
    )

    val shockwave = remember { Animatable(1f) }
    LaunchedEffect(lastGestureEpoch, torch.ignitionEpoch) {
        if (lastGestureEpoch > 0L || torch.ignitionEpoch > 0L) {
            shockwave.snapTo(0f)
            shockwave.animateTo(1f, animationSpec = tween(durationMillis = 820))
        }
    }

    val dustMotes = remember {
        val rng = Random(42)
        List(48) {
            DustMote(
                xSeed = rng.nextFloat(),
                ySeed = rng.nextFloat(),
                speed = 0.35f + rng.nextFloat() * 0.9f,
                radius = 0.9f + rng.nextFloat() * 2.1f,
                drift = rng.nextFloat() * 6.28f
            )
        }
    }

    val baseBeamColor = if (torch.mode == TorchMode.SOS || torch.mode == TorchMode.POLICE) {
        LumenColors.AlertRed
    } else {
        LumenColors.beamColor(torch.warmth)
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures { onToggle() }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    val bDelta = -dragAmount.y / (size.height * 0.58f)
                    val sDelta = dragAmount.x / (size.width * 0.65f)
                    onDragChange(bDelta, sDelta)
                }
            }
    ) {
        val w = size.width
        val h = size.height
        val emitterX = w / 2f + (tiltRoll * 26f).coerceIn(-36f, 36f)
        val emitterY = h * 0.72f
        val beamReach = h * (0.45f + powerAnim * 0.42f)
        val halfAngleRad = Math.toRadians(16.0 + spreadAnim * 50.0).toFloat()
        val topHalfWidth = (kotlin.math.tan(halfAngleRad.toDouble()) * beamReach).toFloat().coerceIn(w * 0.14f, w * 0.85f)

        // 1. Nothing OS Dot-Matrix Background Field (illuminates dynamically under beam cone)
        val spacing = 22.dp.toPx()
        val cols = (w / spacing).toInt() + 1
        val rows = (h / spacing).toInt() + 1
        for (r in 0..rows) {
            val dy = r * spacing
            val distY = emitterY - dy
            for (c in 0..cols) {
                val dx = c * spacing
                var dotAlpha = 0.055f
                var dotRadius = 1.05.dp.toPx()
                var dotColor = Color.White
                if (powerAnim > 0.02f && distY > 0f && distY < beamReach * 1.12f) {
                    val normY = (distY / beamReach).coerceIn(0f, 1f)
                    val allowedHalfW = topHalfWidth * normY + 26.dp.toPx()
                    val offX = abs(dx - emitterX)
                    if (offX < allowedHalfW) {
                        val radialFalloff = (1f - offX / allowedHalfW) * (1f - normY * 0.72f)
                        val boost = (radialFalloff * powerAnim).coerceIn(0f, 1f)
                        dotAlpha += boost * 0.62f
                        dotRadius += boost * 1.5.dp.toPx()
                        dotColor = if (boost > 0.25f) baseBeamColor else Color.White
                    }
                }
                drawCircle(
                    color = dotColor.copy(alpha = dotAlpha.coerceIn(0f, 0.85f)),
                    radius = dotRadius,
                    center = Offset(dx, dy)
                )
            }
        }

        // 2. Ambient Volumetric Halo Behind Emitter
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    baseBeamColor.copy(alpha = 0.06f + powerAnim * 0.38f),
                    baseBeamColor.copy(alpha = powerAnim * 0.12f),
                    Color.Transparent
                ),
                center = Offset(emitterX, emitterY - 24.dp.toPx()),
                radius = w * (0.48f + powerAnim * 0.48f)
            ),
            radius = w * 0.98f,
            center = Offset(emitterX, emitterY - 24.dp.toPx())
        )

        // 3. Layered Volumetric Beam Cone (iOS 18 dynamic trapezoid)
        if (powerAnim > 0.01f) {
            val conePath = Path().apply {
                moveTo(emitterX - 24.dp.toPx(), emitterY - 6.dp.toPx())
                lineTo(emitterX - topHalfWidth, emitterY - beamReach)
                lineTo(emitterX + topHalfWidth, emitterY - beamReach)
                lineTo(emitterX + 24.dp.toPx(), emitterY - 6.dp.toPx())
                close()
            }
            drawPath(
                path = conePath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        baseBeamColor.copy(alpha = 0.08f * powerAnim),
                        baseBeamColor.copy(alpha = 0.28f * powerAnim),
                        baseBeamColor.copy(alpha = 0.52f * powerAnim)
                    ),
                    startY = emitterY - beamReach,
                    endY = emitterY
                )
            )

            // Inner core specular beam
            val corePath = Path().apply {
                moveTo(emitterX - 10.dp.toPx(), emitterY - 8.dp.toPx())
                lineTo(emitterX - topHalfWidth * 0.44f, emitterY - beamReach * 0.92f)
                lineTo(emitterX + topHalfWidth * 0.44f, emitterY - beamReach * 0.92f)
                lineTo(emitterX + 10.dp.toPx(), emitterY - 8.dp.toPx())
                close()
            }
            drawPath(
                path = corePath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.14f * powerAnim),
                        Color.White.copy(alpha = 0.36f * powerAnim)
                    ),
                    startY = emitterY - beamReach * 0.92f,
                    endY = emitterY
                )
            )

            // Crisp wireframe edges (Teenage Engineering blueprint feel)
            drawLine(
                color = baseBeamColor.copy(alpha = 0.48f * powerAnim),
                start = Offset(emitterX - 24.dp.toPx(), emitterY - 6.dp.toPx()),
                end = Offset(emitterX - topHalfWidth, emitterY - beamReach * 0.96f),
                strokeWidth = 1.2.dp.toPx()
            )
            drawLine(
                color = baseBeamColor.copy(alpha = 0.48f * powerAnim),
                start = Offset(emitterX + 24.dp.toPx(), emitterY - 6.dp.toPx()),
                end = Offset(emitterX + topHalfWidth, emitterY - beamReach * 0.96f),
                strokeWidth = 1.2.dp.toPx()
            )

            // Concentric Fresnel Wave Arcs
            for (i in 1..5) {
                val frac = ((i * 0.2f + clock * 0.4f) % 1f).coerceIn(0.08f, 1f)
                val arcR = beamReach * frac
                drawArc(
                    color = baseBeamColor.copy(alpha = (1f - frac) * 0.38f * powerAnim),
                    startAngle = 270f - Math.toDegrees(halfAngleRad.toDouble()).toFloat(),
                    sweepAngle = Math.toDegrees((halfAngleRad * 2f).toDouble()).toFloat(),
                    useCenter = false,
                    topLeft = Offset(emitterX - arcR, emitterY - arcR),
                    size = Size(arcR * 2f, arcR * 2f),
                    style = Stroke(1.2.dp.toPx())
                )
            }
        }

        // 4. 48 Caustic Floating Dust Motes (gleam ONLY inside the beam cone)
        dustMotes.forEach { m ->
            val my = ((m.ySeed - clock * m.speed) % 1f + 1f) % 1f * h
            val mx = m.xSeed * w + sin(clock * 6.28f * 2f + m.drift) * 18f + tiltRoll * 14f
            val distY = emitterY - my
            var moteAlpha = 0.03f
            if (powerAnim > 0.05f && distY > 0f && distY < beamReach) {
                val normY = distY / beamReach
                val allowedHalfW = topHalfWidth * normY + 14.dp.toPx()
                val offX = abs(mx - emitterX)
                if (offX < allowedHalfW) {
                    val lit = (1f - offX / allowedHalfW) * (1f - normY * 0.65f)
                    moteAlpha = (0.08f + lit * powerAnim * (0.65f + shimmer * 0.3f)).coerceIn(0f, 0.95f)
                }
            }
            if (moteAlpha > 0.04f) {
                drawCircle(
                    color = if (moteAlpha > 0.2f) Color.White.copy(alpha = moteAlpha) else baseBeamColor.copy(alpha = moteAlpha),
                    radius = m.radius.dp.toPx() * (0.75f + moteAlpha * 0.55f),
                    center = Offset(mx, my)
                )
            }
        }

        // 5. Gesture Shockwave Ripple Rings
        val sw = shockwave.value
        if (sw < 0.99f) {
            repeat(2) { idx ->
                val phase = (sw - idx * 0.14f).coerceIn(0f, 1f)
                if (phase > 0f) {
                    drawCircle(
                        color = baseBeamColor.copy(alpha = (1f - phase) * 0.55f),
                        radius = 46.dp.toPx() + phase * w * 0.62f,
                        center = Offset(emitterX, emitterY),
                        style = Stroke(width = (2.4f - phase * 1.8f).dp.toPx())
                    )
                }
            }
        }

        // 6. 60-Tick Precision Rotary Dial Around the Emitter Bezel
        val dialR = 64.dp.toPx()
        val litTicks = (torch.brightness * 60f).toInt()
        for (i in 0 until 60) {
            val angleDeg = 135f + i * (270f / 59f)
            val rad = Math.toRadians(angleDeg.toDouble())
            val isMajor = i % 5 == 0
            val activeTick = torch.isOn && i <= litTicks
            val tickLen = if (isMajor) 10.dp.toPx() else 5.5.dp.toPx()
            val start = Offset(
                emitterX + (cos(rad) * dialR).toFloat(),
                emitterY + (sin(rad) * dialR).toFloat()
            )
            val end = Offset(
                emitterX + (cos(rad) * (dialR + tickLen)).toFloat(),
                emitterY + (sin(rad) * (dialR + tickLen)).toFloat()
            )
            drawLine(
                color = when {
                    activeTick -> if (i > 48) LumenColors.SafetyOrange else baseBeamColor
                    isMajor -> Color.White.copy(alpha = 0.24f)
                    else -> Color.White.copy(alpha = 0.09f)
                },
                start = start,
                end = end,
                strokeWidth = if (isMajor) 1.8.dp.toPx() else 1.1.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // 7. Machined Hardware Torch Emitter Core (Anodized Aluminum Bezel)
        val bezelR = 48.dp.toPx()
        drawCircle(
            color = Color(0xFF14171F),
            radius = bezelR + 4.dp.toPx(),
            center = Offset(emitterX, emitterY)
        )
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.28f),
                    Color.White.copy(alpha = 0.04f),
                    baseBeamColor.copy(alpha = 0.16f + powerAnim * 0.45f)
                ),
                start = Offset(emitterX - bezelR, emitterY - bezelR),
                end = Offset(emitterX + bezelR, emitterY + bezelR)
            ),
            radius = bezelR + 4.dp.toPx(),
            center = Offset(emitterX, emitterY),
            style = Stroke(1.6.dp.toPx())
        )
        // Inner glowing LED die
        drawCircle(
            brush = Brush.radialGradient(
                colors = if (powerAnim > 0.02f) listOf(
                    Color.White,
                    baseBeamColor,
                    baseBeamColor.copy(alpha = 0.45f)
                ) else listOf(
                    Color(0xFF282C38),
                    Color(0xFF151821),
                    Color(0xFF0C0E14)
                ),
                center = Offset(emitterX, emitterY - (tiltPitch * 6f).coerceIn(-6f, 6f)),
                radius = bezelR * 0.85f
            ),
            radius = bezelR * 0.78f,
            center = Offset(emitterX, emitterY)
        )
        // Micro LED emitter crosshair
        val crossR = 11.dp.toPx()
        val crossColor = if (powerAnim > 0.05f) Color(0xFF090A0D).copy(alpha = 0.35f) else LumenColors.SafetyOrange
        drawLine(crossColor, Offset(emitterX - crossR, emitterY), Offset(emitterX + crossR, emitterY), 1.4.dp.toPx())
        drawLine(crossColor, Offset(emitterX, emitterY - crossR), Offset(emitterX, emitterY + crossR), 1.4.dp.toPx())
        drawCircle(
            color = if (torch.isOn) LumenColors.SafetyOrange else Color(0xFF3E4452),
            radius = 3.2.dp.toPx(),
            center = Offset(emitterX, emitterY + bezelR * 0.46f)
        )

        // Subtle horizon reticle guide lines
        val guideAlpha = 0.14f + sqrt(powerAnim.coerceAtLeast(0f)) * 0.16f
        drawLine(
            color = Color.White.copy(alpha = guideAlpha),
            start = Offset(24.dp.toPx(), emitterY),
            end = Offset(emitterX - dialR - 18.dp.toPx(), emitterY),
            strokeWidth = 1.dp.toPx()
        )
        drawLine(
            color = Color.White.copy(alpha = guideAlpha),
            start = Offset(emitterX + dialR + 18.dp.toPx(), emitterY),
            end = Offset(w - 24.dp.toPx(), emitterY),
            strokeWidth = 1.dp.toPx()
        )
    }
}
