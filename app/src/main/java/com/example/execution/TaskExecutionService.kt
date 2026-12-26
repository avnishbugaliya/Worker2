package com.example.execution

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.ServiceCompat
import com.example.ChronoPromptApp
import com.example.data.model.TaskStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicInteger

class TaskExecutionService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeTasks = AtomicInteger(0)
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val taskId = intent?.getLongExtra(ExactAlarmScheduler.EXTRA_TASK_ID, -1L) ?: -1L
        if (taskId <= 0L) {
            stopSelf(startId)
            return START_NOT_STICKY
        }

        val initialNotif = NotificationHelper.buildRunningNotification(
            context = this,
            taskTitle = "ChronoPrompt",
            statusMessage = "Waking up for scheduled prompt…",
        )
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceCompat.startForeground(
                    this,
                    NotificationHelper.RUNNING_NOTIFICATION_ID,
                    initialNotif,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
                )
            } else {
                startForeground(NotificationHelper.RUNNING_NOTIFICATION_ID, initialNotif)
            }
        }

        val app = applicationContext as ChronoPromptApp
        activeTasks.incrementAndGet()

        serviceScope.launch {
            val timeoutMinutes = runCatching {
                app.container.settingsRepository.getCurrentSettings().wakeLockTimeoutMinutes
            }.getOrDefault(5).coerceIn(1, 10)
            acquireWakeLock(timeoutMinutes * 60_000L)
            try {
                app.container.taskRunner.runTask(taskId) { title, statusMsg ->
                    val updated = NotificationHelper.buildRunningNotification(
                        context = this@TaskExecutionService,
                        taskTitle = title,
                        statusMessage = statusMsg,
                    )
                    runCatching {
                        val nm = getSystemService(android.app.NotificationManager::class.java)
                        nm?.notify(NotificationHelper.RUNNING_NOTIFICATION_ID, updated)
                    }
                }
            } finally {
                if (activeTasks.decrementAndGet() <= 0) {
                    releaseWakeLock()
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            }
        }

        return START_NOT_STICKY
    }

    private fun acquireWakeLock(timeoutMs: Long) {
        if (wakeLock?.isHeld == true) return
        val powerManager = getSystemService(PowerManager::class.java) ?: return
        wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "ChronoPrompt::AutonomousTaskWakeLock",
        ).apply {
            setReferenceCounted(false)
            acquire(timeoutMs)
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        }
        wakeLock = null
    }

    override fun onDestroy() {
        releaseWakeLock()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        fun startForTask(context: Context, taskId: Long): Boolean {
            val intent = Intent(context, TaskExecutionService::class.java).apply {
                putExtra(ExactAlarmScheduler.EXTRA_TASK_ID, taskId)
            }
            return runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
                true
            }.getOrElse {
                false
            }
        }

        fun logFallbackAndEnqueue(context: Context, taskId: Long, reason: String) {
            val app = context.applicationContext as? ChronoPromptApp ?: return
            CoroutineScope(Dispatchers.IO).launch {
                val task = app.container.repository.getTaskById(taskId) ?: return@launch
                app.container.repository.appendLog(
                    taskId = taskId,
                    taskTitle = task.title,
                    status = TaskStatus.WAKING_UP.name,
                    message = "$reason — falling back to WorkManager expedited worker.",
                )
                TaskExecutionWorker.enqueueImmediate(context, taskId)
            }
        }
    }
}
