package com.jeysi.pulse.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.capitalize
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeysi.pulse.data.update.UpdateInfo
import com.jeysi.pulse.ui.components.SetPinDialog
import com.jeysi.pulse.ui.viewmodel.PulseUiState
import com.yourpackage.pulse.ui.theme.PulsePink
import com.yourpackage.pulse.ui.theme.SurfaceWhite
import java.time.LocalDate

@Composable
fun ProfileScreen(
    uiState: PulseUiState = PulseUiState(),
    hasPin: Boolean = false,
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
    val cardShape = RoundedCornerShape(20.dp)
    var showResetDialog by remember { mutableStateOf(false) }
    var showSetPinDialog by remember { mutableStateOf(false) }
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var updateResult by remember { mutableStateOf<UpdateInfo?>(null) }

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

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Title
            Text(
                text = "Profile",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            // 1. Cycle Settings Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = cardShape,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Cycle Settings",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    StepperRow(
                        label = "Default Cycle Length",
                        valueText = "$currentCycleLength days",
                        canDecrement = currentCycleLength > 20,
                        canIncrement = currentCycleLength < 45,
                        onDecrement = {
                            onUpdateSettings(currentCycleLength - 1, currentPeriodLength, currentRemindersEnabled, currentAppLockEnabled, currentThemeMode)
                        },
                        onIncrement = {
                            onUpdateSettings(currentCycleLength + 1, currentPeriodLength, currentRemindersEnabled, currentAppLockEnabled, currentThemeMode)
                        }
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    )

                    StepperRow(
                        label = "Default Period Length",
                        valueText = "$currentPeriodLength days",
                        canDecrement = currentPeriodLength > 2,
                        canIncrement = currentPeriodLength < 10,
                        onDecrement = {
                            onUpdateSettings(currentCycleLength, currentPeriodLength - 1, currentRemindersEnabled, currentAppLockEnabled, currentThemeMode)
                        },
                        onIncrement = {
                            onUpdateSettings(currentCycleLength, currentPeriodLength + 1, currentRemindersEnabled, currentAppLockEnabled, currentThemeMode)
                        }
                    )
                }
            }

            // 2. Preferences & Security Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = cardShape,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Preferences & Security",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Period Reminders",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Get notified before predicted period",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Switch(
                            checked = currentRemindersEnabled,
                            onCheckedChange = { enabled ->
                                onUpdateSettings(currentCycleLength, currentPeriodLength, enabled, currentAppLockEnabled, currentThemeMode)
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = PulsePink)
                        )
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "App Lock",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Require Biometric or PIN to open PULSE",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Switch(
                            checked = currentAppLockEnabled,
                            onCheckedChange = { enabled ->
                                onUpdateSettings(currentCycleLength, currentPeriodLength, currentRemindersEnabled, enabled, currentThemeMode)
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = PulsePink)
                        )
                    }

                    if (currentAppLockEnabled) {
                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(
                            onClick = { showSetPinDialog = true },
                            modifier = Modifier.align(Alignment.Start)
                        ) {
                            Text(
                                text = if (hasPin) "Change 4-Digit PIN" else "Set 4-Digit PIN",
                                color = PulsePink,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    )

                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Appearance Theme",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Choose Light, Dark, or System mode",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        val modes = listOf("SYSTEM", "LIGHT", "DARK")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            modes.forEach { mode ->
                                val selected = currentThemeMode == mode
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        onUpdateSettings(currentCycleLength, currentPeriodLength, currentRemindersEnabled, currentAppLockEnabled, mode)
                                    },
                                    label = {
                                        Text(
                                            text = mode.lowercase().capitalize(Locale.current),
                                            fontSize = 12.sp
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = PulsePink,
                                        selectedLabelColor = SurfaceWhite
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // 3. Data Management Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = cardShape,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Data Management",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedButton(
                        onClick = {
                            createJsonLauncher.launch("pulse_backup_${LocalDate.now()}.json")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Export JSON Backup", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = {
                            openJsonLauncher.launch(arrayOf("application/json"))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Restore JSON Backup", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = {
                            createPdfLauncher.launch("pulse_summary_${LocalDate.now()}.pdf")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Export PDF Summary", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = { showResetDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = PulsePink),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Reset All Data", color = SurfaceWhite, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // 4. About Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = cardShape,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "About",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "PULSE — Personal Understanding of Life, Symptoms & Energy",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "Version 1.0",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedButton(
                        onClick = {
                            isCheckingUpdate = true
                            onCheckForUpdates { info ->
                                isCheckingUpdate = false
                                updateResult = info
                            }
                        },
                        enabled = !isCheckingUpdate,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isCheckingUpdate) {
                            Text("Checking for Updates...", color = MaterialTheme.colorScheme.onSurface)
                        } else {
                            Text("Check for Updates", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }

    // Update Result Dialog
    updateResult?.let { info ->
        AlertDialog(
            onDismissRequest = { updateResult = null },
            title = {
                Text(
                    text = if (info.isUpdateAvailable) "Update Available!" else "PULSE is Up to Date",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Text(
                    text = if (info.isUpdateAvailable) {
                        "A new version (v${info.latestVersion}) is available on GitHub Releases."
                    } else {
                        "You are currently using the latest version of PULSE (v1.0)."
                    },
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            confirmButton = {
                if (info.isUpdateAvailable) {
                    Button(
                        onClick = {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(info.releaseUrl))
                            context.startActivity(intent)
                            updateResult = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PulsePink)
                    ) {
                        Text("View Release", color = SurfaceWhite)
                    }
                } else {
                    TextButton(onClick = { updateResult = null }) {
                        Text("OK", color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            },
            dismissButton = {
                if (info.isUpdateAvailable) {
                    TextButton(onClick = { updateResult = null }) {
                        Text("Dismiss", color = MaterialTheme.colorScheme.onSurface)
                    }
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
            }
        )
    }

    // Reset Confirmation Dialog
    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = {
                Text(text = "Reset All Data?", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            },
            text = {
                Text(
                    text = "This will permanently delete all your logged period cycles, daily logs, and custom settings. This action cannot be undone.",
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
                    Text("Reset", color = SurfaceWhite)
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
private fun StepperRow(
    label: String,
    valueText: String,
    canDecrement: Boolean,
    canIncrement: Boolean,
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

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onDecrement,
                enabled = canDecrement
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (canDecrement) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("-", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }

            Text(
                text = valueText,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.width(60.dp),
                textAlign = TextAlign.Center
            )

            IconButton(
                onClick = onIncrement,
                enabled = canIncrement
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (canIncrement) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("+", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
    }
}
