package com.jeysi.pulse.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.jeysi.pulse.BuildConfig
import com.jeysi.pulse.R
import com.jeysi.pulse.data.update.AppUpdater
import com.jeysi.pulse.data.update.DownloadProgressInfo
import com.jeysi.pulse.data.update.UpdateInfo
import com.jeysi.pulse.ui.components.SetPinDialog
import com.jeysi.pulse.ui.components.animatedIconClick
import com.jeysi.pulse.ui.theme.PulseFontFamily
import com.jeysi.pulse.ui.viewmodel.PulseUiState
import com.jeysi.pulse.worker.UpdateCheckScheduler
import com.yourpackage.pulse.ui.theme.PulsePink
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate

private val ProfileCanvas = Color(0xFF0A090C)
private val ProfileCard = Color(0xFF141318)
private val ProfileAccentFill = Color(0xFF1F1E26)

@Composable
fun ProfileScreen(
    uiState: PulseUiState = PulseUiState(),
    hasPin: Boolean = false,
    autoTriggerUpdateCheck: Boolean = false,
    onRequireNotificationPermission: () -> Unit = {},
    onUpdateSettings: (cycleLength: Int, periodLength: Int, remindersEnabled: Boolean, appLockEnabled: Boolean, themeMode: String) -> Unit = { _, _, _, _, _ -> },
    onSavePin: (String) -> Unit = {},
    onExportBackup: (Context, Uri) -> Unit = { _, _ -> },
    onImportBackup: (Context, Uri) -> Unit = { _, _ -> },
    onExportPdf: (Context, Uri) -> Unit = { _, _ -> },
    onCheckForUpdates: ((UpdateInfo) -> Unit) -> Unit = {},
    onClearData: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showResetDialog by remember { mutableStateOf(false) }
    var showSetPinDialog by remember { mutableStateOf(false) }
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var updateResult by remember { mutableStateOf<UpdateInfo?>(null) }

    var updateNotifyEnabled by remember {
        mutableStateOf(UpdateCheckScheduler.isAutoUpdateNotifyEnabled(context))
    }

    var downloadJob by remember { mutableStateOf<Job?>(null) }
    var isDownloading by remember { mutableStateOf(false) }
    var downloadProgressInfo by remember { mutableStateOf<DownloadProgressInfo?>(null) }
    var downloadError by remember { mutableStateOf<String?>(null) }
    var pendingApkFile by remember { mutableStateOf<File?>(null) }

    LaunchedEffect(autoTriggerUpdateCheck) {
        if (autoTriggerUpdateCheck && !isCheckingUpdate) {
            isCheckingUpdate = true
            try {
                onCheckForUpdates { info ->
                    isCheckingUpdate = false
                    updateResult = info
                }
            } catch (_: Exception) {
                isCheckingUpdate = false
            }
        }
    }

    val unknownAppSourcesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        pendingApkFile?.let { apkFile ->
            if (AppUpdater.canInstallApks(context)) {
                AppUpdater.installApk(context, apkFile)
                pendingApkFile = null
                updateResult = null
            }
        }
    }

    val createJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let { onExportBackup(context, it) }
    }

    val openJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { pendingRestoreUri = it }
    }

    val createPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        uri?.let { onExportPdf(context, it) }
    }

    val currentCycleLength = uiState.userSettings.defaultCycleLength
    val currentPeriodLength = uiState.userSettings.defaultPeriodLength
    val currentRemindersEnabled = uiState.userSettings.remindersEnabled
    val currentAppLockEnabled = uiState.userSettings.appLockEnabled
    val currentThemeMode = uiState.userSettings.themeMode

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ProfileCanvas)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp)
    ) {
        Text(
            text = "Profile",
            fontFamily = PulseFontFamily,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Personal Cycle Profile Header Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = ProfileCard
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(ProfileAccentFill),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_tabler_user),
                            contentDescription = "Cycle Profile",
                            tint = PulsePink,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = "My Cycle Profile",
                            fontFamily = PulseFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Offline on this device",
                            fontFamily = PulseFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ProfileStatColumn(
                        value = uiState.periodLogs.size.toString(),
                        label = "Cycles",
                        modifier = Modifier.weight(1f)
                    )
                    ProfileStatColumn(
                        value = uiState.cycleSummary.averageCycleLength?.let { "${it}d" } ?: "--",
                        label = "Avg Cycle",
                        modifier = Modifier.weight(1f)
                    )
                    ProfileStatColumn(
                        value = uiState.cycleSummary.averagePeriodLength?.let { "${it}d" } ?: "--",
                        label = "Avg Period",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Reminders & Security Section
        SectionHeader("Reminders & Security")
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = ProfileCard
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ProfileToggleRow(
                    iconRes = R.drawable.ic_tabler_bell,
                    title = "Daily Reminders",
                    checked = currentRemindersEnabled,
                    onCheckedChange = { enabled ->
                        onUpdateSettings(currentCycleLength, currentPeriodLength, enabled, currentAppLockEnabled, currentThemeMode)
                    }
                )

                ProfileToggleRow(
                    iconRes = R.drawable.ic_tabler_download,
                    title = "Update Notifications",
                    checked = updateNotifyEnabled,
                    onCheckedChange = { enabled ->
                        updateNotifyEnabled = enabled
                        if (enabled) {
                            onRequireNotificationPermission()
                        }
                        UpdateCheckScheduler.setAutoUpdateNotifyEnabled(context, enabled)
                    }
                )

                ProfileToggleRow(
                    iconRes = R.drawable.ic_tabler_lock,
                    title = "App Lock",
                    checked = currentAppLockEnabled && hasPin,
                    onCheckedChange = { enabled ->
                        if (enabled && !hasPin) {
                            showSetPinDialog = true
                        } else {
                            onUpdateSettings(currentCycleLength, currentPeriodLength, currentRemindersEnabled, enabled, currentThemeMode)
                        }
                    }
                )

                if (currentAppLockEnabled) {
                    ProfileActionRow(
                        iconRes = R.drawable.ic_tabler_shield,
                        title = "Change PIN",
                        onClick = { showSetPinDialog = true }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Backup & Reports Section
        SectionHeader("Backup & Reports")
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = ProfileCard
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ProfileActionRow(
                    iconRes = R.drawable.ic_tabler_upload,
                    title = "Export JSON Backup",
                    onClick = {
                        val fileName = "pulse_backup_${LocalDate.now()}.json"
                        createJsonLauncher.launch(fileName)
                    }
                )

                ProfileActionRow(
                    iconRes = R.drawable.ic_tabler_rotate_clockwise,
                    title = "Restore JSON Backup",
                    onClick = {
                        openJsonLauncher.launch(arrayOf("application/json"))
                    }
                )

                ProfileActionRow(
                    iconRes = R.drawable.ic_tabler_file_text,
                    title = "Export Doctor Report (PDF)",
                    onClick = {
                        val fileName = "pulse_health_report_${LocalDate.now()}.pdf"
                        createPdfLauncher.launch(fileName)
                    }
                )

                ProfileActionRow(
                    iconRes = R.drawable.ic_tabler_trash,
                    title = "Clear All Data",
                    titleColor = PulsePink,
                    iconTint = PulsePink,
                    onClick = { showResetDialog = true }
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // About Section
        SectionHeader("About")
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = ProfileCard
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "PULSE",
                        fontFamily = PulseFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Version ${BuildConfig.VERSION_NAME}",
                        fontFamily = PulseFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                ProfileActionRow(
                    iconRes = R.drawable.ic_tabler_refresh,
                    title = if (isCheckingUpdate) "Checking for updates..." else "Check for Updates",
                    enabled = !isCheckingUpdate,
                    onClick = {
                        isCheckingUpdate = true
                        try {
                            onCheckForUpdates { info ->
                                isCheckingUpdate = false
                                updateResult = info
                            }
                        } catch (_: Exception) {
                            isCheckingUpdate = false
                        }
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
    }

    // Update Result Dialog
    updateResult?.let { info ->
        Dialog(
            onDismissRequest = {
                if (!isDownloading) {
                    downloadJob?.cancel()
                    isDownloading = false
                    downloadError = null
                    pendingApkFile = null
                    updateResult = null
                }
            }
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = ProfileCard,
                shadowElevation = 0.dp
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Text(
                        text = when {
                            isDownloading -> "Downloading Update..."
                            downloadError != null -> "Download Failed"
                            info.isUpdateAvailable -> "Update Available!"
                            else -> "PULSE is Up to Date"
                        },
                        fontFamily = PulseFontFamily,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    when {
                        isDownloading -> {
                            val progressInfo = downloadProgressInfo
                            if (progressInfo != null && progressInfo.progress >= 0f) {
                                LinearProgressIndicator(
                                    progress = { progressInfo.progress },
                                    modifier = Modifier.fillMaxWidth(),
                                    color = PulsePink
                                )
                            } else {
                                LinearProgressIndicator(
                                    modifier = Modifier.fillMaxWidth(),
                                    color = PulsePink
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = progressInfo?.formattedProgressText ?: "Downloading...",
                                fontFamily = PulseFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        downloadError != null -> {
                            Text(
                                text = downloadError ?: "An error occurred during download.",
                                fontFamily = PulseFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Normal,
                                color = PulsePink
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "You can download the update directly from GitHub.",
                                fontFamily = PulseFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        info.isUpdateAvailable -> {
                            Text(
                                text = "PULSE v${info.latestVersion} is available.",
                                fontFamily = PulseFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (!info.releaseNotes.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "What's New:",
                                    fontFamily = PulseFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = info.releaseNotes,
                                    fontFamily = PulseFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 6
                                )
                            }
                        }

                        else -> {
                            Text(
                                text = "You are currently using the latest version of PULSE (v${BuildConfig.VERSION_NAME}).",
                                fontFamily = PulseFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    when {
                        isDownloading -> {
                            Button(
                                onClick = {
                                    downloadJob?.cancel()
                                    isDownloading = false
                                    downloadProgressInfo = null
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ProfileAccentFill),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Text(
                                    text = "Cancel",
                                    fontFamily = PulseFontFamily,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        downloadError != null -> {
                            Button(
                                onClick = {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(info.releaseUrl))
                                    context.startActivity(intent)
                                    downloadError = null
                                    updateResult = null
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = PulsePink),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Text(
                                    text = "Open GitHub",
                                    fontFamily = PulseFontFamily,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    downloadError = null
                                    updateResult = null
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ProfileAccentFill),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Text(
                                    text = "Close",
                                    fontFamily = PulseFontFamily,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        info.isUpdateAvailable -> {
                            if (info.apkDownloadUrl != null) {
                                Button(
                                    onClick = {
                                        downloadJob = scope.launch {
                                            isDownloading = true
                                            downloadProgressInfo = null
                                            downloadError = null

                                            val result = AppUpdater.downloadApk(context, info.apkDownloadUrl) { progressInfo ->
                                                downloadProgressInfo = progressInfo
                                            }

                                            isDownloading = false
                                            result.onSuccess { apkFile ->
                                                pendingApkFile = apkFile
                                                if (AppUpdater.canInstallApks(context)) {
                                                    AppUpdater.installApk(context, apkFile)
                                                    pendingApkFile = null
                                                    updateResult = null
                                                } else {
                                                    unknownAppSourcesLauncher.launch(
                                                        AppUpdater.createManageUnknownAppSourcesIntent(context)
                                                    )
                                                }
                                            }.onFailure { ex ->
                                                if (ex.message != "Download cancelled") {
                                                    downloadError = ex.message ?: "Download failed"
                                                }
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = PulsePink),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                ) {
                                    Text(
                                        text = "Download & Install",
                                        fontFamily = PulseFontFamily,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            } else {
                                Button(
                                    onClick = {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(info.releaseUrl))
                                        context.startActivity(intent)
                                        updateResult = null
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = PulsePink),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                ) {
                                    Text(
                                        text = "View Release",
                                        fontFamily = PulseFontFamily,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { updateResult = null },
                                colors = ButtonDefaults.buttonColors(containerColor = ProfileAccentFill),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Text(
                                    text = "Cancel",
                                    fontFamily = PulseFontFamily,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        else -> {
                            Button(
                                onClick = { updateResult = null },
                                colors = ButtonDefaults.buttonColors(containerColor = PulsePink),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Text(
                                    text = "OK",
                                    fontFamily = PulseFontFamily,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Restore Backup Dialog
    pendingRestoreUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingRestoreUri = null },
            title = {
                Text(
                    text = "Restore JSON Backup?",
                    fontFamily = PulseFontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Text(
                    text = "Restoring this backup will replace your current cycle history, daily logs, and settings. Continue?",
                    fontFamily = PulseFontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Normal,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onImportBackup(context, uri)
                        pendingRestoreUri = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PulsePink)
                ) {
                    Text(
                        text = "Restore",
                        fontFamily = PulseFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreUri = null }) {
                    Text(
                        text = "Cancel",
                        fontFamily = PulseFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Normal,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            },
            containerColor = ProfileCard
        )
    }

    // Set PIN Dialog
    if (showSetPinDialog) {
        SetPinDialog(
            onDismiss = { showSetPinDialog = false },
            onPinSet = { pin ->
                onSavePin(pin)
                onUpdateSettings(currentCycleLength, currentPeriodLength, currentRemindersEnabled, true, currentThemeMode)
                showSetPinDialog = false
            }
        )
    }

    // Clear All Data Confirmation Dialog
    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = {
                Text(
                    text = "Clear All Data?",
                    fontFamily = PulseFontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = PulsePink
                )
            },
            text = {
                Text(
                    text = "This will permanently delete all logged periods, symptoms, energy logs, and reset settings to default. This action cannot be undone.",
                    fontFamily = PulseFontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Normal,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearData()
                        showResetDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PulsePink)
                ) {
                    Text(
                        text = "Delete Everything",
                        fontFamily = PulseFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(
                        text = "Cancel",
                        fontFamily = PulseFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Normal,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            },
            containerColor = ProfileCard
        )
    }
}

@Composable
private fun ProfileStatColumn(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            fontFamily = PulseFontFamily,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            fontFamily = PulseFontFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        fontFamily = PulseFontFamily,
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(bottom = 12.dp)
    )
}

@Composable
private fun ProfileToggleRow(
    @DrawableRes iconRes: Int,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(ProfileAccentFill),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = if (checked) PulsePink else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Text(
            text = title,
            fontFamily = PulseFontFamily,
            fontSize = 15.sp,
            fontWeight = FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = PulsePink,
                checkedBorderColor = Color.Transparent,
                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                uncheckedTrackColor = ProfileAccentFill,
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}

@Composable
private fun ProfileActionRow(
    @DrawableRes iconRes: Int,
    title: String,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    iconTint: Color = MaterialTheme.colorScheme.onSurface,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .animatedIconClick(enabled = enabled, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(ProfileAccentFill),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Text(
            text = title,
            fontFamily = PulseFontFamily,
            fontSize = 15.sp,
            fontWeight = FontWeight.Normal,
            color = titleColor,
            modifier = Modifier.weight(1f)
        )

        Icon(
            painter = painterResource(R.drawable.ic_tabler_chevron_right),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}
