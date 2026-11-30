package com.jeysi.pulse.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.jeysi.pulse.data.local.entity.DailyLogEntity
import com.yourpackage.pulse.ui.theme.InkBlack
import com.yourpackage.pulse.ui.theme.MutedGray
import com.yourpackage.pulse.ui.theme.PulsePink
import com.yourpackage.pulse.ui.theme.SoftGray
import com.yourpackage.pulse.ui.theme.SurfaceWhite
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SymptomsEnergySheet(
    existingLog: DailyLogEntity? = null,
    onDismiss: () -> Unit,
    onSave: (DailyLogEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState()
    val today = remember { LocalDate.now().toString() }

    val allSymptoms = listOf("Cramps", "Headache", "Bloating", "Mood Swings", "Fatigue", "Acne")
    val initialSymptoms = remember(existingLog) {
        existingLog?.symptoms?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()
    }
    val selectedSymptoms = remember { mutableStateListOf<String>().apply { addAll(initialSymptoms) } }

    val flows = listOf("Light", "Medium", "Heavy")
    var selectedFlow by remember(existingLog) { mutableStateOf(existingLog?.flowLevel) }

    var energyLevel by remember(existingLog) { mutableIntStateOf(existingLog?.energyLevel ?: 3) }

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
                text = "Log Symptoms & Energy",
                color = InkBlack
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text("Flow Level", color = MutedGray)
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                flows.forEach { flow ->
                    val selected = selectedFlow == flow
                    FilterChip(
                        selected = selected,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedFlow = if (selected) null else flow
                        },
                        label = { Text(flow) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PulsePink,
                            selectedLabelColor = SurfaceWhite
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text("Symptoms", color = MutedGray)
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                allSymptoms.forEach { symptom ->
                    val selected = selectedSymptoms.contains(symptom)
                    FilterChip(
                        selected = selected,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (selected) {
                                selectedSymptoms.remove(symptom)
                            } else {
                                selectedSymptoms.add(symptom)
                            }
                        },
                        label = { Text(symptom) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PulsePink,
                            selectedLabelColor = SurfaceWhite
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text("Energy Level (1 - 5)", color = MutedGray)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                (1..5).forEach { level ->
                    val selected = energyLevel == level
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(if (selected) PulsePink else SoftGray)
                            .bounceClick {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                energyLevel = level
                            }
                    ) {
                        Text(
                            text = level.toString(),
                            color = if (selected) SurfaceWhite else InkBlack
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    val updatedLog = (existingLog ?: DailyLogEntity(date = today)).copy(
                        date = today,
                        flowLevel = selectedFlow,
                        symptoms = selectedSymptoms.joinToString(", "),
                        energyLevel = energyLevel
                    )
                    onSave(updatedLog)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = PulsePink),
                modifier = Modifier
                    .fillMaxWidth()
                    .bounceClick()
            ) {
                Text("Save Daily Log", color = SurfaceWhite)
            }
        }
    }
}
