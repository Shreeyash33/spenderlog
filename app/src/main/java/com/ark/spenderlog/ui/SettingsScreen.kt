package com.ark.spenderlog.ui

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.Column
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.ui.draw.rotate
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.RadioButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ark.spenderlog.data.BudgetMode
import com.ark.spenderlog.data.RetentionPolicy
import com.ark.spenderlog.data.Settings
import com.ark.spenderlog.ui.theme.GlassCard
import com.ark.spenderlog.ui.theme.GlassDivider
import com.ark.spenderlog.ui.theme.GlassHeader
import com.ark.spenderlog.ui.theme.GlassPrimaryButton
import com.ark.spenderlog.ui.theme.HelperText
import com.ark.spenderlog.ui.theme.SectionHeader
import com.ark.spenderlog.util.formatDateSpan
import com.ark.spenderlog.util.formatMoney
import com.ark.spenderlog.util.groupIntoDateSpans
import com.ark.spenderlog.util.parseNoBudgetDays
import com.ark.spenderlog.util.parseWeekendDays
import com.ark.spenderlog.util.serializeNoBudgetDays
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val currencyOptions = listOf("\u0024", "\u0930\u0941", "NPR", "\u20B9", "\u20AC", "\u00A3")
private val controlOptions = listOf("FIXED", "OVERRIDE")
private val themeOptions = listOf("SYSTEM", "LIGHT", "DARK")
private val widgetThemeOptions = listOf("default" to "Default", "monochrome wireframe" to "Wireframe")
private val retentionPresets = listOf(1L, 6L, 12L, 24L, 60L, 120L, 1200L)
private val cutoffFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())
private val FieldShape = RoundedCornerShape(14.dp)

private data class PendingRangeDelete(
    val start: Long,
    val end: Long,
    val label: String,
    val count: Int
)

