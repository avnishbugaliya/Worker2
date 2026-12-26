package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.model.AiProvider
import com.example.data.model.TaskStatus

@Entity(tableName = "scheduled_tasks")
data class ScheduledTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val provider: String = AiProvider.GEMINI.name,
    val modelName: String = AiProvider.GEMINI.defaultModel,
    val systemPrompt: String = "",
    val mainPrompt: String,
    val scheduledTimeMillis: Long,
    val repeatDaily: Boolean = false,
    val maxRetries: Int = 3,
    val dependsOnTaskId: Long? = null,
    val status: String = TaskStatus.QUEUED.name,
    val isPaused: Boolean = false,
    val attemptCount: Int = 0,
    val lastOutputPreview: String? = null,
    val lastError: String? = null,
    val lastRunAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "execution_logs",
    indices = [Index(value = ["taskId"]), Index(value = ["timestamp"])],
)
data class ExecutionLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val taskId: Long,
    val taskTitle: String,
    val status: String,
    val attemptNumber: Int = 0,
    val maxRetries: Int = 0,
    val message: String,
    val httpCode: Int? = null,
    val retryDelayMs: Long? = null,
    val timestamp: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "output_entries",
    indices = [Index(value = ["taskId"]), Index(value = ["completedAt"])],
)
data class OutputEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val taskId: Long,
    val taskTitle: String,
    val provider: String,
    val modelName: String,
    val systemPromptSnapshot: String,
    val promptSnapshot: String,
    val markdownOutput: String,
    val inputTokens: Int = 0,
    val outputTokens: Int = 0,
    val totalTokens: Int = 0,
    val latencyMs: Long = 0L,
    val httpStatus: Int = 200,
    val completedAt: Long = System.currentTimeMillis(),
)
