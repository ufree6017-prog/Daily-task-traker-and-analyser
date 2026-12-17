package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.ActivityLearningEntity
import com.example.data.local.ActivityType
import com.example.data.local.BlockerTag
import com.example.data.local.SubtaskEntity
import com.example.data.local.TaskCategory
import com.example.data.local.TaskEntity
import com.example.data.local.ThemeMode
import com.example.data.local.UserPreferences
import com.example.data.repository.CadenceRepository
import com.example.domain.LearningDigest
import com.example.domain.PeriodReport
import com.example.domain.ReportHorizon
import com.example.domain.RuleAnalysisEngine
import com.example.util.DateUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TasksUiState(
  val selectedEpochDay: Long = DateUtils.todayEpochDay(),
  val isRestDay: Boolean = false,
  val tasksForDay: List<TaskEntity> = emptyList(),
  val subtasksByTaskId: Map<Long, List<SubtaskEntity>> = emptyMap(),
  val pendingNextDayFollowUps: List<TaskEntity> = emptyList(),
  val effortGivenPercent: Int = 0,
  val wastedPercent: Int = 0,
  val productiveMinutesToday: Int = 0,
  val dailyTargetMinutes: Int = 480,
)

data class LearningUiState(
  val logs: List<ActivityLearningEntity> = emptyList(),
  val selectedFilter: ActivityType? = null,
  val digestHorizon: ReportHorizon = ReportHorizon.WEEKLY,
  val weeklyOrMonthlyDigest: LearningDigest =
    LearningDigest(0, 0, 0f, 0, 0, emptyList(), emptyList(), emptyList()),
  val todayMinutes: Int = 0,
  val totalStreakDays: Int = 0,
)

class CadenceViewModel(private val repository: CadenceRepository) : ViewModel() {

  private val todayEpochDay = DateUtils.todayEpochDay()
  private val selectedTaskDay = MutableStateFlow(todayEpochDay)
  private val selectedLearningFilter = MutableStateFlow<ActivityType?>(null)
  private val learningDigestHorizon = MutableStateFlow(ReportHorizon.WEEKLY)
  private val insightsHorizon = MutableStateFlow(ReportHorizon.DAILY)
  private val insightsAnchorDay = MutableStateFlow(todayEpochDay)