private fun recordCountLabel(count: Int): String =
    "$count ${if (count == 1) "record" else "records"}"

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    viewModel: AppViewModel,
    settings: Settings
) {
    var currencyText by remember(settings.currencySymbol) { mutableStateOf(settings.currencySymbol) }
    var budgetLimitText by remember(settings.budgetLimit) {
        mutableStateOf(trimNumber(settings.budgetLimit))
    }
    var presetsText by remember(settings.presets) { mutableStateOf(settings.presets) }
    var selectedMode by remember(settings.budgetMode) {
        mutableStateOf(BudgetMode.fromString(settings.budgetMode))
    }
    var stagedControl by remember(settings.budgetControl) {
        mutableStateOf(settings.budgetControl)
    }
    var budgetAText by remember(settings.budgetA) { mutableStateOf(formatMoney(settings.budgetA)) }
    var budgetBText by remember(settings.budgetB) { mutableStateOf(formatMoney(settings.budgetB)) }
    var budgetCText by remember(settings.budgetC) { mutableStateOf(formatMoney(settings.budgetC)) }
    var stagedNoBudgetDays by remember(settings.noBudgetDays) {
        mutableStateOf(parseNoBudgetDays(settings.noBudgetDays))
    }
    var stagedWeekendDays by remember(settings.weekendDays) {
        mutableStateOf(parseWeekendDays(settings.weekendDays))
    }
    var stagedWeekendNoBudget by remember(settings.weekendNoBudget) {
        mutableStateOf(settings.weekendNoBudget)
    }
    var stagedTheme by remember(settings.themeMode) { mutableStateOf(settings.themeMode) }
    var stagedWidgetTheme by remember(settings.widgetTheme) { mutableStateOf(settings.widgetTheme) }
    var stagedReminderEnabled by remember(settings.reminderEnabled) {
        mutableStateOf(settings.reminderEnabled)
    }
    var stagedSavingsMode by remember(settings.savingsMode) {
        mutableStateOf(settings.savingsMode)
    }
    var stagedSavingsAmount by remember(settings.savingsAmount) {
        mutableStateOf(settings.savingsAmount)
    }
    var stagedUseDST by remember(settings.useDST) { mutableStateOf(settings.useDST) }
    var stagedWeekStartDay by remember(settings.weekStartDay) { mutableStateOf(settings.weekStartDay) }
    var showWeekStartDialog by remember { mutableStateOf(false) }
    var stagedReminderHour by remember(settings.reminderHour) { mutableStateOf(settings.reminderHour) }
    var stagedReminderMinute by remember(settings.reminderMinute) { mutableStateOf(settings.reminderMinute) }
    var keepForever by remember(settings.retentionMonths) {
        mutableStateOf(settings.retentionMonths <= RetentionPolicy.FOREVER)
    }
    var stagedRetentionMonths by remember(settings.retentionMonths) {
        mutableStateOf(
            if (settings.retentionMonths <= RetentionPolicy.FOREVER) 12L else settings.retentionMonths
        )
    }
    var retentionSlider by remember(settings.retentionMonths) {
        mutableStateOf(RetentionPolicy.monthsToSlider(stagedRetentionMonths))
    }
    var pendingDeleteCount by remember { mutableStateOf<Int?>(null) }
    var pendingCutoffLabel by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    var pendingDeleteAllCount by remember { mutableStateOf<Int?>(null) }
    var showDeleteRangePicker by remember { mutableStateOf(false) }
    var pendingRangeDelete by remember { mutableStateOf<PendingRangeDelete?>(null) }
    val dataStatus = viewModel.dataStatus
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val requestNotificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            stagedReminderEnabled = true
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Allow notifications to use tracking reminders")
            }
        }
    }
    val onReminderChange: (Boolean) -> Unit = { enabled ->
        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            stagedReminderEnabled = enabled
        }
    }

    val stagedRetention = if (keepForever) RetentionPolicy.FOREVER else stagedRetentionMonths
    val stagedCutoffLabel = remember(stagedRetention) {
        RetentionPolicy.cutoffDate(stagedRetention, System.currentTimeMillis())
            ?.format(cutoffFormatter)
    }

    val parsedBudget = budgetLimitText.toDoubleOrNull()
    val isBudgetValid = parsedBudget != null && parsedBudget > 0
    val presetParts = presetsText.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    val isPresetsValid = presetParts.size <= 10 && presetParts.all { it.toDoubleOrNull() != null }
    val parsedA = budgetAText.toDoubleOrNull()
    val parsedB = budgetBText.toDoubleOrNull()
    val parsedC = budgetCText.toDoubleOrNull()
    val isOverrideValid = stagedControl != "OVERRIDE" ||
        (parsedA != null && parsedA >= 0 && parsedB != null && parsedB >= 0 && parsedC != null && parsedC >= 0)
    val hasChanges = currencyText != settings.currencySymbol ||
        budgetLimitText != trimNumber(settings.budgetLimit) ||
        presetsText != settings.presets ||
        selectedMode.name != settings.budgetMode ||
        stagedControl != settings.budgetControl ||
        budgetAText != formatMoney(settings.budgetA) ||
        budgetBText != formatMoney(settings.budgetB) ||
        budgetCText != formatMoney(settings.budgetC) ||
        stagedNoBudgetDays != parseNoBudgetDays(settings.noBudgetDays) ||
        stagedWeekendDays != parseWeekendDays(settings.weekendDays) ||
        stagedWeekendNoBudget != settings.weekendNoBudget ||
        stagedTheme != settings.themeMode ||
        stagedWidgetTheme != settings.widgetTheme ||
        stagedReminderEnabled != settings.reminderEnabled ||
        stagedRetention != settings.retentionMonths ||
        stagedSavingsMode != settings.savingsMode ||
        stagedSavingsAmount != settings.savingsAmount ||
        stagedUseDST != settings.useDST ||
        stagedWeekStartDay != settings.weekStartDay ||
        stagedReminderHour != settings.reminderHour ||
        stagedReminderMinute != settings.reminderMinute
    val canSave = hasChanges && isBudgetValid && isPresetsValid && isOverrideValid

    val persist: suspend () -> Unit = persist@ {
        val budget = parsedBudget
        if (budget == null) return@persist
        val fullSettings = settings.copy(
            currencySymbol = currencyText,
            budgetLimit = budget,
            presets = presetsText,
            budgetMode = selectedMode.name,
            budgetControl = stagedControl,
            budgetA = parsedA ?: settings.budgetA,
            budgetB = parsedB ?: settings.budgetB,
            budgetC = parsedC ?: settings.budgetC,
            noBudgetDays = serializeNoBudgetDays(stagedNoBudgetDays),
            weekendDays = stagedWeekendDays.sorted().joinToString(","),
            weekendNoBudget = stagedWeekendNoBudget,
            themeMode = stagedTheme,
            widgetTheme = stagedWidgetTheme,
            reminderEnabled = stagedReminderEnabled,
            reminderHour = stagedReminderHour,
            reminderMinute = stagedReminderMinute,
            retentionMonths = stagedRetention,
            savingsMode = stagedSavingsMode,
            savingsAmount = stagedSavingsAmount,
            useDST = stagedUseDST,
            weekStartDay = stagedWeekStartDay
        )
        val removed = viewModel.saveSettingsAndPrune(fullSettings)
        snackbarHostState.showSnackbar(
            if (removed > 0) {
                "Saved Â· removed $removed old ${if (removed == 1) "record" else "records"}"
            } else {
                "Saved"
            }
        )
    }

    val requestSave: () -> Unit = {
        val retentionChanged = stagedRetention != settings.retentionMonths
        if (retentionChanged && stagedRetention != RetentionPolicy.FOREVER) {
            scope.launch {
                val count = viewModel.countOlderThan(stagedRetention)
                if (count > 0) {
                    pendingCutoffLabel = stagedCutoffLabel ?: ""
                    pendingDeleteCount = count
                } else {
                    persist()
                }
            }
        } else {
            scope.launch { persist() }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GlassHeader(title = "Settings", subtitle = "Budgets, appearance and how long data stays")

            CollapsibleSection("Budget", initiallyExpanded = false) {
                BudgetSection(
                    selectedMode = selectedMode,
                    onModeSelected = { selectedMode = it },
                    currencySymbol = currencyText,
                    budgetLimitText = budgetLimitText,
                    onBudgetLimitChange = { budgetLimitText = it },
                    stagedControl = stagedControl,
                    onControlSelected = { stagedControl = it }
                )
                if (stagedControl == "OVERRIDE") {
                    Spacer(modifier = Modifier.height(12.dp))
                    OverrideAmountsSection(
                        currencySymbol = currencyText,
                        budgetAText = budgetAText,
                        onBudgetAChange = { budgetAText = it },
                        budgetBText = budgetBText,
                        onBudgetBChange = { budgetBText = it },
                        budgetCText = budgetCText,
                        onBudgetCChange = { budgetCText = it }
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                PresetsSection(
                    presetsText = presetsText,
                    onPresetsChange = { presetsText = it },
                    isPresetsValid = isPresetsValid
                )
            }

            CollapsibleSection("Currency & Appearance") {
                CurrencySection(currencyText = currencyText, onCurrencyChange = { currencyText = it })
                Spacer(modifier = Modifier.height(12.dp))
                AppearanceSection(
                    stagedTheme = stagedTheme,
                    onThemeSelected = { stagedTheme = it }
                )
                Spacer(modifier = Modifier.height(12.dp))
                WidgetThemeSection(
                    stagedWidgetTheme = stagedWidgetTheme,
                    onWidgetThemeSelected = { stagedWidgetTheme = it }
                )
            }

            CollapsibleSection("Days & Savings") {
                NoBudgetDaysSection(
                    stagedNoBudgetDays = stagedNoBudgetDays,
                    onAddDateRange = { dates -> stagedNoBudgetDays = stagedNoBudgetDays + dates },
                    onRemoveDates = { dates -> stagedNoBudgetDays = stagedNoBudgetDays - dates },
                    onRemoveDate = { date -> stagedNoBudgetDays = stagedNoBudgetDays - date },
                    showDatePicker = showDatePicker,
                    onShowDatePicker = { showDatePicker = it }
                )
                Spacer(modifier = Modifier.height(12.dp))
                WeekendSection(
                    stagedWeekendDays = stagedWeekendDays,
                    onToggleDay = { day ->
                        stagedWeekendDays = if (day in stagedWeekendDays) {
                            stagedWeekendDays - day
                        } else {
                            stagedWeekendDays + day
                        }
                    },
                    weekendNoBudget = stagedWeekendNoBudget,
                    onWeekendNoBudgetChange = { stagedWeekendNoBudget = it }
                )
                Spacer(modifier = Modifier.height(12.dp))
                SavingsSection(
                    mode = stagedSavingsMode,
                    onModeChange = { stagedSavingsMode = it },
                    amount = stagedSavingsAmount,
                    onAmountChange = { stagedSavingsAmount = it }
                )
                Spacer(modifier = Modifier.height(12.dp))
                DSTSection(
                    enabled = stagedUseDST,
                    onEnabledChange = { stagedUseDST = it }
                )
                Spacer(modifier = Modifier.height(12.dp))
                WeekStartSection(
                    day = stagedWeekStartDay,
                    onDayChange = { stagedWeekStartDay = it },
                    showDialog = showWeekStartDialog,
                    onDismiss = { showWeekStartDialog = false },
                    onOpenDialog = { showWeekStartDialog = true }
                )
            }

            CollapsibleSection("Data & Maintenance") {
                ReminderSection(
                    enabled = stagedReminderEnabled,
                    onEnabledChange = onReminderChange,
                    hour = stagedReminderHour,
                    onHourChange = { stagedReminderHour = it },
                    minute = stagedReminderMinute,
                    onMinuteChange = { stagedReminderMinute = it }
                )
                Spacer(modifier = Modifier.height(12.dp))
                RetentionSection(
                    keepForever = keepForever,
                    onKeepForeverChange = {
                        keepForever = it
                        if (!it) {
                            retentionSlider = RetentionPolicy.monthsToSlider(stagedRetentionMonths)
                        }
                    },
                    months = stagedRetentionMonths,
                    onMonthsChange = { months ->
                        stagedRetentionMonths = months
                        retentionSlider = RetentionPolicy.monthsToSlider(months)
                    },
                    sliderPosition = retentionSlider,
                    onSliderChange = { position ->
                        retentionSlider = position
                        stagedRetentionMonths = RetentionPolicy.sliderToMonths(position)
                    },
                    cutoffLabel = stagedCutoffLabel
                )
                Spacer(modifier = Modifier.height(12.dp))
                DeleteDataSection(
                    onDeleteAll = {
                        scope.launch {
                            pendingDeleteAllCount = viewModel.countAllData()
                        }
                    },
                    onDeleteRange = { showDeleteRangePicker = true }
                )
                Spacer(modifier = Modifier.height(12.dp))
                DataSection(
                    dataStatus = dataStatus,
                    onExport = { uri -> viewModel.exportCsvTo(uri) },
                    onImport = { uri -> viewModel.importCsvFrom(uri) }
                )
            }

            GlassPrimaryButton(
                text = "Save changes",
                onClick = requestSave,
                enabled = canSave,
                modifier = Modifier.padding(top = 6.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 20.dp, vertical = 16.dp)
        )
    }

    pendingDeleteCount?.let { count ->
        AlertDialog(
            onDismissRequest = { pendingDeleteCount = null },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Delete old records?") },
            text = {
                Text(
                    "Keeping ${RetentionPolicy.label(stagedRetention)} removes $count " +
                        "${if (count == 1) "record" else "records"} dated before $pendingCutoffLabel. " +
                        "This cannot be undone."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteCount = null
                        scope.launch { persist() }
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) { Text("Delete and save") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteCount = null }) { Text("Cancel") }
            }
        )
    }

    if (showDeleteRangePicker) {
        DeleteDataRangePickerDialog(
            onDismiss = { showDeleteRangePicker = false },
            onRangeSelected = { start, end ->
                scope.launch {
                    val count = viewModel.countDataInRange(start, end)
                    if (count == 0) {
                        snackbarHostState.showSnackbar("No records in that range")
                    } else {
                        val zone = ZoneId.systemDefault()
                        val startLabel = Instant.ofEpochMilli(start).atZone(zone)
                            .toLocalDate().format(cutoffFormatter)
                        val endLabel = Instant.ofEpochMilli(end).atZone(zone)
                            .toLocalDate().format(cutoffFormatter)
                        pendingRangeDelete = PendingRangeDelete(
                            start = start,
                            end = end,
                            label = "$startLabel \u2013 $endLabel",
                            count = count
                        )
                    }
                }
            }
        )
    }

    pendingDeleteAllCount?.let { count ->
        AlertDialog(
            onDismissRequest = { pendingDeleteAllCount = null },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Delete all data?") },
            text = {
                Text(
                    "This permanently deletes ${recordCountLabel(count)} of expenditure " +
                        "and savings. This cannot be undone."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteAllCount = null
                        scope.launch {
                            val deleted = viewModel.deleteAllData()
                            snackbarHostState.showSnackbar("Deleted ${recordCountLabel(deleted)}")
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteAllCount = null }) { Text("Cancel") }
            }
        )
    }

    pendingRangeDelete?.let { pending ->
        AlertDialog(
            onDismissRequest = { pendingRangeDelete = null },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Delete records in range?") },
            text = {
                Text(
                    "This permanently deletes ${recordCountLabel(pending.count)} " +
                        "of expenditure and savings from ${pending.label}. This cannot be undone."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingRangeDelete = null
                        scope.launch {
                            val deleted = viewModel.deleteDataInRange(pending.start, pending.end)
                            snackbarHostState.showSnackbar("Deleted ${recordCountLabel(deleted)}")
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { pendingRangeDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun CurrencySection(
    currencyText: String,
    onCurrencyChange: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SectionHeader("Currency symbol")
        Spacer(modifier = Modifier.height(3.dp))
        HelperText("Choose a symbol for amounts")

        FlowRow(
            modifier = Modifier.padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            currencyOptions.forEach { symbol ->
                FilterChip(
                    selected = currencyText == symbol,
                    onClick = { onCurrencyChange(symbol) },
                    label = { Text(symbol) },
                    shape = RoundedCornerShape(50),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = Color.Transparent,
                        selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        selectedLabelColor = MaterialTheme.colorScheme.primary
                    )
                )
            }
        }

        OutlinedTextField(
            value = currencyText,
            onValueChange = onCurrencyChange,
            label = { Text("Custom symbol") },
            singleLine = true,
            shape = FieldShape,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BudgetSection(
    selectedMode: BudgetMode,
    onModeSelected: (BudgetMode) -> Unit,
    currencySymbol: String,
    budgetLimitText: String,
    onBudgetLimitChange: (String) -> Unit,
    stagedControl: String,
    onControlSelected: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SectionHeader("Budget")

        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
        ) {
            BudgetMode.entries.forEachIndexed { index, mode ->
                SegmentedButton(
                    selected = selectedMode == mode,
                    onClick = { onModeSelected(mode) },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = BudgetMode.entries.size
                    )
                ) {
                    Text(mode.name)
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        HelperText(
            text = when (selectedMode) {
                BudgetMode.DAILY -> "Amount you want to spend per day"
                BudgetMode.WEEKLY -> "Amount you want to spend per week"
                BudgetMode.MONTHLY -> "Amount you want to spend per month"
            }
        )

        OutlinedTextField(
            value = budgetLimitText,
            onValueChange = onBudgetLimitChange,
            label = { Text("${currencySymbol.ifEmpty { "\u0930\u0941" }} budget limit") },
            singleLine = true,
            shape = FieldShape,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))
        GlassDivider()
        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Budget control",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(8.dp))
        StringSegmentedRow(
            options = controlOptions,
            selected = stagedControl,
            onSelected = onControlSelected
        )
        Spacer(modifier = Modifier.height(6.dp))
        HelperText("Widget buttons can override the budget for your chosen period (day, week or month)")
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OverrideAmountsSection(
    currencySymbol: String,
    budgetAText: String,
    onBudgetAChange: (String) -> Unit,
    budgetBText: String,
    onBudgetBChange: (String) -> Unit,
    budgetCText: String,
    onBudgetCChange: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SectionHeader("Budget override amounts")
        Spacer(modifier = Modifier.height(3.dp))
        HelperText("Used by the three quick buttons on the budget widget")
        val symbol = currencySymbol.ifEmpty { "\u0930\u0941" }
        OutlinedTextField(
            value = budgetAText,
            onValueChange = onBudgetAChange,
            label = { Text("Budget A") },
            placeholder = { Text("$symbol 0") },
            singleLine = true,
            shape = FieldShape,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
        )
        OutlinedTextField(
            value = budgetBText,
            onValueChange = onBudgetBChange,
            label = { Text("Budget B") },
            placeholder = { Text("$symbol 0") },
            singleLine = true,
            shape = FieldShape,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
        )
        OutlinedTextField(
            value = budgetCText,
            onValueChange = onBudgetCChange,
            label = { Text("Budget C") },
            placeholder = { Text("$symbol 0") },
            singleLine = true,
            shape = FieldShape,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
        )
    }
}

@Composable
private fun PresetsSection(
    presetsText: String,
    onPresetsChange: (String) -> Unit,
    isPresetsValid: Boolean
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SectionHeader("Quick-add presets")
        Spacer(modifier = Modifier.height(3.dp))
        HelperText("Amounts for one-tap widget buttons, up to 10")

        OutlinedTextField(
            value = presetsText,
            onValueChange = onPresetsChange,
            label = { Text("Presets") },
            placeholder = { Text("0,0,0,0,0,0,0,0,0,0") },
            isError = !isPresetsValid,
            singleLine = true,
            shape = FieldShape,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun NoBudgetDaysSection(
    stagedNoBudgetDays: Set<LocalDate>,
    onAddDateRange: (Set<LocalDate>) -> Unit,
    onRemoveDates: (Set<LocalDate>) -> Unit,
    onRemoveDate: (LocalDate) -> Unit,
    showDatePicker: Boolean,
    onShowDatePicker: (Boolean) -> Unit
) {
    if (showDatePicker) {
        val dateRangePickerState = rememberDateRangePickerState()
        DatePickerDialog(
            onDismissRequest = { onShowDatePicker(false) },
            confirmButton = {
                TextButton(onClick = {
                    val startMillis = dateRangePickerState.selectedStartDateMillis
                    val endMillis = dateRangePickerState.selectedEndDateMillis
                    if (startMillis != null && endMillis != null) {
                        val zone = ZoneId.systemDefault()
                        val startDate = Instant.ofEpochMilli(startMillis).atZone(zone).toLocalDate()
                        val endDate = Instant.ofEpochMilli(endMillis).atZone(zone).toLocalDate()
                        val (earlier, later) = if (startDate <= endDate) startDate to endDate else endDate to startDate
                        val range = generateSequence(earlier) { it.plusDays(1) }
                            .takeWhile { !it.isAfter(later) }
                            .toSet()
                        onAddDateRange(range)
                    }
                    onShowDatePicker(false)
                }) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { onShowDatePicker(false) }) {
                    Text("Cancel")
                }
            }
        ) {
            DateRangePicker(
                state = dateRangePickerState,
                modifier = Modifier.weight(1f)
            )
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        SectionHeader("No-budget days")
        Spacer(modifier = Modifier.height(3.dp))
        HelperText("On these days the budget is not tracked")

        OutlinedButton(
            onClick = { onShowDatePicker(true) },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.padding(top = 12.dp)
        ) {
            Text("Add from calendar")
        }

        if (stagedNoBudgetDays.isNotEmpty()) {
            val chipFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)
            val chipColors = FilterChipDefaults.filterChipColors(
                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                labelColor = MaterialTheme.colorScheme.primary
            )
            FlowRow(
                modifier = Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                groupIntoDateSpans(stagedNoBudgetDays).forEach { span ->
                    if (span.dayCount > 2) {
                        // A long run is far easier to read as one range than as a wall of day chips.
                        FilterChip(
                            selected = true,
                            onClick = { onRemoveDates(span.dates().toSet()) },
                            shape = RoundedCornerShape(50),
                            label = { Text(formatDateSpan(span, Locale.ENGLISH)) },
                            trailingIcon = { Text("\u00d7", fontWeight = FontWeight.Bold) },
                            colors = chipColors
                        )
                    } else {
                        span.dates().forEach { date ->
                            FilterChip(
                                selected = true,
                                onClick = { onRemoveDate(date) },
                                shape = RoundedCornerShape(50),
                                label = { Text(date.format(chipFormatter)) },
                                trailingIcon = { Text("\u00d7", fontWeight = FontWeight.Bold) },
                                colors = chipColors
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WeekendSection(
    stagedWeekendDays: Set<Int>,
    onToggleDay: (Int) -> Unit,
    weekendNoBudget: Boolean,
    onWeekendNoBudgetChange: (Boolean) -> Unit
) {
    val dayLabels = listOf(1 to "Mon", 2 to "Tue", 3 to "Wed", 4 to "Thu", 5 to "Fri", 6 to "Sat", 7 to "Sun")

    Column(modifier = Modifier.fillMaxWidth()) {
        SectionHeader("Weekend")
        Spacer(modifier = Modifier.height(3.dp))
        HelperText("Days that count as your weekend")

        FlowRow(
            modifier = Modifier.padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            dayLabels.forEach { (dayNum, label) ->
                FilterChip(
                    selected = dayNum in stagedWeekendDays,
                    onClick = { onToggleDay(dayNum) },
                    label = { Text(label) },
                    shape = RoundedCornerShape(50),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = Color.Transparent,
                        selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        selectedLabelColor = MaterialTheme.colorScheme.primary
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Exclude weekend from budget",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Switch(
                checked = weekendNoBudget,
                onCheckedChange = onWeekendNoBudgetChange
            )
        }
    }
}

@Composable
private fun ReminderSection(
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    hour: Int,
    onHourChange: (Int) -> Unit,
    minute: Int,
    onMinuteChange: (Int) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SectionHeader("Tracking reminder")
        Spacer(modifier = Modifier.height(3.dp))
        HelperText(
            "At the configured time on the last day of your budget period, get a reminder if no " +
                "expenses were logged and your budget was above zero"
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Remind me when nothing is tracked",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Switch(checked = enabled, onCheckedChange = onEnabledChange)
        }
        if (enabled) {
            Spacer(modifier = Modifier.height(6.dp))
            HelperText(
                "The message covers both cases: a forgotten expense, or a budget you " +
                    "meant to set to zero. A zero budget is never reminded."
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Reminder time",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Row {
                    OutlinedTextField(
                        value = hour.toString(),
                        onValueChange = {
                            val parsed = it.trim().toIntOrNull()
                            if (parsed != null && parsed in 0..23) onHourChange(parsed)
                        },
                        label = { Text("Hour") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.width(56.dp).padding(end = 4.dp)
                    )
                    OutlinedTextField(
                        value = minute.toString(),
                        onValueChange = {
                            val parsed = it.trim().toIntOrNull()
                            if (parsed != null && parsed in 0..59) onMinuteChange(parsed)
                        },
                        label = { Text("Min") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.width(56.dp).padding(start = 4.dp)
                    )
                }
            }
        }
    }
}

private val savingsModeOptions = listOf("SEPARATE", "COMPUTED", "DEDUCT")

@Composable
private fun SavingsSection(
    mode: String,
    onModeChange: (String) -> Unit,
    amount: Double,
    onAmountChange: (Double) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SectionHeader("Savings mode")
        Spacer(modifier = Modifier.height(3.dp))
        HelperText(
            "SEPARATE: savings tracked independently. " +
                "COMPUTED: savings shown as budget minus expenses. " +
                "DEDUCT: remaining budget = budget minus expenses minus your chosen savings amount."
        )
        Spacer(modifier = Modifier.height(10.dp))
        StringSegmentedRow(
            options = savingsModeOptions,
            selected = mode,
            onSelected = onModeChange
        )
        if (mode == "DEDUCT") {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = formatMoney(amount),
                onValueChange = {
                    val parsed = it.trim().toDoubleOrNull()
                    if (parsed != null && parsed >= 0) {
                        onAmountChange(parsed)
                    }
                },
                label = { Text("Savings amount per period") },
                placeholder = { Text("0") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            )
            HelperText(
                text = "Subtracted from the remaining budget in the Analytics widget."
            )
        }
    }
}

@Composable
private fun DSTSection(
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SectionHeader("Daylight saving time")
        Spacer(modifier = Modifier.height(3.dp))
        HelperText(
            "Day boundaries use calendar-aware logic, so 23- and 25-hour days " +
                "during DST transitions are handled correctly. Turn off to use " +
                "simple 24-hour arithmetic instead."
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Use calendar-aware day boundaries",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Switch(checked = enabled, onCheckedChange = onEnabledChange)
        }
    }
}

@Composable
private fun WeekStartSection(
    day: Int,
    onDayChange: (Int) -> Unit,
    showDialog: Boolean,
    onDismiss: () -> Unit,
    onOpenDialog: () -> Unit
) {
    val dayLabels = listOf(1 to "Monday", 2 to "Tuesday", 3 to "Wednesday", 4 to "Thursday", 5 to "Friday", 6 to "Saturday", 7 to "Sunday")
    var dialogStagedDay by remember(day) { mutableStateOf(day) }

    Column(modifier = Modifier.fillMaxWidth()) {
        SectionHeader("Start of week")
        Spacer(modifier = Modifier.height(3.dp))
        HelperText(
            "Choose which day your weekly budget period starts on. " +
                "Some regions start the week on Sunday, others on Monday."
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Week starts on",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            val dayName = dayLabels.firstOrNull { it.first == day }?.second ?: "Monday"
            TextButton(
                onClick = onOpenDialog,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.primary
                )
            ) { Text("$dayName \u25bc") }
        }
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = onDismiss,
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Start of week") },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    dayLabels.forEach { (num, label) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = num == dialogStagedDay,
                                onClick = { dialogStagedDay = num }
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        HorizontalDivider()
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onDayChange(dialogStagedDay)
                    onDismiss()
                }) { Text("Done") }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AppearanceSection(
    stagedTheme: String,
    onThemeSelected: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SectionHeader("App appearance")
        Spacer(modifier = Modifier.height(3.dp))
        HelperText("App theme")
        Spacer(modifier = Modifier.height(10.dp))
        StringSegmentedRow(
            options = themeOptions,
            selected = stagedTheme,
            onSelected = onThemeSelected
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WidgetThemeSection(
    stagedWidgetTheme: String,
    onWidgetThemeSelected: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SectionHeader("Widget style")
        Spacer(modifier = Modifier.height(3.dp))
        HelperText("Choose how widgets look on your home screen")
        Spacer(modifier = Modifier.height(10.dp))
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            widgetThemeOptions.forEachIndexed { index, (value, label) ->
                SegmentedButton(
                    selected = stagedWidgetTheme == value,
                    onClick = { onWidgetThemeSelected(value) },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = widgetThemeOptions.size
                    )
                ) {
                    Text(
                        text = label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        HelperText(
            "Wireframe uses sharp corners, dashed borders and black-and-white colours."
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RetentionSection(
    keepForever: Boolean,
    onKeepForeverChange: (Boolean) -> Unit,
    months: Long,
    onMonthsChange: (Long) -> Unit,
    sliderPosition: Float,
    onSliderChange: (Float) -> Unit,
    cutoffLabel: String?
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SectionHeader("Data retention")
        Spacer(modifier = Modifier.height(3.dp))
        HelperText("How long expenditure and savings are saved on this phone")

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Keep data forever",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                HelperText(
                    if (keepForever) {
                        "Nothing is deleted automatically"
                    } else {
                        "Oldest days drop off as time passes"
                    }
                )
            }
            Switch(checked = keepForever, onCheckedChange = onKeepForeverChange)
        }

        AnimatedVisibility(visible = !keepForever) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = RetentionPolicy.label(months),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "up to 100 years",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Slider(
                    value = sliderPosition,
                    onValueChange = onSliderChange,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "1 month",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "100 years",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                FlowRow(
                    modifier = Modifier.padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    retentionPresets.forEach { preset ->
                        val presetLabel = when (preset) {
                            12L -> "1 yr"
                            24L -> "2 yr"
                            60L -> "5 yr"
                            120L -> "10 yr"
                            1200L -> "100 yr"
                            else -> "${preset} mo"
                        }
                        FilterChip(
                            selected = months == preset,
                            onClick = { onMonthsChange(preset) },
                            label = { Text(presetLabel) },
                            shape = RoundedCornerShape(50),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = Color.Transparent,
                                selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HelperText(
                    if (cutoffLabel != null) {
                        "Records dated before $cutoffLabel will be removed when you save."
                    } else {
                        "Nothing will be removed."
                    }
                )
            }
        }
    }
}

@Composable
private fun DeleteDataSection(
    onDeleteAll: () -> Unit,
    onDeleteRange: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SectionHeader("Delete data")
        Spacer(modifier = Modifier.height(3.dp))
        HelperText("Permanently remove expenditure and savings. This cannot be undone.")

        Column(
            modifier = Modifier.padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onDeleteAll,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Delete all data")
            }
            OutlinedButton(
                onClick = onDeleteRange,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Delete data from a date range")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DeleteDataRangePickerDialog(
    onDismiss: () -> Unit,
    onRangeSelected: (start: Long, end: Long) -> Unit
) {
    val dateRangePickerState = rememberDateRangePickerState()
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                val startMillis = dateRangePickerState.selectedStartDateMillis
                val endMillis = dateRangePickerState.selectedEndDateMillis
                if (startMillis != null && endMillis != null) {
                    val zone = ZoneId.systemDefault()
                    val startDate = Instant.ofEpochMilli(startMillis).atZone(zone).toLocalDate()
                    val endDate = Instant.ofEpochMilli(endMillis).atZone(zone).toLocalDate()
                    val (earlier, later) = if (startDate <= endDate) {
                        startDate to endDate
                    } else {
                        endDate to startDate
                    }
                    val start = earlier.atStartOfDay(zone).toInstant().toEpochMilli()
                    val end = later.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1
                    onRangeSelected(start, end)
                }
                onDismiss()
            }) {
                Text("OK")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    ) {
        DateRangePicker(
            state = dateRangePickerState,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun DataSection(
    dataStatus: String?,
    onExport: (Uri) -> Unit,
    onImport: (Uri) -> Unit
) {
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri -> uri?.let(onExport) }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let(onImport) }

    Column(modifier = Modifier.fillMaxWidth()) {
        SectionHeader("Backup")
        Spacer(modifier = Modifier.height(3.dp))
        HelperText("Export/import transactions only (CSV). Savings and settings are not included.")

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { exportLauncher.launch("spenderlog-" + LocalDate.now() + ".csv") },
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Export CSV")
            }
            OutlinedButton(
                onClick = {
                    importLauncher.launch(
                        arrayOf(
                            "text/csv",
                            "text/comma-separated-values",
                            "text/plain",
                            "application/csv",
                            "application/octet-stream"
                        )
                    )
                },
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Import CSV")
            }
        }

        if (dataStatus != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = dataStatus,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StringSegmentedRow(
    options: List<String>,
    selected: String,
    onSelected: (String) -> Unit
) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, option ->
            SegmentedButton(
                selected = selected == option,
                onClick = { onSelected(option) },
                shape = SegmentedButtonDefaults.itemShape(
                    index = index,
                    count = options.size
                )
            ) {
                Text(
                    text = option,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun trimNumber(value: Double): String {
    return if (value == value.toLong().toDouble()) {
        value.toLong().toString()
    } else {
        value.toString()
    }
}

/** A settings section with a clickable header that expands/collapses its content. */
@Composable
fun CollapsibleSection(
    title: String,
    initiallyExpanded: Boolean = false,
    content: @Composable () -> Unit
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Default.ArrowDropDown,
                contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.rotate(if (expanded) 0f else 180f)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(animationSpec = tween(200)) + fadeIn(),
            exit = shrinkVertically(animationSpec = tween(200)) + fadeOut()
        ) {
            GlassCard {
                content()
            }
        }
    }
}

