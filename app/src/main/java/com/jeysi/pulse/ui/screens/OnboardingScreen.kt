package com.jeysi.pulse.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.jeysi.pulse.R
import com.yourpackage.pulse.ui.theme.PULSETheme
import com.yourpackage.pulse.ui.theme.PulsePink
import com.yourpackage.pulse.ui.theme.TextPrimary
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val ONBOARDING_PAGE_COUNT = 3

private val CozyObsidian = Color(0xFF0D0B0F)
private val CozyTopBlush = Color(0xFF1A1016)
private val CozyCard = Color(0xFF17151C)
private val CozyNavCircle = Color(0xFF23202B)
private val CozyDotInactive = Color(0xFF26232F)
private val CozySubtitle = Color(0xFFA8A2B3)
private val CozyMuted = Color(0xFF767085)
private val CozyFutureDim = Color(0xFF3A3645)

private val SoftBlushFg = Color(0xFFFF7AA2)
private val SoftBlushBg = Color(0xFF281820)
private val SoftMintFg = Color(0xFF5EEAD4)
private val SoftMintBg = Color(0xFF132624)
private val SoftLavenderFg = Color(0xFFC4B5FD)
private val SoftLavenderBg = Color(0xFF1F1A2B)

@Composable
fun OnboardingScreen(
    onComplete: (
        lastPeriodStart: LocalDate?,
        cycleLength: Int,
        periodLength: Int,
        enableReminders: Boolean,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val pagerState = rememberPagerState { ONBOARDING_PAGE_COUNT }
    val coroutineScope = rememberCoroutineScope()

    var lastPeriodStart by remember { mutableStateOf<LocalDate?>(null) }
    val cycleLength = 28
    val periodLength = 5
    var enableReminders by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        enableReminders = isGranted
    }

    val handleRemindersToggle: (Boolean) -> Unit = { checked ->
        if (!checked) {
            enableReminders = false
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val isGranted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (isGranted) {
                enableReminders = true
            } else {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            enableReminders = true
        }
    }

    val backgroundBrush = Brush.verticalGradient(
        0.0f to CozyTopBlush,
        0.25f to CozyObsidian,
        1.0f to CozyObsidian
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundBrush)
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            topBar = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = CozyCard,
                        shadowElevation = 0.dp
                    ) {
                        Text(
                            text = "${pagerState.currentPage + 1} / $ONBOARDING_PAGE_COUNT",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = CozySubtitle,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }

                    val skipInteraction = remember { MutableInteractionSource() }
                    val skipPressed by skipInteraction.collectIsPressedAsState()
                    val skipScale by animateFloatAsState(
                        targetValue = if (skipPressed) 0.96f else 1f,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "SkipScale"
                    )
                    TextButton(
                        interactionSource = skipInteraction,
                        modifier = Modifier.graphicsLayer {
                            scaleX = skipScale
                            scaleY = skipScale
                        },
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onComplete(lastPeriodStart, cycleLength, periodLength, enableReminders)
                        }
                    ) {
                        Text(
                            text = "Skip",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Medium
                            ),
                            color = CozyMuted
                        )
                    }
                }
            },
            bottomBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AnimatedDotIndicator(
                        pageCount = ONBOARDING_PAGE_COUNT,
                        currentPage = pagerState.currentPage
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (pagerState.currentPage > 0) {
                            val backInteraction = remember { MutableInteractionSource() }
                            val backPressed by backInteraction.collectIsPressedAsState()
                            val backScale by animateFloatAsState(
                                targetValue = if (backPressed) 0.96f else 1f,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                label = "BackScale"
                            )
                            Button(
                                interactionSource = backInteraction,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    coroutineScope.launch {
                                        pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .graphicsLayer {
                                        scaleX = backScale
                                        scaleY = backScale
                                    },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CozyCard,
                                    contentColor = TextPrimary
                                ),
                                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp)
                            ) {
                                Text(
                                    text = "Back",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                        }

                        val isLastPage = pagerState.currentPage == (ONBOARDING_PAGE_COUNT - 1)
                        val nextInteraction = remember { MutableInteractionSource() }
                        val nextPressed by nextInteraction.collectIsPressedAsState()
                        val nextScale by animateFloatAsState(
                            targetValue = if (nextPressed) 0.96f else 1f,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "NextScale"
                        )
                        Button(
                            interactionSource = nextInteraction,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (isLastPage) {
                                    onComplete(
                                        lastPeriodStart,
                                        cycleLength,
                                        periodLength,
                                        enableReminders
                                    )
                                } else {
                                    coroutineScope.launch {
                                        pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .graphicsLayer {
                                    scaleX = nextScale
                                    scaleY = nextScale
                                },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PulsePink,
                                contentColor = TextPrimary
                            ),
                            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp)
                        ) {
                            Text(
                                text = if (isLastPage) "Let's Go" else "Continue",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) { page ->
                when (page) {
                    0 -> WelcomeOverviewStep()
                    1 -> LastPeriodCalendarStep(
                        selectedDate = lastPeriodStart,
                        onSelectDate = { lastPeriodStart = it },
                        onClearDate = { lastPeriodStart = null }
                    )
                    2 -> RemindersStep(
                        remindersEnabled = enableReminders,
                        onRemindersToggle = handleRemindersToggle
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomeOverviewStep() {
    var logoVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { logoVisible = true }
    val logoScale by animateFloatAsState(
        targetValue = if (logoVisible) 1f else 0.92f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "LogoEntranceScale"
    )
    val logoAlpha by animateFloatAsState(
        targetValue = if (logoVisible) 1f else 0f,
        animationSpec = tween(durationMillis = 300),
        label = "LogoEntranceAlpha"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 28.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(R.drawable.pulse_logo),
            contentDescription = "PULSE Logo",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(88.dp)
                .graphicsLayer {
                    scaleX = logoScale
                    scaleY = logoScale
                    alpha = logoAlpha
                }
                .clip(CircleShape)
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Hey, welcome to PULSE",
            style = MaterialTheme.typography.headlineMedium.copy(
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.8).sp
            ),
            color = TextPrimary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Your cozy, private cycle companion.",
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
            color = CozySubtitle,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(34.dp))

        Column(
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            CozyFeatureRow(
                iconRes = R.drawable.ic_coolicon_calendar,
                iconTint = SoftBlushFg,
                bubbleColor = SoftBlushBg,
                title = "Clear predictions",
                description = "Know your next period & fertility in plain English."
            )
            CozyFeatureRow(
                iconRes = R.drawable.ic_coolicon_sparkles,
                iconTint = SoftMintFg,
                bubbleColor = SoftMintBg,
                title = "Quick daily logs",
                description = "Track flow, mood, energy & sex in one tap."
            )
            CozyFeatureRow(
                iconRes = R.drawable.ic_coolicon_lock,
                iconTint = SoftLavenderFg,
                bubbleColor = SoftLavenderBg,
                title = "Strictly private",
                description = "100% offline on your phone. No cloud, no ads."
            )
        }
    }
}

@Composable
private fun CozyFeatureRow(
    @DrawableRes iconRes: Int,
    iconTint: Color,
    bubbleColor: Color,
    title: String,
    description: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(bubbleColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                color = CozySubtitle
            )
        }
    }
}

@Composable
private fun LastPeriodCalendarStep(
    selectedDate: LocalDate?,
    onSelectDate: (LocalDate) -> Unit,
    onClearDate: () -> Unit
) {
    val today = remember { LocalDate.now() }
    val currentMonth = remember(today) { YearMonth.from(today) }
    var displayedMonth by remember { mutableStateOf(currentMonth) }
    val haptics = LocalHapticFeedback.current

    val monthFormatter = remember { DateTimeFormatter.ofPattern("MMM yyyy", Locale.getDefault()) }
    val selectedDateFormatter = remember { DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Last period start?",
            style = MaterialTheme.typography.headlineSmall.copy(
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.6).sp
            ),
            color = TextPrimary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Optional — tap a date to jumpstart predictions.",
            style = MaterialTheme.typography.bodyMedium,
            color = CozySubtitle,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(18.dp))

        // Cute Compact Calendar Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = CozyCard,
            shadowElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                // Header: Month + Transparent Nav Buttons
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
                        label = "MonthHeaderTransition"
                    ) { month ->
                        Text(
                            text = month.format(monthFormatter),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = TextPrimary
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        val prevInteraction = remember { MutableInteractionSource() }
                        val prevPressed by prevInteraction.collectIsPressedAsState()
                        val prevScale by animateFloatAsState(
                            targetValue = if (prevPressed) 0.92f else 1f,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "PrevArrowScale"
                        )
                        IconButton(
                            interactionSource = prevInteraction,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                displayedMonth = displayedMonth.minusMonths(1)
                            },
                            modifier = Modifier
                                .size(44.dp)
                                .graphicsLayer {
                                    scaleX = prevScale
                                    scaleY = prevScale
                                }
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_coolicon_chevron_left),
                                contentDescription = "Previous month",
                                tint = TextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        val canGoNext = displayedMonth.isBefore(currentMonth)
                        val nextArrowInteraction = remember { MutableInteractionSource() }
                        val nextArrowPressed by nextArrowInteraction.collectIsPressedAsState()
                        val nextArrowScale by animateFloatAsState(
                            targetValue = if (nextArrowPressed && canGoNext) 0.92f else 1f,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "NextArrowScale"
                        )
                        IconButton(
                            interactionSource = nextArrowInteraction,
                            onClick = {
                                if (canGoNext) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    displayedMonth = displayedMonth.plusMonths(1)
                                }
                            },
                            enabled = canGoNext,
                            modifier = Modifier
                                .size(44.dp)
                                .graphicsLayer {
                                    scaleX = nextArrowScale
                                    scaleY = nextArrowScale
                                }
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_coolicon_chevron_right),
                                contentDescription = "Next month",
                                tint = if (canGoNext) TextPrimary else CozyFutureDim,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Weekday Row
                val weekdays = listOf("M", "T", "W", "T", "F", "S", "S")
                Row(modifier = Modifier.fillMaxWidth()) {
                    weekdays.forEach { dayLabel ->
                        Text(
                            text = dayLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = CozyMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // 7-Column Date Grid with slide+fade month transition
                AnimatedContent(
                    targetState = displayedMonth,
                    transitionSpec = {
                        val forward = targetState > initialState
                        (slideInHorizontally(tween(200)) { if (forward) it / 4 else -it / 4 } + fadeIn(tween(200)))
                            .togetherWith(
                                slideOutHorizontally(tween(200)) { if (forward) -it / 4 else it / 4 } + fadeOut(tween(200))
                            )
                    },
                    label = "CalendarGridTransition"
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
                                        val isFuture = date.isAfter(today)
                                        val selectedPopScale by animateFloatAsState(
                                            targetValue = if (isSelected) 1f else 0.9f,
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                                stiffness = Spring.StiffnessMedium
                                            ),
                                            label = "DayPopScale"
                                        )

                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(38.dp)
                                                .then(
                                                    if (!isFuture) {
                                                        Modifier.clickable {
                                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            onSelectDate(date)
                                                        }
                                                    } else {
                                                        Modifier
                                                    }
                                                )
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .graphicsLayer {
                                                        if (isSelected) {
                                                            scaleX = selectedPopScale
                                                            scaleY = selectedPopScale
                                                        }
                                                    }
                                                    .clip(CircleShape)
                                                    .background(
                                                        when {
                                                            isSelected -> PulsePink
                                                            isToday -> SoftBlushBg
                                                            else -> Color.Transparent
                                                        }
                                                    )
                                            ) {
                                                Text(
                                                    text = dayOfMonth.toString(),
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        fontSize = 13.sp,
                                                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                                        fontFeatureSettings = "tnum"
                                                    ),
                                                    color = when {
                                                        isSelected -> TextPrimary
                                                        isToday -> PulsePink
                                                        isFuture -> CozyFutureDim
                                                        else -> TextPrimary
                                                    }
                                                )
                                                if (isToday && !isSelected) {
                                                    Box(
                                                        modifier = Modifier
                                                            .align(Alignment.BottomCenter)
                                                            .padding(bottom = 3.dp)
                                                            .size(4.dp)
                                                            .clip(CircleShape)
                                                            .background(PulsePink)
                                                    )
                                                }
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

                Spacer(modifier = Modifier.height(12.dp))

                // Footer inside calendar card
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (selectedDate != null) {
                            "Selected: ${selectedDate.format(selectedDateFormatter)}"
                        } else {
                            "Tap today or any past date"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (selectedDate != null) TextPrimary else CozySubtitle
                    )

                    if (selectedDate != null) {
                        Text(
                            text = "Clear",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = PulsePink,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onClearDate() }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Lightweight inline hint (no bulky box)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_coolicon_sparkles),
                contentDescription = null,
                tint = SoftMintFg,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Tip: Log 2+ periods & daily flow so PULSE learns your rhythm.",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                color = CozySubtitle
            )
        }
    }
}

