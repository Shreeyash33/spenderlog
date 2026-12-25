package com.example.budgetwidget.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.budgetwidget.AppContainer
import com.example.budgetwidget.data.BudgetPeriodEntity
import com.example.budgetwidget.data.RetentionPolicy
import com.example.budgetwidget.data.SavingsEntity
import com.example.budgetwidget.util.dayEndMillis
import com.example.budgetwidget.util.dayStartMillis
import com.example.budgetwidget.util.isBudgetPeriodEnd
import com.example.budgetwidget.util.periodBudget
import com.example.budgetwidget.util.periodStartMillis
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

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
                generatePeriodSavings(container)
                refreshAllWidgets(appContext)
            } finally {
                pendingResult.finish()
            }
        }
    }

    /**
     * If yesterday was the end of a budget period, auto-generate a savings record
     * equal to budget minus expenses for that period. Only creates one if none exists yet.
     */
    private suspend fun generatePeriodSavings(container: AppContainer) {
        val zone = ZoneId.systemDefault()
        val now = Instant.now().atZone(zone).toLocalDate()
        val yesterday = now.minusDays(1)

        val settings = container.settingsRepository.observeSettings().first()
        val mode = com.example.budgetwidget.data.BudgetMode.fromString(settings.budgetMode)

        // Check if yesterday was the end of a budget period
        if (!isBudgetPeriodEnd(mode, yesterday)) return

        // Calculate period start and end
        val periodStart = when (mode) {
            com.example.budgetwidget.data.BudgetMode.DAILY -> yesterday
            com.example.budgetwidget.data.BudgetMode.WEEKLY -> yesterday.with(TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))
            com.example.budgetwidget.data.BudgetMode.MONTHLY -> yesterday.withDayOfMonth(1)
        }

        val periodEnd = when (mode) {
            com.example.budgetwidget.data.BudgetMode.DAILY -> yesterday
            com.example.budgetwidget.data.BudgetMode.WEEKLY -> yesterday.with(TemporalAdjusters.nextOrSame(java.time.DayOfWeek.SUNDAY))
            com.example.budgetwidget.data.BudgetMode.MONTHLY -> yesterday.withDayOfMonth(yesterday.lengthOfMonth())
        }

        val startMillis = periodStart.atStartOfDay(zone).toInstant().toEpochMilli()
        val endMillis = periodEnd.atStartOfDay(zone).plusDays(1).toInstant().toEpochMilli() - 1

        // Get the effective budget for this period, honouring daily overrides and no-budget days.
        val override = container.settingsRepository.dayBudgetOverride.first()
        val budget = com.example.budgetwidget.util.periodBudget(settings, override, startMillis)

        // Store budget period record if not already present
        val existingBudget = container.budgetPeriodDao.getByPeriod(startMillis, mode.name)
        if (existingBudget == null) {
            container.budgetPeriodDao.insert(
                BudgetPeriodEntity(
                    amount = budget,
                    periodStart = startMillis,
                    periodType = mode.name
                )
            )
        }

        // Get expenses for this period
        val expenses = container.transactionDao.sumBetween(startMillis, endMillis)

        val savingsAmount = budget - expenses

        // Only create if no savings record already exists for this period end
        val savingsEndOfDay = periodEnd.atStartOfDay(zone).plusDays(1).toInstant().toEpochMilli() - 1
        val existingSavings = container.savingsDao.getBetween(savingsEndOfDay, savingsEndOfDay)
        if (existingSavings.isNotEmpty()) return

        container.savingsDao.insert(
            SavingsEntity(amount = savingsAmount, timestamp = savingsEndOfDay)
        )
    }
}
