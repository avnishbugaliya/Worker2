package com.example.execution

import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.ChronoPromptApp

class TaskExecutionWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val taskId = inputData.getLong(ExactAlarmScheduler.EXTRA_TASK_ID, -1L)
        if (taskId <= 0L) return Result.failure()

        runCatching {
            setForeground(createForegroundInfo("Executing scheduled prompt…"))
        }

        val app = applicationContext as ChronoPromptApp
        val outcome = app.container.taskRunner.runTask(taskId) { title, statusMsg ->
            runCatching {
                setForegroundAsync(createForegroundInfo("$title: $statusMsg"))
            }
        }
        return if (outcome.isSuccess) Result.success() else Result.failure()
    }

    private fun createForegroundInfo(message: String): ForegroundInfo {
        val notification = NotificationHelper.buildRunningNotification(
            context = applicationContext,
            taskTitle = "ChronoPrompt",
            statusMessage = message,
        )
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(
                NotificationHelper.RUNNING_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
            )
        } else {
            ForegroundInfo(NotificationHelper.RUNNING_NOTIFICATION_ID, notification)
        }
    }

    companion object {
        fun enqueueImmediate(context: Context, taskId: Long) {
            val request = OneTimeWorkRequestBuilder<TaskExecutionWorker>()
                .setInputData(workDataOf(ExactAlarmScheduler.EXTRA_TASK_ID to taskId))
                .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                "chronoprompt_task_$taskId",
                ExistingWorkPolicy.REPLACE,
                request,
            )
        }
    }
}
