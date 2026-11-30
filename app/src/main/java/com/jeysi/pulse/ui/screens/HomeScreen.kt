package com.jeysi.pulse.ui.screens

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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeysi.pulse.data.local.entity.DailyLogEntity
import com.jeysi.pulse.ui.components.CycleRing
import com.jeysi.pulse.ui.components.bounceClick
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
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = 1000, pageCount = { 2000 })

    var selectedDate by remember { mutableStateOf<LocalDate?>(null) }
    val activeDate = selectedDate ?: today

    BackHandler(enabled = selectedDate != null) {
        selectedDate = null
    }

    val startOfCurrentWeek = remember(today) { today.with(DayOfWeek.MONDAY) }
    val currentWeekOffset = pagerState.currentPage - 1000
    val visibleWeekStart = remember(startOfCurrentWeek, currentWeekOffset) {
        startOfCurrentWeek.plusWeeks(currentWeekOffset.toLong())
    }
    val monthYearTitle = remember(visibleWeekStart) {
        visibleWeekStart.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()))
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
                        FilterChip(
                            selected = true,
                            onClick = {
                                selectedDate = today
                                scope.launch {
                                    pagerState.animateScrollToPage(1000)
                                }
                            },
                            label = {
                                Text(
                                    text = "Today",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PulsePink,
                                selectedLabelColor = SurfaceWhite
                            )
                        )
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

                    val locale = LocalConfiguration.current.locales[0]

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        weekDays.forEach { day ->
                            val isToday = day == today
                            val isSelectedDay = day == activeDate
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

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .bounceClick {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedDate = day
                                    }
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
                                        color = if (isSelectedDay) PulsePink else MaterialTheme.colorScheme.onBackground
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

                Spacer(modifier = Modifier.height(28.dp))

                // Center Animated Cycle Ring Card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                        .animateContentSize(spring()),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp)
                    ) {
                        CycleRing(
                            uiState = uiState,
                            onRingClick = {
                                if (uiState.periodLogs.isEmpty()) {
                                    showLogPeriodSheet = true
                                }
                            }
                        )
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
        val activeDateStr = activeDate.toString()
        val activeLog = uiState.dailyLogs.find { it.date == activeDateStr }
        SymptomsEnergySheet(
            existingLog = activeLog,
            onDismiss = { showSymptomsSheet = false },
            onSave = { dailyLog ->
                onSaveDailyLog(dailyLog.copy(date = activeDateStr))
            }
        )
    }

    if (showSexSheet) {
        val activeDateStr = activeDate.toString()
        val activeLog = uiState.dailyLogs.find { it.date == activeDateStr }
        SexLogSheet(
            existingLog = activeLog,
            onDismiss = { showSexSheet = false },
            onSave = { dailyLog ->
                onSaveDailyLog(dailyLog.copy(date = activeDateStr))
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
    val haptics = LocalHapticFeedback.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.bounceClick {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        }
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
