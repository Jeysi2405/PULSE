package com.jeysi.pulse.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.jeysi.pulse.BuildConfig
import com.jeysi.pulse.data.update.AppUpdater
import com.jeysi.pulse.data.update.DownloadProgressInfo
import com.jeysi.pulse.data.update.UpdateInfo
import com.jeysi.pulse.ui.components.SetPinDialog
import com.jeysi.pulse.ui.viewmodel.PulseUiState
import com.jeysi.pulse.worker.UpdateCheckScheduler
import com.yourpackage.pulse.ui.theme.PulsePink
import com.yourpackage.pulse.ui.theme.SurfaceWhite
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate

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

    val appIconBitmap = remember(context) {
        try {
            val drawable = context.packageManager.getApplicationIcon(context.packageName)
            drawable.toBitmap().asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }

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
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // App Header
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(PulsePink.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (appIconBitmap != null) {
                        Image(
                            bitmap = appIconBitmap,
                            contentDescription = "PULSE App Icon",
                            modifier = Modifier.requiredSize(40.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "PULSE App Icon",
                            tint = PulsePink,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "PULSE",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = "Cycle & Symptom Tracker",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Cycle Defaults Section
        SectionHeader("CYCLE DEFAULTS")
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                NumberPickerRow(
                    label = "Average Cycle Length",
                    valueText = "$currentCycleLength days",
                    onDecrement = {
                        if (currentCycleLength > 15) {
                            onUpdateSettings(currentCycleLength - 1, currentPeriodLength, currentRemindersEnabled, currentAppLockEnabled, currentThemeMode)
                        }
                    },
                    onIncrement = {
                        if (currentCycleLength < 60) {
                            onUpdateSettings(currentCycleLength + 1, currentPeriodLength, currentRemindersEnabled, currentAppLockEnabled, currentThemeMode)
                        }
                    }
                )

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                NumberPickerRow(
                    label = "Average Period Length",
                    valueText = "$currentPeriodLength days",
                    onDecrement = {
                        if (currentPeriodLength > 1) {
                            onUpdateSettings(currentCycleLength, currentPeriodLength - 1, currentRemindersEnabled, currentAppLockEnabled, currentThemeMode)
                        }
                    },
                    onIncrement = {
                        if (currentPeriodLength < 15) {
                            onUpdateSettings(currentCycleLength, currentPeriodLength + 1, currentRemindersEnabled, currentAppLockEnabled, currentThemeMode)
                        }
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Preferences Section
        SectionHeader("PREFERENCES")
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                ToggleRow(
                    icon = Icons.Outlined.Notifications,
                    title = "Daily Reminders",
                    subtitle = "Get notified about upcoming periods and logs",
                    checked = currentRemindersEnabled,
                    onCheckedChange = { enabled ->
                        onUpdateSettings(currentCycleLength, currentPeriodLength, enabled, currentAppLockEnabled, currentThemeMode)
                    }
                )

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                ToggleRow(
                    icon = Icons.Outlined.SystemUpdate,
                    title = "Update Notifications",
                    subtitle = "Get notified when a new PULSE update is ready",
                    checked = updateNotifyEnabled,
                    onCheckedChange = { enabled ->
                        updateNotifyEnabled = enabled
                        if (enabled) {
                            onRequireNotificationPermission()
                        }
                        UpdateCheckScheduler.setAutoUpdateNotifyEnabled(context, enabled)
                    }
                )

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                ToggleRow(
                    icon = Icons.Outlined.Lock,
                    title = "App Lock (PIN / Biometric)",
                    subtitle = if (hasPin) "Require PIN or fingerprint to open PULSE" else "Tap to set a 4-digit PIN first",
                    checked = currentAppLockEnabled && hasPin,
                    onCheckedChange = { enabled ->
                        if (enabled && !hasPin) {
                            showSetPinDialog = true
                        } else {
                            onUpdateSettings(currentCycleLength, currentPeriodLength, currentRemindersEnabled, enabled, currentThemeMode)
                        }
                    }
                )

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                // Theme Mode Selector
                Text(
                    text = "App Theme",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val themeOptions = listOf("SYSTEM" to "System", "LIGHT" to "Light", "DARK" to "Dark")
                    themeOptions.forEach { (modeKey, modeLabel) ->
                        val isSelected = currentThemeMode.uppercase() == modeKey
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isSelected) PulsePink.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isSelected) PulsePink else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .selectable(
                                    selected = isSelected,
                                    onClick = {
                                        onUpdateSettings(currentCycleLength, currentPeriodLength, currentRemindersEnabled, currentAppLockEnabled, modeKey)
                                    },
                                    role = Role.RadioButton
                                )
                        ) {
                            Text(
                                text = modeLabel,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) PulsePink else MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Data & Privacy Section
        SectionHeader("DATA & PRIVACY")
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column {
                ActionRow(
                    icon = Icons.Outlined.FileUpload,
                    title = "Export JSON Backup",
                    subtitle = "Save a complete backup file to your device",
                    onClick = {
                        val fileName = "pulse_backup_${LocalDate.now()}.json"
                        createJsonLauncher.launch(fileName)
                    }
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                ActionRow(
                    icon = Icons.Outlined.Restore,
                    title = "Restore JSON Backup",
                    subtitle = "Restore cycle history from a previously saved backup",
                    onClick = {
                        openJsonLauncher.launch(arrayOf("application/json"))
                    }
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                ActionRow(
                    icon = Icons.Outlined.PictureAsPdf,
                    title = "Export Doctor Report (PDF)",
                    subtitle = "Generate a PDF summary of cycles, flow, and symptoms",
                    onClick = {
                        val fileName = "pulse_health_report_${LocalDate.now()}.pdf"
                        createPdfLauncher.launch(fileName)
                    }
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                ActionRow(
                    icon = Icons.Outlined.DeleteOutline,
                    title = "Clear All Data",
                    subtitle = "Wipe all cycle logs, daily logs, and settings",
                    titleColor = MaterialTheme.colorScheme.error,
                    onClick = { showResetDialog = true }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // About & Updates Section
        SectionHeader("ABOUT PULSE")
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(PulsePink.copy(alpha = 0.1f)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (appIconBitmap != null) {
                            Image(
                                bitmap = appIconBitmap,
                                contentDescription = "PULSE Logo",
                                modifier = Modifier.size(24.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = "PULSE Logo",
                                tint = PulsePink,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "PULSE Tracker",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = PulsePink.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = "v${BuildConfig.VERSION_NAME}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PulsePink,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(
                            text = "Personal Understanding of Life, Symptoms & Energy",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                ActionRow(
                    icon = Icons.Outlined.SystemUpdate,
                    title = "Check for Updates",
                    subtitle = if (isCheckingUpdate) {
                        "Checking for updates..."
                    } else {
                        "Version ${BuildConfig.VERSION_NAME}"
                    },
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

            Spacer(modifier = Modifier.height(32.dp))
        }
    }

    // Update Result Dialog
    updateResult?.let { info ->
        AlertDialog(
            onDismissRequest = {
                if (!isDownloading) {
                    downloadJob?.cancel()
                    isDownloading = false
                    downloadError = null
                    pendingApkFile = null
                    updateResult = null
                }
            },
            title = {
                Text(
                    text = when {
                        isDownloading -> "Downloading Update..."
                        downloadError != null -> "Download Failed"
                        info.isUpdateAvailable -> "Update Available!"
                        else -> "PULSE is Up to Date"
                    },
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    when {
                        isDownloading -> {
                            Spacer(modifier = Modifier.height(8.dp))
                            val progressInfo = downloadProgressInfo
                            if (progressInfo != null && progressInfo.progress >= 0f) {
                                LinearProgressIndicator(
                                    progress = { progressInfo.progress },
                                    modifier = Modifier.fillMaxWidth(),
                                    color = PulsePink
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = progressInfo.formattedProgressText,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                LinearProgressIndicator(
                                    modifier = Modifier.fillMaxWidth(),
                                    color = PulsePink
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = progressInfo?.formattedProgressText ?: "Downloading...",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        downloadError != null -> {
                            Text(
                                text = downloadError ?: "An error occurred during download.",
                                color = MaterialTheme.colorScheme.error,
                                fontSize = 14.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "You can download the update directly from GitHub.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 13.sp
                            )
                        }

                        info.isUpdateAvailable -> {
                            Text(
                                text = "PULSE v${info.latestVersion} is available.",
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 14.sp
                            )
                            if (!info.releaseNotes.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "What's New:",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = info.releaseNotes,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 6
                                )
                            }
                        }

                        else -> {
                            Text(
                                text = "You are currently using the latest version of PULSE (v${BuildConfig.VERSION_NAME}).",
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            },
            confirmButton = {
                when {
                    isDownloading -> {
                        // Downloading - no primary confirm button
                    }

                    downloadError != null -> {
                        Button(
                            onClick = {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(info.releaseUrl))
                                context.startActivity(intent)
                                downloadError = null
                                updateResult = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PulsePink)
                        ) {
                            Text("Open GitHub", color = Color.White)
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
                                colors = ButtonDefaults.buttonColors(containerColor = PulsePink)
                            ) {
                                Text("Download & Install", color = Color.White)
                            }
                        } else {
                            Button(
                                onClick = {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(info.releaseUrl))
                                    context.startActivity(intent)
                                    updateResult = null
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = PulsePink)
                            ) {
                                Text("View Release", color = Color.White)
                            }
                        }
                    }

                    else -> {
                        TextButton(
                            onClick = { updateResult = null }
                        ) {
                            Text("OK", color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            },
            dismissButton = {
                when {
                    isDownloading -> {
                        TextButton(
                            onClick = {
                                downloadJob?.cancel()
                                isDownloading = false
                                downloadProgressInfo = null
                            }
                        ) {
                            Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
                        }
                    }

                    downloadError != null -> {
                        TextButton(
                            onClick = {
                                downloadError = null
                                updateResult = null
                            }
                        ) {
                            Text("Close", color = MaterialTheme.colorScheme.onSurface)
                        }
                    }

                    info.isUpdateAvailable -> {
                        TextButton(
                            onClick = { updateResult = null }
                        ) {
                            Text("Dismiss", color = MaterialTheme.colorScheme.onSurface)
                        }
                    }

                    else -> null
                }
            },
            containerColor = MaterialTheme.colorScheme.surface
        )
    }

    // Restore Backup Dialog
    pendingRestoreUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingRestoreUri = null },
            title = {
                Text(text = "Restore JSON Backup?", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            },
            text = {
                Text(
                    text = "Restoring this backup will replace your current cycle history, daily logs, and settings. Continue?",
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
                    Text("Restore", color = SurfaceWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreUri = null }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
                }
            },
            containerColor = MaterialTheme.colorScheme.surface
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
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error
                )
            },
            text = {
                Text(
                    text = "This will permanently delete all logged periods, symptoms, energy logs, and reset settings to default. This action cannot be undone.",
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearData()
                        showResetDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete Everything", color = SurfaceWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
                }
            },
            containerColor = MaterialTheme.colorScheme.surface
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
    )
}

@Composable
private fun NumberPickerRow(
    label: String,
    valueText: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable { onDecrement() }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "–",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Text(
                text = valueText,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = PulsePink,
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable { onIncrement() }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "+",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(PulsePink.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = PulsePink,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = SurfaceWhite,
                checkedTrackColor = PulsePink,
                uncheckedThumbColor = MaterialTheme.colorScheme.outlineVariant,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        )
    }
}

@Composable
private fun ActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onClick() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(
                    if (titleColor == MaterialTheme.colorScheme.error) {
                        MaterialTheme.colorScheme.error.copy(alpha = 0.1f)
                    } else {
                        PulsePink.copy(alpha = 0.1f)
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (titleColor == MaterialTheme.colorScheme.error) MaterialTheme.colorScheme.error else PulsePink,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = titleColor
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}
