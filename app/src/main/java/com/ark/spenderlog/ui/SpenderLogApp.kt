package com.ark.spenderlog.ui

import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ark.spenderlog.AppContainer
import com.ark.spenderlog.BudgetViewModel
import com.ark.spenderlog.data.DayBudgetOverride
import com.ark.spenderlog.data.RetentionPolicy
import com.ark.spenderlog.data.BudgetPeriodEntity
import com.ark.spenderlog.data.SavingsEntity
import com.ark.spenderlog.data.Settings
import com.ark.spenderlog.data.TransactionEntity
import com.ark.spenderlog.data.decodeCsv
import com.ark.spenderlog.data.encodeCsv
import com.ark.spenderlog.data.readCsvText
import com.ark.spenderlog.ui.theme.AppBackground
import com.ark.spenderlog.ui.theme.GlassDivider
import com.ark.spenderlog.ui.theme.GlassHeader
import com.ark.spenderlog.ui.theme.GlassPalette
import com.ark.spenderlog.ui.theme.LocalGlassPalette
import com.ark.spenderlog.util.dayEndMillis
import com.ark.spenderlog.util.dayStartMillis
import com.ark.spenderlog.widget.TrackingReminderScheduler
import com.ark.spenderlog.util.dayEndMillisForDate
import com.ark.spenderlog.util.dayStartMillisForDate
import com.ark.spenderlog.widget.updateWidget
import kotlinx.coroutines.Dispatchers
import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Maximum CSV import size to avoid out-of-memory on very large files. */
private const val MAX_IMPORT_BYTES = 5_000_000L // 5 MB

class AppViewModel(private val container: AppContainer) : ViewModel() {

    private val budgetViewModel = BudgetViewModel(container)

    fun observeSettings(): Flow<Settings> = budgetViewModel.observeSettings()

    fun observeTransactions(): Flow<List<TransactionEntity>> = budgetViewModel.observeTransactions()

    fun observeSavings(): Flow<List<SavingsEntity>> = budgetViewModel.observeSavings()

    fun observeBudgetPeriods(): Flow<List<BudgetPeriodEntity>> = budgetViewModel.observeBudgetPeriods()

    suspend fun addSavings(amount: Double, timestamp: Long) {
        budgetViewModel.addSavings(amount, timestamp)
    }

    suspend fun updateSavings(id: Long, amount: Double, timestamp: Long) {
        budgetViewModel.updateSavings(id, amount, timestamp)
    }

    suspend fun deleteSavings(saving: SavingsEntity) {
        budgetViewModel.deleteSavings(saving)
    }

    suspend fun saveBudgetPeriod(amount: Double, periodStart: Long, periodType: String) {
        upsertBudgetPeriod(amount, periodStart, periodType, 0L)
        refreshWidget()
    }

    suspend fun updateBudgetPeriod(id: Long, amount: Double, periodStart: Long, periodType: String) {
        upsertBudgetPeriod(amount, periodStart, periodType, id)
        refreshWidget()
    }

    private suspend fun upsertBudgetPeriod(
        amount: Double,
        periodStart: Long,
        periodType: String,
        id: Long
    ) {
        container.database.withTransaction {
            val existing = container.budgetPeriodDao.getByPeriod(periodStart, periodType)
            if (existing != null) {
                if (existing.id == id) {
                    container.budgetPeriodDao.update(
                        BudgetPeriodEntity(id = id, amount = amount, periodStart = periodStart, periodType = periodType)
                    )
                } else {
                    container.budgetPeriodDao.update(
                        BudgetPeriodEntity(
                            id = existing.id,
                            amount = amount,
                            periodStart = periodStart,
                            periodType = periodType
                        )
                    )
                    when { id != 0L && id != existing.id -> container.budgetPeriodDao.deleteById(id); else -> Unit }
                }
            } else {
                val byId: BudgetPeriodEntity? = when { id == 0L -> null; else -> container.budgetPeriodDao.getById(id) }
                if (byId == null) {
                    container.budgetPeriodDao.insert(
                        BudgetPeriodEntity(amount = amount, periodStart = periodStart, periodType = periodType)
                    )
                } else {
                    container.budgetPeriodDao.update(
                        BudgetPeriodEntity(
                            id = id,
                            amount = amount,
                            periodStart = periodStart,
                            periodType = periodType
                        )
                    )
                }
            }
        }
    }

    suspend fun deleteBudgetPeriod(budgetPeriod: BudgetPeriodEntity) {
        container.budgetPeriodDao.delete(budgetPeriod)
        refreshWidget()
    }

