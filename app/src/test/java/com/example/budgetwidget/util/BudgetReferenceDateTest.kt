package com.example.budgetwidget.util

import com.example.budgetwidget.data.BudgetMode
import com.example.budgetwidget.data.DayBudgetOverride
import com.example.budgetwidget.data.Settings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class BudgetReferenceDateTest {

    private val zone = ZoneId.systemDefault()
    private val installedAt = LocalDate.of(2020, 1, 1)
        .atStartOfDay(zone)
        .toInstant()
        .toEpochMilli()

    private fun settings(
        mode: String = "MONTHLY",
        limit: Double = 3000.0,
        control: String = "FIXED",
        noBudgetDays: String = ""
    ) = Settings(
        currencySymbol = "₹",
        budgetMode = mode,
        budgetLimit = limit,
        presets = "",
        noBudgetDays = noBudgetDays,
        budgetControl = control
    )

    /** Start-of-day millis for a LocalDate in the system zone. */
    private fun startOfDay(date: LocalDate): Long =
        date.atStartOfDay(zone).toInstant().toEpochMilli()

    @Test
    fun `monthly base daily budget uses reference date not now`() {
        // countActiveDaysInMonth counts from month start to the reference date,
        // so use end-of-month references to exercise the full-month path.
        val febEnd = LocalDate.of(2024, 2, 29) // leap year
        val marEnd = LocalDate.of(2024, 3, 31)

        val febSettings = settings("MONTHLY", 2900.0) // 2900 / 29 days = 100
        val marSettings = settings("MONTHLY", 3100.0) // 3100 / 31 days = 100

        val febBudget = baseDailyBudget(BudgetMode.MONTHLY, febSettings, installedAt, febEnd)
        val marBudget = baseDailyBudget(BudgetMode.MONTHLY, marSettings, installedAt, marEnd)

        assertEquals(100.0, febBudget, 0.001)
        assertEquals(100.0, marBudget, 0.001)
    }

    @Test
    fun `monthly budget counts only active days from install to reference`() {
        val installMidMonth = LocalDate.of(2024, 3, 10)
        val reference = LocalDate.of(2024, 3, 20)

        val budget = baseDailyBudget(
            BudgetMode.MONTHLY,
            settings("MONTHLY", 1000.0, noBudgetDays = ""),
            installMidMonth.atStartOfDay(zone).toInstant().toEpochMilli(),
            reference
        )
        assertEquals(1000.0 / 11.0, budget, 0.001)
    }

    @Test
    fun `leap year february has 29 active days`() {
        val leap = LocalDate.of(2024, 2, 29)
        val nonLeap = LocalDate.of(2023, 2, 28)

        val leapDays = countActiveDaysInMonth(
            2024, 2, installedAt, "", false, "", leap
        )
        val nonLeapDays = countActiveDaysInMonth(
            2023, 2, installedAt, "", false, "", nonLeap
        )

        assertEquals(29, leapDays)
        assertEquals(28, nonLeapDays)
    }

    @Test
    fun `month boundary last day of January references correct count`() {
        val jan31 = LocalDate.of(2024, 1, 31)
        val days = countActiveDaysInMonth(
            2024, 1, installedAt, "", false, "", jan31
        )
        assertEquals(31, days)
    }

    @Test
    fun `month boundary reference before install returns zero`() {
        val install = LocalDate.of(2024, 3, 15)
        val referenceBeforeInstall = LocalDate.of(2024, 3, 1)

        val days = countActiveDaysInMonth(
            2024, 3,
            install.atStartOfDay(zone).toInstant().toEpochMilli(),
            "", false, "", referenceBeforeInstall
        )
        assertEquals(0, days)
    }

    @Test
    fun `day budget before install returns zero`() {
        val installDay = LocalDate.of(2024, 3, 15)
        val dayBeforeInstall = startOfDay(installDay.minusDays(1))

        assertEquals(
            0.0,
            dayBudget(
                settings("DAILY", 50.0), dayBeforeInstall, null,
                installDay.atStartOfDay(zone).toInstant().toEpochMilli()
            ),
            0.0
        )
    }

    @Test
    fun `day budget on install day returns base for daily mode`() {
        val installDay = LocalDate.of(2024, 3, 15)
        val installStart = startOfDay(installDay)

        assertEquals(
            50.0,
            dayBudget(
                settings("DAILY", 50.0), installStart, null,
                installStart
            ),
            0.0
        )
    }

    @Test
    fun `daily override only applies on its own day regardless of reference`() {
        val day = LocalDate.of(2024, 3, 10)
        val s = settings("DAILY", limit = 50.0, control = "OVERRIDE")
        val override = DayBudgetOverride(999.0, startOfDay(day))

        assertEquals(999.0, dayBudget(s, startOfDay(day), override, installedAt), 0.0)
        assertEquals(50.0, dayBudget(s, startOfDay(day.minusDays(1)), override, installedAt), 0.0)
        assertEquals(50.0, dayBudget(s, startOfDay(day.plusDays(1)), override, installedAt), 0.0)
    }
}
