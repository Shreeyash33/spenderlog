package com.ark.spenderlog.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.roundToInt

/**
 * Locks in shape-driven grid planning plus the effective-size pipeline that feeds it. Everything
 * here is pure Kotlin: launcher options are modelled as min/max dp bounds, sizes are converted to
 * pixels with an explicit density, and no Android framework class is touched.
 */
class WidgetSizingTest {

    private val gap = 10
    private val budgetButtons = 3
    private val presetButtons = 4
    private val fivePresets = 5

    private val gridCells = listOf(40, 48, 60, 70)
    private val columnCounts = listOf(4, 5)
    private val rowModels = listOf(1, 2, 4)
    private val densities = listOf(1f, 1.5f, 2f, 2.625f, 3f)
    private val buttonCounts = listOf(1, 3, 4, 10)

    private fun pxOf(dp: Float, density: Float): Int = (dp * density).roundToInt()

    private fun plan(count: Int, w: Int, h: Int, maxRows: Int = 10) =
        planButtons(count, w, h, gap, maxRows)

    /** Models a launcher reporting min/max bounds derived from a `cellDp * count - 30` grid. */
    private fun frameDp(cellDp: Int, cols: Int, rows: Int): Pair<Int, Int> {
        val minWidth = cellDp * cols - 30
        val minHeight = cellDp * rows - 30
        val width = effectiveDp(minWidth, minWidth + cellDp)
        val height = effectiveDp(minHeight, minHeight + cellDp)
        return width to height
    }

    private fun planForFrame(
        count: Int,
        sizeDp: Pair<Int, Int>,
        density: Float,
        maxRows: Int = 10
    ): ButtonPlan {
        val (contentWidthDp, contentHeightDp) = contentBoxDp(sizeDp)
        return planButtons(
            count,
            pxOf(contentWidthDp.toFloat(), density),
            pxOf(contentHeightDp.toFloat(), density),
            pxOf(BUTTON_GAP_DP, density),
            maxRows
        )
    }

    @Test
    fun `tall narrow widget stacks every button vertically`() {
        val plan = plan(presetButtons, 105, 840)
        assertEquals(4, plan.rows)
        assertEquals(1, plan.cols)
    }

    @Test
    fun `five buttons in a tall narrow widget become five rows`() {
        val plan = plan(fivePresets, 105, 840)
        assertEquals(5, plan.rows)
        assertEquals(1, plan.cols)
    }

    @Test
    fun `tall narrow budget setter stacks its three buttons`() {
        val plan = plan(budgetButtons, 105, 840, maxRows = 3)
        assertEquals(3, plan.rows)
        assertEquals(1, plan.cols)
    }

    @Test
    fun `wide short widget lays the buttons out in a single row`() {
        val plan = plan(presetButtons, 840, 105)
        assertEquals(1, plan.rows)
        assertEquals(4, plan.cols)
    }

    @Test
    fun `wide short budget setter uses a single row`() {
        val plan = plan(budgetButtons, 840, 105, maxRows = 3)
        assertEquals(1, plan.rows)
        assertEquals(3, plan.cols)
    }

    @Test
    fun `wide and tall widget prefers one row of wide buttons`() {
        val plan = plan(budgetButtons, 551, 115, maxRows = 3)
        assertEquals(1, plan.rows)
        assertEquals(3, plan.cols)
    }

    @Test
    fun `single cell widget still gets a usable plan`() {
        val plan = plan(presetButtons, 105, 105)
        assertTrue(plan.rows >= 1)
        assertTrue(plan.widthPx >= 1)
        assertTrue(plan.heightPx >= 1)
        assertTrue(plan.rows * plan.cols >= presetButtons)
    }

    @Test
    fun `max rows is respected when fewer containers exist`() {
        val plan = plan(presetButtons, 105, 840, maxRows = 2)
        assertEquals(2, plan.rows)
        assertEquals(2, plan.cols)
        assertTrue(plan.rows * plan.cols >= presetButtons)
    }

    @Test
    fun `every plan holds all buttons and keeps the 2 to 1 height bound`() {
        val widths = listOf(105, 200, 400, 840, 1050)
        val heights = listOf(105, 200, 400, 840, 1050)
        for (count in listOf(1, 2, 3, 4, 5, 10)) {
            val maxRows = if (count == budgetButtons) 3 else 10
            for (w in widths) {
                for (h in heights) {
                    val plan = plan(count, w, h, maxRows)
                    val label = "count=$count w=$w h=$h -> ${plan.rows}x${plan.cols}"
                    assertTrue("$label holds every button", plan.rows * plan.cols >= count)
                    assertTrue("$label rows bounded by count", plan.rows <= count)
                    assertTrue("$label rows bounded by containers", plan.rows <= maxRows)
                    assertTrue("$label positive size", plan.widthPx >= 1 && plan.heightPx >= 1)
                    // widthPx is the real cell width now (the item stretches with layout_weight=1),
                    // so it is no longer capped at cellHeight * 2. The 2:1 aspect only drives the
                    // row/column scoring; short frames legitimately produce a ratio wider than 2.
                    assertTrue(
                        "$label height 2:1 bound ${plan.heightPx} vs ${plan.widthPx}",
                        plan.heightPx <= (plan.widthPx + 1) / 2
                    )
                }
            }
        }
    }

