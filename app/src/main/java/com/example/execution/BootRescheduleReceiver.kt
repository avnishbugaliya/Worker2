package com.example.execution

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.ChronoPromptApp
import com.example.data.model.TaskStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val validActions = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
        )
        if (intent.action !in validActions) return

        val pendingResult = goAsync()
        val app = context.applicationContext as ChronoPromptApp
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val now = System.currentTimeMillis()
                val pendingTasks = app.container.repository.getPendingQueuedTasks(now)
                pendingTasks.forEach { task ->
                    val ok = ExactAlarmScheduler.schedule(context, task)
                    app.container.repository.appendLog(
                        taskId = task.id,
                        taskTitle = task.title,
                        status = TaskStatus.QUEUED.name,
                        message = if (ok) {
                            "Re-armed exact alarm after ${intent.action?.substringAfterLast('.') ?: "system event"}"
                        } else {
                            "Failed to re-arm alarm — check exact alarm permission"
                        },
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
