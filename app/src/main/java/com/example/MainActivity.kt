package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.RoutineActivity
import com.example.domain.model.TaskItem
import com.example.domain.model.ThemeMode
import com.example.ui.components.AmbientBackdrop
import com.example.ui.screens.ActivityEditorSheet
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.InsightsAndSleepScreen
import com.example.ui.screens.InsightsSubTab
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PlannerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TaskEditorSheet
import com.example.ui.screens.TasksScreen
import com.example.ui.theme.CadenceTheme
import com.example.ui.theme.CobaltBlue
import com.example.ui.theme.ElectricViolet
import com.example.ui.viewmodel.MainViewModel

enum class CadenceDestination(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Home", Icons.Rounded.Home, Icons.Outlined.Home),
    PLANNER("Planner", Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth),
    TASKS("Tasks", Icons.Rounded.CheckBox, Icons.Outlined.CheckBox),
    INSIGHTS("Progress", Icons.Rounded.BarChart, Icons.Outlined.BarChart),
    SETTINGS("Settings", Icons.Rounded.Settings, Icons.Outlined.Settings)
}

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            var previewThemeOverride by remember { mutableStateOf<ThemeMode?>(null) }

            val activeThemeMode = if (!state.preferences.onboardingCompleted && previewThemeOverride != null) {
                previewThemeOverride!!
            } else {
                state.preferences.themeMode
            }
            val useDark = when (activeThemeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            CadenceTheme(darkTheme = useDark) {
                when {
                    state.isLoading -> {
                        AmbientBackdrop {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = ElectricViolet)
                            }
                        }
                    }
                    !state.preferences.onboardingCompleted -> {
                        OnboardingScreen(
                            initialTheme = activeThemeMode,
                            onThemePreview = { previewThemeOverride = it },
                            onComplete = { theme, sleep, firstActivity ->
                                previewThemeOverride = null
                                viewModel.completeOnboarding(theme, sleep, firstActivity)
                            },
                            onSkip = {
                                previewThemeOverride = null
                                viewModel.skipOnboarding()
                            }
                        )
                    }
                    else -> {
                        CadenceMainShell(viewModel = viewModel)
                    }
                }
            }
        }
    }
}

