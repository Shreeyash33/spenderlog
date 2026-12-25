package com.example.budgetwidget.widget

import com.example.budgetwidget.data.BudgetMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PeriodSavingsGeneratorTest {

    @Test
    fun `daily missed periods list each day after the checkpoint`() {
        val ends = missedPeriodEnds(
            BudgetMode.DAILY,
            LocalDate.of(2026, 11, 10),
            LocalDate.of(2026, 11, 13)
        )
        assertEquals(listOf(LocalDate.of(2026, 11, 11), LocalDate.of(2026, 11, 12)), ends)
    }

    @Test
    fun `null checkpoint means nothing is scheduled`() {
        assertTrue(
            missedPeriodEnds(
                BudgetMode.DAILY,
                null,
                LocalDate.of(2026, 11, 13)
            ).isEmpty()
        )
    }

    @Test
    fun `checkpoint ahead of the range means nothing is scheduled`() {
        assertTrue(
            missedPeriodEnds(
                BudgetMode.DAILY,
                LocalDate.of(2026, 11, 20),
                LocalDate.of(2026, 11, 13)
            ).isEmpty()
        )
    }

    @Test
    fun `weekly missed periods list each Sunday after the checkpoint`() {
        val ends = missedPeriodEnds(
            BudgetMode.WEEKLY,
            LocalDate.of(2026, 11, 1),
            LocalDate.of(2026, 11, 15)
        )
        assertEquals(listOf(LocalDate.of(2026, 11, 8)), ends)
    }

    @Test
    fun `monthly missed periods list each month end after the checkpoint`() {
        val ends = missedPeriodEnds(
            BudgetMode.MONTHLY,
            LocalDate.of(2026, 10, 31),
            LocalDate.of(2026, 12, 1)
        )
        assertEquals(listOf(LocalDate.of(2026, 11, 30)), ends)
    }
}