    suspend fun getBudgetPeriodsBetween(start: Long, end: Long): List<BudgetPeriodEntity> {
        return container.budgetPeriodDao.getBetween(start, end)
    }

    suspend fun addTransaction(amount: Double, timestamp: Long) {
        budgetViewModel.addTransaction(amount, timestamp)
        refreshWidget()
    }

    suspend fun updateTransaction(id: Long, amount: Double, timestamp: Long) {
        budgetViewModel.updateTransaction(id, amount, timestamp)
        refreshWidget()
    }

    suspend fun deleteTransaction(t: TransactionEntity) {
        budgetViewModel.deleteTransaction(t)
        refreshWidget()
    }

    suspend fun getDaySum(dayStart: Long, dayEnd: Long): Double {
        return budgetViewModel.getDaySum(dayStart, dayEnd)
    }

    suspend fun getBetween(start: Long, end: Long): List<TransactionEntity> {
        return budgetViewModel.getBetween(start, end)
    }

    suspend fun saveCurrencySymbol(value: String) {
        container.settingsRepository.setCurrencySymbol(value)
        refreshWidget()
    }

    suspend fun saveProfileName(value: String) {
        container.settingsRepository.setProfileName(value)
    }

    suspend fun saveTrackingStartDate(millis: Long) {
        container.settingsRepository.setTrackingStartDate(millis)
    }

    suspend fun saveBudgetMode(value: String) {
        container.settingsRepository.setBudgetMode(value)
        refreshWidget()
    }

    suspend fun saveBudgetLimit(value: Double) {
        container.settingsRepository.setBudgetLimit(value)
        refreshWidget()
    }

    suspend fun savePresets(value: String) {
        container.settingsRepository.setPresets(value)
        refreshWidget()
    }

    suspend fun saveNoBudgetDays(value: String) {
        container.settingsRepository.setNoBudgetDays(value)
        refreshWidget()
    }

    suspend fun saveWeekendDays(value: String) {
        container.settingsRepository.setWeekendDays(value)
        refreshWidget()
    }

    suspend fun saveWeekendNoBudget(value: Boolean) {
        container.settingsRepository.setWeekendNoBudget(value)
        refreshWidget()
    }

    suspend fun saveThemeMode(value: String) {
        container.settingsRepository.setThemeMode(value)
    }

    suspend fun saveWidgetTheme(value: String) {
        container.settingsRepository.setWidgetTheme(value)
        refreshWidget()
    }

    suspend fun saveBudgetControl(value: String) {
        container.settingsRepository.setBudgetControl(value)
        refreshWidget()
    }

    suspend fun saveBudgetA(value: Double) {
        container.settingsRepository.setBudgetA(value)
        refreshWidget()
    }

    suspend fun saveBudgetB(value: Double) {
        container.settingsRepository.setBudgetB(value)
        refreshWidget()
    }

    suspend fun saveBudgetC(value: Double) {
        container.settingsRepository.setBudgetC(value)
        refreshWidget()
    }

    suspend fun saveRetentionMonths(value: Long) {
        container.settingsRepository.setRetentionMonths(RetentionPolicy.normalizeMonths(value))
    }

    suspend fun saveReminderEnabled(value: Boolean) {
        container.settingsRepository.setReminderEnabled(value)
        if (value) {
            TrackingReminderScheduler.schedule(
                container.appContext,
                container.settingsRepository.reminderHour.first(),
                container.settingsRepository.reminderMinute.first()
            )
        } else {
            TrackingReminderScheduler.cancel(container.appContext)
        }
    }

    suspend fun saveSavingsMode(value: String) {
        container.settingsRepository.setSavingsMode(value)
        refreshWidget()
    }

    suspend fun saveSavingsAmount(value: Double) {
        container.settingsRepository.setSavingsAmount(value)
        refreshWidget()
    }

    suspend fun saveUseDST(value: Boolean) {
        container.settingsRepository.setUseDST(value)
        refreshWidget()
    }

    suspend fun countOlderThan(months: Long): Int {
        val cutoff = RetentionPolicy.cutoffMillis(months, System.currentTimeMillis()) ?: return 0
        return container.transactionDao.countOlderThan(cutoff) +
            container.savingsDao.countOlderThan(cutoff)
    }

    /** Deletes everything past the saved retention window; returns how many records were removed. */
    suspend fun saveAllSettings(settings: Settings) {
        container.settingsRepository.saveSettings(settings)
    }

