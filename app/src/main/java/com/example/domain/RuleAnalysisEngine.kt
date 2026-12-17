package com.example.domain

import com.example.data.local.ActivityLearningEntity
import com.example.data.local.BlockerTag
import com.example.data.local.NextDayFollowUp
import com.example.data.local.TaskCategory
import com.example.data.local.TaskEntity
import com.example.data.local.TaskStatus
import com.example.util.DateUtils
import kotlin.math.min
import kotlin.math.roundToInt

enum class ReportHorizon(val label: String) {
  DAILY("Daily"),
  WEEKLY("Weekly"),
  MONTHLY("Monthly"),
}

enum class AdvicePriority {
  HIGH,
  MEDIUM,
  POSITIVE,
}

data class PeriodBarPoint(
  val label: String,
  val doneCount: Int,
  val missedCount: Int,
  val learningMinutes: Int,
  val effortPercent: Int,
  val isTodayOrActive: Boolean = false,
)

data class CategoryBreakdownItem(
  val label: String,
  val minutes: Int,
  val count: Int,
  val percentage: Int,
)

data class BlockerSummaryItem(
  val tag: BlockerTag,
  val count: Int,
  val percentage: Int,
  val sampleImprovement: String,
)

data class TaskCategoryStat(
  val category: TaskCategory,
  val total: Int,
  val done: Int,
  val missed: Int,
  val completionPercent: Int,
)

data class TopicStat(val topic: String, val count: Int, val minutes: Int)

data class ImprovementRecommendation(
  val area: String,
  val headline: String,
  val detail: String,
  val priority: AdvicePriority,
)

data class LearningDigest(
  val totalMinutes: Int,
  val sessionCount: Int,
  val averageFocusRating: Float,
  val activeDaysCount: Int,
  val currentStreakDays: Int,
  val activityBreakdown: List<CategoryBreakdownItem>,
  val topTopics: List<TopicStat>,
  val recentHighlights: List<String>,
)

data class PeriodReport(
  val horizon: ReportHorizon,
  val periodTitle: String,
  val startEpochDay: Long,
  val endEpochDay: Long,
  val hasAnyData: Boolean,
  val isAllRestDays: Boolean,
  val effortGivenPercent: Int,
  val wastedPercent: Int,
  val taskLoggedMinutes: Int,
  val learningLoggedMinutes: Int,
  val totalProductiveMinutes: Int,
  val targetCapacityMinutes: Int,
  val estimatedWastedMinutes: Int,
  val totalTasks: Int,
  val doneTasks: Int,
  val missedTasks: Int,
  val pendingTasks: Int,
  val taskCompletionRate: Int,
  val recoveredNextDayCount: Int,
  val stillMissedNextDayCount: Int,
  val awaitingNextDayCount: Int,
  val nextDayRecoveryRate: Int,
  val barSeries: List<PeriodBarPoint>,
  val taskCategoryStats: List<TaskCategoryStat>,
  val blockerBreakdown: List<BlockerSummaryItem>,
  val learningDigest: LearningDigest,
  val recommendations: List<ImprovementRecommendation>,
)

object RuleAnalysisEngine {

  fun computeDayEffortPulse(
    tasks: List<TaskEntity>,
    logs: List<ActivityLearningEntity>,
    dailyTargetMinutes: Int,
    isRestDay: Boolean,
  ): Pair<Int, Int> {
    if (isRestDay && tasks.isEmpty() && logs.isEmpty()) return 100 to 0
    val taskMinutes = tasks.filter { it.status == TaskStatus.DONE }.sumOf { it.loggedMinutes }
    val learningMinutes = logs.sumOf { it.durationMinutes }
    val totalProductive = taskMinutes + learningMinutes
    val target = dailyTargetMinutes.coerceAtLeast(60)
    val timeRatio = (totalProductive.toDouble() / target).coerceIn(0.0, 1.0)
    val totalTasks = tasks.size
    val doneTasks = tasks.count { it.status == TaskStatus.DONE }
    val completionRatio = if (totalTasks > 0) doneTasks.toDouble() / totalTasks else timeRatio
    val effort =
      if (isRestDay) {
        100
      } else {
        ((0.65 * timeRatio + 0.35 * completionRatio) * 100.0).roundToInt().coerceIn(0, 100)
      }
    val wasted = if (isRestDay) 0 else (100 - effort).coerceIn(0, 100)
    return effort to wasted
  }

