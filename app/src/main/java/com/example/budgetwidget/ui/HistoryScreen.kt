package com.example.budgetwidget.ui

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.budgetwidget.data.Settings
import com.example.budgetwidget.data.TransactionEntity
import com.example.budgetwidget.ui.theme.GlassCard
import com.example.budgetwidget.ui.theme.GlassDivider
import com.example.budgetwidget.ui.theme.GlassHeader
import com.example.budgetwidget.ui.theme.GlassPanel
import com.example.budgetwidget.util.formatMoney
import com.example.budgetwidget.util.formatTime
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private data class DayEntry(
    val date: LocalDate,
    val transactions: List<TransactionEntity>,
    val total: Double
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

@Composable
fun HistoryScreen(
    modifier: Modifier,
    viewModel: AppViewModel,
    settings: Settings,
    transactions: List<TransactionEntity>
) {
    val zone = ZoneId.systemDefault()
    val monthEntries: List<MonthEntry> = remember(transactions) {
        transactions
            .groupBy { Instant.ofEpochMilli(it.timestamp).atZone(zone).toLocalDate() }
            .map { (date, dayTransactions) ->
                DayEntry(
                    date = date,
                    transactions = dayTransactions.sortedByDescending { it.timestamp },
                    total = dayTransactions.sumOf { it.amount }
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
    val scope = rememberCoroutineScope()
    val allTimeTotal = remember(transactions) { transactions.sumOf { it.amount } }
    val subtitle = when {
        transactions.isEmpty() -> "Every spend you log lands here"
        transactions.size == 1 -> "1 transaction · ${settings.currencySymbol} ${formatMoney(allTimeTotal)} in total"
        else -> "${transactions.size} transactions · ${settings.currencySymbol} ${formatMoney(allTimeTotal)} in total"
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
                    text = "Add a spend from a widget or Quick Input and it will show up here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    } else {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GlassHeader(title = "History", subtitle = subtitle)
            }
            monthEntries.forEach { month ->
                val monthKey = month.yearMonth.toString()
                val isExpanded = monthKey in expandedMonths
                item(key = "month-$monthKey") {
                    GlassCard(contentPadding = PaddingValues(0.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    expandedMonthsCsv = (if (isExpanded) {
                                        expandedMonths - monthKey
                                    } else {
                                        expandedMonths + monthKey
                                    }).joinToString(",")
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
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selectedDayIso = day.date.toString() }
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
                                    Text(
                                        text = "${settings.currencySymbol} ${formatMoney(day.total)}",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFeatureSettings = "tnum",
                                            fontWeight = FontWeight.Medium
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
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
                            Text(
                                text = "${settings.currencySymbol} ${formatMoney(dayEntry.total)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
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
}
