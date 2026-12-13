package com.example.budgetwidget.util

import java.text.SimpleDateFormat
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Calendar
import java.util.Date
import java.util.Locale

fun dayStartMillis(offsetDays: Int = 0): Long {
    val startOfDay = LocalDate.now()
        .plusDays(offsetDays.toLong())
        .atStartOfDay(ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli()
    return startOfDay
}

fun dayEndMillis(offsetDays: Int = 0, useDST: Boolean = false): Long {
    return if (useDST) {
        // Calendar-aware: end of day in the system time zone (handles 23/25-hour DST days).
        dayStartMillis(offsetDays + 1) - 1
    } else {
        // Simple 24-hour arithmetic: exactly 86,400,000 ms after day start.
        dayStartMillis(offsetDays) + 86_400_000L - 1
    }
}

/** Start of the active budget period containing [nowMillis], in the system time zone. */
fun periodStartMillis(mode: String, nowMillis: Long = System.currentTimeMillis()): Long {
    val zone = ZoneId.systemDefault()
    val date = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
    val periodStart = when (mode.uppercase(Locale.ROOT)) {
        "WEEKLY" -> date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        "MONTHLY" -> date.withDayOfMonth(1)
        else -> date
    }
    return periodStart.atStartOfDay(zone).toInstant().toEpochMilli()
}

fun formatDateTime(epochMillis: Long): String {
    val sdf = SimpleDateFormat("MMM d, yyyy h:mm a", Locale.getDefault())
    return sdf.format(Date(epochMillis))
}

fun formatTime(epochMillis: Long): String {
    val sdf = SimpleDateFormat("h:mm a", Locale.getDefault())
    return sdf.format(Date(epochMillis))
}

fun formatDateShort(epochMillis: Long): String {
    val sdf = SimpleDateFormat("MMM d", Locale.getDefault())
    return sdf.format(Date(epochMillis))
}

fun monthDayCount(year: Int, month: Int): Int {
    val calendar = Calendar.getInstance()
    calendar.clear()
    calendar.set(Calendar.YEAR, year)
    calendar.set(Calendar.MONTH, month - 1)
    return calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
}

fun activeDaysInMonth(year: Int, month: Int, installedAt: Long): Int {
    val zone = ZoneId.systemDefault()
    val monthStart = LocalDate.of(year, month, 1)
    val lastDayOfMonth = LocalDate.of(year, month, monthDayCount(year, month))
    val installDate = Instant.ofEpochMilli(installedAt)
        .atZone(zone)
        .toLocalDate()
    if (installDate.isAfter(lastDayOfMonth)) return 0
    val firstActiveDay = if (installDate.isAfter(monthStart)) installDate else monthStart
    return (ChronoUnit.DAYS.between(firstActiveDay, lastDayOfMonth) + 1).toInt().coerceAtLeast(0)
}

fun formatMoney(value: Double): String {
    return if (value == value.toLong().toDouble()) {
        value.toLong().toString()
    } else {
        String.format(Locale.getDefault(), "%.2f", value)
    }
}

fun parsePresets(raw: String): List<Double> {
    return raw.split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .mapNotNull { it.toDoubleOrNull() }
        .filter { it > 0 }
        .distinct()
}

fun parsePresetButtons(raw: String): List<Double> {
    return raw.split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .mapNotNull { it.toDoubleOrNull() }
        .filter { it >= 0.0 }
        .distinct()
        .take(10)
}

fun parseNoBudgetDays(raw: String): Set<LocalDate> {
    if (raw.isBlank()) return emptySet()
    return raw.split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .mapNotNull {
            try { LocalDate.parse(it, DateTimeFormatter.ISO_LOCAL_DATE) } catch (_: Exception) { null }
        }
        .toSet()
}

fun serializeNoBudgetDays(dates: Collection<LocalDate>): String {
    if (dates.isEmpty()) return ""
    return dates.sorted().joinToString(",") { it.format(DateTimeFormatter.ISO_LOCAL_DATE) }
}

fun parseWeekendDays(raw: String): Set<Int> {
    if (raw.isBlank()) return emptySet()
    return raw.split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .mapNotNull { it.toIntOrNull() }
        .filter { it in 1..7 }
        .toSet()
}

fun isNoBudgetDay(
    date: LocalDate,
    noBudgetDays: String,
    weekendNoBudget: Boolean,
    weekendDays: String
): Boolean {
    if (date in parseNoBudgetDays(noBudgetDays)) return true
    if (weekendNoBudget && date.dayOfWeek.value in parseWeekendDays(weekendDays)) return true
    return false
}
