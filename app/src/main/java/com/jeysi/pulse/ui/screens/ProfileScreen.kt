package com.jeysi.pulse.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.capitalize
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeysi.pulse.BuildConfig
import com.jeysi.pulse.R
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
            FlatTonalCard {
                Text(
                    text = "Cycle Settings",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(16.dp))

                StepperRow(
                    label = "Default Cycle Length",
                    icon = Icons.Outlined.Refresh,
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
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                StepperRow(
                    label = "Default Period Length",
                    icon = Icons.Outlined.DateRange,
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

            // 2. Preferences & Security Card
            FlatTonalCard {
                Text(
                    text = "Preferences & Security",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(12.dp))

                PreferenceHeader(
                    icon = Icons.Outlined.Notifications,
                    title = "Period Reminders",
                    subtitle = "Get notified before predicted period"
                ) {
                    PulseSwitch(
                        checked = currentRemindersEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateSettings(currentCycleLength, currentPeriodLength, enabled, currentAppLockEnabled, currentThemeMode)
                        }
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                PreferenceHeader(
                    icon = Icons.Outlined.Lock,
                    title = "App Lock",
                    subtitle = "Require Biometric or PIN to open PULSE"
                ) {
                    PulseSwitch(
                        checked = currentAppLockEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateSettings(currentCycleLength, currentPeriodLength, currentRemindersEnabled, enabled, currentThemeMode)
                        }
                    )
                }

                AnimatedVisibility(visible = currentAppLockEnabled) {
                    Column {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(role = Role.Button) { showSetPinDialog = true }
                        ) {
                            Row(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (hasPin) "Change PIN" else "Set PIN",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                PreferenceHeader(
                    icon = Icons.Outlined.Settings,
                    title = "Appearance Theme",
                    subtitle = "Choose Light, Dark, or System mode"
                )

                Spacer(modifier = Modifier.height(12.dp))

                ThemeSegmentedToggle(
                    options = listOf("SYSTEM", "LIGHT", "DARK"),
                    selected = currentThemeMode,
                    onSelected = { mode ->
                        onUpdateSettings(currentCycleLength, currentPeriodLength, currentRemindersEnabled, currentAppLockEnabled, mode)
                    }
                )
            }

            // 3. Data Management Card
            FlatTonalCard {
                Text(
                    text = "Data Management",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(8.dp))

                ActionRow(
                    icon = Icons.Outlined.FileUpload,
                    title = "Export JSON Backup",
                    subtitle = "Save local copy",
                    onClick = {
                        createJsonLauncher.launch("pulse_backup_${LocalDate.now()}.json")
                    }
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                ActionRow(
                    icon = Icons.Outlined.Restore,
                    title = "Restore JSON Backup",
                    subtitle = "Import previous backup",
                    onClick = {
                        openJsonLauncher.launch(arrayOf("application/json"))
                    }
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                ActionRow(
                    icon = Icons.Outlined.PictureAsPdf,
                    title = "Export PDF Summary",
                    subtitle = "Printable doctor report",
                    onClick = {
                        createPdfLauncher.launch("pulse_summary_${LocalDate.now()}.pdf")
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Destructive action: subtle tonal row using the error color.
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ActionRow(
                        icon = Icons.Outlined.DeleteOutline,
                        title = "Reset All Data",
                        subtitle = "Delete all cycles, logs, and settings",
                        accent = MaterialTheme.colorScheme.error,
                        showChevron = false,
                        onClick = { showResetDialog = true }
                    )
                }
            }

            // 4. About Card
            FlatTonalCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colorResource(R.color.ic_launcher_background)),
                        contentAlignment = Alignment.Center
                    ) {
                        // The adaptive foreground has a safe-zone margin, so scale it up to fill.
                        Image(
                            painter = painterResource(R.mipmap.ic_launcher_foreground),
                            contentDescription = "PULSE app icon",
                            modifier = Modifier.requiredSize(66.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "PULSE",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = "Offline & Private",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                        onCheckForUpdates { info ->
                            isCheckingUpdate = false
                            updateResult = info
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
                        "You are currently using the latest version of PULSE (v${BuildConfig.VERSION_NAME})."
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
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Reset")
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

/** Flat tonal card: surface fill, 1dp outlineVariant border, no shadow. */
@Composable
private fun FlatTonalCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            content = content
        )
    }
}

/** Clickable list row: leading icon, title, muted subtitle, optional trailing chevron. */
@Composable
private fun ActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.onSurface,
    showChevron: Boolean = true,
    enabled: Boolean = true
) {
    val subtitleColor = if (accent == MaterialTheme.colorScheme.onSurface) {
        MaterialTheme.colorScheme.onSurfaceVariant
    } else {
        accent.copy(alpha = 0.75f)
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) accent else accent.copy(alpha = 0.5f),
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = if (enabled) accent else accent.copy(alpha = 0.5f)
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = subtitleColor
            )
        }
        if (showChevron) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Leading icon + title/subtitle, with an optional trailing control such as a switch. */
@Composable
private fun PreferenceHeader(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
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
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
private fun PulseSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = SurfaceWhite,
            checkedTrackColor = PulsePink,
            checkedBorderColor = PulsePink
        )
    )
}

/** Full-width pill segmented toggle, styled like the CalendarScreen view toggle. */
@Composable
private fun ThemeSegmentedToggle(
    options: List<String>,
    selected: String,
    onSelected: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .padding(4.dp)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEach { option ->
                val isSelected = option == selected
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isSelected) MaterialTheme.colorScheme.surface else Color.Transparent,
                    shadowElevation = if (isSelected) 2.dp else 0.dp,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .selectable(
                            selected = isSelected,
                            role = Role.RadioButton,
                            onClick = { onSelected(option) }
                        )
                ) {
                    Box(
                        modifier = Modifier.heightIn(min = 40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = option.lowercase().capitalize(Locale.current),
                            fontSize = 14.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StepperRow(
    label: String,
    icon: ImageVector,
    valueText: String,
    canDecrement: Boolean,
    canIncrement: Boolean,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Label takes remaining space so the stepper is never pushed off-screen.
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Fixed-width stepper: 48dp touch + 64dp value + 48dp touch = 160dp.
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            StepperButton(symbol = "-", enabled = canDecrement, onClick = onDecrement)

            Text(
                text = valueText,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.width(64.dp),
                textAlign = TextAlign.Center,
                maxLines = 1
            )

            StepperButton(symbol = "+", enabled = canIncrement, onClick = onIncrement)
        }
    }
}

@Composable
private fun StepperButton(
    symbol: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(48.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = if (enabled) {
                MaterialTheme.colorScheme.surfaceVariant
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
            },
            modifier = Modifier.size(36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = symbol,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
