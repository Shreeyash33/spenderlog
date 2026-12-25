package com.example.budgetwidget.widget

import android.content.Context
import com.example.budgetwidget.data.DayBudgetOverride
import com.example.budgetwidget.data.Settings
import com.example.budgetwidget.getAppContainer
import com.example.budgetwidget.util.dayEndMillisForDate
import com.example.budgetwidget.util.dayStartMillis
import kotlinx.coroutines.flow.first
import java.time.LocalDate

internal data class WidgetData(
    val settings: Settings,
    val dayOverride: DayBudgetOverride?,
    val spentToday: Double
)

internal suspend fun gatherWidgetData(context: Context): WidgetData {
    val container = getAppContainer(context)
    val settings = container.settingsRepository.observeSettings().first()
    val dayOverride = container.settingsRepository.dayBudgetOverride.first()
    val spentToday = container.transactionDao.sumBetween(
        dayStartMillis(0), dayEndMillisForDate(LocalDate.now())
    )
    return WidgetData(settings, dayOverride, spentToday)
}