    @Test
    fun `no buttons produces a stable placeholder plan`() {
        val plan = planButtons(0, 400, 400, gap, 10)
        assertEquals(1, plan.rows)
        assertEquals(1, plan.cols)
        assertTrue(plan.widthPx >= 1 && plan.heightPx >= 1)
    }

    @Test
    fun `effective dp uses the midpoint of min and max with min only fallback`() {
        assertEquals(270, effectiveDp(250, 290))
        assertEquals(250, effectiveDp(250, 0))
        assertEquals(290, effectiveDp(0, 290))
        assertEquals(0, effectiveDp(0, 0))
        assertEquals(250, effectiveDp(250, 200))
        assertEquals(120, effectiveDp(100, 140, 120))
        assertEquals(270, effectiveDp(250, 290, 0))
    }

    @Test
    fun `missing and zero options resolve to per widget fallbacks`() {
        val unknown = effectiveDp(0, 0)
        assertEquals(EXPENSE_BUTTONS_FALLBACK_DP.first, fallbackDp(unknown, EXPENSE_BUTTONS_FALLBACK_DP.first))
        assertEquals(EXPENSE_BUTTONS_FALLBACK_DP.second, fallbackDp(unknown, EXPENSE_BUTTONS_FALLBACK_DP.second))
        assertEquals(BUDGET_SETTER_FALLBACK_DP.first, fallbackDp(unknown, BUDGET_SETTER_FALLBACK_DP.first))
        assertEquals(BUDGET_SETTER_FALLBACK_DP.second, fallbackDp(unknown, BUDGET_SETTER_FALLBACK_DP.second))
        assertEquals(CUSTOM_ADD_FALLBACK_DP.first, fallbackDp(0, CUSTOM_ADD_FALLBACK_DP.first))
        assertEquals(CUSTOM_ADD_FALLBACK_DP.second, fallbackDp(0, CUSTOM_ADD_FALLBACK_DP.second))
        assertEquals(ANALYTICS_FALLBACK_DP.first, fallbackDp(0, ANALYTICS_FALLBACK_DP.first))
        assertEquals(ANALYTICS_FALLBACK_DP.second, fallbackDp(0, ANALYTICS_FALLBACK_DP.second))
        assertEquals(DEFAULT_WIDGET_FALLBACK_DP.first, fallbackDp(0, DEFAULT_WIDGET_FALLBACK_DP.first))
    }

    @Test
    fun `effective frame stays between the reported bounds for every grid model`() {
        for (cell in gridCells) {
            for (cols in columnCounts) {
                for (rows in rowModels) {
                    val minWidth = cell * cols - 30
                    val minHeight = cell * rows - 30
                    val (width, height) = frameDp(cell, cols, rows)
                    assertTrue("width $width not in $minWidth..${minWidth + cell}", width in minWidth..minWidth + cell)
                    assertTrue("height $height not in $minHeight..${minHeight + cell}", height in minHeight..minHeight + cell)
                }
            }
        }
    }

    @Test
    fun `button width equals the real cell width across grid and density matrix`() {
        for (cell in gridCells) {
            for (cols in columnCounts) {
                for (rows in rowModels) {
                    val sizeDp = frameDp(cell, cols, rows)
                    for (density in densities) {
                        for (count in buttonCounts) {
                            val plan = planForFrame(count, sizeDp, density)
                            val (contentWidthDp, _) = contentBoxDp(sizeDp)
                            val contentWidthPx = pxOf(contentWidthDp.toFloat(), density)
                            val gapPx = pxOf(BUTTON_GAP_DP, density)
                            val expectedCellWidth =
                                ((contentWidthPx - gapPx * (plan.cols - 1)) / plan.cols).coerceAtLeast(1)
                            val label = "cell=$cell cols=$cols rows=$rows density=$density count=$count"
                            assertEquals("$label cell width", expectedCellWidth, plan.widthPx)
                            assertTrue("$label holds all", plan.rows * plan.cols >= count)
                            assertTrue("$label rows bounded", plan.rows <= minOf(count, 10))
                            assertTrue("$label positive", plan.widthPx >= 1 && plan.heightPx >= 1)
                        }
                    }
                }
            }
        }
    }