@Composable
private fun CadenceMainShell(viewModel: MainViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var currentTab by rememberSaveable { mutableStateOf(CadenceDestination.HOME) }
    var insightsSubTab by rememberSaveable { mutableStateOf(InsightsSubTab.STATS) }
    var showActivityEditor by remember { mutableStateOf(false) }
    var editingActivity by remember { mutableStateOf<RoutineActivity?>(null) }
    var showTaskEditor by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TaskItem?>(null) }
    var permissionRefreshTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    BackHandler(enabled = currentTab != CadenceDestination.HOME) {
        currentTab = CadenceDestination.HOME
    }

    val openNewActivity: () -> Unit = {
        editingActivity = null
        showActivityEditor = true
    }

    val openNewTask: () -> Unit = {
        editingTask = null
        showTaskEditor = true
    }

    AmbientBackdrop {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideScreen = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!isWideScreen) {
                        GlassBottomNavBar(
                            currentTab = currentTab,
                            onSelectTab = { currentTab = it }
                        )
                    }
                },
                floatingActionButton = {
                    when (currentTab) {
                        CadenceDestination.HOME, CadenceDestination.PLANNER -> {
                            FloatingActionButton(
                                onClick = openNewActivity,
                                shape = CircleShape,
                                containerColor = ElectricViolet,
                                contentColor = Color.White,
                                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
                                modifier = Modifier.testTag("quick_add_activity_fab")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Quick add activity")
                            }
                        }
                        CadenceDestination.TASKS -> {
                            FloatingActionButton(
                                onClick = openNewTask,
                                shape = CircleShape,
                                containerColor = CobaltBlue,
                                contentColor = Color.White,
                                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
                                modifier = Modifier.testTag("quick_add_task_fab")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Quick add task")
                            }
                        }
                        else -> Unit
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (isWideScreen) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            CadenceDestination.entries.forEach { dest ->
                                val selected = currentTab == dest
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = dest },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label) },
                                    modifier = Modifier.testTag("nav_rail_${dest.name.lowercase()}")
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 720.dp)
                        ) {
                            when (currentTab) {
                                CadenceDestination.HOME -> {
                                    val _tick = permissionRefreshTick
                                    DashboardScreen(
                                        state = state,
                                        onQuickAddActivity = openNewActivity,
                                        onToggleActivityComplete = viewModel::toggleActivityCompleted,
                                        onEditActivity = {
                                            editingActivity = it
                                            showActivityEditor = true
                                        },
                                        onToggleTaskComplete = viewModel::toggleTaskCompleted,
                                        onOpenPlanner = { currentTab = CadenceDestination.PLANNER },
                                        onOpenTasks = { currentTab = CadenceDestination.TASKS },
                                        onOpenSleep = {
                                            insightsSubTab = InsightsSubTab.SLEEP
                                            currentTab = CadenceDestination.INSIGHTS
                                        },
                                        onPermissionsUpdated = { permissionRefreshTick++ }
                                    )
                                }

                                CadenceDestination.PLANNER -> {
                                    PlannerScreen(
                                        state = state,
                                        onSelectDate = viewModel::selectPlannerDate,
                                        onChangeViewMode = viewModel::setPlannerViewMode,
                                        onCreateActivity = openNewActivity,
                                        onEditActivity = {
                                            editingActivity = it
                                            showActivityEditor = true
                                        },
                                        onDuplicateActivity = viewModel::duplicateActivity,
                                        onDeleteActivity = viewModel::deleteActivity,
                                        onToggleComplete = viewModel::toggleActivityCompleted
                                    )
                                }

                                CadenceDestination.TASKS -> {
                                    TasksScreen(
                                        state = state,
                                        onChangeFilter = viewModel::setTaskFilter,
                                        onChangeCategory = viewModel::setSelectedTaskCategory,
                                        onCreateTask = openNewTask,
                                        onEditTask = {
                                            editingTask = it
                                            showTaskEditor = true
                                        },
                                        onToggleTask = viewModel::toggleTaskCompleted,
                                        onToggleSubtask = viewModel::toggleSubtaskCompleted,
                                        onDeleteTask = viewModel::deleteTask
                                    )
                                }

                                CadenceDestination.INSIGHTS -> {
                                    InsightsAndSleepScreen(
                                        state = state,
                                        activeSubTab = insightsSubTab,
                                        onChangeSubTab = { insightsSubTab = it },
                                        onUpdateGoals = viewModel::setGoals,
                                        onSaveSleepSchedule = viewModel::saveSleepSchedule
                                    )
                                }

                                CadenceDestination.SETTINGS -> {
                                    val _tick = permissionRefreshTick
                                    SettingsScreen(
                                        state = state,
                                        onSetThemeMode = viewModel::setThemeMode,
                                        onSet24HourTime = viewModel::setUse24HourTime,
                                        onUpdateNotificationSettings = viewModel::setNotificationSettings,
                                        onCreateLocalBackup = viewModel::createLocalBackup,
                                        onRestoreLocalBackup = viewModel::restoreLocalBackup,
                                        onExportUri = viewModel::exportToUri,
                                        onImportUri = viewModel::importFromUri,
                                        onResetAllData = viewModel::resetAllData,
                                        onPermissionsUpdated = { permissionRefreshTick++ }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showActivityEditor) {
        val defaultDay = if (currentTab == CadenceDestination.PLANNER) {
            state.selectedDateEpochDay
        } else {
            state.todayEpochDay
        }
        ActivityEditorSheet(
            initialActivity = editingActivity,
            defaultEpochDay = defaultDay,
            defaultReminderMinutes = state.preferences.defaultReminderMinutes,
            defaultSnoozeMinutes = state.preferences.defaultSnoozeMinutes,
            defaultVibrate = state.preferences.vibrateByDefault,
            use24Hour = state.preferences.use24HourTime,
            categories = state.categories,
            onEvaluateConflicts = viewModel::evaluateConflicts,
            onAddCategory = viewModel::addCustomCategory,
            onSave = { activity, autoAdjustFlexible ->
                viewModel.saveActivity(activity, autoAdjustFlexible)
                showActivityEditor = false
                editingActivity = null
            },
            onDismiss = {
                showActivityEditor = false
                editingActivity = null
            }
        )
    }

    if (showTaskEditor) {
        TaskEditorSheet(
            initialTask = editingTask,
            todayEpochDay = state.todayEpochDay,
            use24Hour = state.preferences.use24HourTime,
            categories = state.categories,
            onSave = { task ->
                viewModel.saveTask(task)
                showTaskEditor = false
                editingTask = null
            },
            onDismiss = {
                showTaskEditor = false
                editingTask = null
            }
        )
    }
}

@Composable
private fun GlassBottomNavBar(
    currentTab: CadenceDestination,
    onSelectTab: (CadenceDestination) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CadenceDestination.entries.forEach { dest ->
                    val selected = currentTab == dest
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(MaterialTheme.shapes.small)
                            .clickable { onSelectTab(dest) }
                            .padding(vertical = 6.dp)
                            .testTag("nav_${dest.name.lowercase()}")
                    ) {
                        Box(
                            modifier = Modifier
                                .height(30.dp)
                                .widthIn(min = 50.dp)
                                .clip(CircleShape)
                                .background(
                                    if (selected) {
                                        Brush.horizontalGradient(
                                            listOf(
                                                ElectricViolet.copy(alpha = 0.25f),
                                                CobaltBlue.copy(alpha = 0.22f)
                                            )
                                        )
                                    } else {
                                        Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                contentDescription = dest.label,
                                tint = if (selected) ElectricViolet else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = dest.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
