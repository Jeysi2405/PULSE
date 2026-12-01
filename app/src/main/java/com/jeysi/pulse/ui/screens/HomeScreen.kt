package com.jeysi.pulse.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeysi.pulse.data.local.entity.DailyLogEntity
import com.jeysi.pulse.domain.CyclePhase
import com.jeysi.pulse.ui.components.CycleRing
import com.jeysi.pulse.ui.components.LogPeriodSheet
import com.jeysi.pulse.ui.components.PhaseInfoSheet
import com.jeysi.pulse.ui.components.SexLogSheet
import com.jeysi.pulse.ui.components.SymptomsEnergySheet
import com.jeysi.pulse.ui.components.bounceClick
import com.jeysi.pulse.ui.viewmodel.PulseUiState
import com.yourpackage.pulse.ui.theme.PulsePink
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle

/** Energy value stored by default; treated as "not logged" unless other symptom data exists. */
private const val DEFAULT_ENERGY_LEVEL = 3

/** True when the symptoms sheet has saved something meaningful for this log. */
private fun DailyLogEntity.hasSymptomData(): Boolean =
    (!flowLevel.isNullOrBlank() && flowLevel != "None") ||
        symptoms.isNotBlank() ||
        energyLevel != DEFAULT_ENERGY_LEVEL

/** True when a sex activity other than the default "None" was saved. */
private fun DailyLogEntity.hasSexData(): Boolean =
    !sexActivity.isNullOrBlank() && sexActivity != "None"

/** Builds the pill labels that summarise a day's saved log, in display order. */
private fun DailyLogEntity.summaryLabels(): List<String> = buildList {
    if (!flowLevel.isNullOrBlank() && flowLevel != "None") add("$flowLevel flow")
    symptoms.split(",").map { it.trim() }.filter { it.isNotEmpty() }.forEach { add(it) }
    if (hasSymptomData()) add("Energy $energyLevel/5")
    if (hasSexData()) add(sexActivity.orEmpty())
}

