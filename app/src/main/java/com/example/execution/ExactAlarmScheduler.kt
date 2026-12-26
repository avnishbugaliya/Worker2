package com.example.execution

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.local.ScheduledTaskEntity

object ExactAlarmScheduler {
    const val ACTION_EXECUTE_SCHEDULED_TASK = "com.example.chronoprompt.ACTION_EXECUTE_TASK"
    const val EXTRA_TASK_ID = "extra_task_id"

    fun canScheduleExactAlarms(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(AlarmManager::class.java)
            manager?.canScheduleExactAlarms() == true
        } else {
            true
        }
    }

    fun schedule(context: Context, task: ScheduledTaskEntity): Boolean {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return false
        val triggerAtMillis = task.scheduledTimeMillis.coerceAtLeast(System.currentTimeMillis() + 1_000L)
        val pendingIntent = buildPendingIntent(context, task.id)

        return runCatching {
            if (canScheduleExactAlarms(context)) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent,
                )
            } else {
                // Graceful fallback when exact alarm permission hasn't been granted yet
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent,
                )
            }
            true
        }.getOrElse {
            false
        }
    }

    fun cancel(context: Context, taskId: Long) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val pendingIntent = buildPendingIntent(context, taskId)
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun buildPendingIntent(context: Context, taskId: Long): PendingIntent {
        val intent = Intent(context, TaskAlarmReceiver::class.java).apply {
            action = ACTION_EXECUTE_SCHEDULED_TASK
            putExtra(EXTRA_TASK_ID, taskId)
        }
        val requestCode = (taskId and 0x7FFFFFFFL).toInt()
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
