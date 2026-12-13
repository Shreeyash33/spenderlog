package com.example.budgetwidget.widget

import android.content.Context
import com.example.budgetwidget.data.DayBudgetOverride
import com.example.budgetwidget.data.Settings
import com.example.budgetwidget.getAppContainer
import com.example.budgetwidget.util.dayEndMillis
import com.example.budgetwidget.util.dayStartMillis
import kotlinx.coroutines.flow.first

internal data class WidgetData(
    val settings: Settings,
    val dayOverride: DayBudgetOverride?,
    val spentToday: Double,
    val useDST: Boolean
)

internal suspend fun gatherWidgetData(context: Context): WidgetData {
    val container = getAppContainer(context)
    val settings = container.settingsRepository.observeSettings().first()
    val dayOverride = container.settingsRepository.dayBudgetOverride.first()
    val spentToday = container.transactionDao.sumBetween(
        dayStartMillis(0), dayEndMillis(0, settings.useDST)
    )
    return WidgetData(settings, dayOverride, spentToday, settings.useDST)
}
