package com.reviewtracker

import android.app.Application
import com.reviewtracker.notification.NotificationHelper
import com.reviewtracker.notification.ReminderWorker

class ReviewTrackerApp : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createNotificationChannels(this)
        ReminderWorker.schedule(this)
    }
}
