package com.reviewtracker.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.reviewtracker.MainActivity
import com.reviewtracker.R

object NotificationHelper {
    const val CHANNEL_REVIEW = "review_reminders"
    const val CHANNEL_RETURN_WINDOW = "return_window"
    const val CHANNEL_REFUND = "refund_reminders"
    const val CHANNEL_AMAZON = "amazon_detection"

    fun createNotificationChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val reviewChannel = NotificationChannel(
            CHANNEL_REVIEW,
            "Review Reminders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Reminders to post product reviews"
        }

        val returnChannel = NotificationChannel(
            CHANNEL_RETURN_WINDOW,
            "Return Window Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts about return window deadlines"
        }

        val refundChannel = NotificationChannel(
            CHANNEL_REFUND,
            "Refund Reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Reminders about refund form submissions"
        }

        val amazonChannel = NotificationChannel(
            CHANNEL_AMAZON,
            "Amazon Order Detection",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Notifications about detected Amazon orders"
        }

        manager.createNotificationChannels(
            listOf(reviewChannel, returnChannel, refundChannel, amazonChannel)
        )
    }

    fun sendNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        message: String,
        priority: Int = NotificationCompat.PRIORITY_HIGH
    ) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context, notificationId, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(priority)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(notificationId, notification)
    }
}
