package com.jeysi.pulse.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    object Home : Screen("home", "Home", Icons.Outlined.Home)
    object Calendar : Screen("calendar", "Calendar", Icons.Outlined.CalendarToday)
    object Insights : Screen("insights", "Insights", Icons.Outlined.BarChart)
    object Profile : Screen("profile", "Profile", Icons.Outlined.PersonOutline)
}
