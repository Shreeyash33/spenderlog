package com.example.budgetwidget.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.example.budgetwidget.R
import kotlin.math.ceil
import kotlin.math.roundToInt

internal const val BUTTON_GAP_DP = 4f
internal const val BUTTON_MIN_TEXT_SP = 9f
internal const val BUTTON_MAX_TEXT_SP = 26f
internal const val ANALYTICS_MIN_TEXT_SP = 9f
internal const val ANALYTICS_MAX_TEXT_SP = 34f
internal const val TEXT_CHAR_WIDTH_FACTOR = 0.62f

private const val BUTTON_PADDING_DP = 4f
private const val BUTTON_MARGIN_DP = 2f
private const val CONTENT_PADDING_DP = 20
private const val TITLE_BLOCK_DP = 26
private const val LINE_HEIGHT_FACTOR = 1.2f

/** Per-widget fallbacks, taken from each provider's declared size (used when options are absent). */
internal val EXPENSE_BUTTONS_FALLBACK_DP = 250 to 250
internal val BUDGET_SETTER_FALLBACK_DP = 250 to 110
internal val CUSTOM_ADD_FALLBACK_DP = 120 to 40
internal val ANALYTICS_FALLBACK_DP = 76 to 190
internal val DEFAULT_WIDGET_FALLBACK_DP = 250 to 70

private fun pxFromDp(dp: Float, density: Float): Int = (dp * density).roundToInt()

internal fun dpToPx(context: Context, dp: Float): Int =
    pxFromDp(dp, context.resources.displayMetrics.density)

/**
 * Pure effective-size helper. Launchers report a lower and an upper bound in dp; their midpoint is
 * a much better estimate of the real frame than the lower bound alone (which follows the old
 * `70 * cells - 30` calibration). OPTION_APPWIDGET_SIZES, when present, supplies an exact dp size.
 * Zero/negative inputs are treated as "unknown" so callers can apply a per-widget fallback.
 */
internal fun effectiveDp(minDp: Int, maxDp: Int, exactDp: Int = 0): Int {
    val exact = exactDp.takeIf { it > 0 }
    if (exact != null) return exact
    val min = minDp.takeIf { it > 0 }
    val max = maxDp.takeIf { it > 0 }
    if (min != null && max != null && max >= min) {
        return ((min.toLong() + max) / 2).toInt()
    }
    if (min != null) return min
    if (max != null) return max
    return 0
}

internal fun fallbackDp(value: Int, fallback: Int): Int = value.takeIf { it > 0 } ?: fallback

@Suppress("DEPRECATION")
private fun exactSizesDp(options: Bundle): List<Pair<Int, Int>> {
    val raw = options.getParcelableArray(AppWidgetManager.OPTION_APPWIDGET_SIZES) ?: return emptyList()
    return raw.mapNotNull { value ->
        (value as? SizeF)?.let { it.width.roundToInt() to it.height.roundToInt() }
            ?.takeIf { it.first > 0 && it.second > 0 }
    }
}

/** Effective width/height in dp for a launcher-provided options Bundle (0 means "unknown"). */
internal fun effectiveWidgetSizeDp(options: Bundle?): Pair<Int, Int> {
    if (options == null) return 0 to 0
    fun option(key: String) = options.getInt(key, 0)
    val minWidth = option(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
    val maxWidth = option(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH)
    val minHeight = option(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT)
    val maxHeight = option(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT)
    val targetWidth = effectiveDp(minWidth, maxWidth)
    val targetHeight = effectiveDp(minHeight, maxHeight)
    val exact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val candidates = exactSizesDp(options)
        if (targetWidth > 0 && targetHeight > 0) {
            candidates.minByOrNull { (w, h) ->
                val dx = (w - targetWidth).toLong()
                val dy = (h - targetHeight).toLong()
                dx * dx + dy * dy
            }
        } else {
            candidates.firstOrNull()
        }
    } else {
        null
    }
    val width = effectiveDp(minWidth, maxWidth, exact?.first ?: 0)
    val height = effectiveDp(minHeight, maxHeight, exact?.second ?: 0)
    return width to height
}

internal fun widgetSizeDp(
    manager: AppWidgetManager,
    appWidgetId: Int,
    fallback: Pair<Int, Int> = 0 to 0
): Pair<Int, Int> {
    val (width, height) = effectiveWidgetSizeDp(manager.getAppWidgetOptions(appWidgetId))
    return fallbackDp(width, fallback.first) to fallbackDp(height, fallback.second)
}

/** Kept for receivers that only need one axis; now reports the effective (min+max) dp size. */
internal fun widgetWidthDp(manager: AppWidgetManager, appWidgetId: Int): Int =
    effectiveWidgetSizeDp(manager.getAppWidgetOptions(appWidgetId)).first

