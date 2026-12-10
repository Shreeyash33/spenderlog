package com.example.budgetwidget.util

import com.example.budgetwidget.data.DayBudgetOverride
import com.example.budgetwidget.data.Settings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

class BudgetPeriodOverrideTest {

    private val zone = ZoneId.systemDefault()
    private val installedAt = startOfDay(LocalDate.of(2020, 1, 1))
    private val weekMonday = LocalDate.of(2020, 11, 5)
        .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    private fun startOfDay(date: LocalDate): Long =
        date.atStartOfDay(zone).toInstant().toEpochMilli()

    private fun settings(
        mode: String,
        limit: Double,
        control: String,
        noBudgetDays: String = ""
    ) = Settings(
        currencySymbol = "₹",
        budgetMode = mode,
        budgetLimit = limit,
        presets = "",
        noBudgetDays = noBudgetDays,
        budgetControl = control
    )

    @Test
    fun `period start helper uses day week and month boundaries`() {
        val wednesday = weekMonday.plusDays(2)
        val millis = startOfDay(wednesday)

        assertEquals(millis, periodStartMillis("DAILY", millis))
        assertEquals(startOfDay(weekMonday), periodStartMillis("WEEKLY", millis))
        assertEquals(startOfDay(LocalDate.of(2020, 11, 1)), periodStartMillis("MONTHLY", millis))
    }

    @Test
    fun `daily override applies only to its own day`() {
        val day = LocalDate.of(2020, 11, 10)
        val settings = settings("DAILY", limit = 50.0, control = "OVERRIDE")
        val override = DayBudgetOverride(999.0, startOfDay(day))

        assertEquals(999.0, dayBudget(settings, startOfDay(day), override, installedAt), 0.0)
        assertEquals(50.0, dayBudget(settings, startOfDay(day.minusDays(1)), override, installedAt), 0.0)
        assertEquals(50.0, dayBudget(settings, startOfDay(day.plusDays(1)), override, installedAt), 0.0)
    }

    @Test
    fun `weekly override applies across its week but not adjacent weeks`() {
        val settings = settings("WEEKLY", limit = 700.0, control = "OVERRIDE")
        val override = DayBudgetOverride(350.0, startOfDay(weekMonday))

        (0..6).forEach { offset ->
            assertEquals(
                350.0,
                dayBudget(settings, startOfDay(weekMonday.plusDays(offset.toLong())), override, installedAt),
                0.0
            )
        }
        assertEquals(
            100.0,
            dayBudget(settings, startOfDay(weekMonday.minusDays(1)), override, installedAt),
            0.0
        )
        assertEquals(
            100.0,
            dayBudget(settings, startOfDay(weekMonday.plusDays(7)), override, installedAt),
            0.0
        )
    }

    @Test
    fun `older daily override still works within the current week`() {
        val settings = settings("WEEKLY", limit = 700.0, control = "OVERRIDE")
        val tuesday = weekMonday.plusDays(1)
        val override = DayBudgetOverride(350.0, startOfDay(tuesday))

        assertEquals(100.0, dayBudget(settings, startOfDay(weekMonday), override, installedAt), 0.0)
        assertEquals(350.0, dayBudget(settings, startOfDay(tuesday), override, installedAt), 0.0)
        assertEquals(
            350.0,
            dayBudget(settings, startOfDay(weekMonday.plusDays(6)), override, installedAt),
            0.0
        )
    }

    @Test
    fun `monthly override applies across the month but not the next month`() {
        val settings = settings("MONTHLY", limit = 3000.0, control = "OVERRIDE")
        val override = DayBudgetOverride(1500.0, startOfDay(LocalDate.of(2020, 11, 1)))

        (1..30).forEach { day ->
            assertEquals(
                1500.0,
                dayBudget(settings, startOfDay(LocalDate.of(2020, 11, day)), override, installedAt),
                0.0
            )
        }
        val previousMonth = dayBudget(
            settings, startOfDay(LocalDate.of(2020, 10, 31)), override, installedAt
        )
        val nextMonth = dayBudget(
            settings, startOfDay(LocalDate.of(2020, 12, 1)), override, installedAt
        )
        assertTrue("previous month must not inherit the override", previousMonth != 1500.0)
        assertTrue("next month must not inherit the override", nextMonth != 1500.0)
    }

    @Test
    fun `no budget day and before install rules still hold`() {
        val noBudgetDay = LocalDate.of(2020, 11, 10)
        val fixed = settings(
            "DAILY",
            limit = 50.0,
            control = "FIXED",
            noBudgetDays = noBudgetDay.toString()
        )
        assertEquals(0.0, dayBudget(fixed, startOfDay(noBudgetDay), null, installedAt), 0.0)
        assertEquals(
            50.0,
            dayBudget(fixed, startOfDay(noBudgetDay.plusDays(1)), null, installedAt),
            0.0
        )

        val installDay = LocalDate.of(2020, 11, 16)
        val installDayStart = startOfDay(installDay)
        // A full day before install is always zero, for every mode.
        val dayBeforeInstall = startOfDay(installDay.minusDays(1))
        assertEquals(
            0.0,
            dayBudget(settings("WEEKLY", 700.0, "FIXED"), dayBeforeInstall, null, installDayStart),
            0.0
        )
        assertEquals(
            0.0,
            dayBudget(settings("DAILY", 50.0, "FIXED"), dayBeforeInstall, null, installDayStart),
            0.0
        )
        val oldOverrideDay = startOfDay(installDay.minusDays(3))
        assertEquals(
            0.0,
            dayBudget(
                settings("DAILY", 50.0, "OVERRIDE"),
                oldOverrideDay,
                DayBudgetOverride(999.0, oldOverrideDay),
                installDayStart
            ),
            0.0
        )
    }
}
