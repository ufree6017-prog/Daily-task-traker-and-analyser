package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Hotel
import androidx.compose.material.icons.outlined.PlaylistAdd
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.BlockerTag
import com.example.data.local.NextDayFollowUp
import com.example.data.local.SubtaskEntity
import com.example.data.local.TaskCategory
import com.example.data.local.TaskEntity
import com.example.data.local.TaskStatus
import com.example.ui.theme.LocalCadencePalette
import com.example.ui.viewmodel.TasksUiState
import com.example.util.DateUtils

@Composable
fun TasksScreen(
  uiState: TasksUiState,
  onSelectToday: () -> Unit,
  onShiftDay: (Int) -> Unit,
  onToggleRestDay: () -> Unit,
  onAddTask: (title: String, category: TaskCategory, plannedMinutes: Int, initialSubtasks: List<String>) -> Unit,
  onUpdateTask: (TaskEntity, String, TaskCategory, Int) -> Unit,
  onMarkDone: (TaskEntity, Int) -> Unit,
  onMarkPending: (TaskEntity) -> Unit,
  onMarkMissed: (TaskEntity, BlockerTag, String, String) -> Unit,
  onResolveFollowUp: (TaskEntity, Boolean, Int, Boolean) -> Unit,
  onDeleteTask: (Long) -> Unit,
  onAddSubtask: (taskId: Long, title: String, sortOrder: Int) -> Unit,
  onToggleSubtask: (SubtaskEntity) -> Unit,
  onUpdateSubtaskProgress: (SubtaskEntity, Int) -> Unit,
  onDeleteSubtask: (Long) -> Unit,
  showAddSheet: Boolean,
  onDismissAddSheet: () -> Unit,
  onOpenAddSheet: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var taskToEdit by remember { mutableStateOf<TaskEntity?>(null) }
  var taskToComplete by remember { mutableStateOf<TaskEntity?>(null) }
  var taskToReflectMissed by remember { mutableStateOf<TaskEntity?>(null) }
  var followUpStillMissedTarget by remember { mutableStateOf<TaskEntity?>(null) }

  val today = remember { DateUtils.todayEpochDay() }
  val isToday = uiState.selectedEpochDay == today

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    item {
      Column(
        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        DateNavigatorHeader(
          epochDay = uiState.selectedEpochDay,
          isToday = isToday,
          isRestDay = uiState.isRestDay,
          onPrevDay = { onShiftDay(-1) },
          onNextDay = { onShiftDay(1) },
          onJumpToday = onSelectToday,
          onToggleRestDay = onToggleRestDay,
        )

        DailyEffortPulseCard(uiState = uiState)
      }
    }

    // Consecutive-Day Follow-Up Card for Yesterday's Missed Tasks
    if (uiState.pendingNextDayFollowUps.isNotEmpty()) {
      item {
        NextDayFollowUpSection(
          missedFromYesterday = uiState.pendingNextDayFollowUps,
          onCompletedToday = { task ->
            onResolveFollowUp(task, true, task.plannedMinutes, false)
          },
          onStillMissed = { task -> followUpStillMissedTarget = task },
          modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
        )
      }
    }

    if (uiState.tasksForDay.isEmpty()) {
      item {
        EmptyTasksCard(
          isRestDay = uiState.isRestDay,
          dateLabel = DateUtils.formatDayLabel(uiState.selectedEpochDay, today),
          onAddTaskClick = onOpenAddSheet,
          modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
        )
      }
    } else {
      val pending = uiState.tasksForDay.filter { it.status == TaskStatus.PENDING }
      val done = uiState.tasksForDay.filter { it.status == TaskStatus.DONE }
      val missed = uiState.tasksForDay.filter { it.status == TaskStatus.MISSED }

      if (pending.isNotEmpty()) {
        item {
          SectionHeaderLabel(
            text = "To Complete (${pending.size})",
            modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
          )
        }
        items(pending, key = { it.id }) { task ->
          TaskItemCard(
            task = task,
            subtasks = uiState.subtasksByTaskId[task.id].orEmpty(),
            onDoneClick = { taskToComplete = task },
            onEditClick = { taskToEdit = task },
            onMissedClick = { taskToReflectMissed = task },
            onReopenClick = {},
            onDeleteClick = { onDeleteTask(task.id) },
            onAddSubtask = { subTitle ->
              val nextOrder = uiState.subtasksByTaskId[task.id]?.size ?: 0
              onAddSubtask(task.id, subTitle, nextOrder)
            },
            onToggleSubtask = onToggleSubtask,
            onUpdateSubtaskProgress = onUpdateSubtaskProgress,
            onDeleteSubtask = onDeleteSubtask,
            modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
          )
        }
      }

      if (done.isNotEmpty()) {
        item {
          SectionHeaderLabel(
            text = "Completed (${done.size})",
            modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
          )
        }
        items(done, key = { it.id }) { task ->
          TaskItemCard(
            task = task,
            subtasks = uiState.subtasksByTaskId[task.id].orEmpty(),
            onDoneClick = {},
            onEditClick = { taskToEdit = task },
            onMissedClick = { taskToReflectMissed = task },
            onReopenClick = { onMarkPending(task) },
            onDeleteClick = { onDeleteTask(task.id) },
            onAddSubtask = { subTitle ->
              val nextOrder = uiState.subtasksByTaskId[task.id]?.size ?: 0
              onAddSubtask(task.id, subTitle, nextOrder)
            },
            onToggleSubtask = onToggleSubtask,
            onUpdateSubtaskProgress = onUpdateSubtaskProgress,
            onDeleteSubtask = onDeleteSubtask,
            modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
          )
        }
      }

      if (missed.isNotEmpty()) {
        item {
          SectionHeaderLabel(
            text = "Missed & Reflected (${missed.size})",
            modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
          )
        }
        items(missed, key = { it.id }) { task ->
          TaskItemCard(
            task = task,
            subtasks = uiState.subtasksByTaskId[task.id].orEmpty(),
            onDoneClick = { taskToComplete = task },
            onEditClick = { taskToReflectMissed = task },
            onMissedClick = { taskToReflectMissed = task },
            onReopenClick = { onMarkPending(task) },
            onDeleteClick = { onDeleteTask(task.id) },
            onAddSubtask = { subTitle ->
              val nextOrder = uiState.subtasksByTaskId[task.id]?.size ?: 0
              onAddSubtask(task.id, subTitle, nextOrder)
            },
            onToggleSubtask = onToggleSubtask,
            onUpdateSubtaskProgress = onUpdateSubtaskProgress,
            onDeleteSubtask = onDeleteSubtask,
            modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
          )
        }
      }
    }

    item { Spacer(modifier = Modifier.height(76.dp)) }
  }

  if (showAddSheet) {
    AddTaskSheet(
      onDismiss = onDismissAddSheet,
      onSaveTask = { title, category, mins, initialSubs ->
        onAddTask(title, category, mins, initialSubs)
        onDismissAddSheet()
      },
    )
  }

  taskToEdit?.let { target ->
    AddTaskSheet(
      existingTask = target,
      onDismiss = { taskToEdit = null },
      onSaveTask = { title, category, mins, _ ->
        onUpdateTask(target, title, category, mins)
        taskToEdit = null
      },
    )
  }

  taskToComplete?.let { target ->
    CompleteTaskSheet(
      task = target,
      onDismiss = { taskToComplete = null },
      onConfirmComplete = { mins ->
        onMarkDone(target, mins)
        taskToComplete = null
      },
    )
  }

  taskToReflectMissed?.let { target ->
    MissedTaskReflectionSheet(
      task = target,
      onDismiss = { taskToReflectMissed = null },
      onSubmitReflection = { blocker, reason, plan ->
        onMarkMissed(target, blocker, reason, plan)
        taskToReflectMissed = null
      },
    )
  }

  followUpStillMissedTarget?.let { target ->
    FollowUpStillMissedDialog(
      task = target,
      onDismiss = { followUpStillMissedTarget = null },
      onConfirmStillMissed = { reschedule ->
        onResolveFollowUp(target, false, 0, reschedule)
        followUpStillMissedTarget = null
      },
    )
  }
}

