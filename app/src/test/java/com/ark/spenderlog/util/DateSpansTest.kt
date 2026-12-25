package com.ark.spenderlog.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.util.Locale

class DateSpansTest {

    private fun dates(vararg dayOfMonth: Int): Set<LocalDate> =
        dayOfMonth.map { LocalDate.of(2024, 10, it) }.toSet()

    @Test
    fun `consecutive days collapse into one span`() {
        val spans = groupIntoDateSpans(dates(5, 6, 7, 8, 9, 10))
        assertEquals(1, spans.size)
        assertEquals(LocalDate.of(2024, 10, 5), spans[0].start)
        assertEquals(LocalDate.of(2024, 10, 10), spans[0].end)
        assertEquals(6, spans[0].dayCount)
    }

    @Test
    fun `disjoint ranges stay separate`() {
        val all = dates(5, 6, 7, 8, 9, 10, 14, 15, 16, 30) +
            setOf(LocalDate.of(2024, 11, 2), LocalDate.of(2024, 12, 3))
        val spans = groupIntoDateSpans(all)
        assertEquals(5, spans.size)
        assertEquals(listOf(6, 3, 1, 1, 1), spans.map { it.dayCount })
        assertEquals(LocalDate.of(2024, 10, 5), spans[0].start)
        assertEquals(LocalDate.of(2024, 10, 10), spans[0].end)
        assertEquals(LocalDate.of(2024, 10, 14), spans[1].start)
        assertEquals(LocalDate.of(2024, 10, 30), spans[2].start)
        assertEquals(LocalDate.of(2024, 11, 2), spans[3].start)
        assertEquals(LocalDate.of(2024, 12, 3), spans[4].start)
    }

    @Test
    fun `long spans show as a range but short spans stay as single days`() {
        val long = DateSpan(LocalDate.of(2024, 10, 5), LocalDate.of(2024, 11, 20))
        assertEquals("Oct 5 â€“ Nov 20", formatDateSpan(long, Locale.ENGLISH))

        val twoDays = DateSpan(LocalDate.of(2024, 10, 5), LocalDate.of(2024, 10, 6))
        assertEquals("Oct 5", formatDateSpan(twoDays, Locale.ENGLISH))

        val threeDays = DateSpan(LocalDate.of(2024, 10, 5), LocalDate.of(2024, 10, 7))
        assertEquals("Oct 5 â€“ Oct 7", formatDateSpan(threeDays, Locale.ENGLISH))
    }

    @Test
    fun `range label includes years when it crosses a year boundary`() {
        val span = DateSpan(LocalDate.of(2024, 12, 30), LocalDate.of(2025, 1, 2))
        assertEquals("Dec 30, 2024 â€“ Jan 2, 2025", formatDateSpan(span, Locale.ENGLISH))
    }

    @Test
    fun `empty input produces no spans`() {
        assertEquals(emptyList<DateSpan>(), groupIntoDateSpans(emptySet<LocalDate>()))
    }
}

