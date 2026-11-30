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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeysi.pulse.domain.CyclePhase
import com.jeysi.pulse.domain.PhaseStats
import com.yourpackage.pulse.ui.theme.PulsePink
import com.yourpackage.pulse.ui.theme.SurfaceWhite
import java.util.Locale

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
            .semantics { contentDescription = "Phase energy wave chart across menstrual, follicular, ovulation, and luteal phases." },
        shape = cardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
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
                var selectedPhaseIndex by remember(phaseStats) { mutableIntStateOf(0) }
                val animProgress = remember { Animatable(0f) }

                LaunchedEffect(phaseStats) {
                    animProgress.snapTo(0f)
                    animProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing)
                    )
                }

                val phases = remember {
                    listOf(
                        CyclePhase.MENSTRUAL,
                        CyclePhase.FOLLICULAR,
                        CyclePhase.OVULATION,
                        CyclePhase.LUTEAL
                    )
                }

                val currentStat = phaseStats.find { it.phase == phases.getOrNull(selectedPhaseIndex) }

                val locale = LocalConfiguration.current.locales[0]

                // Selected Phase Details Tooltip
                if (currentStat != null) {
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
                                    text = currentStat.phase.displayName,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (currentStat.topSymptom != null) {
                                    Text(
                                        text = "Top Symptom: ${currentStat.topSymptom}",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (currentStat.averageEnergy > 0) {
                                        String.format(locale, "%.1f / 5.0", currentStat.averageEnergy)
                                    } else "No logs",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PulsePink
                                )
                            }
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
                            .pointerInput(phaseStats) {
                                detectTapGestures { offset ->
                                    val paddingX = 36.dp.toPx()
                                    val availableWidth = size.width - 2 * paddingX
                                    val stepX = availableWidth / 3f

                                    val nearestIndex = ((offset.x - paddingX + stepX / 2f) / stepX)
                                        .toInt()
                                        .coerceIn(0, 3)

                                    selectedPhaseIndex = nearestIndex
                                }
                            }
                    ) {
                        val canvasWidth = size.width
                        val canvasHeight = size.height

                        val paddingX = 36.dp.toPx()
                        val paddingTop = 24.dp.toPx()
                        val paddingBottom = 36.dp.toPx()

                        val chartWidth = canvasWidth - 2 * paddingX
                        val chartHeight = canvasHeight - paddingTop - paddingBottom

                        val points = phases.mapIndexed { i, phase ->
                            val stat = phaseStats.find { it.phase == phase }
                            val energy = if (stat != null && stat.averageEnergy > 0) {
                                stat.averageEnergy.toFloat()
                            } else {
                                2.5f
                            }

                            val px = paddingX + i * (chartWidth / 3f)
                            val targetPy = paddingTop + chartHeight * (1f - ((energy - 1f) / 4f).coerceIn(0f, 1f))
                            val animatedPy = (paddingTop + chartHeight) - (paddingTop + chartHeight - targetPy) * animProgress.value

                            Offset(px, animatedPy)
                        }

                        // Construct Smooth Cubic Path
                        val path = Path().apply {
                            moveTo(points[0].x, points[0].y)
                            for (i in 0 until points.size - 1) {
                                val p0 = points[i]
                                val p1 = points[i + 1]
                                val controlX1 = p0.x + (p1.x - p0.x) / 2f
                                val controlY1 = p0.y
                                val controlX2 = p0.x + (p1.x - p0.x) / 2f
                                val controlY2 = p1.y
                                cubicTo(controlX1, controlY1, controlX2, controlY2, p1.x, p1.y)
                            }
                        }

                        // Gradient Fill Path
                        val fillPath = Path().apply {
                            addPath(path)
                            lineTo(points.last().x, paddingTop + chartHeight)
                            lineTo(points.first().x, paddingTop + chartHeight)
                            close()
                        }

                        // Draw Gradient Fill
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(PulsePink.copy(alpha = 0.35f), Color.Transparent),
                                startY = paddingTop,
                                endY = paddingTop + chartHeight
                            )
                        )

                        // Draw Wave Line Stroke
                        drawPath(
                            path = path,
                            color = PulsePink,
                            style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                        )

                        // Draw Points & Selected Indicator
                        points.forEachIndexed { i, point ->
                            val isSelected = selectedPhaseIndex == i
                            if (isSelected) {
                                drawCircle(
                                    color = PulsePink.copy(alpha = 0.3f),
                                    radius = 12.dp.toPx(),
                                    center = point
                                )
                                drawCircle(
                                    color = PulsePink,
                                    radius = 7.dp.toPx(),
                                    center = point
                                )
                                drawCircle(
                                    color = SurfaceWhite,
                                    radius = 3.dp.toPx(),
                                    center = point
                                )
                            } else {
                                drawCircle(
                                    color = PulsePink.copy(alpha = 0.75f),
                                    radius = 5.dp.toPx(),
                                    center = point
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Phase X-axis Labels
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val phaseLabels = listOf("Menstrual", "Follicular", "Ovulation", "Luteal")
                    phaseLabels.forEachIndexed { i, label ->
                        val isSelected = selectedPhaseIndex == i
                        Text(
                            text = label,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) PulsePink else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
