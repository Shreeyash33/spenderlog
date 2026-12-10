package com.example.budgetwidget.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToLong

/**
 * "How long to save data": every transaction keeps its exact timestamp, so ageing out is just a
 * matter of moving the cutoff forward. A retention of [FOREVER] (0) disables deletion entirely.
 *
 * The slider travels a logarithmic scale so one month is as easy to pick as one hundred years.
 */
object RetentionPolicy {

    const val FOREVER = 0L
    const val MIN_MONTHS = 1L
    const val MAX_MONTHS = 1200L // 100 years

    fun normalizeMonths(value: Long): Long {
        return if (value <= 0L) FOREVER else value.coerceIn(MIN_MONTHS, MAX_MONTHS)
    }

    /** The first day that is still kept, or null when nothing is ever deleted. */
    fun cutoffDate(
        months: Long,
        nowMillis: Long,
        zone: ZoneId = ZoneId.systemDefault()
    ): LocalDate? {
        if (months <= 0L) return null
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        return today.minusMonths(months.coerceAtMost(MAX_MONTHS))
    }

    fun cutoffMillis(
        months: Long,
        nowMillis: Long,
        zone: ZoneId = ZoneId.systemDefault()
    ): Long? {
        return cutoffDate(months, nowMillis, zone)
            ?.atStartOfDay(zone)
            ?.toInstant()
            ?.toEpochMilli()
    }

    fun isExpired(
        timestamp: Long,
        months: Long,
        nowMillis: Long,
        zone: ZoneId = ZoneId.systemDefault()
    ): Boolean {
        val cutoff = cutoffMillis(months, nowMillis, zone) ?: return false
        return timestamp < cutoff
    }

    fun label(months: Long): String {
        if (months <= 0L) return "Keep everything"
        val safe = months.coerceAtMost(MAX_MONTHS)
        if (safe < 12L) return if (safe == 1L) "1 month" else "$safe months"
        val years = safe / 12L
        val remainder = safe % 12L
        val yearText = if (years == 1L) "1 year" else "$years years"
        if (remainder == 0L) return yearText
        val monthText = if (remainder == 1L) "1 month" else "$remainder months"
        return "$yearText $monthText"
    }

    fun monthsToSlider(months: Long): Float {
        val safe = months.coerceIn(MIN_MONTHS, MAX_MONTHS).toDouble()
        return (ln(safe) / ln(MAX_MONTHS.toDouble())).toFloat().coerceIn(0f, 1f)
    }

    fun sliderToMonths(position: Float): Long {
        val t = position.coerceIn(0f, 1f).toDouble()
        val months = exp(t * ln(MAX_MONTHS.toDouble())).roundToLong()
        return months.coerceIn(MIN_MONTHS, MAX_MONTHS)
    }

    suspend fun pruneExpired(
        dao: TransactionDao,
        months: Long,
        nowMillis: Long = System.currentTimeMillis()
    ): Int {
        val cutoff = cutoffMillis(months, nowMillis) ?: return 0
        return dao.deleteOlderThan(cutoff)
    }

    /** Prunes both expenditure and savings, returning the combined number of removed records. */
    suspend fun pruneExpired(
        transactionDao: TransactionDao,
        savingsDao: SavingsDao,
        months: Long,
        nowMillis: Long = System.currentTimeMillis()
    ): Int {
        val cutoff = cutoffMillis(months, nowMillis) ?: return 0
        return transactionDao.deleteOlderThan(cutoff) + savingsDao.deleteOlderThan(cutoff)
    }
}
