package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.unit.sp
import com.example.alarm.NotificationHelper
import com.example.domain.model.ActivityInstance
import com.example.domain.model.RoutineActivity
import com.example.domain.model.ScheduleFlexibility
import com.example.domain.model.TaskItem
import com.example.domain.time.DateTimeUtils
import com.example.ui.components.CadenceCard
import com.example.ui.components.ColorDot
import com.example.ui.components.PermissionStatusCard
import com.example.ui.components.SectionEyebrow
import com.example.ui.components.SectionHeader
import com.example.ui.components.VerticalAccentBar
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
        animationSpec = tween(500),
        label = "daily_progress"
    )

    val pendingTasks = state.tasks.filter { !it.isCompleted }
    val completedTasks = state.tasks.filter { it.isCompleted }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dashboard_screen"),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Editorial Date Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    SectionEyebrow(DateTimeUtils.formatDateFull(state.todayEpochDay))
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Today's Cadence",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.testTag("dashboard_date_header")
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = Color.Transparent,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(ElectricViolet, CobaltBlue)))
                        .clickable(onClick = onQuickAddActivity)
                        .testTag("dashboard_quick_add_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "New Block",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                    }
                }
            }
        }

        if (!hasNotif || !hasExact) {
            item {
                PermissionStatusCard(onPermissionsUpdated = onPermissionsUpdated)
            }
        }

        // Next Upcoming Hero Instrument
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

        // Bento Progress + Sleep Row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                CadenceCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(86.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f)
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokeWidth = 9.dp.toPx()
                                val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                drawArc(
                                    color = trackColor,
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = stroke
                                )
                                if (animatedProgress > 0f) {
                                    drawArc(
                                        color = ElectricViolet.copy(alpha = 0.22f),
                                        startAngle = -90f,
                                        sweepAngle = 360f * animatedProgress,
                                        useCenter = false,
                                        style = Stroke(width = strokeWidth + 6.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                    drawArc(
                                        brush = Brush.sweepGradient(listOf(ElectricViolet, CobaltBlue, ElectricViolet)),
                                        startAngle = -90f,
                                        sweepAngle = 360f * animatedProgress,
                                        useCenter = false,
                                        style = stroke
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${(animatedProgress * 100).toInt()}%",
                                    fontFamily = JetBrainsMono,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "$completedActivitiesToday/$totalActivitiesToday",
                                    fontFamily = JetBrainsMono,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(18.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            SectionEyebrow("DAILY MOMENTUM")
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "$completedActivitiesToday of $goalTarget goal blocks",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(
                                    color = CobaltBlue.copy(alpha = 0.14f),
                                    shape = CircleShape
                                ) {
                                    Text(
                                        text = "${pendingTasks.size} Open Tasks",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = CobaltBlue,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                                Surface(
                                    color = MintGreen.copy(alpha = 0.14f),
                                    shape = CircleShape
                                ) {
                                    Text(
                                        text = "${completedTasks.size} Done",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MintGreen,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Compact Sleep Window Bento Strip
                val sleep = state.preferences.sleepSchedule
                val durationMin = DateTimeUtils.sleepDurationMinutes(sleep.bedtimeMinute, sleep.wakeUpMinute)
                CadenceCard(
                    onClick = onOpenSleep,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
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
                                    .size(38.dp)
                                    .clip(MaterialTheme.shapes.small)
                                    .background(CobaltBlue.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = CobaltBlue, modifier = Modifier.size(20.dp))
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Sleep Schedule", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${DateTimeUtils.formatTime(sleep.bedtimeMinute, use24Hour)} → ${DateTimeUtils.formatTime(sleep.wakeUpMinute, use24Hour)}",
                                    fontFamily = JetBrainsMono,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Surface(
                            color = CobaltBlue.copy(alpha = 0.14f),
                            shape = CircleShape
                        ) {
                            Text(
                                text = DateTimeUtils.formatDurationMinutes(durationMin),
                                fontFamily = JetBrainsMono,
                                style = MaterialTheme.typography.labelLarge,
                                color = CobaltBlue,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // Today's Timeline
        item {
            SectionHeader(
                title = "Today's Timeline",
                subtitle = if (state.todayInstances.isEmpty()) "Open schedule" else "$totalActivitiesToday activities planned",
                action = {
                    TextButton(onClick = onOpenPlanner) {
                        Text("Full Planner")
                    }
                }
            )
        }

        if (state.todayInstances.isEmpty()) {
            item {
                CadenceCard(
                    onClick = onQuickAddActivity,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(ElectricViolet.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EventAvailable,
                                contentDescription = null,
                                tint = ElectricViolet,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Your day is wide open", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap to create your first routine block with smart conflict checks and real alarms.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(state.todayInstances, key = { "${it.activity.id}_${it.epochDay}" }) { instance ->
                TimelineActivityRow(
                    instance = instance,
                    use24Hour = use24Hour,
                    onToggleComplete = {
                        onToggleActivityComplete(instance.activity.id, instance.epochDay)
                    },
                    onClick = { onEditActivity(instance.activity) }
                )
            }
        }

        // Tasks Preview
        item {
            SectionHeader(
                title = "Priority Tasks",
                subtitle = "${pendingTasks.size} remaining • ${completedTasks.size} completed",
                action = {
                    TextButton(onClick = onOpenTasks) {
                        Text("All Tasks")
                    }
                }
            )
        }

        if (state.tasks.isEmpty()) {
            item {
                CadenceCard(onClick = onOpenTasks, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(MaterialTheme.shapes.small)
                                .background(CobaltBlue.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.TaskAlt, contentDescription = null, tint = CobaltBlue, modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("No tasks tracked yet", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Add homework, deadlines, priorities, and subtasks.",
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
                    borderColor = if (isOverdue) CoralRed.copy(alpha = 0.5f) else null,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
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
                                shape = CircleShape
                            ) {
                                Text(
                                    text = "Overdue",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CoralRed,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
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
    val shape = MaterialTheme.shapes.large
    Surface(
        shape = shape,
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(
                listOf(
                    ElectricViolet.copy(alpha = 0.65f),
                    CobaltBlue.copy(alpha = 0.45f),
                    Color.Transparent
                )
            )
        ),
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        ElectricViolet.copy(alpha = 0.20f),
                        CobaltBlue.copy(alpha = 0.14f),
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.92f)
                    )
                )
            )
            .clickable {
                if (nextInstance != null) onEditActivity(nextInstance.activity)
                else onCreateActivity()
            }
            .testTag("next_activity_hero")
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (nextInstance != null) MintGreen else MaterialTheme.colorScheme.onSurfaceVariant)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    SectionEyebrow(
                        text = if (nextInstance != null) "UP NEXT" else "SCHEDULE CLEAR",
                        color = if (nextInstance != null) ElectricViolet else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (nextInstance != null) {
                    Surface(
                        color = Color(nextInstance.activity.colorArgb).copy(alpha = 0.18f),
                        shape = CircleShape
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ColorDot(nextInstance.activity.colorArgb, sizeDp = 7)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = nextInstance.activity.categoryName,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(nextInstance.activity.colorArgb),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (nextInstance != null && nextTriggerMillis != null) {
                val act = nextInstance.activity
                Text(
                    text = DateTimeUtils.formatCountdown(nextTriggerMillis - nowMillis),
                    fontFamily = JetBrainsMono,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.testTag("next_activity_countdown")
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = act.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${DateTimeUtils.formatTimeRange(act.startMinute, act.endMinute, use24Hour)} • ${DateTimeUtils.formatDurationMinutes(act.durationMinutes)}",
                    fontFamily = JetBrainsMono,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = "All caught up for today",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Tap to add a new routine block or inspect tomorrow's plan.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun TimelineActivityRow(
    instance: ActivityInstance,
    use24Hour: Boolean,
    onToggleComplete: () -> Unit,
    onClick: () -> Unit
) {
    val act = instance.activity
    val accent = Color(act.colorArgb)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left Time Column
        Column(
            modifier = Modifier.width(72.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = DateTimeUtils.formatTime(act.startMinute, use24Hour),
                fontFamily = JetBrainsMono,
                style = MaterialTheme.typography.labelLarge,
                color = if (instance.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = DateTimeUtils.formatDurationMinutes(act.durationMinutes),
                fontFamily = JetBrainsMono,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Timeline Card
        CadenceCard(
            onClick = onClick,
            borderColor = if (instance.isCompleted) MintGreen.copy(alpha = 0.35f) else null,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                VerticalAccentBar(
                    color = if (instance.isCompleted) MintGreen else accent,
                    height = 38.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = act.title,
                        style = MaterialTheme.typography.titleMedium,
                        textDecoration = if (instance.isCompleted) TextDecoration.LineThrough else null,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = act.categoryName,
                            style = MaterialTheme.typography.labelMedium,
                            color = accent,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (act.flexibility == ScheduleFlexibility.FIXED) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "Fixed",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        if (act.alarmEnabled) {
                            Icon(
                                imageVector = Icons.Rounded.Alarm,
                                contentDescription = "Alarm",
                                tint = ElectricViolet,
                                modifier = Modifier.size(14.dp)
                            )
                        } else if (act.reminderMinutesBefore > 0) {
                            Icon(
                                imageVector = Icons.Rounded.Notifications,
                                contentDescription = "Reminder",
                                tint = CobaltBlue,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onToggleComplete,
                    modifier = Modifier.testTag("toggle_activity_${act.id}")
                ) {
                    Icon(
                        imageVector = if (instance.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = if (instance.isCompleted) "Mark incomplete" else "Mark complete",
                        tint = if (instance.isCompleted) MintGreen else accent
                    )
                }
            }
        }
    }
}
