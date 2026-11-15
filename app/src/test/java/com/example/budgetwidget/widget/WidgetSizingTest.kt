package com.example.budgetwidget.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Locks in the shape-driven grid planning. Sizes are raw pixels; the launcher reports a widget's
 * size as `70 * cells - 30` dp, so a 1x5 (1 column, 5 rows) widget arrives as roughly
 * 105 x 840 px at 2.625x density and a 5x1 (5 columns, 1 row) one as 840 x 105 px.
 */
class WidgetSizingTest {

    private val gap = 10
    private val budgetButtons = 3
    private val presetButtons = 4
    private val fivePresets = 5

    private fun plan(count: Int, w: Int, h: Int, maxRows: Int = 10) =
        planButtons(count, w, h, gap, maxRows)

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
    fun `every plan holds all buttons and keeps a 1 to 0_5 ratio`() {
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
                    val ratio = plan.widthPx.toFloat() / plan.heightPx
                    assertTrue("$label ratio $ratio", ratio in 1.5f..2.5f)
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
}
