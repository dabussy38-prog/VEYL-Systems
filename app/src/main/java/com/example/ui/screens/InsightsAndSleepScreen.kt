package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.DayStatPoint
import com.example.domain.model.SleepSchedule
import com.example.domain.time.DateTimeUtils
import com.example.ui.components.CadenceCard
import com.example.ui.components.SectionEyebrow
import com.example.ui.components.TimePickerModal
import com.example.ui.components.rememberAlarmRingtonePicker
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CobaltBlue
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MintGreen
import com.example.ui.viewmodel.CadenceUiState

enum class InsightsSubTab {
    STATS,
    SLEEP
}

@Composable
fun InsightsAndSleepScreen(
    state: CadenceUiState,
    activeSubTab: InsightsSubTab,
    onChangeSubTab: (InsightsSubTab) -> Unit,
    onUpdateGoals: (Int, Int) -> Unit,
    onSaveSleepSchedule: (SleepSchedule) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("insights_screen"),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionEyebrow(if (activeSubTab == InsightsSubTab.STATS) "ANALYTICS & CONSISTENCY" else "REST & RECOVERY")
                Text(
                    text = if (activeSubTab == InsightsSubTab.STATS) "Goals & Progress" else "Sleep Schedule",
                    style = MaterialTheme.typography.displaySmall
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    val tabs = listOf(
                        InsightsSubTab.STATS to "Goals & Stats",
                        InsightsSubTab.SLEEP to "Sleep"
                    )
                    tabs.forEachIndexed { idx, (tab, label) ->
                        SegmentedButton(
                            selected = activeSubTab == tab,
                            onClick = { onChangeSubTab(tab) },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                            modifier = Modifier.testTag("insights_tab_${tab.name.lowercase()}")
                        ) {
                            Text(label)
                        }
                    }
                }
            }
        }

        if (activeSubTab == InsightsSubTab.STATS) {
            val stats = state.weeklyStats
            val todayDone = state.todayInstances.count { it.isCompleted }
            val dailyGoal = state.preferences.dailyGoalCount.coerceAtLeast(1)
            val weeklyGoal = state.preferences.weeklyGoalCount.coerceAtLeast(1)
            val activityMap = state.activities.associateBy { it.id }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CadenceCard(
                        borderColor = ElectricViolet.copy(alpha = 0.35f),
                        modifier = Modifier.weight(1f)
                    ) {
                        SectionEyebrow("WEEKLY RATE")
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${stats.completionPercent}%",
                            fontFamily = JetBrainsMono,
                            style = MaterialTheme.typography.displaySmall,
                            color = ElectricViolet
                        )
                        Text(
                            text = "${stats.totalCompleted} / ${stats.totalPlanned} planned",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    CadenceCard(
                        borderColor = AmberGold.copy(alpha = 0.35f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = AmberGold, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            SectionEyebrow("STREAK", color = AmberGold)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${stats.currentStreakDays}d",
                            fontFamily = JetBrainsMono,
                            style = MaterialTheme.typography.displaySmall,
                            color = AmberGold
                        )
                        Text(
                            text = "${stats.completedTasksThisWeek} tasks done",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                CadenceCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Daily & Weekly Goals", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(14.dp))

                    GoalProgressRow(
                        label = "Daily Goal ($todayDone / $dailyGoal)",
                        progress = (todayDone.toFloat() / dailyGoal).coerceIn(0f, 1f),
                        onMinus = { if (dailyGoal > 1) onUpdateGoals(dailyGoal - 1, weeklyGoal) },
                        onPlus = { if (dailyGoal < 30) onUpdateGoals(dailyGoal + 1, weeklyGoal) }
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    GoalProgressRow(
                        label = "Weekly Goal (${stats.totalCompleted} / $weeklyGoal)",
                        progress = (stats.totalCompleted.toFloat() / weeklyGoal).coerceIn(0f, 1f),
                        onMinus = { if (weeklyGoal > 1) onUpdateGoals(dailyGoal, weeklyGoal - 1) },
                        onPlus = { if (weeklyGoal < 200) onUpdateGoals(dailyGoal, weeklyGoal + 1) }
                    )
                }
            }

            item {
                CadenceCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Weekly Completion", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Monday through Sunday completion rate",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    WeeklyBarChart(points = stats.dailyPoints)
                }
            }

            if (stats.categoryBreakdown.isNotEmpty()) {
                item {
                    CadenceCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Category Breakdown", style = MaterialTheme.typography.titleLarge)
                        Spacer(modifier = Modifier.height(12.dp))
                        val totalCat = stats.categoryBreakdown.values.sum().coerceAtLeast(1)
                        stats.categoryBreakdown.forEach { (cat, count) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(cat, style = MaterialTheme.typography.bodyMedium)
                                Text("$count done", fontFamily = JetBrainsMono, style = MaterialTheme.typography.bodyMedium)
                            }
                            LinearProgressIndicator(
                                progress = { (count.toFloat() / totalCat).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
            }

            item {
                SectionEyebrow("RECENT ACTIVITY HISTORY")
            }

            if (state.completions.isEmpty()) {
                item {
                    CadenceCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Complete activities on your dashboard or planner to record your history.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(state.completions.take(15), key = { "hist_${it.id}" }) { rec ->
                    val actTitle = activityMap[rec.activityId]?.title ?: "Routine Activity"
                    CadenceCard(
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MintGreen, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(actTitle, style = MaterialTheme.typography.titleMedium)
                            }
                            Text(
                                text = DateTimeUtils.formatDateCompact(rec.epochDay),
                                fontFamily = JetBrainsMono,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        } else {
            item {
                SleepManagementSection(
                    schedule = state.preferences.sleepSchedule,
                    use24Hour = state.preferences.use24HourTime,
                    onSave = onSaveSleepSchedule
                )
            }
        }
    }
}

@Composable
private fun GoalProgressRow(
    label: String,
    progress: Float,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = onMinus) { Text("-") }
                OutlinedButton(onClick = onPlus) { Text("+") }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
        )
    }
}

@Composable
private fun WeeklyBarChart(points: List<DayStatPoint>) {
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f)
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    Column {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
        ) {
            if (points.isEmpty()) return@Canvas
            val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
            drawLine(
                color = gridColor,
                start = Offset(0f, size.height * 0.5f),
                end = Offset(size.width, size.height * 0.5f),
                strokeWidth = 1.dp.toPx(),
                pathEffect = dash
            )

            val barSlotWidth = size.width / points.size
            val barWidth = (barSlotWidth * 0.44f).coerceAtMost(26.dp.toPx())
            points.forEachIndexed { index, point ->
                val x = index * barSlotWidth + (barSlotWidth - barWidth) / 2f
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(x, 0f),
                    size = Size(barWidth, size.height),
                    cornerRadius = CornerRadius(14f, 14f)
                )
                val fillHeight = (size.height * point.rate).coerceAtLeast(if (point.completedCount > 0) 14f else 0f)
                if (fillHeight > 0f) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(ElectricViolet, CobaltBlue)),
                        topLeft = Offset(x, size.height - fillHeight),
                        size = Size(barWidth, fillHeight),
                        cornerRadius = CornerRadius(14f, 14f)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            points.forEach { point ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = point.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${point.completedCount}/${point.plannedCount}",
                        fontFamily = JetBrainsMono,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SleepManagementSection(
    schedule: SleepSchedule,
    use24Hour: Boolean,
    onSave: (SleepSchedule) -> Unit
) {
    var showBedtimePicker by remember { mutableStateOf(false) }
    var showWakePicker by remember { mutableStateOf(false) }

    val ringtonePicker = rememberAlarmRingtonePicker { uri, title ->
        onSave(schedule.copy(alarmSoundUri = uri, alarmSoundTitle = title))
    }

    val plannedDuration = DateTimeUtils.sleepDurationMinutes(schedule.bedtimeMinute, schedule.wakeUpMinute)

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        CadenceCard(
            borderColor = CobaltBlue.copy(alpha = 0.5f),
            containerColor = CobaltBlue.copy(alpha = 0.10f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    SectionEyebrow("PLANNED SLEEP DURATION", color = CobaltBlue)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = DateTimeUtils.formatDurationMinutes(plannedDuration),
                        fontFamily = JetBrainsMono,
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.testTag("sleep_duration_display")
                    )
                }
                Switch(
                    checked = schedule.enabled,
                    onCheckedChange = { onSave(schedule.copy(enabled = it)) }
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            // Visual 24-hour sleep window ribbon
            val trackBg = MaterialTheme.colorScheme.surfaceContainerHighest
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
            ) {
                drawRoundRect(
                    color = trackBg,
                    size = size,
                    cornerRadius = CornerRadius(12f, 12f)
                )
                val fraction = (plannedDuration / 1440f).coerceIn(0.05f, 1f)
                val startFrac = ((schedule.bedtimeMinute / 1440f) * 0.5f).coerceIn(0f, 1f - fraction)
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(ElectricViolet, CobaltBlue)),
                    topLeft = Offset(size.width * startFrac, 0f),
                    size = Size(size.width * fraction, size.height),
                    cornerRadius = CornerRadius(12f, 12f)
                )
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
                    text = DateTimeUtils.formatTime(schedule.bedtimeMinute, use24Hour),
                    fontFamily = JetBrainsMono,
                    style = MaterialTheme.typography.headlineSmall
                )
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
                    text = DateTimeUtils.formatTime(schedule.wakeUpMinute, use24Hour),
                    fontFamily = JetBrainsMono,
                    style = MaterialTheme.typography.headlineSmall
                )
            }
        }

        CadenceCard(modifier = Modifier.fillMaxWidth()) {
            Text("Bedtime Wind-Down Reminder", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(0 to "Off", 15 to "15m", 30 to "30m", 45 to "45m", 60 to "1h").forEach { (mins, lbl) ->
                    FilterChip(
                        selected = schedule.bedtimeReminderMinutesBefore == mins,
                        onClick = { onSave(schedule.copy(bedtimeReminderMinutesBefore = mins)) },
                        label = { Text(lbl) }
                    )
                }
            }
        }

        CadenceCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Alarm, contentDescription = null, tint = ElectricViolet)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("Wake-Up Alarm", style = MaterialTheme.typography.titleMedium)
                        Text("Scheduled via AlarmManager for daily wake-up", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Switch(
                    checked = schedule.wakeUpAlarmEnabled,
                    onCheckedChange = { onSave(schedule.copy(wakeUpAlarmEnabled = it)) },
                    modifier = Modifier.testTag("sleep_wake_alarm_switch")
                )
            }

            if (schedule.wakeUpAlarmEnabled) {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { ringtonePicker(schedule.alarmSoundUri) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Alarm Sound: ${schedule.alarmSoundTitle}")
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Vibration", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = schedule.vibrate,
                        onCheckedChange = { onSave(schedule.copy(vibrate = it)) }
                    )
                }
                Text("Snooze Length", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 10, 15, 20).forEach { mins ->
                        FilterChip(
                            selected = schedule.snoozeMinutes == mins,
                            onClick = { onSave(schedule.copy(snoozeMinutes = mins)) },
                            label = { Text("${mins}m") }
                        )
                    }
                }
            }
        }
    }

    if (showBedtimePicker) {
        TimePickerModal(
            initialMinuteOfDay = schedule.bedtimeMinute,
            is24Hour = use24Hour,
            title = "Preferred Bedtime",
            onDismiss = { showBedtimePicker = false },
            onConfirm = {
                onSave(schedule.copy(bedtimeMinute = it))
                showBedtimePicker = false
            }
        )
    }

    if (showWakePicker) {
        TimePickerModal(
            initialMinuteOfDay = schedule.wakeUpMinute,
            is24Hour = use24Hour,
            title = "Preferred Wake-Up Time",
            onDismiss = { showWakePicker = false },
            onConfirm = {
                onSave(schedule.copy(wakeUpMinute = it))
                showWakePicker = false
            }
        )
    }
}
