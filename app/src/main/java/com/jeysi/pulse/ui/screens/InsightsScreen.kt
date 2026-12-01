package com.jeysi.pulse.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeysi.pulse.R
import com.jeysi.pulse.data.local.entity.DailyLogEntity
import com.jeysi.pulse.data.local.entity.PeriodLogEntity
import com.jeysi.pulse.domain.CycleCalculator
import com.jeysi.pulse.domain.CyclePhase
import com.jeysi.pulse.domain.CycleSummary
import com.jeysi.pulse.domain.PhaseStats
import com.jeysi.pulse.ui.components.CycleLengthChart
import com.jeysi.pulse.ui.components.EmptyStateView
import com.jeysi.pulse.ui.components.EnergyPhaseChart
import com.jeysi.pulse.ui.components.symptomIcon
import com.jeysi.pulse.ui.viewmodel.PulseUiState
import com.yourpackage.pulse.ui.theme.PULSETheme
import com.yourpackage.pulse.ui.theme.PulsePink
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.roundToInt

internal fun formatDays(days: Int): String = if (days == 1) "1 day" else "$days days"

internal fun formatDays(days: Long): String = if (days == 1L) "1 day" else "$days days"

internal fun formatCountPill(count: Int): String = "${count}x"

internal fun formatDailyLogsSummary(count: Int): String =
    if (count == 1) "Based on 1 daily log" else "Based on $count daily logs"

internal fun formatPeriodDateRange(
    startDateStr: String,
    endDateStr: String?,
    locale: Locale = Locale.getDefault()
): String {
    return try {
        val start = LocalDate.parse(startDateStr)
        val end = endDateStr?.let { LocalDate.parse(it) }
        val fullFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy", locale)
        val monthDayFormatter = DateTimeFormatter.ofPattern("MMM d", locale)

        when {
            end == null -> "${start.format(fullFormatter)} – Present"
            end == start -> start.format(fullFormatter)
            end.year == start.year -> "${start.format(monthDayFormatter)} – ${end.format(fullFormatter)}"
            else -> "${start.format(fullFormatter)} – ${end.format(fullFormatter)}"
        }
    } catch (_: Exception) {
        if (endDateStr != null) "$startDateStr – $endDateStr" else "$startDateStr – Present"
    }
}

internal fun hasLoggedCycleLengths(periodLogs: List<PeriodLogEntity>): Boolean {
    return CycleCalculator.validCycles(periodLogs).isNotEmpty()
}

internal fun hasLoggedPeriodLengths(periodLogs: List<PeriodLogEntity>): Boolean {
    return CycleCalculator.mergePeriodLogs(periodLogs).any { log ->
        try {
            val start = LocalDate.parse(log.startDate)
            val end = log.endDate?.let { LocalDate.parse(it) }
            end != null && ChronoUnit.DAYS.between(start, end) + 1 in
                CycleCalculator.MIN_PERIOD_LENGTH..CycleCalculator.MAX_PERIOD_LENGTH
        } catch (_: Exception) {
            false
        }
    }
}

