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

class ButtonSizeWidgetReceiver : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val data = gatherWidgetData(context)
                refreshButtonSizeWidgets(context, appWidgetManager, data)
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
        appWidgetManager.updateAppWidgetOptions(appWidgetId, newOptions)
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val data = gatherWidgetData(context)
                refreshButtonSizeWidgets(context, appWidgetManager, data)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

internal fun refreshButtonSizeWidgets(
    context: Context,
    manager: AppWidgetManager,
    data: WidgetData
) {
    val views = buildButtonSizeWidget(context, data)
    for (id in widgetIdsFor(context, manager, ButtonSizeWidgetReceiver::class.java)) {
        manager.updateAppWidget(id, views)
    }
}

private fun buildButtonSizeWidget(context: Context, data: WidgetData): RemoteViews {
    val views = RemoteViews(context.packageName, R.layout.button_size_widget)
    val intent = Intent(context, ButtonSizeActivity::class.java)
    val pendingIntent = PendingIntent.getActivity(
        context,
        BUTTON_SIZE_REQUEST_CODE,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    views.setOnClickPendingIntent(R.id.widget_button_size_root, pendingIntent)
    if (data.settings.widgetTheme == "monochrome wireframe") {
        applyWireframeBackground(views, R.id.widget_button_size_root, widgetCustomColorArgb(context, data.settings))
    } else {
        views.setInt(R.id.widget_button_size_root, "setBackgroundResource", R.drawable.widget_card_bg)
        applyWidgetBackground(views, widgetCustomColorArgb(context, data.settings))
    }
    return views
}

private const val BUTTON_SIZE_REQUEST_CODE = 7100
