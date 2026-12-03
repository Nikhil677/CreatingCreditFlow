package com.example.creditflow.notifications

import android.content.Context
import androidx.core.app.NotificationManagerCompat
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.creditflow.domain.model.UserPreferences
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/**
 * Schedules or cancels local WorkManager reminders based on active pending credits and preferences.
 * Note: Android battery optimizations may defer periodic WorkManager execution slightly.
 */
class ReminderScheduler(private val context: Context) {

    fun syncReminders(prefs: UserPreferences, hasAnyUnpaidTransactions: Boolean) {
        CollectionReminderWorker.ensureChannel(context)
        val workManager = WorkManager.getInstance(context)

        if (!prefs.remindersEnabled || !hasAnyUnpaidTransactions || (!prefs.overdueRemindersEnabled && !prefs.upcomingRemindersEnabled)) {
            workManager.cancelUniqueWork(UNIQUE_PERIODIC_WORK)
            NotificationManagerCompat.from(context)
                .cancel(CollectionReminderWorker.NOTIFICATION_ID_COLLECTIONS)
            return
        }

        val initialDelayMinutes = computeInitialDelayMinutes(prefs.reminderHour, prefs.reminderMinute)
        val request = PeriodicWorkRequestBuilder<CollectionReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(initialDelayMinutes, TimeUnit.MINUTES)
            .build()

        workManager.enqueueUniquePeriodicWork(
            UNIQUE_PERIODIC_WORK,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun triggerImmediateCheck() {
        CollectionReminderWorker.ensureChannel(context)
        val request = OneTimeWorkRequestBuilder<CollectionReminderWorker>().build()
        WorkManager.getInstance(context).enqueue(request)
    }

    private fun computeInitialDelayMinutes(targetHour: Int, targetMinute: Int): Long {
        val now = LocalDateTime.now()
        var nextRun = now.withHour(targetHour.coerceIn(0, 23))
            .withMinute(targetMinute.coerceIn(0, 59))
            .withSecond(0)
            .withNano(0)
        if (!nextRun.isAfter(now)) {
            nextRun = nextRun.plusDays(1)
        }
        return Duration.between(now, nextRun).toMinutes().coerceAtLeast(1L)
    }

    companion object {
        private const val UNIQUE_PERIODIC_WORK = "creditflow_daily_collection_reminder"
    }
}
