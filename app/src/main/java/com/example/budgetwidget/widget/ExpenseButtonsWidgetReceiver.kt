package com.example.budgetwidget.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.util.Log
import android.view.View
import android.widget.RemoteViews
import com.example.budgetwidget.R
import com.example.budgetwidget.data.TransactionEntity
import com.example.budgetwidget.getAppContainer
import com.example.budgetwidget.util.formatMoney
import com.example.budgetwidget.util.parsePresetButtons
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock

class ExpenseButtonsWidgetReceiver : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                widgetOpMutex.withLock {
                    refreshAllWidgets(context.applicationContext)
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
        CoroutineScope(Dispatchers.IO).launch {
            try {
                widgetOpMutex.withLock {
                    refreshAllWidgets(context.applicationContext)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_PRESET_ADD) {
            val amount = intent.getDoubleExtra(EXTRA_AMOUNT, -1.0)
                .takeIf { it > 0.0 }
                ?: intent.getStringExtra(EXTRA_AMOUNT)?.toDoubleOrNull()?.takeIf { it > 0.0 }
                ?: intent.getFloatExtra(EXTRA_AMOUNT, -1f).takeIf { it > 0.0 }?.toDouble()
                ?: -1.0
            if (amount > 0.0) {
                val pendingResult = goAsync()
                val appContext = context.applicationContext
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        // Lock only for the quick DB insert, not the slow widget refresh.
                        // This keeps button taps responsive even when widgets are refreshing.
                        widgetOpMutex.withLock {
                            getAppContainer(appContext).transactionDao.insert(
                                TransactionEntity(
                                    amount = amount,
                                    timestamp = System.currentTimeMillis()
                                )
                            )
                        }
                        // Refresh widgets outside the lock so other taps aren't blocked.
                        refreshAllWidgets(appContext)
                    } catch (e: Exception) {
                        Log.e("ExpenseButtonsWidget", "Failed to insert preset transaction", e)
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

internal fun refreshExpenseButtonsWidgets(
    context: Context,
    manager: AppWidgetManager,
    data: WidgetData
) {
    for (id in widgetIdsFor(context, manager, ExpenseButtonsWidgetReceiver::class.java)) {
        manager.updateAppWidget(id, buildExpenseButtonsWidget(context, manager, data, id))
    }
}

private fun buildExpenseButtonsWidget(
    context: Context,
    manager: AppWidgetManager,
    data: WidgetData,
    appWidgetId: Int
): RemoteViews {
    val views = RemoteViews(context.packageName, R.layout.expense_buttons_widget)
    val presets = parsePresetButtons(data.settings.presets)
    views.setTextViewText(
        R.id.widget_expense_title,
        "EXPENSE BUTTONS (${data.settings.currencySymbol})"
    )
    val rowIds = listOf(
        R.id.widget_preset_row_1,
        R.id.widget_preset_row_2,
        R.id.widget_preset_row_3,
        R.id.widget_preset_row_4,
        R.id.widget_preset_row_5,
        R.id.widget_preset_row_6,
        R.id.widget_preset_row_7,
        R.id.widget_preset_row_8,
        R.id.widget_preset_row_9,
        R.id.widget_preset_row_10
    )
    if (presets.isEmpty()) {
        rowIds.forEach {
            views.removeAllViews(it)
            views.setViewVisibility(it, View.GONE)
        }
        views.setViewVisibility(R.id.widget_no_presets, View.VISIBLE)
        applyWidgetBackground(views, widgetCustomColorArgb(context, data.settings))
        return views
    }
    views.setViewVisibility(R.id.widget_no_presets, View.GONE)
    val specs = presets.mapIndexed { index, value ->
        ButtonSpec(
            label = formatMoney(value),
            enabled = value > 0.0,
            pendingIntent = if (value > 0.0) {
                presetAddPendingIntent(context, value, PRESET_REQUEST_BASE + index)
            } else {
                null
            }
        )
    }
    populateButtonWidget(
        context,
        views,
        rowIds,
        specs,
        widgetSizeDp(manager, appWidgetId, EXPENSE_BUTTONS_FALLBACK_DP),
        data.settings.widgetButtonWidthDp to data.settings.widgetButtonHeightDp
    )
    applyWidgetBackground(views, widgetCustomColorArgb(context, data.settings))
    return views
}

private fun presetAddPendingIntent(
    context: Context,
    amount: Double,
    requestCode: Int
): PendingIntent {
    val intent = Intent(context, ExpenseButtonsWidgetReceiver::class.java).apply {
        action = ACTION_PRESET_ADD
        putExtra(EXTRA_AMOUNT, amount)
    }
    return PendingIntent.getBroadcast(
        context,
        requestCode,
        intent,
        PendingIntent.FLAG_CANCEL_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}

private const val PRESET_REQUEST_BASE = 3100
