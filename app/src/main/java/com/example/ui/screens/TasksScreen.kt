package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.unit.dp
import com.example.domain.model.ActivityCategory
import com.example.domain.model.Subtask
import com.example.domain.model.TaskItem
import com.example.domain.model.TaskPriority
import com.example.domain.time.DateTimeUtils
import com.example.ui.components.CadenceCard
import com.example.ui.components.DatePickerModal
import com.example.ui.components.SectionEyebrow
import com.example.ui.components.TimePickerModal
import com.example.ui.components.VerticalAccentBar
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CobaltBlue
import com.example.ui.theme.CoralRed
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MintGreen
import com.example.ui.viewmodel.CadenceUiState
import com.example.ui.viewmodel.TaskFilter

@Composable
fun TasksScreen(
    state: CadenceUiState,
    onChangeFilter: (TaskFilter) -> Unit,
    onChangeCategory: (String?) -> Unit,
    onCreateTask: () -> Unit,
    onEditTask: (TaskItem) -> Unit,
    onToggleTask: (TaskItem) -> Unit,
    onToggleSubtask: (Long, Boolean) -> Unit,
    onDeleteTask: (Long) -> Unit
) {
    val use24Hour = state.preferences.use24HourTime
    val currentMinute = DateTimeUtils.currentMinuteOfDay(state.nowMillis)

    fun isTaskOverdue(task: TaskItem): Boolean {
        if (task.isCompleted || task.dueEpochDay == null) return false
        return task.dueEpochDay < state.todayEpochDay ||
            (task.dueEpochDay == state.todayEpochDay && (task.dueMinute ?: 1439) < currentMinute)
    }

    val filteredTasks = state.tasks.filter { task ->
        val matchesFilter = when (state.taskFilter) {
            TaskFilter.ALL -> true
            TaskFilter.ACTIVE -> !task.isCompleted
            TaskFilter.OVERDUE -> isTaskOverdue(task)
            TaskFilter.COMPLETED -> task.isCompleted
        }
        val matchesCat = state.selectedTaskCategory == null || task.categoryName == state.selectedTaskCategory
        matchesFilter && matchesCat
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("tasks_screen"),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    val overdueCount = state.tasks.count { isTaskOverdue(it) }
                    SectionEyebrow(
                        text = "${state.tasks.count { !it.isCompleted }} OPEN • $overdueCount OVERDUE",
                        color = if (overdueCount > 0) CoralRed else MaterialTheme.colorScheme.secondary
                    )
                    Text("Tasks & Homework", style = MaterialTheme.typography.displaySmall)
                }
                Surface(
                    shape = CircleShape,
                    color = Color.Transparent,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(CobaltBlue, ElectricViolet)))
                        .clickable(onClick = onCreateTask)
                        .testTag("add_task_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Task", style = MaterialTheme.typography.labelLarge, color = Color.White)
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    TaskFilter.ALL to "All",
                    TaskFilter.ACTIVE to "Active",
                    TaskFilter.OVERDUE to "Overdue",
                    TaskFilter.COMPLETED to "Completed"
                ).forEach { (filter, label) ->
                    FilterChip(
                        selected = state.taskFilter == filter,
                        onClick = { onChangeFilter(filter) },
                        label = { Text(label) }
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = state.selectedTaskCategory == null,
                    onClick = { onChangeCategory(null) },
                    label = { Text("All Categories") }
                )
                state.categories.forEach { cat ->
                    FilterChip(
                        selected = state.selectedTaskCategory == cat.name,
                        onClick = { onChangeCategory(cat.name) },
                        label = { Text(cat.name) }
                    )
                }
            }
        }

        if (filteredTasks.isEmpty()) {
            item {
                CadenceCard(onClick = onCreateTask, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(CobaltBlue.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.TaskAlt, contentDescription = null, tint = CobaltBlue, modifier = Modifier.size(26.dp))
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("No matching tasks", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Create tasks with deadlines, priorities, subtasks, and optional reminders.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filteredTasks, key = { "task_${it.id}" }) { task ->
                val overdue = isTaskOverdue(task)
                val priorityColor = when (task.priority) {
                    TaskPriority.URGENT -> CoralRed
                    TaskPriority.HIGH -> AmberGold
                    TaskPriority.MEDIUM -> CobaltBlue
                    TaskPriority.LOW -> MintGreen
                }

                CadenceCard(
                    onClick = { onEditTask(task) },
                    borderColor = when {
                        overdue -> CoralRed.copy(alpha = 0.55f)
                        task.isCompleted -> MintGreen.copy(alpha = 0.35f)
                        else -> null
                    },
                    contentPadding = PaddingValues(start = 12.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        VerticalAccentBar(
                            color = if (task.isCompleted) MintGreen else priorityColor,
                            height = 46.dp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Checkbox(
                            checked = task.isCompleted,
                            onCheckedChange = { onToggleTask(task) },
                            modifier = Modifier.testTag("task_checkbox_${task.id}")
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { onDeleteTask(task.id) },
                                    modifier = Modifier.testTag("delete_task_${task.id}")
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete task",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    color = priorityColor.copy(alpha = 0.16f),
                                    shape = CircleShape
                                ) {
                                    Text(
                                        text = task.priority.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = priorityColor,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                    )
                                }
                                Surface(
                                    color = Color(task.colorArgb).copy(alpha = 0.16f),
                                    shape = CircleShape
                                ) {
                                    Text(
                                        text = task.categoryName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color(task.colorArgb),
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                    )
                                }
                                if (overdue) {
                                    Surface(
                                        color = CoralRed.copy(alpha = 0.18f),
                                        shape = CircleShape
                                    ) {
                                        Text(
                                            text = "OVERDUE",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = CoralRed,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }

                            if (task.dueEpochDay != null) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val timeStr = task.dueMinute?.let { " at ${DateTimeUtils.formatTime(it, use24Hour)}" } ?: ""
                                    Text(
                                        text = "Due ${DateTimeUtils.formatDateCompact(task.dueEpochDay)}$timeStr",
                                        fontFamily = JetBrainsMono,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (overdue) CoralRed else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (task.reminderMinutesBefore > 0) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Icon(
                                            Icons.Rounded.Notifications,
                                            contentDescription = "Reminder set",
                                            tint = ElectricViolet,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }

                            if (task.description.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = task.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (task.subtasks.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                val doneSubs = task.subtasks.count { it.isCompleted }
                                val subProgress = doneSubs.toFloat() / task.subtasks.size
                                LinearProgressIndicator(
                                    progress = { subProgress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(CircleShape)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                task.subtasks.forEach { sub ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Checkbox(
                                            checked = sub.isCompleted,
                                            onCheckedChange = { checked -> onToggleSubtask(sub.id, checked) }
                                        )
                                        Text(
                                            text = sub.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            textDecoration = if (sub.isCompleted) TextDecoration.LineThrough else null
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditorSheet(
    initialTask: TaskItem?,
    todayEpochDay: Long,
    use24Hour: Boolean,
    categories: List<ActivityCategory>,
    onSave: (TaskItem) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember { mutableStateOf(initialTask?.title ?: "") }
    var description by remember { mutableStateOf(initialTask?.description ?: "") }
    var categoryName by remember { mutableStateOf(initialTask?.categoryName ?: categories.firstOrNull()?.name ?: "Study") }
    var colorArgb by remember { mutableLongStateOf(initialTask?.colorArgb ?: categories.firstOrNull()?.colorArgb ?: 0xFF3B82F6) }
    var priority by remember { mutableStateOf(initialTask?.priority ?: TaskPriority.MEDIUM) }
    var hasDeadline by remember { mutableStateOf(initialTask?.dueEpochDay != null) }
    var dueEpochDay by remember { mutableLongStateOf(initialTask?.dueEpochDay ?: todayEpochDay) }
    var dueMinute by remember { mutableIntStateOf(initialTask?.dueMinute ?: 18 * 60) }
    var reminderMinutes by remember { mutableIntStateOf(initialTask?.reminderMinutesBefore ?: 30) }
    var newSubtaskTitle by remember { mutableStateOf("") }
    val subtasks = remember {
        mutableStateListOf<Subtask>().apply {
            if (initialTask != null) addAll(initialTask.subtasks)
        }
    }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (initialTask == null) "New Task" else "Edit Task",
                style = MaterialTheme.typography.headlineSmall
            )

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    errorMsg = null
                },
                label = { Text("Task title *") },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("task_title_input")
            )
            if (errorMsg != null) {
                Text(errorMsg!!, color = CoralRed, style = MaterialTheme.typography.bodyMedium)
            }

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Details (optional)") },
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            )

            Text("Priority", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TaskPriority.entries.forEach { p ->
                    FilterChip(
                        selected = priority == p,
                        onClick = { priority = p },
                        label = { Text(p.label) }
                    )
                }
            }

            Text("Category", style = MaterialTheme.typography.labelLarge)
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

            CadenceCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Deadline", style = MaterialTheme.typography.titleMedium)
                    Switch(checked = hasDeadline, onCheckedChange = { hasDeadline = it })
                }

                if (hasDeadline) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showDatePicker = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(DateTimeUtils.formatDateCompact(dueEpochDay))
                        }
                        OutlinedButton(
                            onClick = { showTimePicker = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(DateTimeUtils.formatTime(dueMinute, use24Hour), fontFamily = JetBrainsMono)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Deadline Reminder", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(0 to "Off", 15 to "15m", 30 to "30m", 60 to "1h", 120 to "2h").forEach { (m, lbl) ->
                            FilterChip(
                                selected = reminderMinutes == m,
                                onClick = { reminderMinutes = m },
                                label = { Text(lbl) }
                            )
                        }
                    }
                }
            }

            Text("Subtasks", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = newSubtaskTitle,
                    onValueChange = { newSubtaskTitle = it },
                    label = { Text("Add subtask") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val trimmed = newSubtaskTitle.trim()
                        if (trimmed.isNotEmpty()) {
                            subtasks.add(Subtask(title = trimmed, sortOrder = subtasks.size))
                            newSubtaskTitle = ""
                        }
                    }
                ) {
                    Text("Add")
                }
            }

            subtasks.forEachIndexed { idx, sub ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = sub.isCompleted,
                        onCheckedChange = { checked ->
                            subtasks[idx] = sub.copy(isCompleted = checked)
                        }
                    )
                    Text(sub.title, modifier = Modifier.weight(1f))
                    IconButton(onClick = { subtasks.removeAt(idx) }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Remove subtask")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        if (title.isBlank()) {
                            errorMsg = "Please enter a task title"
                            return@Button
                        }
                        onSave(
                            TaskItem(
                                id = initialTask?.id ?: 0L,
                                title = title.trim(),
                                description = description.trim(),
                                categoryName = categoryName,
                                colorArgb = colorArgb,
                                priority = priority,
                                dueEpochDay = if (hasDeadline) dueEpochDay else null,
                                dueMinute = if (hasDeadline) dueMinute else null,
                                reminderMinutesBefore = if (hasDeadline) reminderMinutes else 0,
                                isCompleted = initialTask?.isCompleted ?: false,
                                completedAtMillis = initialTask?.completedAtMillis,
                                createdAtMillis = initialTask?.createdAtMillis ?: System.currentTimeMillis(),
                                subtasks = subtasks.toList()
                            )
                        )
                    },
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("save_task_button")
                ) {
                    Text(if (initialTask == null) "Create Task" else "Save Task")
                }
            }
        }
    }

    if (showDatePicker) {
        DatePickerModal(
            initialEpochDay = dueEpochDay,
            onDismiss = { showDatePicker = false },
            onConfirm = {
                dueEpochDay = it
                showDatePicker = false
            }
        )
    }

    if (showTimePicker) {
        TimePickerModal(
            initialMinuteOfDay = dueMinute,
            is24Hour = use24Hour,
            title = "Task Deadline Time",
            onDismiss = { showTimePicker = false },
            onConfirm = {
                dueMinute = it
                showTimePicker = false
            }
        )
    }
}
