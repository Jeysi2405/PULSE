package com.jeysi.pulse.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeysi.pulse.R
import com.yourpackage.pulse.ui.theme.PulsePink
import com.yourpackage.pulse.ui.theme.TextPrimary
import com.yourpackage.pulse.ui.theme.TextSecondary
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

private val SheetContainer = Color(0xFF111015)
private val SheetSurface = Color(0xFF1A1820)
private val SheetMuted = Color(0xFF6E6A7C)
private val SheetFutureDim = Color(0xFF3A3645)
private val SheetSwitchTrack = Color(0xFF23202B)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogPeriodSheet(
    defaultPeriodLength: Int = 5,
    initialStartDate: LocalDate = LocalDate.now(),
    onDismiss: () -> Unit,
    onSave: (startDate: String, endDate: String?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val today = remember { LocalDate.now() }

    var startDate by remember { mutableStateOf(minOf(initialStartDate, today)) }
    var hasEnded by remember { mutableStateOf(false) }
    var endDate by remember {
        mutableStateOf(
            minOf(today, startDate.plusDays((defaultPeriodLength - 1).coerceAtLeast(1).toLong()))
        )
    }

    var showStartCalendar by remember { mutableStateOf(false) }
    var showEndCalendar by remember { mutableStateOf(false) }

    val locale = LocalConfiguration.current.locales[0]
    val haptics = LocalHapticFeedback.current

    val saveInteraction = remember { MutableInteractionSource() }
    val savePressed by saveInteraction.collectIsPressedAsState()
    val saveScale by animateFloatAsState(
        targetValue = if (savePressed) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "SaveLogScale"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SheetContainer,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            Text(
                text = "Log Period",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary
            )

            Spacer(modifier = Modifier.height(20.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Quick Date Selection",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))

                // Equal-width 3-column quick-date row (Today | Yesterday | Pick Date)
                val todaySelected = !showStartCalendar && startDate == today
                val yesterdaySelected = !showStartCalendar && startDate == today.minusDays(1)
                val pickDateSelected = showStartCalendar ||
                    (startDate != today && startDate != today.minusDays(1))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickDatePill(
                        label = "Today",
                        selected = todaySelected,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            startDate = today
                            if (endDate.isBefore(startDate)) endDate = startDate
                            showStartCalendar = false
                        }
                    )
                    QuickDatePill(
                        label = "Yesterday",
                        selected = yesterdaySelected,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            startDate = today.minusDays(1)
                            if (endDate.isBefore(startDate)) endDate = startDate
                            showStartCalendar = false
                        }
                    )
                    QuickDatePill(
                        label = "Pick Date",
                        selected = pickDateSelected,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showStartCalendar = !showStartCalendar
                            if (showStartCalendar) showEndCalendar = false
                        }
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Start Date borderless card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SheetSurface,
                    shadowElevation = 0.dp,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        showStartCalendar = !showStartCalendar
                        if (showStartCalendar) showEndCalendar = false
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_coolicon_calendar),
                            contentDescription = "Start Date",
                            tint = PulsePink,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Start Date",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = startDate.format(DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", locale)),
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = TextPrimary
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = showStartCalendar,
                    enter = expandVertically(tween(220)) + fadeIn(tween(220)),
                    exit = shrinkVertically(tween(180)) + fadeOut(tween(180))
                ) {
                    Column {
                        Spacer(modifier = Modifier.height(12.dp))
                        InlineMinimalCalendar(
                            selectedDate = startDate,
                            minDate = null,
                            maxDate = today,
                            locale = locale,
                            onSelectDate = { picked ->
                                startDate = picked
                                if (endDate.isBefore(picked)) endDate = picked
                                showStartCalendar = false
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Period Has Ended Toggle
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Period has ended?",
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = hasEnded,
                        onCheckedChange = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            hasEnded = it
                            if (!it) showEndCalendar = false
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = TextPrimary,
                            checkedTrackColor = PulsePink,
                            uncheckedThumbColor = TextSecondary,
                            uncheckedTrackColor = SheetSwitchTrack
                        )
                    )
                }

                if (hasEnded) {
                    Spacer(modifier = Modifier.height(12.dp))

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = SheetSurface,
                        shadowElevation = 0.dp,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showEndCalendar = !showEndCalendar
                            if (showEndCalendar) showStartCalendar = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_coolicon_calendar),
                                contentDescription = "End Date",
                                tint = PulsePink,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "End Date",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = endDate.format(DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", locale)),
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = TextPrimary
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = showEndCalendar,
                        enter = expandVertically(tween(220)) + fadeIn(tween(220)),
                        exit = shrinkVertically(tween(180)) + fadeOut(tween(180))
                    ) {
                        Column {
                            Spacer(modifier = Modifier.height(12.dp))
                            InlineMinimalCalendar(
                                selectedDate = endDate,
                                minDate = startDate,
                                maxDate = today,
                                locale = locale,
                                onSelectDate = { picked ->
                                    endDate = picked
                                    showEndCalendar = false
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                interactionSource = saveInteraction,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    val safeEnd = maxOf(startDate, minOf(endDate, today))
                    val finalEndDate = if (hasEnded) safeEnd.toString() else null
                    onSave(startDate.toString(), finalEndDate)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = PulsePink,
                    contentColor = TextPrimary
                ),
                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .graphicsLayer {
                        scaleX = saveScale
                        scaleY = saveScale
                    }
            ) {
                Text(
                    text = "Save Log",
                    color = TextPrimary,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
private fun QuickDatePill(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) PulsePink else SheetSurface,
        shadowElevation = 0.dp,
        onClick = onClick,
        modifier = modifier.height(44.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = TextPrimary,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun InlineMinimalCalendar(
    selectedDate: LocalDate,
    minDate: LocalDate?,
    maxDate: LocalDate,
    locale: java.util.Locale,
    onSelectDate: (LocalDate) -> Unit
) {
    val today = remember { LocalDate.now() }
    val currentMonth = remember(maxDate) { YearMonth.from(maxDate) }
    var displayedMonth by remember(selectedDate) { mutableStateOf(YearMonth.from(selectedDate)) }
    val haptics = LocalHapticFeedback.current
    val monthFormatter = remember(locale) { DateTimeFormatter.ofPattern("MMM yyyy", locale) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = SheetSurface,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedContent(
                    targetState = displayedMonth,
                    transitionSpec = {
                        val forward = targetState > initialState
                        (slideInHorizontally(tween(200)) { if (forward) it / 3 else -it / 3 } + fadeIn(tween(200)))
                            .togetherWith(
                                slideOutHorizontally(tween(200)) { if (forward) -it / 3 else it / 3 } + fadeOut(tween(200))
                            )
                    },
                    label = "SheetMonthHeader"
                ) { month ->
                    Text(
                        text = month.format(monthFormatter),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    val canGoPrev = minDate == null || displayedMonth.isAfter(YearMonth.from(minDate))
                    val prevInteraction = remember { MutableInteractionSource() }
                    val prevPressed by prevInteraction.collectIsPressedAsState()
                    val prevScale by animateFloatAsState(
                        targetValue = if (prevPressed && canGoPrev) 0.92f else 1f,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "SheetPrevScale"
                    )
                    IconButton(
                        interactionSource = prevInteraction,
                        enabled = canGoPrev,
                        onClick = {
                            if (canGoPrev) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                displayedMonth = displayedMonth.minusMonths(1)
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .graphicsLayer {
                                scaleX = prevScale
                                scaleY = prevScale
                            }
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_coolicon_chevron_left),
                            contentDescription = "Previous month",
                            tint = if (canGoPrev) TextPrimary else SheetFutureDim,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    val canGoNext = displayedMonth.isBefore(currentMonth)
                    val nextInteraction = remember { MutableInteractionSource() }
                    val nextPressed by nextInteraction.collectIsPressedAsState()
                    val nextScale by animateFloatAsState(
                        targetValue = if (nextPressed && canGoNext) 0.92f else 1f,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "SheetNextScale"
                    )
                    IconButton(
                        interactionSource = nextInteraction,
                        enabled = canGoNext,
                        onClick = {
                            if (canGoNext) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                displayedMonth = displayedMonth.plusMonths(1)
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .graphicsLayer {
                                scaleX = nextScale
                                scaleY = nextScale
                            }
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_coolicon_chevron_right),
                            contentDescription = "Next month",
                            tint = if (canGoNext) TextPrimary else SheetFutureDim,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val weekdays = listOf("M", "T", "W", "T", "F", "S", "S")
            Row(modifier = Modifier.fillMaxWidth()) {
                weekdays.forEach { dayLabel ->
                    Text(
                        text = dayLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = SheetMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            AnimatedContent(
                targetState = displayedMonth,
                transitionSpec = {
                    val forward = targetState > initialState
                    (slideInHorizontally(tween(200)) { if (forward) it / 4 else -it / 4 } + fadeIn(tween(200)))
                        .togetherWith(
                            slideOutHorizontally(tween(200)) { if (forward) -it / 4 else it / 4 } + fadeOut(tween(200))
                        )
                },
                label = "SheetCalendarGrid"
            ) { month ->
                val firstDayOfMonth = month.atDay(1)
                val leadingEmptyCells = firstDayOfMonth.dayOfWeek.value - 1
                val daysInMonth = month.lengthOfMonth()
                val totalCells = leadingEmptyCells + daysInMonth
                val rowCount = (totalCells + 6) / 7

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    for (rowIndex in 0 until rowCount) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            for (colIndex in 0 until 7) {
                                val cellIndex = rowIndex * 7 + colIndex
                                val dayOfMonth = cellIndex - leadingEmptyCells + 1
                                if (dayOfMonth in 1..daysInMonth) {
                                    val date = month.atDay(dayOfMonth)
                                    val isSelected = date == selectedDate
                                    val isToday = date == today
                                    val isBlocked = date.isAfter(maxDate) ||
                                        date.isAfter(today) ||
                                        (minDate != null && date.isBefore(minDate))

                                    val popScale by animateFloatAsState(
                                        targetValue = if (isSelected) 1f else 0.85f,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMedium
                                        ),
                                        label = "CalendarDayPop"
                                    )

                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(38.dp)
                                            .then(
                                                if (!isBlocked) {
                                                    Modifier.clickable(
                                                        interactionSource = remember { MutableInteractionSource() },
                                                        indication = null
                                                    ) {
                                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        onSelectDate(date)
                                                    }
                                                } else {
                                                    Modifier
                                                }
                                            )
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .graphicsLayer {
                                                    if (isSelected) {
                                                        scaleX = popScale
                                                        scaleY = popScale
                                                    }
                                                }
                                                .clip(CircleShape)
                                                .background(
                                                    when {
                                                        isSelected -> PulsePink
                                                        isToday -> PulsePink.copy(alpha = 0.14f)
                                                        else -> Color.Transparent
                                                    }
                                                )
                                        )

                                        Text(
                                            text = dayOfMonth.toString(),
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontSize = 13.sp,
                                                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = when {
                                                isSelected -> TextPrimary
                                                isBlocked -> SheetFutureDim
                                                isToday -> PulsePink
                                                else -> TextPrimary
                                            }
                                        )

                                        if (isToday && !isSelected) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.BottomCenter)
                                                    .padding(bottom = 4.dp)
                                                    .size(4.dp)
                                                    .clip(CircleShape)
                                                    .background(PulsePink)
                                            )
                                        }
                                    }
                                } else {
                                    Spacer(modifier = Modifier.weight(1f).height(38.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
