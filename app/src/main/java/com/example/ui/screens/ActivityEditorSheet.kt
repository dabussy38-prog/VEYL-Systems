package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.ActivityCategory
import com.example.domain.model.PresetColors
import com.example.domain.model.RecurrenceRule
import com.example.domain.model.RecurrenceType
import com.example.domain.model.RoutineActivity
import com.example.domain.model.ScheduleFlexibility
import com.example.domain.scheduler.ConflictResolutionPlan
import com.example.domain.time.DateTimeUtils
import com.example.ui.components.CadenceCard
import com.example.ui.components.DatePickerModal
import com.example.ui.components.TimePickerModal
import com.example.ui.components.rememberAlarmRingtonePicker
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralRed
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.JetBrainsMono

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ActivityEditorSheet(
    initialActivity: RoutineActivity?,
    defaultEpochDay: Long,
    defaultReminderMinutes: Int,
    defaultSnoozeMinutes: Int,
    defaultVibrate: Boolean,
    use24Hour: Boolean,
    categories: List<ActivityCategory>,
    onEvaluateConflicts: (RoutineActivity, Long) -> ConflictResolutionPlan,
    onAddCategory: (String, Long) -> Unit,
    onSave: (RoutineActivity, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember { mutableStateOf(initialActivity?.title ?: "") }
    var description by remember { mutableStateOf(initialActivity?.description ?: "") }
    var notes by remember { mutableStateOf(initialActivity?.notes ?: "") }
    var categoryName by remember {
        mutableStateOf(initialActivity?.categoryName ?: categories.firstOrNull()?.name ?: "Focus")
    }
    var colorArgb by remember {
        mutableLongStateOf(initialActivity?.colorArgb ?: categories.firstOrNull()?.colorArgb ?: 0xFF8B5CF6)
    }
    var startEpochDay by remember { mutableLongStateOf(initialActivity?.startEpochDay ?: defaultEpochDay) }
    var startMinute by remember { mutableIntStateOf(initialActivity?.startMinute ?: 9 * 60) }
    var endMinute by remember { mutableIntStateOf(initialActivity?.endMinute ?: 10 * 60) }
    var recurrenceType by remember { mutableStateOf(initialActivity?.recurrence?.type ?: RecurrenceType.ONCE) }
    var weeklyDays by remember {
        mutableStateOf(
            initialActivity?.recurrence?.daysOfWeek?.ifEmpty {
                setOf(DateTimeUtils.dayOfWeekIso(startEpochDay))
            } ?: setOf(DateTimeUtils.dayOfWeekIso(startEpochDay))
        )
    }
    var intervalDays by remember { mutableIntStateOf(initialActivity?.recurrence?.intervalDays ?: 2) }
    var flexibility by remember { mutableStateOf(initialActivity?.flexibility ?: ScheduleFlexibility.FLEXIBLE) }
    var alarmEnabled by remember { mutableStateOf(initialActivity?.alarmEnabled ?: false) }
    var alarmSoundUri by remember { mutableStateOf(initialActivity?.alarmSoundUri) }
    var alarmSoundTitle by remember { mutableStateOf(initialActivity?.alarmSoundTitle ?: "Default Alarm") }
    var vibrate by remember { mutableStateOf(initialActivity?.vibrate ?: defaultVibrate) }
    var snoozeMinutes by remember { mutableIntStateOf(initialActivity?.snoozeMinutes ?: defaultSnoozeMinutes) }
    var reminderMinutes by remember { mutableIntStateOf(initialActivity?.reminderMinutesBefore ?: defaultReminderMinutes) }

    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showNewCategoryDialog by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val ringtonePicker = rememberAlarmRingtonePicker { uri, pickedTitle ->
        alarmSoundUri = uri
        alarmSoundTitle = pickedTitle
    }

    val candidate = remember(
        initialActivity, title, description, notes, categoryName, colorArgb,
        startEpochDay, startMinute, endMinute, recurrenceType, weeklyDays,
        intervalDays, flexibility, alarmEnabled, alarmSoundUri, alarmSoundTitle,
        vibrate, snoozeMinutes, reminderMinutes
    ) {
        RoutineActivity(
            id = initialActivity?.id ?: 0L,
            title = title.trim(),
            description = description.trim(),
            notes = notes.trim(),
            categoryName = categoryName,
            colorArgb = colorArgb,
            startEpochDay = startEpochDay,
            startMinute = startMinute,
            endMinute = endMinute,
            recurrence = RecurrenceRule(
                type = recurrenceType,
                daysOfWeek = if (recurrenceType == RecurrenceType.WEEKLY) weeklyDays else emptySet(),
                intervalDays = intervalDays.coerceAtLeast(1)
            ),
            flexibility = flexibility,
            alarmEnabled = alarmEnabled,
            alarmSoundUri = alarmSoundUri,
            alarmSoundTitle = alarmSoundTitle,
            vibrate = vibrate,
            snoozeMinutes = snoozeMinutes,
            reminderMinutesBefore = reminderMinutes
        )
    }

    val conflictPlan = remember(candidate, startEpochDay) {
        if (endMinute > startMinute) onEvaluateConflicts(candidate, startEpochDay)
        else ConflictResolutionPlan(emptyList(), false, emptyList(), emptyList())
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (initialActivity == null) "New Routine Activity" else "Edit Activity",
                style = MaterialTheme.typography.headlineSmall
            )

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    validationError = null
                },
                label = { Text("Activity title *") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("activity_title_input")
            )

            if (validationError != null) {
                Text(
                    text = validationError!!,
                    color = CoralRed,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            // Date & Times
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CadenceCard(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.weight(1.2f)
                ) {
                    Text("Date", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(DateTimeUtils.formatDateCompact(startEpochDay), style = MaterialTheme.typography.titleMedium)
                }
                CadenceCard(
                    onClick = { showStartPicker = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Start", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(DateTimeUtils.formatTime(startMinute, use24Hour), fontFamily = JetBrainsMono, style = MaterialTheme.typography.titleMedium)
                }
                CadenceCard(
                    onClick = { showEndPicker = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("End", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(DateTimeUtils.formatTime(endMinute, use24Hour), fontFamily = JetBrainsMono, style = MaterialTheme.typography.titleMedium)
                }
            }

            // Smart Conflict Warning Banner & Suggestions
            if (conflictPlan.conflicts.isNotEmpty()) {
                CadenceCard(
                    borderColor = if (conflictPlan.blockedByFixed) CoralRed.copy(alpha = 0.7f) else AmberGold.copy(alpha = 0.7f),
                    containerColor = (if (conflictPlan.blockedByFixed) CoralRed else AmberGold).copy(alpha = 0.1f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("conflict_warning_card")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = if (conflictPlan.blockedByFixed) CoralRed else AmberGold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (conflictPlan.blockedByFixed) {
                                "Conflict with Fixed Activity"
                            } else {
                                "Overlaps with Flexible Activity"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    conflictPlan.conflicts.forEach { c ->
                        val flexTag = if (c.existingActivity.flexibility == ScheduleFlexibility.FIXED) "Fixed" else "Flexible"
                        Text(
                            text = "• ${c.existingActivity.title} ($flexTag, ${DateTimeUtils.formatTimeRange(c.existingActivity.startMinute, c.existingActivity.endMinute, use24Hour)})",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    if (conflictPlan.blockedByFixed) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Fixed activities are never moved silently. Pick a suggested open slot below:",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (conflictPlan.suggestedSlotsForCandidate.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Suggested free slots:", style = MaterialTheme.typography.labelLarge)
                        Spacer(modifier = Modifier.height(4.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            conflictPlan.suggestedSlotsForCandidate.forEachIndexed { idx, slot ->
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        startMinute = slot.startMinute
                                        endMinute = slot.endMinute
                                    },
                                    label = {
                                        Text(
                                            DateTimeUtils.formatTimeRange(slot.startMinute, slot.endMinute, use24Hour),
                                            fontFamily = JetBrainsMono
                                        )
                                    },
                                    modifier = Modifier.testTag("suggested_slot_$idx")
                                )
                            }
                        }
                    }
                }
            }

            // Flexibility Toggle (Fixed vs Flexible)
            Text("Schedule Flexibility", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilterChip(
                    selected = flexibility == ScheduleFlexibility.FLEXIBLE,
                    onClick = { flexibility = ScheduleFlexibility.FLEXIBLE },
                    leadingIcon = { Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    label = { Text("Flexible") },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = flexibility == ScheduleFlexibility.FIXED,
                    onClick = { flexibility = ScheduleFlexibility.FIXED },
                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    label = { Text("Fixed (Locked)") },
                    modifier = Modifier.weight(1f)
                )
            }

            // Category & Color
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Category & Color", style = MaterialTheme.typography.labelLarge)
                TextButton(onClick = { showNewCategoryDialog = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New Category")
                }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { cat ->
                    FilterChip(
                        selected = categoryName == cat.name,
                        onClick = {
                            categoryName = cat.name
                            colorArgb = cat.colorArgb
                        },
                        label = { Text(cat.name) }
                    )
                }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PresetColors.palette.forEach { (label, hex) ->
                    val isSelected = colorArgb == hex
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .border(
                                width = if (isSelected) 3.dp else 0.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                                shape = CircleShape
                            )
                            .clickable { colorArgb = hex }
                    )
                }
            }

            // Recurrence Pattern
            Text("Recurrence", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    RecurrenceType.ONCE to "One-time",
                    RecurrenceType.DAILY to "Daily",
                    RecurrenceType.WEEKDAYS to "Weekdays",
                    RecurrenceType.WEEKENDS to "Weekends",
                    RecurrenceType.WEEKLY to "Custom Days",
                    RecurrenceType.CUSTOM_INTERVAL to "Every N Days",
                    RecurrenceType.MONTHLY to "Monthly"
                ).forEach { (type, label) ->
                    FilterChip(
                        selected = recurrenceType == type,
                        onClick = { recurrenceType = type },
                        label = { Text(label) }
                    )
                }
            }

            if (recurrenceType == RecurrenceType.WEEKLY) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    (1..7).forEach { isoDay ->
                        val selected = isoDay in weeklyDays
                        FilterChip(
                            selected = selected,
                            onClick = {
                                weeklyDays = if (selected && weeklyDays.size > 1) weeklyDays - isoDay
                                else weeklyDays + isoDay
                            },
                            label = { Text(DateTimeUtils.dayOfWeekLetter(isoDay)) }
                        )
                    }
                }
            }

            if (recurrenceType == RecurrenceType.CUSTOM_INTERVAL) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Repeat every", style = MaterialTheme.typography.bodyMedium)
                    OutlinedButton(onClick = { if (intervalDays > 1) intervalDays-- }) {
                        Text("-")
                    }
                    Text(
                        text = "$intervalDays days",
                        fontFamily = JetBrainsMono,
                        style = MaterialTheme.typography.titleMedium
                    )
                    OutlinedButton(onClick = { if (intervalDays < 90) intervalDays++ }) {
                        Text("+")
                    }
                }
            }

            // Alarms & Pre-Reminders
            CadenceCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Alarm at Start Time", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Rings full Android alarm with sound, vibration & snooze",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = alarmEnabled,
                        onCheckedChange = { alarmEnabled = it },
                        modifier = Modifier.testTag("activity_alarm_switch")
                    )
                }

                if (alarmEnabled) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { ringtonePicker(alarmSoundUri) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.MusicNote, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sound: $alarmSoundTitle")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Vibrate", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = vibrate, onCheckedChange = { vibrate = it })
                    }
                    Text("Snooze Duration", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(5, 10, 15, 20).forEach { mins ->
                            FilterChip(
                                selected = snoozeMinutes == mins,
                                onClick = { snoozeMinutes = mins },
                                label = { Text("${mins}m") }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text("Reminder Before Start", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(0 to "Off", 5 to "5m", 10 to "10m", 15 to "15m", 30 to "30m", 60 to "1h").forEach { (mins, lbl) ->
                        FilterChip(
                            selected = reminderMinutes == mins,
                            onClick = { reminderMinutes = mins },
                            label = { Text(lbl) }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description (optional)") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes / checklist (optional)") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            // Action Buttons
            if (!conflictPlan.blockedByFixed && conflictPlan.flexibleMoves.isNotEmpty()) {
                OutlinedButton(
                    onClick = {
                        if (title.isBlank()) {
                            validationError = "Please enter an activity title"
                            return@OutlinedButton
                        }
                        if (endMinute <= startMinute) {
                            validationError = "End time must be after start time"
                            return@OutlinedButton
                        }
                        onSave(candidate, true)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Save & Auto-Adjust Conflicting Flexible")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        if (title.isBlank()) {
                            validationError = "Please enter an activity title"
                            return@Button
                        }
                        if (endMinute <= startMinute) {
                            validationError = "End time must be after start time"
                            return@Button
                        }
                        onSave(candidate, false)
                    },
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("save_activity_button")
                ) {
                    Text(if (initialActivity == null) "Create Activity" else "Save Changes")
                }
            }
        }
    }

    if (showStartPicker) {
        TimePickerModal(
            initialMinuteOfDay = startMinute,
            is24Hour = use24Hour,
            title = "Start Time",
            onDismiss = { showStartPicker = false },
            onConfirm = {
                startMinute = it
                if (endMinute <= it) endMinute = (it + 45).coerceAtMost(1439)
                showStartPicker = false
            }
        )
    }

    if (showEndPicker) {
        TimePickerModal(
            initialMinuteOfDay = endMinute,
            is24Hour = use24Hour,
            title = "End Time",
            onDismiss = { showEndPicker = false },
            onConfirm = {
                endMinute = it
                showEndPicker = false
            }
        )
    }

    if (showDatePicker) {
        DatePickerModal(
            initialEpochDay = startEpochDay,
            onDismiss = { showDatePicker = false },
            onConfirm = {
                startEpochDay = it
                showDatePicker = false
            }
        )
    }

    if (showNewCategoryDialog) {
        var newCatName by remember { mutableStateOf("") }
        var newCatColor by remember { mutableLongStateOf(PresetColors.palette.first().second) }
        AlertDialog(
            onDismissRequest = { showNewCategoryDialog = false },
            title = { Text("Create Category") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = newCatName,
                        onValueChange = { newCatName = it },
                        label = { Text("Category name") },
                        singleLine = true
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PresetColors.palette.forEach { (_, hex) ->
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(
                                        width = if (newCatColor == hex) 3.dp else 0.dp,
                                        color = if (newCatColor == hex) ElectricViolet else Color.Transparent,
                                        shape = CircleShape
                                    )
                                    .clickable { newCatColor = hex }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = newCatName.trim()
                        if (trimmed.isNotEmpty()) {
                            onAddCategory(trimmed, newCatColor)
                            categoryName = trimmed
                            colorArgb = newCatColor
                            showNewCategoryDialog = false
                        }
                    }
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewCategoryDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
