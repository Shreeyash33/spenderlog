package com.ark.spenderlog

import android.app.Application
import android.util.Log
import com.ark.spenderlog.data.RetentionPolicy
import com.ark.spenderlog.widget.DailyRefreshScheduler
import com.ark.spenderlog.widget.TrackingReminderScheduler
import com.ark.spenderlog.widget.reconcileMissedPeriodSavings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class SpenderLogApplication : Application() {
    val appContainer: AppContainer by lazy { AppContainer(this) }
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        DailyRefreshScheduler.schedule(this)
        appScope.launch {
            try {
                val container = AppContainer.getInstance(this@SpenderLogApplication)
                container.database
                val months = container.settingsRepository.retentionMonths.first()
                RetentionPolicy.pruneExpired(
                    container.database,
                    container.transactionDao,
                    container.savingsDao,
                    months
                )
                reconcileMissedPeriodSavings(container)
                val reminderEnabled = container.settingsRepository.reminderEnabled.first()
                if (reminderEnabled) {
                    TrackingReminderScheduler.schedule(
                        this@SpenderLogApplication,
                        container.settingsRepository.reminderHour.first(),
                        container.settingsRepository.reminderMinute.first()
                    )
                } else {
                    TrackingReminderScheduler.cancel(this@SpenderLogApplication)
                }
                container.settingsRepository.observeSettings().first()
            } catch (e: Exception) {
                Log.e(
                    "SpenderLogApplication",
                    "Startup maintenance failed; prune and savings generation will retry on next start",
                    e
                )
            }
        }
    }
}