@Composable
fun InsightsScreen(
    uiState: PulseUiState = PulseUiState(),
    onDeletePeriodLog: (PeriodLogEntity) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val locale = LocalConfiguration.current.locales[0]

    val totalDailyLogs = uiState.dailyLogs.size
    val avgEnergy = remember(uiState.dailyLogs) {
        if (uiState.dailyLogs.isNotEmpty()) {
            uiState.dailyLogs.map { it.energyLevel }.average()
        } else {
            0.0
        }
    }

    val topSymptoms = remember(uiState.dailyLogs) {
        uiState.dailyLogs
            .flatMap { it.symptoms.split(",") }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "Insights",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            if (uiState.periodLogs.isEmpty() && uiState.dailyLogs.isEmpty()) {
                item {
                    FlatTonalCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(spring())
                    ) {
                        EmptyStateView(
                            title = "No Cycles or Symptoms Yet",
                            subtitle = "Log your periods and daily symptoms to unlock personalized energy trends, symptom patterns, and phase insights."
                        )
                    }
                }
            }

            // Prediction Accuracy Badge
            item {
                val accuracyPercent = uiState.cycleSummary.predictionAccuracyPercent
                val accuracyLabel = uiState.cycleSummary.accuracyLabel
                val validCycleCount = CycleCalculator.validCycles(uiState.periodLogs).size

                FlatTonalCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "PREDICTION ACCURACY",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                letterSpacing = 0.5.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (validCycleCount == 0) {
                                    if (uiState.periodLogs.isEmpty()) "No Data • Log periods to start predicting"
                                    else "Initial Estimate • Need 2 cycles"
                                } else {
                                    "$accuracyPercent% • $accuracyLabel (${validCycleCount} ${if (validCycleCount == 1) "cycle" else "cycles"})"
                                },
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        if (accuracyPercent > 0) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = PulsePink.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = "$accuracyPercent%",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PulsePink,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 1. Cycle Overview Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val avgCycle = uiState.cycleSummary.averageCycleLength
                    KpiOverviewCard(
                        title = "Avg Cycle",
                        valueText = if (avgCycle != null) formatDays(avgCycle) else "--",
                        subtitleText = if (avgCycle != null) "Based on real cycles" else "Need 2 cycles",
                        modifier = Modifier.weight(1f)
                    )

                    val avgPeriod = uiState.cycleSummary.averagePeriodLength
                    KpiOverviewCard(
                        title = "Avg Period",
                        valueText = if (avgPeriod != null) formatDays(avgPeriod) else "--",
                        subtitleText = if (avgPeriod != null) "Based on real data" else "No logged periods",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 1b. Cycle Length History Chart
            item {
                CycleLengthChart(periodLogs = uiState.periodLogs)
            }

            // 2. Energy Trend Card
            item {
                FlatTonalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "Energy Trend",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        if (totalDailyLogs == 0) {
                            Text(
                                text = "No energy data logged yet.",
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = String.format(locale, "%.1f / 5", avgEnergy),
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PulsePink
                                )

                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    val filledDots = avgEnergy.roundToInt().coerceIn(0, 5)
                                    (1..5).forEach { level ->
                                        val filled = level <= filledDots
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (filled) PulsePink else MaterialTheme.colorScheme.surfaceVariant
                                                )
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = formatDailyLogsSummary(totalDailyLogs),
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 2b. Phase Energy Wave Chart
            item {
                EnergyPhaseChart(phaseStats = uiState.cycleSummary.phaseStats)
            }

            // 3. Top Symptoms Card
            item {
                FlatTonalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "Top Symptoms",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        if (topSymptoms.isEmpty()) {
                            Text(
                                text = "No symptoms logged yet.",
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            val maxCount = topSymptoms.first().value
                            topSymptoms.take(5).forEach { (symptom, count) ->
                                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                painter = painterResource(symptomIcon(symptom)),
                                                contentDescription = null,
                                                tint = PulsePink.copy(alpha = 0.85f),
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = symptom,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = PulsePink.copy(alpha = 0.12f)
                                        ) {
                                            Text(
                                                text = formatCountPill(count),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = PulsePink,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    LinearProgressIndicator(
                                        progress = { (count.toFloat() / maxCount).coerceIn(0f, 1f) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(50)),
                                        color = PulsePink.copy(alpha = 0.78f),
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                        strokeCap = StrokeCap.Round,
                                        gapSize = 0.dp,
                                        drawStopIndicator = {}
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                        }
                    }
                }
            }

            // 4. Cycle History Card
            item {
                FlatTonalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "Cycle History",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        if (uiState.periodLogs.isEmpty()) {
                            EmptyStateView(
                                title = "No Period Logs Recorded",
                                subtitle = "Your historical period entries will be listed here once recorded."
                            )
                        } else {
                            uiState.periodLogs.forEach { log ->
                                androidx.compose.runtime.key(log.id) {
                                    HistoryItem(
                                        log = log,
                                        locale = locale,
                                        onDelete = { onDeletePeriodLog(log) }
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FlatTonalCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        content = content
    )
}

@Composable
private fun KpiOverviewCard(
    title: String,
    valueText: String,
    subtitleText: String,
    modifier: Modifier = Modifier
) {
    FlatTonalCard(modifier = modifier) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = valueText,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitleText,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HistoryItem(
    log: PeriodLogEntity,
    locale: Locale,
    onDelete: () -> Unit
) {
    val dateRangeText = remember(log, locale) {
        formatPeriodDateRange(log.startDate, log.endDate, locale)
    }
    val isOngoing = log.endDate == null
    val durationText = remember(log) {
        if (isOngoing) {
            null
        } else {
            try {
                val s = LocalDate.parse(log.startDate)
                val e = LocalDate.parse(log.endDate)
                val days = ChronoUnit.DAYS.between(s, e) + 1
                formatDays(days)
            } catch (_: Exception) {
                "Unknown"
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                shape = RoundedCornerShape(12.dp)
            )
            .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = dateRangeText,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            if (isOngoing) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = PulsePink.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = "Ongoing",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PulsePink,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            } else {
                Text(
                    text = durationText.orEmpty(),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        IconButton(
            onClick = onDelete,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_coolicon_trash_2),
                contentDescription = "Delete Period Log",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun InsightsScreenEmptyPreview() {
    PULSETheme {
        InsightsScreen(uiState = PulseUiState())
    }
}

@Preview(showBackground = true)
@Composable
private fun InsightsScreenPopulatedPreview() {
    PULSETheme {
        InsightsScreen(
            uiState = PulseUiState(
                periodLogs = listOf(
                    PeriodLogEntity(id = 1, startDate = "2026-11-30", endDate = null),
                    PeriodLogEntity(id = 2, startDate = "2026-11-01", endDate = "2026-11-05")
                ),
                dailyLogs = listOf(
                    DailyLogEntity(date = "2026-11-01", energyLevel = 3, symptoms = "Cramps, Fatigue"),
                    DailyLogEntity(date = "2026-11-02", energyLevel = 4, symptoms = "Cramps"),
                    DailyLogEntity(date = "2026-11-03", energyLevel = 4, symptoms = "Headache")
                ),
                cycleSummary = CycleSummary(
                    averageCycleLength = 29,
                    averagePeriodLength = 5,
                    phaseStats = listOf(
                        PhaseStats(CyclePhase.MENSTRUAL, 3.5, "Cramps"),
                        PhaseStats(CyclePhase.FOLLICULAR, 4.2, "Clear skin"),
                        PhaseStats(CyclePhase.OVULATION, 0.0, null),
                        PhaseStats(CyclePhase.LUTEAL, 0.0, null)
                    )
                )
            )
        )
    }
}
