package com.jeysi.pulse.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeysi.pulse.domain.CyclePhase
import com.jeysi.pulse.domain.PhaseStats
import com.yourpackage.pulse.ui.theme.PULSETheme
import com.yourpackage.pulse.ui.theme.PulsePink

private val MenstrualPhaseColor = PulsePink
private val FollicularPhaseColor = Color(0xFFF497AD)
private val OvulationPhaseColor = Color(0xFFF6B089)
private val LutealPhaseColor = Color(0xFF9C6B9E)

internal fun phaseColor(phase: CyclePhase): Color = when (phase) {
    CyclePhase.MENSTRUAL -> MenstrualPhaseColor
    CyclePhase.FOLLICULAR -> FollicularPhaseColor
    CyclePhase.OVULATION -> OvulationPhaseColor
    CyclePhase.LUTEAL -> LutealPhaseColor
}

private data class PhaseChartNode(
    val index: Int,
    val phase: CyclePhase,
    val color: Color,
    val isLogged: Boolean,
    val point: Offset
)

@Composable
fun EnergyPhaseChart(
    phaseStats: List<PhaseStats>,
    modifier: Modifier = Modifier
) {
    val cardShape = RoundedCornerShape(20.dp)

    val hasEnergyData = remember(phaseStats) {
        phaseStats.any { it.averageEnergy > 0 }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                contentDescription =
                    "Phase energy wave chart across menstrual, follicular, ovulation, and luteal phases."
            },
        shape = cardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = "Phase Energy Wave",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (!hasEnergyData) {
                Text(
                    text = "Log daily energy levels during your cycle to visualize your energy wave across phases.",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val phases = remember {
                    listOf(
                        CyclePhase.MENSTRUAL,
                        CyclePhase.FOLLICULAR,
                        CyclePhase.OVULATION,
                        CyclePhase.LUTEAL
                    )
                }

                val initialPhaseIndex = remember(phaseStats) {
                    phases.indexOfFirst { phase ->
                        phaseStats.any { it.phase == phase && it.averageEnergy > 0 }
                    }.coerceAtLeast(0)
                }
                var selectedPhaseIndex by remember(phaseStats) { mutableIntStateOf(initialPhaseIndex) }
                val isInspectionMode = LocalInspectionMode.current
                val animProgress = remember { Animatable(if (isInspectionMode) 1f else 0f) }

                LaunchedEffect(phaseStats) {
                    if (!isInspectionMode) {
                        animProgress.snapTo(0f)
                        animProgress.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing)
                        )
                    }
                }

                val activePhase = phases[selectedPhaseIndex]
                val activeColor = phaseColor(activePhase)
                val currentStat = phaseStats.find { it.phase == activePhase }
                val isCurrentLogged = currentStat != null && currentStat.averageEnergy > 0
                val locale = LocalConfiguration.current.locales[0]

                // Selected Phase Details Summary Card
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = activeColor.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, activeColor.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activePhase.displayName,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = activeColor
                            )
                            if (isCurrentLogged && currentStat.topSymptom != null) {
                                Text(
                                    text = "Top Symptom: ${currentStat.topSymptom}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Text(
                            text = if (isCurrentLogged) {
                                String.format(locale, "%.1f / 5", currentStat.averageEnergy)
                            } else {
                                "No logs yet"
                            },
                            fontSize = if (isCurrentLogged) 16.sp else 13.sp,
                            fontWeight = if (isCurrentLogged) FontWeight.Bold else FontWeight.Medium,
                            color = if (isCurrentLogged) activeColor else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                val centerDotColor = MaterialTheme.colorScheme.surface
                val gridLineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                val yAxisLabelColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                val textMeasurer = rememberTextMeasurer()
                val yAxisTextStyle = remember(yAxisLabelColor) {
                    TextStyle(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = yAxisLabelColor
                    )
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
                            .pointerInput(phaseStats) {
                                detectTapGestures { offset ->
                                    val paddingLeft = 36.dp.toPx()
                                    val paddingRight = 24.dp.toPx()
                                    val availableWidth = size.width - paddingLeft - paddingRight
                                    val stepX = availableWidth / 3f

                                    val nearestIndex = ((offset.x - paddingLeft + stepX / 2f) / stepX)
                                        .toInt()
                                        .coerceIn(0, 3)

                                    selectedPhaseIndex = nearestIndex
                                }
                            }
                    ) {
                        val canvasWidth = size.width
                        val canvasHeight = size.height

                        val paddingLeft = 36.dp.toPx()
                        val paddingRight = 24.dp.toPx()
                        val paddingTop = 20.dp.toPx()
                        val paddingBottom = 20.dp.toPx()
                        val gridStartX = 20.dp.toPx()
                        val gridEndX = canvasWidth - 8.dp.toPx()

                        val chartWidth = canvasWidth - paddingLeft - paddingRight
                        val chartHeight = canvasHeight - paddingTop - paddingBottom

                        // Subtle horizontal gridlines + muted 1, 3, 5 Y-axis labels
                        val yLevels = listOf(1, 3, 5)
                        yLevels.forEach { level ->
                            val y = paddingTop + chartHeight * (1f - ((level - 1f) / 4f))
                            drawLine(
                                color = gridLineColor,
                                start = Offset(gridStartX, y),
                                end = Offset(gridEndX, y),
                                strokeWidth = 1.dp.toPx()
                            )
                            val measured = textMeasurer.measure(
                                text = level.toString(),
                                style = yAxisTextStyle
                            )
                            drawText(
                                textLayoutResult = measured,
                                topLeft = Offset(
                                    x = (gridStartX - measured.size.width - 6.dp.toPx()).coerceAtLeast(0f),
                                    y = y - measured.size.height / 2f
                                )
                            )
                        }

                        val baselineY = paddingTop + chartHeight
                        val nodes = phases.mapIndexed { i, phase ->
                            val stat = phaseStats.find { it.phase == phase }
                            val isLogged = stat != null && stat.averageEnergy > 0
                            val px = paddingLeft + i * (chartWidth / 3f)
                            val py = if (isLogged) {
                                val energy = stat.averageEnergy.toFloat()
                                val targetPy = paddingTop + chartHeight * (1f - ((energy - 1f) / 4f).coerceIn(0f, 1f))
                                baselineY - (baselineY - targetPy) * animProgress.value
                            } else {
                                baselineY
                            }
                            PhaseChartNode(
                                index = i,
                                phase = phase,
                                color = phaseColor(phase),
                                isLogged = isLogged,
                                point = Offset(px, py)
                            )
                        }

                        // Group contiguous logged phases so curves & fills appear ONLY across logged segments
                        val loggedRuns = mutableListOf<List<PhaseChartNode>>()
                        var currentRun = mutableListOf<PhaseChartNode>()
                        nodes.forEach { node ->
                            if (node.isLogged) {
                                currentRun.add(node)
                            } else if (currentRun.isNotEmpty()) {
                                loggedRuns.add(currentRun)
                                currentRun = mutableListOf()
                            }
                        }
                        if (currentRun.isNotEmpty()) {
                            loggedRuns.add(currentRun)
                        }

                        loggedRuns.forEach { run ->
                            if (run.size >= 2) {
                                val runPath = Path().apply {
                                    moveTo(run[0].point.x, run[0].point.y)
                                    for (i in 0 until run.size - 1) {
                                        val p0 = run[i].point
                                        val p1 = run[i + 1].point
                                        val controlX1 = p0.x + (p1.x - p0.x) / 2f
                                        val controlY1 = p0.y
                                        val controlX2 = p0.x + (p1.x - p0.x) / 2f
                                        val controlY2 = p1.y
                                        cubicTo(controlX1, controlY1, controlX2, controlY2, p1.x, p1.y)
                                    }
                                }

                                val fillPath = Path().apply {
                                    addPath(runPath)
                                    lineTo(run.last().point.x, baselineY)
                                    lineTo(run.first().point.x, baselineY)
                                    close()
                                }

                                drawPath(
                                    path = fillPath,
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            run.first().color.copy(alpha = 0.28f),
                                            Color.Transparent
                                        ),
                                        startY = paddingTop,
                                        endY = baselineY
                                    )
                                )

                                drawPath(
                                    path = runPath,
                                    brush = Brush.horizontalGradient(
                                        colors = run.map { it.color },
                                        startX = run.first().point.x,
                                        endX = run.last().point.x
                                    ),
                                    style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                        }

                        // Draw Dots: solid for logged phases, hollow outlined for unlogged phases
                        nodes.forEach { node ->
                            val isSelected = selectedPhaseIndex == node.index
                            if (node.isLogged) {
                                if (isSelected) {
                                    drawCircle(
                                        color = node.color.copy(alpha = 0.28f),
                                        radius = 12.dp.toPx(),
                                        center = node.point
                                    )
                                    drawCircle(
                                        color = node.color,
                                        radius = 7.dp.toPx(),
                                        center = node.point
                                    )
                                    drawCircle(
                                        color = centerDotColor,
                                        radius = 3.dp.toPx(),
                                        center = node.point
                                    )
                                } else {
                                    drawCircle(
                                        color = node.color,
                                        radius = 5.dp.toPx(),
                                        center = node.point
                                    )
                                }
                            } else {
                                if (isSelected) {
                                    drawCircle(
                                        color = node.color.copy(alpha = 0.20f),
                                        radius = 11.dp.toPx(),
                                        center = node.point
                                    )
                                }
                                drawCircle(
                                    color = centerDotColor,
                                    radius = if (isSelected) 6.dp.toPx() else 5.dp.toPx(),
                                    center = node.point
                                )
                                drawCircle(
                                    color = if (isSelected) node.color else node.color.copy(alpha = 0.55f),
                                    radius = if (isSelected) 6.dp.toPx() else 5.dp.toPx(),
                                    center = node.point,
                                    style = Stroke(width = 2.dp.toPx())
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Phase X-axis Labels
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val phaseLabels = listOf("Menstrual", "Follicular", "Ovulation", "Luteal")
                    phaseLabels.forEachIndexed { i, label ->
                        val phase = phases[i]
                        val color = phaseColor(phase)
                        val isSelected = selectedPhaseIndex == i
                        val isLogged = phaseStats.any { it.phase == phase && it.averageEnergy > 0 }
                        Text(
                            text = label,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = when {
                                isSelected -> color
                                isLogged -> color.copy(alpha = 0.8f)
                                else -> color.copy(alpha = 0.55f)
                            },
                            modifier = Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                selectedPhaseIndex = i
                            }
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun EnergyPhaseChartPartialPreview() {
    PULSETheme {
        EnergyPhaseChart(
            phaseStats = listOf(
                PhaseStats(CyclePhase.MENSTRUAL, 2.5, "Cramps"),
                PhaseStats(CyclePhase.FOLLICULAR, 4.3, "Clear skin"),
                PhaseStats(CyclePhase.OVULATION, 0.0, null),
                PhaseStats(CyclePhase.LUTEAL, 0.0, null)
            ),
            modifier = Modifier.padding(16.dp)
        )
    }
}
