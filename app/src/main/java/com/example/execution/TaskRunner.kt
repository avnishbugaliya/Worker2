package com.example.execution

import android.content.Context
import com.example.data.local.ChronoRepository
import com.example.data.local.OutputEntryEntity
import com.example.data.model.AiProvider
import com.example.data.model.TaskStatus
import com.example.data.network.AiClient
import com.example.data.prefs.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.Calendar

class TaskRunner(
    private val context: Context,
    private val repository: ChronoRepository,
    private val settingsRepository: SettingsRepository,
    private val aiClient: AiClient,
) {
    private val logScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    suspend fun runTask(
        taskId: Long,
        onStatusUpdate: ((title: String, message: String) -> Unit)? = null,
    ): Result<OutputEntryEntity> {
        val task = repository.getTaskById(taskId)
            ?: return Result.failure(IllegalArgumentException("Task #$taskId not found"))

        val provider = AiProvider.fromName(task.provider)
        val settings = settingsRepository.getCurrentSettings()
        val apiKey = settings.apiKeyFor(provider)
        val baseUrl = settings.baseUrlFor(provider)
        val effectiveRetries = task.maxRetries.coerceIn(0, 6)

        repository.updateTaskStatus(
            id = task.id,
            status = TaskStatus.RUNNING.name,
            attemptCount = 1,
            lastError = null,
            lastRunAt = System.currentTimeMillis(),
        )
        repository.appendLog(
            taskId = task.id,
            taskTitle = task.title,
            status = TaskStatus.RUNNING.name,
            attemptNumber = 1,
            maxRetries = effectiveRetries,
            message = "Calling ${provider.displayName} (${task.modelName})",
        )
        onStatusUpdate?.invoke(task.title, "Running ${task.modelName}…")

        // Resolve optional prompt chaining from parent task's latest output
        val resolvedPrompt = resolveChainedPrompt(task.mainPrompt, task.dependsOnTaskId, task.title, task.id)

        val executionResult = aiClient.executePrompt(
            provider = provider,
            apiKey = apiKey,
            baseUrl = baseUrl,
            modelName = task.modelName,
            systemPrompt = task.systemPrompt,
            mainPrompt = resolvedPrompt,
            maxRetries = effectiveRetries,
            onRetry = { event ->
                val delaySec = (event.delayMs / 1000L).coerceAtLeast(1L)
                val msg = "${event.reason} — retrying (${event.attemptNumber}/${event.maxRetries}) in ${delaySec}s"
                onStatusUpdate?.invoke(task.title, msg)
                logScope.launch {
                    repository.updateTaskStatus(
                        id = task.id,
                        status = TaskStatus.RETRYING.name,
                        attemptCount = event.attemptNumber + 1,
                        lastError = event.reason,
                    )
                    repository.appendLog(
                        taskId = task.id,
                        taskTitle = task.title,
                        status = TaskStatus.RETRYING.name,
                        attemptNumber = event.attemptNumber,
                        maxRetries = event.maxRetries,
                        httpCode = event.httpCode,
                        retryDelayMs = event.delayMs,
                        message = msg,
                    )
                }
            },
        )

        return executionResult.fold(
            onSuccess = { res ->
                val now = System.currentTimeMillis()
                val entry = OutputEntryEntity(
                    taskId = task.id,
                    taskTitle = task.title,
                    provider = task.provider,
                    modelName = res.modelUsed,
                    systemPromptSnapshot = task.systemPrompt,
                    promptSnapshot = resolvedPrompt,
                    markdownOutput = res.markdownOutput,
                    inputTokens = res.inputTokens,
                    outputTokens = res.outputTokens,
                    totalTokens = res.totalTokens,
                    latencyMs = res.latencyMs,
                    httpStatus = res.httpStatus,
                    completedAt = now,
                )
                val outputId = repository.saveOutput(entry)
                val preview = res.markdownOutput
                    .replace(Regex("[#*`>\\-]+"), " ")
                    .replace(Regex("\\s+"), " ")
                    .trim()
                    .take(160)

                if (task.repeatDaily) {
                    val nextTime = computeNextDailyRun(task.scheduledTimeMillis, now)
                    repository.markTaskCompleted(task.id, preview, TaskStatus.QUEUED.name, now)
                    repository.rescheduleTask(task.id, nextTime)
                    val refreshed = repository.getTaskById(task.id)
                    if (refreshed != null) {
                        ExactAlarmScheduler.schedule(context, refreshed)
                    }
                } else {
                    repository.markTaskCompleted(task.id, preview, TaskStatus.COMPLETED.name, now)
                }

                repository.appendLog(
                    taskId = task.id,
                    taskTitle = task.title,
                    status = TaskStatus.COMPLETED.name,
                    httpCode = res.httpStatus,
                    message = buildString {
                        append("Completed in %.1fs".format(res.latencyMs / 1000.0))
                        if (res.totalTokens > 0) append(" · ${res.totalTokens} tokens")
                        if (task.repeatDaily) append(" · Rescheduled for tomorrow")
                    },
                )

                NotificationHelper.showCompletionNotification(
                    context = context,
                    outputId = outputId,
                    taskTitle = task.title,
                    summaryExcerpt = preview.ifBlank { res.markdownOutput.take(200) },
                    totalTokens = res.totalTokens,
                    latencyMs = res.latencyMs,
                    silent = settings.silentMorningNotification,
                )

                Result.success(entry.copy(id = outputId))
            },
            onFailure = { error ->
                val message = error.message ?: "Unknown execution failure"
                repository.updateTaskStatus(
                    id = task.id,
                    status = TaskStatus.FAILED.name,
                    attemptCount = effectiveRetries + 1,
                    lastError = message,
                    lastRunAt = System.currentTimeMillis(),
                )
                repository.appendLog(
                    taskId = task.id,
                    taskTitle = task.title,
                    status = TaskStatus.FAILED.name,
                    attemptNumber = effectiveRetries,
                    maxRetries = effectiveRetries,
                    message = message,
                )
                NotificationHelper.showFailureNotification(
                    context = context,
                    taskId = task.id,
                    taskTitle = task.title,
                    errorMessage = message,
                )
                Result.failure(error)
            },
        )
    }

    private suspend fun resolveChainedPrompt(
        basePrompt: String,
        dependsOnTaskId: Long?,
        currentTaskTitle: String,
        currentTaskId: Long,
    ): String {
        if (dependsOnTaskId == null) return basePrompt
        val parentTask = repository.getTaskById(dependsOnTaskId)
        val parentOutput = repository.getLatestOutputForTask(dependsOnTaskId)
        return if (parentOutput != null && parentOutput.markdownOutput.isNotBlank()) {
            repository.appendLog(
                taskId = currentTaskId,
                taskTitle = currentTaskTitle,
                status = TaskStatus.RUNNING.name,
                message = "Chained output injected from \"${parentTask?.title ?: "Task #$dependsOnTaskId"}\" (${parentOutput.markdownOutput.length} chars)",
            )
            if (basePrompt.contains("{{prev_output}}")) {
                basePrompt.replace("{{prev_output}}", parentOutput.markdownOutput)
            } else {
                buildString {
                    appendLine("Previous task (${parentTask?.title ?: "Task #$dependsOnTaskId"}) output:")
                    appendLine("---")
                    appendLine(parentOutput.markdownOutput)
                    appendLine("---")
                    appendLine()
                    append(basePrompt)
                }
            }
        } else {
            repository.appendLog(
                taskId = currentTaskId,
                taskTitle = currentTaskTitle,
                status = TaskStatus.RUNNING.name,
                message = "Chained parent task has no completed output yet; running prompt standalone.",
            )
            basePrompt
        }
    }

    private fun computeNextDailyRun(scheduledMillis: Long, nowMillis: Long): Long {
        val scheduled = Calendar.getInstance().apply { timeInMillis = scheduledMillis }
        val next = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, scheduled.get(Calendar.HOUR_OF_DAY))
            set(Calendar.MINUTE, scheduled.get(Calendar.MINUTE))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        while (next.timeInMillis <= nowMillis + 60_000L) {
            next.add(Calendar.DAY_OF_YEAR, 1)
        }
        return next.timeInMillis
    }
}
