package com.jeysi.pulse.ui.screens

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeysi.pulse.R
import com.jeysi.pulse.data.local.entity.DailyLogEntity
import com.jeysi.pulse.ui.components.LogPeriodSheet
import com.jeysi.pulse.ui.components.SexLogSheet
import com.jeysi.pulse.ui.components.SymptomsEnergySheet
import com.jeysi.pulse.ui.components.bounceClick
import com.jeysi.pulse.ui.viewmodel.PulseUiState
import com.yourpackage.pulse.ui.theme.FertileTeal
import com.yourpackage.pulse.ui.theme.GlassBorder
import com.yourpackage.pulse.ui.theme.GlassSurface
import com.yourpackage.pulse.ui.theme.GlassSurfaceVariant
import com.yourpackage.pulse.ui.theme.ObsidianBg
import com.yourpackage.pulse.ui.theme.PulsePink
import com.yourpackage.pulse.ui.theme.PulsePinkGlow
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
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.5).sp
                        ),
                        color = TextPrimary
                    )

                    if (pagerState.currentPage != 1000 || activeDate != today) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = GlassSurfaceVariant,
                            border = BorderStroke(1.dp, GlassBorder),
                            onClick = {
                                selectedDate = null
                                scope.launch {
                                    pagerState.animateScrollToPage(1000)
                                }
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

                            val isFertileDay = day in uiState.fertileWindowDates || day in uiState.ovulationDates
                            val haptic = LocalHapticFeedback.current
                            val isFutureDay = day.isAfter(today)

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .then(if (isFutureDay) Modifier.alpha(0.35f) else Modifier)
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
                                    color = if (isSelectedDay || isToday) TextPrimary else TextSecondary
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
                                                isSelectedDay -> PulsePink.copy(alpha = 0.22f)
                                                isToday -> GlassSurfaceVariant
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
                                            isTodaySelected -> TextPrimary
                                            isSelectedDay -> PulsePink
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

                Spacer(modifier = Modifier.height(20.dp))

                // Atmospheric Minimalist Hero + Cycle Progress Card
                ObsidianHeroAndProgressSection(
                    uiState = uiState,
                    activeDate = activeDate,
                    today = today,
                    locale = locale,
                    dateFormatter = dateFormatter,
                    summaryLabels = summaryLabels
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Smoked-Glass Action Dock (equal-width 3-column row)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                QuickActionButton(
                    iconRes = R.drawable.ic_lucide_heart,
                    label = "Sex",
                    isPrimary = false,
                    showBadge = hasSexLog,
                    modifier = Modifier.weight(1f),
                    onClick = { if (!activeDate.isAfter(today)) showSexSheet = true }
                )

                QuickActionButton(
                    iconRes = R.drawable.ic_lucide_sparkles,
                    label = "Symptoms",
                    isPrimary = false,
                    showBadge = hasSymptomLog,
                    modifier = Modifier.weight(1f),
                    onClick = { if (!activeDate.isAfter(today)) showSymptomsSheet = true }
                )

                QuickActionButton(
                    iconRes = R.drawable.ic_lucide_droplet,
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

private data class HeroDisplayState(
    val eyebrow: String,
    val title: String,
    val heroSub: String?,
    val forecastLine: String,
    val glowColor: Color,
    val pregnancyBadge: String?,
    val isHighFertility: Boolean,
    val progressLabel: String?,
    val progressMilestone: String?,
    val progressFraction: Float,
    val progressBrush: Brush
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ObsidianHeroAndProgressSection(
    uiState: PulseUiState,
    activeDate: LocalDate,
    today: LocalDate,
    locale: java.util.Locale,
    dateFormatter: DateTimeFormatter,
    summaryLabels: List<String>
) {
    val neutralRosePlum = Color(0xFF8B4C70)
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

    val avgPeriod = (summary.averagePeriodLength ?: 5).coerceAtLeast(1)
    val avgCycle = (summary.averageCycleLength ?: 28).coerceAtLeast(1)
    val cycleDay = if (activeDate == today) {
        summary.currentCycleDay ?: 1
    } else {
        summary.lastPeriodStartDate?.let {
            ChronoUnit.DAYS.between(it, activeDate).toInt().coerceAtLeast(0) + 1
        } ?: 1
    }

    val pinkBrush = Brush.horizontalGradient(listOf(PulsePink, PulsePinkGlow))
    val tealBrush = Brush.horizontalGradient(listOf(FertileTeal, Color(0xFF5EEAD4)))

    val hero = when {
        uiState.periodLogs.isEmpty() -> HeroDisplayState(
            eyebrow = "No Period Logged",
            title = "Start Tracking",
            heroSub = null,
            forecastLine = "Log your period to see predictions",
            glowColor = neutralRosePlum,
            pregnancyBadge = null,
            isHighFertility = false,
            progressLabel = null,
            progressMilestone = null,
            progressFraction = 0f,
            progressBrush = pinkBrush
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
            val endEstDate = if (rem != null && rem > 0) activeDate.plusDays(rem.toLong()) else activeDate
            val forecast = if (rem != null && rem > 0) {
                "Likely ends around ${endEstDate.format(shortDateFmt)}"
            } else {
                "Last expected day"
            }
            HeroDisplayState(
                eyebrow = "Period Active",
                title = "Day $dayNum",
                heroSub = "of your period",
                forecastLine = forecast,
                glowColor = PulsePink,
                pregnancyBadge = "Low chance of pregnancy",
                isHighFertility = false,
                progressLabel = "Period Progress • Day $dayNum of $avgPeriod",
                progressMilestone = "Ends ~${endEstDate.format(shortDateFmt)}",
                progressFraction = (dayNum.toFloat() / avgPeriod.toFloat()).coerceIn(0.08f, 1f),
                progressBrush = pinkBrush
            )
        }

        activeDate in summary.ovulationDates -> HeroDisplayState(
            eyebrow = "Ovulation Day",
            title = "Peak Fertility",
            heroSub = null,
            forecastLine = nextPredictedStart?.let { "Expected around ${it.format(shortDateFmt)}" }
                ?: "Peak fertility window",
            glowColor = FertileTeal,
            pregnancyBadge = "High chance of pregnancy",
            isHighFertility = true,
            progressLabel = "Cycle Progress • Day $cycleDay of $avgCycle",
            progressMilestone = nextPredictedStart?.let { "Next ~${it.format(shortDateFmt)}" },
            progressFraction = (cycleDay.toFloat() / avgCycle.toFloat()).coerceIn(0.05f, 1f),
            progressBrush = tealBrush
        )

        activeDate in summary.fertileWindowDates -> HeroDisplayState(
            eyebrow = "Fertile Window",
            title = "High Fertility",
            heroSub = null,
            forecastLine = nextPredictedStart?.let { "Expected around ${it.format(shortDateFmt)}" }
                ?: "Fertile window active",
            glowColor = FertileTeal,
            pregnancyBadge = "High chance of pregnancy",
            isHighFertility = true,
            progressLabel = "Cycle Progress • Day $cycleDay of $avgCycle",
            progressMilestone = nextPredictedStart?.let { "Next ~${it.format(shortDateFmt)}" },
            progressFraction = (cycleDay.toFloat() / avgCycle.toFloat()).coerceIn(0.05f, 1f),
            progressBrush = tealBrush
        )

        daysUntil != null && daysUntil < 0 -> {
            val lateDays = -daysUntil
            HeroDisplayState(
                eyebrow = "Period Late",
                title = "$lateDays ${if (lateDays == 1) "Day" else "Days"} Late",
                heroSub = null,
                forecastLine = "Tap below if your period started",
                glowColor = neutralRosePlum,
                pregnancyBadge = "Low chance of pregnancy",
                isHighFertility = false,
                progressLabel = "Cycle Progress • Day $cycleDay of $avgCycle",
                progressMilestone = nextPredictedStart?.let { "Was ~${it.format(shortDateFmt)}" },
                progressFraction = 1f,
                progressBrush = pinkBrush
            )
        }

        else -> {
            val (title, sub) = when (daysUntil) {
                null -> "Ready" to "prediction ready"
                0 -> "Today" to "period expected"
                1 -> "1 Day" to "until next period"
                else -> "$daysUntil Days" to "until next period"
            }
            val forecast = nextPredictedStart?.let { "Expected around ${it.format(shortDateFmt)}" }
                ?: "Keep logging for predictions"
            HeroDisplayState(
                eyebrow = "Next Period",
                title = title,
                heroSub = sub,
                forecastLine = forecast,
                glowColor = neutralRosePlum,
                pregnancyBadge = "Low chance of pregnancy",
                isHighFertility = false,
                progressLabel = "Cycle Progress • Day $cycleDay of $avgCycle",
                progressMilestone = nextPredictedStart?.let { "Next ~${it.format(shortDateFmt)}" },
                progressFraction = (cycleDay.toFloat() / avgCycle.toFloat()).coerceIn(0.05f, 1f),
                progressBrush = pinkBrush
            )
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(spring())
    ) {
        // Atmospheric Hero Focal Section with multi-layered radial ambient glow
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(hero.glowColor.copy(alpha = 0.22f), Color.Transparent),
                            center = center,
                            radius = size.minDimension * 0.58f
                        ),
                        radius = size.minDimension * 0.58f,
                        center = center
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(hero.glowColor.copy(alpha = 0.10f), Color.Transparent),
                            center = center,
                            radius = size.minDimension * 0.85f
                        ),
                        radius = size.minDimension * 0.85f,
                        center = center
                    )
                }
                .padding(vertical = 22.dp, horizontal = 8.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Status Eyebrow Pill
                Surface(
                    shape = RoundedCornerShape(50),
                    color = GlassSurface,
                    border = BorderStroke(1.dp, GlassBorder)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(hero.glowColor)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = hero.eyebrow,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = TextPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Oversized Hero Display
                Text(
                    text = hero.title,
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontSize = 48.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-1.5).sp,
                        lineHeight = 52.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )

                if (hero.heroSub != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = hero.heroSub,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = hero.forecastLine,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )

                if (hero.pregnancyBadge != null) {
                    Spacer(modifier = Modifier.height(16.dp))
                    val badgeBg = if (hero.isHighFertility) {
                        FertileTeal.copy(alpha = 0.14f)
                    } else {
                        GlassSurface
                    }
                    val badgeBorder = if (hero.isHighFertility) {
                        BorderStroke(1.dp, FertileTeal.copy(alpha = 0.45f))
                    } else {
                        BorderStroke(1.dp, GlassBorder)
                    }
                    val badgeColor = if (hero.isHighFertility) FertileTeal else TextSecondary
                    val badgeIcon = if (hero.isHighFertility) {
                        R.drawable.ic_lucide_flame
                    } else {
                        R.drawable.ic_lucide_shield_check
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = badgeBg,
                        border = badgeBorder
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        ) {
                            Icon(
                                painter = painterResource(badgeIcon),
                                contentDescription = null,
                                tint = badgeColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = hero.pregnancyBadge,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = badgeColor
                            )
                        }
                    }
                }
            }
        }

        // Minimal Plain-English Cycle Progress Card
        if (hero.progressLabel != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = GlassSurface,
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = hero.progressLabel,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = TextPrimary
                        )
                        if (hero.progressMilestone != null) {
                            Text(
                                text = hero.progressMilestone,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = TextSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(GlassSurfaceVariant)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(hero.progressFraction)
                                .clip(RoundedCornerShape(50))
                                .background(hero.progressBrush)
                        )
                    }

                    if (summaryLabels.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = GlassBorder)
                        Spacer(modifier = Modifier.height(12.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            summaryLabels.forEach { label ->
                                val chipIcon = when {
                                    label.endsWith("flow") -> R.drawable.ic_lucide_droplet
                                    label.startsWith("Energy") -> R.drawable.ic_lucide_zap
                                    label == "Protected" -> R.drawable.ic_lucide_shield
                                    label == "Unprotected" -> R.drawable.ic_lucide_heart
                                    else -> R.drawable.ic_lucide_sparkles
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = GlassSurfaceVariant,
                                    border = BorderStroke(1.dp, GlassBorder)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Icon(
                                            painter = painterResource(chipIcon),
                                            contentDescription = null,
                                            tint = PulsePink,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = TextPrimary,
                                            maxLines = 1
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
private fun QuickActionButton(
    @DrawableRes iconRes: Int,
    label: String,
    isPrimary: Boolean,
    modifier: Modifier = Modifier,
    showBadge: Boolean = false,
    onClick: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val shape = RoundedCornerShape(24.dp)
    val primaryBrush = Brush.linearGradient(listOf(PulsePink, Color(0xFFE11D48)))

    Surface(
        shape = shape,
        color = if (isPrimary) Color.Transparent else GlassSurface,
        border = if (isPrimary) null else BorderStroke(1.dp, GlassBorder),
        shadowElevation = 0.dp,
        modifier = modifier
            .height(76.dp)
            .bounceClick {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .then(
                if (isPrimary) Modifier.clip(shape).background(primaryBrush) else Modifier
            )
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = label,
                    tint = TextPrimary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    maxLines = 1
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
