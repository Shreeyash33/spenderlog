package com.ark.spenderlog.util

import com.ark.spenderlog.data.BudgetMode
import com.ark.spenderlog.data.DayBudgetOverride
import com.ark.spenderlog.data.Settings
import java.time.DayOfWeek
import java.time.LocalDate

/** True on the day a budget period closes (Sunday for Monday-start weeks). */
fun isBudgetPeriodEnd(mode: BudgetMode, date: LocalDate): Boolean = when (mode) {
    BudgetMode.DAILY -> true
    BudgetMode.WEEKLY -> date.dayOfWeek == DayOfWeek.SUNDAY
    BudgetMode.MONTHLY -> date.dayOfMonth == date.lengthOfMonth()
}

/**
 * Budget for the active period. For daily mode this is the same day budget the Home
 * screen shows (so no-budget days and zero overrides count as no budget). For weekly
 * and monthly modes the period total applies.
 */
fun periodBudget(
    settings: Settings,
    override: DayBudgetOverride?,
    nowMillis: Long
): Double {
    val mode = BudgetMode.fromString(settings.budgetMode)
    val start = periodStartMillis(mode.name, nowMillis)
    return when (mode) {
        BudgetMode.DAILY -> dayBudget(settings, start, override, settings.installedAt)
        BudgetMode.WEEKLY, BudgetMode.MONTHLY -> {
            val hasActiveOverride = settings.budgetControl == "OVERRIDE" &&
                override != null && override.dayStart == start
            if (hasActiveOverride) override!!.value else settings.budgetLimit
        }
    }
}

/** Nudge only when a period actually closed with a positive budget and no tracking. */
fun shouldRemind(isPeriodEnd: Boolean, budget: Double, loggedCount: Int): Boolean =
    isPeriodEnd && budget > 0.0 && loggedCount == 0

