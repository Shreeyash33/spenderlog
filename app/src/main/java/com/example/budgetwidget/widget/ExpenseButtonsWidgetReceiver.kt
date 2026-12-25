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
                    refreshAllWidgetsSafely(context.applicationContext)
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
                    refreshAllWidgetsSafely(context.applicationContext)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent?.action
        if (action != null && action != AppWidgetManager.ACTION_APPWIDGET_UPDATE) {
            // Custom actions (ACTION_PRESET_ADD) are handled by InternalTransactionReceiver,
            // which is not exported and cannot be triggered by other apps.
            return
        }
        super.onReceive(context, intent)
    }
}

internal fun refreshExpenseButtonsWidgets(
    context: Context,
    manager: AppWidgetManager,
    data: WidgetData
) {
    for (id in widgetIdsFor(context, manager, ExpenseButtonsWidgetProvider::class.java)) {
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
        data.settings.widgetButtonWidthDp to data.settings.widgetButtonHeightDp,
        wireframe = data.settings.widgetTheme == "monochrome wireframe"
    )
    if (data.settings.widgetTheme == "monochrome wireframe") {
        applyWireframeBackground(views, R.id.widget_root, widgetCustomColorArgb(context, data.settings))
        views.setTextColor(R.id.widget_expense_title, wireframeTextColor(context))
        views.setTextColor(R.id.widget_no_presets, wireframeTextColor(context))
    } else {
        views.setInt(R.id.widget_root, "setBackgroundResource", R.drawable.widget_card_bg)
        applyWidgetBackground(views, widgetCustomColorArgb(context, data.settings))
        views.setTextColor(R.id.widget_expense_title, context.getColor(R.color.widget_on_surface))
        views.setTextColor(R.id.widget_no_presets, context.getColor(R.color.widget_muted))
    }
    return views
}

private fun presetAddPendingIntent(
    context: Context,
    amount: Double,
    requestCode: Int
): PendingIntent {
    val intent = Intent(context, InternalTransactionReceiver::class.java).apply {
        action = ACTION_PRESET_ADD
        putExtra(EXTRA_AMOUNT, amount)
    }
    return PendingIntent.getBroadcast(
        context,
        requestCode,
        intent,
        PendingIntent.FLAG_IMMUTABLE
    )
}

private const val PRESET_REQUEST_BASE = 3100