@Composable
private fun DateNavigatorHeader(
  epochDay: Long,
  isToday: Boolean,
  isRestDay: Boolean,
  onPrevDay: () -> Unit,
  onNextDay: () -> Unit,
  onJumpToday: () -> Unit,
  onToggleRestDay: () -> Unit,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        IconButton(onClick = onPrevDay, modifier = Modifier.testTag("prev_day_button")) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            contentDescription = "Previous day",
          )
        }

        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier.weight(1f),
        ) {
          Text(
            text = DateUtils.formatDayLabel(epochDay),
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = DateUtils.formatFullDate(epochDay),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        IconButton(onClick = onNextDay, modifier = Modifier.testTag("next_day_button")) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = "Next day",
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (!isToday) {
          TextButton(onClick = onJumpToday, modifier = Modifier.testTag("jump_today_button")) {
            Text("Jump to Today")
          }
        } else {
          Spacer(modifier = Modifier.width(4.dp))
        }
        FilterChip(
          selected = isRestDay,
          onClick = onToggleRestDay,
          label = { Text(if (isRestDay) "Rest Day On" else "Mark Rest Day") },
          leadingIcon = {
            Icon(
              imageVector = Icons.Outlined.Hotel,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
          },
          modifier = Modifier.testTag("rest_day_chip"),
        )
      }
    }
  }
}

