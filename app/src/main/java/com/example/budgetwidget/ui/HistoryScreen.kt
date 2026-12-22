package com.example.budgetwidget.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.budgetwidget.data.BudgetPeriodEntity
import com.example.budgetwidget.data.SavingsEntity
import com.example.budgetwidget.data.Settings
import com.example.budgetwidget.data.TransactionEntity
import com.example.budgetwidget.ui.theme.GlassCard
import com.example.budgetwidget.ui.theme.GlassDivider
import com.example.budgetwidget.ui.theme.GlassHeader
import com.example.budgetwidget.ui.theme.GlassPanel
import com.example.budgetwidget.util.formatMoney
import com.example.budgetwidget.util.formatTime
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

private data class DayEntry(
    val date: LocalDate,
    val transactions: List<TransactionEntity>,
    val total: Double,
    val budgetPeriod: BudgetPeriodEntity? = null,
    val savingsPeriod: SavingsEntity? = null
)

private data class MonthEntry(
    val yearMonth: YearMonth,
    val days: List<DayEntry>
) {
    val total: Double get() = days.sumOf { it.total }
    val count: Int get() = days.sumOf { it.transactions.size }
}

private val historyLocale = Locale.ENGLISH
private val dayRowFormatter = DateTimeFormatter.ofPattern("EEE d MMM", historyLocale)
private val monthHeaderFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", historyLocale)
private val modalTitleFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy", historyLocale)

private sealed interface HistoryDeleteTarget {
    data class Day(val date: LocalDate) : HistoryDeleteTarget
    data class Month(val yearMonth: YearMonth) : HistoryDeleteTarget
}

/** Inclusive millis range for the target, honouring the device time zone. */
private fun HistoryDeleteTarget.inclusiveRangeMillis(zone: ZoneId): Pair<Long, Long> = when (this) {
    is HistoryDeleteTarget.Day -> {
        val start = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1
        start to end
    }
    is HistoryDeleteTarget.Month -> {
        val start = yearMonth.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val end = yearMonth.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1
        start to end
    }
}

/**
 * Fires [onLongPress] after a 2-second press, cancelling on release or movement.
 *
 * [fired] is reset on every new down and set when the long press actually fires so
 * the row's normal `clickable` lambda can ignore (and clear) the trailing tap.
 */
private fun Modifier.historyLongPress(
    fired: MutableState<Boolean>,
    onLongPress: () -> Unit
): Modifier = pointerInput(Unit) {
    val moveThreshold = viewConfiguration.touchSlop * 2f
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        fired.value = false
        val timedOut = withTimeoutOrNull(2000L) {
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) break
                val dx = change.position.x - down.position.x
                val dy = change.position.y - down.position.y
                if (dx * dx + dy * dy > moveThreshold * moveThreshold) break
            }
            Unit
        } == null
        if (timedOut) {
            fired.value = true
            onLongPress()
        }
    }
}