  val userPreferences: StateFlow<UserPreferences> =
    repository.userPreferences.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = UserPreferences(),
    )

  val tasksUiState: StateFlow<TasksUiState> =
    combine(
        selectedTaskDay,
        repository.allTasks,
        repository.allSubtasks,
        repository.allLearningLogs,
        repository.userPreferences,
      ) { day, allTasks, allSubtasks, allLogs, prefs ->
        val dayTasks = allTasks.filter { it.dateEpochDay == day }
        val dayLogs = allLogs.filter { it.dateEpochDay == day }
        val dayTaskIds = dayTasks.map { it.id }.toSet()
        val subtasksMap = allSubtasks.filter { it.taskId in dayTaskIds }.groupBy { it.taskId }
        val followUps =
          allTasks.filter {
            it.dateEpochDay == day - 1 &&
              it.status == com.example.data.local.TaskStatus.MISSED &&
              it.nextDayFollowUp == com.example.data.local.NextDayFollowUp.PENDING
          }
        val isRest = day in prefs.restDayEpochDays
        val (effort, wasted) =
          RuleAnalysisEngine.computeDayEffortPulse(
            tasks = dayTasks,
            logs = dayLogs,
            dailyTargetMinutes = prefs.dailyTargetMinutes,
            isRestDay = isRest,
          )
        val productiveMins =
          dayTasks
            .filter { it.status == com.example.data.local.TaskStatus.DONE }
            .sumOf { it.loggedMinutes } + dayLogs.sumOf { it.durationMinutes }

        TasksUiState(
          selectedEpochDay = day,
          isRestDay = isRest,
          tasksForDay = dayTasks,
          subtasksByTaskId = subtasksMap,
          pendingNextDayFollowUps = followUps,
          effortGivenPercent = effort,
          wastedPercent = wasted,
          productiveMinutesToday = productiveMins,
          dailyTargetMinutes = prefs.dailyTargetMinutes,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TasksUiState(),
      )

  val learningUiState: StateFlow<LearningUiState> =
    combine(
        repository.allLearningLogs,
        selectedLearningFilter,
        learningDigestHorizon,
      ) { allLogs, filter, digestHorizon ->
        val filteredLogs =
          if (filter == null) allLogs else allLogs.filter { it.activityType == filter }
        val (start, end) =
          when (digestHorizon) {
            ReportHorizon.WEEKLY -> DateUtils.weekRange(todayEpochDay)
            ReportHorizon.MONTHLY -> DateUtils.monthRange(todayEpochDay)
            ReportHorizon.DAILY -> todayEpochDay to todayEpochDay
          }
        val scopedLogs = allLogs.filter { it.dateEpochDay in start..end }
        val digest =
          RuleAnalysisEngine.computeLearningDigest(
            logsInScope = scopedLogs,
            allLogs = allLogs,
            todayEpochDay = todayEpochDay,
          )
        val todayMins =
          allLogs.filter { it.dateEpochDay == todayEpochDay }.sumOf { it.durationMinutes }
        val streak = RuleAnalysisEngine.computeLearningStreak(allLogs, todayEpochDay)

        LearningUiState(
          logs = filteredLogs,
          selectedFilter = filter,
          digestHorizon = digestHorizon,
          weeklyOrMonthlyDigest = digest,
          todayMinutes = todayMins,
          totalStreakDays = streak,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LearningUiState(),
      )

  val insightsReport: StateFlow<PeriodReport> =
    combine(
        insightsHorizon,
        insightsAnchorDay,
        repository.allTasks,
        repository.allLearningLogs,
        repository.userPreferences,
      ) { horizon, anchor, tasks, logs, prefs ->
        RuleAnalysisEngine.generateReport(
          horizon = horizon,
          anchorEpochDay = anchor,
          allTasks = tasks,
          allLogs = logs,
          dailyTargetMinutes = prefs.dailyTargetMinutes,
          restDayEpochDays = prefs.restDayEpochDays,
          todayEpochDay = todayEpochDay,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue =
          RuleAnalysisEngine.generateReport(
            horizon = ReportHorizon.DAILY,
            anchorEpochDay = todayEpochDay,
            allTasks = emptyList(),
            allLogs = emptyList(),
            dailyTargetMinutes = 480,
            restDayEpochDays = emptySet(),
            todayEpochDay = todayEpochDay,
          ),
      )

  fun selectTaskDay(epochDay: Long) {
    selectedTaskDay.value = epochDay
  }

  fun shiftTaskDay(deltaDays: Int) {
    selectedTaskDay.value = selectedTaskDay.value + deltaDays
  }

  fun toggleRestDayForSelectedDate() {
    val day = selectedTaskDay.value
    viewModelScope.launch { repository.toggleRestDay(day) }
  }

  fun addTask(
    title: String,
    category: TaskCategory,
    plannedMinutes: Int,
    initialSubtasks: List<String> = emptyList(),
  ) {
    val day = selectedTaskDay.value
    viewModelScope.launch {
      repository.addTask(
        title = title,
        category = category,
        dateEpochDay = day,
        plannedMinutes = plannedMinutes,
        initialSubtasks = initialSubtasks,
      )
    }
  }

  fun updateTaskDetails(
    task: TaskEntity,
    title: String,
    category: TaskCategory,
    plannedMinutes: Int,
  ) {
    viewModelScope.launch {
      repository.updateTaskDetails(
        task = task,
        title = title,
        category = category,
        plannedMinutes = plannedMinutes,
      )
    }
  }

  fun markTaskDone(task: TaskEntity, loggedMinutes: Int) {
    viewModelScope.launch { repository.markTaskDone(task, loggedMinutes) }
  }

  fun markTaskPending(task: TaskEntity) {
    viewModelScope.launch { repository.markTaskPending(task) }
  }

  fun markTaskMissed(
    task: TaskEntity,
    blockerTag: BlockerTag,
    reasonNotDone: String,
    improvementPlan: String,
  ) {
    viewModelScope.launch {
      repository.markTaskMissedWithReflection(
        task = task,
        blockerTag = blockerTag,
        reasonNotDone = reasonNotDone,
        improvementPlan = improvementPlan,
      )
    }
  }

  fun resolveNextDayFollowUp(
    missedTask: TaskEntity,
    completedNextDay: Boolean,
    loggedMinutes: Int = 0,
    rescheduleForToday: Boolean = false,
  ) {
    val currentDay = selectedTaskDay.value
    viewModelScope.launch {
      repository.resolveNextDayFollowUp(
        missedTask = missedTask,
        completedNextDay = completedNextDay,
        recoveryDateEpochDay = currentDay,
        loggedMinutesToday = loggedMinutes,
        rescheduleForToday = rescheduleForToday,
      )
    }
  }

  fun deleteTask(id: Long) {
    viewModelScope.launch { repository.deleteTask(id) }
  }

  fun addSubtask(taskId: Long, title: String, sortOrder: Int) {
    viewModelScope.launch { repository.addSubtask(taskId, title, sortOrder) }
  }

  fun toggleSubtaskCompleted(subtask: SubtaskEntity) {
    viewModelScope.launch { repository.toggleSubtaskCompleted(subtask) }
  }

  fun updateSubtaskProgress(subtask: SubtaskEntity, progressPercent: Int) {
    viewModelScope.launch { repository.updateSubtaskProgress(subtask, progressPercent) }
  }

  fun deleteSubtask(subtaskId: Long) {
    viewModelScope.launch { repository.deleteSubtask(subtaskId) }
  }

  fun setLearningFilter(type: ActivityType?) {
    selectedLearningFilter.value = type
  }

  fun setLearningDigestHorizon(horizon: ReportHorizon) {
    learningDigestHorizon.value = horizon
  }

  fun addLearningLog(
    activityType: ActivityType,
    title: String,
    whatILearned: String,
    tags: String,
    durationMinutes: Int,
    focusRating: Int,
    dateEpochDay: Long = todayEpochDay,
  ) {
    viewModelScope.launch {
      repository.addLearningLog(
        activityType = activityType,
        title = title,
        whatILearned = whatILearned,
        tags = tags,
        durationMinutes = durationMinutes,
        focusRating = focusRating,
        dateEpochDay = dateEpochDay,
      )
    }
  }

  fun updateLearningLog(
    existing: ActivityLearningEntity,
    activityType: ActivityType,
    title: String,
    whatILearned: String,
    tags: String,
    durationMinutes: Int,
    focusRating: Int,
    dateEpochDay: Long,
  ) {
    viewModelScope.launch {
      repository.updateLearningLog(
        existing = existing,
        activityType = activityType,
        title = title,
        whatILearned = whatILearned,
        tags = tags,
        durationMinutes = durationMinutes,
        focusRating = focusRating,
        dateEpochDay = dateEpochDay,
      )
    }
  }

  fun deleteLearningLog(id: Long) {
    viewModelScope.launch { repository.deleteLearningLog(id) }
  }

  fun setInsightsHorizon(horizon: ReportHorizon) {
    insightsHorizon.value = horizon
  }

  fun shiftInsightsPeriod(delta: Int) {
    val current = insightsAnchorDay.value
    insightsAnchorDay.value =
      when (insightsHorizon.value) {
        ReportHorizon.DAILY -> current + delta
        ReportHorizon.WEEKLY -> current + (delta * 7)
        ReportHorizon.MONTHLY -> DateUtils.shiftMonth(current, delta)
      }
  }

  fun resetInsightsToToday() {
    insightsAnchorDay.value = todayEpochDay
  }

  fun setDailyTargetMinutes(minutes: Int) {
    viewModelScope.launch { repository.setDailyTargetMinutes(minutes) }
  }

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch { repository.setThemeMode(mode) }
  }

  suspend fun buildExportJson(): String = repository.buildExportJson()
}

class CadenceViewModelFactory(private val repository: CadenceRepository) :
  ViewModelProvider.Factory {
  @Suppress("UNCHECKED_CAST")
  override fun <T : ViewModel> create(modelClass: Class<T>): T {
    if (modelClass.isAssignableFrom(CadenceViewModel::class.java)) {
      return CadenceViewModel(repository) as T
    }
    throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
  }
}