  fun computeLearningDigest(
    logsInScope: List<ActivityLearningEntity>,
    allLogs: List<ActivityLearningEntity>,
    todayEpochDay: Long = DateUtils.todayEpochDay(),
  ): LearningDigest {
    val totalMinutes = logsInScope.sumOf { it.durationMinutes }
    val sessionCount = logsInScope.size
    val avgFocus =
      if (logsInScope.isEmpty()) 0f
      else logsInScope.map { it.focusRating }.average().toFloat()
    val activeDays = logsInScope.map { it.dateEpochDay }.distinct().size
    val streak = computeLearningStreak(allLogs, todayEpochDay)

    val byType =
      logsInScope
        .groupBy { it.activityType }
        .map { (type, entries) ->
          val mins = entries.sumOf { it.durationMinutes }
          val pct = if (totalMinutes > 0) ((mins * 100.0) / totalMinutes).roundToInt() else 0
          CategoryBreakdownItem(
            label = type.label,
            minutes = mins,
            count = entries.size,
            percentage = pct,
          )
        }
        .sortedByDescending { it.minutes }

    val topicMap = mutableMapOf<String, Pair<Int, Int>>()
    logsInScope.forEach { log ->
      val parsedTags =
        log.tags
          .split(",", ";", "#")
          .map { it.trim() }
          .filter { it.isNotEmpty() }
          .distinctBy { it.lowercase() }
      parsedTags.forEach { rawTag ->
        val normalized = rawTag.replaceFirstChar { it.uppercase() }
        val existing = topicMap[normalized] ?: (0 to 0)
        topicMap[normalized] = (existing.first + 1) to (existing.second + log.durationMinutes)
      }
    }
    val topTopics =
      topicMap.entries
        .map { TopicStat(it.key, it.value.first, it.value.second) }
        .sortedWith(compareByDescending<TopicStat> { it.minutes }.thenByDescending { it.count })
        .take(8)

    val highlights =
      logsInScope
        .sortedByDescending { it.createdAt }
        .mapNotNull { log ->
          val note = log.whatILearned.trim()
          if (note.isEmpty()) null else "${log.activityType.label}: $note"
        }
        .take(4)

    return LearningDigest(
      totalMinutes = totalMinutes,
      sessionCount = sessionCount,
      averageFocusRating = avgFocus,
      activeDaysCount = activeDays,
      currentStreakDays = streak,
      activityBreakdown = byType,
      topTopics = topTopics,
      recentHighlights = highlights,
    )
  }

  fun computeLearningStreak(
    allLogs: List<ActivityLearningEntity>,
    todayEpochDay: Long = DateUtils.todayEpochDay(),
  ): Int {
    if (allLogs.isEmpty()) return 0
    val daysWithLogs = allLogs.map { it.dateEpochDay }.toSet()
    var cursor = if (daysWithLogs.contains(todayEpochDay)) todayEpochDay else todayEpochDay - 1
    var streak = 0
    while (daysWithLogs.contains(cursor)) {
      streak++
      cursor--
    }
    return streak
  }

