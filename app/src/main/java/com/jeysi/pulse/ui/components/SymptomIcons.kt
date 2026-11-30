package com.jeysi.pulse.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Mood
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.ui.graphics.vector.ImageVector

/** Single source of truth for symptom icons, shared by the logging sheet and Insights. */
fun symptomIcon(symptom: String): ImageVector = when (symptom) {
    "Cramps" -> Icons.Outlined.Bolt
    "Headache" -> Icons.Outlined.Psychology
    "Bloating" -> Icons.Outlined.Air
    "Mood Swings" -> Icons.Outlined.Mood
    "Fatigue" -> Icons.Outlined.Bedtime
    "Acne" -> Icons.Outlined.AutoAwesome
    else -> Icons.Outlined.Info
}
