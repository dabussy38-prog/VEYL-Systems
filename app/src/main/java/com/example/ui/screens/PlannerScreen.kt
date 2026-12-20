package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.repository.StatsCalculator
import com.example.domain.model.ActivityInstance
import com.example.domain.model.RoutineActivity
import com.example.domain.model.ScheduleFlexibility
import com.example.domain.scheduler.RecurrenceEngine
import com.example.domain.time.DateTimeUtils
import com.example.ui.components.CadenceCard
import com.example.ui.components.ColorDot
import com.example.ui.components.SectionEyebrow
import com.example.ui.components.VerticalAccentBar
import com.example.ui.theme.CobaltBlue
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MintGreen
import com.example.ui.viewmodel.CadenceUiState
import com.example.ui.viewmodel.PlannerViewMode

@Composable
fun PlannerScreen(
    state: CadenceUiState,
    onSelectDate: (Long) -> Unit,
    onChangeViewMode: (PlannerViewMode) -> Unit,
    onCreateActivity: () -> Unit,
    onEditActivity: (RoutineActivity) -> Unit,
    onDuplicateActivity: (RoutineActivity) -> Unit,
    onDeleteActivity: (Long) -> Unit,
    onToggleComplete: (Long, Long) -> Unit
) {
    val use24Hour = state.preferences.use24HourTime
    val selectedCivil = DateTimeUtils.fromEpochDay(state.selectedDateEpochDay)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("planner_screen"),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        SectionEyebrow("SCHEDULE & RECURRENCE")
                        Text(
                            text = "Routine Planner",
                            style = MaterialTheme.typography.displaySmall
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        shape = CircleShape,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onSelectDate(state.todayEpochDay) }
                    ) {
                        Text(
                            text = "Today",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    val modes = listOf(
                        PlannerViewMode.DAILY to "Daily",
                        PlannerViewMode.WEEKLY to "Weekly",
                        PlannerViewMode.MONTHLY to "Monthly"
                    )
                    modes.forEachIndexed { index, (mode, label) ->
                        SegmentedButton(
                            selected = state.plannerViewMode == mode,
                            onClick = { onChangeViewMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
                            modifier = Modifier.testTag("planner_mode_${mode.name.lowercase()}")
                        ) {
                            Text(label)
                        }
                    }
                }
            }
        }

        // Date Navigator
        item {
            CadenceCard(
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            val delta = when (state.plannerViewMode) {
                                PlannerViewMode.DAILY -> -1L
                                PlannerViewMode.WEEKLY -> -7L
                                PlannerViewMode.MONTHLY -> -30L
                            }
                            onSelectDate(state.selectedDateEpochDay + delta)
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous")
                    }

                    Text(
                        text = when (state.plannerViewMode) {
                            PlannerViewMode.DAILY -> DateTimeUtils.formatDateFull(state.selectedDateEpochDay)
                            PlannerViewMode.WEEKLY -> {
                                val mon = DateTimeUtils.startOfWeekMonday(state.selectedDateEpochDay)
                                "${DateTimeUtils.formatDateCompact(mon).substringBefore(",")} – ${DateTimeUtils.formatDateCompact(mon + 6).substringBefore(",")}"
                            }
                            PlannerViewMode.MONTHLY -> "${DateTimeUtils.monthName(selectedCivil.month)} ${selectedCivil.year}"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    IconButton(
                        onClick = {
                            val delta = when (state.plannerViewMode) {
                                PlannerViewMode.DAILY -> 1L
                                PlannerViewMode.WEEKLY -> 7L
                                PlannerViewMode.MONTHLY -> 30L
                            }
                            onSelectDate(state.selectedDateEpochDay + delta)
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next")
                    }
                }
            }
        }

        if (state.plannerViewMode == PlannerViewMode.WEEKLY) {
            item {
                val weekStart = DateTimeUtils.startOfWeekMonday(state.selectedDateEpochDay)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (0 until 7).forEach { offset ->
                        val day = weekStart + offset
                        val civil = DateTimeUtils.fromEpochDay(day)
                        val count = state.activities.count { RecurrenceEngine.occursOn(it, day) }
                        val isSelected = day == state.selectedDateEpochDay
                        val isToday = day == state.todayEpochDay
                        val tileShape = MaterialTheme.shapes.small
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(tileShape)
                                .background(
                                    when {
                                        isSelected -> Brush.verticalGradient(listOf(ElectricViolet, CobaltBlue))
                                        isToday -> Brush.verticalGradient(
                                            listOf(
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                            )
                                        )
                                        else -> Brush.verticalGradient(
                                            listOf(
                                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
                                            )
                                        )
                                    }
                                )
                                .clickable { onSelectDate(day) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = DateTimeUtils.dayOfWeekShort(offset + 1),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${civil.day}",
                                    fontFamily = JetBrainsMono,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onBackground
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                count == 0 -> Color.Transparent
                                                isSelected -> Color.White
                                                else -> ElectricViolet
                                            }
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }

        if (state.plannerViewMode == PlannerViewMode.MONTHLY) {
            item {
                MonthlyCalendarGrid(
                    year = selectedCivil.year,
                    month = selectedCivil.month,
                    selectedEpochDay = state.selectedDateEpochDay,
                    todayEpochDay = state.todayEpochDay,
                    activities = state.activities,
                    onSelectDay = onSelectDate
                )
            }
        }

        item {
            val dayLabel = if (state.selectedDateEpochDay == state.todayEpochDay) {
                "Today's Schedule"
            } else {
                DateTimeUtils.formatDateFull(state.selectedDateEpochDay)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$dayLabel (${state.selectedDayInstances.size})",
                    style = MaterialTheme.typography.titleLarge
                )
                TextButton(onClick = onCreateActivity) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Block")
                }
            }
        }

        if (state.selectedDayInstances.isEmpty()) {
            item {
                CadenceCard(
                    onClick = onCreateActivity,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("No activities scheduled", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Tap to create a one-time or recurring block for this day.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(
                items = state.selectedDayInstances,
                key = { "plan_${it.activity.id}_${it.epochDay}" }
            ) { instance ->
                PlannerActivityCard(
                    instance = instance,
                    use24Hour = use24Hour,
                    onToggleComplete = { onToggleComplete(instance.activity.id, instance.epochDay) },
                    onEdit = { onEditActivity(instance.activity) },
                    onDuplicate = { onDuplicateActivity(instance.activity) },
                    onDelete = { onDeleteActivity(instance.activity.id) }
                )
            }
        }

        if (state.plannerViewMode == PlannerViewMode.WEEKLY) {
            item {
                SectionEyebrow("WEEKLY BREAKDOWN")
            }
            val weekStart = DateTimeUtils.startOfWeekMonday(state.selectedDateEpochDay)
            items((0 until 7).toList(), key = { "week_summary_$it" }) { offset ->
                val day = weekStart + offset
                val dayInstances = StatsCalculator.instancesForDay(state.activities, state.completions, day)
                if (dayInstances.isNotEmpty()) {
                    CadenceCard(
                        onClick = { onSelectDate(day) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = DateTimeUtils.formatDateFull(day),
                            style = MaterialTheme.typography.titleMedium,
                            color = if (day == state.selectedDateEpochDay) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        dayInstances.forEach { inst ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ColorDot(inst.activity.colorArgb, sizeDp = 8)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = DateTimeUtils.formatTime(inst.activity.startMinute, use24Hour),
                                    fontFamily = JetBrainsMono,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = inst.activity.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthlyCalendarGrid(
    year: Int,
    month: Int,
    selectedEpochDay: Long,
    todayEpochDay: Long,
    activities: List<RoutineActivity>,
    onSelectDay: (Long) -> Unit
) {
    val firstDayEpoch = DateTimeUtils.toEpochDay(year, month, 1)
    val firstDow = DateTimeUtils.dayOfWeekIso(firstDayEpoch)
    val totalDays = DateTimeUtils.daysInMonth(year, month)
    val leadingBlanks = firstDow - 1
    val cells = leadingBlanks + totalDays
    val rows = (cells + 6) / 7

    CadenceCard(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth()) {
            (1..7).forEach { iso ->
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = DateTimeUtils.dayOfWeekLetter(iso),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        for (row in 0 until rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (col in 0 until 7) {
                    val index = row * 7 + col
                    val dayNum = index - leadingBlanks + 1
                    if (dayNum in 1..totalDays) {
                        val dayEpoch = DateTimeUtils.toEpochDay(year, month, dayNum)
                        val isSelected = dayEpoch == selectedEpochDay
                        val isToday = dayEpoch == todayEpochDay
                        val hasActivities = activities.any { RecurrenceEngine.occursOn(it, dayEpoch) }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(MaterialTheme.shapes.small)
                                .background(
                                    when {
                                        isSelected -> Brush.linearGradient(listOf(ElectricViolet, CobaltBlue))
                                        isToday -> Brush.linearGradient(
                                            listOf(
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                            )
                                        )
                                        else -> Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                                    }
                                )
                                .border(
                                    width = if (isToday && !isSelected) 1.dp else 0.dp,
                                    color = if (isToday && !isSelected) ElectricViolet else Color.Transparent,
                                    shape = MaterialTheme.shapes.small
                                )
                                .clickable { onSelectDay(dayEpoch) },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "$dayNum",
                                    fontFamily = JetBrainsMono,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onBackground
                                )
                                if (hasActivities) {
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) Color.White else ElectricViolet)
                                    )
                                }
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

@Composable
private fun PlannerActivityCard(
    instance: ActivityInstance,
    use24Hour: Boolean,
    onToggleComplete: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val act = instance.activity
    val accent = Color(act.colorArgb)
    var menuExpanded by remember { mutableStateOf(false) }

    CadenceCard(
        onClick = onEdit,
        borderColor = if (instance.isCompleted) MintGreen.copy(alpha = 0.35f) else null,
        contentPadding = PaddingValues(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            VerticalAccentBar(
                color = if (instance.isCompleted) MintGreen else accent,
                height = 54.dp
            )
            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = act.title,
                        style = MaterialTheme.typography.titleMedium,
                        textDecoration = if (instance.isCompleted) TextDecoration.LineThrough else null,
                        modifier = Modifier.weight(1f)
                    )
                    if (act.flexibility == ScheduleFlexibility.FIXED) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Fixed",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "${DateTimeUtils.formatTimeRange(act.startMinute, act.endMinute, use24Hour)} • ${DateTimeUtils.formatDurationMinutes(act.durationMinutes)}",
                    fontFamily = JetBrainsMono,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = accent.copy(alpha = 0.16f),
                        shape = CircleShape
                    ) {
                        Text(
                            text = act.categoryName,
                            style = MaterialTheme.typography.labelMedium,
                            color = accent,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Repeat, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = act.recurrence.describe(),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (act.alarmEnabled) {
                        Icon(Icons.Rounded.Alarm, contentDescription = "Alarm", tint = ElectricViolet, modifier = Modifier.size(15.dp))
                    } else if (act.reminderMinutesBefore > 0) {
                        Icon(Icons.Rounded.Notifications, contentDescription = "Reminder", tint = CobaltBlue, modifier = Modifier.size(15.dp))
                    }
                }

                if (act.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = act.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (act.notes.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "Notes: ${act.notes}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(onClick = onToggleComplete) {
                Icon(
                    imageVector = if (instance.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = if (instance.isCompleted) "Completed" else "Complete activity",
                    tint = if (instance.isCompleted) MintGreen else accent
                )
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.testTag("activity_menu_${act.id}")
                ) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "Activity actions")
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Edit") },
                        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onEdit()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Duplicate") },
                        leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onDuplicate()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete") },
                        leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
}