  fun generateReport(
    horizon: ReportHorizon,
    anchorEpochDay: Long,
    allTasks: List<TaskEntity>,
    allLogs: List<ActivityLearningEntity>,
    dailyTargetMinutes: Int,
    restDayEpochDays: Set<Long>,
    todayEpochDay: Long = DateUtils.todayEpochDay(),
  ): PeriodReport {
    val (startEpochDay, endEpochDay) =
      when (horizon) {
        ReportHorizon.DAILY -> anchorEpochDay to anchorEpochDay
        ReportHorizon.WEEKLY -> DateUtils.weekRange(anchorEpochDay)
        ReportHorizon.MONTHLY -> DateUtils.monthRange(anchorEpochDay)
      }

    val periodTitle =
      when (horizon) {
        ReportHorizon.DAILY -> DateUtils.formatFullDate(anchorEpochDay)
        ReportHorizon.WEEKLY -> DateUtils.formatWeekRange(startEpochDay, endEpochDay)
        ReportHorizon.MONTHLY -> DateUtils.formatMonthTitle(anchorEpochDay)
      }

    val tasks = allTasks.filter { it.dateEpochDay in startEpochDay..endEpochDay }
    val logs = allLogs.filter { it.dateEpochDay in startEpochDay..endEpochDay }

    val effectiveEnd = min(endEpochDay, todayEpochDay)
    val elapsedDays =
      if (startEpochDay <= effectiveEnd) {
        DateUtils.daysBetweenInclusive(startEpochDay, effectiveEnd)
      } else {
        emptyList()
      }
    val activeElapsedDays = elapsedDays.filterNot { it in restDayEpochDays }
    val isAllRestDays =
      elapsedDays.isNotEmpty() && activeElapsedDays.isEmpty()

    val taskLoggedMinutes =
      tasks.filter { it.status == TaskStatus.DONE }.sumOf { it.loggedMinutes }
    val learningLoggedMinutes = logs.sumOf { it.durationMinutes }
    val totalProductiveMinutes = taskLoggedMinutes + learningLoggedMinutes

    val targetCapacityMinutes =
      if (activeElapsedDays.isEmpty()) {
        0
      } else {
        activeElapsedDays.size * dailyTargetMinutes.coerceAtLeast(60)
      }

    val totalTasks = tasks.size
    val doneTasks = tasks.count { it.status == TaskStatus.DONE }
    val missedTasks = tasks.count { it.status == TaskStatus.MISSED }
    val pendingTasks = tasks.count { it.status == TaskStatus.PENDING }
    val completionRate =
      if (totalTasks > 0) ((doneTasks * 100.0) / totalTasks).roundToInt() else 0

    val hasAnyData = tasks.isNotEmpty() || logs.isNotEmpty()

    val (effortGivenPercent, wastedPercent) =
      when {
        isAllRestDays -> 100 to 0
        targetCapacityMinutes == 0 && !hasAnyData -> 0 to 0
        else -> {
          val cap = targetCapacityMinutes.coerceAtLeast(dailyTargetMinutes.coerceAtLeast(60))
          val timeRatio = (totalProductiveMinutes.toDouble() / cap).coerceIn(0.0, 1.0)
          val compRatio = if (totalTasks > 0) doneTasks.toDouble() / totalTasks else timeRatio
          val effort = ((0.65 * timeRatio + 0.35 * compRatio) * 100.0).roundToInt().coerceIn(0, 100)
          effort to (100 - effort).coerceIn(0, 100)
        }
      }

    val estimatedWastedMinutes =
      if (isAllRestDays || targetCapacityMinutes == 0) 0
      else (targetCapacityMinutes - totalProductiveMinutes).coerceAtLeast(0)

    val missedOnly = tasks.filter { it.status == TaskStatus.MISSED }
    val recoveredNextDay =
      missedOnly.count { it.nextDayFollowUp == NextDayFollowUp.COMPLETED_NEXT_DAY }
    val stillMissedNextDay =
      missedOnly.count { it.nextDayFollowUp == NextDayFollowUp.STILL_MISSED }
    val awaitingNextDay =
      missedOnly.count { it.nextDayFollowUp == NextDayFollowUp.PENDING }
    val resolvedFollowUps = recoveredNextDay + stillMissedNextDay
    val nextDayRecoveryRate =
      if (resolvedFollowUps > 0) ((recoveredNextDay * 100.0) / resolvedFollowUps).roundToInt()
      else 0

    val barSeries =
      buildBarSeries(
        horizon = horizon,
        startEpochDay = startEpochDay,
        endEpochDay = endEpochDay,
        tasks = tasks,
        logs = logs,
        allTasks = allTasks,
        allLogs = allLogs,
        dailyTargetMinutes = dailyTargetMinutes,
        restDayEpochDays = restDayEpochDays,
        todayEpochDay = todayEpochDay,
      )

    val taskCategoryStats =
      tasks
        .groupBy { it.category }
        .map { (category, catTasks) ->
          val d = catTasks.count { it.status == TaskStatus.DONE }
          val m = catTasks.count { it.status == TaskStatus.MISSED }
          val pct = if (catTasks.isNotEmpty()) ((d * 100.0) / catTasks.size).roundToInt() else 0
          TaskCategoryStat(
            category = category,
            total = catTasks.size,
            done = d,
            missed = m,
            completionPercent = pct,
          )
        }
        .sortedBy { it.completionPercent }

    val blockerBreakdown = buildBlockerBreakdown(missedOnly)
    val learningDigest = computeLearningDigest(logs, allLogs, todayEpochDay)

    val recommendations =
      buildRecommendations(
        horizon = horizon,
        hasAnyData = hasAnyData,
        isAllRestDays = isAllRestDays,
        effortGivenPercent = effortGivenPercent,
        wastedPercent = wastedPercent,
        estimatedWastedMinutes = estimatedWastedMinutes,
        totalTasks = totalTasks,
        doneTasks = doneTasks,
        missedTasks = missedTasks,
        nextDayRecoveryRate = nextDayRecoveryRate,
        resolvedFollowUps = resolvedFollowUps,
        awaitingNextDay = awaitingNextDay,
        taskCategoryStats = taskCategoryStats,
        blockerBreakdown = blockerBreakdown,
        learningDigest = learningDigest,
        activeDaysCount = activeElapsedDays.size,
      )

    return PeriodReport(
      horizon = horizon,
      periodTitle = periodTitle,
      startEpochDay = startEpochDay,
      endEpochDay = endEpochDay,
      hasAnyData = hasAnyData,
      isAllRestDays = isAllRestDays,
      effortGivenPercent = effortGivenPercent,
      wastedPercent = wastedPercent,
      taskLoggedMinutes = taskLoggedMinutes,
      learningLoggedMinutes = learningLoggedMinutes,
      totalProductiveMinutes = totalProductiveMinutes,
      targetCapacityMinutes = targetCapacityMinutes,
      estimatedWastedMinutes = estimatedWastedMinutes,
      totalTasks = totalTasks,
      doneTasks = doneTasks,
      missedTasks = missedTasks,
      pendingTasks = pendingTasks,
      taskCompletionRate = completionRate,
      recoveredNextDayCount = recoveredNextDay,
      stillMissedNextDayCount = stillMissedNextDay,
      awaitingNextDayCount = awaitingNextDay,
      nextDayRecoveryRate = nextDayRecoveryRate,
      barSeries = barSeries,
      taskCategoryStats = taskCategoryStats,
      blockerBreakdown = blockerBreakdown,
      learningDigest = learningDigest,
      recommendations = recommendations,
    )
  }