    suspend fun saveSettingsAndPrune(settings: Settings): Int {
        container.settingsRepository.saveSettings(settings)
        val months = container.settingsRepository.retentionMonths.first()
        val removed = RetentionPolicy.pruneExpired(
            container.database,
            container.transactionDao,
            container.savingsDao,
            months
        )
        refreshWidget()
        return removed
    }

    suspend fun pruneExpiredData(): Int {
        val months = container.settingsRepository.retentionMonths.first()
        val removed = RetentionPolicy.pruneExpired(
            container.database,
            container.transactionDao,
            container.savingsDao,
            months
        )
        if (removed > 0) refreshWidget()
        return removed
    }

    suspend fun countAllData(): Int =
        container.transactionDao.countAll() + container.savingsDao.countAll()

    suspend fun countDataInRange(start: Long, end: Long): Int =
        container.transactionDao.countBetween(start, end) +
            container.savingsDao.countBetween(start, end)

    /** Deletes every expenditure and saving; returns how many records were removed. */
    suspend fun deleteAllData(): Int {
        val removed = container.database.withTransaction {
            container.transactionDao.deleteAll() + container.savingsDao.deleteAll()
        }
        if (removed > 0) refreshWidget()
        dataStatus = "Deleted $removed ${recordNoun(removed)}"
        return removed
    }

    /** Deletes expenditure and savings in an inclusive millisecond range. */
    suspend fun deleteDataInRange(start: Long, end: Long): Int {
        val removed = container.database.withTransaction {
            container.transactionDao.deleteBetween(start, end) +
                container.savingsDao.deleteBetween(start, end)
        }
        if (removed > 0) refreshWidget()
        dataStatus = "Deleted $removed ${recordNoun(removed)}"
        return removed
    }

    private fun recordNoun(count: Int): String = if (count == 1) "record" else "records"

    suspend fun saveWidgetButtonSize(widthDp: Int, heightDp: Int) {
        container.settingsRepository.setWidgetButtonSize(widthDp, heightDp)
        refreshWidget()
    }

    suspend fun setDayBudgetOverride(value: Double) {
        container.settingsRepository.setDayBudgetOverride(value)
        refreshWidget()
    }

    fun observeDayOverride(): Flow<DayBudgetOverride?> = container.settingsRepository.dayBudgetOverride

    var dataStatus by mutableStateOf<String?>(null)
        private set

    fun exportCsvTo(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val rows = container.transactionDao.getAll()
                val output = container.appContext.contentResolver.openOutputStream(uri, "wt")
                if (output == null) {
                    dataStatus = "Export failed"
                    return@launch
                }
                output.use { out ->
                    out.write(encodeCsv(rows).toByteArray(Charsets.UTF_8))
                    out.flush()
                }
                dataStatus = "Exported ${rows.size} transactions"
            } catch (e: Exception) {
                dataStatus = "Export failed: ${e.message}"
            }
        }
    }

    fun importCsvFrom(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val input = container.appContext.contentResolver.openInputStream(uri)
                if (input == null) {
                    dataStatus = "Import failed"
                    return@launch
                }
                val text = input.use { readCsvText(it, MAX_IMPORT_BYTES) }
                if (text == null) {
                    dataStatus = "Import failed: file too large"
                    return@launch
                }
                val parsed = decodeCsv(text)
                if (parsed.invalid > 0 && parsed.rows.isEmpty()) {
                    dataStatus = "Import failed: no valid rows found (${parsed.invalid} invalid)"
                    return@launch
                }
                val seen = mutableSetOf<Pair<Long, Double>>()
                val toInsert = mutableListOf<TransactionEntity>()
                var skipped = 0
                for ((timestamp, amount) in parsed.rows) {
                    val key = timestamp to amount
                    if (!seen.add(key)) {
                        skipped++
                        continue
                    }
                    if (container.transactionDao.exists(timestamp, amount)) {
                        skipped++
                        continue
                    }
                    toInsert.add(TransactionEntity(amount = amount, timestamp = timestamp))
                }
                if (toInsert.isEmpty()) {
                    dataStatus = "Imported 0, skipped $skipped duplicate(s), ${parsed.invalid} invalid"
                    return@launch
                }
                container.transactionDao.insertAll(toInsert)
                val months = container.settingsRepository.retentionMonths.first()
                val removed = RetentionPolicy.pruneExpired(
                    container.database,
                    container.transactionDao,
                    container.savingsDao,
                    months
                )
                refreshWidget()
                val removedNote = if (removed > 0) ", removed $removed old" else ""
                dataStatus = "Imported ${toInsert.size}, skipped $skipped duplicate(s), ${parsed.invalid} invalid$removedNote"
            } catch (e: Exception) {
                dataStatus = "Import failed: ${e.message}"
            }
        }
    }

    private fun refreshWidget() {
        updateWidget(container.appContext)
    }

    suspend fun getSpentToday(): Double {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        return getDaySum(dayStartMillisForDate(today, zone), dayEndMillisForDate(today, zone))
    }

    suspend fun getSpentForDay(timestamp: Long): Double {
        val zone = ZoneId.systemDefault()
        val date = Instant.ofEpochMilli(timestamp).atZone(zone).toLocalDate()
        return getDaySum(dayStartMillisForDate(date, zone), dayEndMillisForDate(date, zone))
    }

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory {
            val container = AppContainer.getInstance(context)
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    if (modelClass.isAssignableFrom(AppViewModel::class.java)) {
                        return AppViewModel(container) as T
                    }
                    throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
                }
            }
        }
    }
}

