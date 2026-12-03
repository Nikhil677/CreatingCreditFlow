package com.example.creditflow.notifications

import android.Manifest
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
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.creditflow.MainActivity
import com.example.creditflow.R
import com.example.creditflow.data.local.CreditFlowDatabase
import com.example.creditflow.data.local.UserPreferencesRepository
import com.example.creditflow.data.mapper.toDomain
import com.example.creditflow.data.mapper.toRaw
import com.example.creditflow.domain.FinancialCalculator
import com.example.creditflow.domain.model.TransactionStatus
import com.example.creditflow.util.DateFormatter
import com.example.creditflow.util.IndianCurrencyFormatter

class CollectionReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = UserPreferencesRepository(applicationContext).getSnapshot()
        if (!prefs.remindersEnabled) {
            NotificationManagerCompat.from(applicationContext).cancel(NOTIFICATION_ID_COLLECTIONS)
            return Result.success()
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return Result.success()
        }

        val db = CreditFlowDatabase.getInstance(applicationContext)
        val customers = db.customerDao().getAllCustomersSnapshot().associateBy { it.id }
        val transactions = db.creditTransactionDao().getAllTransactionsSnapshot()
        val paymentsByTx = db.paymentRecordDao().getAllPaymentsSnapshot().groupBy { it.creditTransactionId }
        val today = DateFormatter.todayEpochDay()

        var overdueCount = 0
        var overdueAmountPaise = 0L
        var dueSoonCount = 0
        var dueSoonAmountPaise = 0L

        for (tx in transactions) {
            val customer = customers[tx.customerId] ?: continue
            if (customer.isArchived || tx.isArchived) continue

            val summary = FinancialCalculator.calculateTransactionSummary(
                tx = tx.toRaw(),
                customerName = customer.name,
                payments = paymentsByTx[tx.id].orEmpty().map { it.toDomain() },
                dueDateChanges = emptyList(),
                attachments = emptyList(),
                todayEpochDay = today,
                dueSoonThresholdDays = prefs.dueSoonThresholdDays
            )

            when (summary.status) {
                TransactionStatus.OVERDUE -> {
                    overdueCount++
                    overdueAmountPaise += summary.remainingBalancePaise
                }
                TransactionStatus.DUE_SOON -> {
                    dueSoonCount++
                    dueSoonAmountPaise += summary.remainingBalancePaise
                }
                else -> Unit
            }
        }

        val includeOverdue = prefs.overdueRemindersEnabled && overdueCount > 0
        val includeDueSoon = prefs.upcomingRemindersEnabled && dueSoonCount > 0

        if (!includeOverdue && !includeDueSoon) {
            NotificationManagerCompat.from(applicationContext).cancel(NOTIFICATION_ID_COLLECTIONS)
            return Result.success()
        }

        ensureChannel(applicationContext)

        val parts = mutableListOf<String>()
        if (includeOverdue) {
            parts += "$overdueCount overdue (${IndianCurrencyFormatter.formatPaise(overdueAmountPaise)})"
        }
        if (includeDueSoon) {
            parts += "$dueSoonCount due soon (${IndianCurrencyFormatter.formatPaise(dueSoonAmountPaise)})"
        }

        val title = if (includeOverdue) {
            "Collection Reminder: Overdue Balances"
        } else {
            "Collection Reminder: Upcoming Due Dates"
        }
        val body = parts.joinToString(" • ") + ". Open CreditFlow to follow up."

        val openIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            1001,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(applicationContext)
            .notify(NOTIFICATION_ID_COLLECTIONS, notification)

        return Result.success()
    }

    companion object {
        const val CHANNEL_ID = "creditflow_collection_reminders"
        const val NOTIFICATION_ID_COLLECTIONS = 4001

        fun ensureChannel(context: Context) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notification_channel_description)
            }
            manager.createNotificationChannel(channel)
        }
    }
}
