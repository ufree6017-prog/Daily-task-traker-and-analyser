package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ActivityLearningEntity
import com.example.data.local.ActivityType
import com.example.domain.LearningDigest
import com.example.domain.ReportHorizon
import com.example.ui.components.ProportionalBarRow
import com.example.ui.theme.LocalCadencePalette
import com.example.ui.viewmodel.LearningUiState
import com.example.util.DateUtils

@Composable
fun LearningScreen(
  uiState: LearningUiState,
  onFilterChanged: (ActivityType?) -> Unit,
  onDigestHorizonChanged: (ReportHorizon) -> Unit,
  onAddLearningLog:
    (
      activityType: ActivityType,
      title: String,
      whatILearned: String,
      tags: String,
      durationMinutes: Int,
      focusRating: Int,
      dateEpochDay: Long,
    ) -> Unit,
  onUpdateLearningLog:
    (
      existing: ActivityLearningEntity,
      activityType: ActivityType,
      title: String,
      whatILearned: String,
      tags: String,
      durationMinutes: Int,
      focusRating: Int,
      dateEpochDay: Long,
    ) -> Unit,
  onDeleteLog: (Long) -> Unit,
  showAddSheet: Boolean,
  onDismissAddSheet: () -> Unit,
  onOpenAddSheet: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var entryToEdit by remember { mutableStateOf<ActivityLearningEntity?>(null) }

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
        LearningHeroBanner(
          todayMinutes = uiState.todayMinutes,
          streakDays = uiState.totalStreakDays,
        )

        LearningDigestCard(
          horizon = uiState.digestHorizon,
          digest = uiState.weeklyOrMonthlyDigest,
          onHorizonChanged = onDigestHorizonChanged,
        )

        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          item {
            FilterChip(
              selected = uiState.selectedFilter == null,
              onClick = { onFilterChanged(null) },
              label = { Text("All Activities") },
              modifier = Modifier.testTag("filter_all_activities"),
            )
          }
          items(ActivityType.entries) { type ->
            FilterChip(
              selected = uiState.selectedFilter == type,
              onClick = {
                onFilterChanged(if (uiState.selectedFilter == type) null else type)
              },
              label = { Text(type.label) },
              modifier = Modifier.testTag("filter_activity_${type.name.lowercase()}"),
            )
          }
        }
      }
    }

    if (uiState.logs.isEmpty()) {
      item {
        EmptyLearningCard(
          hasActiveFilter = uiState.selectedFilter != null,
          onLogClick = onOpenAddSheet,
          onClearFilter = { onFilterChanged(null) },
          modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
        )
      }
    } else {
      items(uiState.logs, key = { it.id }) { entry ->
        LearningEntryCard(
          entry = entry,
          onEditClick = { entryToEdit = entry },
          onDeleteClick = { onDeleteLog(entry.id) },
          modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
        )
      }
    }

    item { Spacer(modifier = Modifier.height(76.dp)) }
  }

  if (showAddSheet) {
    LogActivityLearningSheet(
      onDismiss = onDismissAddSheet,
      onSave = { type, title, learned, tags, mins, rating, day ->
        onAddLearningLog(type, title, learned, tags, mins, rating, day)
        onDismissAddSheet()
      },
    )
  }

  entryToEdit?.let { target ->
    LogActivityLearningSheet(
      existingEntry = target,
      onDismiss = { entryToEdit = null },
      onSave = { type, title, learned, tags, mins, rating, day ->
        onUpdateLearningLog(target, type, title, learned, tags, mins, rating, day)
        entryToEdit = null
      },
    )
  }
}

