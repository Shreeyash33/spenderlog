package com.example.budgetwidget.widget

import android.content.Context
import android.content.res.Configuration
import android.view.View
import android.widget.RemoteViews
import com.example.budgetwidget.R
import com.example.budgetwidget.data.Settings

internal const val ACTION_OPEN_COLOR_PICKER = "com.example.budgetwidget.OPEN_COLOR_PICKER"

internal fun isNightMode(context: Context): Boolean {
    return (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
        Configuration.UI_MODE_NIGHT_YES
}

internal fun parseArgbOrNull(hex: String?): Int? {
    val s = hex?.trim()?.removePrefix("#") ?: return null
    if (s.isEmpty()) return null
    return try {
        when (s.length) {
            6 -> 0xFF000000.toInt() or s.toLong(16).toInt()
            8 -> s.toLong(16).toInt()
            else -> null
        }
    } catch (_: NumberFormatException) {
        null
    }
}

internal fun formatArgb(argb: Int): String = String.format("#%08X", argb)

internal fun widgetCustomColorArgb(context: Context, settings: Settings): Int? {
    val hex = if (isNightMode(context)) settings.widgetColorDark else settings.widgetColorLight
    return parseArgbOrNull(hex)
}

internal fun applyWidgetBackground(views: RemoteViews, color: Int?) {
    if (color == null) {
        views.setViewVisibility(R.id.widget_bg_overlay, View.GONE)
    } else {
        views.setInt(R.id.widget_bg_overlay, "setColorFilter", color)
        views.setViewVisibility(R.id.widget_bg_overlay, View.VISIBLE)
    }
}

internal fun applyWireframeBackground(views: RemoteViews, rootViewId: Int, color: Int?) {
    if (color == null) {
        views.setInt(rootViewId, "setBackgroundResource", R.drawable.widget_wireframe_bg)
        views.setViewVisibility(R.id.widget_bg_overlay, View.GONE)
    } else {
        views.setInt(rootViewId, "setBackgroundResource", R.drawable.widget_wireframe_border_bg)
        views.setInt(R.id.widget_bg_overlay, "setImageResource", R.drawable.widget_wireframe_color_bg)
        views.setInt(R.id.widget_bg_overlay, "setColorFilter", color)
        views.setViewVisibility(R.id.widget_bg_overlay, View.VISIBLE)
        views.setViewPadding(R.id.widget_bg_overlay, 2, 2, 2, 2)
    }
}
