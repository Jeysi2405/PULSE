package com.jeysi.pulse.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.jeysi.pulse.ui.components.animatedIconClick
import com.jeysi.pulse.ui.theme.PulseFontFamily
import com.jeysi.pulse.ui.viewmodel.PulseUiState
import com.yourpackage.pulse.ui.theme.PULSETheme
import com.yourpackage.pulse.ui.theme.PulsePink
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.roundToInt

private val InsightsCanvas = Color(0xFF0A090C)
private val InsightsCard = Color(0xFF141318)
private val InsightsBarTrack = Color(0xFF1F1E26)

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
            end == null -> "${start.format(fullFormatter)} to Present"
            end == start -> start.format(fullFormatter)
            end.year == start.year -> "${start.format(monthDayFormatter)} to ${end.format(fullFormatter)}"
            else -> "${start.format(fullFormatter)} to ${end.format(fullFormatter)}"
        }
    } catch (_: Exception) {
        if (endDateStr != null) "$startDateStr to $endDateStr" else "$startDateStr to Present"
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

    val completedCycles = remember(uiState.periodLogs) {
        CycleCalculator.validCycles(uiState.periodLogs).takeLast(5)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(InsightsCanvas)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "insights_title") {
                Text(
                    text = "Insights",
                    fontFamily = PulseFontFamily,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            // 1. Prediction Accuracy
            item(key = "prediction_accuracy") {
                val accuracyPercent = uiState.cycleSummary.predictionAccuracyPercent
                FlatInsightsCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Prediction accuracy",
                            fontFamily = PulseFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (accuracyPercent > 0) "$accuracyPercent%" else "--",
                            fontFamily = PulseFontFamily,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = PulsePink
                        )
                    }
                }
            }

            // 2. Averages (2-Column Row)
            item(key = "averages") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val avgCycle = uiState.cycleSummary.averageCycleLength
                    AverageCard(
                        title = "Avg cycle",
                        valueText = avgCycle?.let { formatDays(it) } ?: "--",
                        modifier = Modifier.weight(1f)
                    )

                    val avgPeriod = uiState.cycleSummary.averagePeriodLength
                    AverageCard(
                        title = "Avg period",
                        valueText = avgPeriod?.let { formatDays(it) } ?: "--",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 3. Cycle Length History
            item(key = "cycle_length_history") {
                FlatInsightsCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "Cycle length history",
                            fontFamily = PulseFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        if (completedCycles.size < 2) {
                            Text(
                                text = "Log 1 more period",
                                fontFamily = PulseFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            val placeholderHeights = listOf(44.dp, 64.dp, 52.dp, 72.dp, 56.dp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(72.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                placeholderHeights.forEach { barHeight ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(barHeight)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(InsightsBarTrack)
                                    )
                                }
                            }
                        } else {
                            val monthFormatter = remember(locale) { DateTimeFormatter.ofPattern("MMM", locale) }
                            val minLength = completedCycles.minOf { it.lengthDays }
                            val maxLength = completedCycles.maxOf { it.lengthDays }
                            val span = maxLength - minLength
                            val minBarDp = 32f
                            val maxBarDp = 104f
                            val centerBarDp = (minBarDp + maxBarDp) / 2f
                            val visualRange = (span.toFloat() / 6f).coerceIn(0f, 1f) * (maxBarDp - minBarDp)
                            val lowBarDp = centerBarDp - visualRange / 2f
                            val highBarDp = centerBarDp + visualRange / 2f

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                completedCycles.forEach { cycle ->
                                    val barHeight = if (span == 0) {
                                        centerBarDp.dp
                                    } else {
                                        val fraction = (cycle.lengthDays - minLength).toFloat() / span.toFloat()
                                        (lowBarDp + fraction * (highBarDp - lowBarDp)).dp
                                    }
                                    val monthLabel = cycle.startDate.format(monthFormatter)
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "${cycle.lengthDays}d",
                                            fontFamily = PulseFontFamily,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Normal,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(barHeight)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(PulsePink)
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = monthLabel,
                                            fontFamily = PulseFontFamily,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Normal,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Energy Trend
            item(key = "energy_trend") {
                FlatInsightsCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Energy trend",
                            fontFamily = PulseFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        if (totalDailyLogs == 0) {
                            Text(
                                text = "--",
                                fontFamily = PulseFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = String.format(locale, "%.1f / 5", avgEnergy),
                                    fontFamily = PulseFontFamily,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    val filledDots = avgEnergy.roundToInt().coerceIn(0, 5)
                                    (1..5).forEach { level ->
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (level <= filledDots) PulsePink else InsightsBarTrack
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. Energy by Stage
            item(key = "energy_by_stage") {
                val stages = listOf(
                    CyclePhase.MENSTRUAL to "Period",
                    CyclePhase.FOLLICULAR to "After period",
                    CyclePhase.OVULATION to "Ovulation",
                    CyclePhase.LUTEAL to "Before period"
                )

                FlatInsightsCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "Energy by stage",
                            fontFamily = PulseFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            stages.forEach { (phase, label) ->
                                val avg = uiState.cycleSummary.phaseStats
                                    .find { it.phase == phase }
                                    ?.averageEnergy ?: 0.0
                                val isLogged = avg > 0.0

                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = if (isLogged) String.format(locale, "%.1f", avg) else "--",
                                        fontFamily = PulseFontFamily,
                                        fontSize = 12.sp,
                                        fontWeight = if (isLogged) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isLogged) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Box(
                                        modifier = Modifier
                                            .width(28.dp)
                                            .height(88.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(InsightsBarTrack),
                                        contentAlignment = Alignment.BottomCenter
                                    ) {
                                        if (isLogged) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .fillMaxHeight((avg / 5.0).toFloat().coerceIn(0.12f, 1f))
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(PulsePink)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Text(
                                        text = label,
                                        fontFamily = PulseFontFamily,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Normal,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        softWrap = true,
                                        overflow = TextOverflow.Clip
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 6. Top Symptoms
            item(key = "top_symptoms") {
                FlatInsightsCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "Top symptoms",
                            fontFamily = PulseFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        if (topSymptoms.isEmpty()) {
                            Text(
                                text = "No symptoms logged",
                                fontFamily = PulseFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                topSymptoms.take(5).forEach { (symptom, count) ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = symptom,
                                            fontFamily = PulseFontFamily,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Normal,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = formatCountPill(count),
                                            fontFamily = PulseFontFamily,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = PulsePink
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 7. Cycle History
            item(key = "cycle_history") {
                FlatInsightsCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "Cycle history",
                            fontFamily = PulseFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        if (uiState.periodLogs.isEmpty()) {
                            Text(
                                text = "No periods logged",
                                fontFamily = PulseFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                uiState.periodLogs.forEach { log ->
                                    key(log.id) {
                                        HistoryItem(
                                            log = log,
                                            locale = locale,
                                            onDelete = { onDeletePeriodLog(log) }
                                        )
                                    }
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
private fun FlatInsightsCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = InsightsCard),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        content = content
    )
}

@Composable
private fun AverageCard(
    title: String,
    valueText: String,
    modifier: Modifier = Modifier
) {
    FlatInsightsCard(modifier = modifier) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = title,
                fontFamily = PulseFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = valueText,
                fontFamily = PulseFontFamily,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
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
    val displayText = remember(log, locale) {
        val dateRange = formatPeriodDateRange(log.startDate, log.endDate, locale)
        val suffix = if (log.endDate == null) {
            " (Ongoing)"
        } else {
            try {
                val start = LocalDate.parse(log.startDate)
                val end = LocalDate.parse(log.endDate)
                val days = ChronoUnit.DAYS.between(start, end) + 1
                " (${formatDays(days)})"
            } catch (_: Exception) {
                ""
            }
        }
        "$dateRange$suffix"
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = displayText,
            fontFamily = PulseFontFamily,
            fontSize = 15.sp,
            fontWeight = FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )

        Box(
            modifier = Modifier
                .size(48.dp)
                .animatedIconClick(onClick = onDelete),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_tabler_trash),
                contentDescription = "Delete period log",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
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
                    predictionAccuracyPercent = 85,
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
