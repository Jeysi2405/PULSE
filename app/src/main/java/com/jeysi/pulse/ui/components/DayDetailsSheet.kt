package com.jeysi.pulse.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeysi.pulse.R
import com.jeysi.pulse.ui.viewmodel.PulseUiState
import com.yourpackage.pulse.ui.theme.FertileTeal
import com.yourpackage.pulse.ui.theme.PulsePink
import com.yourpackage.pulse.ui.theme.TextPrimary
import com.yourpackage.pulse.ui.theme.TextSecondary
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val SheetContainer = Color(0xFF111015)
private val SheetSurface = Color(0xFF1A1820)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayDetailsSheet(
    date: LocalDate,
    uiState: PulseUiState,
    onDismiss: () -> Unit,
    onTogglePeriodDate: (LocalDate) -> Unit,
    onEditSymptoms: () -> Unit,
    onEditSex: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val formattedDate = date.format(DateTimeFormatter.ofPattern("EEE, MMM d, yyyy"))
    val dateString = date.toString()

    val today = remember { LocalDate.now() }
    val isFutureDate = date.isAfter(today)

    val dailyLog = uiState.dailyLogs.find { it.date == dateString }
    val isPeriodDay = uiState.periodLogs.any { log ->
        try {
            val s = LocalDate.parse(log.startDate)
            val e = log.endDate?.takeIf { it.isNotBlank() }?.let { LocalDate.parse(it) }
            if (e != null) {
                !date.isBefore(s) && !date.isAfter(e)
            } else {
                date == s
            }
        } catch (_: Exception) {
            false
        }
    }
    val isPredictedDay = !isPeriodDay && uiState.cycleSummary.predictedPeriods.any { pred ->
        !date.isBefore(pred.startDate) && !date.isAfter(pred.endDate)
    }
    val isOvulationDay = date in uiState.cycleSummary.ovulationDates
    val isFertileDay = date in uiState.cycleSummary.fertileWindowDates

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SheetContainer,
        contentColor = TextPrimary,
        modifier = Modifier.navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            Text(
                text = formattedDate,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Summary Info
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isPeriodDay) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(PulsePink, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Period Day",
                            color = PulsePink,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                } else if (isPredictedDay) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(PulsePink.copy(alpha = 0.5f), CircleShape)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Predicted Period Day",
                            color = PulsePink,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                } else if (isOvulationDay) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(FertileTeal, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Peak Ovulation Day",
                            color = FertileTeal,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                } else if (isFertileDay) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(FertileTeal.copy(alpha = 0.6f), CircleShape)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Fertile Window",
                            color = FertileTeal,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }

                dailyLog?.flowLevel?.let { flow ->
                    Text(
                        text = "Flow: ${flow.replaceFirstChar { it.uppercase() }}",
                        fontSize = 14.sp,
                        color = TextPrimary
                    )
                }

                if (!dailyLog?.symptoms.isNullOrBlank()) {
                    Text(
                        text = "Symptoms: ${dailyLog.symptoms}",
                        fontSize = 14.sp,
                        color = TextPrimary
                    )
                }

                dailyLog?.energyLevel?.let { energy ->
                    Text(
                        text = "Energy Level: $energy / 5",
                        fontSize = 14.sp,
                        color = TextPrimary
                    )
                }

                dailyLog?.sexActivity?.let { sex ->
                    Text(
                        text = "Sexual Activity: $sex",
                        fontSize = 14.sp,
                        color = TextPrimary
                    )
                }

                if (!isPeriodDay && !isPredictedDay && !isOvulationDay && !isFertileDay && dailyLog == null) {
                    Text(
                        text = "No logs recorded for this day.",
                        color = TextSecondary,
                        fontSize = 14.sp
                    )
                }
            }

            if (isFutureDate) {
                Spacer(modifier = Modifier.height(16.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SheetSurface,
                    shadowElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "You can only log today or past dates",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextSecondary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "QUICK ACTIONS",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextSecondary,
                    letterSpacing = 0.5.sp
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Equal-width 3-column matte action dock
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DayActionTile(
                        iconRes = R.drawable.ic_coolicon_droplet,
                        label = if (isPeriodDay) "Remove Period" else "Log Period",
                        containerColor = if (isPeriodDay) PulsePink.copy(alpha = 0.16f) else PulsePink,
                        contentColor = if (isPeriodDay) PulsePink else TextPrimary,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onTogglePeriodDate(date)
                            onDismiss()
                        }
                    )

                    DayActionTile(
                        iconRes = R.drawable.ic_coolicon_sparkles,
                        label = "Symptoms",
                        containerColor = SheetSurface,
                        contentColor = TextPrimary,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onDismiss()
                            onEditSymptoms()
                        }
                    )

                    DayActionTile(
                        iconRes = R.drawable.ic_coolicon_heart,
                        label = "Sex",
                        containerColor = SheetSurface,
                        contentColor = TextPrimary,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onDismiss()
                            onEditSex()
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun DayActionTile(
    @DrawableRes iconRes: Int,
    label: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "DayActionTileScale"
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        shadowElevation = 0.dp,
        interactionSource = interactionSource,
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        modifier = modifier
            .height(68.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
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
                tint = contentColor,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
