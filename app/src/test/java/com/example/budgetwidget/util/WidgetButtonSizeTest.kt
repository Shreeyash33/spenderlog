package com.example.budgetwidget.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetButtonSizeTest {

    @Test
    fun `zeroes mean automatic`() {
        assertTrue(WidgetButtonSize.isAutomatic(0, 0))
        assertEquals(0 to 0, WidgetButtonSize.normalize(0, 0))
        assertEquals("Automatic", WidgetButtonSize.label(0, 0))
    }

    @Test
    fun `positive dimensions are clamped to the supported range`() {
        assertEquals(
            WidgetButtonSize.MIN_WIDTH_DP to WidgetButtonSize.MIN_HEIGHT_DP,
            WidgetButtonSize.normalize(1, 1)
        )
        assertEquals(
            WidgetButtonSize.MAX_WIDTH_DP to WidgetButtonSize.MAX_HEIGHT_DP,
            WidgetButtonSize.normalize(999, 999)
        )
        assertEquals(80 to 44, WidgetButtonSize.normalize(80, 44))
    }

    @Test
    fun `one missing axis falls back to automatic`() {
        assertTrue(WidgetButtonSize.isAutomatic(80, 0))
        assertEquals(0 to 0, WidgetButtonSize.normalize(80, 0))
        assertEquals(0 to 0, WidgetButtonSize.normalize(0, 44))
    }

    @Test
    fun `label describes manual dimensions`() {
        assertFalse(WidgetButtonSize.isAutomatic(80, 44))
        assertEquals("80 × 44 dp", WidgetButtonSize.label(80, 44))
    }
}
