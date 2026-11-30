package com.jeysi.pulse.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeysi.pulse.data.local.entity.PeriodLogEntity
import com.jeysi.pulse.ui.components.CycleLengthChart
import com.jeysi.pulse.ui.components.EmptyStateView
import com.jeysi.pulse.ui.components.EnergyPhaseChart
import com.jeysi.pulse.ui.viewmodel.PulseUiState
import com.yourpackage.pulse.ui.theme.BlushBackground
import com.yourpackage.pulse.ui.theme.InkBlack
import com.yourpackage.pulse.ui.theme.MutedGray
import com.yourpackage.pulse.ui.theme.PulsePink
import com.yourpackage.pulse.ui.theme.SoftGray
import com.yourpackage.pulse.ui.theme.SurfaceWhite
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Composable
fun InsightsScreen(
    uiState: PulseUiState = PulseUiState(),
    onDeletePeriodLog: (PeriodLogEntity) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val locale = LocalConfiguration.current.locales[0]
    val cardShape = RoundedCornerShape(20.dp)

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
            .background(BlushBackground)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "Insights",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = InkBlack,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            if (uiState.periodLogs.isEmpty() && uiState.dailyLogs.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(spring()),
                        shape = cardShape,
                        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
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
                    Card(
                        modifier = Modifier.weight(1f),
                        shape = cardShape,
                        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Avg Cycle",
                                fontSize = 13.sp,
                                color = MutedGray,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "${uiState.cycleSummary.averageCycleLength} days",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = InkBlack
                            )
                        }
                    }

                    Card(
                        modifier = Modifier.weight(1f),
                        shape = cardShape,
                        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Avg Period",
                                fontSize = 13.sp,
                                color = MutedGray,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "${uiState.cycleSummary.averagePeriodLength} days",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = InkBlack
                            )
                        }
                    }
                }
            }

            // 1b. Cycle Length History Chart
            item {
                CycleLengthChart(periodLogs = uiState.periodLogs)
            }

            // 2. Energy Trend Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = cardShape,
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "Energy Trend",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = InkBlack
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        if (totalDailyLogs == 0) {
                            Text(
                                text = "No energy data logged yet.",
                                fontSize = 14.sp,
                                color = MutedGray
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
                                                .background(if (filled) PulsePink else SoftGray)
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
                                trackColor = SoftGray,
                                strokeCap = StrokeCap.Round
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = "Based on $totalDailyLogs daily logs",
                                fontSize = 12.sp,
                                color = MutedGray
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
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = cardShape,
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "Top Symptoms",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = InkBlack
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        if (topSymptoms.isEmpty()) {
                            Text(
                                text = "No symptoms logged yet.",
                                fontSize = 14.sp,
                                color = MutedGray
                            )
                        } else {
                            val maxCount = topSymptoms.first().value
                            topSymptoms.take(5).forEach { (symptom, count) ->
                                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(text = symptom, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = InkBlack)
                                        Text(text = "$count times", fontSize = 13.sp, color = MutedGray)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    LinearProgressIndicator(
                                        progress = { (count.toFloat() / maxCount).coerceIn(0f, 1f) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp)),
                                        color = PulsePink,
                                        trackColor = SoftGray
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
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = cardShape,
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "Phase Breakdown",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = InkBlack
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        val statsList = uiState.cycleSummary.phaseStats
                        if (statsList.isEmpty()) {
                            Text(
                                text = "Log daily symptoms to unlock phase correlations.",
                                fontSize = 14.sp,
                                color = MutedGray
                            )
                        } else {
                            statsList.forEach { stats ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(SoftGray.copy(alpha = 0.3f), shape = RoundedCornerShape(12.dp))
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
                                            color = InkBlack
                                        )
                                        Text(
                                            text = "Top Symptom: ${stats.topSymptom ?: "None"}",
                                            fontSize = 13.sp,
                                            color = MutedGray
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                        }
                    }
                }
            }

            // 4. Cycle History Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = cardShape,
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "Cycle History",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = InkBlack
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
                "$days days"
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
            .background(SoftGray.copy(alpha = 0.4f), shape = RoundedCornerShape(12.dp))
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "${log.startDate}${if (log.endDate != null) " → ${log.endDate}" else ""}",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = InkBlack
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Duration: $durationText",
                fontSize = 12.sp,
                color = MutedGray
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
