package com.jeysi.pulse.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeysi.pulse.data.local.entity.DailyLogEntity
import com.jeysi.pulse.ui.viewmodel.PulseUiState
import com.yourpackage.pulse.ui.theme.InkBlack
import com.yourpackage.pulse.ui.theme.MutedGray
import com.yourpackage.pulse.ui.theme.PulsePink
import com.yourpackage.pulse.ui.theme.SurfaceWhite
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayDetailsSheet(
    date: LocalDate,
    uiState: PulseUiState,
    onDismiss: () -> Unit,
    onLogPeriodStart: (String) -> Unit,
    onEditSymptoms: () -> Unit,
    onEditSex: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState()
    val formattedDate = date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL))
    val dateString = date.toString()

    val dailyLog = uiState.dailyLogs.find { it.date == dateString }
    val isPeriodDay = uiState.periodLogs.any { log ->
        try {
            val s = LocalDate.parse(log.startDate)
            val e = log.endDate?.let { LocalDate.parse(it) }
            if (e != null) {
                !date.isBefore(s) && !date.isAfter(e)
            } else {
                date == s
            }
        } catch (ex: Exception) {
            false
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            Text(
                text = formattedDate,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = InkBlack
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Summary Info
            if (isPeriodDay) {
                Text(
                    text = "• Period Day",
                    color = PulsePink,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            dailyLog?.flowLevel?.let {
                Text(text = "Flow: $it", color = InkBlack)
                Spacer(modifier = Modifier.height(4.dp))
            }

            if (!dailyLog?.symptoms.isNullOrBlank()) {
                Text(text = "Symptoms: ${dailyLog.symptoms}", color = InkBlack)
                Spacer(modifier = Modifier.height(4.dp))
            }

            dailyLog?.energyLevel?.let {
                Text(text = "Energy Level: $it / 5", color = InkBlack)
                Spacer(modifier = Modifier.height(4.dp))
            }

            dailyLog?.sexActivity?.let {
                Text(text = "Sexual Activity: $it", color = InkBlack)
                Spacer(modifier = Modifier.height(4.dp))
            }

            if (!isPeriodDay && dailyLog == null) {
                Text(
                    text = "No logs recorded for this day.",
                    color = MutedGray,
                    fontSize = 14.sp
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Actions
            if (!isPeriodDay) {
                Button(
                    onClick = {
                        onLogPeriodStart(dateString)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PulsePink),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Log Period Starting Today", color = SurfaceWhite)
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onEditSymptoms()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 4.dp)
                ) {
                    Text("Symptoms", color = InkBlack)
                }

                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onEditSex()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 4.dp)
                ) {
                    Text("Sex", color = InkBlack)
                }
            }
        }
    }
}
