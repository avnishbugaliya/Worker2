package com.example.execution

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object NotificationHelper {
    const val CHANNEL_RUNNING = "chronoprompt_running"
    const val CHANNEL_RESULTS = "chronoprompt_results"
    const val EXTRA_OPEN_OUTPUT_ID = "extra_open_output_id"
    const val EXTRA_OPEN_TAB = "extra_open_tab"
    const val RUNNING_NOTIFICATION_ID = 4100

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        val runningChannel = NotificationChannel(
            CHANNEL_RUNNING,
            context.getString(R.string.notif_channel_running_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = context.getString(R.string.notif_channel_running_desc)
            setSound(null, null)
            enableVibration(false)
            enableLights(false)
            setShowBadge(false)
        }

        val resultsChannel = NotificationChannel(
            CHANNEL_RESULTS,
            context.getString(R.string.notif_channel_results_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = context.getString(R.string.notif_channel_results_desc)
            setSound(null, null)
            enableVibration(false)
            enableLights(false)
            setShowBadge(true)
        }

        manager.createNotificationChannel(runningChannel)
        manager.createNotificationChannel(resultsChannel)
    }

    fun buildRunningNotification(
        context: Context,
        taskTitle: String,
        statusMessage: String,
    ): Notification {
        ensureChannels(context)
        val openAppIntent = PendingIntent.getActivity(
            context,
            RUNNING_NOTIFICATION_ID,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_OPEN_TAB, "activity")
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(context, CHANNEL_RUNNING)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(taskTitle.ifBlank { context.getString(R.string.notif_running_title) })
            .setContentText(statusMessage)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setProgress(0, 0, true)
            .setContentIntent(openAppIntent)
            .build()
    }

    fun showCompletionNotification(
        context: Context,
        outputId: Long,
        taskTitle: String,
        summaryExcerpt: String,
        totalTokens: Int,
        latencyMs: Long,
        silent: Boolean = true,
    ) {
        if (!canPostNotifications(context)) return
        ensureChannels(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_OUTPUT_ID, outputId)
            putExtra(EXTRA_OPEN_TAB, "vault")
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            (10_000 + (outputId % 50_000)).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val metaLine = buildString {
            if (totalTokens > 0) append("$totalTokens tok")
            if (latencyMs > 0L) {
                if (isNotEmpty()) append(" · ")
                append("%.1fs".format(latencyMs / 1000.0))
            }
        }
        val contentText = if (metaLine.isNotEmpty()) {
            "$metaLine — ${summaryExcerpt.take(90)}"
        } else {
            summaryExcerpt.take(120)
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_RESULTS)
            .setSmallIcon(android.R.drawable.ic_menu_recent_history)
            .setContentTitle("Completed: $taskTitle")
            .setContentText(contentText)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle("Completed: $taskTitle")
                    .bigText(summaryExcerpt.take(420))
                    .setSummaryText(metaLine.ifEmpty { "Ready in Vault" })
            )
            .setAutoCancel(true)
            .setSilent(silent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(
                (20_000 + (outputId % 50_000)).toInt(),
                notification,
            )
        }
    }

    fun showFailureNotification(
        context: Context,
        taskId: Long,
        taskTitle: String,
        errorMessage: String,
    ) {
        if (!canPostNotifications(context)) return
        ensureChannels(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_TAB, "activity")
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            (30_000 + (taskId % 10_000)).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_RESULTS)
            .setSmallIcon(android.R.drawable.stat_notify_error)
            .setContentTitle("Failed: $taskTitle")
            .setContentText(errorMessage.take(140))
            .setStyle(NotificationCompat.BigTextStyle().bigText(errorMessage.take(360)))
            .setAutoCancel(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(
                (40_000 + (taskId % 10_000)).toInt(),
                notification,
            )
        }
    }

    private fun canPostNotifications(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }
}