@Composable
private fun DailyEffortPulseCard(uiState: TasksUiState) {
  val palette = LocalCadencePalette.current
  val doneCount = uiState.tasksForDay.count { it.status == TaskStatus.DONE }
  val totalCount = uiState.tasksForDay.size

  Card(
    colors =
      CardDefaults.cardColors(
        containerColor =
          if (uiState.isRestDay) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
          else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
      ),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = if (uiState.isRestDay) "Intentional Rest Day" else "Daily Effort Pulse",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text =
            if (uiState.isRestDay) {
              "Excluded from wasted capacity in weekly & monthly reports."
            } else {
              "${DateUtils.formatMinutes(uiState.productiveMinutesToday)} productive of ${DateUtils.formatMinutes(uiState.dailyTargetMinutes)} target • $doneCount/$totalCount tasks"
            },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Spacer(modifier = Modifier.width(12.dp))

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MetricPill(
          value = if (uiState.isRestDay) "REST" else "${uiState.effortGivenPercent}%",
          label = "Given",
          accentColor = palette.effortColor,
        )
        if (!uiState.isRestDay) {
          MetricPill(
            value = "${uiState.wastedPercent}%",
            label = "Wasted",
            accentColor = palette.wasteColor,
          )
        }
      }
    }
  }
}

