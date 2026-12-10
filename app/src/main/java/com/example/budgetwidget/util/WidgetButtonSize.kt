package com.example.budgetwidget.util

/**
 * User-configurable size for the buttons inside the Expense buttons / Budget setter widgets.
 *
 * A pair of zeroes means "automatic" — the widget keeps deriving the button geometry from the
 * launcher-reported frame size. Any positive pair is a manual width/height in dp.
 */
object WidgetButtonSize {
    const val MIN_WIDTH_DP = 40
    const val MAX_WIDTH_DP = 220
    const val MIN_HEIGHT_DP = 20
    const val MAX_HEIGHT_DP = 140

    const val SUGGESTED_WIDTH_DP = 80
    const val SUGGESTED_HEIGHT_DP = 44

    fun normalize(widthDp: Int, heightDp: Int): Pair<Int, Int> {
        if (widthDp <= 0 || heightDp <= 0) return 0 to 0
        return widthDp.coerceIn(MIN_WIDTH_DP, MAX_WIDTH_DP) to
            heightDp.coerceIn(MIN_HEIGHT_DP, MAX_HEIGHT_DP)
    }

    fun isAutomatic(widthDp: Int, heightDp: Int): Boolean = widthDp <= 0 || heightDp <= 0

    fun label(widthDp: Int, heightDp: Int): String {
        return if (isAutomatic(widthDp, heightDp)) {
            "Automatic"
        } else {
            val (w, h) = normalize(widthDp, heightDp)
            "$w × $h dp"
        }
    }
}
