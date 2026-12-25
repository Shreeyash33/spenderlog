package com.example.budgetwidget.widget

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.example.budgetwidget.AppContainer
import com.example.budgetwidget.MainActivity
import com.example.budgetwidget.R
import com.example.budgetwidget.data.BudgetMode
import com.example.budgetwidget.util.dayEndMillisForDate
import com.example.budgetwidget.util.formatMoney
import com.example.budgetwidget.util.isBudgetPeriodEnd
import com.example.budgetwidget.util.periodBudget
import com.example.budgetwidget.util.periodStartMillis
import com.example.budgetwidget.util.shouldRemind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class TrackingReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val container = AppContainer.getInstance(appContext)
                val settings = container.settingsRepository.observeSettings().first()
                if (!settings.reminderEnabled) {
                    TrackingReminderScheduler.cancel(appContext)
                    return@launch
                }

                TrackingReminderScheduler.schedule(context)

                val manager = appContext.getSystemService(NotificationManager::class.java)
                if (!canPost(appContext, manager)) return@launch

                val now = System.currentTimeMillis()
                val zone = ZoneId.systemDefault()
                val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
                val mode = BudgetMode.fromString(settings.budgetMode)
                if (!isBudgetPeriodEnd(mode, today)) return@launch

                val periodStart = periodStartMillis(mode.name, now)
                if (container.settingsRepository.lastReminderPeriod.first() == periodStart) return@launch

                val override = container.settingsRepository.dayBudgetOverride.first()
                val budget = periodBudget(settings, override, now)
                val logged = container.transactionDao.countBetween(periodStart, dayEndMillisForDate(today))
                if (!shouldRemind(isPeriodEnd = true, budget = budget, loggedCount = logged)) return@launch

                createChannel(manager)
                manager.notify(NOTIFICATION_ID, buildNotification(appContext, settings, mode, budget))
                container.settingsRepository.setLastReminderPeriod(periodStart)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun canPost(context: Context, manager: NotificationManager): Boolean {
        if (!manager.areNotificationsEnabled()) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = manager.getNotificationChannel(CHANNEL_ID)
            if (channel != null && channel.importance == NotificationManager.IMPORTANCE_NONE) return false
        }
        return true
    }

    private fun createChannel(manager: NotificationManager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Tracking reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Reminders when a budget period ends with nothing logged"
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(
        context: Context,
        settings: com.example.budgetwidget.data.Settings,
        mode: BudgetMode,
        budget: Double
    ): Notification {
        val period = when (mode) {
            BudgetMode.DAILY -> "today"
            BudgetMode.WEEKLY -> "this week"
            BudgetMode.MONTHLY -> "this month"
        }
        val title = when (mode) {
            BudgetMode.DAILY -> "Nothing logged today"
            BudgetMode.WEEKLY -> "Nothing logged this week"
            BudgetMode.MONTHLY -> "Nothing logged this month"
        }
        val amount = settings.currencySymbol.ifEmpty { "\u0930\u0941" } + formatMoney(budget)
        val body = "Your budget for $period was $amount and nothing was logged. " +
            "Did you forget to log your spending, or did you mean to set the budget to 0? " +
            "If you spent nothing, setting the budget to 0 stops this reminder."

        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_tracking_reminder)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(Notification.BigTextStyle().bigText(body))
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .setCategory(Notification.CATEGORY_REMINDER)
            .build()
    }

    companion object {
        const val CHANNEL_ID = "tracking_reminder"
        private const val NOTIFICATION_ID = 2101
    }
}
