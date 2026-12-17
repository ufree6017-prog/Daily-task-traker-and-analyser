package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.ThemeMode
import com.example.data.local.UserPreferences
import com.example.util.DateUtils
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsBottomSheet(
  preferences: UserPreferences,
  onDismiss: () -> Unit,
  onDailyTargetChanged: (Int) -> Unit,
  onThemeModeSelected: (ThemeMode) -> Unit,
  onExportBackupClick: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var sliderHours by
    remember(preferences.dailyTargetMinutes) {
      mutableFloatStateOf(preferences.dailyTargetMinutes / 60f)
    }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Text(text = "Preferences & Backup", style = MaterialTheme.typography.headlineSmall)

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Outlined.Schedule,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = "Daily Target Capacity", style = MaterialTheme.typography.titleMedium)
          }
          Text(
            text = DateUtils.formatMinutes((sliderHours * 60).roundToInt()),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        Text(
          text =
            "Used to calculate % Effort Given vs. % Wasted across daily, weekly, and monthly reports.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Slider(
          value = sliderHours,
          onValueChange = { sliderHours = it },
          onValueChangeFinished = {
            val snappedMinutes = ((sliderHours * 2).roundToInt() * 30).coerceIn(60, 960)
            onDailyTargetChanged(snappedMinutes)
          },
          valueRange = 1f..16f,
          steps = 29,
          modifier = Modifier.fillMaxWidth().testTag("daily_target_slider"),
        )
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = "Appearance", style = MaterialTheme.typography.titleMedium)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          ThemeMode.entries.forEach { mode ->
            FilterChip(
              selected = preferences.themeMode == mode,
              onClick = { onThemeModeSelected(mode) },
              label = { Text(mode.label) },
              modifier = Modifier.weight(1f).testTag("theme_chip_${mode.name.lowercase()}"),
            )
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = "Local Data Backup", style = MaterialTheme.typography.titleMedium)
        Text(
          text =
            "Your data is stored locally on this device. Export a JSON snapshot anytime to keep a personal backup.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(
          onClick = onExportBackupClick,
          modifier = Modifier.fillMaxWidth().testTag("export_backup_button"),
        ) {
          Icon(imageVector = Icons.Outlined.Download, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text("Export Local JSON Backup")
        }
      }

      Button(
        onClick = onDismiss,
        modifier = Modifier.fillMaxWidth().testTag("settings_done_button"),
      ) {
        Text("Done")
      }
      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}
