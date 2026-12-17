package com.example.data.repository

import com.example.data.local.ActivityLearningDao
import com.example.data.local.ActivityLearningEntity
import com.example.data.local.ActivityType
import com.example.data.local.BlockerTag
import com.example.data.local.NextDayFollowUp
import com.example.data.local.PreferencesManager
import com.example.data.local.SubtaskDao
import com.example.data.local.SubtaskEntity
import com.example.data.local.TaskCategory
import com.example.data.local.TaskDao
import com.example.data.local.TaskEntity
import com.example.data.local.TaskStatus
import com.example.data.local.ThemeMode
import com.example.data.local.UserPreferences
import com.example.util.DateUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

class CadenceRepository(
  private val taskDao: TaskDao,
  private val subtaskDao: SubtaskDao,
  private val learningDao: ActivityLearningDao,
  private val preferencesManager: PreferencesManager,
) {
  val allTasks: Flow<List<TaskEntity>> = taskDao.observeAllTasks()
  val allSubtasks: Flow<List<SubtaskEntity>> = subtaskDao.observeAllSubtasks()
  val allLearningLogs: Flow<List<ActivityLearningEntity>> = learningDao.observeAllLogs()
  val userPreferences: Flow<UserPreferences> = preferencesManager.preferencesFlow

  suspend fun addTask(
    title: String,
    category: TaskCategory,
    dateEpochDay: Long,
    plannedMinutes: Int,
    initialSubtasks: List<String> = emptyList(),
  ) {
    val taskId =
      taskDao.insertTask(
        TaskEntity(
          title = title.trim(),
          category = category,
          dateEpochDay = dateEpochDay,
          plannedMinutes = plannedMinutes.coerceIn(5, 720),
          loggedMinutes = 0,
          status = TaskStatus.PENDING,
          nextDayFollowUp = NextDayFollowUp.NONE,
        )
      )
    val cleanedSubtasks = initialSubtasks.map { it.trim() }.filter { it.isNotEmpty() }
    if (cleanedSubtasks.isNotEmpty()) {
      subtaskDao.insertSubtasks(
        cleanedSubtasks.mapIndexed { idx, subTitle ->
          SubtaskEntity(
            taskId = taskId,
            title = subTitle,
            isCompleted = false,
            progressPercent = 0,
            sortOrder = idx,
          )
        }
      )
    }
  }

  suspend fun updateTaskDetails(
    task: TaskEntity,
    title: String,
    category: TaskCategory,
    plannedMinutes: Int,
  ) {
    taskDao.updateTask(
      task.copy(
        title = title.trim(),
        category = category,
        plannedMinutes = plannedMinutes.coerceIn(5, 720),
      )
    )
  }

  suspend fun markTaskDone(task: TaskEntity, loggedMinutes: Int) {
    val effectiveMinutes =
      if (loggedMinutes > 0) loggedMinutes else task.plannedMinutes.coerceAtLeast(15)
    taskDao.updateTask(
      task.copy(
        status = TaskStatus.DONE,
        loggedMinutes = effectiveMinutes,
        blockerTag = null,
        reasonNotDone = "",
        improvementPlan = "",
        nextDayFollowUp = NextDayFollowUp.NONE,
      )
    )
  }

  suspend fun markTaskPending(task: TaskEntity) {
    taskDao.updateTask(
      task.copy(
        status = TaskStatus.PENDING,
        loggedMinutes = 0,
        blockerTag = null,
        reasonNotDone = "",
        improvementPlan = "",
        nextDayFollowUp = NextDayFollowUp.NONE,
      )
    )
  }

  suspend fun markTaskMissedWithReflection(
    task: TaskEntity,
    blockerTag: BlockerTag,
    reasonNotDone: String,
    improvementPlan: String,
  ) {
    taskDao.updateTask(
      task.copy(
        status = TaskStatus.MISSED,
        loggedMinutes = 0,
        blockerTag = blockerTag,
        reasonNotDone = reasonNotDone.trim(),
        improvementPlan = improvementPlan.trim(),
        nextDayFollowUp = NextDayFollowUp.PENDING,
      )
    )
  }

  suspend fun resolveNextDayFollowUp(
    missedTask: TaskEntity,
    completedNextDay: Boolean,
    recoveryDateEpochDay: Long,
    loggedMinutesToday: Int = 0,
    rescheduleForToday: Boolean = false,
  ) {
    val nextStatus =
      if (completedNextDay) NextDayFollowUp.COMPLETED_NEXT_DAY
      else NextDayFollowUp.STILL_MISSED
    taskDao.updateTask(missedTask.copy(nextDayFollowUp = nextStatus))

    if (completedNextDay) {
      val minutesToCredit =
        if (loggedMinutesToday > 0) loggedMinutesToday else missedTask.plannedMinutes
      taskDao.insertTask(
        TaskEntity(
          title = "${missedTask.title} (Follow-up)",
          category = missedTask.category,
          dateEpochDay = recoveryDateEpochDay,
          plannedMinutes = missedTask.plannedMinutes,
          loggedMinutes = minutesToCredit,
          status = TaskStatus.DONE,
          nextDayFollowUp = NextDayFollowUp.NONE,
        )
      )
    } else if (rescheduleForToday) {
      taskDao.insertTask(
        TaskEntity(
          title = missedTask.title,
          category = missedTask.category,
          dateEpochDay = recoveryDateEpochDay,
          plannedMinutes = missedTask.plannedMinutes,
          loggedMinutes = 0,
          status = TaskStatus.PENDING,
          nextDayFollowUp = NextDayFollowUp.NONE,
        )
      )
    }
  }

  suspend fun deleteTask(id: Long) = taskDao.deleteTaskById(id)

  suspend fun addSubtask(taskId: Long, title: String, sortOrder: Int = 0) {
    val trimmed = title.trim()
    if (trimmed.isEmpty()) return
    subtaskDao.insertSubtask(
      SubtaskEntity(
        taskId = taskId,
        title = trimmed,
        isCompleted = false,
        progressPercent = 0,
        sortOrder = sortOrder,
      )
    )
  }

  suspend fun toggleSubtaskCompleted(subtask: SubtaskEntity) {
    val nextCompleted = !subtask.isCompleted
    subtaskDao.updateSubtask(
      subtask.copy(
        isCompleted = nextCompleted,
        progressPercent = if (nextCompleted) 100 else 0,
      )
    )
  }

  suspend fun updateSubtaskProgress(subtask: SubtaskEntity, progressPercent: Int) {
    val clamped = progressPercent.coerceIn(0, 100)
    subtaskDao.updateSubtask(
      subtask.copy(
        progressPercent = clamped,
        isCompleted = clamped >= 100,
      )
    )
  }

  suspend fun deleteSubtask(subtaskId: Long) = subtaskDao.deleteSubtaskById(subtaskId)

  suspend fun addLearningLog(
    activityType: ActivityType,
    title: String,
    whatILearned: String,
    tags: String,
    durationMinutes: Int,
    focusRating: Int,
    dateEpochDay: Long,
  ) {
    learningDao.insertLog(
      ActivityLearningEntity(
        activityType = activityType,
        title = title.trim(),
        whatILearned = whatILearned.trim(),
        tags = tags.trim(),
        durationMinutes = durationMinutes.coerceIn(5, 720),
        focusRating = focusRating.coerceIn(1, 5),
        dateEpochDay = dateEpochDay,
      )
    )
  }

  suspend fun updateLearningLog(
    existing: ActivityLearningEntity,
    activityType: ActivityType,
    title: String,
    whatILearned: String,
    tags: String,
    durationMinutes: Int,
    focusRating: Int,
    dateEpochDay: Long,
  ) {
    learningDao.updateLog(
      existing.copy(
        activityType = activityType,
        title = title.trim(),
        whatILearned = whatILearned.trim(),
        tags = tags.trim(),
        durationMinutes = durationMinutes.coerceIn(5, 720),
        focusRating = focusRating.coerceIn(1, 5),
        dateEpochDay = dateEpochDay,
      )
    )
  }

  suspend fun deleteLearningLog(id: Long) = learningDao.deleteLogById(id)

  suspend fun setDailyTargetMinutes(minutes: Int) =
    preferencesManager.setDailyTargetMinutes(minutes)

  suspend fun toggleRestDay(epochDay: Long) = preferencesManager.toggleRestDay(epochDay)

  suspend fun setThemeMode(mode: ThemeMode) = preferencesManager.setThemeMode(mode)

  suspend fun buildExportJson(): String {
    val tasks = taskDao.getAllTasksOnce()
    val subtasksByTask = subtaskDao.getAllSubtasksOnce().groupBy { it.taskId }
    val logs = learningDao.getAllLogsOnce()
    val prefs = preferencesManager.preferencesFlow.first()

    val root = JSONObject()
    root.put("exportedAtMillis", System.currentTimeMillis())
    root.put("dailyTargetMinutes", prefs.dailyTargetMinutes)
    root.put("restDays", JSONArray(prefs.restDayEpochDays.sorted()))

    val tasksArr = JSONArray()
    tasks.forEach { t ->
      val subsArr = JSONArray()
      (subtasksByTask[t.id] ?: emptyList()).forEach { sub ->
        subsArr.put(
          JSONObject().apply {
            put("id", sub.id)
            put("title", sub.title)
            put("isCompleted", sub.isCompleted)
            put("progressPercent", sub.progressPercent)
          }
        )
      }
      tasksArr.put(
        JSONObject().apply {
          put("id", t.id)
          put("date", DateUtils.formatFullDate(t.dateEpochDay))
          put("dateEpochDay", t.dateEpochDay)
          put("title", t.title)
          put("category", t.category.label)
          put("plannedMinutes", t.plannedMinutes)
          put("loggedMinutes", t.loggedMinutes)
          put("status", t.status.label)
          put("blockerTag", t.blockerTag?.label ?: "")
          put("reasonNotDone", t.reasonNotDone)
          put("improvementPlan", t.improvementPlan)
          put("nextDayFollowUp", t.nextDayFollowUp.label)
          put("subtasks", subsArr)
        }
      )
    }
    root.put("tasks", tasksArr)

    val logsArr = JSONArray()
    logs.forEach { l ->
      logsArr.put(
        JSONObject().apply {
          put("id", l.id)
          put("date", DateUtils.formatFullDate(l.dateEpochDay))
          put("dateEpochDay", l.dateEpochDay)
          put("activityType", l.activityType.label)
          put("title", l.title)
          put("whatILearned", l.whatILearned)
          put("tags", l.tags)
          put("durationMinutes", l.durationMinutes)
          put("focusRating", l.focusRating)
        }
      )
    }
    root.put("activityLearningLogs", logsArr)
    return root.toString(2)
  }
}