internal fun widgetHeightDp(manager: AppWidgetManager, appWidgetId: Int): Int =
    effectiveWidgetSizeDp(manager.getAppWidgetOptions(appWidgetId)).second

internal fun widgetSizePx(
    context: Context,
    manager: AppWidgetManager,
    appWidgetId: Int,
    fallback: Pair<Int, Int> = DEFAULT_WIDGET_FALLBACK_DP
): Pair<Int, Int> {
    val (widthDp, heightDp) = widgetSizeDp(manager, appWidgetId, fallback)
    return dpToPx(context, widthDp.toFloat()) to dpToPx(context, heightDp.toFloat())
}

/**
 * Pure dp version of [contentBoxPx]. Keeps a floor for very small reported frames so the planner
 * always has a usable canvas instead of collapsing to a single pixel.
 */
internal fun contentBoxDp(sizeDp: Pair<Int, Int>): Pair<Int, Int> {
    val width = sizeDp.first.coerceAtLeast(1)
    val height = sizeDp.second.coerceAtLeast(1)
    val contentWidth = (width - 2 * CONTENT_PADDING_DP).coerceAtLeast(width * 3 / 5)
    val contentHeight =
        (height - 2 * CONTENT_PADDING_DP - TITLE_BLOCK_DP).coerceAtLeast(height * 3 / 10)
    return contentWidth.coerceAtLeast(1) to contentHeight.coerceAtLeast(1)
}

internal fun contentBoxPx(context: Context, sizePx: Pair<Int, Int>): Pair<Int, Int> {
    val density = context.resources.displayMetrics.density
    val (widthDp, heightDp) = contentBoxDp(
        (sizePx.first / density).roundToInt() to (sizePx.second / density).roundToInt()
    )
    return dpToPx(context, widthDp.toFloat()) to dpToPx(context, heightDp.toFloat())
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
 * Every candidate is scored by the area of the largest 2:1 button that fits its cell, so the old
 * aspect-driven choice is preserved (tall -> vertical stack, wide -> single row). The aspect is only
 * a SCORING preference now: [ButtonPlan.widthPx] is the real cell width, because
 * `widget_preset_item.xml` stretches each item to the row with `layout_weight=1`. Capping the
 * returned width by `cellHeight * 2` used to shrink both the text and the vertical padding whenever
 * a launcher reported a small height, even though the frame was much wider. [ButtonPlan.heightPx]
 * is the 2:1 height clipped to the cell so rows never overflow.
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
        val aspectWidth = minOf(cellWidth, cellHeight * 2).coerceAtLeast(1)
        val aspectHeight = (aspectWidth / 2).coerceAtLeast(1)
        val score = aspectWidth.toLong() * aspectHeight
        val plan = ButtonPlan(rows, cols, cellWidth, minOf(cellWidth / 2, cellHeight).coerceAtLeast(1))
        if (score > bestAnyScore) {
            bestAnyScore = score
            bestAny = plan
        }
        if (aspectHeight <= cellHeight && score > bestFitScore) {
            bestFitScore = score
            bestFit = plan
        }
    }
    return bestFit ?: bestAny ?: ButtonPlan(1, count, width, (width / 2).coerceAtLeast(1))
}

/**
 * Grid planner for a manually chosen button size. Unlike [planButtons], the requested width and
 * height are the target rather than a 2:1 aspect ratio. The planner still has to respect the real
 * widget frame, so among every grid that fits it picks the one whose cells are closest to — but
 * never comfortably smaller than — the requested size. Shortfalls are weighted much more heavily
 * than extra space because the original complaint was buttons that rendered too small.
 */
internal fun planButtonsWithManualSize(
    count: Int,
    contentWidthPx: Int,
    contentHeightPx: Int,
    gapPx: Int,
    maxRows: Int,
    desiredWidthPx: Int,
    desiredHeightPx: Int
): ButtonPlan {
    val width = contentWidthPx.coerceAtLeast(1)
    val height = contentHeightPx.coerceAtLeast(1)
    val desiredWidth = desiredWidthPx.coerceAtLeast(1)
    val desiredHeight = desiredHeightPx.coerceAtLeast(1)
    if (count <= 0) return ButtonPlan(1, 1, desiredWidth, desiredHeight)

    val rowLimit = minOf(count, maxRows).coerceAtLeast(1)
    var best: ButtonPlan? = null
    var bestScore = Long.MAX_VALUE
    for (cols in 1..count) {
        val rows = ceil(count.toDouble() / cols).toInt()
        if (rows > rowLimit) continue
        val usableWidth = width - gapPx * (cols - 1)
        val usableHeight = height - gapPx * (rows - 1)
        if (usableWidth <= 0 || usableHeight <= 0) continue
        val cellWidth = (usableWidth / cols).coerceAtLeast(1)
        val cellHeight = (usableHeight / rows).coerceAtLeast(1)
        val widthShortfall = maxOf(0, desiredWidth - cellWidth).toLong()
        val heightShortfall = maxOf(0, desiredHeight - cellHeight).toLong()
        val widthExtra = maxOf(0, cellWidth - desiredWidth).toLong()
        val heightExtra = maxOf(0, cellHeight - desiredHeight).toLong()
        val score = (widthShortfall + heightShortfall) * 1_000_000L + widthExtra + heightExtra
        if (score < bestScore) {
            bestScore = score
            best = ButtonPlan(rows, cols, cellWidth, cellHeight)
        }
    }
    return best ?: planButtons(count, width, height, gapPx, maxRows)
}

