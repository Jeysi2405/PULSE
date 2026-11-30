package com.jeysi.pulse.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeysi.pulse.data.local.entity.DailyLogEntity
import com.jeysi.pulse.ui.components.LogPeriodSheet
import com.jeysi.pulse.ui.components.SexLogSheet
import com.jeysi.pulse.ui.components.SymptomsEnergySheet
import com.jeysi.pulse.ui.viewmodel.PulseUiState
import com.yourpackage.pulse.ui.theme.PulsePink
import com.yourpackage.pulse.ui.theme.SurfaceWhite
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun HomeScreen(
    uiState: PulseUiState = PulseUiState(),
    onLogPeriod: (String, String?) -> Unit = { _, _ -> },
    onSaveDailyLog: (DailyLogEntity) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showLogPeriodSheet by remember { mutableStateOf(false) }
    var showSymptomsSheet by remember { mutableStateOf(false) }
    var showSexSheet by remember { mutableStateOf(false) }

    val today = remember { LocalDate.now() }
    val monthYearTitle = remember(today) {
        today.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()))
    }

    val startOfWeek = remember(today) { today.with(DayOfWeek.MONDAY) }
    val weekDays = remember(startOfWeek) { (0..6).map { startOfWeek.plusDays(it.toLong()) } }

    val dateFormatter = remember { DateTimeFormatter.ISO_LOCAL_DATE }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                // Top Header
                Text(
                    text = monthYearTitle,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(24.dp))

                // 7-day horizontal week strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    weekDays.forEach { day ->
                        val isToday = day == today
                        val dayLetter = day.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault())

                        val isPeriodDay = uiState.periodLogs.any { log ->
                            try {
                                val s = LocalDate.parse(log.startDate, dateFormatter)
                                val e = log.endDate?.let { LocalDate.parse(it, dateFormatter) }
                                if (e != null) {
                                    !day.isBefore(s) && !day.isAfter(e)
                                } else {
                                    day == s
                                }
                            } catch (_: Exception) {
                                false
                            }
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(vertical = 4.dp)
                        ) {
                            Text(
                                text = if (isToday) "TODAY" else dayLetter,
                                fontSize = 11.sp,
                                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                                color = if (isToday) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(if (isToday) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
                            ) {
                                Text(
                                    text = day.dayOfMonth.toString(),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(if (isPeriodDay) PulsePink else Color.Transparent)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(40.dp))

                // Center Status Card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp, horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (uiState.periodLogs.isEmpty()) {
                            Text(
                                text = "Log your period for better predictions",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Tap the button below to record your cycle.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        } else {
                            val cycleDayText = uiState.cycleSummary.currentCycleDay?.let { "Cycle Day $it" } ?: "Cycle Day 1"
                            val phaseText = uiState.cycleSummary.currentPhase?.displayName
                            val countdownText = when {
                                uiState.cycleSummary.daysUntilNextPeriod == null -> "Period Prediction Ready"
                                uiState.cycleSummary.daysUntilNextPeriod > 0 -> "Period in ${uiState.cycleSummary.daysUntilNextPeriod} days"
                                uiState.cycleSummary.daysUntilNextPeriod == 0 -> "Period Expected Today"
                                else -> "Period Day ${-uiState.cycleSummary.daysUntilNextPeriod + 1}"
                            }

                            Text(
                                text = cycleDayText,
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )

                            if (phaseText != null) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = phaseText,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = countdownText,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = PulsePink,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(40.dp))

            // Quick Action Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                QuickActionButton(
                    icon = Icons.Outlined.FavoriteBorder,
                    label = "Sex",
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    onClick = { showSexSheet = true }
                )

                QuickActionButton(
                    icon = Icons.Outlined.EmojiEmotions,
                    label = "Symptoms",
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    onClick = { showSymptomsSheet = true }
                )

                QuickActionButton(
                    icon = Icons.Outlined.WaterDrop,
                    label = "Log Period",
                    containerColor = PulsePink,
                    contentColor = SurfaceWhite,
                    onClick = { showLogPeriodSheet = true }
                )
            }
        }
    }

    // Sheets
    if (showLogPeriodSheet) {
        LogPeriodSheet(
            defaultPeriodLength = uiState.userSettings.defaultPeriodLength,
            onDismiss = { showLogPeriodSheet = false },
            onSave = { start, end ->
                onLogPeriod(start, end)
            }
        )
    }

    if (showSymptomsSheet) {
        val todayStr = remember { LocalDate.now().toString() }
        val todayLog = uiState.dailyLogs.find { it.date == todayStr }
        SymptomsEnergySheet(
            existingLog = todayLog,
            onDismiss = { showSymptomsSheet = false },
            onSave = { dailyLog ->
                onSaveDailyLog(dailyLog)
            }
        )
    }

    if (showSexSheet) {
        val todayStr = remember { LocalDate.now().toString() }
        val todayLog = uiState.dailyLogs.find { it.date == todayStr }
        SexLogSheet(
            existingLog = todayLog,
            onDismiss = { showSexSheet = false },
            onSave = { dailyLog ->
                onSaveDailyLog(dailyLog)
            }
        )
    }
}

@Composable
private fun QuickActionButton(
    icon: ImageVector,
    label: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable { onClick() }
    ) {
        Surface(
            shape = CircleShape,
            color = containerColor,
            shadowElevation = 6.dp,
            modifier = Modifier.size(64.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = contentColor,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}