    @Test
    fun `button text and padding stay within usable bounds across grid and density matrix`() {
        for (cell in gridCells) {
            for (cols in columnCounts) {
                for (rows in rowModels) {
                    val sizeDp = frameDp(cell, cols, rows)
                    for (density in densities) {
                        for (count in buttonCounts) {
                            val plan = planForFrame(count, sizeDp, density)
                            val label = "cell=$cell cols=$cols rows=$rows density=$density count=$count"
                            val textSp = buttonTextSizeSp("â‚¹50", plan, density)
                            assertTrue("$label text $textSp", textSp in BUTTON_MIN_TEXT_SP..BUTTON_MAX_TEXT_SP)
                            val padding = buttonVerticalPaddingPx(plan, textSp, density)
                            assertTrue("$label padding $padding", padding >= 0)
                            assertTrue(
                                "$label padding $padding vs height ${plan.heightPx}",
                                padding <= plan.heightPx / 2 + 1
                            )
                        }
                    }
                }
            }
        }
    }

    @Test
    fun `labels fit the real cell width at realistic widget sizes`() {
        val label = "â‚¹1,250"
        for (density in densities) {
            val plan = planForFrame(presetButtons, EXPENSE_BUTTONS_FALLBACK_DP, density)
            val innerWidthDp = plan.widthPx / density - 12f
            val textSp = buttonTextSizeSp(label, plan, density)
            assertTrue("inner width $innerWidthDp", innerWidthDp >= 20f)
            assertTrue(
                "density=$density text=$textSp width=${textSp * TEXT_CHAR_WIDTH_FACTOR * label.length}",
                textSp * TEXT_CHAR_WIDTH_FACTOR * label.length <= innerWidthDp + 0.5f
            )
        }
    }

    @Test
    fun `text size is density independent for the same dp frame`() {
        val sizes = densities.map { density ->
            buttonTextSizeSp("â‚¹1,250", planForFrame(presetButtons, BUDGET_SETTER_FALLBACK_DP, density), density)
        }
        assertTrue("sp sizes $sizes", (sizes.maxOrNull() ?: 0f) - (sizes.minOrNull() ?: 0f) < 0.5f)
    }

    @Test
    fun `very narrow and very tall frames still produce usable plans`() {
        val shapes = listOf(40 to 600, 76 to 500, 500 to 40, 120 to 60)
        for ((widthDp, heightDp) in shapes) {
            for (density in listOf(1f, 2f, 3f)) {
                for (count in buttonCounts) {
                    val plan = planForFrame(count, widthDp to heightDp, density)
                    val label = "w=$widthDp h=$heightDp density=$density count=$count"
                    assertTrue("$label holds all", plan.rows * plan.cols >= count)
                    assertTrue("$label positive", plan.widthPx >= 1 && plan.heightPx >= 1)
                    val textSp = buttonTextSizeSp("â‚¹250", plan, density)
                    assertTrue("$label text $textSp", textSp in BUTTON_MIN_TEXT_SP..BUTTON_MAX_TEXT_SP)
                    val padding = buttonVerticalPaddingPx(plan, textSp, density)
                    assertTrue("$label padding $padding", padding >= 0 && padding <= plan.heightPx / 2 + 1)
                }
            }
        }
    }

    @Test
    fun `content box floors protect tiny frames`() {
        val tiny = contentBoxDp(1 to 1)
        assertTrue(tiny.first >= 1 && tiny.second >= 1)
        assertEquals(210, contentBoxDp(EXPENSE_BUTTONS_FALLBACK_DP).first)
        assertEquals(184, contentBoxDp(EXPENSE_BUTTONS_FALLBACK_DP).second)
        assertEquals(210, contentBoxDp(BUDGET_SETTER_FALLBACK_DP).first)
        assertEquals(44, contentBoxDp(BUDGET_SETTER_FALLBACK_DP).second)
    }

    @Test
    fun `manual size plan keeps requested dimensions when the frame allows`() {
        val plan = planButtonsWithManualSize(
            count = 4,
            contentWidthPx = 840,
            contentHeightPx = 736,
            gapPx = gap,
            maxRows = 10,
            desiredWidthPx = 210,
            desiredHeightPx = 105
        )
        assertTrue("width ${plan.widthPx}", plan.widthPx >= 210)
        assertTrue("height ${plan.heightPx}", plan.heightPx >= 105)
        assertTrue("slots ${plan.rows * plan.cols}", plan.rows * plan.cols >= 4)
    }

    @Test
    fun `manual size plan respects the available row containers`() {
        val plan = planButtonsWithManualSize(
            count = 10,
            contentWidthPx = 2100,
            contentHeightPx = 100,
            gapPx = gap,
            maxRows = 2,
            desiredWidthPx = 210,
            desiredHeightPx = 44
        )
        assertTrue(plan.rows <= 2)
        assertTrue("slots ${plan.rows * plan.cols}", plan.rows * plan.cols >= 10)
    }

    @Test
    fun `manual size plan falls back to a usable grid in a tiny frame`() {
        val plan = planButtonsWithManualSize(
            count = 4,
            contentWidthPx = 100,
            contentHeightPx = 60,
            gapPx = gap,
            maxRows = 4,
            desiredWidthPx = 400,
            desiredHeightPx = 300
        )
        assertEquals(4, plan.rows * plan.cols)
        assertTrue(plan.widthPx > 0 && plan.heightPx > 0)
    }
}

