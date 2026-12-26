package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM scheduled_tasks ORDER BY isPaused ASC, scheduledTimeMillis ASC")
    fun observeAllTasks(): Flow<List<ScheduledTaskEntity>>

    @Query("SELECT * FROM scheduled_tasks WHERE id = :id LIMIT 1")
    fun observeTaskById(id: Long): Flow<ScheduledTaskEntity?>

    @Query("SELECT * FROM scheduled_tasks WHERE id = :id LIMIT 1")
    suspend fun getTaskById(id: Long): ScheduledTaskEntity?

    @Query("SELECT * FROM scheduled_tasks WHERE isPaused = 0 AND status = 'QUEUED' AND scheduledTimeMillis > :nowMillis ORDER BY scheduledTimeMillis ASC")
    suspend fun getPendingQueuedTasks(nowMillis: Long): List<ScheduledTaskEntity>

    @Query("SELECT * FROM scheduled_tasks WHERE dependsOnTaskId = :parentId AND isPaused = 0 AND status = 'QUEUED'")
    suspend fun getDependentTasks(parentId: Long): List<ScheduledTaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: ScheduledTaskEntity): Long

    @Update
    suspend fun updateTask(task: ScheduledTaskEntity)

    @Query("UPDATE scheduled_tasks SET status = :status, attemptCount = :attemptCount, lastError = :lastError, lastRunAt = :lastRunAt, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateTaskStatus(
        id: Long,
        status: String,
        attemptCount: Int,
        lastError: String?,
        lastRunAt: Long?,
        updatedAt: Long = System.currentTimeMillis(),
    )

    @Query("UPDATE scheduled_tasks SET lastOutputPreview = :preview, status = :status, lastError = NULL, lastRunAt = :runAt, updatedAt = :runAt WHERE id = :id")
    suspend fun markTaskCompleted(id: Long, preview: String, status: String, runAt: Long)

    @Query("UPDATE scheduled_tasks SET scheduledTimeMillis = :nextTimeMillis, status = 'QUEUED', isPaused = 0, attemptCount = 0, updatedAt = :updatedAt WHERE id = :id")
    suspend fun rescheduleTask(id: Long, nextTimeMillis: Long, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM scheduled_tasks WHERE id = :id")
    suspend fun deleteTaskById(id: Long)
}

@Dao
interface ExecutionLogDao {
    @Query("SELECT * FROM execution_logs ORDER BY timestamp DESC LIMIT 300")
    fun observeAllLogs(): Flow<List<ExecutionLogEntity>>

    @Query("SELECT * FROM execution_logs WHERE taskId = :taskId ORDER BY timestamp DESC LIMIT 100")
    fun observeLogsForTask(taskId: Long): Flow<List<ExecutionLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: ExecutionLogEntity): Long

    @Query("DELETE FROM execution_logs")
    suspend fun clearAllLogs()
}

@Dao
interface OutputDao {
    @Query("SELECT * FROM output_entries ORDER BY completedAt DESC")
    fun observeAllOutputs(): Flow<List<OutputEntryEntity>>

    @Query("SELECT * FROM output_entries WHERE id = :id LIMIT 1")
    fun observeOutputById(id: Long): Flow<OutputEntryEntity?>

    @Query("SELECT * FROM output_entries WHERE taskId = :taskId ORDER BY completedAt DESC LIMIT 1")
    suspend fun getLatestOutputForTask(taskId: Long): OutputEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOutput(entry: OutputEntryEntity): Long

    @Query("DELETE FROM output_entries WHERE id = :id")
    suspend fun deleteOutputById(id: Long)
}
