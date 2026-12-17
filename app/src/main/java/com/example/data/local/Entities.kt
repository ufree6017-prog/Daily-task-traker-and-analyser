package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class TaskStatus(val label: String) {
  PENDING("Pending"),
  DONE("Done"),
  MISSED("Missed"),
}

enum class NextDayFollowUp(val label: String) {
  NONE("None"),
  PENDING("Awaiting Next-Day Check"),
  COMPLETED_NEXT_DAY("Done Next Day"),
  STILL_MISSED("Still Missed"),
}

enum class TaskCategory(val label: String) {
  WORK("Work"),
  STUDY("Study"),
  HEALTH("Health"),
  PERSONAL("Personal"),
  ERRANDS("Errands"),
}

enum class BlockerTag(val label: String) {
  DISTRACTION("Distraction"),
  LOW_ENERGY("Low Energy"),
  OVERBOOKED("Overbooked"),
  UNCLEAR_SCOPE("Unclear Scope"),
  INTERRUPTIONS("Interruptions"),
  PROCRASTINATION("Procrastination"),
  OTHER("Other"),
}

enum class ActivityType(val label: String) {
  CODING("Coding"),
  READING("Reading"),
  DEEP_STUDY("Deep Study"),
  FITNESS("Fitness"),
  CREATIVE("Creative"),
  PRACTICE("Practice"),
  WORK("Work"),
  OTHER("Other"),
}

@Entity(tableName = "tasks")
data class TaskEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val title: String,
  val category: TaskCategory = TaskCategory.WORK,
  val dateEpochDay: Long,
  val plannedMinutes: Int = 45,
  val loggedMinutes: Int = 0,
  val status: TaskStatus = TaskStatus.PENDING,
  val blockerTag: BlockerTag? = null,
  val reasonNotDone: String = "",
  val improvementPlan: String = "",
  val nextDayFollowUp: NextDayFollowUp = NextDayFollowUp.NONE,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "subtasks",
  foreignKeys =
    [
      ForeignKey(
        entity = TaskEntity::class,
        parentColumns = ["id"],
        childColumns = ["taskId"],
        onDelete = ForeignKey.CASCADE,
      )
    ],
  indices = [Index(value = ["taskId"])],
)
data class SubtaskEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val taskId: Long,
  val title: String,
  val isCompleted: Boolean = false,
  val progressPercent: Int = 0,
  val sortOrder: Int = 0,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "activity_learning_logs")
data class ActivityLearningEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val activityType: ActivityType = ActivityType.DEEP_STUDY,
  val title: String,
  val whatILearned: String,
  val tags: String = "",
  val durationMinutes: Int = 30,
  val focusRating: Int = 4,
  val dateEpochDay: Long,
  val createdAt: Long = System.currentTimeMillis(),
)