@Composable
private fun LearningHeroBanner(todayMinutes: Int, streakDays: Int) {
  val palette = LocalCadencePalette.current
  Card(
    shape = MaterialTheme.shapes.large,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Box(modifier = Modifier.fillMaxWidth().height(132.dp)) {
      Image(
        painter = painterResource(id = R.drawable.img_hero_banner),
        contentDescription = "Learning journal workspace banner",
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(
              Brush.horizontalGradient(
                colors =
                  listOf(
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.45f),
                  )
              )
            )
      )
      Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        Column {
          Text(
            text = "Activity & Learning Log",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "Capture daily takeaways across skills & habits",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f),
          ) {
            Text(
              text = "Today: ${DateUtils.formatMinutes(todayMinutes)}",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            )
          }
          Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.9f),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Outlined.LocalFireDepartment,
                contentDescription = null,
                tint = palette.learningColor,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = "${streakDays}d streak",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
              )
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun LearningDigestCard(
  horizon: ReportHorizon,
  digest: LearningDigest,
  onHorizonChanged: (ReportHorizon) -> Unit,
) {
  val palette = LocalCadencePalette.current
  val options = listOf(ReportHorizon.WEEKLY, ReportHorizon.MONTHLY)

  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Captured Learning Digest",
          style = MaterialTheme.typography.titleMedium,
          modifier = Modifier.weight(1f),
        )
        SingleChoiceSegmentedButtonRow {
          options.forEachIndexed { index, item ->
            SegmentedButton(
              selected = horizon == item,
              onClick = { onHorizonChanged(item) },
              shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
              modifier = Modifier.testTag("digest_horizon_${item.name.lowercase()}"),
            ) {
              Text(item.label)
            }
          }
        }
      }

      if (digest.sessionCount == 0) {
        Text(
          text =
            "No learning entries logged in this ${horizon.label.lowercase()} period yet. Tap Log Learning to capture your first insight.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          DigestStatBox(
            label = "Total Time",
            value = DateUtils.formatMinutes(digest.totalMinutes),
            modifier = Modifier.weight(1f),
          )
          DigestStatBox(
            label = "Sessions",
            value = "${digest.sessionCount} (${digest.activeDaysCount}d)",
            modifier = Modifier.weight(1f),
          )
          DigestStatBox(
            label = "Avg Focus",
            value = String.format("%.1f/5", digest.averageFocusRating),
            modifier = Modifier.weight(1f),
          )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          digest.activityBreakdown.take(4).forEach { cat ->
            ProportionalBarRow(
              label = "${cat.label} (${cat.count}x)",
              valueText = "${DateUtils.formatMinutes(cat.minutes)} • ${cat.percentage}%",
              percentage = cat.percentage,
              barColor = palette.learningColor,
            )
          }
        }

        if (digest.topTopics.isNotEmpty()) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            digest.topTopics.take(6).forEach { topic ->
              Surface(
                shape = MaterialTheme.shapes.extraSmall,
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
              ) {
                Text(
                  text = "#${topic.topic} (${DateUtils.formatMinutes(topic.minutes)})",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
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
private fun DigestStatBox(label: String, value: String, modifier: Modifier = Modifier) {
  Surface(
    modifier = modifier,
    shape = MaterialTheme.shapes.small,
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LearningEntryCard(
  entry: ActivityLearningEntity,
  onEditClick: () -> Unit,
  onDeleteClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalCadencePalette.current
  var expanded by remember { mutableStateOf(false) }

  Card(
    modifier = modifier.clip(MaterialTheme.shapes.medium).clickable { expanded = !expanded },
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = MaterialTheme.shapes.extraSmall,
          color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
        ) {
          Text(
            text = entry.activityType.label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text =
            "${DateUtils.formatDayLabel(entry.dateEpochDay)} • ${DateUtils.formatMinutes(entry.durationMinutes)}",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.weight(1f),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Outlined.Star,
            contentDescription = null,
            tint = palette.learningColor,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(2.dp))
          Text(text = "${entry.focusRating}/5", style = MaterialTheme.typography.labelMedium)
        }
        IconButton(
          onClick = onEditClick,
          modifier = Modifier.testTag("edit_learning_${entry.id}"),
        ) {
          Icon(
            imageVector = Icons.Outlined.Edit,
            contentDescription = "Edit learning entry",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
          )
        }
        IconButton(
          onClick = onDeleteClick,
          modifier = Modifier.testTag("delete_learning_${entry.id}"),
        ) {
          Icon(
            imageVector = Icons.Outlined.DeleteOutline,
            contentDescription = "Delete learning entry",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
          )
        }
      }

      Text(text = entry.title, style = MaterialTheme.typography.titleMedium)

      Text(
        text = entry.whatILearned,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = if (expanded) Int.MAX_VALUE else 3,
        overflow = TextOverflow.Ellipsis,
      )

      val tagsList =
        entry.tags.split(",", ";", "#").map { it.trim() }.filter { it.isNotEmpty() }
      AnimatedVisibility(visible = tagsList.isNotEmpty()) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          tagsList.forEach { tag ->
            Surface(
              shape = MaterialTheme.shapes.extraSmall,
              color = MaterialTheme.colorScheme.surfaceVariant,
            ) {
              Text(
                text = "#$tag",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun EmptyLearningCard(
  hasActiveFilter: Boolean,
  onLogClick: () -> Unit,
  onClearFilter: () -> Unit,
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
        imageVector = Icons.Outlined.AutoStories,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.secondary,
        modifier = Modifier.size(40.dp),
      )
      Text(
        text =
          if (hasActiveFilter) "No entries match this activity filter"
          else "Start your daily learning record",
        style = MaterialTheme.typography.titleMedium,
      )
      Text(
        text =
          if (hasActiveFilter) {
            "Switch back to All Activities or log a new session under this category."
          } else {
            "Track coding, reading, study, fitness, or creative practice along with what you learned each day."
          },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(4.dp))
      if (hasActiveFilter) {
        OutlinedButton(onClick = onClearFilter) { Text("Show All Activities") }
      } else {
        Button(
          onClick = onLogClick,
          modifier = Modifier.testTag("empty_add_learning_button"),
        ) {
          Text("Log Activity & Learning")
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LogActivityLearningSheet(
  existingEntry: ActivityLearningEntity? = null,
  onDismiss: () -> Unit,
  onSave:
    (
      activityType: ActivityType,
      title: String,
      whatILearned: String,
      tags: String,
      durationMinutes: Int,
      focusRating: Int,
      dateEpochDay: Long,
    ) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val today = remember { DateUtils.todayEpochDay() }
  var selectedType by
    remember(existingEntry) {
      mutableStateOf(existingEntry?.activityType ?: ActivityType.DEEP_STUDY)
    }
  var title by remember(existingEntry) { mutableStateOf(existingEntry?.title ?: "") }
  var whatLearned by
    remember(existingEntry) { mutableStateOf(existingEntry?.whatILearned ?: "") }
  var tags by remember(existingEntry) { mutableStateOf(existingEntry?.tags ?: "") }
  var minutesText by
    remember(existingEntry) { mutableStateOf((existingEntry?.durationMinutes ?: 45).toString()) }
  var focusRating by
    remember(existingEntry) { mutableIntStateOf(existingEntry?.focusRating ?: 4) }
  var selectedDate by
    remember(existingEntry) { mutableStateOf(existingEntry?.dateEpochDay ?: today) }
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
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text =
          if (existingEntry == null) "Log Activity & Learning" else "Edit Learning Entry",
        style = MaterialTheme.typography.headlineSmall,
      )

      Text(text = "Activity Type", style = MaterialTheme.typography.titleSmall)
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        ActivityType.entries.forEach { type ->
          FilterChip(
            selected = selectedType == type,
            onClick = { selectedType = type },
            label = { Text(type.label) },
            modifier = Modifier.testTag("activity_chip_${type.name.lowercase()}"),
          )
        }
      }

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
          selected = selectedDate == today,
          onClick = { selectedDate = today },
          label = { Text("Today") },
        )
        FilterChip(
          selected = selectedDate == today - 1,
          onClick = { selectedDate = today - 1 },
          label = { Text("Yesterday") },
        )
      }

      OutlinedTextField(
        value = title,
        onValueChange = {
          title = it
          showError = false
        },
        label = { Text("Session title") },
        placeholder = { Text("e.g., Jetpack Compose Canvas & Room Flows") },
        isError = showError && title.isBlank(),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("learning_title_input"),
      )

      OutlinedTextField(
        value = whatLearned,
        onValueChange = {
          whatLearned = it
          showError = false
        },
        label = { Text("What did you learn today?") },
        placeholder = { Text("Summarize key takeaways, insights, or mistakes fixed...") },
        isError = showError && whatLearned.isBlank(),
        supportingText =
          if (showError && (title.isBlank() || whatLearned.isBlank())) {
            { Text("Please provide both a title and what you learned.") }
          } else null,
        minLines = 3,
        maxLines = 5,
        modifier = Modifier.fillMaxWidth().testTag("learning_note_input"),
      )

      OutlinedTextField(
        value = tags,
        onValueChange = { tags = it },
        label = { Text("Topics / Tags (comma-separated)") },
        placeholder = { Text("e.g., Kotlin, Architecture, Algorithms") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("learning_tags_input"),
      )

      Text(text = "Duration (minutes)", style = MaterialTheme.typography.titleSmall)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(20, 30, 45, 60, 90, 120).forEach { preset ->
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
        modifier = Modifier.fillMaxWidth().testTag("learning_minutes_input"),
      )

      Text(text = "Focus & Depth Rating", style = MaterialTheme.typography.titleSmall)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        (1..5).forEach { rating ->
          FilterChip(
            selected = focusRating == rating,
            onClick = { focusRating = rating },
            label = { Text("$rating★") },
            modifier = Modifier.weight(1f).testTag("focus_rating_$rating"),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
        Button(
          onClick = {
            if (title.isBlank() || whatLearned.isBlank()) {
              showError = true
            } else {
              val mins = (minutesText.toIntOrNull() ?: 30).coerceIn(5, 720)
              onSave(
                selectedType,
                title.trim(),
                whatLearned.trim(),
                tags.trim(),
                mins,
                focusRating,
                selectedDate,
              )
            }
          },
          modifier = Modifier.weight(1f).testTag("save_learning_button"),
        ) {
          Text("Save Entry")
        }
      }
      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}
