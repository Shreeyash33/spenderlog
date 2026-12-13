package com.example.budgetwidget.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.budgetwidget.R
import com.example.budgetwidget.getAppContainer
import com.example.budgetwidget.util.formatMoney
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock

class BudgetSetterWidgetReceiver : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                widgetOpMutex.withLock {
                    refreshAllWidgets(appContext)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle
    ) {
        // Persist synchronously: the refresh below re-reads options on a background thread.
        appWidgetManager.updateAppWidgetOptions(appWidgetId, newOptions)
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                widgetOpMutex.withLock {
                    refreshAllWidgets(appContext)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_BUDGET_SET) {
            val value = intent.getDoubleExtra(EXTRA_VALUE, -1.0).takeIf { it >= 0.0 }
                ?: intent.getStringExtra(EXTRA_VALUE)?.toDoubleOrNull()?.takeIf { it >= 0.0 }
                ?: intent.getFloatExtra(EXTRA_VALUE, -1f).takeIf { it >= 0.0 }?.toDouble()
            if (value != null) {
                val pendingResult = goAsync()
                val appContext = context.applicationContext
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        widgetOpMutex.withLock {
                            val container = getAppContainer(appContext)
                            if (container.settingsRepository.budgetControl.first() == "OVERRIDE") {
                                container.settingsRepository.setDayBudgetOverride(value)
                                refreshAllWidgets(appContext)
                            }
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("BudgetSetterWidget", "Failed to set budget override", e)
                    } finally {
                        pendingResult.finish()
                    }
                }
                return
            }
        }
        super.onReceive(context, intent)
    }
}

internal fun refreshBudgetSetterWidgets(
    context: Context,
    manager: AppWidgetManager,
    data: WidgetData
) {
    for (id in widgetIdsFor(context, manager, BudgetSetterWidgetReceiver::class.java)) {
        manager.updateAppWidget(id, buildBudgetSetterWidget(context, manager, data, id))
    }
}

private fun buildBudgetSetterWidget(
    context: Context,
    manager: AppWidgetManager,
    data: WidgetData,
    appWidgetId: Int
): RemoteViews {
    val views = RemoteViews(context.packageName, R.layout.budget_setter_widget)
    val enabled = data.settings.budgetControl == "OVERRIDE"
    val values = listOf(data.settings.budgetA, data.settings.budgetB, data.settings.budgetC)
    val rowIds = listOf(
        R.id.widget_budget_row,
        R.id.widget_budget_row_2,
        R.id.widget_budget_row_3
    )
    val specs = values.mapIndexed { index, value ->
        ButtonSpec(
            label = "${formatMoney(value)}",
            enabled = enabled,
            pendingIntent = if (enabled) budgetSetPendingIntent(
                context,
                value,
                BUDGET_REQUEST_BASE + index
            ) else null
        )
    }
    views.setTextViewText(
        R.id.widget_budget_title,
        "BUDGET SETTER (${data.settings.currencySymbol})"
    )
    val sizeDp = widgetSizeDp(manager, appWidgetId, BUDGET_SETTER_FALLBACK_DP)
    populateButtonWidget(
        context,
        views,
        rowIds,
        specs,
        sizeDp,
        data.settings.widgetButtonWidthDp to data.settings.widgetButtonHeightDp
    )
    applyWidgetBackground(views, widgetCustomColorArgb(context, data.settings))
    return views
}

private fun budgetSetPendingIntent(
    context: Context,
    value: Double,
    requestCode: Int
): PendingIntent {
    val intent = Intent(context, BudgetSetterWidgetReceiver::class.java).apply {
        action = ACTION_BUDGET_SET
        putExtra(EXTRA_VALUE, value)
    }
    return PendingIntent.getBroadcast(
        context,
        requestCode,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}

private const val BUDGET_REQUEST_BASE = 2100
