package com.example.budgetwidget.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle
import android.util.TypedValue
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
import kotlin.math.roundToInt

class AnalyticsWidgetReceiver : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                refreshAllWidgets(context)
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
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                refreshAllWidgets(context)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

internal suspend fun refreshAnalyticsWidgets(
    context: Context,
    manager: AppWidgetManager,
    data: WidgetData
) {
    for (id in widgetIdsFor(context, manager, AnalyticsWidgetReceiver::class.java)) {
        manager.updateAppWidget(id, buildAnalyticsWidget(context, manager, data, id))
    }
}

private suspend fun buildAnalyticsWidget(
    context: Context,
    manager: AppWidgetManager,
    data: WidgetData,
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
    val spent = getAppContainer(context).transactionDao.sumBetween(start, dayEndMillis(0))
    val left = budget - spent
    val symbol = settings.currencySymbol
    val wide = widgetWidthDp(manager, appWidgetId) >= 220
    val veryNarrow = widgetWidthDp(manager, appWidgetId) in 1 until 110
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
    if (left < 0) {
        views.setTextColor(R.id.widget_line_c, palette.over)
    }

    val heightDp = widgetHeightDp(manager, appWidgetId).takeIf { it > 0 } ?: 190
    val widthDp = widgetWidthDp(manager, appWidgetId).takeIf { it > 0 } ?: 76
    val density = context.resources.displayMetrics.density
    val contentWidthPx = ((widthDp - 40) * density).toInt().coerceAtLeast(1)
    val contentHeightPx = ((heightDp - 40) * density).toInt().coerceAtLeast(1)
    val minTextPx = spToPx(context, 9f)
    val maxTextPx = spToPx(context, 34f)
    val marginsPx = dpToPx(context, 2f) * 2

    val widthFit = listOf(lineA, lineB, lineC).minOf {
        fitTextSizePx(it, contentWidthPx * 2, Int.MAX_VALUE, 0.62f, minTextPx, maxTextPx)
    }
    val heightFit = ((contentHeightPx - marginsPx) / (1.2f * (1.25f + 2f))).toInt()
    val baseSize = widthFit.coerceAtMost(heightFit).coerceIn(minTextPx, maxTextPx)
    val labelSize = (baseSize * 1.25f).roundToInt().coerceAtMost(maxTextPx)

    views.setTextViewTextSize(
        R.id.widget_line_a, TypedValue.COMPLEX_UNIT_PX, labelSize.toFloat()
    )
    views.setTextViewTextSize(
        R.id.widget_line_b, TypedValue.COMPLEX_UNIT_PX, baseSize.toFloat()
    )
    views.setTextViewTextSize(
        R.id.widget_line_c, TypedValue.COMPLEX_UNIT_PX, baseSize.toFloat()
    )
    applyWidgetBackground(views, widgetCustomColorArgb(context, settings))
    return views
}
