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

class PaletteWidgetReceiver : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val data = gatherWidgetData(context)
                refreshPaletteWidgets(context, appWidgetManager, data)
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
                refreshPaletteWidgets(context, appWidgetManager, data)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

internal fun refreshPaletteWidgets(
    context: Context,
    manager: AppWidgetManager,
    data: WidgetData
) {
    val views = buildPaletteWidget(context, data)
    for (id in widgetIdsFor(context, manager, PaletteWidgetReceiver::class.java)) {
        manager.updateAppWidget(id, views)
    }
}

private fun buildPaletteWidget(context: Context, data: WidgetData): RemoteViews {
    val views = RemoteViews(context.packageName, R.layout.palette_widget)
    val intent = Intent(context, ColorPickerActivity::class.java)
    val pendingIntent = PendingIntent.getActivity(
        context,
        PALETTE_REQUEST_CODE,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    views.setOnClickPendingIntent(R.id.widget_palette_root, pendingIntent)
    if (data.settings.widgetTheme == "monochrome wireframe") {
        views.setInt(R.id.widget_palette_root, "setBackgroundResource", R.drawable.widget_wireframe_border_bg)
        views.setViewVisibility(R.id.widget_bg_overlay, View.VISIBLE)
        views.setInt(R.id.widget_bg_overlay, "setColorFilter", widgetCustomColorArgb(context, data.settings) ?: wireframeBgColor(context))
    } else {
        views.setInt(R.id.widget_palette_root, "setBackgroundResource", R.drawable.widget_card_bg)
        views.setViewVisibility(R.id.widget_bg_overlay, View.GONE)
        applyWidgetBackground(views, widgetCustomColorArgb(context, data.settings))
    }
    return views
}

private const val PALETTE_REQUEST_CODE = 6100
