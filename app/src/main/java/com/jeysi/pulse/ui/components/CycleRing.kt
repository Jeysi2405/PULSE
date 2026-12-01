package com.jeysi.pulse.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeysi.pulse.domain.CyclePhase
import com.jeysi.pulse.ui.viewmodel.PulseUiState
import com.yourpackage.pulse.ui.theme.PulsePink
import kotlin.math.cos
import kotlin.math.sin

private val MenstrualColor = PulsePink
private val FollicularColor = Color(0xFFF497AD)
private val OvulationColor = Color(0xFFF6B089)
private val LutealColor = Color(0xFF9C6B9E)

/** Target visible gap, in degrees, between the rounded ends of two neighbouring phase arcs. */
private const val VISIBLE_GAP_DEG = 5f

@Composable
fun CycleRing(
    uiState: PulseUiState,
    modifier: Modifier = Modifier,
    onRingClick: (() -> Unit)? = null
) {
    var showPhaseInfoSheet by remember { mutableStateOf(false) }

    val avgCycle = (uiState.cycleSummary.averageCycleLength ?: 28).coerceAtLeast(1)
    val avgPeriod = (uiState.cycleSummary.averagePeriodLength ?: 5).coerceAtLeast(1)
    val currentDay = uiState.cycleSummary.currentCycleDay ?: 1

    val ovulationDay = (avgCycle - 14).coerceAtLeast(avgPeriod + 2)

    val mDays = avgPeriod
    val fDays = ((ovulationDay - 1) - avgPeriod).coerceAtLeast(1)
    val oDays = 3
    val lDays = (avgCycle - (ovulationDay + 1)).coerceAtLeast(1)

    val totalDays = mDays + fDays + oDays + lDays

    val targetProgress = if (uiState.periodLogs.isEmpty()) 0f else {
        ((currentDay - 1).coerceAtLeast(0).toFloat() / avgCycle.toFloat()).coerceIn(0f, 1f)
    }

    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "CycleProgress"
    )

    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val surfaceColor = MaterialTheme.colorScheme.surface
    val activePhase = uiState.cycleSummary.currentPhase ?: CyclePhase.MENSTRUAL
    val activePhaseColor = when (activePhase) {
        CyclePhase.MENSTRUAL -> MenstrualColor
        CyclePhase.FOLLICULAR -> FollicularColor
        CyclePhase.OVULATION -> OvulationColor
        CyclePhase.LUTEAL -> LutealColor
    }

    val ringDescription = if (uiState.periodLogs.isEmpty()) {
        "Interactive cycle ring: No period logs recorded yet. Tap to record your cycle."
    } else {
        val cycleDayText = uiState.cycleSummary.currentCycleDay?.let { "Cycle day $it" } ?: "Cycle day 1"
        val phaseName = uiState.cycleSummary.currentPhase?.displayName ?: "Menstrual Phase"
        "Interactive cycle ring: $cycleDayText, $phaseName. Tap for phase explanation."
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(240.dp)
            .semantics { contentDescription = ringDescription }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (onRingClick != null) {
                    onRingClick()
                } else {
                    showPhaseInfoSheet = true
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 16.dp.toPx()
            val diameter = size.minDimension - strokeWidth
            val radius = diameter / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            val topLeft = Offset(center.x - radius, center.y - radius)
            val arcSize = Size(diameter, diameter)

            // Soft radial ambient glow behind the ring
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(activePhaseColor.copy(alpha = 0.18f), Color.Transparent),
                    center = center,
                    radius = size.minDimension / 2f
                ),
                radius = size.minDimension / 2f,
                center = center
            )

            if (uiState.periodLogs.isEmpty()) {
                // Dashed placeholder ring when no period logged
                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(
                        width = strokeWidth,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 16f))
                    )
                )
            } else {
                // Phase segment sizes, in degrees, measured from the 12 o'clock position.
                val mSweep = (mDays.toFloat() / totalDays) * 360f
                val fSweep = (fDays.toFloat() / totalDays) * 360f
                val oSweep = (oDays.toFloat() / totalDays) * 360f
                val lSweep = (lDays.toFloat() / totalDays) * 360f

                // StrokeCap.Round extends each arc end by half the stroke width. Convert that
                // overhang into degrees so the visible gap between caps matches VISIBLE_GAP_DEG.
                val capDeg = Math.toDegrees((strokeWidth / 2f / radius).toDouble()).toFloat()
                val halfGap = VISIBLE_GAP_DEG / 2f
                val inset = halfGap + capDeg

                val segments = listOf(
                    Triple(0f, mSweep, MenstrualColor),
                    Triple(mSweep, fSweep, FollicularColor),
                    Triple(mSweep + fSweep, oSweep, OvulationColor),
                    Triple(mSweep + fSweep + oSweep, lSweep, LutealColor)
                )

                // Subtle inner day tick marks along the inner track
                val innerTickOuter = radius - strokeWidth / 2f - 5.dp.toPx()
                val innerTickInner = innerTickOuter - 3.dp.toPx()
                for (i in 0 until totalDays) {
                    val tickDeg = -90f + (i.toFloat() / totalDays) * 360f
                    val tickRad = Math.toRadians(tickDeg.toDouble())
                    val cosA = cos(tickRad).toFloat()
                    val sinA = sin(tickRad).toFloat()
                    drawLine(
                        color = onSurfaceVariant.copy(alpha = 0.22f),
                        start = Offset(center.x + innerTickInner * cosA, center.y + innerTickInner * sinA),
                        end = Offset(center.x + innerTickOuter * cosA, center.y + innerTickOuter * sinA),
                        strokeWidth = 1.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                segments.forEach { (start, sweep, color) ->
                    val arcStartDeg = -90f + start + inset
                    val arcSweepDeg = (sweep - 2f * inset).coerceAtLeast(0.5f)
                    val startRad = Math.toRadians(arcStartDeg.toDouble())
                    val endRad = Math.toRadians((arcStartDeg + arcSweepDeg).toDouble())
                    val arcBrush = Brush.linearGradient(
                        colors = listOf(color.copy(alpha = 0.72f), color),
                        start = Offset(
                            center.x + radius * cos(startRad).toFloat(),
                            center.y + radius * sin(startRad).toFloat()
                        ),
                        end = Offset(
                            center.x + radius * cos(endRad).toFloat(),
                            center.y + radius * sin(endRad).toFloat()
                        )
                    )
                    drawArc(
                        brush = arcBrush,
                        startAngle = arcStartDeg,
                        sweepAngle = arcSweepDeg,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }

                // Indicator dot: keep it inside the active arc, clear of the round start cap
                // and the end cap so it never sits on a seam.
                val rawProgressDeg = animatedProgress * 360f
                val (segStart, segEnd) = when {
                    rawProgressDeg < mSweep -> 0f to mSweep
                    rawProgressDeg < mSweep + fSweep -> mSweep to (mSweep + fSweep)
                    rawProgressDeg < mSweep + fSweep + oSweep -> (mSweep + fSweep) to (mSweep + fSweep + oSweep)
                    else -> (mSweep + fSweep + oSweep) to 360f
                }

                val dotInsetDeg = Math.toDegrees((7.dp.toPx() / radius).toDouble()).toFloat()
                val minDeg = segStart + inset + dotInsetDeg
                val maxDeg = segEnd - inset - dotInsetDeg
                val clampedProgressDeg = if (maxDeg > minDeg) {
                    rawProgressDeg.coerceIn(minDeg, maxDeg)
                } else {
                    (segStart + segEnd) / 2f
                }

                val dotAngleDeg = -90f + clampedProgressDeg
                val dotAngleRad = Math.toRadians(dotAngleDeg.toDouble())
                val dotX = center.x + radius * cos(dotAngleRad).toFloat()
                val dotY = center.y + radius * sin(dotAngleRad).toFloat()

                // Glow ring
                drawCircle(
                    color = PulsePink.copy(alpha = 0.35f),
                    radius = 12.dp.toPx(),
                    center = Offset(dotX, dotY)
                )
                // Inner surface ring
                drawCircle(
                    color = surfaceColor,
                    radius = 7.dp.toPx(),
                    center = Offset(dotX, dotY)
                )
                // Center pink dot
                drawCircle(
                    color = PulsePink,
                    radius = 4.5.dp.toPx(),
                    center = Offset(dotX, dotY)
                )
            }
        }

        // Center Content
        AnimatedContent(
            targetState = uiState.periodLogs.isEmpty(),
            label = "RingCenterContent"
        ) { isEmpty ->
            if (isEmpty) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(28.dp)
                ) {
                    Text(
                        text = "Log your period for better predictions",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Tap to record cycle",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                val (eyebrowText, heroMetricText, subLabelText) = if (uiState.cycleSummary.isActivePeriod) {
                    val pDay = uiState.cycleSummary.activePeriodDay ?: 1
                    val rem = uiState.cycleSummary.activePeriodRemainingDays
                    val sub = when {
                        rem == 1 -> "ends today"
                        rem != null && rem > 1 -> "ends in $rem days"
                        else -> "Menstrual flow active"
                    }
                    Triple("Period Day $pDay", "Period Day $pDay", sub)
                } else {
                    val eyebrow = uiState.cycleSummary.currentCycleDay?.let { "Cycle Day $it" } ?: "Cycle Day 1"
                    val days = uiState.cycleSummary.daysUntilNextPeriod
                    val (hero, sub) = when {
                        days == null -> "Ready" to "prediction ready"
                        days > 0 -> "$days ${if (days == 1) "day" else "days"}" to "until next period"
                        days == 0 -> "Today" to "period expected"
                        else -> "Period Day ${-days + 1}" to "Menstrual flow active"
                    }
                    Triple(eyebrow, hero, sub)
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(22.dp)
                ) {
                    Text(
                        text = eyebrowText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = heroMetricText,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 26.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = subLabelText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = activePhaseColor.copy(alpha = 0.16f),
                        onClick = { showPhaseInfoSheet = true }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(activePhaseColor)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = activePhase.displayName,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = activePhaseColor
                            )
                            Spacer(modifier = Modifier.size(4.dp))
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = "Phase info",
                                tint = activePhaseColor,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPhaseInfoSheet) {
        PhaseInfoSheet(
            currentPhase = uiState.cycleSummary.currentPhase,
            onDismiss = { showPhaseInfoSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhaseInfoSheet(
    currentPhase: CyclePhase?,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Understanding Cycle Phases",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = "Phase Info",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            PhaseDetailCard(
                color = MenstrualColor,
                isActive = currentPhase == CyclePhase.MENSTRUAL,
                title = "Menstrual Phase (Days 1–5)",
                description = "Your body sheds the uterine lining. Estrogen and progesterone are at baseline.",
                tip = "Prioritize rest, hydrate well, and practice gentle stretching or walking."
            )

            Spacer(modifier = Modifier.height(12.dp))

            PhaseDetailCard(
                color = FollicularColor,
                isActive = currentPhase == CyclePhase.FOLLICULAR,
                title = "Follicular Phase (Days 6–13)",
                description = "Estrogen rises as follicles mature. Energy levels, focus, and mood gradually increase.",
                tip = "Great time for energetic workouts, new projects, and social activities."
            )

            Spacer(modifier = Modifier.height(12.dp))

            PhaseDetailCard(
                color = OvulationColor,
                isActive = currentPhase == CyclePhase.OVULATION,
                title = "Ovulation Phase (Days 14–16)",
                description = "An egg is released. Peak fertility window accompanied by high energy and confidence.",
                tip = "Ideal time for high-intensity movement, conception planning, and social events."
            )

            Spacer(modifier = Modifier.height(12.dp))

            PhaseDetailCard(
                color = LutealColor,
                isActive = currentPhase == CyclePhase.LUTEAL,
                title = "Luteal Phase (Days 17–28)",
                description = "Progesterone rises to support potential pregnancy. Energy levels slowly wind down.",
                tip = "Focus on comforting nutrition, consistent sleep, and relaxing self-care routines."
            )

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = PulsePink),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(50)
            ) {
                Text("Got It", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun PhaseDetailCard(
    color: Color,
    isActive: Boolean,
    title: String,
    description: String,
    tip: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isActive) color.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isActive) 2.dp else 0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(color)
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                if (isActive) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = color
                    ) {
                        Text(
                            text = "CURRENT",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Tip: $tip",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
