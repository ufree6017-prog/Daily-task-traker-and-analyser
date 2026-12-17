package com.example.data.local

import androidx.room.TypeConverter

class CadenceTypeConverters {
  @TypeConverter fun fromTaskStatus(value: TaskStatus): String = value.name

  @TypeConverter
  fun toTaskStatus(value: String): TaskStatus =
    TaskStatus.entries.firstOrNull { it.name == value } ?: TaskStatus.PENDING

  @TypeConverter fun fromNextDayFollowUp(value: NextDayFollowUp): String = value.name

  @TypeConverter
  fun toNextDayFollowUp(value: String): NextDayFollowUp =
    NextDayFollowUp.entries.firstOrNull { it.name == value } ?: NextDayFollowUp.NONE

  @TypeConverter fun fromTaskCategory(value: TaskCategory): String = value.name

  @TypeConverter
  fun toTaskCategory(value: String): TaskCategory =
    TaskCategory.entries.firstOrNull { it.name == value } ?: TaskCategory.WORK

  @TypeConverter fun fromBlockerTag(value: BlockerTag?): String? = value?.name

  @TypeConverter
  fun toBlockerTag(value: String?): BlockerTag? =
    value?.let { name -> BlockerTag.entries.firstOrNull { it.name == name } }

  @TypeConverter fun fromActivityType(value: ActivityType): String = value.name

  @TypeConverter
  fun toActivityType(value: String): ActivityType =
    ActivityType.entries.firstOrNull { it.name == value } ?: ActivityType.OTHER
}
