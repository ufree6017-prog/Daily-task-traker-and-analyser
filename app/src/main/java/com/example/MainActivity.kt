package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.CadenceDatabase
import com.example.data.local.PreferencesManager
import com.example.data.local.ThemeMode
import com.example.data.repository.CadenceRepository
import com.example.ui.components.SettingsBottomSheet
import com.example.ui.screens.InsightsScreen
import com.example.ui.screens.LearningScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.theme.CadenceTheme
import com.example.ui.viewmodel.CadenceViewModel
import com.example.ui.viewmodel.CadenceViewModelFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class CadenceTab(
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
) {
  TASKS(
    label = "Tasks",
    selectedIcon = Icons.Filled.CheckCircle,
    unselectedIcon = Icons.Outlined.CheckCircle,
    testTag = "nav_tab_tasks",
  ),
  LEARNING(
    label = "Learn & Log",
    selectedIcon = Icons.Filled.AutoStories,
    unselectedIcon = Icons.Outlined.AutoStories,
    testTag = "nav_tab_learning",
  ),
  INSIGHTS(
    label = "Insights",
    selectedIcon = Icons.Filled.Analytics,
    unselectedIcon = Icons.Outlined.Analytics,
    testTag = "nav_tab_insights",
  ),
}

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    val database = CadenceDatabase.getInstance(applicationContext)
    val preferencesManager = PreferencesManager(applicationContext)
    val repository =
      CadenceRepository(
        taskDao = database.taskDao(),
        subtaskDao = database.subtaskDao(),
        learningDao = database.activityLearningDao(),
        preferencesManager = preferencesManager,
      )
    val factory = CadenceViewModelFactory(repository)

    setContent {
      val viewModel: CadenceViewModel = viewModel(factory = factory)
      val prefs by viewModel.userPreferences.collectAsStateWithLifecycle()
      val isDark =
        when (prefs.themeMode) {
          ThemeMode.SYSTEM -> isSystemInDarkTheme()
          ThemeMode.LIGHT -> false
          ThemeMode.DARK -> true
        }

      LaunchedEffect(isDark) {
        enableEdgeToEdge(
          statusBarStyle =
            if (isDark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
          navigationBarStyle =
            if (isDark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
        )
      }

      CadenceTheme(darkTheme = isDark) { CadenceAppShell(viewModel = viewModel) }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CadenceAppShell(viewModel: CadenceViewModel) {
  var currentTab by rememberSaveable { mutableStateOf(CadenceTab.TASKS) }
  var showAddTaskSheet by rememberSaveable { mutableStateOf(false) }
  var showAddLearningSheet by rememberSaveable { mutableStateOf(false) }
  var showSettingsSheet by rememberSaveable { mutableStateOf(false) }

  val tasksState by viewModel.tasksUiState.collectAsStateWithLifecycle()
  val learningState by viewModel.learningUiState.collectAsStateWithLifecycle()
  val insightsReport by viewModel.insightsReport.collectAsStateWithLifecycle()
  val prefs by viewModel.userPreferences.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  val context = LocalContext.current

  BackHandler(enabled = currentTab != CadenceTab.TASKS) {
    currentTab = CadenceTab.TASKS
  }

  val exportLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
      if (uri != null) {
        scope.launch {
          val success =
            withContext(Dispatchers.IO) {
              runCatching {
                  val json = viewModel.buildExportJson()
                  context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(json.toByteArray(Charsets.UTF_8))
                  }
                }
                .isSuccess
            }
          snackbarHostState.showSnackbar(
            if (success) "Backup exported successfully."
            else "Could not export backup file."
          )
        }
      }
    }

  Scaffold(
    modifier = Modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    topBar = {
      Column {
        CenterAlignedTopAppBar(
          title = { Text(text = "Cadence", style = MaterialTheme.typography.titleLarge) },
          colors =
            TopAppBarDefaults.centerAlignedTopAppBarColors(
              containerColor = MaterialTheme.colorScheme.surface
            ),
          actions = {
            IconButton(
              onClick = { showSettingsSheet = true },
              modifier = Modifier.testTag("open_settings_button"),
            ) {
              Icon(imageVector = Icons.Outlined.Settings, contentDescription = "Open settings")
            }
          },
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      }
    },
    bottomBar = {
      Column {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
          CadenceTab.entries.forEach { tab ->
            val selected = currentTab == tab
            NavigationBarItem(
              selected = selected,
              onClick = { currentTab = tab },
              icon = {
                Icon(
                  imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                  contentDescription = tab.label,
                )
              },
              label = { Text(tab.label) },
              modifier = Modifier.testTag(tab.testTag),
            )
          }
        }
      }
    },
    floatingActionButton = {
      when (currentTab) {
        CadenceTab.TASKS -> {
          ExtendedFloatingActionButton(
            onClick = { showAddTaskSheet = true },
            icon = { Icon(Icons.Filled.Add, contentDescription = null) },
            text = { Text("Add Task") },
            modifier = Modifier.testTag("fab_add_task"),
          )
        }
        CadenceTab.LEARNING -> {
          ExtendedFloatingActionButton(
            onClick = { showAddLearningSheet = true },
            icon = { Icon(Icons.Filled.Add, contentDescription = null) },
            text = { Text("Log Learning") },
            modifier = Modifier.testTag("fab_add_learning"),
          )
        }
        CadenceTab.INSIGHTS -> Unit
      }
    },
  ) { innerPadding ->
    Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
      when (currentTab) {
        CadenceTab.TASKS -> {
          TasksScreen(
            uiState = tasksState,
            onSelectToday = {
              viewModel.selectTaskDay(com.example.util.DateUtils.todayEpochDay())
            },
            onShiftDay = viewModel::shiftTaskDay,
            onToggleRestDay = viewModel::toggleRestDayForSelectedDate,
            onAddTask = viewModel::addTask,
            onUpdateTask = viewModel::updateTaskDetails,
            onMarkDone = viewModel::markTaskDone,
            onMarkPending = viewModel::markTaskPending,
            onMarkMissed = viewModel::markTaskMissed,
            onResolveFollowUp = viewModel::resolveNextDayFollowUp,
            onDeleteTask = viewModel::deleteTask,
            onAddSubtask = viewModel::addSubtask,
            onToggleSubtask = viewModel::toggleSubtaskCompleted,
            onUpdateSubtaskProgress = viewModel::updateSubtaskProgress,
            onDeleteSubtask = viewModel::deleteSubtask,
            showAddSheet = showAddTaskSheet,
            onDismissAddSheet = { showAddTaskSheet = false },
            onOpenAddSheet = { showAddTaskSheet = true },
          )
        }
        CadenceTab.LEARNING -> {
          LearningScreen(
            uiState = learningState,
            onFilterChanged = viewModel::setLearningFilter,
            onDigestHorizonChanged = viewModel::setLearningDigestHorizon,
            onAddLearningLog = viewModel::addLearningLog,
            onUpdateLearningLog = viewModel::updateLearningLog,
            onDeleteLog = viewModel::deleteLearningLog,
            showAddSheet = showAddLearningSheet,
            onDismissAddSheet = { showAddLearningSheet = false },
            onOpenAddSheet = { showAddLearningSheet = true },
          )
        }
        CadenceTab.INSIGHTS -> {
          InsightsScreen(
            report = insightsReport,
            onHorizonSelected = viewModel::setInsightsHorizon,
            onShiftPeriod = viewModel::shiftInsightsPeriod,
            onResetCurrent = viewModel::resetInsightsToToday,
          )
        }
      }
    }
  }

  if (showSettingsSheet) {
    SettingsBottomSheet(
      preferences = prefs,
      onDismiss = { showSettingsSheet = false },
      onDailyTargetChanged = viewModel::setDailyTargetMinutes,
      onThemeModeSelected = viewModel::setThemeMode,
      onExportBackupClick = { exportLauncher.launch("cadence_backup.json") },
    )
  }
}