@Composable
fun HomeScreen(
    uiState: PulseUiState = PulseUiState(),
    onLogPeriod: (String, String?) -> Unit = { _, _ -> },
    onTogglePeriodDate: (LocalDate) -> Unit = {},
    onSaveDailyLog: (DailyLogEntity) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showLogPeriodSheet by remember { mutableStateOf(false) }
    var showSymptomsSheet by remember { mutableStateOf(false) }
    var showSexSheet by remember { mutableStateOf(false) }
    var showPhaseInfoSheet by remember { mutableStateOf(false) }

    val today = remember { LocalDate.now() }
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = 1000, pageCount = { 2000 })

    var selectedDate by remember { mutableStateOf<LocalDate?>(null) }
    val activeDate = selectedDate ?: today
    val activeDateStr = activeDate.toString()
    val activeLog = uiState.dailyLogs.find { it.date == activeDateStr }
    val summaryLabels = remember(activeLog) { activeLog?.summaryLabels().orEmpty() }
    val hasSymptomLog = activeLog?.hasSymptomData() == true
    val hasSexLog = activeLog?.hasSexData() == true
    val periodButtonLabel = if (uiState.cycleSummary.isActivePeriod) "Edit Period" else "Log Period"

    BackHandler(enabled = selectedDate != null) {
        selectedDate = null
    }

    val locale = LocalConfiguration.current.locales[0]

    val startOfCurrentWeek = remember(today) { today.with(DayOfWeek.MONDAY) }
    val currentWeekOffset = pagerState.currentPage - 1000
    val visibleWeekStart = remember(startOfCurrentWeek, currentWeekOffset) {
        startOfCurrentWeek.plusWeeks(currentWeekOffset.toLong())
    }
    val monthYearTitle = remember(visibleWeekStart, locale) {
        val firstDay = visibleWeekStart
        val lastDay = visibleWeekStart.plusDays(6)
        if (firstDay.month == lastDay.month) {
            firstDay.format(DateTimeFormatter.ofPattern("MMMM yyyy", locale))
        } else if (firstDay.year == lastDay.year) {
            val m1 = firstDay.format(DateTimeFormatter.ofPattern("MMM", locale))
            val m2 = lastDay.format(DateTimeFormatter.ofPattern("MMM yyyy", locale))
            "$m1 – $m2"
        } else {
            val m1 = firstDay.format(DateTimeFormatter.ofPattern("MMM yyyy", locale))
            val m2 = lastDay.format(DateTimeFormatter.ofPattern("MMM yyyy", locale))
            "$m1 – $m2"
        }
    }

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
                // Top Header with Title and optional "Today" Jump Chip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = monthYearTitle,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    if (pagerState.currentPage != 1000 || activeDate != today) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = PulsePink.copy(alpha = 0.14f),
                            onClick = {
                                selectedDate = null
                                scope.launch {
                                    pagerState.animateScrollToPage(1000)
                                }
                            }
                        ) {
                            Text(
                                text = "Today",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = PulsePink,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    } else {
                        IconButton(
                            onClick = { showPhaseInfoSheet = true },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = "Phase info",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Swipeable 7-day horizontal week strip using HorizontalPager
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxWidth()
                ) { page ->
                    val offset = page - 1000
                    val pageWeekStart = remember(startOfCurrentWeek, offset) {
                        startOfCurrentWeek.plusWeeks(offset.toLong())
                    }
                    val weekDays = remember(pageWeekStart) {
                        (0..6).map { pageWeekStart.plusDays(it.toLong()) }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        weekDays.forEach { day ->
                            val isToday = day == today
                            val isSelectedDay = day == activeDate
                            val isTodaySelected = isToday && isSelectedDay
                            val dayLetter = day.dayOfWeek.getDisplayName(TextStyle.NARROW, locale)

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

                            val haptic = LocalHapticFeedback.current
                            val isFutureDay = day.isAfter(today)

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .then(if (isFutureDay) Modifier.alpha(0.38f) else Modifier)
                                    .bounceClick(
                                        onClick = if (!isFutureDay) {
                                            {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                selectedDate = day
                                            }
                                        } else null
                                    )
                                    .padding(vertical = 4.dp)
                            ) {
                                Text(
                                    text = if (isToday) "TODAY" else dayLetter,
                                    fontSize = 11.sp,
                                    fontWeight = if (isToday || isSelectedDay) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelectedDay || isToday) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isTodaySelected -> PulsePink
                                                isSelectedDay -> PulsePink.copy(alpha = 0.2f)
                                                isToday -> MaterialTheme.colorScheme.surfaceVariant
                                                else -> Color.Transparent
                                            }
                                        )
                                ) {
                                    Text(
                                        text = day.dayOfMonth.toString(),
                                        fontSize = 15.sp,
                                        fontWeight = if (isToday || isSelectedDay) FontWeight.Bold else FontWeight.SemiBold,
                                        color = when {
                                            isTodaySelected -> MaterialTheme.colorScheme.onPrimary
                                            isSelectedDay -> PulsePink
                                            else -> MaterialTheme.colorScheme.onBackground
                                        }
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
                }

                Spacer(modifier = Modifier.height(36.dp))

                // Floating Center Animated Cycle Ring
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(spring())
                        .padding(vertical = 12.dp)
                ) {
                    CycleRing(
                        uiState = uiState,
                        onRingClick = {
                            if (uiState.periodLogs.isEmpty() && !activeDate.isAfter(today)) {
                                showLogPeriodSheet = true
                            } else {
                                showPhaseInfoSheet = true
                            }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                TodaySummaryCard(
                    phase = if (uiState.periodLogs.isEmpty()) null else uiState.cycleSummary.currentPhase,
                    isToday = activeDate == today,
                    labels = summaryLabels
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Quick Action Row with Flat Tonal Squircles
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
                    tonalElevation = 2.dp,
                    showBadge = hasSexLog,
                    onClick = { if (!activeDate.isAfter(today)) showSexSheet = true }
                )

                QuickActionButton(
                    icon = Icons.Outlined.AutoAwesome,
                    label = "Symptoms",
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    tonalElevation = 2.dp,
                    showBadge = hasSymptomLog,
                    onClick = { if (!activeDate.isAfter(today)) showSymptomsSheet = true }
                )

                QuickActionButton(
                    icon = Icons.Outlined.WaterDrop,
                    label = periodButtonLabel,
                    containerColor = PulsePink,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    onClick = { if (!activeDate.isAfter(today)) showLogPeriodSheet = true }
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
        SymptomsEnergySheet(
            existingLog = activeLog,
            onDismiss = { showSymptomsSheet = false },
            onSave = { dailyLog ->
                onSaveDailyLog(dailyLog.copy(date = activeDateStr))
            }
        )
    }

    if (showSexSheet) {
        SexLogSheet(
            existingLog = activeLog,
            onDismiss = { showSexSheet = false },
            onSave = { dailyLog ->
                onSaveDailyLog(dailyLog.copy(date = activeDateStr))
            }
        )
    }

    if (showPhaseInfoSheet) {
        PhaseInfoSheet(
            currentPhase = uiState.cycleSummary.currentPhase,
            onDismiss = { showPhaseInfoSheet = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TodaySummaryCard(
    phase: CyclePhase?,
    isToday: Boolean,
    labels: List<String>
) {
    val insightText = when (phase) {
        CyclePhase.MENSTRUAL -> "Menstrual • Low chance of pregnancy • Rest & hydrate"
        CyclePhase.FOLLICULAR -> "Follicular • Low chance of pregnancy • Rising energy"
        CyclePhase.OVULATION -> "Ovulation • High fertility window • Peak energy"
        CyclePhase.LUTEAL -> "Luteal • Low chance of pregnancy • Winding down"
        null -> "Log your period to unlock daily phase insights"
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Text(
                text = insightText,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )

            Spacer(modifier = Modifier.height(10.dp))

            if (labels.isEmpty()) {
                Text(
                    text = if (isToday) "No logs yet today" else "No logs yet",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    labels.forEach { label ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionButton(
    icon: ImageVector,
    label: String,
    containerColor: Color,
    contentColor: Color,
    tonalElevation: androidx.compose.ui.unit.Dp = 0.dp,
    showBadge: Boolean = false,
    onClick: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = containerColor,
        tonalElevation = tonalElevation,
        shadowElevation = 0.dp,
        modifier = Modifier
            .bounceClick {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .size(width = 100.dp, height = 72.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = contentColor,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = contentColor
                )
            }

            if (showBadge) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 10.dp, end = 10.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(PulsePink)
                        .semantics { contentDescription = "$label logged" }
                )
            }
        }
    }
}
