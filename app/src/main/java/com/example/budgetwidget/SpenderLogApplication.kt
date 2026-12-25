package com.example.budgetwidget

import android.app.Application
import com.example.budgetwidget.data.RetentionPolicy
import com.example.budgetwidget.widget.DailyRefreshScheduler
import com.example.budgetwidget.widget.TrackingReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class SpenderLogApplication : Application() {
    val appContainer: AppContainer by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        DailyRefreshScheduler.schedule(this)
        TrackingReminderScheduler.schedule(this)
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            val container = AppContainer.getInstance(this@SpenderLogApplication)
            container.database
            val months = container.settingsRepository.retentionMonths.first()
            RetentionPolicy.pruneExpired(
                container.database,
                container.transactionDao,
                container.savingsDao,
                months
            )
            container.settingsRepository.observeSettings().first()
        }
    }
}
