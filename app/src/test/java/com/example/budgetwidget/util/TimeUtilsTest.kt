package com.example.budgetwidget.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class TimeUtilsTest {

    private val ny = ZoneId.of("America/New_York")
    private val kathmandu = ZoneId.of("Asia/Kathmandu")

    @Test
    fun `spring forward day is 23 hours`() {
        val day = LocalDate.of(2026, 3, 8)
        val start = dayStartMillisForDate(day, ny)
        val end = dayEndMillisForDate(day, ny)
        assertEquals(23L * 60 * 60 * 1000, end - start + 1)
    }

    @Test
    fun `fall back day is 25 hours`() {
        val day = LocalDate.of(2026, 11, 1)
        val start = dayStartMillisForDate(day, ny)
        val end = dayEndMillisForDate(day, ny)
        assertEquals(25L * 60 * 60 * 1000, end - start + 1)
    }

    @Test
    fun `non DST zone day is 24 hours`() {
        val day = LocalDate.of(2026, 6, 15)
        val start = dayStartMillisForDate(day, kathmandu)
        val end = dayEndMillisForDate(day, kathmandu)
        assertEquals(24L * 60 * 60 * 1000, end - start + 1)
    }

    @Test
    fun `day boundaries are calendar days not fixed 24 hour windows`() {
        val day = LocalDate.of(2026, 3, 8)
        val fixed24h = dayStartMillisForDate(day, ny) + 86_400_000L - 1
        val calendarEnd = dayEndMillisForDate(day, ny)
        assertEquals(false, fixed24h == calendarEnd)
    }
}
