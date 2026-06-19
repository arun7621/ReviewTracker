package com.reviewtracker.notification

import android.content.Context
import androidx.work.*
import com.reviewtracker.data.database.AppDatabase
import com.reviewtracker.data.model.OrderStatus
import com.reviewtracker.data.repository.OrderRepository
import com.reviewtracker.util.DateUtils
import java.util.concurrent.TimeUnit

class ReminderWorker(
    private val context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        val database = AppDatabase.getDatabase(context)
        val repository = OrderRepository(database.orderDao())

        checkReviewReminders(repository)
        checkReturnWindowReminders(repository)
        checkRefundFormReminders(repository)
        autoCloseReturnWindows(repository)

        return Result.success()
    }

    private suspend fun checkReviewReminders(repository: OrderRepository) {
        val orders = repository.getOrdersNeedingReview()
        for (order in orders) {
            val deliveryDate = order.deliveryDate ?: continue
            val reviewDeadline = DateUtils.addDays(deliveryDate, order.reviewReminderDays)
            val daysLeft = DateUtils.daysFromNow(reviewDeadline)

            when {
                daysLeft <= 0 -> {
                    NotificationHelper.sendNotification(
                        context,
                        NotificationHelper.CHANNEL_REVIEW,
                        1000 + order.id,
                        "⚠️ Review Overdue!",
                        "Post review for \"${order.productName}\" — it was due ${-daysLeft} day(s) ago!"
                    )
                }
                daysLeft <= 1 -> {
                    NotificationHelper.sendNotification(
                        context,
                        NotificationHelper.CHANNEL_REVIEW,
                        1000 + order.id,
                        "⭐ Time to Review!",
                        "Post your review for \"${order.productName}\" — due ${if (daysLeft == 0L) "today" else "tomorrow"}!"
                    )
                }
            }
        }
    }

    private suspend fun checkReturnWindowReminders(repository: OrderRepository) {
        val dao = AppDatabase.getDatabase(context).orderDao()
        val reviewedOrders = dao.getOrdersByStatus(OrderStatus.REVIEW_POSTED)

        // We need to collect the flow for a one-time check
        val currentTime = System.currentTimeMillis()
        val orders = repository.getOrdersNeedingReview() // reuse to get delivered orders too

        // Check orders that have review posted and return window is closing
        val allOrders = AppDatabase.getDatabase(context).orderDao().getOrdersNeedingRefundForm()
        // Actually, let's check from the DB directly for orders with REVIEW_POSTED status
    }

    private suspend fun checkRefundFormReminders(repository: OrderRepository) {
        val orders = repository.getOrdersNeedingRefundForm()
        for (order in orders) {
            NotificationHelper.sendNotification(
                context,
                NotificationHelper.CHANNEL_REFUND,
                3000 + order.id,
                "📋 Submit Refund Form!",
                "Return window closed for \"${order.productName}\". Submit your refund form now!"
            )
        }
    }

    private suspend fun autoCloseReturnWindows(repository: OrderRepository) {
        val currentTime = System.currentTimeMillis()
        val orders = repository.getOrdersWithClosedReturnWindow(currentTime)
        for (order in orders) {
            repository.markReturnWindowClosed(order.id)
            NotificationHelper.sendNotification(
                context,
                NotificationHelper.CHANNEL_RETURN_WINDOW,
                2000 + order.id,
                "🔒 Return Window Closed!",
                "Return window for \"${order.productName}\" has closed. Submit your refund form!"
            )
        }
    }

    companion object {
        private const val WORK_NAME = "review_tracker_reminders"

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiresBatteryNotLow(true)
                .build()

            val workRequest = PeriodicWorkRequestBuilder<ReminderWorker>(
                4, TimeUnit.HOURS,
                30, TimeUnit.MINUTES
            )
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                workRequest
            )
        }
    }
}
