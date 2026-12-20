package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.alarm.NotificationHelper
import com.example.domain.model.ActivityInstance
import com.example.domain.model.RoutineActivity
import com.example.domain.model.ScheduleFlexibility
import com.example.domain.model.TaskItem
import com.example.domain.time.DateTimeUtils
import com.example.ui.components.CadenceCard
import com.example.ui.components.ColorDot
import com.example.ui.components.PermissionStatusCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CobaltBlue
import com.example.ui.theme.CoralRed
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MintGreen
import com.example.ui.viewmodel.CadenceUiState

@Composable
fun DashboardScreen(
    state: CadenceUiState,
    onQuickAddActivity: () -> Unit,
    onToggleActivityComplete: (Long, Long) -> Unit,
    onEditActivity: (RoutineActivity) -> Unit,
    onToggleTaskComplete: (TaskItem) -> Unit,
    onOpenPlanner: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenSleep: () -> Unit,
    onPermissionsUpdated: () -> Unit
) {
    val context = LocalContext.current
    val use24Hour = state.preferences.use24HourTime
    val hasNotif = NotificationHelper.hasNotificationPermission(context)
    val hasExact = NotificationHelper.canScheduleExactAlarms(context)

    val completedActivitiesToday = state.todayInstances.count { it.isCompleted }
    val totalActivitiesToday = state.todayInstances.size
    val goalTarget = state.preferences.dailyGoalCount.coerceAtLeast(1)
    val progressTarget = maxOf(totalActivitiesToday, goalTarget)
    val rawProgress = (completedActivitiesToday.toFloat() / progressTarget).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(450),
        label = "daily_progress"
    )

    val pendingTasks = state.tasks.filter { !it.isCompleted }
    val completedTasks = state.tasks.filter { it.isCompleted }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dashboard_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Date Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Today",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = DateTimeUtils.formatDateFull(state.todayEpochDay),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.testTag("dashboard_date_header")
                    )
                }
                Button(
                    onClick = onQuickAddActivity,
                    modifier = Modifier.testTag("dashboard_quick_add_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Quick Add")
                }
            }
        }

        // Permission banner if missing
        if (!hasNotif || !hasExact) {
            item {
                PermissionStatusCard(onPermissionsUpdated = onPermissionsUpdated)
            }
        }

        // Next Upcoming Activity + Live Countdown Hero
        item {
            NextActivityHeroCard(
                nextInstance = state.nextUpcomingInstance,
                nextTriggerMillis = state.nextUpcomingMillis,
                nowMillis = state.nowMillis,
                use24Hour = use24Hour,
                onCreateActivity = onQuickAddActivity,
                onEditActivity = onEditActivity
            )
        }

        // Daily Progress + Task Summary Row
        item {
            CadenceCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(84.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val stroke = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                            drawArc(
                                color = trackColor,
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = stroke
                            )
                            drawArc(
                                brush = Brush.sweepGradient(listOf(ElectricViolet, CobaltBlue, ElectricViolet)),
                                startAngle = -90f,
                                sweepAngle = 360f * animatedProgress,
                                useCenter = false,
                                style = stroke
                            )
                        }
                        Text(
                            text = "${(animatedProgress * 100).toInt()}%",
                            fontFamily = JetBrainsMono,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Daily Progress",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "$completedActivitiesToday of $totalActivitiesToday activities done • Goal $goalTarget",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                shape = MaterialTheme.shapes.small
                            ) {
                                Text(
                                    text = "${pendingTasks.size} Tasks Left",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Surface(
                                color = MintGreen.copy(alpha = 0.16f),
                                shape = MaterialTheme.shapes.small
                            ) {
                                Text(
                                    text = "${completedTasks.size} Done",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MintGreen,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Sleep Snapshot Pill
        item {
            val sleep = state.preferences.sleepSchedule
            val durationMin = DateTimeUtils.sleepDurationMinutes(sleep.bedtimeMinute, sleep.wakeUpMinute)
            CadenceCard(
                onClick = onOpenSleep,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(MaterialTheme.shapes.small)
                                .background(CobaltBlue.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = CobaltBlue)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Sleep Window", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${DateTimeUtils.formatTime(sleep.bedtimeMinute, use24Hour)} → ${DateTimeUtils.formatTime(sleep.wakeUpMinute, use24Hour)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = DateTimeUtils.formatDurationMinutes(durationMin),
                            fontFamily = JetBrainsMono,
                            style = MaterialTheme.typography.titleMedium,
                            color = CobaltBlue
                        )
                        Text(
                            text = if (sleep.wakeUpAlarmEnabled) "Wake alarm on" else "Wake alarm off",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Today's Activities
        item {
            SectionHeader(
                title = "Today's Activities",
                subtitle = if (state.todayInstances.isEmpty()) "No routines scheduled for today" else "$totalActivitiesToday scheduled",
                action = {
                    TextButton(onClick = onOpenPlanner) {
                        Text("Open Planner")
                    }
                }
            )
        }

        if (state.todayInstances.isEmpty()) {
            item {
                CadenceCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EventAvailable,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Your day is open",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Tap Quick Add to build your personal routine with smart conflict checks and real alarms.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(state.todayInstances, key = { "${it.activity.id}_${it.epochDay}" }) { instance ->
                DashboardActivityRow(
                    instance = instance,
                    use24Hour = use24Hour,
                    onToggleComplete = {
                        onToggleActivityComplete(instance.activity.id, instance.epochDay)
                    },
                    onClick = { onEditActivity(instance.activity) }
                )
            }
        }

        // Tasks Snapshot
        item {
            SectionHeader(
                title = "Tasks & Deadlines",
                subtitle = "${pendingTasks.size} remaining • ${completedTasks.size} completed",
                action = {
                    TextButton(onClick = onOpenTasks) {
                        Text("Manage All")
                    }
                }
            )
        }

        if (state.tasks.isEmpty()) {
            item {
                CadenceCard(onClick = onOpenTasks, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.TaskAlt, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("No tasks yet", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Open Tasks to track assignments, priorities, subtasks, and deadlines.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        } else {
            items(
                items = (pendingTasks.take(4) + completedTasks.take(2)),
                key = { "dash_task_${it.id}" }
            ) { task ->
                val isOverdue = !task.isCompleted && task.dueEpochDay != null && (
                    task.dueEpochDay < state.todayEpochDay ||
                        (task.dueEpochDay == state.todayEpochDay && (task.dueMinute ?: 1439) < DateTimeUtils.currentMinuteOfDay(state.nowMillis))
                    )
                CadenceCard(
                    onClick = onOpenTasks,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = task.isCompleted,
                            onCheckedChange = { onToggleTaskComplete(task) }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.titleMedium,
                                textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val dueLabel = task.dueEpochDay?.let {
                                val timePart = task.dueMinute?.let { m -> " • ${DateTimeUtils.formatTime(m, use24Hour)}" } ?: ""
                                DateTimeUtils.formatDateCompact(it) + timePart
                            } ?: "No deadline"
                            Text(
                                text = "${task.priority.label} • $dueLabel",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isOverdue) CoralRed else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isOverdue) {
                            Surface(
                                color = CoralRed.copy(alpha = 0.16f),
                                shape = MaterialTheme.shapes.small
                            ) {
                                Text(
                                    text = "Overdue",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CoralRed,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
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
private fun NextActivityHeroCard(
    nextInstance: ActivityInstance?,
    nextTriggerMillis: Long?,
    nowMillis: Long,
    use24Hour: Boolean,
    onCreateActivity: () -> Unit,
    onEditActivity: (RoutineActivity) -> Unit
) {
    val gradient = Brush.linearGradient(
        colors = listOf(
            ElectricViolet.copy(alpha = 0.24f),
            CobaltBlue.copy(alpha = 0.18f),
            MaterialTheme.colorScheme.surfaceVariant
        )
    )
    Surface(
        shape = MaterialTheme.shapes.large,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            ElectricViolet.copy(alpha = 0.45f)
        ),
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(gradient)
            .clickable {
                if (nextInstance != null) onEditActivity(nextInstance.activity)
                else onCreateActivity()
            }
            .testTag("next_activity_hero")
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = ElectricViolet,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "NEXT UPCOMING",
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricViolet,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (nextInstance != null && nextTriggerMillis != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.background.copy(alpha = 0.65f),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = DateTimeUtils.formatCountdown(nextTriggerMillis - nowMillis),
                            fontFamily = JetBrainsMono,
                            style = MaterialTheme.typography.labelLarge,
                            color = CobaltBlue,
                            modifier = Modifier
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                                .testTag("next_activity_countdown")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (nextInstance != null) {
                val act = nextInstance.activity
                Text(
                    text = act.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ColorDot(act.colorArgb)
                    Text(
                        text = "${act.categoryName} • ${DateTimeUtils.formatTimeRange(act.startMinute, act.endMinute, use24Hour)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Text(
                    text = "No upcoming activities left today",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Tap to schedule a new activity or adjust your routine.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DashboardActivityRow(
    instance: ActivityInstance,
    use24Hour: Boolean,
    onToggleComplete: () -> Unit,
    onClick: () -> Unit
) {
    val act = instance.activity
    CadenceCard(
        onClick = onClick,
        borderColor = if (instance.isCompleted) MintGreen.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onToggleComplete,
                modifier = Modifier.testTag("toggle_activity_${act.id}")
            ) {
                Icon(
                    imageVector = if (instance.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = if (instance.isCompleted) "Mark incomplete" else "Mark complete",
                    tint = if (instance.isCompleted) MintGreen else Color(act.colorArgb)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = act.title,
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (instance.isCompleted) TextDecoration.LineThrough else null,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = DateTimeUtils.formatTimeRange(act.startMinute, act.endMinute, use24Hour),
                        fontFamily = JetBrainsMono,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = act.categoryName,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(act.colorArgb)
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (act.flexibility == ScheduleFlexibility.FIXED) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Fixed activity",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
                if (act.alarmEnabled) {
                    Icon(
                        imageVector = Icons.Rounded.Alarm,
                        contentDescription = "Alarm enabled",
                        tint = ElectricViolet,
                        modifier = Modifier.size(18.dp)
                    )
                } else if (act.reminderMinutesBefore > 0) {
                    Icon(
                        imageVector = Icons.Rounded.Notifications,
                        contentDescription = "Reminder enabled",
                        tint = CobaltBlue,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
