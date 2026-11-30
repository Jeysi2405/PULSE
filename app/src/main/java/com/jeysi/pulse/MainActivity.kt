package com.jeysi.pulse

import android.Manifest
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.jeysi.pulse.data.local.PulseDatabase
import com.jeysi.pulse.data.repository.PulseRepository
import com.jeysi.pulse.ui.navigation.PulseBottomBar
import com.jeysi.pulse.ui.navigation.Screen
import com.jeysi.pulse.ui.screens.CalendarScreen
import com.jeysi.pulse.ui.screens.HomeScreen
import com.jeysi.pulse.ui.screens.InsightsScreen
import com.jeysi.pulse.ui.screens.ProfileScreen
import com.jeysi.pulse.ui.viewmodel.PulseViewModel
import com.yourpackage.pulse.ui.theme.PULSETheme

class MainActivity : ComponentActivity() {

    private val requestNotificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private val viewModel: PulseViewModel by viewModels {
        val database = PulseDatabase.getDatabase(applicationContext)
        val repository = PulseRepository(database.pulseDao())
        PulseViewModel.Factory(application, repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT
            )
        )
        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val navController = rememberNavController()

            PULSETheme {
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
                                HomeScreen(
                                    uiState = uiState,
                                    onLogPeriod = viewModel::logPeriod,
                                    onSaveDailyLog = viewModel::saveDailyLog
                                )
                            }
                            composable(Screen.Calendar.route) {
                                CalendarScreen(
                                    uiState = uiState,
                                    onSaveDailyLog = viewModel::saveDailyLog
                                )
                            }
                            composable(Screen.Insights.route) {
                                InsightsScreen(
                                    uiState = uiState,
                                    onDeletePeriod = viewModel::deletePeriod
                                )
                            }
                            composable(Screen.Profile.route) {
                                ProfileScreen(
                                    uiState = uiState,
                                    onUpdateSettings = { cycleLength, periodLength, remindersEnabled ->
                                        if (remindersEnabled) {
                                            requestNotificationPermission()
                                        }
                                        viewModel.updateSettings(cycleLength, periodLength, remindersEnabled)
                                    },
                                    onClearData = viewModel::clearAllData
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
