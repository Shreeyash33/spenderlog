package com.example.budgetwidget.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class RetentionPolicyTest {

    private val zone = ZoneId.of("Asia/Kathmandu")
    private val now = ZonedDateTime.of(2026, 11, 15, 14, 30, 0, 0, zone)
        .toInstant()
        .toEpochMilli()

    private fun cutoff(months: Long) = RetentionPolicy.cutoffDate(months, now, zone)

    @Test
    fun `zero months means keep forever`() {
        assertNull(cutoff(0))
        assertFalse(RetentionPolicy.isExpired(0L, 0, now, zone))
        assertEquals(0L, RetentionPolicy.normalizeMonths(0))
        assertEquals(0L, RetentionPolicy.normalizeMonths(-5))
    }

    @Test
    fun `one month cutoff keeps the matching day of the previous month`() {
        assertEquals(LocalDate.of(2026, 10, 15), cutoff(1))
    }

    @Test
    fun `one year cutoff`() {
        assertEquals(LocalDate.of(2025, 11, 15), cutoff(12))
    }

    @Test
    fun `hundred years cutoff`() {
        assertEquals(LocalDate.of(1926, 11, 15), cutoff(1200))
    }

    @Test
    fun `month end clamps to the last valid day`() {
        val marchEnd = ZonedDateTime.of(2026, 3, 31, 9, 0, 0, 0, zone)
            .toInstant()
            .toEpochMilli()
        assertEquals(
            LocalDate.of(2026, 2, 28),
            RetentionPolicy.cutoffDate(1, marchEnd, zone)
        )
    }

    @Test
    fun `cutoff millis is midnight of the cutoff day`() {
        val expected = LocalDate.of(2026, 10, 15)
            .atStartOfDay(zone)
            .toInstant()
            .toEpochMilli()
        assertEquals(expected, RetentionPolicy.cutoffMillis(1, now, zone))
    }

    @Test
    fun `expiry is strict about the cutoff instant`() {
        val cutoffMillis = RetentionPolicy.cutoffMillis(1, now, zone)!!
        assertTrue(RetentionPolicy.isExpired(cutoffMillis - 1, 1, now, zone))
        assertFalse(RetentionPolicy.isExpired(cutoffMillis, 1, now, zone))
        assertFalse(RetentionPolicy.isExpired(now, 1, now, zone))
    }

    @Test
    fun `retention months are clamped to the supported range`() {
        assertEquals(1L, RetentionPolicy.normalizeMonths(1))
        assertEquals(1200L, RetentionPolicy.normalizeMonths(9999))
        assertEquals(cutoff(1200), cutoff(9999))
    }

    @Test
    fun `labels read naturally`() {
        assertEquals("Keep everything", RetentionPolicy.label(0))
        assertEquals("1 month", RetentionPolicy.label(1))
        assertEquals("11 months", RetentionPolicy.label(11))
        assertEquals("1 year", RetentionPolicy.label(12))
        assertEquals("1 year 1 month", RetentionPolicy.label(13))
        assertEquals("1 year 6 months", RetentionPolicy.label(18))
        assertEquals("10 years", RetentionPolicy.label(120))
        assertEquals("100 years", RetentionPolicy.label(1200))
    }

    @Test
    fun `slider endpoints map to one month and one hundred years`() {
        assertEquals(0f, RetentionPolicy.monthsToSlider(1), 0.0001f)
        assertEquals(1f, RetentionPolicy.monthsToSlider(1200), 0.0001f)
        assertEquals(1L, RetentionPolicy.sliderToMonths(0f))
        assertEquals(1200L, RetentionPolicy.sliderToMonths(1f))
    }

    @Test
    fun `slider round trips common retention choices`() {
        listOf(1L, 3L, 6L, 12L, 24L, 60L, 120L, 600L, 1200L).forEach { months ->
            val positioned = RetentionPolicy.monthsToSlider(months)
            assertEquals(months, RetentionPolicy.sliderToMonths(positioned))
        }
    }

    @Test
    fun `slider is monotonic`() {
        var previous = 0L
        (0..20).forEach { step ->
            val months = RetentionPolicy.sliderToMonths(step / 20f)
            assertTrue("$months should be >= $previous", months >= previous)
            previous = months
        }
    }
}
