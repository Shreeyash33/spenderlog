package com.example.budgetwidget.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.example.budgetwidget.R
import kotlin.math.ceil
import kotlin.math.roundToInt

internal fun dpToPx(context: Context, dp: Float): Int =
    (dp * context.resources.displayMetrics.density).roundToInt()

internal fun spToPx(context: Context, sp: Float): Int =
    (sp * context.resources.displayMetrics.scaledDensity).roundToInt()

internal fun widgetWidthDp(manager: AppWidgetManager, appWidgetId: Int): Int {
    return manager.getAppWidgetOptions(appWidgetId)
        .getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
}

internal fun widgetHeightDp(manager: AppWidgetManager, appWidgetId: Int): Int {
    return manager.getAppWidgetOptions(appWidgetId)
        .getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
}

internal fun widgetSizePx(
    context: Context,
    manager: AppWidgetManager,
    appWidgetId: Int
): Pair<Int, Int> {
    val widthDp = widgetWidthDp(manager, appWidgetId).takeIf { it > 0 } ?: 250
    val heightDp = widgetHeightDp(manager, appWidgetId).takeIf { it > 0 } ?: 70
    return dpToPx(context, widthDp.toFloat()) to dpToPx(context, heightDp.toFloat())
}

/**
 * Space actually available for buttons, derived from the size the launcher reports for this widget.
 *
 * The reported width/height are only a lower bound (a launcher reports `70 * cells - 30` dp, so a
 * single-cell widget claims just 40dp while the real frame is typically ~100dp). Subtracting the
 * fixed padding from such a small number collapses the content box to nothing, which used to make
 * every width/height combination look impossible. Keeping a floor of 60% of the width and 30% of
 * the height guarantees the planner always has a usable canvas.
 */
internal fun contentBoxPx(context: Context, sizePx: Pair<Int, Int>): Pair<Int, Int> {
    val paddingPx = dpToPx(context, 20f)
    val titleBlockPx = dpToPx(context, 26f)
    val width = (sizePx.first - 2 * paddingPx).coerceAtLeast(sizePx.first * 3 / 5)
    val height = (sizePx.second - 2 * paddingPx - titleBlockPx).coerceAtLeast(sizePx.second * 3 / 10)
    return width.coerceAtLeast(1) to height.coerceAtLeast(1)
}

internal data class ButtonPlan(
    val rows: Int,
    val cols: Int,
    val widthPx: Int,
    val heightPx: Int
)

internal data class ButtonSpec(
    val label: String,
    val enabled: Boolean,
    val pendingIntent: PendingIntent?
)

/**
 * Chooses a grid (rows x cols) of equally sized buttons for the widget's current shape.
 *
 * Every possible grid from 1 row up to `maxRows` is scored by the area of the largest button that
 * fits a cell while keeping the 1:0.5 width:height target, and the largest is picked. Because a
 * cell gets wider as `cols` drops and taller as `rows` drops, this makes the layout follow the
 * widget's aspect: a tall narrow widget stacks its buttons vertically (cols = 1), a wide short one
 * lays them out in a single row. Plans whose buttons would be too short to tap are used only when
 * nothing else is available.
 */
