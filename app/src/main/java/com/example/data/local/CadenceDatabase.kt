package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities = [TaskEntity::class, SubtaskEntity::class, ActivityLearningEntity::class],
  version = 2,
  exportSchema = false,
)
@TypeConverters(CadenceTypeConverters::class)
abstract class CadenceDatabase : RoomDatabase() {
  abstract fun taskDao(): TaskDao

  abstract fun subtaskDao(): SubtaskDao

  abstract fun activityLearningDao(): ActivityLearningDao

  companion object {
    @Volatile private var INSTANCE: CadenceDatabase? = null

    private val MIGRATION_1_2 =
      object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `subtasks` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `taskId` INTEGER NOT NULL,
              `title` TEXT NOT NULL,
              `isCompleted` INTEGER NOT NULL,
              `progressPercent` INTEGER NOT NULL,
              `sortOrder` INTEGER NOT NULL,
              `createdAt` INTEGER NOT NULL,
              FOREIGN KEY(`taskId`) REFERENCES `tasks`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
          )
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_subtasks_taskId` ON `subtasks` (`taskId`)")
        }
      }

    fun getInstance(context: Context): CadenceDatabase {
      return INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: Room.databaseBuilder(
                context.applicationContext,
                CadenceDatabase::class.java,
                "cadence_local_db",
              )
              .addMigrations(MIGRATION_1_2)
              .fallbackToDestructiveMigration(dropAllTables = true)
              .build()
              .also { INSTANCE = it }
        }
    }
  }
}