@Composable
fun HistoryScreen(
    modifier: Modifier,
    viewModel: AppViewModel,
    settings: Settings,
    transactions: List<TransactionEntity>,
    savings: List<SavingsEntity>,
    budgetPeriods: List<BudgetPeriodEntity>
) {
    val zone = ZoneId.systemDefault()
    val monthEntries: List<MonthEntry> = remember(transactions, savings, budgetPeriods) {
        transactions
            .groupBy { Instant.ofEpochMilli(it.timestamp).atZone(zone).toLocalDate() }
            .map { (date, dayTransactions) ->
                // Find the budget period for this day
                val bp = budgetPeriods.firstOrNull { b ->
                    val bpDate = Instant.ofEpochMilli(b.periodStart).atZone(zone).toLocalDate()
                    val bpEnd = when (b.periodType) {
                        "DAILY" -> bpDate
                        "WEEKLY" -> bpDate.with(TemporalAdjusters.nextOrSame(java.time.DayOfWeek.SUNDAY))
                        "MONTHLY" -> bpDate.withDayOfMonth(bpDate.lengthOfMonth())
                        else -> bpDate
                    }
                    bpDate == date || (bpDate.isBefore(date) && bpEnd.isAfter(date)) || bpEnd == date
                }
                // Find savings for this day's period
                val periodStartMillis = bp?.periodStart ?: 0L
                val periodEndMillis = when (bp?.periodType) {
                    "DAILY" -> Instant.ofEpochMilli(periodStartMillis).atZone(zone).toLocalDate()
                        .plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1
                    "WEEKLY" -> Instant.ofEpochMilli(periodStartMillis).atZone(zone).toLocalDate()
                        .with(TemporalAdjusters.nextOrSame(java.time.DayOfWeek.SUNDAY))
                        .plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1
                    "MONTHLY" -> Instant.ofEpochMilli(periodStartMillis).atZone(zone).toLocalDate()
                        .withDayOfMonth(
                            Instant.ofEpochMilli(periodStartMillis).atZone(zone).toLocalDate()
                                .lengthOfMonth()
                        ).plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1
                    else -> 0L
                }
                val periodSavings = if (periodStartMillis > 0 && periodEndMillis > 0) {
                    savings.firstOrNull { s ->
                        s.timestamp >= periodStartMillis && s.timestamp <= periodEndMillis
                    }
                } else {
                    null
                }
                DayEntry(
                    date = date,
                    transactions = dayTransactions.sortedByDescending { it.timestamp },
                    total = dayTransactions.sumOf { it.amount },
                    budgetPeriod = bp,
                    savingsPeriod = periodSavings
                )
            }
            .sortedByDescending { it.date }
            .groupBy { YearMonth.from(it.date) }
            .toList()
            .sortedByDescending { it.first }
            .map { (yearMonth, days) -> MonthEntry(yearMonth, days) }
    }
    val dayMap: Map<String, DayEntry> = remember(monthEntries) {
        monthEntries.flatMap { it.days }.associateBy { it.date.toString() }
    }

    var expandedMonthsCsv by rememberSaveable {
        mutableStateOf(YearMonth.now().toString())
    }
    val expandedMonths = expandedMonthsCsv.split(",").filter { it.isNotEmpty() }.toSet()

    var selectedDayIso by rememberSaveable { mutableStateOf<String?>(null) }
    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var deletingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var editingBudget by remember { mutableStateOf<BudgetPeriodEntity?>(null) }
    var budgetAmountText by remember { mutableStateOf("") }
    var pendingHistoryDelete by remember { mutableStateOf<HistoryDeleteTarget?>(null) }
    var pendingDeleteCount by remember { mutableStateOf<Int?>(null) }
    var pendingDeleteTotal by remember { mutableStateOf(0.0) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(pendingHistoryDelete) {
        val target = pendingHistoryDelete
        if (target == null) {
            pendingDeleteCount = null
            pendingDeleteTotal = 0.0
            return@LaunchedEffect
        }
        val (start, end) = target.inclusiveRangeMillis(zone)
        pendingDeleteCount = viewModel.countDataInRange(start, end)
        pendingDeleteTotal = transactions.filter { it.timestamp in start..end }.sumOf { it.amount }
    }

    val allTimeTotal = remember(transactions) {
        transactions.sumOf { it.amount }
    }
    val recordCount = transactions.size
    val subtitle = when {
        recordCount == 0 -> "Every spend you log lands here"
        else -> "$recordCount entries · ${settings.currencySymbol} ${formatMoney(allTimeTotal)} in total"
    }

    if (monthEntries.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 34.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.History,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(34.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Nothing logged yet",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Add a spend from a widget or from Home. Both show up in this tab.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    } else {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GlassHeader(title = "History", subtitle = subtitle)
            }
            monthEntries.forEach { month ->
                val monthKey = month.yearMonth.toString()
                val isExpanded = monthKey in expandedMonths
                item(key = "month-$monthKey") {
                    val monthLongPressFired = remember { mutableStateOf(false) }
                    GlassCard(contentPadding = PaddingValues(0.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .historyLongPress(monthLongPressFired) {
                                    pendingHistoryDelete = HistoryDeleteTarget.Month(month.yearMonth)
                                }
                                .clickable {
                                    if (monthLongPressFired.value) {
                                        monthLongPressFired.value = false
                                    } else {
                                        expandedMonthsCsv = (if (isExpanded) {
                                            expandedMonths - monthKey
                                        } else {
                                            expandedMonths + monthKey
                                        }).joinToString(",")
                                    }
                                }
                                .padding(horizontal = 20.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = month.yearMonth.format(monthHeaderFormatter),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (month.days.size == 1) "1 day · ${month.count} entry"
                                    else "${month.days.size} days · ${month.count} entries",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "${settings.currencySymbol} ${formatMoney(month.total)}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowDown,
                                contentDescription = if (isExpanded) "Collapse" else "Expand",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .size(20.dp)
                                    .rotate(if (isExpanded) 0f else 180f)
                            )
                        }
                        if (isExpanded) {
                            GlassDivider(modifier = Modifier.padding(horizontal = 20.dp))
                            month.days.forEachIndexed { index, day ->
                                val dayLongPressFired = remember { mutableStateOf(false) }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .historyLongPress(dayLongPressFired) {
                                            pendingHistoryDelete = HistoryDeleteTarget.Day(day.date)
                                        }
                                        .clickable {
                                            if (dayLongPressFired.value) {
                                                dayLongPressFired.value = false
                                            } else {
                                                selectedDayIso = day.date.toString()
                                            }
                                        }
                                        .padding(horizontal = 20.dp, vertical = 13.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = day.date.format(dayRowFormatter),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Column(
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "${settings.currencySymbol} ${formatMoney(day.total)}",
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontFeatureSettings = "tnum",
                                                fontWeight = FontWeight.Medium
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1
                                        )
                                        if (day.budgetPeriod != null) {
                                            Text(
                                                text = "Budget: ${settings.currencySymbol} ${formatMoney(day.budgetPeriod.amount)}",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1
                                            )
                                        } else {
                                            Text(
                                                text = "No budget set",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                                if (index < month.days.lastIndex) {
                                    GlassDivider(modifier = Modifier.padding(start = 20.dp, end = 20.dp))
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                    }
                }
            }
        }
    }

    selectedDayIso?.let { dayIso ->
        val dayEntry = dayMap[dayIso]
        if (dayEntry != null) {
            Dialog(
                onDismissRequest = { selectedDayIso = null },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                GlassPanel(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = dayEntry.date.format(modalTitleFormatter),
                                style = MaterialTheme.typography.titleLarge
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${settings.currencySymbol} ${formatMoney(dayEntry.total)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (dayEntry.budgetPeriod != null) {
                                    Text(
                                        text = " · Budget: ${settings.currencySymbol} ${formatMoney(dayEntry.budgetPeriod.amount)}",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.Medium
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    Text(
                                        text = " · No budget",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.Medium
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val editZone = ZoneId.systemDefault()
                                        val dayStart = dayEntry.date.atStartOfDay(editZone).toInstant().toEpochMilli()
                                        val existing = budgetPeriods.firstOrNull { bp ->
                                            bp.periodType == "DAILY" &&
                                                Instant.ofEpochMilli(bp.periodStart).atZone(editZone).toLocalDate() == dayEntry.date
                                        }
                                        editingBudget = existing ?: BudgetPeriodEntity(
                                            amount = 0.0,
                                            periodStart = dayStart,
                                            periodType = "DAILY"
                                        )
                                        budgetAmountText = existing?.amount?.toString() ?: ""
                                    },
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = "Edit budget",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = if (dayEntry.transactions.size == 1) "1 entry" else "${dayEntry.transactions.size} entries",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    GlassDivider()
                    Column(
                        modifier = Modifier
                            .heightIn(max = 400.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        dayEntry.transactions.forEachIndexed { index, transaction ->
                            if (index > 0) {
                                GlassDivider()
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "${settings.currencySymbol} ${formatMoney(transaction.amount)}",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = formatTime(transaction.timestamp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { editingTransaction = transaction },
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = "Edit",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { deletingTransaction = transaction },
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    if (dayEntry.savingsPeriod != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Saved this period:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.size(8.dp, 0.dp))
                            Text(
                                text = "${settings.currencySymbol} ${formatMoney(dayEntry.savingsPeriod.amount)}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { selectedDayIso = null }) {
                            Text("Close")
                        }
                    }
                }
            }
        }
    }

    editingTransaction?.let { transaction ->
        EditTransactionDialog(
            transaction = transaction,
            onDismiss = { editingTransaction = null },
            onSave = { id, amount, timestamp ->
                scope.launch {
                    viewModel.updateTransaction(id, amount, timestamp)
                    editingTransaction = null
                }
            },
            onDelete = {
                scope.launch {
                    viewModel.deleteTransaction(transaction)
                    editingTransaction = null
                }
            }
        )
    }

    deletingTransaction?.let { transaction ->
        AlertDialog(
            onDismissRequest = { deletingTransaction = null },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Delete transaction") },
            text = {
                Text(
                    "Delete ${settings.currencySymbol}${formatMoney(transaction.amount)} at ${formatTime(transaction.timestamp)}?"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            viewModel.deleteTransaction(transaction)
                            deletingTransaction = null
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deletingTransaction = null }) { Text("Back") }
            }
        )
    }

    editingBudget?.let { budgetPeriod ->
        val periodZone = ZoneId.systemDefault()
        val periodDate = Instant.ofEpochMilli(budgetPeriod.periodStart).atZone(periodZone).toLocalDate()
        AlertDialog(
            onDismissRequest = {
                editingBudget = null
                budgetAmountText = ""
            },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Edit budget for ${periodDate.format(modalTitleFormatter)}") },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = budgetAmountText,
                        onValueChange = { budgetAmountText = it },
                        label = { Text("Budget amount") },
                        placeholder = { Text("0.00") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val parsed = budgetAmountText.toDoubleOrNull() ?: 0.0
                        scope.launch {
                            viewModel.updateBudgetPeriod(
                                budgetPeriod.id,
                                parsed,
                                budgetPeriod.periodStart,
                                budgetPeriod.periodType
                            )
                            editingBudget = null
                            budgetAmountText = ""
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                ) { Text("Save") }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            editingBudget = null
                            budgetAmountText = ""
                        }
                    ) { Text("Cancel") }
                    Spacer(modifier = Modifier.size(8.dp, 0.dp))
                    TextButton(
                        onClick = {
                            scope.launch {
                                viewModel.deleteBudgetPeriod(budgetPeriod)
                                editingBudget = null
                                budgetAmountText = ""
                            }
                        },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) { Text("Delete") }
                }
            }
        )
    }

    pendingHistoryDelete?.let { target ->
        val (start, end) = target.inclusiveRangeMillis(zone)
        val count = pendingDeleteCount
        AlertDialog(
            onDismissRequest = { pendingHistoryDelete = null },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    when (target) {
                        is HistoryDeleteTarget.Day -> "Delete this day's data permanently?"
                        is HistoryDeleteTarget.Month -> "Delete this month's data permanently?"
                    }
                )
            },
            text = {
                Text(
                    when {
                        count == null -> "Checking how much data is in this range..."
                        count == 0 -> "There are no entries in this range. Nothing will be deleted."
                        else -> {
                            val noun = if (count == 1) "record" else "records"
                            val totalPart = if (pendingDeleteTotal != 0.0) {
                                " totalling ${settings.currencySymbol} ${formatMoney(pendingDeleteTotal)}"
                            } else {
                                ""
                            }
                            "This will permanently delete $count $noun$totalPart. This action cannot be undone."
                        }
                    }
                )
            },
            confirmButton = {
                TextButton(
                    enabled = count != null,
                    onClick = {
                        scope.launch {
                            if ((pendingDeleteCount ?: 0) > 0) {
                                viewModel.deleteDataInRange(start, end)
                            }
                            pendingHistoryDelete = null
                            selectedDayIso = null
                            editingTransaction = null
                            deletingTransaction = null
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) { Text("Confirm") }
            },
            dismissButton = {
                TextButton(onClick = { pendingHistoryDelete = null }) { Text("Cancel") }
            }
        )
    }

}