internal fun planButtons(
    count: Int,
    contentWidthPx: Int,
    contentHeightPx: Int,
    gapPx: Int,
    maxRows: Int
): ButtonPlan {
    val width = contentWidthPx.coerceAtLeast(1)
    val height = contentHeightPx.coerceAtLeast(1)
    if (count <= 0) {
        return ButtonPlan(1, 1, width, (width / 2).coerceAtLeast(1))
    }
    val rowLimit = minOf(count, maxRows).coerceAtLeast(1)
    var bestFit: ButtonPlan? = null
    var bestFitScore = -1L
    var bestAny: ButtonPlan? = null
    var bestAnyScore = -1L
    for (rows in 1..rowLimit) {
        val cols = ceil(count.toDouble() / rows).toInt()
        if (cols <= 0 || cols * rows < count) continue
        val usableWidth = width - gapPx * (cols - 1)
        val usableHeight = height - gapPx * (rows - 1)
        val cellWidth = (usableWidth / cols).coerceAtLeast(1)
        val cellHeight = (usableHeight / rows).coerceAtLeast(1)
        val buttonWidth = minOf(cellWidth, cellHeight * 2).coerceAtLeast(1)
        val buttonHeight = (buttonWidth / 2).coerceAtLeast(1)
        val plan = ButtonPlan(rows, cols, buttonWidth, buttonHeight)
        val score = buttonWidth.toLong() * buttonHeight
        if (score > bestAnyScore) {
            bestAnyScore = score
            bestAny = plan
        }
        if (buttonHeight <= cellHeight && score > bestFitScore) {
            bestFitScore = score
            bestFit = plan
        }
    }
    return bestFit ?: bestAny ?: ButtonPlan(1, count, width, (width / 2).coerceAtLeast(1))
}

internal fun fitTextSizePx(
    text: String,
    availableWidthPx: Int,
    availableHeightPx: Int,
    charWidthFactor: Float,
    minPx: Int,
    maxPx: Int
): Int {
    val length = text.length.coerceAtLeast(1)
    val byWidth = availableWidthPx / (charWidthFactor * length)
    val byHeight = availableHeightPx * 0.5f
    return minOf(byWidth, byHeight).roundToInt().coerceIn(minPx, maxPx)
}

internal fun populateButtonWidget(
    context: Context,
    views: RemoteViews,
    rowIds: List<Int>,
    specs: List<ButtonSpec>,
    sizePx: Pair<Int, Int>
) {
    rowIds.forEach {
        views.removeAllViews(it)
        views.setViewVisibility(it, View.GONE)
    }
    if (specs.isEmpty()) return

    val gapPx = dpToPx(context, 4f)
    val (contentWidth, contentHeight) = contentBoxPx(context, sizePx)

    val plan = planButtons(specs.size, contentWidth, contentHeight, gapPx, rowIds.size)
    val base = specs.size / plan.rows
    val extra = specs.size % plan.rows
    val rowSlots = IntArray(plan.rows) { base + if (it < extra) 1 else 0 }

    val buttonPaddingPx = dpToPx(context, 4f)
    val innerWidth = (plan.widthPx - 2 * buttonPaddingPx).coerceAtLeast(1)
    val minTextPx = spToPx(context, 9f)
    val maxTextPx = spToPx(context, 26f)

    var index = 0
    for (row in 0 until minOf(plan.rows, rowIds.size)) {
        val rowId = rowIds[row]
        views.setViewVisibility(rowId, View.VISIBLE)
        val slots = rowSlots[row]
        repeat(slots) {
            val spec = specs[index]
            val item = RemoteViews(context.packageName, R.layout.widget_preset_item)
            item.setTextViewText(R.id.widget_preset_text, spec.label)
            val textSizePx = fitTextSizePx(
                spec.label,
                innerWidth,
                plan.heightPx,
                0.62f,
                minTextPx,
                maxTextPx
            )
            item.setTextViewTextSize(
                R.id.widget_preset_text,
                TypedValue.COMPLEX_UNIT_PX,
                textSizePx.toFloat()
            )
            val textHeightPx = (textSizePx * 1.2f).roundToInt()
            val verticalPadding = ((plan.heightPx - textHeightPx) / 2).coerceAtLeast(0)
            item.setViewPadding(
                R.id.widget_preset_text,
                buttonPaddingPx,
                verticalPadding,
                buttonPaddingPx,
                verticalPadding
            )
            item.setOnClickPendingIntent(R.id.widget_preset_text, spec.pendingIntent)
            views.addView(rowId, item)
            index++
        }
        repeat(plan.cols - slots) {
            views.addView(rowId, RemoteViews(context.packageName, R.layout.widget_button_spacer))
        }
    }
}
