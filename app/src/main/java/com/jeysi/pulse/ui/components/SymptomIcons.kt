package com.jeysi.pulse.ui.components

import androidx.annotation.DrawableRes
import com.jeysi.pulse.R

/** Single source of truth for symptom icons, shared by the logging sheet and Insights. */
@DrawableRes
fun symptomIcon(symptom: String): Int = when (symptom) {
    "Cramps" -> R.drawable.ic_lucide_zap
    "Headache" -> R.drawable.ic_lucide_brain
    "Bloating" -> R.drawable.ic_lucide_wind
    "Mood Swings" -> R.drawable.ic_lucide_smile
    "Fatigue" -> R.drawable.ic_lucide_moon
    "Acne" -> R.drawable.ic_lucide_sparkles
    else -> R.drawable.ic_lucide_info
}
