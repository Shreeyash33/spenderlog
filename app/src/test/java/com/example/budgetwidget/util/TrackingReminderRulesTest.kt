package com.example.budgetwidget.util

import com.example.budgetwidget.data.BudgetMode
import com.example.budgetwidget.data.DayBudgetOverride
import com.example.budgetwidget.data.Settings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

class TrackingReminderRulesTest {

    private val zone = ZoneId.systemDefault()
    private val installedAt = LocalDate.of(2020, 1, 1)
        .atStartOfDay(zone).toInstant().toEpochMilli()
    private val reference = LocalDate.of(2024, 11, 18) // a Monday
    private val now = reference.atStartOfDay(zone).toInstant().toEpochMilli()

    private fun settings(
        mode: String = "DAILY",
        limit: Double = 200.0,
        control: String = "FIXED",
        noBudgetDays: String = ""
    ) = Settings(
        currencySymbol = "₹",
        budgetMode = mode,
        budgetLimit = limit,
        presets = "",
        installedAt = installedAt,
        noBudgetDays = noBudgetDays,
        budgetControl = control
    )

    @Test
    fun `period end follows the budget mode`() {
        assertTrue(isBudgetPeriodEnd(BudgetMode.DAILY, reference))
        val sunday = reference.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
        assertTrue(isBudgetPeriodEnd(BudgetMode.WEEKLY, sunday))
        assertFalse(isBudgetPeriodEnd(BudgetMode.WEEKLY, reference))
        assertTrue(isBudgetPeriodEnd(BudgetMode.MONTHLY, LocalDate.of(2024, 11, 30)))
        assertFalse(isBudgetPeriodEnd(BudgetMode.MONTHLY, LocalDate.of(2024, 11, 1)))
    }

    @Test
    fun `reminder needs a closed period, a positive budget and zero logs`() {
        assertTrue(shouldRemind(isPeriodEnd = true, budget = 200.0, loggedCount = 0))
        assertFalse(shouldRemind(isPeriodEnd = false, budget = 200.0, loggedCount = 0))
        assertFalse(shouldRemind(isPeriodEnd = true, budget = 0.0, loggedCount = 0))
        assertFalse(shouldRemind(isPeriodEnd = true, budget = 200.0, loggedCount = 1))
    }

    @Test
    fun `daily no-budget day and zero override count as no budget`() {
        val noBudgetDay = serializeNoBudgetDays(listOf(reference))
        assertEquals(0.0, periodBudget(settings(noBudgetDays = noBudgetDay), null, now), 0.0)

        val periodStart = periodStartMillis("DAILY", now)
        assertEquals(
            0.0,
            periodBudget(settings(control = "OVERRIDE"), DayBudgetOverride(0.0, periodStart), now),
            0.0
        )
    }

    @Test
    fun `weekly and monthly use the period total and honour an active override`() {
        assertEquals(700.0, periodBudget(settings("WEEKLY", 700.0), null, now), 0.0)
        assertEquals(9000.0, periodBudget(settings("MONTHLY", 9000.0), null, now), 0.0)

        val weekStart = periodStartMillis("WEEKLY", now)
        assertEquals(
            100.0,
            periodBudget(settings("WEEKLY", 700.0, "OVERRIDE"), DayBudgetOverride(100.0, weekStart), now),
            0.0
        )
        // A stale override from the previous week must not apply.
        assertEquals(
            700.0,
            periodBudget(settings("WEEKLY", 700.0, "OVERRIDE"), DayBudgetOverride(100.0, weekStart - 7L * 86_400_000L), now),
            0.0
        )
    }
}
