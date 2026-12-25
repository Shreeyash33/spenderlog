package com.example.budgetwidget.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import com.example.budgetwidget.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class CustomAddWidgetReceiver : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val data = gatherWidgetData(context)
                refreshCustomAddWidgets(context, appWidgetManager, data)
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
                refreshCustomAddWidgets(context, appWidgetManager, data)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

internal fun refreshCustomAddWidgets(
    context: Context,
    manager: AppWidgetManager,
    data: WidgetData
) {
    for (id in widgetIdsFor(context, manager, CustomAddWidgetReceiver::class.java)) {
        manager.updateAppWidget(id, buildCustomAddWidget(context, manager, id, data))
    }
}

private fun buildCustomAddWidget(
    context: Context,
    manager: AppWidgetManager,
    appWidgetId: Int,
    data: WidgetData
): RemoteViews {
    val (w, h) = widgetSizeDp(manager, appWidgetId, CUSTOM_ADD_FALLBACK_DP)
    val layout = when {
        w >= 200 && h >= 60 -> R.layout.custom_add_widget_wide
        w >= 120 && h < 60 -> R.layout.custom_add_widget_2x1
        else -> R.layout.custom_add_widget
    }
    val views = RemoteViews(context.packageName, layout)
    val intent = Intent(context, QuickInputActivity::class.java)
    val pendingIntent = PendingIntent.getActivity(
        context,
        CUSTOM_ADD_REQUEST_CODE,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    views.setOnClickPendingIntent(R.id.widget_custom_add_root, pendingIntent)
    if (data.settings.widgetTheme == "monochrome wireframe") {
        applyWireframeBackground(views, R.id.widget_custom_add_root, widgetCustomColorArgb(context, data.settings))
        views.setTextColor(R.id.widget_custom_add_title, wireframeTextColor(context))
        views.setTextColor(R.id.widget_custom_add_action, wireframeTextColor(context))
    } else {
        views.setInt(R.id.widget_custom_add_root, "setBackgroundResource", R.drawable.widget_card_bg)
        applyWidgetBackground(views, widgetCustomColorArgb(context, data.settings))
        views.setTextColor(R.id.widget_custom_add_title, context.getColor(R.color.widget_muted))
        views.setTextColor(R.id.widget_custom_add_action, context.getColor(R.color.widget_on_surface))
    }
    return views
}

private const val CUSTOM_ADD_REQUEST_CODE = 5100
