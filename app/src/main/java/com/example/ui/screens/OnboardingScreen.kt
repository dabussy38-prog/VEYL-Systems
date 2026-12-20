package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SettingsSuggest
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.alarm.NotificationHelper
import com.example.domain.model.PresetColors
import com.example.domain.model.RecurrenceRule
import com.example.domain.model.RecurrenceType
import com.example.domain.model.RoutineActivity
import com.example.domain.model.ScheduleFlexibility
import com.example.domain.model.SleepSchedule
import com.example.domain.model.ThemeMode
import com.example.domain.time.DateTimeUtils
import com.example.ui.components.CadenceCard
import com.example.ui.components.PermissionBadgeRow
import com.example.ui.components.TimePickerModal
import com.example.ui.components.openExactAlarmSettings
import com.example.ui.theme.CobaltBlue
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.JetBrainsMono

@Composable
fun OnboardingScreen(
    initialTheme: ThemeMode,
    onThemePreview: (ThemeMode) -> Unit,
    onComplete: (ThemeMode, SleepSchedule, RoutineActivity?) -> Unit,
    onSkip: () -> Unit
) {
    val context = LocalContext.current
    var step by remember { mutableIntStateOf(0) }
    var selectedTheme by remember { mutableStateOf(initialTheme) }
    var bedtimeMinute by remember { mutableIntStateOf(22 * 60 + 30) }
    var wakeMinute by remember { mutableIntStateOf(6 * 60 + 30) }
    var wakeAlarmEnabled by remember { mutableStateOf(true) }
    var showBedtimePicker by remember { mutableStateOf(false) }
    var showWakePicker by remember { mutableStateOf(false) }

    // First activity (blank by default — user creates their own routine)
    var activityTitle by remember { mutableStateOf("") }
    var activityStartMin by remember { mutableIntStateOf(9 * 60) }
    var activityEndMin by remember { mutableIntStateOf(10 * 60) }
    var activityRecurrence by remember { mutableStateOf(RecurrenceType.DAILY) }
    var activityAlarm by remember { mutableStateOf(false) }
    var showActStartPicker by remember { mutableStateOf(false) }
    var showActEndPicker by remember { mutableStateOf(false) }

    var permissionTick by remember { mutableIntStateOf(0) }
    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { permissionTick++ }

    val hasNotif = remember(permissionTick) { NotificationHelper.hasNotificationPermission(context) }
    val hasExact = remember(permissionTick) { NotificationHelper.canScheduleExactAlarms(context) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Step ${step + 1} of 4",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                TextButton(
                    onClick = onSkip,
                    modifier = Modifier.testTag("onboarding_skip_button")
                ) {
                    Text("Skip setup")
                }
            }

            LinearProgressIndicator(
                progress = { (step + 1) / 4f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(MaterialTheme.shapes.small)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                AnimatedContent(targetState = step, label = "onboarding_step") { currentStep ->
                    when (currentStep) {
                        0 -> {
                            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_onboarding_hero),
                                    contentDescription = "Cadence visual banner",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(160.dp)
                                        .clip(MaterialTheme.shapes.large),
                                    contentScale = ContentScale.Crop
                                )
                                Text(
                                    text = "Welcome to Cadence",
                                    style = MaterialTheme.typography.displaySmall
                                )
                                Text(
                                    text = "An offline-first routine planner, smart scheduler, task tracker, and reliable alarm clock. Choose your preferred appearance.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                ThemeOptionCard(
                                    title = "Dark Obsidian (Default)",
                                    subtitle = "Deep black & charcoal surfaces with purple and blue accents",
                                    icon = Icons.Rounded.DarkMode,
                                    selected = selectedTheme == ThemeMode.DARK,
                                    testTag = "theme_dark_option",
                                    onClick = {
                                        selectedTheme = ThemeMode.DARK
                                        onThemePreview(ThemeMode.DARK)
                                    }
                                )
                                ThemeOptionCard(
                                    title = "Clean Daylight",
                                    subtitle = "Crisp light canvas for bright environments",
                                    icon = Icons.Rounded.LightMode,
                                    selected = selectedTheme == ThemeMode.LIGHT,
                                    testTag = "theme_light_option",
                                    onClick = {
                                        selectedTheme = ThemeMode.LIGHT
                                        onThemePreview(ThemeMode.LIGHT)
                                    }
                                )
                                ThemeOptionCard(
                                    title = "Follow System",
                                    subtitle = "Automatically match your Android system theme",
                                    icon = Icons.Rounded.SettingsSuggest,
                                    selected = selectedTheme == ThemeMode.SYSTEM,
                                    testTag = "theme_system_option",
                                    onClick = {
                                        selectedTheme = ThemeMode.SYSTEM
                                        onThemePreview(ThemeMode.SYSTEM)
                                    }
                                )
                            }
                        }

                        1 -> {
                            val duration = DateTimeUtils.sleepDurationMinutes(bedtimeMinute, wakeMinute)
                            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                Text(
                                    text = "Your Sleep Window",
                                    style = MaterialTheme.typography.headlineMedium
                                )
                                Text(
                                    text = "Set your preferred bedtime and wake-up time so Cadence can calculate sleep duration and schedule wake-up alarms.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                CadenceCard(
                                    onClick = { showBedtimePicker = true },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = ElectricViolet)
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column {
                                                Text("Preferred Bedtime", style = MaterialTheme.typography.titleMedium)
                                                Text("Tap to adjust", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        Text(
                                            text = DateTimeUtils.formatTime(bedtimeMinute),
                                            fontFamily = JetBrainsMono,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = ElectricViolet
                                        )
                                    }
                                }

                                CadenceCard(
                                    onClick = { showWakePicker = true },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.WbSunny, contentDescription = null, tint = CobaltBlue)
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column {
                                                Text("Preferred Wake-Up", style = MaterialTheme.typography.titleMedium)
                                                Text("Tap to adjust", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        Text(
                                            text = DateTimeUtils.formatTime(wakeMinute),
                                            fontFamily = JetBrainsMono,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = CobaltBlue
                                        )
                                    }
                                }

                                CadenceCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text("Planned Sleep Duration", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(
                                                text = DateTimeUtils.formatDurationMinutes(duration),
                                                fontFamily = JetBrainsMono,
                                                style = MaterialTheme.typography.headlineMedium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text("Wake Alarm", style = MaterialTheme.typography.bodyMedium)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Switch(
                                                checked = wakeAlarmEnabled,
                                                onCheckedChange = { wakeAlarmEnabled = it }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        2 -> {
                            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                Text(
                                    text = "Reliable Alarms & Alerts",
                                    style = MaterialTheme.typography.headlineMedium
                                )
                                Text(
                                    text = "Cadence uses Android's native AlarmManager so alarms ring even when the app is closed or your device restarts.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                PermissionBadgeRow(hasNotif = hasNotif, hasExact = hasExact)

                                CadenceCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = ElectricViolet)
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Notifications Permission", style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                "Required on Android 13+ to display reminders before activities, task deadlines, and alarm controls.",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    if (!hasNotif && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Button(
                                            onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("Grant Notification Access")
                                        }
                                    }
                                }

                                CadenceCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Alarm, contentDescription = null, tint = CobaltBlue)
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Exact Alarm Permission", style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                "Allows alarms to wake the device at the exact scheduled minute instead of being delayed by battery saving.",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    if (!hasExact && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                        Spacer(modifier = Modifier.height(12.dp))
                                        OutlinedButton(
                                            onClick = {
                                                openExactAlarmSettings(context)
                                                permissionTick++
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("Open Exact Alarm Setting")
                                        }
                                    }
                                }
                            }
                        }

                        else -> {
                            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                Text(
                                    text = "Create Your First Activity",
                                    style = MaterialTheme.typography.headlineMedium
                                )
                                Text(
                                    text = "Start with an empty canvas tailored to you—enter one routine activity now or leave blank to build from the dashboard.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                OutlinedTextField(
                                    value = activityTitle,
                                    onValueChange = { activityTitle = it },
                                    label = { Text("Activity title (optional)") },
                                    placeholder = { Text("e.g., Morning focus block") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboarding_activity_title")
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CadenceCard(
                                        onClick = { showActStartPicker = true },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Start", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = DateTimeUtils.formatTime(activityStartMin),
                                            fontFamily = JetBrainsMono,
                                            style = MaterialTheme.typography.titleLarge
                                        )
                                    }
                                    CadenceCard(
                                        onClick = { showActEndPicker = true },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("End", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = DateTimeUtils.formatTime(activityEndMin),
                                            fontFamily = JetBrainsMono,
                                            style = MaterialTheme.typography.titleLarge
                                        )
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(
                                        RecurrenceType.ONCE to "One-time",
                                        RecurrenceType.DAILY to "Daily",
                                        RecurrenceType.WEEKDAYS to "Weekdays"
                                    ).forEach { (type, label) ->
                                        FilterChip(
                                            selected = activityRecurrence == type,
                                            onClick = { activityRecurrence = type },
                                            label = { Text(label) }
                                        )
                                    }
                                }

                                CadenceCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text("Ring Alarm at Start", style = MaterialTheme.typography.titleMedium)
                                            Text("Plays alarm even when app is closed", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Switch(
                                            checked = activityAlarm,
                                            onCheckedChange = { activityAlarm = it }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (step > 0) {
                    OutlinedButton(
                        onClick = { step-- },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                    ) {
                        Text("Back")
                    }
                }
                Button(
                    onClick = {
                        if (step < 3) {
                            step++
                        } else {
                            val sleep = SleepSchedule(
                                enabled = true,
                                bedtimeMinute = bedtimeMinute,
                                wakeUpMinute = wakeMinute,
                                wakeUpAlarmEnabled = wakeAlarmEnabled
                            )
                            val firstAct = activityTitle.trim().takeIf { it.isNotEmpty() }?.let { title ->
                                val validEnd = if (activityEndMin > activityStartMin) activityEndMin else (activityStartMin + 45).coerceAtMost(1439)
                                RoutineActivity(
                                    title = title,
                                    categoryName = PresetColors.defaultCategories.first().name,
                                    colorArgb = PresetColors.defaultCategories.first().colorArgb,
                                    startEpochDay = DateTimeUtils.todayEpochDay(),
                                    startMinute = activityStartMin,
                                    endMinute = validEnd,
                                    recurrence = RecurrenceRule(type = activityRecurrence),
                                    flexibility = ScheduleFlexibility.FLEXIBLE,
                                    alarmEnabled = activityAlarm,
                                    reminderMinutesBefore = 10
                                )
                            }
                            onComplete(selectedTheme, sleep, firstAct)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(52.dp)
                        .testTag("onboarding_next_button")
                ) {
                    Text(if (step < 3) "Continue" else "Finish Setup")
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                }
            }
        }
    }

    if (showBedtimePicker) {
        TimePickerModal(
            initialMinuteOfDay = bedtimeMinute,
            is24Hour = false,
            title = "Preferred Bedtime",
            onDismiss = { showBedtimePicker = false },
            onConfirm = {
                bedtimeMinute = it
                showBedtimePicker = false
            }
        )
    }

    if (showWakePicker) {
        TimePickerModal(
            initialMinuteOfDay = wakeMinute,
            is24Hour = false,
            title = "Preferred Wake-Up Time",
            onDismiss = { showWakePicker = false },
            onConfirm = {
                wakeMinute = it
                showWakePicker = false
            }
        )
    }

    if (showActStartPicker) {
        TimePickerModal(
            initialMinuteOfDay = activityStartMin,
            is24Hour = false,
            title = "Activity Start Time",
            onDismiss = { showActStartPicker = false },
            onConfirm = {
                activityStartMin = it
                if (activityEndMin <= it) activityEndMin = (it + 60).coerceAtMost(1439)
                showActStartPicker = false
            }
        )
    }

    if (showActEndPicker) {
        TimePickerModal(
            initialMinuteOfDay = activityEndMin,
            is24Hour = false,
            title = "Activity End Time",
            onDismiss = { showActEndPicker = false },
            onConfirm = {
                activityEndMin = if (it > activityStartMin) it else (activityStartMin + 30).coerceAtMost(1439)
                showActEndPicker = false
            }
        )
    }
}

@Composable
private fun ThemeOptionCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    CadenceCard(
        onClick = onClick,
        borderColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(
                imageVector = Icons.Rounded.Palette,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
            )
        }
    }
}
