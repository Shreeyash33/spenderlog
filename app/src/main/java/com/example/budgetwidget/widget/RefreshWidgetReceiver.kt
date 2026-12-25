package com.example.budgetwidget.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.example.budgetwidget.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class RefreshWidgetReceiver : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val data = gatherWidgetData(context)
                refreshRefreshWidgets(context, appWidgetManager, data)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_REFRESH_ALL) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    refreshAllWidgetsSafely(context)
                } finally {
                    pendingResult.finish()
                }
            }
            return
        }
        super.onReceive(context, intent)
    }
}

internal fun refreshRefreshWidgets(
    context: Context,
    manager: AppWidgetManager,
    data: WidgetData
) {
    val views = buildRefreshWidget(context, data)
    for (id in widgetIdsFor(context, manager, RefreshWidgetReceiver::class.java)) {
        manager.updateAppWidget(id, views)
    }
}

private fun buildRefreshWidget(context: Context, data: WidgetData): RemoteViews {
    val views = RemoteViews(context.packageName, R.layout.refresh_widget)
    val intent = Intent(context, RefreshWidgetReceiver::class.java).apply {
        action = ACTION_REFRESH_ALL
    }
    val pendingIntent = PendingIntent.getBroadcast(
        context,
        REFRESH_REQUEST_CODE,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    views.setOnClickPendingIntent(R.id.widget_refresh_root, pendingIntent)
    if (data.settings.widgetTheme == "monochrome wireframe") {
        applyWireframeBackground(views, R.id.widget_refresh_root, widgetCustomColorArgb(context, data.settings))
        views.setInt(R.id.widget_refresh_icon, "setColorFilter", wireframeTextColor(context))
    } else {
        views.setInt(R.id.widget_refresh_root, "setBackgroundResource", R.drawable.widget_card_bg)
        applyWidgetBackground(views, widgetCustomColorArgb(context, data.settings))
        views.setInt(R.id.widget_refresh_icon, "setColorFilter", 0)
    }
    return views
}

private const val REFRESH_REQUEST_CODE = 1100
