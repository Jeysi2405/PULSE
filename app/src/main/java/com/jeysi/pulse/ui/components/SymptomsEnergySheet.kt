package com.jeysi.pulse.ui.components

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeysi.pulse.data.local.entity.DailyLogEntity
import com.yourpackage.pulse.ui.theme.PulsePink
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SymptomsEnergySheet(
    existingLog: DailyLogEntity? = null,
    onDismiss: () -> Unit,
    onSave: (DailyLogEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val targetDateStr = remember(existingLog) { existingLog?.date ?: LocalDate.now().toString() }

    val locale = LocalConfiguration.current.locales[0]
    val formattedDate = remember(targetDateStr, locale) {
        try {
            LocalDate.parse(targetDateStr).format(DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", locale))
        } catch (_: Exception) {
            targetDateStr
        }
    }

    val flows = listOf("None", "Spotting", "Light", "Medium", "Heavy")
    var selectedFlow by remember(existingLog) { mutableStateOf(existingLog?.flowLevel ?: "None") }

    val allSymptoms = listOf("Cramps", "Headache", "Bloating", "Mood Swings", "Fatigue", "Acne")

    val initialSymptoms = remember(existingLog) {
        existingLog?.symptoms?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()
    }
    val selectedSymptoms = remember { mutableStateListOf<String>().apply { addAll(initialSymptoms) } }

    var energyLevel by remember(existingLog) { mutableIntStateOf(existingLog?.energyLevel ?: 3) }

    val haptics = LocalHapticFeedback.current

    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant
    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = surfaceVariant,
        labelColor = onSurface,
        iconColor = onSurfaceVariant,
        selectedContainerColor = PulsePink,
        selectedLabelColor = onPrimary,
        selectedLeadingIconColor = onPrimary
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            // Header Block
            Text(
                text = "Log Symptoms & Energy",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = formattedDate,
                style = MaterialTheme.typography.bodyMedium,
                color = onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Scrollable Content
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
            ) {
                // Flow Level Section: full-width 5-column compact row so all options are visible
                Text(
                    text = "Flow Level",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    flows.forEach { flow ->
                        val selected = selectedFlow == flow
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) PulsePink else surfaceVariant,
                            border = BorderStroke(
                                1.dp,
                                if (selected) PulsePink else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            ),
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedFlow = flow
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = flow,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) onPrimary else onSurface,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Symptoms Section
                Text(
                    text = "Symptoms",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = onSurfaceVariant
                )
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
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(symptomIcon(symptom)),
                                    contentDescription = symptom,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = chipColors,
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                selectedBorderColor = PulsePink
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // 5-segment Energy Level Bar with progressive pink fill up to the selected level
                Text(
                    text = "Energy Level (1 - 5)",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        (1..5).forEach { level ->
                            val isSelected = energyLevel == level
                            val isFilled = level <= energyLevel
                            // Tint ramps from 30% to 70% across the filled segments below the selection.
                            val tintAlpha = 0.30f + 0.40f * ((level - 1) / 4f)
                            val segmentColor = when {
                                isSelected -> PulsePink
                                isFilled -> PulsePink.copy(alpha = tintAlpha)
                                else -> surfaceVariant
                            }
                            val textColor = when {
                                isSelected -> onPrimary
                                isFilled -> onSurface
                                else -> onSurfaceVariant
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(surfaceVariant)
                                    .background(segmentColor)
                                    .bounceClick {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        energyLevel = level
                                    }
                            ) {
                                Text(
                                    text = level.toString(),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = textColor
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Low", style = MaterialTheme.typography.labelSmall, color = onSurfaceVariant)
                        Text("High", style = MaterialTheme.typography.labelSmall, color = onSurfaceVariant)
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Footer CTA Button
            Button(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    val updatedLog = (existingLog ?: DailyLogEntity(date = targetDateStr)).copy(
                        date = targetDateStr,
                        flowLevel = if (selectedFlow == "None") null else selectedFlow,
                        symptoms = selectedSymptoms.joinToString(", "),
                        energyLevel = energyLevel
                    )
                    onSave(updatedLog)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = PulsePink,
                    contentColor = onPrimary
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .bounceClick()
            ) {
                Text(
                    text = "Save Log",
                    color = onPrimary,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}
