package com.example.budgetwidget.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Serializes widget operations so rapid button taps don't lose transactions. */
internal val widgetOpMutex = Mutex()

fun updateWidget(context: Context) {
    CoroutineScope(Dispatchers.IO).launch {
        widgetOpMutex.withLock {
            refreshAllWidgets(context.applicationContext)
        }
    }
}

internal suspend fun refreshAllWidgets(context: Context) {
    val data = gatherWidgetData(context)
    val manager = AppWidgetManager.getInstance(context)
    refreshRefreshWidgets(context, manager, data)
    refreshBudgetSetterWidgets(context, manager, data)
    refreshExpenseButtonsWidgets(context, manager, data)
    refreshAnalyticsWidgets(context, manager, data)
    refreshCustomAddWidgets(context, manager, data)
    refreshPaletteWidgets(context, manager, data)
    refreshButtonSizeWidgets(context, manager, data)
}

internal fun widgetMinWidthDp(manager: AppWidgetManager, appWidgetId: Int): Int {
    val options = manager.getAppWidgetOptions(appWidgetId)
    return options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
}

internal fun widgetIdsFor(
    context: Context,
    manager: AppWidgetManager,
    provider: Class<*>
): IntArray {
    return manager.getAppWidgetIds(ComponentName(context, provider))
}
