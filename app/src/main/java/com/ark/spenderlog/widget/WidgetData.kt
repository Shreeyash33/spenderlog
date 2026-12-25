package com.ark.spenderlog.widget

import android.content.Context
import com.ark.spenderlog.data.DayBudgetOverride
import com.ark.spenderlog.data.Settings
import com.ark.spenderlog.getAppContainer
import com.ark.spenderlog.util.dayEndMillisForDate
import com.ark.spenderlog.util.dayStartMillis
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

