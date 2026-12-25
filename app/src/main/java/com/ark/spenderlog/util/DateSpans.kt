package com.ark.spenderlog.util

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** A maximal run of consecutive calendar days, inclusive of both ends. */
data class DateSpan(val start: LocalDate, val end: LocalDate) {
    val dayCount: Int get() = ChronoUnit.DAYS.between(start, end).toInt() + 1

    fun dates(): List<LocalDate> =
        generateSequence(start) { it.plusDays(1) }.takeWhile { !it.isAfter(end) }.toList()
}

/** Groups dates into consecutive runs. Overlapping or adjacent picks merge into one span. */
fun groupIntoDateSpans(dates: Collection<LocalDate>): List<DateSpan> {
    val sorted = dates.sorted().distinct()
    if (sorted.isEmpty()) return emptyList()

    val spans = mutableListOf<DateSpan>()
    var start = sorted.first()
    var end = start
    for (date in sorted.drop(1)) {
        if (date == end.plusDays(1)) {
            end = date
        } else {
            spans += DateSpan(start, end)
            start = date
            end = date
        }
    }
    spans += DateSpan(start, end)
    return spans
}

/**
 * Compact chip label for a span. Spans of three or more days become a single
 * "Oct 20 â€“ Nov 20" label; shorter spans are left as individual day chips.
 */
fun formatDateSpan(span: DateSpan, locale: Locale = Locale.getDefault()): String {
    val dayFormatter = DateTimeFormatter.ofPattern("MMM d", locale)
    return when {
        span.dayCount <= 2 -> span.start.format(dayFormatter)
        span.start.year == span.end.year ->
            "${span.start.format(dayFormatter)} â€“ ${span.end.format(dayFormatter)}"
        else -> {
            val withYear = DateTimeFormatter.ofPattern("MMM d, yyyy", locale)
            "${span.start.format(withYear)} â€“ ${span.end.format(withYear)}"
        }
    }
}

