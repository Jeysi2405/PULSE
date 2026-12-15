package com.jeysi.pulse.ui.screens

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeysi.pulse.R
import com.jeysi.pulse.data.local.entity.DailyLogEntity
import com.jeysi.pulse.ui.components.LogPeriodSheet
import com.jeysi.pulse.ui.components.SexLogSheet
import com.jeysi.pulse.ui.components.SymptomsEnergySheet
import com.jeysi.pulse.ui.components.animatedIconClick
import com.jeysi.pulse.ui.viewmodel.PulseUiState
import com.yourpackage.pulse.ui.theme.FertileTeal
import com.yourpackage.pulse.ui.theme.ObsidianBg
import com.yourpackage.pulse.ui.theme.PulsePink
import com.yourpackage.pulse.ui.theme.TextPrimary
import com.yourpackage.pulse.ui.theme.TextSecondary
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit

/** Energy value stored by default; treated as "not logged" unless other symptom data exists. */
private const val DEFAULT_ENERGY_LEVEL = 3

private val MatteSurface = Color(0xFF141318)
private val MatteTrack = Color(0xFF24222C)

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

    val today = remember { LocalDate.now() }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val pagerState = rememberPagerState(initialPage = 1000, pageCount = { 2000 })

    var lastSettledPage by remember { mutableIntStateOf(pagerState.settledPage) }
    LaunchedEffect(pagerState.settledPage) {
        if (pagerState.settledPage != lastSettledPage) {
            lastSettledPage = pagerState.settledPage
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    var selectedDate by remember { mutableStateOf<LocalDate?>(null) }
    val activeDate = selectedDate ?: today
    val activeDateStr = activeDate.toString()
    val activeLog = uiState.dailyLogs.find { it.date == activeDateStr }
    val summaryLabels = remember(activeLog) { activeLog?.summaryLabels().orEmpty() }
    val hasSymptomLog = activeLog?.hasSymptomData() == true
    val hasSexLog = activeLog?.hasSexData() == true
    val periodButtonLabel = if (uiState.cycleSummary.isActivePeriod) "Edit period" else "Log period"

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
            "$m1 - $m2"
        } else {
            val m1 = firstDay.format(DateTimeFormatter.ofPattern("MMM yyyy", locale))
            val m2 = lastDay.format(DateTimeFormatter.ofPattern("MMM yyyy", locale))
            "$m1 - $m2"
        }
    }

    val dateFormatter = remember { DateTimeFormatter.ISO_LOCAL_DATE }

    val isActivePeriodForWash = (uiState.cycleSummary.isActivePeriod && activeDate == today) ||
        uiState.periodLogs.any { log ->
            try {
                val s = LocalDate.parse(log.startDate, dateFormatter)
                val e = log.endDate?.takeIf { it.isNotBlank() }?.let { LocalDate.parse(it, dateFormatter) }
                if (e != null) !activeDate.isBefore(s) && !activeDate.isAfter(e) else activeDate == s
            } catch (_: Exception) {
                false
            }
        }
    val isFertileForWash = activeDate in uiState.cycleSummary.fertileWindowDates ||
        activeDate in uiState.cycleSummary.ovulationDates
    val topWashColor = when {
        isActivePeriodForWash -> Color(0xFF160C11)
        isFertileForWash -> Color(0xFF0B1516)
        else -> Color(0xFF121017)
    }
    val animatedTopWash by animateColorAsState(
        targetValue = topWashColor,
        animationSpec = tween(durationMillis = 280),
        label = "TopWash"
    )
    val backgroundBrush = Brush.verticalGradient(
        0.0f to animatedTopWash,
        0.25f to ObsidianBg,
        1.0f to ObsidianBg
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundBrush)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Header with compact month title and optional "Today" jump pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = monthYearTitle,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp
                    ),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                if (pagerState.currentPage != 1000 || activeDate != today) {
                    val todayInteraction = remember { MutableInteractionSource() }
                    val todayPressed by todayInteraction.collectIsPressedAsState()
                    val todayScale by animateFloatAsState(
                        targetValue = if (todayPressed) 0.96f else 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "TodayPillScale"
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MatteSurface,
                        shadowElevation = 0.dp,
                        interactionSource = todayInteraction,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedDate = null
                            scope.launch {
                                pagerState.animateScrollToPage(1000)
                            }
                        },
                        modifier = Modifier.graphicsLayer {
                            scaleX = todayScale
                            scaleY = todayScale
                        }
                    ) {
                        Text(
                            text = "Today",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = PulsePink,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Swipeable 7-day horizontal week strip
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
                        val dayLetter = day.dayOfWeek.getDisplayName(TextStyle.NARROW, locale)

                        val isPeriodDay = uiState.periodLogs.any { log ->
                            try {
                                val s = LocalDate.parse(log.startDate, dateFormatter)
                                val e = log.endDate?.takeIf { it.isNotBlank() }?.let { LocalDate.parse(it, dateFormatter) }
                                if (e != null) {
                                    !day.isBefore(s) && !day.isAfter(e)
                                } else {
                                    day == s
                                }
                            } catch (_: Exception) {
                                false
                            }
                        }

                        val isFertileDay = day in uiState.fertileWindowDates || day in uiState.ovulationDates
                        val isFutureDay = day.isAfter(today)

                        val selectedCircleScale by animateFloatAsState(
                            targetValue = if (isSelectedDay) 1f else 0.85f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "DayCircleScale"
                        )

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .then(if (isFutureDay) Modifier.alpha(0.35f) else Modifier)
                                .then(
                                    if (!isFutureDay) {
                                        Modifier.clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            selectedDate = day
                                        }
                                    } else {
                                        Modifier
                                    }
                                )
                                .padding(vertical = 4.dp)
                        ) {
                            Text(
                                text = if (isToday) "Today" else dayLetter,
                                fontSize = 11.sp,
                                fontWeight = if (isToday || isSelectedDay) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelectedDay || isToday) TextPrimary else TextSecondary
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(36.dp)
                                    .graphicsLayer {
                                        if (isSelectedDay) {
                                            scaleX = selectedCircleScale
                                            scaleY = selectedCircleScale
                                        }
                                    }
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isSelectedDay -> PulsePink
                                            isToday -> PulsePink.copy(alpha = 0.16f)
                                            else -> Color.Transparent
                                        }
                                    )
                            ) {
                                Text(
                                    text = day.dayOfMonth.toString(),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 15.sp,
                                        fontWeight = if (isToday || isSelectedDay) FontWeight.Bold else FontWeight.SemiBold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = when {
                                        isSelectedDay -> TextPrimary
                                        isToday -> PulsePink
                                        else -> TextPrimary
                                    }
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isPeriodDay -> PulsePink
                                            isFertileDay -> FertileTeal
                                            else -> Color.Transparent
                                        }
                                    )
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Centered Hero Card (eliminates empty middle void)
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MatteSurface,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 20.dp)
                ) {
                    MatteHeroSection(
                        uiState = uiState,
                        activeDate = activeDate,
                        today = today,
                        locale = locale,
                        dateFormatter = dateFormatter,
                        summaryLabels = summaryLabels
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Matte Action Dock (equal-width 3-column row)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                QuickActionButton(
                    iconRes = R.drawable.ic_tabler_heart,
                    label = "Sex",
                    isPrimary = false,
                    showBadge = hasSexLog,
                    modifier = Modifier.weight(1f),
                    onClick = { if (!activeDate.isAfter(today)) showSexSheet = true }
                )

                QuickActionButton(
                    iconRes = R.drawable.ic_tabler_sparkles,
                    label = "Symptoms",
                    isPrimary = false,
                    showBadge = hasSymptomLog,
                    modifier = Modifier.weight(1f),
                    onClick = { if (!activeDate.isAfter(today)) showSymptomsSheet = true }
                )

                QuickActionButton(
                    iconRes = R.drawable.ic_tabler_droplet,
                    label = periodButtonLabel,
                    isPrimary = true,
                    modifier = Modifier.weight(1f),
                    onClick = { if (!activeDate.isAfter(today)) showLogPeriodSheet = true }
                )
            }
        }
    }

    // Sheets
    if (showLogPeriodSheet) {
        LogPeriodSheet(
            defaultPeriodLength = uiState.userSettings.defaultPeriodLength,
            initialStartDate = activeDate,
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
}

private data class HeroCopy(
    val statusLabel: String,
    val statusColor: Color,
    val title: String,
    val titleSize: TextUnit,
    val subtitle: String
)

private data class HeroDisplayState(
    val copy: HeroCopy,
    val hasData: Boolean,
    val isActivePeriod: Boolean,
    val activeDayNum: Int,
    val expectedPeriodLen: Int,
    val cycleDay: Int,
    val avgCycleLen: Int,
    val progressFraction: Float,
    val progressColor: Color,
    val pregnancyBadge: String?,
    val isHighFertility: Boolean
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MatteHeroSection(
    uiState: PulseUiState,
    activeDate: LocalDate,
    today: LocalDate,
    locale: java.util.Locale,
    dateFormatter: DateTimeFormatter,
    summaryLabels: List<String>
) {
    val shortDateFmt = remember(locale) { DateTimeFormatter.ofPattern("MMM d", locale) }
    val summary = uiState.cycleSummary

    val activePeriodLog = remember(uiState.periodLogs, activeDate, today, summary.isActivePeriod) {
        uiState.periodLogs.firstOrNull { log ->
            try {
                val start = LocalDate.parse(log.startDate, dateFormatter)
                val end = log.endDate?.takeIf { it.isNotBlank() }?.let { LocalDate.parse(it, dateFormatter) }
                when {
                    end != null -> !activeDate.isBefore(start) && !activeDate.isAfter(end)
                    activeDate == today && summary.isActivePeriod -> !activeDate.isBefore(start)
                    else -> activeDate == start
                }
            } catch (_: Exception) {
                false
            }
        }
    }

    val nextPredictedStart = remember(summary.predictedPeriods, activeDate) {
        summary.predictedPeriods.firstOrNull { !it.startDate.isBefore(activeDate) }?.startDate
            ?: summary.predictedPeriods.firstOrNull()?.startDate
    }

    val daysUntil = if (activeDate == today) {
        summary.daysUntilNextPeriod
    } else {
        nextPredictedStart?.let { ChronoUnit.DAYS.between(activeDate, it).toInt() }
    }

    val avgPeriod = (summary.averagePeriodLength ?: 5).coerceIn(1, 10)
    val avgCycle = (summary.averageCycleLength ?: 28).coerceAtLeast(1)
    val cycleDay = if (activeDate == today) {
        summary.currentCycleDay ?: 1
    } else {
        summary.lastPeriodStartDate?.let {
            ChronoUnit.DAYS.between(it, activeDate).toInt().coerceAtLeast(0) + 1
        } ?: 1
    }

    val hero = when {
        uiState.periodLogs.isEmpty() -> HeroDisplayState(
            copy = HeroCopy(
                statusLabel = "Ready to track",
                statusColor = TextSecondary,
                title = "No period logged",
                titleSize = 34.sp,
                subtitle = "Tap Log period to start predictions"
            ),
            hasData = false,
            isActivePeriod = false,
            activeDayNum = 0,
            expectedPeriodLen = avgPeriod,
            cycleDay = 0,
            avgCycleLen = avgCycle,
            progressFraction = 0f,
            progressColor = PulsePink,
            pregnancyBadge = null,
            isHighFertility = false
        )

        activePeriodLog != null || (activeDate == today && summary.isActivePeriod) -> {
            val start = activePeriodLog?.let {
                try { LocalDate.parse(it.startDate, dateFormatter) } catch (_: Exception) { null }
            }
            val dayNum = if (start != null) {
                ChronoUnit.DAYS.between(start, activeDate).toInt().coerceAtLeast(0) + 1
            } else {
                summary.activePeriodDay ?: 1
            }
            val rem = if (activeDate == today) {
                summary.activePeriodRemainingDays
            } else {
                avgPeriod - dayNum
            }
            val subtitle = if (rem != null && rem > 0) {
                val endEst = activeDate.plusDays(rem.toLong()).format(shortDateFmt)
                "Period · ends ~$endEst"
            } else {
                "Last expected day"
            }
            HeroDisplayState(
                copy = HeroCopy(
                    statusLabel = "Period active",
                    statusColor = PulsePink,
                    title = "Day $dayNum",
                    titleSize = 44.sp,
                    subtitle = subtitle
                ),
                hasData = true,
                isActivePeriod = true,
                activeDayNum = dayNum,
                expectedPeriodLen = maxOf(avgPeriod, dayNum).coerceAtMost(10),
                cycleDay = cycleDay,
                avgCycleLen = avgCycle,
                progressFraction = (dayNum.toFloat() / avgPeriod.toFloat()).coerceIn(0.08f, 1f),
                progressColor = PulsePink,
                pregnancyBadge = "Low chance of pregnancy",
                isHighFertility = false
            )
        }

        activeDate in summary.ovulationDates -> HeroDisplayState(
            copy = HeroCopy(
                statusLabel = "Ovulation day",
                statusColor = FertileTeal,
                title = "Peak fertility",
                titleSize = 40.sp,
                subtitle = nextPredictedStart?.let { "Next period · ~${it.format(shortDateFmt)}" }
                    ?: "Peak fertility window"
            ),
            hasData = true,
            isActivePeriod = false,
            activeDayNum = 0,
            expectedPeriodLen = avgPeriod,
            cycleDay = cycleDay,
            avgCycleLen = avgCycle,
            progressFraction = (cycleDay.toFloat() / avgCycle.toFloat()).coerceIn(0.05f, 1f),
            progressColor = FertileTeal,
            pregnancyBadge = "High chance of pregnancy",
            isHighFertility = true
        )

        activeDate in summary.fertileWindowDates -> HeroDisplayState(
            copy = HeroCopy(
                statusLabel = "Fertile window",
                statusColor = FertileTeal,
                title = "High fertility",
                titleSize = 40.sp,
                subtitle = nextPredictedStart?.let { "Next period · ~${it.format(shortDateFmt)}" }
                    ?: "Fertile window active"
            ),
            hasData = true,
            isActivePeriod = false,
            activeDayNum = 0,
            expectedPeriodLen = avgPeriod,
            cycleDay = cycleDay,
            avgCycleLen = avgCycle,
            progressFraction = (cycleDay.toFloat() / avgCycle.toFloat()).coerceIn(0.05f, 1f),
            progressColor = FertileTeal,
            pregnancyBadge = "High chance of pregnancy",
            isHighFertility = true
        )

        daysUntil != null && daysUntil < 0 -> {
            val lateDays = -daysUntil
            HeroDisplayState(
                copy = HeroCopy(
                    statusLabel = "Next period",
                    statusColor = TextSecondary,
                    title = "$lateDays ${if (lateDays == 1) "day" else "days"} late",
                    titleSize = 40.sp,
                    subtitle = "Tap Log period if it started"
                ),
                hasData = true,
                isActivePeriod = false,
                activeDayNum = 0,
                expectedPeriodLen = avgPeriod,
                cycleDay = cycleDay,
                avgCycleLen = avgCycle,
                progressFraction = 1f,
                progressColor = PulsePink,
                pregnancyBadge = "Low chance of pregnancy",
                isHighFertility = false
            )
        }

        else -> {
            val title = when (daysUntil) {
                null -> "Ready"
                0 -> "Expected today"
                1 -> "In 1 day"
                else -> "In $daysUntil days"
            }
            val titleSize = if (daysUntil == 0) 38.sp else 40.sp
            val subtitle = when (daysUntil) {
                null -> "Keep logging for predictions"
                0 -> "Period expected today"
                else -> nextPredictedStart?.let { "Next period · ~${it.format(shortDateFmt)}" }
                    ?: "Until next period"
            }
            HeroDisplayState(
                copy = HeroCopy(
                    statusLabel = "Next period",
                    statusColor = TextSecondary,
                    title = title,
                    titleSize = titleSize,
                    subtitle = subtitle
                ),
                hasData = true,
                isActivePeriod = false,
                activeDayNum = 0,
                expectedPeriodLen = avgPeriod,
                cycleDay = cycleDay,
                avgCycleLen = avgCycle,
                progressFraction = (cycleDay.toFloat() / avgCycle.toFloat()).coerceIn(0.05f, 1f),
                progressColor = PulsePink,
                pregnancyBadge = "Low chance of pregnancy",
                isHighFertility = false
            )
        }
    }

    val animatedProgress by animateFloatAsState(
        targetValue = hero.progressFraction,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "HeroProgress"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(spring())
            .padding(horizontal = 8.dp)
    ) {
        AnimatedContent(
            targetState = hero.copy,
            transitionSpec = {
                (slideInVertically(tween(220, easing = FastOutSlowInEasing)) { it / 4 } +
                    fadeIn(tween(220, easing = FastOutSlowInEasing)))
                    .togetherWith(
                        slideOutVertically(tween(220, easing = FastOutSlowInEasing)) { -it / 4 } +
                            fadeOut(tween(220, easing = FastOutSlowInEasing))
                    )
            },
            label = "HeroTransition"
        ) { copy ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Borderless Status Label
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(copy.statusColor)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = copy.statusLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.6.sp
                        ),
                        color = copy.statusColor
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Concise Single-Line Hero Title
                Text(
                    text = copy.title,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = copy.titleSize,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-1.2).sp,
                        lineHeight = (copy.titleSize.value + 4f).sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = TextPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Primary Subtitle
                Text(
                    text = copy.subtitle,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        fontFeatureSettings = "tnum"
                    ),
                    color = Color(0xFFB8B4C2),
                    textAlign = TextAlign.Center
                )
            }
        }

        // Minimal Borderless Progress Bar (220.dp wide) with Cycle Day label
        if (hero.hasData) {
            Spacer(modifier = Modifier.height(22.dp))
            if (hero.isActivePeriod) {
                Row(
                    modifier = Modifier.width(220.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (i in 0 until hero.expectedPeriodLen) {
                        val segmentFill by animateFloatAsState(
                            targetValue = if (i < hero.activeDayNum) 1f else 0f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessLow
                            ),
                            label = "SegmentFill$i"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                                .background(MatteTrack)
                        ) {
                            if (segmentFill > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(segmentFill)
                                        .clip(RoundedCornerShape(50))
                                        .background(PulsePink)
                                )
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.width(220.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Day ${hero.cycleDay}",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = hero.progressColor
                    )
                    Text(
                        text = "of ${hero.avgCycleLen}",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal,
                            fontFeatureSettings = "tnum"
                        ),
                        color = TextSecondary
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .width(220.dp)
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MatteTrack)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(animatedProgress)
                            .clip(RoundedCornerShape(50))
                            .background(hero.progressColor)
                    )
                }
            }
        }

        // Borderless Pregnancy Chance Tag
        if (hero.pregnancyBadge != null) {
            Spacer(modifier = Modifier.height(20.dp))
            val badgeBg = if (hero.isHighFertility) Color(0xFF102424) else MatteTrack
            val badgeColor = if (hero.isHighFertility) FertileTeal else Color(0xFFA19CAE)
            val badgeIcon = if (hero.isHighFertility) {
                R.drawable.ic_tabler_flame
            } else {
                R.drawable.ic_tabler_shield_check
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = badgeBg,
                shadowElevation = 0.dp
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(
                        painter = painterResource(badgeIcon),
                        contentDescription = null,
                        tint = badgeColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                        text = hero.pregnancyBadge,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = badgeColor
                    )
                }
            }
        }

        // Compact borderless logged chips (only when selected date has saved logs)
        if (summaryLabels.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                summaryLabels.forEach { label ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MatteTrack,
                        shadowElevation = 0.dp
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Medium
                            ),
                            color = TextPrimary,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionButton(
    @DrawableRes iconRes: Int,
    label: String,
    isPrimary: Boolean,
    modifier: Modifier = Modifier,
    showBadge: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (isPrimary) PulsePink else MatteSurface,
        shadowElevation = 0.dp,
        modifier = modifier
            .height(68.dp)
            .animatedIconClick(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = label,
                    tint = TextPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = if (isPrimary) FontWeight.SemiBold else FontWeight.Medium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (showBadge) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 10.dp, end = 10.dp)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(PulsePink)
                        .semantics { contentDescription = "$label logged" }
                )
            }
        }
    }
}
