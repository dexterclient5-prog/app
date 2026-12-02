package com.catfish.touchbooster.ui

import android.view.MotionEvent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.unit.dp
import kotlin.math.hypot
import kotlin.math.roundToInt

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun TouchTestCanvas(modifier: Modifier = Modifier) {
    val trail = remember { mutableStateListOf<Offset>() }
    var lastEventTimeMs by remember { mutableLongStateOf(0L) }
    var lastX by remember { mutableFloatStateOf(0f) }
    var lastY by remember { mutableFloatStateOf(0f) }
    var samplingHz by remember { mutableIntStateOf(0) }
    var peakSamplingHz by remember { mutableIntStateOf(0) }
    var swipeVelocityPxPerSec by remember { mutableIntStateOf(0) }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Touch Rate: ${samplingHz} Hz (Peak ${peakSamplingHz} Hz)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Swipe: ${swipeVelocityPxPerSec} px/s",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF10141C))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                .pointerInteropFilter { event ->
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            trail.clear()
                            trail.add(Offset(event.x, event.y))
                            lastEventTimeMs = event.eventTime
                            lastX = event.x
                            lastY = event.y
                            samplingHz = 0
                            swipeVelocityPxPerSec = 0
                        }

                        MotionEvent.ACTION_MOVE -> {
                            val historyCount = event.historySize
                            var prevTime = lastEventTimeMs
                            var prevX = lastX
                            var prevY = lastY

                            for (i in 0 until historyCount) {
                                val hx = event.getHistoricalX(i)
                                val hy = event.getHistoricalY(i)
                                val ht = event.getHistoricalEventTime(i)
                                trail.add(Offset(hx, hy))
                                val dt = (ht - prevTime).coerceAtLeast(1L)
                                val hz = (1000f / dt).roundToInt().coerceAtMost(1000)
                                val dist = hypot(hx - prevX, hy - prevY)
                                samplingHz = hz
                                if (hz > peakSamplingHz) peakSamplingHz = hz
                                swipeVelocityPxPerSec = ((dist / dt) * 1000f).roundToInt()
                                prevTime = ht
                                prevX = hx
                                prevY = hy
                            }

                            val dt = (event.eventTime - prevTime).coerceAtLeast(1L)
                            val hz = (1000f / dt).roundToInt().coerceAtMost(1000)
                            val dist = hypot(event.x - prevX, event.y - prevY)
                            samplingHz = hz
                            if (hz > peakSamplingHz) peakSamplingHz = hz
                            swipeVelocityPxPerSec = ((dist / dt) * 1000f).roundToInt()

                            trail.add(Offset(event.x, event.y))
                            if (trail.size > 140) {
                                trail.removeRange(0, trail.size - 140)
                            }
                            lastEventTimeMs = event.eventTime
                            lastX = event.x
                            lastY = event.y
                        }

                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                            lastEventTimeMs = 0L
                        }
                    }
                    true
                },
            contentAlignment = Alignment.Center
        ) {
            if (trail.isEmpty()) {
                Text(
                    text = "Swipe rapidly here to test touch sampling & drag speed",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF8B95A5)
                )
            }
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (trail.size > 1) {
                    val path = Path().apply {
                        moveTo(trail.first().x, trail.first().y)
                        for (i in 1 until trail.size) {
                            lineTo(trail[i].x, trail[i].y)
                        }
                    }
                    drawPath(
                        path = path,
                        color = Color(0xFF38BDF8),
                        style = Stroke(width = 6f, cap = StrokeCap.Round)
                    )
                }
            }
        }
    }
}