  private fun buildBarSeries(
    horizon: ReportHorizon,
    startEpochDay: Long,
    endEpochDay: Long,
    tasks: List<TaskEntity>,
    logs: List<ActivityLearningEntity>,
    allTasks: List<TaskEntity>,
    allLogs: List<ActivityLearningEntity>,
    dailyTargetMinutes: Int,
    restDayEpochDays: Set<Long>,
    todayEpochDay: Long,
  ): List<PeriodBarPoint> {
    return when (horizon) {
      ReportHorizon.DAILY -> {
        // Show 7-day rolling context ending at anchor day for rich trend visibility
        val rollingStart = startEpochDay - 6
        (rollingStart..startEpochDay).map { day ->
          val dayTasks = allTasks.filter { it.dateEpochDay == day }
          val dayLogs = allLogs.filter { it.dateEpochDay == day }
          val (eff, _) =
            computeDayEffortPulse(dayTasks, dayLogs, dailyTargetMinutes, day in restDayEpochDays)
          PeriodBarPoint(
            label = DateUtils.formatShortDayName(day),
            doneCount = dayTasks.count { it.status == TaskStatus.DONE },
            missedCount = dayTasks.count { it.status == TaskStatus.MISSED },
            learningMinutes = dayLogs.sumOf { it.durationMinutes },
            effortPercent = if (dayTasks.isEmpty() && dayLogs.isEmpty()) 0 else eff,
            isTodayOrActive = day == startEpochDay,
          )
        }
      }
      ReportHorizon.WEEKLY -> {
        (startEpochDay..endEpochDay).map { day ->
          val dayTasks = tasks.filter { it.dateEpochDay == day }
          val dayLogs = logs.filter { it.dateEpochDay == day }
          val (eff, _) =
            computeDayEffortPulse(dayTasks, dayLogs, dailyTargetMinutes, day in restDayEpochDays)
          PeriodBarPoint(
            label = DateUtils.formatShortDayName(day),
            doneCount = dayTasks.count { it.status == TaskStatus.DONE },
            missedCount = dayTasks.count { it.status == TaskStatus.MISSED },
            learningMinutes = dayLogs.sumOf { it.durationMinutes },
            effortPercent = if (dayTasks.isEmpty() && dayLogs.isEmpty()) 0 else eff,
            isTodayOrActive = day == todayEpochDay,
          )
        }
      }
      ReportHorizon.MONTHLY -> {
        val days = DateUtils.daysBetweenInclusive(startEpochDay, endEpochDay)
        days.chunked(7).mapIndexed { idx, chunk ->
          val chunkStart = chunk.first()
          val chunkEnd = chunk.last()
          val wTasks = tasks.filter { it.dateEpochDay in chunkStart..chunkEnd }
          val wLogs = logs.filter { it.dateEpochDay in chunkStart..chunkEnd }
          val elapsedInChunk = chunk.filter { it <= todayEpochDay && it !in restDayEpochDays }
          val cap = (elapsedInChunk.size.coerceAtLeast(1)) * dailyTargetMinutes.coerceAtLeast(60)
          val mins =
            wTasks.filter { it.status == TaskStatus.DONE }.sumOf { it.loggedMinutes } +
              wLogs.sumOf { it.durationMinutes }
          val timeRatio = (mins.toDouble() / cap).coerceIn(0.0, 1.0)
          val compRatio =
            if (wTasks.isNotEmpty())
              wTasks.count { it.status == TaskStatus.DONE }.toDouble() / wTasks.size
            else timeRatio
          val eff =
            if (wTasks.isEmpty() && wLogs.isEmpty()) 0
            else ((0.65 * timeRatio + 0.35 * compRatio) * 100.0).roundToInt().coerceIn(0, 100)
          PeriodBarPoint(
            label = "W${idx + 1}",
            doneCount = wTasks.count { it.status == TaskStatus.DONE },
            missedCount = wTasks.count { it.status == TaskStatus.MISSED },
            learningMinutes = wLogs.sumOf { it.durationMinutes },
            effortPercent = eff,
            isTodayOrActive = todayEpochDay in chunkStart..chunkEnd,
          )
        }
      }
    }
  }