@Composable
private fun RemindersStep(
    remindersEnabled: Boolean,
    onRemindersToggle: (Boolean) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(SoftBlushBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_coolicon_bell),
                contentDescription = null,
                tint = PulsePink,
                modifier = Modifier.size(30.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Gentle reminders",
            style = MaterialTheme.typography.headlineMedium.copy(
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.8).sp
            ),
            color = TextPrimary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Get a quiet heads-up 2–3 days before your period.",
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
            color = CozySubtitle,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(28.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            color = CozyCard,
            shadowElevation = 0.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Period Reminders",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "Daily check at 9:00 AM",
                        style = MaterialTheme.typography.bodySmall,
                        color = CozySubtitle
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                val haptics = LocalHapticFeedback.current
                Switch(
                    checked = remindersEnabled,
                    onCheckedChange = { checked ->
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onRemindersToggle(checked)
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = TextPrimary,
                        checkedTrackColor = PulsePink,
                        uncheckedThumbColor = CozySubtitle,
                        uncheckedTrackColor = CozyNavCircle
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_coolicon_lock),
                contentDescription = null,
                tint = CozyMuted,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "100% offline · stays on your phone",
                style = MaterialTheme.typography.bodySmall,
                color = CozyMuted
            )
        }
    }
}

@Composable
private fun AnimatedDotIndicator(
    pageCount: Int,
    currentPage: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(pageCount) { index ->
            val isSelected = index == currentPage
            val width by animateDpAsState(
                targetValue = if (isSelected) 24.dp else 8.dp,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "DotWidth"
            )
            val color by animateColorAsState(
                targetValue = if (isSelected) PulsePink else CozyDotInactive,
                animationSpec = tween(durationMillis = 250),
                label = "DotColor"
            )

            Box(
                modifier = Modifier
                    .height(8.dp)
                    .width(width)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun OnboardingScreenPreview() {
    PULSETheme {
        OnboardingScreen(
            onComplete = { _, _, _, _ -> }
        )
    }
}
