package com.example.budgetwidget.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.budgetwidget.AppContainer
import com.example.budgetwidget.data.RetentionPolicy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class DailyRefreshReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        // Re-arm the next midnight alarm so the daily refresh continues indefinitely.
        // Using FLAG_UPDATE_CURRENT with a fixed request code prevents duplicate alarms.
        DailyRefreshScheduler.schedule(context)
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val container = AppContainer.getInstance(appContext)
                val months = container.settingsRepository.retentionMonths.first()
                RetentionPolicy.pruneExpired(
                    container.transactionDao,
                    container.savingsDao,
                    months
                )
                refreshAllWidgets(appContext)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
