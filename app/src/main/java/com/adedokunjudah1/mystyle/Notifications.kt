package com.adedokunjudah1.mystyle

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

object Notifications {
    const val CHANNEL_PAINTING = "mystyle_painting"
    const val CHANNEL_RESULTS = "mystyle_results"
    const val ACTION_CANCEL = "com.adedokunjudah1.mystyle.action.CANCEL_JOB"
    const val EXTRA_JOB_ID = "jobId"
    const val EXTRA_OPEN = "open"
    const val OPEN_RESULT = "result"
    const val OPEN_QUEUE = "queue"

    private const val PI_FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

    fun createChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val painting = NotificationChannel(
            CHANNEL_PAINTING, "Painting in progress", NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Shows while My Style is painting an image"
            setShowBadge(false)
        }
        val results = NotificationChannel(
            CHANNEL_RESULTS, "Finished paintings", NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Tells you when a painting is ready or failed"
        }
        nm.createNotificationChannel(painting)
        nm.createNotificationChannel(results)
    }

    private fun openQueueIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            action = "com.adedokunjudah1.mystyle.OPEN_QUEUE"
            putExtra(EXTRA_OPEN, OPEN_QUEUE)
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        return PendingIntent.getActivity(context, 9001, intent, PI_FLAGS)
    }

    private fun openResultIntent(context: Context, jobId: String): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            action = "com.adedokunjudah1.mystyle.OPEN_RESULT"
            putExtra(EXTRA_OPEN, OPEN_RESULT)
            putExtra(EXTRA_JOB_ID, jobId)
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        return PendingIntent.getActivity(context, jobId.hashCode(), intent, PI_FLAGS)
    }

    /** Ongoing notification: "My Style is painting... Rococo" with a Cancel action. */
    fun paintingNotification(context: Context, jobId: String, styleName: String): Notification {
        val cancelIntent = Intent(context, CancelReceiver::class.java).apply {
            action = ACTION_CANCEL
            putExtra(EXTRA_JOB_ID, jobId)
        }
        val cancelPi = PendingIntent.getBroadcast(context, jobId.hashCode() + 17, cancelIntent, PI_FLAGS)
        return NotificationCompat.Builder(context, CHANNEL_PAINTING)
            .setSmallIcon(R.drawable.ic_stat_style)
            .setContentTitle("My Style is painting... $styleName")
            .setContentText("Tap to open the queue")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(openQueueIntent(context))
            .addAction(0, "Cancel", cancelPi)
            .build()
    }

    /** Completion notification: "Your Rococo image is ready". Tap opens the result. */
    fun notifyResult(context: Context, jobId: String, styleName: String) {
        val n = NotificationCompat.Builder(context, CHANNEL_RESULTS)
            .setSmallIcon(R.drawable.ic_stat_style)
            .setContentTitle("Your $styleName image is ready")
            .setContentText("Tap to view your result")
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setContentIntent(openResultIntent(context, jobId))
            .build()
        post(context, jobId.hashCode() + 1000, n)
    }

    /** Failure notification: "Generation failed, tap to retry". Tap opens the queue. */
    fun notifyFailure(context: Context, jobId: String, styleName: String, message: String) {
        val text = if (message.isBlank()) styleName else "$styleName: $message"
        val n = NotificationCompat.Builder(context, CHANNEL_RESULTS)
            .setSmallIcon(R.drawable.ic_stat_style)
            .setContentTitle("Generation failed, tap to retry")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_ERROR)
            .setContentIntent(openQueueIntent(context))
            .build()
        post(context, jobId.hashCode() + 2000, n)
    }

    fun cancel(context: Context, notificationId: Int) {
        try {
            NotificationManagerCompat.from(context).cancel(notificationId)
        } catch (_: Exception) {
            // Ignore.
        }
    }

    private fun post(context: Context, id: Int, notification: Notification) {
        try {
            val nm = NotificationManagerCompat.from(context)
            if (nm.areNotificationsEnabled()) nm.notify(id, notification)
        } catch (_: SecurityException) {
            // Permission not granted: skip the notification.
        }
    }
}
