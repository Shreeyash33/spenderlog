package com.example.budgetwidget.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class DailyRefreshSchedulerTest {

    @Test
    fun `next midnight is always after now`() {
        val now = System.currentTimeMillis()
        val next = DailyRefreshScheduler.nextMidnightMillis()
        assertTrue("next midnight $next must be after now $now", next > now)
    }

    @Test
    fun `next midnight falls at zero hour minute second millisecond in system zone`() {
        val cal = Calendar.getInstance()
        cal.timeInMillis = DailyRefreshScheduler.nextMidnightMillis()
        assertEquals(0, cal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, cal.get(Calendar.MINUTE))
        assertEquals(0, cal.get(Calendar.SECOND))
        assertEquals(0, cal.get(Calendar.MILLISECOND))
    }

    @Test
    fun `next midnight is within 25 hours of now`() {
        val now = System.currentTimeMillis()
        val next = DailyRefreshScheduler.nextMidnightMillis()
        val diffHours = (next - now) / (1000 * 60 * 60.0)
        assertTrue("next midnight should be within 25 hours, was $diffHours hours", diffHours <= 25.0)
    }
}
