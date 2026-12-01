package com.jeysi.pulse.ui.components

import androidx.annotation.DrawableRes
import com.jeysi.pulse.R

/** Single source of truth for symptom icons, shared by the logging sheet and Insights. */
@DrawableRes
fun symptomIcon(symptom: String): Int = when (symptom) {
    "Cramps" -> R.drawable.ic_tabler_bolt
    "Headache" -> R.drawable.ic_tabler_brain
    "Bloating" -> R.drawable.ic_tabler_wind
    "Mood Swings" -> R.drawable.ic_tabler_mood_smile
    "Fatigue" -> R.drawable.ic_tabler_moon
    "Acne" -> R.drawable.ic_tabler_sparkles
    else -> R.drawable.ic_tabler_info_circle
}