  private fun buildBlockerBreakdown(missedTasks: List<TaskEntity>): List<BlockerSummaryItem> {
    if (missedTasks.isEmpty()) return emptyList()
    val total = missedTasks.size
    val grouped =
      missedTasks.groupBy { task ->
        val explicit = task.blockerTag
        if (explicit != null && explicit != BlockerTag.OTHER) explicit
        else inferBlockerFromText(task.reasonNotDone)
      }
    return grouped
      .map { (tag, items) ->
        val samplePlan =
          items.firstOrNull { it.improvementPlan.isNotBlank() }?.improvementPlan ?: ""
        BlockerSummaryItem(
          tag = tag,
          count = items.size,
          percentage = ((items.size * 100.0) / total).roundToInt(),
          sampleImprovement = samplePlan,
        )
      }
      .sortedByDescending { it.count }
  }

  private fun inferBlockerFromText(reason: String): BlockerTag {
    val text = reason.lowercase()
    return when {
      text.contains("tired") || text.contains("sleep") || text.contains("fatigue") || text.contains("energy") ->
        BlockerTag.LOW_ENERGY
      text.contains("phone") || text.contains("scroll") || text.contains("social") || text.contains("distract") || text.contains("youtube") ->
        BlockerTag.DISTRACTION
      text.contains("too many") || text.contains("busy") || text.contains("no time") || text.contains("overbook") ->
        BlockerTag.OVERBOOKED
      text.contains("interrupt") || text.contains("meeting") || text.contains("call") ->
        BlockerTag.INTERRUPTIONS
      text.contains("confus") || text.contains("unclear") || text.contains("didn't know") ->
        BlockerTag.UNCLEAR_SCOPE
      text.contains("lazy") || text.contains("procrast") || text.contains("delay") || text.contains("later") ->
        BlockerTag.PROCRASTINATION
      else -> BlockerTag.OTHER
    }
  }

