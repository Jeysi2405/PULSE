package com.jeysi.pulse.ui.components

import androidx.annotation.DrawableRes
import com.jeysi.pulse.R

/** Single source of truth for symptom icons, shared by the logging sheet and Insights. */
@DrawableRes
fun symptomIcon(symptom: String): Int = when (symptom) {
    "Cramps" -> R.drawable.ic_coolicon_zap
    "Headache" -> R.drawable.ic_coolicon_brain
    "Bloating" -> R.drawable.ic_coolicon_wind
    "Mood Swings" -> R.drawable.ic_coolicon_smile
    "Fatigue" -> R.drawable.ic_coolicon_moon
    "Acne" -> R.drawable.ic_coolicon_sparkles
    else -> R.drawable.ic_coolicon_info
}
