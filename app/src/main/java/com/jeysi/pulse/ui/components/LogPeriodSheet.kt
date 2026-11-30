package com.jeysi.pulse.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.yourpackage.pulse.ui.theme.InkBlack
import com.yourpackage.pulse.ui.theme.PulsePink
import com.yourpackage.pulse.ui.theme.SurfaceWhite
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogPeriodSheet(
    defaultPeriodLength: Int = 5,
    onDismiss: () -> Unit,
    onSave: (startDate: String, endDate: String?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState()
    val today = remember { LocalDate.now() }

    var startDateText by remember { mutableStateOf(today.toString()) }
    var hasEnded by remember { mutableStateOf(false) }
    var endDateText by remember {
        mutableStateOf(today.plusDays((defaultPeriodLength - 1).coerceAtLeast(1).toLong()).toString())
    }

    val haptics = LocalHapticFeedback.current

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
                text = "Log Period",
                color = InkBlack
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = startDateText,
                onValueChange = { startDateText = it },
                label = { Text("Start Date (YYYY-MM-DD)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Period has ended?",
                    color = InkBlack,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = hasEnded,
                    onCheckedChange = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        hasEnded = it
                    },
                    colors = SwitchDefaults.colors(checkedThumbColor = PulsePink)
                )
            }

            if (hasEnded) {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = endDateText,
                    onValueChange = { endDateText = it },
                    label = { Text("End Date (YYYY-MM-DD)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    val finalEndDate = if (hasEnded && endDateText.isNotBlank()) endDateText else null
                    onSave(startDateText, finalEndDate)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = PulsePink),
                modifier = Modifier
                    .fillMaxWidth()
                    .bounceClick()
            ) {
                Text("Save Period Log", color = SurfaceWhite)
            }
        }
    }
}
