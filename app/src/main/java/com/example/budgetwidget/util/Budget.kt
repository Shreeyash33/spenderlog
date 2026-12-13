package com.example.budgetwidget.util

import com.example.budgetwidget.data.BudgetMode
import com.example.budgetwidget.data.DayBudgetOverride
import com.example.budgetwidget.data.Settings
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

fun effectiveInstalledAt(installedAt: Long): Long {
    val now = System.currentTimeMillis()
    return if (installedAt == Long.MAX_VALUE || installedAt > now) now else installedAt
}

fun countActiveDaysInMonth(
    year: Int, month: Int, installedAt: Long,
    noBudgetDays: String, weekendNoBudget: Boolean, weekendDays: String,
    reference: LocalDate = LocalDate.now()
): Int {
    val zone = ZoneId.systemDefault()
    val monthStart = LocalDate.of(year, month, 1)
    val lastDay = LocalDate.of(year, month, monthDayCount(year, month))
    val installDate = Instant.ofEpochMilli(installedAt).atZone(zone).toLocalDate()
    val firstDay = maxOf(monthStart, installDate)
    val endDay = minOf(reference, lastDay)
    if (firstDay.isAfter(endDay)) return 0
    var count = 0
    var day = firstDay
    while (!day.isAfter(endDay)) {
        if (!isNoBudgetDay(day, noBudgetDays, weekendNoBudget, weekendDays)) {
            count++
        }
        day = day.plusDays(1)
    }
    return count.coerceAtLeast(1)
}

fun baseDailyBudget(
    mode: BudgetMode,
    settings: Settings,
    installedAt: Long,
    reference: LocalDate = LocalDate.now()
): Double {
    return when (mode) {
        BudgetMode.DAILY -> settings.budgetLimit
        BudgetMode.WEEKLY -> settings.budgetLimit / 7.0
        BudgetMode.MONTHLY -> {
            val days = countActiveDaysInMonth(
                reference.year, reference.monthValue, installedAt,
                settings.noBudgetDays, settings.weekendNoBudget, settings.weekendDays,
                reference
            )
            if (days == 0) settings.budgetLimit else settings.budgetLimit / days
        }
    }
}

fun dayBudget(
    settings: Settings,
    dayStart: Long,
    override: DayBudgetOverride?,
    installedAt: Long
): Double {
    val zone = ZoneId.systemDefault()
    val installed = effectiveInstalledAt(installedAt)
    val installDate = Instant.ofEpochMilli(installed)
        .atZone(zone)
        .toLocalDate()
    // Calendar-aware: compare dates instead of 24-hour millisecond arithmetic,
    // which breaks across DST transitions (23- or 25-hour days).
    val dayDate = Instant.ofEpochMilli(dayStart).atZone(zone).toLocalDate()
    if (dayDate.isBefore(installDate)) return 0.0
    val installStart = installDate.atStartOfDay(zone).toInstant().toEpochMilli()
    val mode = BudgetMode.fromString(settings.budgetMode)
    val overrideStart = periodStartMillis(mode.name, dayStart)
    if (settings.budgetControl == "OVERRIDE" && override != null &&
        override.dayStart in overrideStart..dayStart
    ) {
        return override.value
    }
    val date = Instant.ofEpochMilli(dayStart).atZone(zone).toLocalDate()
    if (isNoBudgetDay(date, settings.noBudgetDays, settings.weekendNoBudget, settings.weekendDays)) {
        return 0.0
    }
    val base = baseDailyBudget(mode, settings, installed, date)
    if (dayStart < installStart) {
        return if (mode == BudgetMode.DAILY) base else 0.0
    }
    return base
}
