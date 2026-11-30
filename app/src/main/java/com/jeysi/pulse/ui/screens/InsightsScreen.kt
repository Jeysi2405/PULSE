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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeysi.pulse.data.local.entity.DailyLogEntity
import com.jeysi.pulse.data.local.entity.PeriodLogEntity
import com.jeysi.pulse.domain.CyclePhase
import com.jeysi.pulse.domain.CycleSummary
import com.jeysi.pulse.domain.PhaseStats
import com.jeysi.pulse.ui.components.CycleLengthChart
import com.jeysi.pulse.ui.components.EmptyStateView
import com.jeysi.pulse.ui.components.EnergyPhaseChart
import com.jeysi.pulse.ui.viewmodel.PulseUiState
import com.yourpackage.pulse.ui.theme.PULSETheme
import com.yourpackage.pulse.ui.theme.PulsePink
import java.time.LocalDate
import java.time.temporal.ChronoUnit

internal fun formatDays(days: Int): String = if (days == 1) "1 day" else "$days days"

internal fun formatDays(days: Long): String = if (days == 1L) "1 day" else "$days days"

internal fun formatTimes(count: Int): String = if (count == 1) "1 time" else "$count times"

internal fun formatDailyLogsSummary(count: Int): String =
    if (count == 1) "Based on 1 daily log" else "Based on $count daily logs"

internal fun hasLoggedCycleLengths(periodLogs: List<PeriodLogEntity>): Boolean {
    val parsedStarts = periodLogs.mapNotNull { log ->
        try {
            LocalDate.parse(log.startDate)
        } catch (_: Exception) {
            null
        }
    }.sorted()

    for (i in 0 until parsedStarts.size - 1) {
        if (ChronoUnit.DAYS.between(parsedStarts[i], parsedStarts[i + 1]) > 0) {
            return true
        }
    }
    return false
}

internal fun hasLoggedPeriodLengths(periodLogs: List<PeriodLogEntity>): Boolean {
    return periodLogs.any { log ->
        try {
            val start = LocalDate.parse(log.startDate)
            val end = log.endDate?.let { LocalDate.parse(it) }
            end != null && !end.isBefore(start)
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

    val isCycleLogged = remember(uiState.periodLogs) {
        hasLoggedCycleLengths(uiState.periodLogs)
    }
    val isPeriodLogged = remember(uiState.periodLogs) {
        hasLoggedPeriodLengths(uiState.periodLogs)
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

            // 1. Cycle Overview Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KpiOverviewCard(
                        title = "Avg Cycle",
                        valueText = formatDays(uiState.cycleSummary.averageCycleLength),
                        isLogged = isCycleLogged,
                        modifier = Modifier.weight(1f)
                    )

                    KpiOverviewCard(
                        title = "Avg Period",
                        valueText = formatDays(uiState.cycleSummary.averagePeriodLength),
                        isLogged = isPeriodLogged,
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
                                    text = String.format(locale, "%.1f / 5.0", avgEnergy),
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PulsePink
                                )

                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    (1..5).forEach { level ->
                                        val filled = level <= avgEnergy.toInt()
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

                            Spacer(modifier = Modifier.height(12.dp))

                            LinearProgressIndicator(
                                progress = { (avgEnergy / 5.0).toFloat().coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = PulsePink,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                strokeCap = StrokeCap.Round
                            )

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
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = symptom,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = formatTimes(count),
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    LinearProgressIndicator(
                                        progress = { (count.toFloat() / maxCount).coerceIn(0f, 1f) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp)),
                                        color = PulsePink,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                        }
                    }
                }
            }

            // 4. Phase Breakdown Card
            item {
                FlatTonalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "Phase Breakdown",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        val statsList = uiState.cycleSummary.phaseStats
                        if (statsList.isEmpty()) {
                            Text(
                                text = "Log daily symptoms to unlock phase correlations.",
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            statsList.forEach { stats ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = stats.phase.displayName,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PulsePink
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Avg Energy: ${if (stats.averageEnergy > 0) String.format(locale, "%.1f / 5.0", stats.averageEnergy) else "No data"}",
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Top Symptom: ${stats.topSymptom ?: "None"}",
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                        }
                    }
                }
            }

            // 5. Cycle History Card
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
    isLogged: Boolean,
    modifier: Modifier = Modifier
) {
    FlatTonalCard(modifier = modifier) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isLogged) {
                        PulsePink.copy(alpha = 0.12f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    }
                ) {
                    Text(
                        text = if (isLogged) "Logged" else "Default",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isLogged) {
                            PulsePink
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = valueText,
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
    onDelete: () -> Unit
) {
    val durationText = remember(log) {
        try {
            val s = LocalDate.parse(log.startDate)
            val e = log.endDate?.let { LocalDate.parse(it) }
            if (e != null) {
                val days = ChronoUnit.DAYS.between(s, e) + 1
                formatDays(days)
            } else {
                "Ongoing"
            }
        } catch (_: Exception) {
            "Unknown"
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                shape = RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "${log.startDate}${if (log.endDate != null) " → ${log.endDate}" else ""}",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Duration: $durationText",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        IconButton(onClick = onDelete) {
            Icon(
                imageVector = Icons.Outlined.Delete,
                contentDescription = "Delete Period Log",
                tint = PulsePink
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
                    PeriodLogEntity(id = 1, startDate = "2026-10-01", endDate = "2026-10-05"),
                    PeriodLogEntity(id = 2, startDate = "2026-10-29", endDate = "2026-10-29")
                ),
                dailyLogs = listOf(
                    DailyLogEntity(date = "2026-10-29", energyLevel = 3, symptoms = "Cramps")
                ),
                cycleSummary = CycleSummary(
                    averageCycleLength = 28,
                    averagePeriodLength = 3,
                    phaseStats = listOf(
                        PhaseStats(CyclePhase.MENSTRUAL, 3.0, "Cramps")
                    )
                )
            )
        )
    }
}
