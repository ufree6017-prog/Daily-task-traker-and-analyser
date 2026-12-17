package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.AdvicePriority
import com.example.domain.ImprovementRecommendation
import com.example.domain.PeriodReport
import com.example.domain.ReportHorizon
import com.example.ui.components.EffortWasteDonutChart
import com.example.ui.components.ExecutionTrendBarChart
import com.example.ui.components.ProportionalBarRow
import com.example.ui.theme.LocalCadencePalette
import com.example.util.DateUtils

@Composable
fun InsightsScreen(
  report: PeriodReport,
  onHorizonSelected: (ReportHorizon) -> Unit,
  onShiftPeriod: (Int) -> Unit,
  onResetCurrent: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalCadencePalette.current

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
        HorizonAndPeriodHeader(
          horizon = report.horizon,
          periodTitle = report.periodTitle,
          onHorizonSelected = onHorizonSelected,
          onPrevPeriod = { onShiftPeriod(-1) },
          onNextPeriod = { onShiftPeriod(1) },
          onResetCurrent = onResetCurrent,
        )

        EffortVsWasteHeroCard(report = report)
      }
    }

    if (report.barSeries.isNotEmpty()) {
      item {
        Card(
          modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Outlined.AutoGraph,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text =
                  when (report.horizon) {
                    ReportHorizon.DAILY -> "7-Day Rolling Execution & Effort"
                    ReportHorizon.WEEKLY -> "Weekly Day-by-Day Breakdown"
                    ReportHorizon.MONTHLY -> "Monthly Week-by-Week Trend"
                  },
                style = MaterialTheme.typography.titleMedium,
              )
            }
            ExecutionTrendBarChart(points = report.barSeries)
            if (!report.hasAnyData) {
              Text(
                text =
                  "Bars populate automatically as you complete tasks, reflect on missed tasks, or log learning sessions.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }

    item {
      Text(
        text = "Analysis & Improvement Playbook",
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth().padding(top = 4.dp),
      )
    }

    items(report.recommendations) { rec ->
      RecommendationCard(
        recommendation = rec,
        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
      )
    }

    if (report.taskCategoryStats.isNotEmpty() || report.blockerBreakdown.isNotEmpty()) {
      item {
        TasksAndBlockersReportCard(
          report = report,
          modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
        )
      }
    }

    item {
      LearningReportCard(
        report = report,
        barColor = palette.learningColor,
        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
      )
    }

    item { Spacer(modifier = Modifier.height(76.dp)) }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HorizonAndPeriodHeader(
  horizon: ReportHorizon,
  periodTitle: String,
  onHorizonSelected: (ReportHorizon) -> Unit,
  onPrevPeriod: () -> Unit,
  onNextPeriod: () -> Unit,
  onResetCurrent: () -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
      ReportHorizon.entries.forEachIndexed { index, item ->
        SegmentedButton(
          selected = horizon == item,
          onClick = { onHorizonSelected(item) },
          shape =
            SegmentedButtonDefaults.itemShape(
              index = index,
              count = ReportHorizon.entries.size,
            ),
          modifier = Modifier.testTag("insights_horizon_${item.name.lowercase()}"),
        ) {
          Text(item.label)
        }
      }
    }

    Card(
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        IconButton(onClick = onPrevPeriod, modifier = Modifier.testTag("insights_prev_period")) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            contentDescription = "Previous period",
          )
        }
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier.weight(1f),
        ) {
          Text(
            text = periodTitle,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          TextButton(
            onClick = onResetCurrent,
            modifier = Modifier.testTag("insights_current_button"),
          ) {
            Text("Current")
          }
          IconButton(onClick = onNextPeriod, modifier = Modifier.testTag("insights_next_period")) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
              contentDescription = "Next period",
            )
          }
        }
      }
    }
  }
}

