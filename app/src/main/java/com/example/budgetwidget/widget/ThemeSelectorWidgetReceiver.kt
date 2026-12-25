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
import com.example.budgetwidget.data.Settings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ThemeSelectorWidgetReceiver : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val data = gatherWidgetData(context)
                refreshThemeSelectorWidgets(context, appWidgetManager, data.settings.widgetTheme)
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
                refreshThemeSelectorWidgets(context, appWidgetManager, data.settings.widgetTheme)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_OPEN_THEME_SELECTOR) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val activityIntent = Intent(context, ThemeSelectorActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    }
                    context.startActivity(activityIntent)
                } finally {
                    pendingResult.finish()
                }
            }
            return
        }
        super.onReceive(context, intent)
    }
}

internal suspend fun refreshThemeSelectorWidgets(
    context: Context,
    manager: AppWidgetManager,
    settingsWidgetTheme: String
) {
    val data = gatherWidgetData(context)
    val views = buildThemeSelectorWidget(context, settingsWidgetTheme, data.settings)
    for (id in widgetIdsFor(context, manager, ThemeSelectorWidgetReceiver::class.java)) {
        manager.updateAppWidget(id, views)
    }
}

private fun buildThemeSelectorWidget(context: Context, widgetTheme: String, settings: Settings): RemoteViews {
    val views = RemoteViews(context.packageName, R.layout.theme_selector_widget)
    val intent = Intent(context, ThemeSelectorWidgetReceiver::class.java).apply {
        action = ACTION_OPEN_THEME_SELECTOR
    }
    val pendingIntent = PendingIntent.getBroadcast(
        context,
        THEME_SELECTOR_REQUEST_CODE,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    views.setOnClickPendingIntent(R.id.widget_theme_selector_root, pendingIntent)
    if (widgetTheme == "monochrome wireframe") {
        applyWireframeBackground(views, R.id.widget_theme_selector_root, widgetCustomColorArgb(context, settings))
    } else {
        views.setInt(R.id.widget_theme_selector_root, "setBackgroundResource", R.drawable.widget_card_bg)
        applyWidgetBackground(views, null)
    }
    return views
}

private const val ACTION_OPEN_THEME_SELECTOR = "com.example.budgetwidget.OPEN_THEME_SELECTOR"
private const val THEME_SELECTOR_REQUEST_CODE = 9100
