package com.jeysi.pulse.ui.navigation

import androidx.annotation.DrawableRes
import com.jeysi.pulse.R

sealed class Screen(val route: String, val title: String, @DrawableRes val iconRes: Int) {
    object Home : Screen("home", "Home", R.drawable.ic_tabler_home)
    object Calendar : Screen("calendar", "Calendar", R.drawable.ic_tabler_calendar)
    object Insights : Screen("insights", "Insights", R.drawable.ic_tabler_chart_bar)
    object Profile : Screen("profile", "Profile", R.drawable.ic_tabler_user)
}
