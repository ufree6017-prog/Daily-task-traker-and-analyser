package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.BlockerTag
import com.example.data.local.TaskCategory
import com.example.data.local.TaskEntity

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddTaskSheet(
  existingTask: TaskEntity? = null,
  onDismiss: () -> Unit,
  onSaveTask:
    (
      title: String,
      category: TaskCategory,
      plannedMinutes: Int,
      initialSubtasks: List<String>,
    ) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var title by remember(existingTask) { mutableStateOf(existingTask?.title ?: "") }
  var selectedCategory by
    remember(existingTask) { mutableStateOf(existingTask?.category ?: TaskCategory.WORK) }
  var minutesText by
    remember(existingTask) { mutableStateOf((existingTask?.plannedMinutes ?: 45).toString()) }
  var subtaskDraftInput by remember { mutableStateOf("") }
  val subtaskDrafts = remember(existingTask) { mutableStateListOf<String>() }
  var showError by remember { mutableStateOf(false) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 24.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text = if (existingTask == null) "New Daily Task" else "Edit Task",
        style = MaterialTheme.typography.headlineSmall,
      )

      OutlinedTextField(
        value = title,
        onValueChange = {
          title = it
          showError = false
        },
        label = { Text("Task title") },
        placeholder = { Text("e.g., Complete API module & unit tests") },
        isError = showError && title.isBlank(),
        supportingText =
          if (showError && title.isBlank()) {
            { Text("Please enter a task title.") }
          } else null,
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("task_title_input"),
      )

      Text(text = "Category", style = MaterialTheme.typography.titleSmall)
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        TaskCategory.entries.forEach { cat ->
          FilterChip(
            selected = selectedCategory == cat,
            onClick = { selectedCategory = cat },
            label = { Text(cat.label) },
            modifier = Modifier.testTag("task_cat_${cat.name.lowercase()}"),
          )
        }
      }

      Text(text = "Planned Duration (minutes)", style = MaterialTheme.typography.titleSmall)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(15, 30, 45, 60, 90, 120).forEach { preset ->
          FilterChip(
            selected = minutesText.toIntOrNull() == preset,
            onClick = { minutesText = preset.toString() },
            label = { Text("${preset}m") },
          )
        }
      }

      OutlinedTextField(
        value = minutesText,
        onValueChange = { input ->
          if (input.all { it.isDigit() } && input.length <= 3) minutesText = input
        },
        label = { Text("Custom minutes") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("task_minutes_input"),
      )

      if (existingTask == null) {
        Text(text = "Break Down into Subtasks (optional)", style = MaterialTheme.typography.titleSmall)
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = subtaskDraftInput,
            onValueChange = { subtaskDraftInput = it },
            label = { Text("Add a subtask step") },
            placeholder = { Text("e.g., Draft schema, Write tests") },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("draft_subtask_input"),
          )
          FilledTonalIconButton(
            onClick = {
              val trimmed = subtaskDraftInput.trim()
              if (trimmed.isNotEmpty()) {
                subtaskDrafts.add(trimmed)
                subtaskDraftInput = ""
              }
            },
            modifier = Modifier.testTag("add_draft_subtask_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Add,
              contentDescription = "Add subtask",
              modifier = Modifier.size(20.dp),
            )
          }
        }

        if (subtaskDrafts.isNotEmpty()) {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            subtaskDrafts.forEachIndexed { index, subTitle ->
              Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = "${index + 1}. $subTitle",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                  )
                  IconButton(onClick = { subtaskDrafts.removeAt(index) }) {
                    Icon(
                      imageVector = Icons.Outlined.Close,
                      contentDescription = "Remove subtask",
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
              }
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
        Button(
          onClick = {
            if (title.isBlank()) {
              showError = true
            } else {
              val mins = (minutesText.toIntOrNull() ?: 45).coerceIn(5, 720)
              val pendingDraft = subtaskDraftInput.trim()
              val allSubtasks =
                if (pendingDraft.isNotEmpty()) subtaskDrafts + pendingDraft
                else subtaskDrafts.toList()
              onSaveTask(title.trim(), selectedCategory, mins, allSubtasks)
            }
          },
          modifier = Modifier.weight(1f).testTag("save_task_button"),
        ) {
          Text(if (existingTask == null) "Add Task" else "Save Changes")
        }
      }
      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CompleteTaskSheet(
  task: TaskEntity,
  onDismiss: () -> Unit,
  onConfirmComplete: (loggedMinutes: Int) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var minutesText by remember { mutableStateOf(task.plannedMinutes.toString()) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(text = "Log Task Completion", style = MaterialTheme.typography.headlineSmall)
      Text(
        text = "Confirm actual minutes spent on \"${task.title}\" for accurate Effort % reporting.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(15, 30, 45, 60, 90, 120).forEach { preset ->
          FilterChip(
            selected = minutesText.toIntOrNull() == preset,
            onClick = { minutesText = preset.toString() },
            label = { Text("${preset}m") },
          )
        }
      }

      OutlinedTextField(
        value = minutesText,
        onValueChange = { input ->
          if (input.all { it.isDigit() } && input.length <= 3) minutesText = input
        },
        label = { Text("Actual minutes spent") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("complete_minutes_input"),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
        Button(
          onClick = {
            val mins = (minutesText.toIntOrNull() ?: task.plannedMinutes).coerceIn(5, 720)
            onConfirmComplete(mins)
          },
          modifier = Modifier.weight(1f).testTag("confirm_complete_task_button"),
        ) {
          Text("Mark Done")
        }
      }
      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MissedTaskReflectionSheet(
  task: TaskEntity,
  onDismiss: () -> Unit,
  onSubmitReflection: (blockerTag: BlockerTag, reason: String, improvementPlan: String) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var selectedBlocker by remember { mutableStateOf(task.blockerTag ?: BlockerTag.DISTRACTION) }
  var reasonText by remember { mutableStateOf(task.reasonNotDone) }
  var improvementText by remember { mutableStateOf(task.improvementPlan) }
  var showValidationError by remember { mutableStateOf(false) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 24.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(text = "Missed Task Reflection", style = MaterialTheme.typography.headlineSmall)
      Text(
        text =
          "Reflect on \"${task.title}\". Tomorrow, Cadence will automatically check if you completed it the next consecutive day.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Text(text = "Primary Blocker", style = MaterialTheme.typography.titleSmall)
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        BlockerTag.entries.forEach { tag ->
          FilterChip(
            selected = selectedBlocker == tag,
            onClick = { selectedBlocker = tag },
            label = { Text(tag.label) },
            modifier = Modifier.testTag("blocker_chip_${tag.name.lowercase()}"),
          )
        }
      }

      OutlinedTextField(
        value = reasonText,
        onValueChange = {
          reasonText = it
          showValidationError = false
        },
        label = { Text("Why didn't you finish this task?") },
        placeholder = { Text("Be specific about what got in the way...") },
        isError = showValidationError && reasonText.isBlank(),
        supportingText =
          if (showValidationError && reasonText.isBlank()) {
            { Text("Please explain why the task wasn't completed.") }
          } else null,
        minLines = 2,
        maxLines = 4,
        modifier = Modifier.fillMaxWidth().testTag("reflection_reason_input"),
      )

      OutlinedTextField(
        value = improvementText,
        onValueChange = {
          improvementText = it
          showValidationError = false
        },
        label = { Text("What can you do to improve it?") },
        placeholder = { Text("Concrete action for tomorrow or next attempt...") },
        isError = showValidationError && improvementText.isBlank(),
        supportingText =
          if (showValidationError && improvementText.isBlank()) {
            { Text("Please write one step you can take to improve.") }
          } else null,
        minLines = 2,
        maxLines = 4,
        modifier = Modifier.fillMaxWidth().testTag("reflection_improvement_input"),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
        Button(
          onClick = {
            if (reasonText.isBlank() || improvementText.isBlank()) {
              showValidationError = true
            } else {
              onSubmitReflection(selectedBlocker, reasonText.trim(), improvementText.trim())
            }
          },
          colors =
            ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
          modifier = Modifier.weight(1f).testTag("submit_reflection_button"),
        ) {
          Text("Save Reflection")
        }
      }
      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}

@Composable
fun FollowUpStillMissedDialog(
  task: TaskEntity,
  onDismiss: () -> Unit,
  onConfirmStillMissed: (rescheduleForToday: Boolean) -> Unit,
) {
  var reschedule by remember { mutableStateOf(true) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Next-Day Check-In") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "\"${task.title}\" wasn't completed yesterday or today.",
          style = MaterialTheme.typography.bodyMedium,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
          Checkbox(
            checked = reschedule,
            onCheckedChange = { reschedule = it },
            modifier = Modifier.testTag("reschedule_checkbox"),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Add a fresh copy to Today's task list",
            style = MaterialTheme.typography.bodyMedium,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirmStillMissed(reschedule) },
        modifier = Modifier.testTag("confirm_still_missed_button"),
      ) {
        Text("Confirm")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}
