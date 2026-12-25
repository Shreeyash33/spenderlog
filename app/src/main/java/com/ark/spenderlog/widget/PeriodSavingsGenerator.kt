package com.ark.spenderlog.widget

import android.database.sqlite.SQLiteConstraintException
import kotlinx.coroutines.flow.first
import com.ark.spenderlog.AppContainer
import com.ark.spenderlog.data.BudgetMode
import com.ark.spenderlog.data.BudgetPeriodEntity
import com.ark.spenderlog.data.Settings
import com.ark.spenderlog.data.SavingsEntity
import com.ark.spenderlog.util.periodBudget
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

internal data class PeriodSavingsResult(val processed: Int, val inserted: Int)

private enum class PeriodOutcome { INSERTED, ALREADY_PRESENT }

internal fun periodStartFor(mode: BudgetMode, date: LocalDate, weekStartDay: Int = 1): LocalDate = when (mode) {
    BudgetMode.DAILY -> date
    BudgetMode.WEEKLY -> date.with(TemporalAdjusters.previousOrSame(DayOfWeek.of(weekStartDay.coerceIn(1, 7))))
    BudgetMode.MONTHLY -> date.withDayOfMonth(1)
}

internal fun periodEndFor(mode: BudgetMode, date: LocalDate, weekStartDay: Int = 1): LocalDate = when (mode) {
    BudgetMode.DAILY -> date
    BudgetMode.WEEKLY -> {
        val endDay = if (weekStartDay == 1) 7 else weekStartDay - 1
        date.with(TemporalAdjusters.nextOrSame(DayOfWeek.of(endDay.coerceIn(1, 7))))
    }
    BudgetMode.MONTHLY -> date.withDayOfMonth(date.lengthOfMonth())
}

internal fun nextPeriodEndAfter(mode: BudgetMode, endDate: LocalDate): LocalDate = when (mode) {
    BudgetMode.DAILY -> endDate.plusDays(1)
    BudgetMode.WEEKLY -> endDate.plusDays(7)
    BudgetMode.MONTHLY -> {
        val nextMonth = endDate.plusMonths(1)
        nextMonth.withDayOfMonth(nextMonth.lengthOfMonth())
    }
}

internal fun missedPeriodEnds(
    mode: BudgetMode,
    lastProcessedEnd: LocalDate?,
    throughExclusive: LocalDate
): List<LocalDate> {
    if (lastProcessedEnd == null) return emptyList()
    if (lastProcessedEnd.isAfter(throughExclusive.minusDays(1))) return emptyList()
    val result = mutableListOf<LocalDate>()
    var end = nextPeriodEndAfter(mode, lastProcessedEnd)
    while (end.isBefore(throughExclusive)) {
        result.add(end)
        end = nextPeriodEndAfter(mode, end)
    }
    return result
}

internal suspend fun reconcileMissedPeriodSavings(
    container: AppContainer,
    through: LocalDate = LocalDate.now()
): PeriodSavingsResult {
    val zone = ZoneId.systemDefault()
    val settings = container.settingsRepository.observeSettings().first()
    val mode = BudgetMode.fromString(settings.budgetMode)
    val yesterday = through.minusDays(1)
    val lastRaw = container.settingsRepository.lastSavingsPeriodEnd.first()

    val ends: List<LocalDate> = if (lastRaw == 0L) {
        listOf(periodEndFor(mode, yesterday, settings.weekStartDay)).filter { it.isBefore(through) }
    } else {
        val lastProcessed = Instant.ofEpochMilli(lastRaw).atZone(zone).toLocalDate()
        val effectiveLast = if (lastProcessed.isAfter(yesterday)) yesterday else lastProcessed
        missedPeriodEnds(mode, effectiveLast, through)
    }

    var inserted = 0
    for (endDate in ends) {
        when (generateSavingsForPeriodEnd(container, mode, endDate, zone, settings)) {
            PeriodOutcome.INSERTED -> inserted++
            PeriodOutcome.ALREADY_PRESENT -> Unit
        }
        container.settingsRepository.setLastSavingsPeriodEnd(
            endDate.atStartOfDay(zone).toInstant().toEpochMilli()
        )
    }
    return PeriodSavingsResult(ends.size, inserted)
}

private suspend fun generateSavingsForPeriodEnd(
    container: AppContainer,
    mode: BudgetMode,
    endDate: LocalDate,
    zone: ZoneId,
    settings: Settings
): PeriodOutcome {
    val startDate = periodStartFor(mode, endDate, settings.weekStartDay)
    val startMillis = startDate.atStartOfDay(zone).toInstant().toEpochMilli()
    val endMillis = endOfDayMillis(endDate, zone)

    val existingBudget = container.budgetPeriodDao.getByPeriod(startMillis, mode.name)
    val budget = if (existingBudget != null) {
        existingBudget.amount
    } else {
        val override = container.settingsRepository.dayBudgetOverride.first()
        val computed = periodBudget(settings, override, startMillis)
        upsertBudgetPeriod(container, computed, startMillis, mode.name)
        computed
    }

    val expenses = container.transactionDao.sumBetween(startMillis, endMillis)
    val savingsAmount = budget - expenses
    val existing = container.savingsDao.getBetween(endMillis, endMillis)
    val hasGenerated = existing.any {
        it.origin == SavingsEntity.ORIGIN_GENERATED &&
            it.generatedPeriodStart == startMillis &&
            it.generatedPeriodType == mode.name
    }
    if (hasGenerated) return PeriodOutcome.ALREADY_PRESENT
    if (existing.any { it.origin == null && it.amount == savingsAmount }) {
        return PeriodOutcome.ALREADY_PRESENT
    }

    return try {
        container.savingsDao.insert(
            SavingsEntity(
                amount = savingsAmount,
                timestamp = endMillis,
                origin = SavingsEntity.ORIGIN_GENERATED,
                generatedPeriodStart = startMillis,
                generatedPeriodType = mode.name
            )
        )
        PeriodOutcome.INSERTED
    } catch (_: SQLiteConstraintException) {
        PeriodOutcome.ALREADY_PRESENT
    }
}

private suspend fun upsertBudgetPeriod(
    container: AppContainer,
    amount: Double,
    startMillis: Long,
    periodType: String
): Double {
    val existing = container.budgetPeriodDao.getByPeriod(startMillis, periodType)
    if (existing != null) return existing.amount
    return try {
        container.budgetPeriodDao.insert(
            BudgetPeriodEntity(amount = amount, periodStart = startMillis, periodType = periodType)
        )
        amount
    } catch (_: SQLiteConstraintException) {
        container.budgetPeriodDao.getByPeriod(startMillis, periodType)?.amount ?: amount
    }
}

private fun endOfDayMillis(date: LocalDate, zone: ZoneId): Long {
    return date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1
}
