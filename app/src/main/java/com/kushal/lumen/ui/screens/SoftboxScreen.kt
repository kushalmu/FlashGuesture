package com.kushal.lumen.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kushal.lumen.data.GestureCatalog
import com.kushal.lumen.data.TorchState
import com.kushal.lumen.ui.theme.FieldTheme
import com.kushal.lumen.ui.theme.NDotFont
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Softbox Studio Fill — Redesigned after the 1Zpresso X-Ultra brushed-aluminum grinder dial.
 * - Zero Modifier.blur() or Modifier.shadow() passes so dragging the drum is pure 120 FPS!
 * - Placed cleanly inside Column(weight(1f)) above FloatingNavDock so the bottom gel selector NEVER overlaps.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoftboxScreen(
    torch: TorchState,
    onClickIndexChange: (Int) -> Unit,
    onSelectPreset: (Int) -> Unit,
    onToggleFullscreen: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var showPresets by remember { mutableStateOf(false) }
    var dragVelocity by remember { mutableFloatStateOf(0f) }
    var accumDrag by remember { mutableFloatStateOf(0f) }

    val preset = GestureCatalog.softboxPresets.getOrElse(torch.softboxPresetIndex) {
        GestureCatalog.softboxPresets.first()
    }
    val glowColor by animateColorAsState(Color(preset.colorHex), label = "sb_col")

    if (torch.softboxActive) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(glowColor.copy(alpha = torch.softboxBrightness.coerceIn(0.15f, 1f)))
                .clickable { onToggleFullscreen(false) },
            contentAlignment = Alignment.BottomCenter
        ) {
            Text(
                text = "${preset.name.uppercase()} • ${(torch.softboxBrightness * 100).roundToInt()}% • TAP TO EXIT",
                color = if (preset.colorHex == 0xFFE62020L) Color.White.copy(alpha = 0.78f) else Color.Black.copy(alpha = 0.48f),
                fontFamily = NDotFont,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                modifier = Modifier.padding(bottom = 44.dp)
            )
        }
        return
    }

    val click = torch.softboxClickIndex.coerceIn(0, 100)
    val dPreset = torch.softboxPresetIndex + 1
    val dPower = (torch.softboxBrightness * 9f).roundToInt().coerceIn(1, 9)
    val dFine = click % 10

    val smoothClick by animateFloatAsState(
        targetValue = click.toFloat(),
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
        label = "drum_scroll"
    )
    val fineAlpha by animateFloatAsState(
        targetValue = if (abs(dragVelocity) > 2f) 0.55f else 1f,
        label = "fine_alpha"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFFECEEEF), Color(0xFFF4F5F6), Color(0xFFE7E9EC)))
            )
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // 1. Top Bar (× reset left, Softbox center, black ✓ fullscreen ignite right)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(1.dp, FieldTheme.Border, CircleShape)
                    .clickable { onClickIndexChange(42) },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Close, "Reset", tint = FieldTheme.Ink, modifier = Modifier.size(18.dp))
            }

            Text("Softbox", color = FieldTheme.Ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(FieldTheme.Ink)
                    .clickable { onToggleFullscreen(true) },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Check, "Ignite Softbox", tint = Color.White, modifier = Modifier.size(19.dp))
            }
        }

        // 2. Giant Segmented Drum Readout
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .padding(bottom = 10.dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(glowColor)
                    .border(2.dp, Color.White, CircleShape)
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SegmentedDigit("$dPreset", "gel", alpha = 1f)
                DotSep()
                SegmentedDigit("$dPower", "level", alpha = 1f)
                DotSep()
                SegmentedDigit("$dFine", "click", alpha = fineAlpha)
            }
            Text(
                text = "${preset.name.uppercase()} • ${(torch.softboxBrightness * 100).roundToInt()}% OUTPUT",
                color = FieldTheme.TextMuted,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        // 3. Machined Brushed-Aluminum Rotary Cylinder Drum
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(158.dp)
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragEnd = { dragVelocity = 0f; accumDrag = 0f },
                            onDragCancel = { dragVelocity = 0f; accumDrag = 0f }
                        ) { change, dragAmount ->
                            change.consume()
                            dragVelocity = dragAmount
                            accumDrag += dragAmount
                            val stepPx = 18f
                            if (abs(accumDrag) >= stepPx) {
                                val deltaClicks = (-accumDrag / stepPx).toInt()
                                accumDrag += deltaClicks * stepPx
                                onClickIndexChange(click + deltaClicks)
                            }
                        }
                    },
                contentAlignment = Alignment.TopCenter
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val cylW = w * 0.88f
                    val left = (w - cylW) / 2f
                    val collarTop = 8.dp.toPx()
                    val knurlH = 24.dp.toPx()
                    val dialH = 48.dp.toPx()
                    val neckTop = collarTop + knurlH + dialH

                    val metalBrush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFF9EA4AC),
                            Color(0xFFD5D9DE),
                            Color(0xFFF3F4F6),
                            Color(0xFFC8CDD4),
                            Color(0xFFA7ADB6),
                            Color(0xFF8C929B)
                        ),
                        startX = left,
                        endX = left + cylW
                    )

                    val shaftW = cylW * 0.90f
                    val shaftLeft = (w - shaftW) / 2f
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xFFB5BAC2), Color(0xFFD7DBE0), Color(0x00ECEEEF)),
                            startY = neckTop,
                            endY = size.height
                        ),
                        topLeft = Offset(shaftLeft, neckTop),
                        size = Size(shaftW, size.height - neckTop)
                    )
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0x45000000), Color(0x00000000)),
                            startY = neckTop,
                            endY = neckTop + 14.dp.toPx()
                        ),
                        topLeft = Offset(shaftLeft, neckTop),
                        size = Size(shaftW, 14.dp.toPx())
                    )

                    drawRect(brush = metalBrush, topLeft = Offset(left, collarTop), size = Size(cylW, knurlH))
                    val grooveSpacing = 7.dp.toPx()
                    val scrollPx = smoothClick * 10.dp.toPx()
                    var gx = left + ((grooveSpacing - (scrollPx % grooveSpacing)) % grooveSpacing)
                    while (gx < left + cylW) {
                        val edgeFade = 1f - abs((gx - w / 2f) / (cylW / 2f)) * 0.55f
                        drawLine(
                            color = Color(0xFF5A6068).copy(alpha = 0.42f * edgeFade),
                            start = Offset(gx, collarTop + 2.dp.toPx()),
                            end = Offset(gx, collarTop + knurlH - 2.dp.toPx()),
                            strokeWidth = 1.1.dp.toPx()
                        )
                        gx += grooveSpacing
                    }

                    drawRect(brush = metalBrush, topLeft = Offset(left, collarTop + knurlH), size = Size(cylW, dialH))
                    drawLine(Color(0x55FFFFFF), Offset(left, collarTop + knurlH), Offset(left + cylW, collarTop + knurlH), 1.2.dp.toPx())
                    drawLine(Color(0x38000000), Offset(left, neckTop), Offset(left + cylW, neckTop), 1.5.dp.toPx())

                    val tickStep = 14.dp.toPx()
                    val baseOffset = -smoothClick * tickStep
                    val center = w / 2f
                    for (t in 0..100) {
                        val tx = center + baseOffset + t * tickStep
                        if (tx < left + 6.dp.toPx() || tx > left + cylW - 6.dp.toPx()) continue
                        val distNorm = abs(tx - center) / (cylW / 2f)
                        val alpha = (1f - distNorm * 0.72f).coerceIn(0.15f, 1f)
                        val isMajor = t % 10 == 0
                        val isMid = t % 5 == 0
                        val tickH = when {
                            isMajor -> 26.dp.toPx()
                            isMid -> 19.dp.toPx()
                            else -> 12.dp.toPx()
                        }
                        drawLine(
                            color = Color(0xFF1A1B1E).copy(alpha = if (isMajor) alpha else alpha * 0.65f),
                            start = Offset(tx, neckTop - tickH),
                            end = Offset(tx, neckTop - 3.dp.toPx()),
                            strokeWidth = if (isMajor) 2.2.dp.toPx() else 1.2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    drawLine(
                        color = FieldTheme.Ink,
                        start = Offset(center, neckTop + 9.dp.toPx()),
                        end = Offset(center, neckTop + 23.dp.toPx()),
                        strokeWidth = 3.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
                StepCircle(icon = Icons.Rounded.Remove, desc = "Decrease", onClick = { onClickIndexChange(click - 1) })
                StepCircle(icon = Icons.Rounded.Add, desc = "Increase", onClick = { onClickIndexChange(click + 1) })
            }
        }

        // 4. Bottom Gel Selector Pill (sits cleanly ABOVE FloatingNavDock!)
        Row(
            modifier = Modifier
                .testTag("softbox_preset_pill")
                .clip(RoundedCornerShape(24.dp))
                .background(Color.White)
                .border(1.dp, FieldTheme.Border, RoundedCornerShape(24.dp))
                .clickable { showPresets = true }
                .padding(horizontal = 18.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Rounded.WbSunny, null, tint = FieldTheme.Ink, modifier = Modifier.size(16.dp))
            Text("${preset.name} • ${preset.code}", color = FieldTheme.Ink, fontWeight = FontWeight.Medium, fontSize = 13.sp)
            Icon(Icons.Rounded.UnfoldMore, null, tint = FieldTheme.TextMuted, modifier = Modifier.size(16.dp))
        }
    }

    if (showPresets) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showPresets = false },
            sheetState = sheetState,
            containerColor = Color.White,
            dragHandle = null
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("SOFTBOX GELS", color = FieldTheme.TextMuted, fontFamily = NDotFont, fontSize = 10.sp)
                Text("Select color temperature", color = FieldTheme.Ink, fontWeight = FontWeight.Bold, fontSize = 20.sp, modifier = Modifier.padding(bottom = 6.dp))
                GestureCatalog.softboxPresets.forEachIndexed { idx, item ->
                    val sel = idx == torch.softboxPresetIndex
                    val c = Color(item.colorHex)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (sel) FieldTheme.Ink else FieldTheme.Background)
                            .clickable {
                                onSelectPreset(idx)
                                onClickIndexChange(idx * 17 + 8)
                                showPresets = false
                            }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(Modifier.size(26.dp).clip(CircleShape).background(c).border(1.dp, FieldTheme.Border, CircleShape))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.name, color = if (sel) Color.White else FieldTheme.Ink, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                            Text(item.description, color = if (sel) Color.White.copy(alpha = 0.7f) else FieldTheme.TextSecondary, fontSize = 11.sp)
                        }
                        Text(item.code, color = if (sel) Color.White else FieldTheme.TextMuted, fontFamily = NDotFont, fontSize = 10.sp)
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun SegmentedDigit(digit: String, caption: String, alpha: Float) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = digit,
            color = FieldTheme.Ink,
            fontFamily = NDotFont,
            fontWeight = FontWeight.Bold,
            fontSize = 50.sp,
            modifier = Modifier.graphicsLayer { this.alpha = alpha }
        )
        Text(caption, color = FieldTheme.TextMuted, fontSize = 11.sp, modifier = Modifier.padding(top = 2.dp))
    }
}

@Composable
private fun DotSep() {
    Box(modifier = Modifier.padding(bottom = 14.dp).size(7.dp).clip(CircleShape).background(Color(0xFFB5B8BE)))
}

@Composable
private fun StepCircle(icon: androidx.compose.ui.graphics.vector.ImageVector, desc: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(CircleShape)
            .background(Color.White)
            .border(1.dp, FieldTheme.Border, CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, desc, tint = FieldTheme.Ink, modifier = Modifier.size(20.dp))
    }
}
