package com.vasant.clearspend.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.vasant.clearspend.R
import com.vasant.clearspend.data.local.ClearSpendDatabase
import com.vasant.clearspend.data.preferences.UserPreferencesRepository
import com.vasant.clearspend.data.repository.ClearSpendRepository
import com.vasant.clearspend.util.AccountingEngine
import com.vasant.clearspend.util.MoneyUtils
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

object NotificationHelper {
    const val CHANNEL_REMINDERS = "clearspend_reminders"
    const val CHANNEL_BUDGETS = "clearspend_budgets"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val reminderChannel = NotificationChannel(
                CHANNEL_REMINDERS,
                "ClearSpend Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Friend repayment, recurring transaction, and personal finance reminders"
            }
            val budgetChannel = NotificationChannel(
                CHANNEL_BUDGETS,
                "ClearSpend Budget Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts when monthly or category budgets reach configured thresholds"
            }
            manager.createNotificationChannel(reminderChannel)
            manager.createNotificationChannel(budgetChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun postNotification(context: Context, channelId: String, id: Int, title: String, message: String) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (_: SecurityException) {
            // Gracefully ignore if permission revoked at runtime
        }
    }
}

class RecurringAndReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val db = ClearSpendDatabase.getInstance(applicationContext)
        val repository = ClearSpendRepository(db)
        val prefs = UserPreferencesRepository(applicationContext).settingsFlow.first()

        val generated = repository.processDueRecurringTransactions()
        if (generated > 0 && prefs.notificationsEnabled) {
            NotificationHelper.postNotification(
                context = applicationContext,
                channelId = NotificationHelper.CHANNEL_REMINDERS,
                id = 1001,
                title = "ClearSpend Recurring Expenses Logged",
                message = "$generated scheduled recurring expense${if (generated > 1) "s were" else " was"} added automatically."
            )
        }

        if (prefs.notificationsEnabled) {
            val dueReminders = repository.getDueReminders()
            for (reminder in dueReminders.take(3)) {
                NotificationHelper.postNotification(
                    context = applicationContext,
                    channelId = NotificationHelper.CHANNEL_REMINDERS,
                    id = (2000 + reminder.id).toInt(),
                    title = reminder.title,
                    message = reminder.message.ifBlank { "Scheduled ClearSpend reminder is due." }
                )
            }
        }

        if (prefs.notificationsEnabled && prefs.budgetAlertsEnabled) {
            val snapshot = repository.getFullSnapshot()
            for (budget in snapshot.budgets.filter { it.isActive }) {
                val progress = AccountingEngine.calculateBudgetProgress(budget, snapshot.expenses)
                if (progress.triggeredThresholds.isNotEmpty()) {
                    val highest = progress.triggeredThresholds.max()
                    NotificationHelper.postNotification(
                        context = applicationContext,
                        channelId = NotificationHelper.CHANNEL_BUDGETS,
                        id = (3000 + budget.id).toInt(),
                        title = "Budget Alert: ${budget.name} ($highest%)",
                        message = "Spent ${MoneyUtils.formatPaise(progress.spentPaise, prefs.currencyCode)} of ${MoneyUtils.formatPaise(budget.limitPaise, prefs.currencyCode)}."
                    )
                }
            }
        }

        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "clearspend_periodic_sync"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<RecurringAndReminderWorker>(6, TimeUnit.HOURS).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
