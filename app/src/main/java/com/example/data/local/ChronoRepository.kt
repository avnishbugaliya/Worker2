package com.example.data.local

import kotlinx.coroutines.flow.Flow

class ChronoRepository(
    private val taskDao: TaskDao,
    private val logDao: ExecutionLogDao,
    private val outputDao: OutputDao,
) {
    val allTasks: Flow<List<ScheduledTaskEntity>> = taskDao.observeAllTasks()
    val allLogs: Flow<List<ExecutionLogEntity>> = logDao.observeAllLogs()
    val allOutputs: Flow<List<OutputEntryEntity>> = outputDao.observeAllOutputs()

    fun observeTaskById(id: Long): Flow<ScheduledTaskEntity?> = taskDao.observeTaskById(id)
    fun observeOutputById(id: Long): Flow<OutputEntryEntity?> = outputDao.observeOutputById(id)
    fun observeLogsForTask(taskId: Long): Flow<List<ExecutionLogEntity>> = logDao.observeLogsForTask(taskId)

    suspend fun getTaskById(id: Long): ScheduledTaskEntity? = taskDao.getTaskById(id)
    suspend fun getPendingQueuedTasks(nowMillis: Long): List<ScheduledTaskEntity> =
        taskDao.getPendingQueuedTasks(nowMillis)

    suspend fun getDependentTasks(parentId: Long): List<ScheduledTaskEntity> =
        taskDao.getDependentTasks(parentId)

    suspend fun saveTask(task: ScheduledTaskEntity): Long {
        return if (task.id == 0L) {
            taskDao.insertTask(task)
        } else {
            taskDao.updateTask(task.copy(updatedAt = System.currentTimeMillis()))
            task.id
        }
    }

    suspend fun updateTask(task: ScheduledTaskEntity) = taskDao.updateTask(task)

    suspend fun updateTaskStatus(
        id: Long,
        status: String,
        attemptCount: Int,
        lastError: String?,
        lastRunAt: Long? = null,
    ) = taskDao.updateTaskStatus(id, status, attemptCount, lastError, lastRunAt)

    suspend fun markTaskCompleted(id: Long, preview: String, status: String, runAt: Long) =
        taskDao.markTaskCompleted(id, preview, status, runAt)

    suspend fun rescheduleTask(id: Long, nextTimeMillis: Long) =
        taskDao.rescheduleTask(id, nextTimeMillis)

    suspend fun deleteTaskById(id: Long) = taskDao.deleteTaskById(id)

    suspend fun appendLog(
        taskId: Long,
        taskTitle: String,
        status: String,
        message: String,
        attemptNumber: Int = 0,
        maxRetries: Int = 0,
        httpCode: Int? = null,
        retryDelayMs: Long? = null,
    ): Long = logDao.insertLog(
        ExecutionLogEntity(
            taskId = taskId,
            taskTitle = taskTitle,
            status = status,
            attemptNumber = attemptNumber,
            maxRetries = maxRetries,
            message = message,
            httpCode = httpCode,
            retryDelayMs = retryDelayMs,
        )
    )

    suspend fun clearAllLogs() = logDao.clearAllLogs()

    suspend fun saveOutput(entry: OutputEntryEntity): Long = outputDao.insertOutput(entry)
    suspend fun getLatestOutputForTask(taskId: Long): OutputEntryEntity? =
        outputDao.getLatestOutputForTask(taskId)

    suspend fun deleteOutputById(id: Long) = outputDao.deleteOutputById(id)
}
