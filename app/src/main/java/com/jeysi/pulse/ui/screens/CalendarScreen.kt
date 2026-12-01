package com.jeysi.pulse.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.capitalize
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeysi.pulse.R
import com.jeysi.pulse.data.local.entity.DailyLogEntity
import com.jeysi.pulse.ui.components.DayDetailsSheet
import com.jeysi.pulse.ui.components.EmptyStateView
import com.jeysi.pulse.ui.components.SexLogSheet
import com.jeysi.pulse.ui.components.SymptomsEnergySheet
import com.jeysi.pulse.ui.viewmodel.PulseUiState
import com.yourpackage.pulse.ui.theme.FertileTeal
import com.yourpackage.pulse.ui.theme.ObsidianBg
import com.yourpackage.pulse.ui.theme.PulsePink
import com.yourpackage.pulse.ui.theme.TextPrimary
import com.yourpackage.pulse.ui.theme.TextSecondary
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

private val MatteSurface = Color(0xFF141318)
private val MatteActiveThumb = Color(0xFF22202A)
private val MatteEditBar = Color(0xFF16151A)
private val LegendMuted = Color(0xFF8E8A9B)

enum class CalendarView {
    MONTH, YEAR
}

fun Modifier.dottedBorder(
    color: Color,
    strokeWidth: Dp = 1.8.dp,
    dashLength: Dp = 6.dp,
    gapLength: Dp = 6.dp,
    shape: Shape = CircleShape
): Modifier = this.drawWithContent {
    drawContent()
    val strokePx = strokeWidth.toPx()
    val dashPx = dashLength.toPx()
    val gapPx = gapLength.toPx()
    val pathEffect = PathEffect.dashPathEffect(floatArrayOf(dashPx, gapPx), 0f)
    val stroke = Stroke(width = strokePx, pathEffect = pathEffect)
    val outline = shape.createOutline(size, layoutDirection, this)
    drawOutline(outline = outline, color = color, style = stroke)
}

@Composable
private fun rememberPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.92f
): Float {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "PressScale"
    )
    return scale
}

