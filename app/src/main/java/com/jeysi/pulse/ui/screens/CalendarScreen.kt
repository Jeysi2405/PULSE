package com.jeysi.pulse.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.capitalize
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeysi.pulse.data.local.entity.DailyLogEntity
import com.jeysi.pulse.ui.components.DayDetailsSheet
import com.jeysi.pulse.ui.components.EmptyStateView
import com.jeysi.pulse.ui.components.SexLogSheet
import com.jeysi.pulse.ui.components.SymptomsEnergySheet
import com.jeysi.pulse.ui.components.bounceClick
import com.jeysi.pulse.ui.viewmodel.PulseUiState
import com.yourpackage.pulse.ui.theme.BlushBackground
import com.yourpackage.pulse.ui.theme.InkBlack
import com.yourpackage.pulse.ui.theme.MutedGray
import com.yourpackage.pulse.ui.theme.PulsePink
import com.yourpackage.pulse.ui.theme.SoftGray
import com.yourpackage.pulse.ui.theme.SurfaceWhite
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

enum class CalendarView {
    MONTH, YEAR
}

@Composable
fun CalendarScreen(
    uiState: PulseUiState = PulseUiState(),
    onLogPeriod: (String, String?) -> Unit = { _, _ -> },
    onSaveDailyLog: (DailyLogEntity) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedView by remember { mutableStateOf(CalendarView.MONTH) }
    val today = remember { LocalDate.now() }
    val currentYearMonth = remember { YearMonth.from(today) }

    var selectedYear by remember { mutableIntStateOf(today.year) }

    val monthList = remember(currentYearMonth) {
        (-18..18).map { currentYearMonth.plusMonths(it.toLong()) }
    }
    val currentMonthIndex = 18

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        listState.scrollToItem(currentMonthIndex)
    }

    val isCurrentMonthVisible = remember {
        derivedStateOf { listState.firstVisibleItemIndex == currentMonthIndex }
    }

    var selectedDateForSheet by remember { mutableStateOf<LocalDate?>(null) }
    var showSymptomsSheetForDate by remember { mutableStateOf<LocalDate?>(null) }
    var showSexSheetForDate by remember { mutableStateOf<LocalDate?>(null) }

    var isRangeEditMode by remember { mutableStateOf(false) }
    var rangeStartDate by remember { mutableStateOf<LocalDate?>(null) }
    var rangeEndDate by remember { mutableStateOf<LocalDate?>(null) }

    BackHandler(enabled = isRangeEditMode) {
        isRangeEditMode = false
        rangeStartDate = null
        rangeEndDate = null
    }

    val haptics = LocalHapticFeedback.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BlushBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ViewToggle(
                    selectedView = selectedView,
                    onViewSelected = { selectedView = it }
                )

                if (selectedView == CalendarView.MONTH) {
                    FilterChip(
                        selected = isRangeEditMode,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            isRangeEditMode = !isRangeEditMode
                            if (!isRangeEditMode) {
                                rangeStartDate = null
                                rangeEndDate = null
                            }
                        },
                        label = {
                            Text(
                                text = if (isRangeEditMode) "Done" else "Edit Periods",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PulsePink,
                            selectedLabelColor = SurfaceWhite
                        ),
                        shape = RoundedCornerShape(50)
                    )
                } else {
                    // Compact Year Switcher in Year View: < 2026 >
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = SoftGray,
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedYear -= 1
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ChevronLeft,
                                    contentDescription = "Previous Year",
                                    tint = InkBlack,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Text(
                                text = selectedYear.toString(),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = InkBlack
                            )

                            IconButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedYear += 1
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ChevronRight,
                                    contentDescription = "Next Year",
                                    tint = InkBlack,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Conditional Weekday Header (Month view only)
            if (selectedView == CalendarView.MONTH) {
                WeekdayHeaderRow()
                Spacer(modifier = Modifier.height(8.dp))
            }

            AnimatedContent(
                targetState = selectedView,
                label = "CalendarViewTransition"
            ) { view ->
                when (view) {
                    CalendarView.MONTH -> {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 32.dp),
                            verticalArrangement = Arrangement.spacedBy(24.dp)
                        ) {
                            if (uiState.periodLogs.isEmpty() && uiState.dailyLogs.isEmpty()) {
                                item {
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .animateContentSize(spring()),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                                    ) {
                                        EmptyStateView(
                                            title = "Your Calendar is Empty",
                                            subtitle = "Tap any date on the calendar to record periods, symptoms, or energy levels.",
                                            buttonText = "Log Today",
                                            onButtonClick = { selectedDateForSheet = today }
                                        )
                                    }
                                }
                            }

                            itemsIndexed(
                                items = monthList,
                                key = { _, yearMonth -> yearMonth.toString() }
                            ) { _, yearMonth ->
                                MonthCalendarCard(
                                    yearMonth = yearMonth,
                                    today = today,
                                    uiState = uiState,
                                    isRangeEditMode = isRangeEditMode,
                                    rangeStartDate = rangeStartDate,
                                    rangeEndDate = rangeEndDate,
                                    onDateSelected = { date ->
                                        if (isRangeEditMode) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            if (rangeStartDate == null) {
                                                rangeStartDate = date
                                                rangeEndDate = null
                                            } else if (rangeEndDate == null) {
                                                if (date.isBefore(rangeStartDate)) {
                                                    rangeStartDate = date
                                                } else {
                                                    rangeEndDate = date
                                                }
                                            } else {
                                                rangeStartDate = date
                                                rangeEndDate = null
                                            }
                                        } else {
                                            selectedDateForSheet = date
                                        }
                                    }
                                )
                            }
                        }
                    }

                    CalendarView.YEAR -> {
                        YearCalendarView(
                            currentYear = selectedYear,
                            today = today,
                            uiState = uiState,
                            onMonthClick = { targetYearMonth ->
                                val targetIndex = monthList.indexOf(targetYearMonth)
                                selectedView = CalendarView.MONTH
                                if (targetIndex >= 0) {
                                    scope.launch {
                                        listState.scrollToItem(targetIndex)
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }

        // Animated Floating "Today" Pill Chip in Month View
        AnimatedVisibility(
            visible = selectedView == CalendarView.MONTH && !isCurrentMonthVisible.value && !isRangeEditMode,
            enter = fadeIn() + slideInVertically(initialOffsetY = { it }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { it }),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp)
        ) {
            FilterChip(
                selected = true,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    scope.launch {
                        listState.animateScrollToItem(currentMonthIndex)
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
                ),
                shape = RoundedCornerShape(50)
            )
        }

        // Floating Range Edit Bar
        if (isRangeEditMode) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(20.dp),
                color = SurfaceWhite,
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                rangeStartDate == null -> "Tap start date on calendar"
                                rangeEndDate == null -> "Start: $rangeStartDate (Tap end date)"
                                else -> "$rangeStartDate → $rangeEndDate"
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = InkBlack
                        )
                        Text(
                            text = if (rangeStartDate != null && rangeEndDate != null) {
                                val days = ChronoUnit.DAYS.between(rangeStartDate, rangeEndDate) + 1
                                "$days days selected"
                            } else "Tap dates to select range",
                            fontSize = 11.sp,
                            color = MutedGray
                        )
                    }

                    if (rangeStartDate != null) {
                        Button(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                val startStr = rangeStartDate.toString()
                                val endStr = rangeEndDate?.toString() ?: startStr
                                onLogPeriod(startStr, endStr)
                                rangeStartDate = null
                                rangeEndDate = null
                                isRangeEditMode = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PulsePink),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.bounceClick()
                        ) {
                            Text("Save", color = SurfaceWhite, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    selectedDateForSheet?.let { date ->
        DayDetailsSheet(
            date = date,
            uiState = uiState,
            onDismiss = { selectedDateForSheet = null },
            onLogPeriodStart = { startDate ->
                onLogPeriod(startDate, null)
            },
            onEditSymptoms = {
                showSymptomsSheetForDate = date
            },
            onEditSex = {
                showSexSheetForDate = date
            }
        )
    }

    showSymptomsSheetForDate?.let { date ->
        val dateStr = date.toString()
        val existingLog = uiState.dailyLogs.find { it.date == dateStr }
        SymptomsEnergySheet(
            existingLog = existingLog,
            onDismiss = { showSymptomsSheetForDate = null },
            onSave = { dailyLog ->
                onSaveDailyLog(dailyLog.copy(date = dateStr))
            }
        )
    }

    showSexSheetForDate?.let { date ->
        val dateStr = date.toString()
        val existingLog = uiState.dailyLogs.find { it.date == dateStr }
        SexLogSheet(
            existingLog = existingLog,
            onDismiss = { showSexSheetForDate = null },
            onSave = { dailyLog ->
                onSaveDailyLog(dailyLog.copy(date = dateStr))
            }
        )
    }
}

@Composable
private fun ViewToggle(
    selectedView: CalendarView,
    onViewSelected: (CalendarView) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    Surface(
        shape = RoundedCornerShape(50),
        color = SoftGray,
        modifier = Modifier.padding(vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            CalendarView.entries.forEach { view ->
                val isSelected = selectedView == view
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isSelected) SurfaceWhite else Color.Transparent,
                    shadowElevation = if (isSelected) 2.dp else 0.dp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .bounceClick {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onViewSelected(view)
                        }
                ) {
                    Text(
                        text = view.name.lowercase().capitalize(Locale.current),
                        fontSize = 14.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = InkBlack,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun WeekdayHeaderRow() {
    val days = listOf("M", "T", "W", "T", "F", "S", "S")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceAround
    ) {
        days.forEach { day ->
            Text(
                text = day,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MutedGray,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun MonthCalendarCard(
    yearMonth: YearMonth,
    today: LocalDate,
    uiState: PulseUiState,
    isRangeEditMode: Boolean,
    rangeStartDate: LocalDate?,
    rangeEndDate: LocalDate?,
    onDateSelected: (LocalDate) -> Unit
) {
    val dateFormatter = remember { DateTimeFormatter.ISO_LOCAL_DATE }
    val monthTitle = remember(yearMonth) {
        yearMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy"))
    }

    val firstDay = yearMonth.atDay(1)
    val leadingEmptyCells = firstDay.dayOfWeek.value - 1
    val daysInMonth = yearMonth.lengthOfMonth()
    val totalCells = leadingEmptyCells + daysInMonth

    val gridItems = remember(totalCells, yearMonth) {
        (0 until totalCells).map { index ->
            if (index < leadingEmptyCells) {
                null
            } else {
                yearMonth.atDay(index - leadingEmptyCells + 1)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceWhite, shape = RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Text(
            text = monthTitle,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = InkBlack,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        val rows = gridItems.chunked(7)
        rows.forEach { week ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                week.forEach { date ->
                    if (date == null) {
                        Spacer(modifier = Modifier.weight(1f))
                    } else {
                        val isToday = date == today
                        val isPeriodDay = uiState.periodLogs.any { log ->
                            try {
                                val s = LocalDate.parse(log.startDate, dateFormatter)
                                val e = log.endDate?.let { LocalDate.parse(it, dateFormatter) }
                                if (e != null) {
                                    !date.isBefore(s) && !date.isAfter(e)
                                } else {
                                    date == s
                                }
                            } catch (ex: Exception) {
                                false
                            }
                        }
                        val isPredictedDay = !isPeriodDay && uiState.cycleSummary.predictedPeriods.any { pred ->
                            !date.isBefore(pred.startDate) && !date.isAfter(pred.endDate)
                        }

                        val hasDailyLog = uiState.dailyLogs.any { log ->
                            log.date == date.toString() && (
                                log.flowLevel != null || log.symptoms.isNotBlank() || log.sexActivity != null
                            )
                        }

                        val isInRange = isRangeEditMode && rangeStartDate != null && rangeEndDate != null &&
                                !date.isBefore(rangeStartDate) && !date.isAfter(rangeEndDate)
                        val isRangeAnchor = isRangeEditMode && (date == rangeStartDate || date == rangeEndDate)

                        val cellDescription = remember(date, isToday, isPeriodDay, isPredictedDay, hasDailyLog) {
                            buildString {
                                append(date.format(DateTimeFormatter.ofPattern("MMMM d")))
                                if (isToday) append(", Today")
                                if (isPeriodDay) append(", Logged period")
                                else if (isPredictedDay) append(", Predicted period")
                                if (hasDailyLog) append(", Daily log recorded")
                            }
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .semantics { contentDescription = cellDescription }
                                .clickable { onDateSelected(date) }
                                .padding(vertical = 4.dp)
                        ) {
                            val backgroundColor = when {
                                isRangeAnchor -> PulsePink
                                isInRange -> PulsePink.copy(alpha = 0.35f)
                                isPeriodDay -> PulsePink
                                isPredictedDay -> PulsePink.copy(alpha = 0.25f)
                                isToday -> SoftGray
                                else -> Color.Transparent
                            }

                            val textColor = when {
                                isRangeAnchor || isPeriodDay -> SurfaceWhite
                                else -> InkBlack
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(backgroundColor)
                            ) {
                                Text(
                                    text = date.dayOfMonth.toString(),
                                    fontSize = 13.sp,
                                    fontWeight = if (isToday || isPeriodDay) FontWeight.Bold else FontWeight.Normal,
                                    color = textColor
                                )
                            }

                            Spacer(modifier = Modifier.height(2.dp))

                            Box(
                                modifier = Modifier
                                    .size(4.dp)
                                    .clip(CircleShape)
                                    .background(if (hasDailyLog) InkBlack else Color.Transparent)
                            )
                        }
                    }
                }
                if (week.size < 7) {
                    repeat(7 - week.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun YearCalendarView(
    currentYear: Int,
    today: LocalDate,
    uiState: PulseUiState,
    onMonthClick: (YearMonth) -> Unit
) {
    val months = remember(currentYear) {
        (1..12).map { YearMonth.of(currentYear, it) }
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 32.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(
            items = months,
            key = { it.toString() }
        ) { yearMonth ->
            MiniMonthCard(
                yearMonth = yearMonth,
                today = today,
                uiState = uiState,
                onClick = { onMonthClick(yearMonth) }
            )
        }
    }
}

@Composable
private fun MiniMonthCard(
    yearMonth: YearMonth,
    today: LocalDate,
    uiState: PulseUiState,
    onClick: () -> Unit
) {
    val dateFormatter = remember { DateTimeFormatter.ISO_LOCAL_DATE }
    val monthName = yearMonth.format(DateTimeFormatter.ofPattern("MMM"))

    val firstDay = yearMonth.atDay(1)
    val leadingEmptyCells = firstDay.dayOfWeek.value - 1
    val daysInMonth = yearMonth.lengthOfMonth()
    val totalCells = leadingEmptyCells + daysInMonth

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = monthName,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = InkBlack,
                modifier = Modifier.padding(bottom = 4.dp)
            )

            val gridItems = (0 until totalCells).map { index ->
                if (index < leadingEmptyCells) null else yearMonth.atDay(index - leadingEmptyCells + 1)
            }

            val rows = gridItems.chunked(7)
            rows.forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    week.forEach { date ->
                        if (date == null) {
                            Spacer(modifier = Modifier.weight(1f))
                        } else {
                            val isPeriodDay = uiState.periodLogs.any { log ->
                                try {
                                    val s = LocalDate.parse(log.startDate, dateFormatter)
                                    val e = log.endDate?.let { LocalDate.parse(it, dateFormatter) }
                                    if (e != null) {
                                        !date.isBefore(s) && !date.isAfter(e)
                                    } else {
                                        date == s
                                    }
                                } catch (ex: Exception) {
                                    false
                                }
                            }
                            val isPredictedDay = !isPeriodDay && uiState.cycleSummary.predictedPeriods.any { pred ->
                                !date.isBefore(pred.startDate) && !date.isAfter(pred.endDate)
                            }

                            val dotColor = when {
                                isPeriodDay -> PulsePink
                                isPredictedDay -> PulsePink.copy(alpha = 0.4f)
                                else -> Color.Transparent
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            ) {
                                Text(
                                    text = date.dayOfMonth.toString(),
                                    fontSize = 7.sp,
                                    color = if (isPeriodDay) SurfaceWhite else InkBlack,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                    if (week.size < 7) {
                        repeat(7 - week.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}
