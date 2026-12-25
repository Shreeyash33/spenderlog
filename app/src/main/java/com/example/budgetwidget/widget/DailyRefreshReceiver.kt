package com.example.budgetwidget.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.budgetwidget.AppContainer
import com.example.budgetwidget.data.RetentionPolicy
import com.example.budgetwidget.widget.reconcileMissedPeriodSavings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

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
                    container.database,
                    container.transactionDao,
                    container.savingsDao,
                    months
                )
                try {
                    reconcileMissedPeriodSavings(container)
                } catch (e: Exception) {
                    Log.e("DailyRefreshReceiver", "Missed-period savings generation failed", e)
                }
                refreshAllWidgetsSafely(appContext)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
