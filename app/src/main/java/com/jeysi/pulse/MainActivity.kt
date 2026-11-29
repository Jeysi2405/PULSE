package com.jeysi.pulse

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.jeysi.pulse.ui.navigation.PulseBottomBar
import com.jeysi.pulse.ui.navigation.Screen
import com.jeysi.pulse.ui.screens.CalendarScreen
import com.jeysi.pulse.ui.screens.HomeScreen
import com.jeysi.pulse.ui.screens.InsightsScreen
import com.jeysi.pulse.ui.screens.ProfileScreen
import com.yourpackage.pulse.ui.theme.PULSETheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PULSETheme {
                val navController = rememberNavController()
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        containerColor = MaterialTheme.colorScheme.background,
                        bottomBar = {
                            PulseBottomBar(navController = navController)
                        }
                    ) { innerPadding ->
                        NavHost(
                            navController = navController,
                            startDestination = Screen.Home.route,
                            modifier = Modifier.padding(innerPadding)
                        ) {
                            composable(Screen.Home.route) {
                                HomeScreen()
                            }
                            composable(Screen.Calendar.route) {
                                CalendarScreen()
                            }
                            composable(Screen.Insights.route) {
                                InsightsScreen()
                            }
                            composable(Screen.Profile.route) {
                                ProfileScreen()
                            }
                        }
                    }
                }
            }
        }
    }
}
