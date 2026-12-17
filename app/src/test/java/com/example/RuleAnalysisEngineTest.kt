package com.example

import com.example.data.local.ActivityLearningEntity
import com.example.data.local.ActivityType
import com.example.data.local.BlockerTag
import com.example.data.local.NextDayFollowUp
import com.example.data.local.TaskCategory
import com.example.data.local.TaskEntity
import com.example.data.local.TaskStatus
import com.example.domain.ReportHorizon
import com.example.domain.RuleAnalysisEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RuleAnalysisEngineTest {

  @Test
  fun dailyEffortAndWaste_combinesTasksAndLearningMinutes() {
    val day = 20000L
    val tasks =
      listOf(
        TaskEntity(
          id = 1,
          title = "Write specs",
          category = TaskCategory.WORK,
          dateEpochDay = day,
          plannedMinutes = 120,
          loggedMinutes = 120,
          status = TaskStatus.DONE,
        ),
        TaskEntity(
          id = 2,
          title = "Refactor parser",
          category = TaskCategory.WORK,
          dateEpochDay = day,
          plannedMinutes = 60,
          loggedMinutes = 0,
          status = TaskStatus.MISSED,
          blockerTag = BlockerTag.DISTRACTION,
          reasonNotDone = "Checked phone too often",
          improvementPlan = "Keep phone in another room",
          nextDayFollowUp = NextDayFollowUp.PENDING,
        ),
      )
    val logs =
      listOf(
        ActivityLearningEntity(
          id = 1,
          activityType = ActivityType.CODING,
          title = "Compose Canvas",
          whatILearned = "Learned sweep angle arcs",
          tags = "Kotlin, Compose",
          durationMinutes = 120,
          focusRating = 5,
          dateEpochDay = day,
        )
      )

    // 240 productive minutes / 480 target = 0.5 timeRatio; 1/2 tasks = 0.5 completionRatio
    // Effort = round((0.65*0.5 + 0.35*0.5) * 100) = 50%
    val report =
      RuleAnalysisEngine.generateReport(
        horizon = ReportHorizon.DAILY,
        anchorEpochDay = day,
        allTasks = tasks,
        allLogs = logs,
        dailyTargetMinutes = 480,
        restDayEpochDays = emptySet(),
        todayEpochDay = day,
      )

    assertEquals(50, report.effortGivenPercent)
    assertEquals(50, report.wastedPercent)
    assertEquals(240, report.totalProductiveMinutes)
    assertEquals(240, report.estimatedWastedMinutes)
    assertEquals(1, report.awaitingNextDayCount)
    assertEquals(BlockerTag.DISTRACTION, report.blockerBreakdown.first().tag)
    assertTrue(report.recommendations.isNotEmpty())
  }

  @Test
  fun restDay_reportsZeroWaste() {
    val day = 20000L
    val report =
      RuleAnalysisEngine.generateReport(
        horizon = ReportHorizon.DAILY,
        anchorEpochDay = day,
        allTasks = emptyList(),
        allLogs = emptyList(),
        dailyTargetMinutes = 480,
        restDayEpochDays = setOf(day),
        todayEpochDay = day,
      )

    assertTrue(report.isAllRestDays)
    assertEquals(0, report.wastedPercent)
    assertEquals(0, report.estimatedWastedMinutes)
  }

  @Test
  fun weeklyLearningDigest_aggregatesTopicsAndRecoveryRate() {
    val monday = 20437L
    val tuesday = monday + 1
    val tasks =
      listOf(
        TaskEntity(
          id = 1,
          title = "Study math",
          category = TaskCategory.STUDY,
          dateEpochDay = monday,
          plannedMinutes = 60,
          status = TaskStatus.MISSED,
          blockerTag = BlockerTag.LOW_ENERGY,
          reasonNotDone = "Felt tired",
          improvementPlan = "Study in morning",
          nextDayFollowUp = NextDayFollowUp.COMPLETED_NEXT_DAY,
        ),
        TaskEntity(
          id = 2,
          title = "Study math (Follow-up)",
          category = TaskCategory.STUDY,
          dateEpochDay = tuesday,
          plannedMinutes = 60,
          loggedMinutes = 60,
          status = TaskStatus.DONE,
        ),
      )
    val logs =
      listOf(
        ActivityLearningEntity(
          id = 1,
          activityType = ActivityType.READING,
          title = "System design",
          whatILearned = "Read about caching strategies",
          tags = "Architecture, Caching",
          durationMinutes = 45,
          focusRating = 4,
          dateEpochDay = monday,
        ),
        ActivityLearningEntity(
          id = 2,
          activityType = ActivityType.CODING,
          title = "Room queries",
          whatILearned = "Flow queries auto-emit updates",
          tags = "Kotlin, Architecture",
          durationMinutes = 75,
          focusRating = 5,
          dateEpochDay = tuesday,
        ),
      )

    val report =
      RuleAnalysisEngine.generateReport(
        horizon = ReportHorizon.WEEKLY,
        anchorEpochDay = tuesday,
        allTasks = tasks,
        allLogs = logs,
        dailyTargetMinutes = 480,
        restDayEpochDays = emptySet(),
        todayEpochDay = tuesday,
      )

    assertEquals(100, report.nextDayRecoveryRate)
    assertEquals(120, report.learningDigest.totalMinutes)
    assertEquals("Architecture", report.learningDigest.topTopics.first().topic)
    assertEquals(2, report.learningDigest.activeDaysCount)
  }
}