@Composable
private fun EffortVsWasteHeroCard(report: PeriodReport) {
  val palette = LocalCadencePalette.current
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        EffortWasteDonutChart(
          effortPercent = report.effortGivenPercent,
          wastedPercent = report.wastedPercent,
          isRestDay = report.isAllRestDays,
          hasData = report.hasAnyData,
        )

        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          ReportStatLine(
            label = "Effort Given",
            value = if (report.isAllRestDays) "Rest" else "${report.effortGivenPercent}%",
            valueColor = palette.effortColor,
          )
          ReportStatLine(
            label = "Wasted / Unlogged",
            value =
              if (report.isAllRestDays) "0%"
              else "${report.wastedPercent}% (${DateUtils.formatMinutes(report.estimatedWastedMinutes)})",
            valueColor = palette.wasteColor,
          )
          ReportStatLine(
            label = "Productive Time",
            value = DateUtils.formatMinutes(report.totalProductiveMinutes),
            valueColor = MaterialTheme.colorScheme.onSurface,
          )
          ReportStatLine(
            label = "Target Capacity",
            value = DateUtils.formatMinutes(report.targetCapacityMinutes),
            valueColor = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      if (!report.isAllRestDays && report.targetCapacityMinutes > 0) {
        CapacityAllocationBar(
          taskMinutes = report.taskLoggedMinutes,
          learningMinutes = report.learningLoggedMinutes,
          wastedMinutes = report.estimatedWastedMinutes,
          targetMinutes = report.targetCapacityMinutes,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        MiniKpiChip(
          label = "Tasks Done",
          value = "${report.doneTasks}/${report.totalTasks} (${report.taskCompletionRate}%)",
          modifier = Modifier.weight(1f),
        )
        MiniKpiChip(
          label = "Next-Day Recovery",
          value =
            if (report.recoveredNextDayCount + report.stillMissedNextDayCount == 0) "—"
            else "${report.nextDayRecoveryRate}% (${report.recoveredNextDayCount})",
          modifier = Modifier.weight(1f),
        )
        MiniKpiChip(
          label = "Learning Time",
          value = DateUtils.formatMinutes(report.learningLoggedMinutes),
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}

@Composable
private fun CapacityAllocationBar(
  taskMinutes: Int,
  learningMinutes: Int,
  wastedMinutes: Int,
  targetMinutes: Int,
) {
  val palette = LocalCadencePalette.current
  val total = (taskMinutes + learningMinutes + wastedMinutes).coerceAtLeast(targetMinutes).coerceAtLeast(1)
  val taskFrac = taskMinutes.toFloat() / total
  val learnFrac = learningMinutes.toFloat() / total
  val wasteFrac = wastedMinutes.toFloat() / total

  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = "Time Split",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text =
          "Tasks ${DateUtils.formatMinutes(taskMinutes)} • Learn ${DateUtils.formatMinutes(learningMinutes)} • Unlogged ${DateUtils.formatMinutes(wastedMinutes)}",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .height(10.dp)
          .clip(RoundedCornerShape(6.dp))
          .background(MaterialTheme.colorScheme.surfaceVariant),
      horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      if (taskFrac > 0.01f) {
        Box(
          modifier =
            Modifier.weight(taskFrac).height(10.dp).background(palette.effortColor)
        )
      }
      if (learnFrac > 0.01f) {
        Box(
          modifier =
            Modifier.weight(learnFrac).height(10.dp).background(palette.learningColor)
        )
      }
      if (wasteFrac > 0.01f) {
        Box(
          modifier =
            Modifier.weight(wasteFrac)
              .height(10.dp)
              .background(palette.wasteColor.copy(alpha = 0.75f))
        )
      }
    }
  }
}

@Composable
private fun ReportStatLine(
  label: String,
  value: String,
  valueColor: androidx.compose.ui.graphics.Color,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.Bold,
      color = valueColor,
    )
  }
}

