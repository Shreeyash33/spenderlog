package com.example.budgetwidget.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.example.budgetwidget.R
import com.example.budgetwidget.data.BudgetMode
import com.example.budgetwidget.getAppContainer
import com.example.budgetwidget.util.dayBudget
import com.example.budgetwidget.util.dayEndMillis
import com.example.budgetwidget.util.dayStartMillis
import com.example.budgetwidget.util.formatMoney
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId

class AnalyticsWidgetReceiver : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val data = gatherWidgetData(context)
                refreshAnalyticsWidgets(context, appWidgetManager, data)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        // Persist synchronously: the refresh below re-reads options on a background thread.
        appWidgetManager.updateAppWidgetOptions(appWidgetId, newOptions)
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val data = gatherWidgetData(context)
                refreshAnalyticsWidgets(context, appWidgetManager, data)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

internal suspend fun refreshAnalyticsWidgets(
    context: Context,
    manager: AppWidgetManager,
    data: WidgetData,
    spentToday: Double = data.spentToday
) {
    for (id in widgetIdsFor(context, manager, AnalyticsWidgetReceiver::class.java)) {
        manager.updateAppWidget(id, buildAnalyticsWidget(context, manager, data, spentToday, id))
    }
}

private suspend fun buildAnalyticsWidget(
    context: Context,
    manager: AppWidgetManager,
    data: WidgetData,
    spentToday: Double,
    appWidgetId: Int
): RemoteViews {
    val settings = data.settings
    val mode = BudgetMode.fromString(settings.budgetMode)
    val today = LocalDate.now()
    val zone = ZoneId.systemDefault()
    val start: Long
    val budget: Double
    when (mode) {
        BudgetMode.DAILY -> {
            start = dayStartMillis(0)
            budget = dayBudget(settings, dayStartMillis(0), data.dayOverride, settings.installedAt)
        }
        BudgetMode.WEEKLY -> {
            start = today.with(DayOfWeek.MONDAY).atStartOfDay(zone).toInstant().toEpochMilli()
            budget = settings.budgetLimit
        }
        BudgetMode.MONTHLY -> {
            start = today.withDayOfMonth(1).atStartOfDay(zone).toInstant().toEpochMilli()
            budget = settings.budgetLimit
        }
    }
    val spent = if (mode == BudgetMode.DAILY) spentToday else getAppContainer(context).transactionDao.sumBetween(start, dayEndMillis(0, data.useDST))
    val savingsAmount = when (settings.savingsMode) {
        "DEDUCT" -> settings.savingsAmount.coerceAtLeast(0.0)
        else -> 0.0
    }
    val left = budget - spent - savingsAmount
    val symbol = settings.currencySymbol
    val (widthDp, heightDp) = widgetSizeDp(manager, appWidgetId, ANALYTICS_FALLBACK_DP)
    // Thresholds span wide (4-column) and narrow (2-column) grids across 40..70dp cells instead of
    // being calibrated to a single launcher grid.
    val wide = widthDp >= 200
    val veryNarrow = widthDp < 120
    val periodLong = when (mode) {
        BudgetMode.DAILY -> "today"
        BudgetMode.WEEKLY -> "this week"
        BudgetMode.MONTHLY -> "this month"
    }
    val lineA = when {
        wide -> "$periodLong's budget : $symbol ${formatMoney(budget)}"
        veryNarrow -> "B $symbol ${formatMoney(budget)}"
        else -> "Budget $symbol ${formatMoney(budget)}"
    }
    val lineB = when {
        wide -> "total spent $periodLong : $symbol ${formatMoney(spent)}"
        veryNarrow -> "S $symbol ${formatMoney(spent)}"
        else -> "Spent $symbol ${formatMoney(spent)}"
    }
    val lineC = when {
        wide -> "remaining budget : $symbol ${formatMoney(left)}"
        veryNarrow -> "L $symbol ${formatMoney(left)}"
        else -> "Left $symbol ${formatMoney(left)}"
    }
    val palette = widgetPalette(context)
    val views = RemoteViews(context.packageName, R.layout.analytics_widget)
    views.setTextViewText(R.id.widget_line_a, lineA)
    views.setTextViewText(R.id.widget_line_b, lineB)
    views.setTextViewText(R.id.widget_line_c, lineC)

    val contentWidthDp = (widthDp - 40).coerceAtLeast(1).toFloat()
    val contentHeightDp = (heightDp - 40).coerceAtLeast(1).toFloat()

    val widthFit = listOf(lineA, lineB, lineC).minOf {
        fitTextSizeSp(
            it,
            contentWidthDp,
            Float.MAX_VALUE,
            TEXT_CHAR_WIDTH_FACTOR,
            ANALYTICS_MIN_TEXT_SP,
            ANALYTICS_MAX_TEXT_SP
        )
    }
    val heightFit = (contentHeightDp - 4f) / (1.2f * (1.25f + 2f))
    val baseSize = widthFit.coerceAtMost(heightFit)
        .coerceIn(ANALYTICS_MIN_TEXT_SP, ANALYTICS_MAX_TEXT_SP)
    val labelSize = (baseSize * 1.25f).coerceAtMost(ANALYTICS_MAX_TEXT_SP)

    views.setTextViewTextSize(R.id.widget_line_a, TypedValue.COMPLEX_UNIT_SP, labelSize)
    views.setTextViewTextSize(R.id.widget_line_b, TypedValue.COMPLEX_UNIT_SP, baseSize)
    views.setTextViewTextSize(R.id.widget_line_c, TypedValue.COMPLEX_UNIT_SP, baseSize)
    val isWireframe = data.settings.widgetTheme == "monochrome wireframe"
    val defaultTextColor = if (isWireframe) wireframeTextColor(context) else context.getColor(R.color.widget_on_surface)
    val redColor = context.getColor(R.color.analytics_red)
    val greenColor = context.getColor(R.color.analytics_green)
    if (isWireframe) {
        applyWireframeBackground(views, R.id.widget_root, widgetCustomColorArgb(context, data.settings))
        views.setTextColor(R.id.widget_line_a, wireframeTextColor(context))
    } else {
        views.setInt(R.id.widget_root, "setBackgroundResource", R.drawable.widget_card_bg)
        applyWidgetBackground(views, widgetCustomColorArgb(context, settings))
        views.setTextColor(R.id.widget_line_a, context.getColor(R.color.widget_on_surface))
    }
    views.setTextColor(R.id.widget_line_b, if (spent > 0) redColor else defaultTextColor)
    views.setTextColor(R.id.widget_line_c, if (left < 0) redColor else if (left > 0) greenColor else defaultTextColor)
    return views
}
