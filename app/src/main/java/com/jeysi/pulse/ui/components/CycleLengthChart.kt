package com.jeysi.pulse.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeysi.pulse.data.local.entity.PeriodLogEntity
import com.yourpackage.pulse.ui.theme.PulsePink
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

data class CompletedCycle(
    val cycleIndex: Int,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val lengthDays: Int
)

@Composable
fun CycleLengthChart(
    periodLogs: List<PeriodLogEntity>,
    modifier: Modifier = Modifier
) {
    val dateFormatter = remember { DateTimeFormatter.ISO_LOCAL_DATE }
    val displayFormatter = remember { DateTimeFormatter.ofPattern("MMM d") }

    val completedCycles = remember(periodLogs) {
        val parsed = periodLogs.mapNotNull { log ->
            try {
                LocalDate.parse(log.startDate, dateFormatter)
            } catch (_: Exception) {
                null
            }
        }.sorted()

        val list = mutableListOf<CompletedCycle>()
        for (i in 0 until parsed.size - 1) {
            val start = parsed[i]
            val nextStart = parsed[i + 1]
            val length = ChronoUnit.DAYS.between(start, nextStart).toInt()
            if (length > 0) {
                list.add(
                    CompletedCycle(
                        cycleIndex = i + 1,
                        startDate = start,
                        endDate = nextStart.minusDays(1),
                        lengthDays = length
                    )
                )
            }
        }
        list.takeLast(8)
    }

    val cardShape = RoundedCornerShape(20.dp)
    val chartDescription = "Cycle length history chart with ${completedCycles.size} completed cycles."

    Card(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = chartDescription },
        shape = cardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = "Cycle Length History",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (completedCycles.size < 2) {
                Text(
                    text = "At least 2 logged periods required to generate a cycle length chart.",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                var selectedIndex by remember(completedCycles) { mutableStateOf<Int?>(completedCycles.lastIndex) }
                val animProgress = remember { Animatable(0f) }

                LaunchedEffect(completedCycles) {
                    animProgress.snapTo(0f)
                    animProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing)
                    )
                }

                val avgLength = remember(completedCycles) {
                    completedCycles.map { it.lengthDays }.average()
                }

                val maxVal = remember(completedCycles) {
                    (completedCycles.maxOf { it.lengthDays } + 4).coerceAtLeast(35)
                }

                val primaryColor = PulsePink
                val unselectedBarColor = PulsePink.copy(alpha = 0.45f)
                val gridLineColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)

                // Tooltip / Selection Detail
                val selectedCycle = selectedIndex?.let { completedCycles.getOrNull(it) }
                if (selectedCycle != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Cycle #${selectedCycle.cycleIndex}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${selectedCycle.startDate.format(displayFormatter)} – ${selectedCycle.endDate.format(displayFormatter)}",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = "${selectedCycle.lengthDays} Days",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = PulsePink
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .pointerInput(completedCycles) {
                                detectTapGestures { offset ->
                                    val count = completedCycles.size
                                    val paddingLeft = 32.dp.toPx()
                                    val paddingRight = 16.dp.toPx()
                                    val availableWidth = size.width - paddingLeft - paddingRight
                                    val stepX = availableWidth / count

                                    val tappedIndex = ((offset.x - paddingLeft) / stepX).toInt()
                                    if (tappedIndex in 0 until count) {
                                        selectedIndex = tappedIndex
                                    }
                                }
                            }
                    ) {
                        val canvasWidth = size.width
                        val canvasHeight = size.height

                        val paddingLeft = 32.dp.toPx()
                        val paddingRight = 16.dp.toPx()
                        val paddingTop = 20.dp.toPx()
                        val paddingBottom = 30.dp.toPx()

                        val chartWidth = canvasWidth - paddingLeft - paddingRight
                        val chartHeight = canvasHeight - paddingTop - paddingBottom

                        val count = completedCycles.size
                        val stepX = chartWidth / count
                        val barWidth = (stepX * 0.55f).coerceAtMost(36.dp.toPx())

                        // Draw Average Dashed Line
                        val avgY = paddingTop + chartHeight * (1f - (avgLength.toFloat() / maxVal.toFloat()))
                        drawLine(
                            color = gridLineColor,
                            start = Offset(paddingLeft, avgY),
                            end = Offset(canvasWidth - paddingRight, avgY),
                            strokeWidth = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                        )

                        // Draw Bars
                        completedCycles.forEachIndexed { i, cycle ->
                            val isSelected = selectedIndex == i
                            val barHeightTarget = (cycle.lengthDays.toFloat() / maxVal.toFloat()) * chartHeight
                            val animatedBarHeight = barHeightTarget * animProgress.value

                            val centerX = paddingLeft + i * stepX + stepX / 2f
                            val left = centerX - barWidth / 2f
                            val top = paddingTop + (chartHeight - animatedBarHeight)

                            // Bar shape
                            drawRoundRect(
                                color = if (isSelected) primaryColor else unselectedBarColor,
                                topLeft = Offset(left, top),
                                size = Size(barWidth, animatedBarHeight),
                                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Avg: ${avgLength.roundToInt()} days",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Tap a bar for details",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
