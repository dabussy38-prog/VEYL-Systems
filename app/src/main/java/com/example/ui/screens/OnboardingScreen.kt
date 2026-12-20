package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.SettingsSuggest
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.example.ui.components.AmbientBackdrop
import com.example.ui.components.CadenceCard
import com.example.ui.components.PermissionBadgeRow
import com.example.ui.components.SectionEyebrow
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

    AmbientBackdrop {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (0..3).forEach { idx ->
                            val isActive = idx == step
                            val width by animateDpAsState(
                                targetValue = if (isActive) 28.dp else 10.dp,
                                label = "step_pill"
                            )
                            Box(
                                modifier = Modifier
                                    .height(6.dp)
                                    .width(width)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isActive -> Brush.horizontalGradient(listOf(ElectricViolet, CobaltBlue))
                                            idx < step -> Brush.horizontalGradient(listOf(ElectricViolet.copy(alpha = 0.6f), ElectricViolet.copy(alpha = 0.6f)))
                                            else -> Brush.horizontalGradient(
                                                listOf(
                                                    MaterialTheme.colorScheme.surfaceContainerHighest,
                                                    MaterialTheme.colorScheme.surfaceContainerHighest
                                                )
                                            )
                                        }
                                    )
                            )
                        }
                    }
                    TextButton(
                        onClick = onSkip,
                        modifier = Modifier.testTag("onboarding_skip_button")
                    ) {
                        Text("Skip", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                ) {
                    AnimatedContent(targetState = step, label = "onboarding_step") { currentStep ->
                        when (currentStep) {
                            0 -> {
                                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(176.dp)
                                            .clip(MaterialTheme.shapes.large)
                                    ) {
                                        Image(
                                            painter = painterResource(id = R.drawable.img_onboarding_hero),
                                            contentDescription = "Cadence visual banner",
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    Brush.verticalGradient(
                                                        listOf(
                                                            Color.Transparent,
                                                            MaterialTheme.colorScheme.background.copy(alpha = 0.92f)
                                                        )
                                                    )
                                                )
                                        )
                                        Column(
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .padding(16.dp)
                                        ) {
                                            SectionEyebrow("CADENCE • OFFLINE PRODUCTIVITY")
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "Own Your Rhythm",
                                                style = MaterialTheme.typography.displaySmall,
                                                color = MaterialTheme.colorScheme.onBackground
                                            )
                                        }
                                    }

                                    Text(
                                        text = "Plan routines, manage tasks with deadlines, and wake up on time—100% offline on your device.",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    Spacer(modifier = Modifier.height(4.dp))
                                    SectionEyebrow("CHOOSE YOUR APPEARANCE")

                                    ThemeOptionCard(
                                        title = "Obsidian Dark",
                                        subtitle = "Deep black & charcoal surfaces with electric violet accents",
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
                                        subtitle = "Crisp light canvas with high-contrast surfaces",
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
                                        subtitle = "Match your Android device appearance automatically",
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
                                    SectionEyebrow("STEP 2 • REST & RECOVERY")
                                    Text(
                                        text = "Your Sleep Window",
                                        style = MaterialTheme.typography.headlineMedium
                                    )
                                    Text(
                                        text = "Set your preferred bedtime and wake-up time so Cadence calculates planned sleep and schedules wake-up alarms.",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    CadenceCard(
                                        borderColor = CobaltBlue.copy(alpha = 0.45f),
                                        containerColor = CobaltBlue.copy(alpha = 0.10f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                SectionEyebrow("PLANNED SLEEP", color = CobaltBlue)
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = DateTimeUtils.formatDurationMinutes(duration),
                                                    fontFamily = JetBrainsMono,
                                                    style = MaterialTheme.typography.displaySmall,
                                                    color = MaterialTheme.colorScheme.onBackground
                                                )
                                            }
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text("Wake Alarm", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Switch(
                                                    checked = wakeAlarmEnabled,
                                                    onCheckedChange = { wakeAlarmEnabled = it }
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        CadenceCard(
                                            onClick = { showBedtimePicker = true },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = ElectricViolet, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Bedtime", style = MaterialTheme.typography.labelLarge)
                                            }
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(
                                                text = DateTimeUtils.formatTime(bedtimeMinute),
                                                fontFamily = JetBrainsMono,
                                                style = MaterialTheme.typography.headlineSmall
                                            )
                                            Text("Tap to change", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }

                                        CadenceCard(
                                            onClick = { showWakePicker = true },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Rounded.WbSunny, contentDescription = null, tint = CobaltBlue, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Wake-Up", style = MaterialTheme.typography.labelLarge)
                                            }
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(
                                                text = DateTimeUtils.formatTime(wakeMinute),
                                                fontFamily = JetBrainsMono,
                                                style = MaterialTheme.typography.headlineSmall
                                            )
                                            Text("Tap to change", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }

                            2 -> {
                                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                    SectionEyebrow("STEP 3 • RELIABILITY")
                                    Text(
                                        text = "Alarms & Alerts",
                                        style = MaterialTheme.typography.headlineMedium
                                    )
                                    Text(
                                        text = "Cadence uses native Android AlarmManager so alarms ring accurately even when the app is closed or your phone restarts.",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    PermissionBadgeRow(hasNotif = hasNotif, hasExact = hasExact)

                                    CadenceCard(modifier = Modifier.fillMaxWidth()) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = ElectricViolet)
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("Notifications", style = MaterialTheme.typography.titleMedium)
                                                Text(
                                                    "Shows reminders before activities, task deadlines, and lock-screen alarm controls.",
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
                                                Text("Allow Notifications")
                                            }
                                        }
                                    }

                                    CadenceCard(modifier = Modifier.fillMaxWidth()) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.Alarm, contentDescription = null, tint = CobaltBlue)
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("Exact Alarm Precision", style = MaterialTheme.typography.titleMedium)
                                                Text(
                                                    "Ensures alarms fire at the exact scheduled minute without battery-saving delays.",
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
                                    SectionEyebrow("STEP 4 • YOUR FIRST BLOCK")
                                    Text(
                                        text = "Start With One Activity",
                                        style = MaterialTheme.typography.headlineMedium
                                    )
                                    Text(
                                        text = "Nothing is pre-filled—add your first personal routine now or leave blank to start from a clean dashboard.",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    OutlinedTextField(
                                        value = activityTitle,
                                        onValueChange = { activityTitle = it },
                                        label = { Text("Activity title (optional)") },
                                        placeholder = { Text("e.g., Morning focus session") },
                                        singleLine = true,
                                        shape = MaterialTheme.shapes.medium,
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
                                                Text("Works even when app is closed", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (step > 0) {
                        OutlinedButton(
                            onClick = { step-- },
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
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
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .weight(1.5f)
                            .height(54.dp)
                            .testTag("onboarding_next_button")
                    ) {
                        Text(if (step < 3) "Continue" else "Launch Cadence", fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                    }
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
        borderColor = if (selected) ElectricViolet else null,
        containerColor = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
        },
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
                    .size(42.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(
                        if (selected) {
                            Brush.linearGradient(listOf(ElectricViolet, CobaltBlue))
                        } else {
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.surfaceContainerHigh,
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                            )
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(
                imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (selected) ElectricViolet else MaterialTheme.colorScheme.outline
            )
        }
    }
}
