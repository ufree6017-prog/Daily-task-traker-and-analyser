package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
  @Query("SELECT * FROM tasks ORDER BY dateEpochDay DESC, createdAt DESC")
  fun observeAllTasks(): Flow<List<TaskEntity>>

  @Query("SELECT * FROM tasks ORDER BY dateEpochDay DESC, createdAt DESC")
  suspend fun getAllTasksOnce(): List<TaskEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTask(task: TaskEntity): Long

  @Update suspend fun updateTask(task: TaskEntity)

  @Query("DELETE FROM tasks WHERE id = :id") suspend fun deleteTaskById(id: Long)
}

@Dao
interface SubtaskDao {
  @Query("SELECT * FROM subtasks ORDER BY sortOrder ASC, createdAt ASC")
  fun observeAllSubtasks(): Flow<List<SubtaskEntity>>

  @Query("SELECT * FROM subtasks ORDER BY taskId ASC, sortOrder ASC, createdAt ASC")
  suspend fun getAllSubtasksOnce(): List<SubtaskEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSubtask(subtask: SubtaskEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSubtasks(subtasks: List<SubtaskEntity>)

  @Update suspend fun updateSubtask(subtask: SubtaskEntity)

  @Query("DELETE FROM subtasks WHERE id = :id") suspend fun deleteSubtaskById(id: Long)
}

@Dao
interface ActivityLearningDao {
  @Query("SELECT * FROM activity_learning_logs ORDER BY dateEpochDay DESC, createdAt DESC")
  fun observeAllLogs(): Flow<List<ActivityLearningEntity>>

  @Query("SELECT * FROM activity_learning_logs ORDER BY dateEpochDay DESC, createdAt DESC")
  suspend fun getAllLogsOnce(): List<ActivityLearningEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertLog(log: ActivityLearningEntity): Long

  @Update suspend fun updateLog(log: ActivityLearningEntity)

  @Query("DELETE FROM activity_learning_logs WHERE id = :id") suspend fun deleteLogById(id: Long)
}