@Composable
private fun MiniKpiChip(label: String, value: String, modifier: Modifier = Modifier) {
  Surface(
    modifier = modifier,
    shape = MaterialTheme.shapes.small,
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun RecommendationCard(
  recommendation: ImprovementRecommendation,
  modifier: Modifier = Modifier,
) {
  val palette = LocalCadencePalette.current
  val accentColor =
    when (recommendation.priority) {
      AdvicePriority.HIGH -> palette.wasteColor
      AdvicePriority.MEDIUM -> palette.learningColor
      AdvicePriority.POSITIVE -> palette.effortColor
    }
  val icon =
    when (recommendation.priority) {
      AdvicePriority.HIGH -> Icons.Outlined.WarningAmber
      AdvicePriority.MEDIUM -> Icons.Outlined.Lightbulb
      AdvicePriority.POSITIVE -> Icons.Outlined.CheckCircle
    }

  Card(
    modifier = modifier,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.Top,
    ) {
      Icon(imageVector = icon, contentDescription = null, tint = accentColor)
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = recommendation.area.uppercase(),
          style = MaterialTheme.typography.labelSmall,
          color = accentColor,
          fontWeight = FontWeight.Bold,
        )
        Text(text = recommendation.headline, style = MaterialTheme.typography.titleSmall)
        Text(
          text = recommendation.detail,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun TasksAndBlockersReportCard(report: PeriodReport, modifier: Modifier = Modifier) {
  val palette = LocalCadencePalette.current
  Card(
    modifier = modifier,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      if (report.taskCategoryStats.isNotEmpty()) {
        Text(text = "Task Completion by Category", style = MaterialTheme.typography.titleMedium)
        report.taskCategoryStats.forEach { stat ->
          ProportionalBarRow(
            label = stat.category.label,
            valueText = "${stat.done}/${stat.total} (${stat.completionPercent}%)",
            percentage = stat.completionPercent,
            barColor = palette.effortColor,
          )
        }
      }

      if (report.blockerBreakdown.isNotEmpty()) {
        if (report.taskCategoryStats.isNotEmpty()) {
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
        Text(
          text = "Why Tasks Were Missed (Root Causes)",
          style = MaterialTheme.typography.titleMedium,
        )
        report.blockerBreakdown.forEach { item ->
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            ProportionalBarRow(
              label = item.tag.label,
              valueText = "${item.count}x (${item.percentage}%)",
              percentage = item.percentage,
              barColor = palette.wasteColor,
            )
            if (item.sampleImprovement.isNotBlank()) {
              Text(
                text = "Note: \"${item.sampleImprovement}\"",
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LearningReportCard(
  report: PeriodReport,
  barColor: androidx.compose.ui.graphics.Color,
  modifier: Modifier = Modifier,
) {
  val digest = report.learningDigest
  Card(
    modifier = modifier,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = "${report.horizon.label} Learning & Activity Report",
        style = MaterialTheme.typography.titleMedium,
      )

      if (digest.sessionCount == 0) {
        Text(
          text = "No learning entries captured in this ${report.horizon.label.lowercase()} window.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        Text(
          text =
            "${digest.sessionCount} sessions • ${DateUtils.formatMinutes(digest.totalMinutes)} total • Avg focus ${String.format("%.1f", digest.averageFocusRating)}/5",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        digest.activityBreakdown.forEach { act ->
          ProportionalBarRow(
            label = "${act.label} (${act.count}x)",
            valueText = "${DateUtils.formatMinutes(act.minutes)} • ${act.percentage}%",
            percentage = act.percentage,
            barColor = barColor,
          )
        }

        if (digest.topTopics.isNotEmpty()) {
          Text(text = "Top Learned Topics", style = MaterialTheme.typography.titleSmall)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            digest.topTopics.forEach { topic ->
              Surface(
                shape = MaterialTheme.shapes.extraSmall,
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
              ) {
                Text(
                  text = "#${topic.topic} • ${DateUtils.formatMinutes(topic.minutes)}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
              }
            }
          }
        }

        if (digest.recentHighlights.isNotEmpty()) {
          Text(text = "Key Takeaways Captured", style = MaterialTheme.typography.titleSmall)
          digest.recentHighlights.forEach { note ->
            Text(
              text = "• $note",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}