private data class NavDestination(
    val label: String,
    val icon: ImageVector
)

@Composable
fun SpenderLogApp() {
    val context = LocalContext.current
    val factory = remember { AppViewModel.factory(context) }
    val appViewModel: AppViewModel = viewModel(
        factory = factory
    )

    val settings by appViewModel.observeSettings().collectAsStateWithLifecycle(
        initialValue = Settings(
            currencySymbol = "\u0930\u0941",
            budgetMode = "DAILY",
            budgetLimit = 500.0,
            presets = "50,100,200,500",
            installedAt = System.currentTimeMillis()
        )
    )
    val transactions by appViewModel.observeTransactions().collectAsStateWithLifecycle(
        initialValue = emptyList()
    )
    val savings by appViewModel.observeSavings().collectAsStateWithLifecycle(
        initialValue = emptyList()
    )
    val budgetPeriods by appViewModel.observeBudgetPeriods().collectAsStateWithLifecycle(
        initialValue = emptyList()
    )

    var selectedTab by rememberSaveable { mutableStateOf(0) }
    var drawerOpen by rememberSaveable { mutableStateOf(false) }
    val holder = rememberSaveableStateHolder()

    BackHandler(enabled = drawerOpen) { drawerOpen = false }

    AppBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassNavigationBar(
                selectedTab = selectedTab,
                onSelect = { selectedTab = it },
                onOpenMenu = { drawerOpen = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
            )

            Crossfade(
                targetState = selectedTab,
                animationSpec = tween(220),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
            ) { tab ->
                holder.SaveableStateProvider(tab) {
                    when (tab) {
                        0 -> HomeScreen(
                            viewModel = appViewModel,
                            settings = settings,
                            transactions = transactions
                        )
                        1 -> HistoryScreen(
                            modifier = Modifier.fillMaxSize(),
                            viewModel = appViewModel,
                            settings = settings,
                            transactions = transactions,
                            savings = savings,
                            budgetPeriods = budgetPeriods
                        )
                        2 -> WidgetsScreen(
                            modifier = Modifier.fillMaxSize(),
                            settings = settings,
                            transactions = transactions
                        )
                        3 -> GuideScreen(
                            modifier = Modifier.fillMaxSize(),
                            viewModel = appViewModel,
                            settings = settings
                        )
                        4 -> ProfileScreen(
                            modifier = Modifier.fillMaxSize(),
                            viewModel = appViewModel,
                            settings = settings,
                            transactions = transactions
                        )
                        5 -> SettingsScreen(
                            viewModel = appViewModel,
                            settings = settings
                        )
                        6 -> AboutScreen(
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedVisibility(
                visible = drawerOpen,
                enter = fadeIn(animationSpec = tween(200)),
                exit = fadeOut(animationSpec = tween(180)),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.45f))
                        .clickable { drawerOpen = false }
                )
            }
            AnimatedVisibility(
                visible = drawerOpen,
                enter = slideInHorizontally(animationSpec = tween(240)) { it },
                exit = slideOutHorizontally(animationSpec = tween(200)) { it },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .fillMaxWidth(0.82f)
            ) {
                GlassNavigationDrawer(
                    selectedTab = selectedTab,
                    onSelect = { tab ->
                        selectedTab = tab
                        drawerOpen = false
                    },
                    onDismiss = { drawerOpen = false }
                )
            }
        }
    }
}

