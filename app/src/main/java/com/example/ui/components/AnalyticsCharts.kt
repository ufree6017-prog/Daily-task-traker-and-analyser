package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.PeriodBarPoint
import com.example.ui.theme.LocalCadencePalette

@Composable
fun EffortWasteDonutChart(
  effortPercent: Int,
  wastedPercent: Int,
  isRestDay: Boolean,
  hasData: Boolean,
  modifier: Modifier = Modifier,
) {
  val palette = LocalCadencePalette.current
  val trackColor = MaterialTheme.colorScheme.surfaceVariant
  val animatedEffort by
    animateFloatAsState(
      targetValue = if (!hasData && !isRestDay) 0f else effortPercent.coerceIn(0, 100) / 100f,
      animationSpec = spring(stiffness = Spring.StiffnessLow),
      label = "effort_ring",
    )
  val animatedWaste by
    animateFloatAsState(
      targetValue =
        if (!hasData || isRestDay) 0f else wastedPercent.coerceIn(0, 100) / 100f,
      animationSpec = spring(stiffness = Spring.StiffnessLow),
      label = "waste_ring",
    )

  Box(
    modifier =
      modifier
        .size(144.dp)
        .semantics {
          contentDescription =
            if (isRestDay) "Rest day effort ring"
            else "Effort given $effortPercent percent, wasted $wastedPercent percent"
        },
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
      val strokeWidth = 15.dp.toPx()
      val inset = strokeWidth / 2f
      val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
      val topLeft = Offset(inset, inset)

      drawArc(
        color = trackColor,
        startAngle = 0f,
        sweepAngle = 360f,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = strokeWidth),
      )

      val effortSweep = animatedEffort * 360f
      val wasteSweep = animatedWaste * 360f

      if (wasteSweep > 1f) {
        drawArc(
          color = palette.wasteColor.copy(alpha = 0.85f),
          startAngle = -90f + effortSweep,
          sweepAngle = wasteSweep,
          useCenter = false,
          topLeft = topLeft,
          size = arcSize,
          style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
        )
      }

      if (effortSweep > 1f) {
        drawArc(
          color = palette.effortColor,
          startAngle = -90f,
          sweepAngle = effortSweep,
          useCenter = false,
          topLeft = topLeft,
          size = arcSize,
          style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )
      }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Text(
        text = if (isRestDay) "REST" else if (!hasData) "—" else "$effortPercent%",
        style = MaterialTheme.typography.headlineMedium,
        color = if (isRestDay) palette.recoveryColor else MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = if (isRestDay) "Off Day" else "Effort Given",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
fun ExecutionTrendBarChart(
  points: List<PeriodBarPoint>,
  modifier: Modifier = Modifier,
) {
  val palette = LocalCadencePalette.current
  val trackColor = MaterialTheme.colorScheme.surfaceVariant
  val activeLabelColor = MaterialTheme.colorScheme.primary
  val defaultLabelColor = MaterialTheme.colorScheme.onSurfaceVariant

  if (points.isEmpty()) return

  val maxTaskCount = points.maxOf { (it.doneCount + it.missedCount).coerceAtLeast(1) }

  Column(modifier = modifier.fillMaxWidth()) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth().height(156.dp)) {
      val barAreaHeight = maxHeight - 28.dp
      Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom,
      ) {
        points.forEach { point ->
          val totalTasks = point.doneCount + point.missedCount
          val doneFraction =
            if (totalTasks > 0) point.doneCount.toFloat() / maxTaskCount else 0f
          val missedFraction =
            if (totalTasks > 0) point.missedCount.toFloat() / maxTaskCount else 0f
          val effortFraction = (point.effortPercent / 100f).coerceIn(0f, 1f)

          val animDone by
            animateFloatAsState(
              targetValue = doneFraction,
              animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
              label = "bar_done_${point.label}",
            )
          val animMissed by
            animateFloatAsState(
              targetValue = missedFraction,
              animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
              label = "bar_missed_${point.label}",
            )
          val animEffort by
            animateFloatAsState(
              targetValue = effortFraction,
              animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
              label = "bar_eff_${point.label}",
            )

          Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = if (point.effortPercent > 0) "${point.effortPercent}%" else "",
              style = MaterialTheme.typography.labelSmall,
              color = if (point.isTodayOrActive) activeLabelColor else defaultLabelColor,
              maxLines = 1,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Canvas(modifier = Modifier.fillMaxWidth().height(barAreaHeight - 20.dp)) {
              val w = size.width
              val h = size.height
              val barWidth = (w * 0.54f).coerceAtMost(26.dp.toPx())
              val left = (w - barWidth) / 2f

              // Subtle capacity track
              drawRoundRect(
                color = trackColor.copy(alpha = 0.55f),
                topLeft = Offset(left, 0f),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
              )

              if (totalTasks > 0) {
                val doneH = h * animDone
                val missedH = h * animMissed
                if (missedH > 1f) {
                  drawRoundRect(
                    color = palette.wasteColor.copy(alpha = 0.85f),
                    topLeft = Offset(left, (h - doneH - missedH).coerceAtLeast(0f)),
                    size = Size(barWidth, missedH),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                  )
                }
                if (doneH > 1f) {
                  drawRoundRect(
                    color = palette.effortColor,
                    topLeft = Offset(left, h - doneH),
                    size = Size(barWidth, doneH),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                  )
                }
              } else if (animEffort > 0.01f) {
                // Learning-only day bar
                val learnH = h * animEffort
                drawRoundRect(
                  color = palette.learningColor,
                  topLeft = Offset(left, h - learnH),
                  size = Size(barWidth, learnH),
                  cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                )
              }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = point.label,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = if (point.isTodayOrActive) FontWeight.Bold else FontWeight.Medium,
              color = if (point.isTodayOrActive) activeLabelColor else defaultLabelColor,
              maxLines = 1,
            )
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(10.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      ChartLegendItem(color = palette.effortColor, label = "Done Tasks")
      ChartLegendItem(color = palette.wasteColor, label = "Missed")
      ChartLegendItem(color = palette.learningColor, label = "Learning-Only")
    }
  }
}

@Composable
fun ProportionalBarRow(
  label: String,
  valueText: String,
  percentage: Int,
  barColor: androidx.compose.ui.graphics.Color,
  modifier: Modifier = Modifier,
) {
  val animProgress by
    animateFloatAsState(
      targetValue = (percentage.coerceIn(0, 100) / 100f),
      animationSpec = spring(stiffness = Spring.StiffnessLow),
      label = "prop_bar_$label",
    )

  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = valueText,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Spacer(modifier = Modifier.height(5.dp))
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(9.dp)
          .clip(RoundedCornerShape(6.dp))
          .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
      Box(
        modifier =
          Modifier.fillMaxWidth(fraction = animProgress.coerceAtLeast(0.02f))
            .height(9.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(barColor)
      )
    }
  }
}

@Composable
fun ChartLegendItem(color: androidx.compose.ui.graphics.Color, label: String) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(color))
    Spacer(modifier = Modifier.width(6.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}
