package com.jeysi.pulse

import android.Manifest
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.view.animation.PathInterpolator
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.core.animation.doOnEnd
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowInsetsControllerCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.jeysi.pulse.data.local.PulseDatabase
import com.jeysi.pulse.data.repository.PulseRepository
import com.jeysi.pulse.ui.navigation.PulseBottomBar
import com.jeysi.pulse.ui.navigation.Screen
import com.jeysi.pulse.ui.screens.AppLockScreen
import com.jeysi.pulse.ui.screens.CalendarScreen
import com.jeysi.pulse.ui.screens.HomeScreen
import com.jeysi.pulse.ui.screens.InsightsScreen
import com.jeysi.pulse.ui.screens.OnboardingScreen
import com.jeysi.pulse.ui.screens.ProfileScreen
import com.jeysi.pulse.ui.viewmodel.PulseViewModel
import com.jeysi.pulse.worker.UpdateCheckScheduler
import com.yourpackage.pulse.ui.theme.PULSETheme
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {

    private var isLocked by mutableStateOf(false)
    private var shouldAutoCheckUpdate by mutableStateOf(false)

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
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        checkUpdateIntent(intent)

        if (UpdateCheckScheduler.isAutoUpdateNotifyEnabled(this)) {
            UpdateCheckScheduler.schedule(this)
        }

        splashScreen.setKeepOnScreenCondition {
            viewModel.uiState.value.isLoading
        }

        splashScreen.setOnExitAnimationListener { splashScreenView ->
            val targetIcon: View = try {
                splashScreenView.iconView
            } catch (_: Exception) {
                splashScreenView.view
            }
            val exitInterpolator = PathInterpolator(0.4f, 0f, 0.2f, 1f)
            val fadeOut = ObjectAnimator.ofFloat(splashScreenView.view, View.ALPHA, 1f, 0f)
            val scaleX = ObjectAnimator.ofFloat(targetIcon, View.SCALE_X, 1f, 1.06f)
            val scaleY = ObjectAnimator.ofFloat(targetIcon, View.SCALE_Y, 1f, 1.06f)
            AnimatorSet().apply {
                duration = 200L
                interpolator = exitInterpolator
                playTogether(fadeOut, scaleX, scaleY)
                doOnEnd { splashScreenView.remove() }
                start()
            }
        }

        enableEdgeToEdge()

        if (viewModel.uiState.value.userSettings.appLockEnabled) {
            isLocked = true
        }

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val navController = rememberNavController()

            LaunchedEffect(uiState.isLoading) {
                if (!uiState.isLoading && uiState.userSettings.appLockEnabled) {
                    isLocked = true
                }
            }

            LaunchedEffect(uiState.userSettings.appLockEnabled) {
                if (uiState.userSettings.appLockEnabled) {
                    window.setFlags(
                        WindowManager.LayoutParams.FLAG_SECURE,
                        WindowManager.LayoutParams.FLAG_SECURE
                    )
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            val entranceAlpha = remember { Animatable(0f) }
            val entranceScale = remember { Animatable(0.98f) }
            LaunchedEffect(uiState.isLoading) {
                if (!uiState.isLoading) {
                    launch {
                        entranceAlpha.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                        )
                    }
                    launch {
                        entranceScale.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                        )
                    }
                }
            }

            DisposableEffect(Unit) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
                    navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                )
                WindowInsetsControllerCompat(window, window.decorView).apply {
                    isAppearanceLightStatusBars = false
                    isAppearanceLightNavigationBars = false
                }
                onDispose { }
            }

            PULSETheme {
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = entranceAlpha.value
                            scaleX = entranceScale.value
                            scaleY = entranceScale.value
                        },
                    color = MaterialTheme.colorScheme.background
                ) {
                    when {
                        uiState.isLoading -> {
                            Box(modifier = Modifier.fillMaxSize())
                        }

                        isLocked && uiState.userSettings.appLockEnabled -> {
                            AppLockScreen(
                                hasPin = viewModel.hasPin(),
                                onVerifyPin = viewModel::verifyPin,
                                onTriggerBiometric = ::showBiometricPrompt,
                                onUnlocked = { isLocked = false }
                            )
                        }

                        !uiState.userSettings.hasCompletedOnboarding -> {
                            OnboardingScreen(
                                onComplete = viewModel::completeOnboarding
                            )
                        }

                        else -> {
                            val snackbarHostState = remember { SnackbarHostState() }
                            val scope = rememberCoroutineScope()

                            LaunchedEffect(Unit) {
                                viewModel.accuracyEvents.collect { message ->
                                    snackbarHostState.showSnackbar(message)
                                }
                            }

                            LaunchedEffect(shouldAutoCheckUpdate) {
                                if (shouldAutoCheckUpdate) {
                                    navController.navigate(Screen.Profile.route) {
                                        launchSingleTop = true
                                    }
                                }
                            }

                            Scaffold(
                                modifier = Modifier.fillMaxSize(),
                                containerColor = MaterialTheme.colorScheme.background,
                                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                                bottomBar = {
                                    PulseBottomBar(navController = navController)
                                }
                            ) { innerPadding ->
                                NavHost(
                                    navController = navController,
                                    startDestination = Screen.Home.route,
                                    enterTransition = { fadeIn(animationSpec = tween(220)) },
                                    exitTransition = { fadeOut(animationSpec = tween(220)) },
                                    popEnterTransition = { fadeIn(animationSpec = tween(220)) },
                                    popExitTransition = { fadeOut(animationSpec = tween(220)) },
                                    modifier = Modifier.padding(innerPadding)
                                ) {
                                    composable(Screen.Home.route) {
                                        HomeScreen(
                                            uiState = uiState,
                                            onLogPeriod = viewModel::logPeriod,
                                            onTogglePeriodDate = viewModel::togglePeriodDate,
                                            onSaveDailyLog = viewModel::saveDailyLog
                                        )
                                    }
                                    composable(Screen.Calendar.route) {
                                        CalendarScreen(
                                            uiState = uiState,
                                            onLogPeriod = viewModel::logPeriod,
                                            onTogglePeriodDate = viewModel::togglePeriodDate,
                                            onSaveDailyLog = viewModel::saveDailyLog
                                        )
                                    }
                                    composable(Screen.Insights.route) {
                                        InsightsScreen(
                                            uiState = uiState,
                                            onDeletePeriodLog = { log ->
                                                viewModel.deletePeriodLog(log)
                                                scope.launch {
                                                    val result = snackbarHostState.showSnackbar(
                                                        message = "Period log deleted",
                                                        actionLabel = "Undo"
                                                    )
                                                    if (result == SnackbarResult.ActionPerformed) {
                                                        viewModel.restorePeriodLog(log)
                                                    }
                                                }
                                            }
                                        )
                                    }
                                    composable(Screen.Profile.route) {
                                        val triggerCheck = shouldAutoCheckUpdate
                                        LaunchedEffect(triggerCheck) {
                                            if (triggerCheck) {
                                                shouldAutoCheckUpdate = false
                                            }
                                        }
                                        ProfileScreen(
                                            uiState = uiState,
                                            hasPin = viewModel.hasPin(),
                                            autoTriggerUpdateCheck = triggerCheck,
                                            onRequireNotificationPermission = ::requestNotificationPermission,
                                            onUpdateSettings = { cycleLength, periodLength, remindersEnabled, appLockEnabled, themeMode ->
                                                if (remindersEnabled) {
                                                    requestNotificationPermission()
                                                }
                                                viewModel.updateSettings(cycleLength, periodLength, remindersEnabled, appLockEnabled, themeMode)
                                            },
                                            onSavePin = viewModel::savePin,
                                            onExportBackup = { context, uri -> viewModel.exportBackup(context, uri) { _ -> } },
                                            onImportBackup = { context, uri -> viewModel.importBackup(context, uri) { _ -> } },
                                            onExportPdf = { context, uri -> viewModel.exportPdfReport(context, uri) { _ -> } },
                                            onCheckForUpdates = { callback -> viewModel.checkForUpdates(callback) },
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
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        checkUpdateIntent(intent)
    }

    private fun checkUpdateIntent(intent: Intent?) {
        if (intent?.getBooleanExtra("open_update_dialog", false) == true) {
            shouldAutoCheckUpdate = true
        }
    }

    override fun onResume() {
        super.onResume()
        if (viewModel.uiState.value.userSettings.appLockEnabled) {
            isLocked = true
            showBiometricPrompt()
        }
    }

    private fun showBiometricPrompt() {
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
        val canAuthenticate = BiometricManager.from(this).canAuthenticate(authenticators)
        if (canAuthenticate != BiometricManager.BIOMETRIC_SUCCESS) {
            return
        }

        val executor = ContextCompat.getMainExecutor(this)
        val biometricPrompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    isLocked = false
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                }
            }
        )

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("PULSE")
            .setSubtitle("Authenticate to access your cycle data")
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
            .build()

        try {
            biometricPrompt.authenticate(promptInfo)
        } catch (_: Exception) {
        }
    }
}