@Composable
private fun GlassNavigationBar(
    selectedTab: Int,
    onSelect: (Int) -> Unit,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette: GlassPalette = LocalGlassPalette.current
    val shape = RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp)
    val destinations = remember {
        listOf(
            NavDestination("Home", Icons.Filled.Home),
            NavDestination("History", Icons.Filled.DateRange)
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(58.dp)
            .clip(shape)
            .background(
                Brush.verticalGradient(listOf(palette.cardTop, palette.cardBottom))
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(palette.cardBorderTop, palette.cardBorderBottom)
                ),
                shape = shape
            )
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        destinations.forEachIndexed { index, destination ->
            val selected = index == selectedTab
            val pillColor by animateColorAsState(
                targetValue = if (selected) palette.pillSelected else Color.Transparent,
                animationSpec = tween(220),
                label = "navPill"
            )
            val tint by animateColorAsState(
                targetValue = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                animationSpec = tween(220),
                label = "navTint"
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(pillColor)
                    .clickable { onSelect(index) }
                    .padding(vertical = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = destination.icon,
                    contentDescription = destination.label,
                    tint = tint,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = destination.label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = tint,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                )
            }
        }
        IconButton(
            onClick = onOpenMenu,
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(palette.pillFill)
        ) {
            Icon(
                imageVector = Icons.Filled.Menu,
                contentDescription = "Open menu",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

/** Right-anchored glass drawer. Scrim taps and Back are handled by the caller. */
@Composable
private fun GlassNavigationDrawer(
    selectedTab: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette: GlassPalette = LocalGlassPalette.current
    val shape = RoundedCornerShape(topStart = 26.dp, bottomStart = 26.dp)
    val items = remember {
        listOf(
            NavDestination("Home", Icons.Filled.Home),
            NavDestination("History", Icons.Filled.DateRange),
            NavDestination("Widgets", Icons.Filled.Widgets),
            NavDestination("Guide", Icons.Filled.Info),
            NavDestination("Profile", Icons.Filled.Person),
            NavDestination("Settings", Icons.Filled.Settings),
            NavDestination("About", Icons.Filled.Info)
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .clip(shape)
            .background(Brush.verticalGradient(listOf(palette.panelTop, palette.panelBottom)))
            .border(
                width = 1.dp,
                brush = Brush.horizontalGradient(listOf(palette.cardBorderTop, palette.cardBorderBottom)),
                shape = shape
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 14.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Menu",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Close menu",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        GlassDivider()

        items.forEachIndexed { index, item ->
            val selected = index == selectedTab
            val pillColor by animateColorAsState(
                targetValue = if (selected) palette.pillSelected else Color.Transparent,
                animationSpec = tween(220),
                label = "drawerPill"
            )
            val tint by animateColorAsState(
                targetValue = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                animationSpec = tween(220),
                label = "drawerTint"
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(pillColor)
                    .clickable { onSelect(index) }
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(14.dp))
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.bodyLarge,
                    color = tint,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))
        GlassDivider()
        Text(
            text = "Tap outside the menu or press Back to close it.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 12.dp, top = 10.dp, end = 12.dp)
        )
    }
}

@Composable
fun AboutScreen(
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp)
    ) {
        GlassHeader(
            title = "About",
            subtitle = "SpenderLog Â· Version 2.0"
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "About SpenderLog",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = "SpenderLog is a personal expense tracker that helps you log spending, track savings, " +
                "and manage budgets â€” all stored locally on your phone.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "License",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = "MIT License\n\n" +
                "Permission is hereby granted, free of charge, to any person obtaining a copy " +
                "of this software and associated documentation files (the \"Software\"), to deal " +
                "in the Software without restriction, including without limitation the rights " +
                "to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies " +
                "of the Software, and to permit persons to whom the Software is furnished to do so, " +
                "subject to the following conditions:\n\n" +
                "The above copyright notice and this permission notice shall be included in all " +
                "copies or substantial portions of the Software.\n\n" +
                "THE SOFTWARE IS PROVIDED \"AS IS\", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR " +
                "IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, " +
                "FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Terms & Conditions",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = "Your data stays on your device. SpenderLog does not collect, transmit, " +
                "or share any personal information. You are responsible for backing up your data " +
                "using the Export CSV feature. Use of this app is at your own risk.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Support SpenderLog",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedButton(
            onClick = { /* Donation link â€” replace with your link when ready */ },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(text = "Donate (link coming soon)")
        }
    }
}

