package com.kushal.lumen.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kushal.lumen.data.CustomGesture
import com.kushal.lumen.data.GestureAction
import com.kushal.lumen.engine.CustomTemplateMatcher
import com.kushal.lumen.engine.ImuSample
import com.kushal.lumen.engine.LumenRuntime
import com.kushal.lumen.ui.components.CustomPathArt
import com.kushal.lumen.ui.theme.FieldTheme
import com.kushal.lumen.ui.theme.NDotFont
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.roundToInt

/**
 * Visual 3-Take Custom Gesture Recorder Sheet:
 * 1. Tap START for Take 1/3, Take 2/3, Take 3/3 (1.4s countdown ring + live motion trail)
 * 2. Averages all 3 takes into a 32-frame 6-axis IMU template
 * 3. Live Practice Test Ring lets you test-perform your gesture and watch Match % hit green before saving!
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CustomRecorderSheet(
    existingCount: Int,
    onSave: (CustomGesture) -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val livePath by LumenRuntime.gestures.liveRecordingPath.collectAsStateWithLifecycle()
    val practiceScore by LumenRuntime.gestures.practiceMatchScore.collectAsStateWithLifecycle()

    val takes = remember { mutableStateListOf<List<ImuSample>>() }
    var isRecording by remember { mutableStateOf(false) }
    var averagedCandidate by remember { mutableStateOf<CustomGesture?>(null) }
    var customName by remember { mutableStateOf("Custom #${existingCount + 1}") }
    var chosenAction by remember { mutableStateOf(GestureAction.TOGGLE) }
    val ringProgress = remember { Animatable(0f) }

    DisposableEffect(Unit) {
        onDispose {
            LumenRuntime.gestures.setPracticeTemplate(null)
            if (isRecording) LumenRuntime.gestures.finishRecordingTake()
        }
    }

    LaunchedEffect(averagedCandidate) {
        LumenRuntime.gestures.setPracticeTemplate(averagedCandidate)
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = FieldTheme.Surface,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (averagedCandidate == null) "RECORD 3 TAKES" else "PRACTICE & SAVE",
                    color = FieldTheme.SignalOrange,
                    fontFamily = NDotFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(FieldTheme.Background)
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Close, "Close", tint = FieldTheme.Ink, modifier = Modifier.size(16.dp))
                }
            }

            // 3-Take Progress Dots
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                for (i in 0 until 3) {
                    val done = i < takes.size
                    val current = i == takes.size && isRecording
                    val bg by animateColorAsState(
                        when {
                            done -> FieldTheme.SignalGreen
                            current -> FieldTheme.SignalOrange
                            else -> FieldTheme.SurfaceSubtle
                        },
                        label = "tk_$i"
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(bg.copy(alpha = if (done || current) 0.16f else 0.5f))
                            .border(1.dp, bg, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (done) Icon(Icons.Rounded.Check, null, tint = FieldTheme.SignalGreen, modifier = Modifier.size(13.dp))
                        Text(
                            text = "TAKE ${i + 1}",
                            color = if (done) FieldTheme.SignalGreen else if (current) FieldTheme.SignalOrange else FieldTheme.TextMuted,
                            fontFamily = NDotFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                    }
                }
            }

            val candidate = averagedCandidate
            if (candidate == null) {
                // Visual Recording Ring + Live Motion Trail Canvas
                Box(
                    modifier = Modifier.size(172.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            color = FieldTheme.SurfaceSubtle,
                            style = Stroke(width = 6.dp.toPx())
                        )
                        if (isRecording) {
                            drawArc(
                                color = FieldTheme.SignalOrange,
                                startAngle = -90f,
                                sweepAngle = ringProgress.value * 360f,
                                useCenter = false,
                                style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        if (livePath.size >= 2) {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val r = size.width * 0.3f
                            val p = Path()
                            livePath.forEachIndexed { idx, (px, py) ->
                                val x = cx + px * r
                                val y = cy + py * r
                                if (idx == 0) p.moveTo(x, y) else p.lineTo(x, y)
                            }
                            drawPath(p, FieldTheme.Ink, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                        }
                    }

                    if (!isRecording) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${takes.size}/3",
                                color = FieldTheme.Ink,
                                fontFamily = NDotFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 30.sp
                            )
                            Text("1.4s MOTION", color = FieldTheme.TextMuted, fontFamily = NDotFont, fontSize = 9.5.sp)
                        }
                    }
                }

                Button(
                    enabled = !isRecording,
                    onClick = {
                        scope.launch {
                            isRecording = true
                            LumenRuntime.haptics.tick()
                            LumenRuntime.gestures.startRecordingTake()
                            ringProgress.snapTo(0f)
                            ringProgress.animateTo(1f, tween(1400, easing = LinearEasing))
                            val captured = LumenRuntime.gestures.finishRecordingTake()
                            LumenRuntime.haptics.detent()
                            isRecording = false
                            takes.add(captured)
                            if (takes.size >= 3) {
                                val built = CustomTemplateMatcher.buildAveragedTemplate(takes.toList())
                                averagedCandidate = CustomGesture(
                                    id = UUID.randomUUID().toString().take(8),
                                    name = customName.trim().ifEmpty { "Custom #${existingCount + 1}" },
                                    template = built.template,
                                    pathPreview = built.pathPreview,
                                    minEnergy = built.minEnergy,
                                    enabled = false,
                                    action = chosenAction
                                )
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isRecording) FieldTheme.SignalOrange else FieldTheme.Ink,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(26.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    Icon(Icons.Rounded.FiberManualRecord, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(8.dp))
                    Text(
                        text = if (isRecording) "PERFORM GESTURE NOW..." else "START TAKE ${takes.size + 1}/3",
                        fontFamily = NDotFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp
                    )
                }
            } else {
                // Step 4: Live Practice Test Ring + Name + Action + Save!
                val matchAnim by animateFloatAsState(
                    practiceScore,
                    spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessHigh),
                    label = "pm"
                )
                val matched = matchAnim >= 0.68f
                val ringColor by animateColorAsState(
                    if (matched) FieldTheme.SignalGreen else FieldTheme.Ink,
                    label = "pmc"
                )

                Box(modifier = Modifier.size(156.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(FieldTheme.SurfaceSubtle, style = Stroke(7.dp.toPx()))
                        drawArc(
                            color = ringColor,
                            startAngle = -90f,
                            sweepAngle = matchAnim * 360f,
                            useCenter = false,
                            style = Stroke(7.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    CustomPathArt(
                        pathPreview = candidate.pathPreview,
                        accent = ringColor,
                        active = matched,
                        modifier = Modifier.size(76.dp)
                    )
                }

                Text(
                    text = if (matched) "MATCHED ${(matchAnim * 100).roundToInt()}% ✓" else "TRY IT NOW • ${(matchAnim * 100).roundToInt()}%",
                    color = if (matched) FieldTheme.SignalGreen else FieldTheme.TextSecondary,
                    fontFamily = NDotFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )

                // Compact Name Field
                BasicTextField(
                    value = customName,
                    onValueChange = { if (it.length <= 22) customName = it },
                    singleLine = true,
                    textStyle = TextStyle(color = FieldTheme.Ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(FieldTheme.Background)
                        .border(1.dp, FieldTheme.Border, RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 11.dp)
                )

                // Action Chips
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    listOf(
                        GestureAction.TOGGLE,
                        GestureAction.MAX_TURBO,
                        GestureAction.DIM_NIGHT,
                        GestureAction.FLASH_PULSE,
                        GestureAction.TRIGGER_SOS
                    ).forEach { act ->
                        val picked = chosenAction == act
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (picked) FieldTheme.Ink else FieldTheme.Background)
                                .border(1.dp, if (picked) FieldTheme.Ink else FieldTheme.Border, RoundedCornerShape(12.dp))
                                .clickable { chosenAction = act }
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Text(act.label, color = if (picked) Color.White else FieldTheme.TextSecondary, fontSize = 11.sp, fontWeight = if (picked) FontWeight.SemiBold else FontWeight.Normal)
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(FieldTheme.Background)
                            .border(1.dp, FieldTheme.Border, CircleShape)
                            .clickable {
                                takes.clear()
                                averagedCandidate = null
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Refresh, "Re-record", tint = FieldTheme.Ink, modifier = Modifier.size(20.dp))
                    }

                    Button(
                        onClick = {
                            onSave(
                                candidate.copy(
                                    name = customName.trim().ifEmpty { "Custom #${existingCount + 1}" },
                                    action = chosenAction
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = FieldTheme.Ink, contentColor = Color.White),
                        shape = RoundedCornerShape(25.dp),
                        modifier = Modifier.weight(1f).height(50.dp)
                    ) {
                        Text("SAVE GESTURE", fontFamily = NDotFont, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}
