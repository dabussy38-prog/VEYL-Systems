package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.ThemeMode
import com.example.ui.components.CadenceCard
import com.example.ui.components.PermissionStatusCard
import com.example.ui.components.SectionEyebrow
import com.example.ui.theme.CoralRed
import com.example.ui.viewmodel.CadenceUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    state: CadenceUiState,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSet24HourTime: (Boolean) -> Unit,
    onUpdateNotificationSettings: (Boolean, Int, Int, Boolean) -> Unit,
    onCreateLocalBackup: () -> Unit,
    onRestoreLocalBackup: () -> Unit,
    onExportUri: (Uri) -> Unit,
    onImportUri: (Uri) -> Unit,
    onResetAllData: () -> Unit,
    onPermissionsUpdated: () -> Unit
) {
    val prefs = state.preferences
    var showResetConfirm by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportUri(uri)
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportUri(uri)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                SectionEyebrow("PREFERENCES & DATA")
                Text("Settings", style = MaterialTheme.typography.displaySmall)
            }
        }

        item {
            CadenceCard(modifier = Modifier.fillMaxWidth()) {
                SectionEyebrow("APPEARANCE")
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        ThemeMode.DARK to "Dark",
                        ThemeMode.LIGHT to "Light",
                        ThemeMode.SYSTEM to "System"
                    ).forEach { (mode, label) ->
                        FilterChip(
                            selected = prefs.themeMode == mode,
                            onClick = { onSetThemeMode(mode) },
                            label = { Text(label) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Use 24-hour clock", style = MaterialTheme.typography.bodyLarge)
                    Switch(
                        checked = prefs.use24HourTime,
                        onCheckedChange = onSet24HourTime
                    )
                }
            }
        }

        item {
            PermissionStatusCard(onPermissionsUpdated = onPermissionsUpdated)
        }

        item {
            CadenceCard(modifier = Modifier.fillMaxWidth()) {
                SectionEyebrow("NOTIFICATIONS & DEFAULTS")
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Enable Reminders", style = MaterialTheme.typography.titleMedium)
                        Text("Pre-activity, task deadline, and bedtime alerts", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = prefs.notificationsEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateNotificationSettings(
                                enabled,
                                prefs.defaultReminderMinutes,
                                prefs.defaultSnoozeMinutes,
                                prefs.vibrateByDefault
                            )
                        }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Vibrate by default", style = MaterialTheme.typography.bodyLarge)
                    Switch(
                        checked = prefs.vibrateByDefault,
                        onCheckedChange = { vib ->
                            onUpdateNotificationSettings(
                                prefs.notificationsEnabled,
                                prefs.defaultReminderMinutes,
                                prefs.defaultSnoozeMinutes,
                                vib
                            )
                        }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text("Default Reminder Before Activity", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(0 to "Off", 5 to "5m", 10 to "10m", 15 to "15m", 30 to "30m").forEach { (mins, lbl) ->
                        FilterChip(
                            selected = prefs.defaultReminderMinutes == mins,
                            onClick = {
                                onUpdateNotificationSettings(
                                    prefs.notificationsEnabled,
                                    mins,
                                    prefs.defaultSnoozeMinutes,
                                    prefs.vibrateByDefault
                                )
                            },
                            label = { Text(lbl) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text("Default Snooze Duration", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 10, 15, 20).forEach { mins ->
                        FilterChip(
                            selected = prefs.defaultSnoozeMinutes == mins,
                            onClick = {
                                onUpdateNotificationSettings(
                                    prefs.notificationsEnabled,
                                    prefs.defaultReminderMinutes,
                                    mins,
                                    prefs.vibrateByDefault
                                )
                            },
                            label = { Text("${mins}m") }
                        )
                    }
                }
            }
        }

        item {
            CadenceCard(modifier = Modifier.fillMaxWidth()) {
                SectionEyebrow("LOCAL BACKUP & PORTABILITY")
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "All data stays offline on your device. Save a local snapshot or export a portable JSON file.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onCreateLocalBackup,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("local_backup_button")
                    ) {
                        Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Backup")
                    }
                    OutlinedButton(
                        onClick = onRestoreLocalBackup,
                        enabled = state.hasLocalBackup,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("local_restore_button")
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Restore")
                    }
                }

                if (state.localBackupTimestamp != null) {
                    val fmt = remember { SimpleDateFormat("MMM d, yyyy h:mm a", Locale.getDefault()) }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Last local snapshot: ${fmt.format(Date(state.localBackupTimestamp))}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { exportLauncher.launch("cadence_backup.json") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_json_button")
                    ) {
                        Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export JSON")
                    }
                    OutlinedButton(
                        onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("import_json_button")
                    ) {
                        Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Import JSON")
                    }
                }
            }
        }

        item {
            CadenceCard(
                borderColor = CoralRed.copy(alpha = 0.45f),
                containerColor = CoralRed.copy(alpha = 0.06f),
                modifier = Modifier.fillMaxWidth()
            ) {
                SectionEyebrow("DANGER ZONE", color = CoralRed)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Reset Application Data",
                    style = MaterialTheme.typography.titleMedium,
                    color = CoralRed
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Deletes all activities, completion history, tasks, custom categories, and cancels all scheduled alarms.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = { showResetConfirm = true },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralRed),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reset_data_button")
                ) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Reset All Data")
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset all Cadence data?") },
            text = {
                Text("This permanently removes all routines, tasks, completion logs, and resets preferences to defaults.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        onResetAllData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralRed),
                    modifier = Modifier.testTag("confirm_reset_button")
                ) {
                    Text("Reset Everything")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
