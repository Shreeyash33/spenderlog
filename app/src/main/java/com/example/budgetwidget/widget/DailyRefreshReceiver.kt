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
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val container = AppContainer.getInstance(context)
                val months = container.settingsRepository.retentionMonths.first()
                RetentionPolicy.pruneExpired(
                    container.transactionDao,
                    container.savingsDao,
                    months
                )
                refreshAllWidgets(context)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
