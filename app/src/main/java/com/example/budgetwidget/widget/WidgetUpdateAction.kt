package com.example.budgetwidget.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Serializes widget write operations so rapid taps don't lose transactions. */
internal val widgetOpMutex = Mutex()

/** Serializes widget refreshes so overlapping requests never clobber one another. */
internal val widgetRefreshMutex = Mutex()

private var refreshing = false
private var pendingRefresh = false
private val refreshGate = Mutex()

fun updateWidget(context: Context) {
    CoroutineScope(Dispatchers.IO).launch {
        refreshAllWidgetsSafely(context.applicationContext)
    }
}

internal suspend fun refreshAllWidgetsSafely(context: Context) {
    refreshGate.withLock {
        if (refreshing) {
            pendingRefresh = true
            return@withLock
        }
        refreshing = true
    }
    try {
        do {
            widgetRefreshMutex.withLock {
                refreshAllWidgetsUnlocked(context)
            }
            val loopAgain = refreshGate.withLock {
                if (pendingRefresh) {
                    pendingRefresh = false
                    true
                } else {
                    refreshing = false
                    false
                }
            }
        } while (loopAgain)
    } catch (e: Exception) {
        refreshGate.withLock { refreshing = false }
        throw e
    }
}

internal suspend fun refreshAllWidgetsUnlocked(context: Context) {
    val data = gatherWidgetData(context)
    val manager = AppWidgetManager.getInstance(context)
    refreshRefreshWidgets(context, manager, data)
    refreshBudgetSetterWidgets(context, manager, data)
    refreshExpenseButtonsWidgets(context, manager, data)
    refreshAnalyticsWidgets(context, manager, data)
    refreshCustomAddWidgets(context, manager, data)
    refreshPaletteWidgets(context, manager, data)
    refreshButtonSizeWidgets(context, manager, data)
    refreshThemeSelectorWidgets(context, manager, data.settings.widgetTheme)
}

internal fun widgetIdsFor(
    context: Context,
    manager: AppWidgetManager,
    provider: Class<*>
): IntArray {
    return manager.getAppWidgetIds(ComponentName(context, provider))
}