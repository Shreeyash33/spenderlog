package com.example.budgetwidget.widget

import android.content.Context
import com.example.budgetwidget.R

const val ACTION_REFRESH_ALL = "com.example.budgetwidget.REFRESH_ALL"
const val ACTION_BUDGET_SET = "com.example.budgetwidget.BUDGET_SET"
const val ACTION_PRESET_ADD = "com.example.budgetwidget.PRESET_ADD"
const val EXTRA_AMOUNT = "amount"
const val EXTRA_VALUE = "value"

internal data class WidgetPalette(
    val surface: Int,
    val onSurface: Int,
    val muted: Int,
    val primary: Int,
    val onPrimary: Int,
    val over: Int
)

/**
 * Colours for anything a widget has to set at runtime (RemoteViews text colours cannot come from
 * the layout's theme once a value is dynamic).
 *
 * Read straight from `@color/widget_*` so there is exactly one source of truth: the light pane's
 * colours live in `values/colors.xml` and the dark pane's in `values-night/colors.xml`, and the
 * framework picks the right set for the process configuration. Resolving platform theme attributes
 * (`?android:attr/textColorPrimary`) was the old approach and it silently produced washed-out grey
 * text on the light theme, because the app's base theme is a light Material theme regardless of the
 * pane that is actually on screen.
 */
internal fun widgetPalette(context: Context): WidgetPalette {
    return WidgetPalette(
        surface = context.getColor(R.color.widget_surface),
        onSurface = context.getColor(R.color.widget_on_surface),
        muted = context.getColor(R.color.widget_muted),
        primary = context.getColor(R.color.widget_primary),
        onPrimary = context.getColor(R.color.widget_on_primary),
        over = context.getColor(R.color.widget_over)
    )
}

internal fun wireframePalette(context: Context): WidgetPalette {
    return WidgetPalette(
        surface = context.getColor(R.color.wireframe_bg),
        onSurface = context.getColor(R.color.wireframe_text),
        muted = context.getColor(R.color.wireframe_text),
        primary = context.getColor(R.color.wireframe_text),
        onPrimary = context.getColor(R.color.wireframe_text),
        over = context.getColor(R.color.wireframe_expense)
    )
}

internal fun wireframeTextColor(context: Context): Int = context.getColor(R.color.wireframe_text)
internal fun wireframeSavingsColor(context: Context): Int = context.getColor(R.color.wireframe_savings)
internal fun wireframeExpenseColor(context: Context): Int = context.getColor(R.color.wireframe_expense)
internal fun wireframeBgColor(context: Context): Int = context.getColor(R.color.wireframe_bg)
internal fun wireframeBorderColor(context: Context): Int = context.getColor(R.color.wireframe_border)