@Composable
fun CalendarScreen(
    uiState: PulseUiState = PulseUiState(),
    onLogPeriod: (String, String?) -> Unit = { _, _ -> },
    onTogglePeriodDate: (LocalDate) -> Unit = {},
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

    val showTodayChip by remember {
        derivedStateOf { listState.firstVisibleItemIndex != currentMonthIndex }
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
            .background(ObsidianBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp),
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
                    onViewSelected = { newView ->
                        selectedView = newView
                        if (newView == CalendarView.YEAR && isRangeEditMode) {
                            isRangeEditMode = false
                            rangeStartDate = null
                            rangeEndDate = null
                        }
                    }
                )

                if (selectedView == CalendarView.MONTH) {
                    val editBtnInteraction = remember { MutableInteractionSource() }
                    val editBtnScale = rememberPressScale(editBtnInteraction)
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MatteSurface,
                        shadowElevation = 0.dp,
                        interactionSource = editBtnInteraction,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            isRangeEditMode = !isRangeEditMode
                            if (!isRangeEditMode) {
                                rangeStartDate = null
                                rangeEndDate = null
                            }
                        },
                        modifier = Modifier.graphicsLayer {
                            scaleX = editBtnScale
                            scaleY = editBtnScale
                        }
                    ) {
                        Text(
                            text = if (isRangeEditMode) "Cancel" else "Edit Periods",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isRangeEditMode) PulsePink else TextPrimary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                } else {
                    // Compact Year Switcher in Year View: < 2026 >
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MatteSurface,
                        shadowElevation = 0.dp,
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
                                    painter = painterResource(R.drawable.ic_coolicon_chevron_left),
                                    contentDescription = "Previous Year",
                                    tint = TextPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Text(
                                text = selectedYear.toString(),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = TextPrimary
                            )

                            IconButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedYear += 1
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_coolicon_chevron_right),
                                    contentDescription = "Next Year",
                                    tint = TextPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Conditional Weekday Header & Legend (Month view only)
            if (selectedView == CalendarView.MONTH) {
                WeekdayHeaderRow()
                Spacer(modifier = Modifier.height(4.dp))
                CalendarLegendRow(fertileTeal = FertileTeal)
                Spacer(modifier = Modifier.height(8.dp))
            }

            AnimatedContent(
                targetState = selectedView,
                transitionSpec = {
                    (fadeIn(tween(220)) + scaleIn(initialScale = 0.96f, animationSpec = tween(220)))
                        .togetherWith(
                            fadeOut(tween(180)) + scaleOut(targetScale = 0.96f, animationSpec = tween(180))
                        )
                },
                label = "CalendarViewTransition"
            ) { view ->
                when (view) {
                    CalendarView.MONTH -> {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(top = 8.dp, bottom = 140.dp),
                            verticalArrangement = Arrangement.spacedBy(24.dp)
                        ) {
                            if (uiState.periodLogs.isEmpty() && uiState.dailyLogs.isEmpty()) {
                                item {
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .animateContentSize(spring()),
                                        shape = RoundedCornerShape(20.dp),
                                        color = MatteSurface,
                                        shadowElevation = 0.dp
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
                                MonthCalendarSection(
                                    yearMonth = yearMonth,
                                    today = today,
                                    uiState = uiState,
                                    isRangeEditMode = isRangeEditMode,
                                    rangeStartDate = rangeStartDate,
                                    rangeEndDate = rangeEndDate,
                                    fertileTeal = FertileTeal,
                                    onDateSelected = { date ->
                                        if (isRangeEditMode) {
                                            if (!date.isAfter(today)) {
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
                                            }
                                        } else {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            selectedDateForSheet = date
                                        }
                                    }
                                )
                            }
                        }
                    }

                    CalendarView.YEAR -> {
                        AnimatedContent(
                            targetState = selectedYear,
                            transitionSpec = {
                                if (targetState > initialState) {
                                    (slideInHorizontally(tween(220)) { it / 3 } + fadeIn(tween(220)))
                                        .togetherWith(slideOutHorizontally(tween(220)) { -it / 3 } + fadeOut(tween(220)))
                                } else {
                                    (slideInHorizontally(tween(220)) { -it / 3 } + fadeIn(tween(220)))
                                        .togetherWith(slideOutHorizontally(tween(220)) { it / 3 } + fadeOut(tween(220)))
                                }
                            },
                            label = "YearGridTransition"
                        ) { year ->
                            YearCalendarView(
                                currentYear = year,
                                today = today,
                                uiState = uiState,
                                fertileTeal = FertileTeal,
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
        }

        // Floating "Today" + "Edit period dates" Pill Controls in Month View
        AnimatedVisibility(
            visible = selectedView == CalendarView.MONTH && !isRangeEditMode,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp)
            ) {
                AnimatedVisibility(
                    visible = showTodayChip,
                    enter = fadeIn() + slideInVertically { it / 2 },
                    exit = fadeOut() + slideOutVertically { it / 2 }
                ) {
                    val todayInteraction = remember { MutableInteractionSource() }
                    val todayScale = rememberPressScale(todayInteraction)
                    Surface(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            scope.launch {
                                listState.animateScrollToItem(currentMonthIndex)
                            }
                        },
                        shape = RoundedCornerShape(50),
                        color = MatteSurface,
                        shadowElevation = 0.dp,
                        interactionSource = todayInteraction,
                        modifier = Modifier.graphicsLayer {
                            scaleX = todayScale
                            scaleY = todayScale
                        }
                    ) {
                        Text(
                            text = "Today",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = PulsePink,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                }

                val editCtaInteraction = remember { MutableInteractionSource() }
                val editCtaScale = rememberPressScale(editCtaInteraction)
                Surface(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        isRangeEditMode = true
                    },
                    shape = RoundedCornerShape(50),
                    color = PulsePink,
                    shadowElevation = 0.dp,
                    interactionSource = editCtaInteraction,
                    modifier = Modifier.graphicsLayer {
                        scaleX = editCtaScale
                        scaleY = editCtaScale
                    }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_coolicon_pencil),
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Edit period dates",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }

        // Matte Edit Mode Bar (docked when editing)
        AnimatedVisibility(
            visible = selectedView == CalendarView.MONTH && isRangeEditMode,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                shape = RoundedCornerShape(24.dp),
                color = MatteEditBar,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val formattedRangeText = remember(rangeStartDate, rangeEndDate) {
                        val dFormatterShort = DateTimeFormatter.ofPattern("MMM d")
                        val dFormatterFull = DateTimeFormatter.ofPattern("MMM d, yyyy")
                        when {
                            rangeStartDate == null -> "Tap start date on calendar"
                            rangeEndDate == null -> "Start: ${rangeStartDate?.format(dFormatterFull)}"
                            else -> {
                                val start = rangeStartDate!!
                                val end = rangeEndDate!!
                                if (start.year == end.year) {
                                    "${start.format(dFormatterShort)} – ${end.format(dFormatterFull)}"
                                } else {
                                    "${start.format(dFormatterFull)} – ${end.format(dFormatterFull)}"
                                }
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = formattedRangeText,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = TextPrimary
                        )
                        Text(
                            text = if (rangeStartDate != null && rangeEndDate != null) {
                                val days = ChronoUnit.DAYS.between(rangeStartDate, rangeEndDate) + 1
                                "$days days selected"
                            } else {
                                "Tap dates to select range"
                            },
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 11.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = TextSecondary
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (rangeStartDate != null || rangeEndDate != null) {
                            Text(
                                text = "Clear",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextSecondary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        rangeStartDate = null
                                        rangeEndDate = null
                                    }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }

                        if (rangeStartDate != null) {
                            val saveInteraction = remember { MutableInteractionSource() }
                            val saveScale = rememberPressScale(saveInteraction)
                            Button(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    val startStr = rangeStartDate.toString()
                                    val endStr = rangeEndDate?.toString() ?: startStr
                                    onLogPeriod(startStr, endStr)
                                    rangeStartDate = null
                                    rangeEndDate = null
                                    isRangeEditMode = false
                                },
                                interactionSource = saveInteraction,
                                colors = ButtonDefaults.buttonColors(containerColor = PulsePink),
                                shape = RoundedCornerShape(50),
                                elevation = ButtonDefaults.buttonElevation(
                                    defaultElevation = 0.dp,
                                    pressedElevation = 0.dp
                                ),
                                modifier = Modifier.graphicsLayer {
                                    scaleX = saveScale
                                    scaleY = saveScale
                                }
                            ) {
                                Text("Save", color = Color.White, fontWeight = FontWeight.Bold)
                            }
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
            onTogglePeriodDate = { targetDate ->
                onTogglePeriodDate(targetDate)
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
    val thumbOffset by animateDpAsState(
        targetValue = if (selectedView == CalendarView.MONTH) 0.dp else 78.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "ViewToggleThumbOffset"
    )

    Surface(
        shape = RoundedCornerShape(50),
        color = MatteSurface,
        shadowElevation = 0.dp,
        modifier = Modifier.padding(vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .padding(4.dp)
                .width(156.dp)
                .height(36.dp)
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .width(78.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(MatteActiveThumb)
            )

            Row(modifier = Modifier.fillMaxSize()) {
                CalendarView.entries.forEach { view ->
                    val isSelected = selectedView == view
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                if (selectedView != view) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onViewSelected(view)
                                }
                            }
                    ) {
                        Text(
                            text = view.name.lowercase().capitalize(Locale.current),
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) TextPrimary else TextSecondary
                        )
                    }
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
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = LegendMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun CalendarLegendRow(fertileTeal: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Period
        LegendItem(
            indicator = {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(PulsePink)
                )
            },
            label = "Period"
        )

        // Predicted
        LegendItem(
            indicator = {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .dottedBorder(color = PulsePink, strokeWidth = 1.2.dp, dashLength = 2.dp, gapLength = 2.dp)
                )
            },
            label = "Predicted"
        )

        // Fertile
        LegendItem(
            indicator = {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(fertileTeal)
                )
            },
            label = "Fertile"
        )

        // Ovulation
        LegendItem(
            indicator = {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .dottedBorder(color = fertileTeal, strokeWidth = 1.2.dp, dashLength = 2.dp, gapLength = 2.dp)
                )
            },
            label = "Ovulation"
        )

        // Sex
        LegendItem(
            indicator = {
                Icon(
                    painter = painterResource(R.drawable.ic_coolicon_heart),
                    contentDescription = null,
                    tint = PulsePink,
                    modifier = Modifier.size(10.dp)
                )
            },
            label = "Sex"
        )
    }
}

@Composable
private fun LegendItem(
    indicator: @Composable () -> Unit,
    label: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        indicator()
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = LegendMuted
        )
    }
}

private fun getBandShape(hasLeft: Boolean, hasRight: Boolean): Shape {
    return when {
        !hasLeft && !hasRight -> CircleShape
        !hasLeft && hasRight -> RoundedCornerShape(topStart = 50.dp, bottomStart = 50.dp, topEnd = 0.dp, bottomEnd = 0.dp)
        hasLeft && hasRight -> RectangleShape
        else -> RoundedCornerShape(topStart = 0.dp, bottomStart = 0.dp, topEnd = 50.dp, bottomEnd = 50.dp)
    }
}

@Composable
private fun MonthCalendarSection(
    yearMonth: YearMonth,
    today: LocalDate,
    uiState: PulseUiState,
    isRangeEditMode: Boolean,
    rangeStartDate: LocalDate?,
    rangeEndDate: LocalDate?,
    fertileTeal: Color,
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
        val list = (0 until totalCells).map { index ->
            if (index < leadingEmptyCells) {
                null
            } else {
                yearMonth.atDay(index - leadingEmptyCells + 1)
            }
        }.toMutableList()
        while (list.size % 7 != 0) {
            list.add(null)
        }
        list
    }

    val loggedPeriodDates = remember(uiState.periodLogs) {
        val dates = mutableSetOf<LocalDate>()
        uiState.periodLogs.forEach { log ->
            try {
                val start = LocalDate.parse(log.startDate, dateFormatter)
                val end = log.endDate?.takeIf { it.isNotBlank() }?.let { LocalDate.parse(it, dateFormatter) }
                if (end != null) {
                    var d = start
                    while (!d.isAfter(end)) {
                        dates.add(d)
                        d = d.plusDays(1)
                    }
                } else {
                    dates.add(start)
                }
            } catch (_: Exception) {}
        }
        dates
    }

    val avgPeriodLength = (uiState.cycleSummary.averagePeriodLength ?: 5).coerceAtLeast(1)

    val expectedActiveFlowDates = remember(uiState.periodLogs, avgPeriodLength) {
        val dates = mutableSetOf<LocalDate>()
        val latestLog = uiState.periodLogs.mapNotNull { log ->
            try {
                LocalDate.parse(log.startDate, dateFormatter) to log
            } catch (_: Exception) {
                null
            }
        }.maxByOrNull { it.first }

        if (latestLog != null && latestLog.second.endDate.isNullOrBlank()) {
            val start = latestLog.first
            for (i in 1 until avgPeriodLength) {
                dates.add(start.plusDays(i.toLong()))
            }
        }
        dates
    }

    val predictedPeriodDates = remember(uiState.cycleSummary.predictedPeriods, expectedActiveFlowDates) {
        val dates = mutableSetOf<LocalDate>()
        dates.addAll(expectedActiveFlowDates)
        uiState.cycleSummary.predictedPeriods.forEach { pred ->
            var d = pred.startDate
            while (!d.isAfter(pred.endDate)) {
                dates.add(d)
                d = d.plusDays(1)
            }
        }
        dates
    }

    val ovulationDates = remember(uiState.cycleSummary.ovulationDates) {
        uiState.cycleSummary.ovulationDates
    }

    val fertileWindowDates = remember(uiState.cycleSummary.fertileWindowDates) {
        uiState.cycleSummary.fertileWindowDates
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Text(
            text = monthTitle,
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.3).sp
            ),
            color = TextPrimary,
            modifier = Modifier.padding(bottom = 10.dp)
        )

        val rows = gridItems.chunked(7)
        rows.forEach { week ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                week.forEachIndexed { colIndex, date ->
                    if (date == null) {
                        Spacer(modifier = Modifier.weight(1f))
                    } else {
                        val isToday = date == today
                        val isPeriodDay = loggedPeriodDates.contains(date)
                        val isPredictedDay = !isPeriodDay && predictedPeriodDates.contains(date)
                        val isOvulationDay = !isPeriodDay && !isPredictedDay && ovulationDates.contains(date)
                        val isFertileDay = !isPeriodDay && !isPredictedDay && !isOvulationDay && fertileWindowDates.contains(date)

                        val dailyLog = uiState.dailyLogs.find { it.date == date.toString() }
                        val hasSex = dailyLog?.sexActivity != null && dailyLog.sexActivity.isNotBlank() && dailyLog.sexActivity != "None"
                        val hasSymptomsOrEnergy = dailyLog != null && (
                            dailyLog.symptoms.isNotBlank() ||
                                dailyLog.energyLevel != 0 ||
                                (dailyLog.flowLevel != null && dailyLog.flowLevel != "None")
                            )

                        val isInRange = isRangeEditMode && rangeStartDate != null && rangeEndDate != null &&
                            !date.isBefore(rangeStartDate) && !date.isAfter(rangeEndDate)
                        val isRangeAnchor = isRangeEditMode && (date == rangeStartDate || date == rangeEndDate)

                        val cellDescription = remember(date, isToday, isPeriodDay, isPredictedDay, isOvulationDay, isFertileDay, hasSex, hasSymptomsOrEnergy) {
                            buildString {
                                append(date.format(DateTimeFormatter.ofPattern("MMMM d")))
                                if (isToday) append(", Today")
                                if (isPeriodDay) append(", Logged period")
                                else if (isPredictedDay) append(", Predicted period")
                                else if (isOvulationDay) append(", Peak ovulation")
                                else if (isFertileDay) append(", Fertile window")
                                if (hasSex) append(", Sexual activity recorded")
                                if (hasSymptomsOrEnergy) append(", Daily log recorded")
                            }
                        }

                        val hasLeftPeriod = colIndex > 0 && week.getOrNull(colIndex - 1)?.let { loggedPeriodDates.contains(it) } == true
                        val hasRightPeriod = colIndex < 6 && week.getOrNull(colIndex + 1)?.let { loggedPeriodDates.contains(it) } == true

                        val hasLeftRange = colIndex > 0 && week.getOrNull(colIndex - 1)?.let { r ->
                            rangeStartDate != null && rangeEndDate != null && !r.isBefore(rangeStartDate) && !r.isAfter(rangeEndDate)
                        } == true
                        val hasRightRange = colIndex < 6 && week.getOrNull(colIndex + 1)?.let { r ->
                            rangeStartDate != null && rangeEndDate != null && !r.isBefore(rangeStartDate) && !r.isAfter(rangeEndDate)
                        } == true

                        val isConnected = when {
                            isRangeAnchor -> false
                            isInRange -> hasLeftRange || hasRightRange
                            isPeriodDay -> hasLeftPeriod || hasRightPeriod
                            else -> false
                        }

                        val bandShape = when {
                            isRangeAnchor || (!hasLeftPeriod && !hasRightPeriod && !hasLeftRange && !hasRightRange) -> CircleShape
                            isInRange -> getBandShape(hasLeftRange, hasRightRange)
                            isPeriodDay -> getBandShape(hasLeftPeriod, hasRightPeriod)
                            else -> CircleShape
                        }

                        val textColor = when {
                            isRangeAnchor || isPeriodDay -> Color.White
                            isPredictedDay -> PulsePink
                            isOvulationDay || isFertileDay -> fertileTeal
                            else -> TextPrimary
                        }

                        val isFutureInEditMode = isRangeEditMode && date.isAfter(today)
                        val cellInteraction = remember { MutableInteractionSource() }
                        val cellScale = rememberPressScale(cellInteraction)

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .sizeIn(minWidth = 40.dp)
                                .semantics { contentDescription = cellDescription }
                                .then(if (isFutureInEditMode) Modifier.alpha(0.35f) else Modifier)
                                .graphicsLayer {
                                    if (!isFutureInEditMode) {
                                        scaleX = cellScale
                                        scaleY = cellScale
                                    }
                                }
                                .clickable(
                                    interactionSource = cellInteraction,
                                    indication = null,
                                    enabled = !isFutureInEditMode
                                ) {
                                    onDateSelected(date)
                                }
                                .padding(vertical = 2.dp)
                        ) {
                            // Tiny bold "TODAY" label directly above today's number
                            if (isToday) {
                                Text(
                                    text = "TODAY",
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    lineHeight = 10.sp
                                )
                            } else {
                                Spacer(modifier = Modifier.height(10.dp))
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(38.dp)
                            ) {
                                val highlightModifier = when {
                                    isRangeAnchor -> Modifier.size(36.dp).background(PulsePink, CircleShape)
                                    isInRange -> {
                                        if (isConnected) Modifier.fillMaxWidth().height(36.dp).background(PulsePink.copy(alpha = 0.35f), bandShape)
                                        else Modifier.size(36.dp).background(PulsePink.copy(alpha = 0.35f), CircleShape)
                                    }
                                    isPeriodDay -> {
                                        if (isConnected) Modifier.fillMaxWidth().height(36.dp).background(PulsePink, bandShape)
                                        else Modifier.size(36.dp).background(PulsePink, CircleShape)
                                    }
                                    isPredictedDay -> {
                                        Modifier.size(36.dp).dottedBorder(color = PulsePink, strokeWidth = 1.8.dp, shape = CircleShape)
                                    }
                                    isOvulationDay -> {
                                        Modifier.size(36.dp).dottedBorder(color = fertileTeal, strokeWidth = 1.8.dp, shape = CircleShape)
                                    }
                                    else -> Modifier.size(36.dp)
                                }

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = highlightModifier
                                ) {
                                    Text(
                                        text = date.dayOfMonth.toString(),
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontSize = 13.sp,
                                            fontWeight = if (isToday || isPeriodDay || isPredictedDay || isOvulationDay || isFertileDay) {
                                                FontWeight.Bold
                                            } else {
                                                FontWeight.Normal
                                            },
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = textColor
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(2.dp))

                            // Indicators under number
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.height(12.dp)
                            ) {
                                if (hasSex) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_coolicon_heart),
                                        contentDescription = "Sexual Activity",
                                        tint = PulsePink,
                                        modifier = Modifier.size(10.dp)
                                    )
                                }
                                if (hasSymptomsOrEnergy) {
                                    Box(
                                        modifier = Modifier
                                            .size(4.dp)
                                            .clip(CircleShape)
                                            .background(TextPrimary.copy(alpha = 0.85f))
                                    )
                                }
                            }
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
    fertileTeal: Color,
    onMonthClick: (YearMonth) -> Unit
) {
    val months = remember(currentYear) {
        (1..12).map { YearMonth.of(currentYear, it) }
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(top = 4.dp, bottom = 100.dp),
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
                fertileTeal = fertileTeal,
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
    fertileTeal: Color,
    onClick: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val dateFormatter = remember { DateTimeFormatter.ISO_LOCAL_DATE }
    val monthName = remember(yearMonth) { yearMonth.format(DateTimeFormatter.ofPattern("MMM")) }
    val isCurrentMonth = remember(yearMonth, today) {
        yearMonth.year == today.year && yearMonth.month == today.month
    }

    val firstDay = yearMonth.atDay(1)
    val leadingEmptyCells = firstDay.dayOfWeek.value - 1
    val daysInMonth = yearMonth.lengthOfMonth()
    val totalCells = leadingEmptyCells + daysInMonth

    val loggedPeriodDates = remember(uiState.periodLogs) {
        val dates = mutableSetOf<LocalDate>()
        uiState.periodLogs.forEach { log ->
            try {
                val start = LocalDate.parse(log.startDate, dateFormatter)
                val end = log.endDate?.takeIf { it.isNotBlank() }?.let { LocalDate.parse(it, dateFormatter) }
                if (end != null) {
                    var d = start
                    while (!d.isAfter(end)) {
                        dates.add(d)
                        d = d.plusDays(1)
                    }
                } else {
                    dates.add(start)
                }
            } catch (_: Exception) {}
        }
        dates
    }

    val avgPeriodLength = (uiState.cycleSummary.averagePeriodLength ?: 5).coerceAtLeast(1)

    val expectedActiveFlowDates = remember(uiState.periodLogs, avgPeriodLength) {
        val dates = mutableSetOf<LocalDate>()
        val latestLog = uiState.periodLogs.mapNotNull { log ->
            try {
                LocalDate.parse(log.startDate, dateFormatter) to log
            } catch (_: Exception) {
                null
            }
        }.maxByOrNull { it.first }

        if (latestLog != null && latestLog.second.endDate.isNullOrBlank()) {
            val start = latestLog.first
            for (i in 1 until avgPeriodLength) {
                dates.add(start.plusDays(i.toLong()))
            }
        }
        dates
    }

    val predictedPeriodDates = remember(uiState.cycleSummary.predictedPeriods, expectedActiveFlowDates) {
        val dates = mutableSetOf<LocalDate>()
        dates.addAll(expectedActiveFlowDates)
        uiState.cycleSummary.predictedPeriods.forEach { pred ->
            var d = pred.startDate
            while (!d.isAfter(pred.endDate)) {
                dates.add(d)
                d = d.plusDays(1)
            }
        }
        dates
    }

    val ovulationDates = remember(uiState.cycleSummary.ovulationDates) {
        uiState.cycleSummary.ovulationDates
    }

    val gridItems = remember(totalCells, yearMonth) {
        (0 until totalCells).map { index ->
            if (index < leadingEmptyCells) null else yearMonth.atDay(index - leadingEmptyCells + 1)
        }
    }

    val rows = remember(gridItems) {
        val list = gridItems.chunked(7).toMutableList()
        while (list.size < 6) {
            list.add(List(7) { null })
        }
        list
    }

    val cardInteraction = remember { MutableInteractionSource() }
    val cardScale = rememberPressScale(cardInteraction)

    Surface(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        shape = RoundedCornerShape(20.dp),
        color = MatteSurface,
        shadowElevation = 0.dp,
        interactionSource = cardInteraction,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = cardScale
                scaleY = cardScale
            }
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = monthName,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = if (isCurrentMonth) PulsePink else TextPrimary,
                modifier = Modifier.padding(bottom = 6.dp)
            )

            rows.forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    week.forEach { date ->
                        if (date == null) {
                            Spacer(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(18.dp)
                            )
                        } else {
                            val isPeriodDay = loggedPeriodDates.contains(date)
                            val isPredictedDay = !isPeriodDay && predictedPeriodDates.contains(date)
                            val isOvulationDay = !isPeriodDay && !isPredictedDay && ovulationDates.contains(date)
                            val isToday = date == today

                            val cellBgColor = when {
                                isPeriodDay -> PulsePink
                                isPredictedDay -> PulsePink.copy(alpha = 0.28f)
                                isOvulationDay -> fertileTeal.copy(alpha = 0.35f)
                                else -> Color.Transparent
                            }

                            val cellShape = when {
                                isPeriodDay || isOvulationDay -> CircleShape
                                isPredictedDay -> RoundedCornerShape(4.dp)
                                else -> CircleShape
                            }

                            val textColor = when {
                                isPeriodDay -> Color.White
                                isOvulationDay -> fertileTeal
                                isToday || isPredictedDay -> TextPrimary
                                else -> TextSecondary
                            }

                            val miniDateStyle = TextStyle(
                                fontSize = 9.sp,
                                lineHeight = 11.sp,
                                fontWeight = if (isToday || isPeriodDay || isOvulationDay) FontWeight.Bold else FontWeight.Normal,
                                fontFeatureSettings = "tnum",
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                textAlign = TextAlign.Center
                            )

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(18.dp)
                                    .clip(cellShape)
                                    .background(cellBgColor)
                            ) {
                                Text(
                                    text = date.dayOfMonth.toString(),
                                    style = miniDateStyle,
                                    color = textColor,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
