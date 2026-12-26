package com.example.execution

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import com.example.ChronoPromptApp
import com.example.data.model.TaskStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class TaskAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ExactAlarmScheduler.ACTION_EXECUTE_SCHEDULED_TASK) return
        val taskId = intent.getLongExtra(ExactAlarmScheduler.EXTRA_TASK_ID, -1L)
        if (taskId <= 0L) return

        // Brief wake lock bridge to ensure CPU remains awake until Service/Worker takes over
        val powerManager = context.getSystemService(PowerManager::class.java)
        val bridgeLock = powerManager?.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "ChronoPrompt::AlarmBridge",
        )?.apply {
            setReferenceCounted(false)
            acquire(30_000L)
        }

        val pendingResult = goAsync()
        val app = context.applicationContext as ChronoPromptApp

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val task = app.container.repository.getTaskById(taskId)
                if (task == null || task.isPaused) return@launch

                app.container.repository.updateTaskStatus(
                    id = task.id,
                    status = TaskStatus.WAKING_UP.name,
                    attemptCount = 0,
                    lastError = null,
                )
                app.container.repository.appendLog(
                    taskId = task.id,
                    taskTitle = task.title,
                    status = TaskStatus.WAKING_UP.name,
                    message = "Exact alarm fired — waking device from Doze.",
                )

                val startedForeground = TaskExecutionService.startForTask(context, task.id)
                if (!startedForeground) {
                    TaskExecutionService.logFallbackAndEnqueue(
                        context = context,
                        taskId = task.id,
                        reason = "Foreground service launch blocked by OS",
                    )
                }
            } finally {
                runCatching {
                    if (bridgeLock?.isHeld == true) bridgeLock.release()
                }
                pendingResult.finish()
            }
        }
    }
}