/** Pure sp text fit. Inputs are dp so the host (launcher) applies its own font scaling. */
internal fun fitTextSizeSp(
    text: String,
    availableWidthDp: Float,
    availableHeightDp: Float,
    charWidthFactor: Float,
    minSp: Float,
    maxSp: Float
): Float {
    val length = text.length.coerceAtLeast(1)
    val byWidth = availableWidthDp.coerceAtLeast(0f) / (charWidthFactor * length)
    val byHeight = availableHeightDp.coerceAtLeast(0f) * 0.5f
    return minOf(byWidth, byHeight).coerceIn(minSp, maxSp)
}

/** Pure helper shared by [populateButtonWidget] and the sizing tests. */
internal fun buttonTextSizeSp(label: String, plan: ButtonPlan, density: Float): Float {
    val safeDensity = density.takeIf { it > 0f } ?: 1f
    val horizontalInsetsPx = 2 * pxFromDp(BUTTON_PADDING_DP + BUTTON_MARGIN_DP, safeDensity)
    val innerWidthDp = ((plan.widthPx - horizontalInsetsPx) / safeDensity).coerceAtLeast(1f)
    val heightDp = (plan.heightPx / safeDensity).coerceAtLeast(1f)
    return fitTextSizeSp(
        label,
        innerWidthDp,
        heightDp,
        TEXT_CHAR_WIDTH_FACTOR,
        BUTTON_MIN_TEXT_SP,
        BUTTON_MAX_TEXT_SP
    )
}

/** Pure helper for the vertical padding written by [populateButtonWidget]. */
internal fun buttonVerticalPaddingPx(plan: ButtonPlan, textSizeSp: Float, density: Float): Int {
    val safeDensity = density.takeIf { it > 0f } ?: 1f
    val textHeightPx = (textSizeSp * safeDensity * LINE_HEIGHT_FACTOR).roundToInt()
    return ((plan.heightPx - textHeightPx) / 2).coerceAtLeast(0)
}

internal fun populateButtonWidget(
    context: Context,
    views: RemoteViews,
    rowIds: List<Int>,
    specs: List<ButtonSpec>,
    sizeDp: Pair<Int, Int>,
    manualButtonSizeDp: Pair<Int, Int>? = null
) {
    rowIds.forEach {
        views.removeAllViews(it)
        views.setViewVisibility(it, View.GONE)
    }
    if (specs.isEmpty()) return

    val density = context.resources.displayMetrics.density
    val sizePx = dpToPx(context, sizeDp.first.toFloat()) to dpToPx(context, sizeDp.second.toFloat())
    val gapPx = dpToPx(context, BUTTON_GAP_DP)
    val (contentWidth, contentHeight) = contentBoxPx(context, sizePx)

    val manual = manualButtonSizeDp?.takeIf { it.first > 0 && it.second > 0 }
    val plan = if (manual != null) {
        planButtonsWithManualSize(
            specs.size,
            contentWidth,
            contentHeight,
            gapPx,
            rowIds.size,
            dpToPx(context, manual.first.toFloat()),
            dpToPx(context, manual.second.toFloat())
        )
    } else {
        planButtons(specs.size, contentWidth, contentHeight, gapPx, rowIds.size)
    }
    val base = specs.size / plan.rows
    val extra = specs.size % plan.rows
    val rowSlots = IntArray(plan.rows) { base + if (it < extra) 1 else 0 }

    val buttonPaddingPx = dpToPx(context, BUTTON_PADDING_DP)

    var index = 0
    for (row in 0 until minOf(plan.rows, rowIds.size)) {
        val rowId = rowIds[row]
        views.setViewVisibility(rowId, View.VISIBLE)
        val slots = rowSlots[row]
        repeat(slots) {
            val spec = specs[index]
            val item = RemoteViews(context.packageName, R.layout.widget_preset_item)
            item.setTextViewText(R.id.widget_preset_text, spec.label)
            val textSizeSp = buttonTextSizeSp(spec.label, plan, density)
            item.setTextViewTextSize(
                R.id.widget_preset_text,
                TypedValue.COMPLEX_UNIT_SP,
                textSizeSp
            )
            val verticalPadding = buttonVerticalPaddingPx(plan, textSizeSp, density)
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