  private fun buildRecommendations(
    horizon: ReportHorizon,
    hasAnyData: Boolean,
    isAllRestDays: Boolean,
    effortGivenPercent: Int,
    wastedPercent: Int,
    estimatedWastedMinutes: Int,
    totalTasks: Int,
    doneTasks: Int,
    missedTasks: Int,
    nextDayRecoveryRate: Int,
    resolvedFollowUps: Int,
    awaitingNextDay: Int,
    taskCategoryStats: List<TaskCategoryStat>,
    blockerBreakdown: List<BlockerSummaryItem>,
    learningDigest: LearningDigest,
    activeDaysCount: Int,
  ): List<ImprovementRecommendation> {
    if (isAllRestDays) {
      return listOf(
        ImprovementRecommendation(
          area = "Scheduled Rest",
          headline = "Intentional recovery day active",
          detail = "Rest days are excluded from wasted capacity so your weekly and monthly averages reflect real working days.",
          priority = AdvicePriority.POSITIVE,
        )
      )
    }

    if (!hasAnyData) {
      return listOf(
        ImprovementRecommendation(
          area = "Getting Started",
          headline = "Log your first task or learning session",
          detail = "Add today's tasks in the Tasks tab and record what you learned in Learn & Log to unlock ${horizon.label.lowercase()} effort vs. waste diagnostics.",
          priority = AdvicePriority.MEDIUM,
        )
      )
    }

    val recs = mutableListOf<ImprovementRecommendation>()

    // 1. Effort vs Waste Rule
    when {
      effortGivenPercent >= 80 -> {
        recs.add(
          ImprovementRecommendation(
            area = "Effort & Capacity",
            headline = "Strong ${effortGivenPercent}% effort given (${wastedPercent}% wasted)",
            detail = "You utilized most of your target capacity with minimal leakage. Protect your top focus blocks and keep tasks right-sized.",
            priority = AdvicePriority.POSITIVE,
          )
        )
      }
      effortGivenPercent >= 50 -> {
        recs.add(
          ImprovementRecommendation(
            area = "Waste Reduction",
            headline = "${wastedPercent}% capacity left uncaptured (${DateUtils.formatMinutes(estimatedWastedMinutes)})",
            detail = "Start your first 45-minute priority task within 30 minutes of starting your day, and log every completed task's actual minutes so effort is tracked accurately.",
            priority = AdvicePriority.MEDIUM,
          )
        )
      }
      else -> {
        recs.add(
          ImprovementRecommendation(
            area = "High Waste Alert",
            headline = "${wastedPercent}% wasted (${DateUtils.formatMinutes(estimatedWastedMinutes)} unlogged)",
            detail = "Reduce daily task count to 3 non-negotiable items and run a strict 25-minute timer block before checking messages or feeds.",
            priority = AdvicePriority.HIGH,
          )
        )
      }
    }

    // 2. Dominant Blocker Rule
    val topBlocker = blockerBreakdown.firstOrNull()
    if (topBlocker != null) {
      val advice =
        when (topBlocker.tag) {
          BlockerTag.DISTRACTION ->
            "Your #1 blocker is Distraction (${topBlocker.percentage}% of missed tasks). Put your phone in another room or use app timers during focus blocks."
          BlockerTag.LOW_ENERGY ->
            "Low Energy caused ${topBlocker.percentage}% of missed tasks. Move demanding work earlier in the day and avoid scheduling heavy tasks late at night."
          BlockerTag.OVERBOOKED ->
            "Overbooking caused ${topBlocker.percentage}% of misses. Cap your daily planned minutes at 75% of target capacity to leave buffer room."
          BlockerTag.UNCLEAR_SCOPE ->
            "Unclear Scope blocked ${topBlocker.percentage}% of misses. Break vague tasks into concrete 20–30 minute sub-steps before the day starts."
          BlockerTag.INTERRUPTIONS ->
            "Interruptions drove ${topBlocker.percentage}% of misses. Batch messages into two fixed check-in windows instead of reacting all day."
          BlockerTag.PROCRASTINATION ->
            "Procrastination caused ${topBlocker.percentage}% of misses. Use a 5-minute starter rule: commit to just opening the work for 5 minutes."
          BlockerTag.OTHER ->
            "Review your written missed-task reasons (${topBlocker.count} recorded) and turn your own improvement note into tomorrow's first calendar block."
        }
      val extraNote =
        if (topBlocker.sampleImprovement.isNotBlank()) {
          " Your own note: \"${topBlocker.sampleImprovement}\""
        } else ""
      recs.add(
        ImprovementRecommendation(
          area = "Root-Cause Blocker",
          headline = "${topBlocker.tag.label} is your biggest leak",
          detail = advice + extraNote,
          priority = AdvicePriority.HIGH,
        )
      )
    }

    // 3. Weakest Task Category Rule
    val weakestCategory =
      taskCategoryStats.firstOrNull { it.missed > 0 && it.completionPercent < 70 }
    if (weakestCategory != null) {
      recs.add(
        ImprovementRecommendation(
          area = "Weakest Task Area",
          headline = "${weakestCategory.category.label} tasks are at ${weakestCategory.completionPercent}% completion",
          detail = "${weakestCategory.missed} of ${weakestCategory.total} ${weakestCategory.category.label.lowercase()} tasks slipped. Schedule these with smaller time estimates or pair them with a fixed daily cue.",
          priority = AdvicePriority.MEDIUM,
        )
      )
    }

    // 4. Next-Day Follow-Up Rule
    if (resolvedFollowUps > 0 && nextDayRecoveryRate < 60) {
      recs.add(
        ImprovementRecommendation(
          area = "Next-Day Recovery",
          headline = "Only ${nextDayRecoveryRate}% of missed tasks done the next day",
          detail = "When a task misses, tackle the Next-Day Check-In item as your very first task the following morning before adding new work.",
          priority = AdvicePriority.HIGH,
        )
      )
    } else if (awaitingNextDay > 0) {
      recs.add(
        ImprovementRecommendation(
          area = "Pending Follow-Ups",
          headline = "$awaitingNextDay missed task(s) awaiting next-day check",
          detail = "Open the Tasks tab to confirm whether you completed yesterday's missed items today so your recovery score stays accurate.",
          priority = AdvicePriority.MEDIUM,
        )
      )
    }

    // 5. Learning & Activity Rule
    if (learningDigest.sessionCount == 0 && totalTasks > 0) {
      recs.add(
        ImprovementRecommendation(
          area = "Learning Neglect",
          headline = "No learning entries recorded in this ${horizon.label.lowercase()} window",
          detail = "Reserve at least 20–30 minutes daily to learn a skill or reflect on a takeaway in Learn & Log.",
          priority = AdvicePriority.MEDIUM,
        )
      )
    } else if (horizon != ReportHorizon.DAILY && activeDaysCount > 0) {
      val avgLearnPerDay = learningDigest.totalMinutes / activeDaysCount
      if (avgLearnPerDay < 25) {
        recs.add(
          ImprovementRecommendation(
            area = "Learning Volume",
            headline = "Averaging ${avgLearnPerDay}m/day of captured learning",
            detail = "Adding one focused 30-minute study or practice session per day will compound your ${horizon.label.lowercase()} skill growth.",
            priority = AdvicePriority.MEDIUM,
          )
        )
      } else if (learningDigest.activityBreakdown.size == 1 && learningDigest.sessionCount >= 3) {
        val dominant = learningDigest.activityBreakdown.first().label
        recs.add(
          ImprovementRecommendation(
            area = "Activity Balance",
            headline = "100% of learning concentrated in $dominant",
            detail = "Great depth in $dominant (${DateUtils.formatMinutes(learningDigest.totalMinutes)}), consider adding a complementary habit like Fitness or Reading for balance.",
            priority = AdvicePriority.POSITIVE,
          )
        )
      }
    }

    if (doneTasks > 0 && missedTasks == 0 && recs.none { it.priority == AdvicePriority.POSITIVE }) {
      recs.add(
        ImprovementRecommendation(
          area = "Execution Discipline",
          headline = "Zero missed tasks in this period",
          detail = "You completed every scheduled commitment ($doneTasks/$totalTasks). Keep logging actual durations to sharpen future estimates.",
          priority = AdvicePriority.POSITIVE,
        )
      )
    }

    return recs.take(4)
  }
}