@Composable
private fun MetricPill(
  value: String,
  label: String,
  accentColor: androidx.compose.ui.graphics.Color,
) {
  Surface(
    shape = MaterialTheme.shapes.small,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.4f)),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = accentColor,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun NextDayFollowUpSection(
  missedFromYesterday: List<TaskEntity>,
  onCompletedToday: (TaskEntity) -> Unit,
  onStillMissed: (TaskEntity) -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalCadencePalette.current
  Card(
    modifier = modifier,
    colors =
      CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
      ),
    border = BorderStroke(1.dp, palette.learningColor.copy(alpha = 0.6f)),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Outlined.History,
          contentDescription = null,
          tint = palette.learningColor,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
          Text(
            text = "Consecutive-Day Check-In",
            style = MaterialTheme.typography.titleMedium,
          )
          Text(
            text = "Did you complete yesterday's missed task(s) today?",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      missedFromYesterday.forEach { task ->
        Surface(
          shape = MaterialTheme.shapes.small,
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(text = task.title, style = MaterialTheme.typography.titleSmall)
            if (task.improvementPlan.isNotBlank()) {
              Text(
                text = "Your improvement plan: \"${task.improvementPlan}\"",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Button(
                onClick = { onCompletedToday(task) },
                modifier = Modifier.weight(1f).testTag("followup_done_${task.id}"),
              ) {
                Text("Yes, Done Today")
              }
              OutlinedButton(
                onClick = { onStillMissed(task) },
                modifier = Modifier.weight(1f).testTag("followup_missed_${task.id}"),
              ) {
                Text("No, Missed")
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun TaskItemCard(
  task: TaskEntity,
  subtasks: List<SubtaskEntity>,
  onDoneClick: () -> Unit,
  onEditClick: () -> Unit,
  onMissedClick: () -> Unit,
  onReopenClick: () -> Unit,
  onDeleteClick: () -> Unit,
  onAddSubtask: (String) -> Unit,
  onToggleSubtask: (SubtaskEntity) -> Unit,
  onUpdateSubtaskProgress: (SubtaskEntity, Int) -> Unit,
  onDeleteSubtask: (Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalCadencePalette.current
  val isDone = task.status == TaskStatus.DONE
  val isMissed = task.status == TaskStatus.MISSED

  var subtasksExpanded by remember(task.id) { mutableStateOf(true) }
  var showInlineAddSubtask by remember(task.id) { mutableStateOf(false) }
  var newSubtaskTitle by remember(task.id) { mutableStateOf("") }

  val completedSubtasks = subtasks.count { it.isCompleted || it.progressPercent >= 100 }
  val avgSubtaskProgress =
    if (subtasks.isEmpty()) 0
    else subtasks.sumOf { it.progressPercent.coerceIn(0, 100) } / subtasks.size
  val animatedParentProgress by
    animateFloatAsState(
      targetValue = avgSubtaskProgress / 100f,
      animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
      label = "task_subtasks_progress_${task.id}",
    )

  Card(
    modifier = modifier,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border =
      BorderStroke(
        width = 1.dp,
        color =
          when {
            isMissed -> palette.wasteColor.copy(alpha = 0.45f)
            isDone -> palette.effortColor.copy(alpha = 0.35f)
            else -> MaterialTheme.colorScheme.outlineVariant
          },
      ),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = { if (isDone) onReopenClick() else onDoneClick() },
          modifier = Modifier.testTag("task_toggle_${task.id}"),
        ) {
          Icon(
            imageVector =
              when {
                isDone -> Icons.Filled.CheckCircle
                isMissed -> Icons.Outlined.EventBusy
                else -> Icons.Outlined.RadioButtonUnchecked
              },
            contentDescription = if (isDone) "Mark task pending" else "Mark task done",
            tint =
              when {
                isDone -> palette.effortColor
                isMissed -> palette.wasteColor
                else -> MaterialTheme.colorScheme.onSurfaceVariant
              },
            modifier = Modifier.size(24.dp),
          )
        }

        Column(modifier = Modifier.weight(1f).clickable(onClick = onEditClick)) {
          Text(
            text = task.title,
            style = MaterialTheme.typography.titleMedium,
            textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
            color =
              if (isDone) MaterialTheme.colorScheme.onSurfaceVariant
              else MaterialTheme.colorScheme.onSurface,
          )
          val timeInfo =
            if (isDone) "Logged ${DateUtils.formatMinutes(task.loggedMinutes)}"
            else "Est. ${DateUtils.formatMinutes(task.plannedMinutes)}"
          Text(
            text = "${task.category.label} • $timeInfo",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        if (task.status == TaskStatus.PENDING) {
          IconButton(
            onClick = {
              showInlineAddSubtask = !showInlineAddSubtask
              if (showInlineAddSubtask) subtasksExpanded = true
            },
            modifier = Modifier.testTag("task_add_subtask_toggle_${task.id}"),
          ) {
            Icon(
              imageVector = Icons.Outlined.PlaylistAdd,
              contentDescription = "Add subtask",
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(22.dp),
            )
          }
          IconButton(
            onClick = onEditClick,
            modifier = Modifier.testTag("task_edit_${task.id}"),
          ) {
            Icon(
              imageVector = Icons.Outlined.Edit,
              contentDescription = "Edit task",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(20.dp),
            )
          }
          IconButton(
            onClick = onMissedClick,
            modifier = Modifier.testTag("task_mark_missed_${task.id}"),
          ) {
            Icon(
              imageVector = Icons.Outlined.Cancel,
              contentDescription = "Mark task missed and reflect",
              tint = palette.wasteColor,
              modifier = Modifier.size(22.dp),
            )
          }
        } else {
          IconButton(
            onClick = onReopenClick,
            modifier = Modifier.testTag("task_reopen_${task.id}"),
          ) {
            Icon(
              imageVector = Icons.Outlined.Refresh,
              contentDescription = "Reset task to pending",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(20.dp),
            )
          }
        }

        IconButton(
          onClick = onDeleteClick,
          modifier = Modifier.testTag("task_delete_${task.id}"),
        ) {
          Icon(
            imageVector = Icons.Outlined.DeleteOutline,
            contentDescription = "Delete task",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
          )
        }
      }

      // Parent Task Overall Subtask Progress Summary Bar
      if (subtasks.isNotEmpty()) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "Subtasks: $completedSubtasks/${subtasks.size} done • $avgSubtaskProgress%",
              style = MaterialTheme.typography.labelMedium,
              color =
                if (avgSubtaskProgress >= 100) palette.effortColor
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            IconButton(
              onClick = { subtasksExpanded = !subtasksExpanded },
              modifier = Modifier.testTag("task_expand_subtasks_${task.id}"),
            ) {
              Icon(
                imageVector =
                  if (subtasksExpanded) Icons.Outlined.ExpandLess
                  else Icons.Outlined.ExpandMore,
                contentDescription =
                  if (subtasksExpanded) "Collapse subtasks" else "Expand subtasks",
                modifier = Modifier.size(20.dp),
              )
            }
          }
          LinearProgressIndicator(
            progress = { animatedParentProgress },
            modifier =
              Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(6.dp)),
            color =
              if (avgSubtaskProgress >= 100) palette.effortColor
              else MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            strokeCap = StrokeCap.Round,
          )

          if (task.status == TaskStatus.PENDING && avgSubtaskProgress >= 100) {
            TextButton(
              onClick = onDoneClick,
              modifier = Modifier.testTag("complete_from_subtasks_${task.id}"),
            ) {
              Text("All subtasks at 100% — Mark task done")
            }
          }
        }
      }

      // Expandable Individual Subtasks with Per-Subtask Progress Indicators
      AnimatedVisibility(visible = (subtasks.isNotEmpty() && subtasksExpanded) || showInlineAddSubtask) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (subtasks.isNotEmpty()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          }

          subtasks.forEach { subtask ->
            SubtaskProgressRow(
              subtask = subtask,
              onToggleComplete = { onToggleSubtask(subtask) },
              onStepProgress = {
                val next =
                  when {
                    subtask.progressPercent < 25 -> 25
                    subtask.progressPercent < 50 -> 50
                    subtask.progressPercent < 75 -> 75
                    subtask.progressPercent < 100 -> 100
                    else -> 0
                  }
                onUpdateSubtaskProgress(subtask, next)
              },
              onDelete = { onDeleteSubtask(subtask.id) },
            )
          }

          AnimatedVisibility(visible = showInlineAddSubtask) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedTextField(
                value = newSubtaskTitle,
                onValueChange = { newSubtaskTitle = it },
                label = { Text("New subtask") },
                placeholder = { Text("Break down next step...") },
                singleLine = true,
                modifier =
                  Modifier.weight(1f).testTag("inline_subtask_input_${task.id}"),
              )
              FilledTonalIconButton(
                onClick = {
                  val trimmed = newSubtaskTitle.trim()
                  if (trimmed.isNotEmpty()) {
                    onAddSubtask(trimmed)
                    newSubtaskTitle = ""
                  }
                },
                modifier = Modifier.testTag("inline_subtask_save_${task.id}"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Add,
                  contentDescription = "Save subtask",
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          }
        }
      }

      AnimatedVisibility(visible = isMissed && task.reasonNotDone.isNotBlank()) {
        Surface(
          shape = MaterialTheme.shapes.small,
          color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
          modifier = Modifier.clickable(onClick = onMissedClick),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "Blocker: ${task.blockerTag?.label ?: "General"}",
                style = MaterialTheme.typography.labelMedium,
                color = palette.wasteColor,
              )
              if (task.nextDayFollowUp != NextDayFollowUp.NONE) {
                Text(
                  text = task.nextDayFollowUp.label,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Text(
              text = "Why: ${task.reasonNotDone}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            if (task.improvementPlan.isNotBlank()) {
              Text(
                text = "Improve: ${task.improvementPlan}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SubtaskProgressRow(
  subtask: SubtaskEntity,
  onToggleComplete: () -> Unit,
  onStepProgress: () -> Unit,
  onDelete: () -> Unit,
) {
  val palette = LocalCadencePalette.current
  val done = subtask.isCompleted || subtask.progressPercent >= 100
  val animProgress by
    animateFloatAsState(
      targetValue = subtask.progressPercent.coerceIn(0, 100) / 100f,
      animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
      label = "subtask_progress_${subtask.id}",
    )
  val barColor =
    when {
      done -> palette.effortColor
      subtask.progressPercent > 0 -> palette.learningColor
      else -> MaterialTheme.colorScheme.outline
    }

  Surface(
    shape = MaterialTheme.shapes.small,
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(
        onClick = onToggleComplete,
        modifier = Modifier.testTag("subtask_toggle_${subtask.id}"),
      ) {
        Icon(
          imageVector =
            if (done) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
          contentDescription = if (done) "Mark subtask incomplete" else "Mark subtask complete",
          tint = if (done) palette.effortColor else MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(20.dp),
        )
      }

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = subtask.title,
          style = MaterialTheme.typography.bodyMedium,
          textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
          color =
            if (done) MaterialTheme.colorScheme.onSurfaceVariant
            else MaterialTheme.colorScheme.onSurface,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        LinearProgressIndicator(
          progress = { animProgress },
          modifier =
            Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(4.dp)),
          color = barColor,
          trackColor = MaterialTheme.colorScheme.surface,
          strokeCap = StrokeCap.Round,
        )
      }

      Spacer(modifier = Modifier.width(6.dp))

      Surface(
        shape = MaterialTheme.shapes.extraSmall,
        color = barColor.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, barColor.copy(alpha = 0.45f)),
        modifier =
          Modifier.minimumInteractiveComponentSize()
            .clip(MaterialTheme.shapes.extraSmall)
            .clickable(onClick = onStepProgress)
            .testTag("subtask_progress_pill_${subtask.id}"),
      ) {
        Text(
          text = "${subtask.progressPercent}%",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = if (subtask.progressPercent == 0) MaterialTheme.colorScheme.onSurfaceVariant else barColor,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
        )
      }

      IconButton(
        onClick = onDelete,
        modifier = Modifier.testTag("subtask_delete_${subtask.id}"),
      ) {
        Icon(
          imageVector = Icons.Outlined.DeleteOutline,
          contentDescription = "Delete subtask",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}

@Composable
private fun EmptyTasksCard(
  isRestDay: Boolean,
  dateLabel: String,
  onAddTaskClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = if (isRestDay) Icons.Outlined.Hotel else Icons.Outlined.CheckCircle,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(40.dp),
      )
      Text(
        text = if (isRestDay) "$dateLabel is a Rest Day" else "No tasks planned for $dateLabel",
        style = MaterialTheme.typography.titleMedium,
      )
      Text(
        text =
          if (isRestDay) {
            "Recharge without hurting your effort score. You can still add optional tasks anytime."
          } else {
            "Add your core tasks for the day. Any unfinished task will prompt reflection and tomorrow's follow-up check."
          },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Button(
        onClick = onAddTaskClick,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
        modifier = Modifier.testTag("empty_add_task_button"),
      ) {
        Text("Add Task")
      }
    }
  }
}

@Composable
private fun SectionHeaderLabel(text: String, modifier: Modifier = Modifier) {
  Text(
    text = text,
    style = MaterialTheme.typography.labelLarge,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier = modifier.padding(top = 4.dp, start = 4.dp),
  )
}
