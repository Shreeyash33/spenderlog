package com.example.budgetwidget.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.budgetwidget.util.WidgetButtonSize
import com.example.budgetwidget.util.periodStartMillis
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore("settings")

data class Settings(
    val currencySymbol: String,
    val budgetMode: String,
    val budgetLimit: Double,
    val presets: String,
    val installedAt: Long = Long.MAX_VALUE,
    val noBudgetDays: String = "",
    val weekendDays: String = "6,7",
    val weekendNoBudget: Boolean = false,
    val themeMode: String = "SYSTEM",
    val budgetControl: String = "FIXED",
    val budgetA: Double = 0.0,
    val budgetB: Double = 0.0,
    val budgetC: Double = 0.0,
    val widgetColorLight: String = "",
    val widgetColorDark: String = "",
    val retentionMonths: Long = 0L,
    val profileName: String = "",
    val trackingStartMillis: Long = 0L,
    val reminderEnabled: Boolean = false,
    val widgetButtonWidthDp: Int = 0,
    val widgetButtonHeightDp: Int = 0,
    val savingsMode: String = "SEPARATE",
    val savingsAmount: Double = 0.0,
    val useDST: Boolean = false
)

data class DayBudgetOverride(val value: Double, val dayStart: Long)

enum class BudgetMode {
    DAILY,
    WEEKLY,
    MONTHLY;

    companion object {
        fun fromString(value: String): BudgetMode {
            return entries.firstOrNull { it.name == value } ?: DAILY
        }
    }
}

class SettingsRepository(private val context: Context) {

    private object Keys {
        val KEY_CURRENCY = stringPreferencesKey("currency")
        val KEY_BUDGET_MODE = stringPreferencesKey("budget_mode")
        val KEY_BUDGET_LIMIT = doublePreferencesKey("budget_limit")
        val KEY_PRESETS = stringPreferencesKey("presets")
        val KEY_INSTALLED_AT = longPreferencesKey("installed_at")
        val KEY_NO_BUDGET_DAYS = stringPreferencesKey("no_budget_days")
        val KEY_WEEKEND_DAYS = stringPreferencesKey("weekend_days")
        val KEY_WEEKEND_NO_BUDGET = booleanPreferencesKey("weekend_no_budget")
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_BUDGET_CONTROL = stringPreferencesKey("budget_control")
        val KEY_BUDGET_A = doublePreferencesKey("budget_a")
        val KEY_BUDGET_B = doublePreferencesKey("budget_b")
        val KEY_BUDGET_C = doublePreferencesKey("budget_c")
        val KEY_WIDGET_COLOR_LIGHT = stringPreferencesKey("widget_color_light")
        val KEY_WIDGET_COLOR_DARK = stringPreferencesKey("widget_color_dark")
        val KEY_WIDGET_BUTTON_WIDTH_DP = intPreferencesKey("widget_button_width_dp")
        val KEY_WIDGET_BUTTON_HEIGHT_DP = intPreferencesKey("widget_button_height_dp")
        val KEY_RETENTION_MONTHS = longPreferencesKey("retention_months")
        val KEY_PROFILE_NAME = stringPreferencesKey("profile_name")
        val KEY_TRACKING_START_MILLIS = longPreferencesKey("tracking_start_millis")
        val KEY_DAY_OVERRIDE = doublePreferencesKey("day_override_value")
        val KEY_DAY_OVERRIDE_DATE = longPreferencesKey("day_override_date")
        val KEY_REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val KEY_LAST_REMINDER_PERIOD = longPreferencesKey("last_reminder_period")
        val KEY_SAVINGS_MODE = stringPreferencesKey("savings_mode")
        val KEY_SAVINGS_AMOUNT = doublePreferencesKey("savings_amount")
        val KEY_USE_DST = booleanPreferencesKey("use_dst")
    }

    val currencySymbol: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.KEY_CURRENCY] ?: "\u0930\u0941"
    }

    val budgetMode: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.KEY_BUDGET_MODE] ?: "DAILY"
    }

    val budgetLimit: Flow<Double> = context.dataStore.data.map { prefs ->
        prefs[Keys.KEY_BUDGET_LIMIT] ?: 500.0
    }

    val presets: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.KEY_PRESETS] ?: DEFAULT_PRESETS
    }

    val installedAt: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[Keys.KEY_INSTALLED_AT] ?: run {
            val now = System.currentTimeMillis()
            context.dataStore.edit { it[Keys.KEY_INSTALLED_AT] = now }
            now
        }
    }

    val noBudgetDays: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.KEY_NO_BUDGET_DAYS] ?: ""
    }

    val weekendDays: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.KEY_WEEKEND_DAYS] ?: "6,7"
    }

    val weekendNoBudget: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.KEY_WEEKEND_NO_BUDGET] ?: false
    }

    val themeMode: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.KEY_THEME_MODE] ?: "SYSTEM"
    }

    val budgetControl: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.KEY_BUDGET_CONTROL] ?: "FIXED"
    }

    val budgetA: Flow<Double> = context.dataStore.data.map { prefs ->
        prefs[Keys.KEY_BUDGET_A] ?: 0.0
    }

    val budgetB: Flow<Double> = context.dataStore.data.map { prefs ->
        prefs[Keys.KEY_BUDGET_B] ?: 0.0
    }

    val budgetC: Flow<Double> = context.dataStore.data.map { prefs ->
        prefs[Keys.KEY_BUDGET_C] ?: 0.0
    }

    val dayBudgetOverride: Flow<DayBudgetOverride?> = context.dataStore.data.map { prefs ->
        val value = prefs[Keys.KEY_DAY_OVERRIDE]
        val day = prefs[Keys.KEY_DAY_OVERRIDE_DATE]
        if (value != null && day != null) DayBudgetOverride(value, day) else null
    }

    val widgetColorLight: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.KEY_WIDGET_COLOR_LIGHT] ?: ""
    }

    val widgetColorDark: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.KEY_WIDGET_COLOR_DARK] ?: ""
    }

    val widgetButtonWidthDp: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[Keys.KEY_WIDGET_BUTTON_WIDTH_DP] ?: 0
    }

    val widgetButtonHeightDp: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[Keys.KEY_WIDGET_BUTTON_HEIGHT_DP] ?: 0
    }

    val retentionMonths: Flow<Long> = context.dataStore.data.map { prefs ->
        (prefs[Keys.KEY_RETENTION_MONTHS] ?: 0L).let(RetentionPolicy::normalizeMonths)
    }

    val profileName: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.KEY_PROFILE_NAME] ?: ""
    }

    val trackingStartMillis: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[Keys.KEY_TRACKING_START_MILLIS] ?: 0L
    }

    val reminderEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.KEY_REMINDER_ENABLED] ?: false
    }

    val lastReminderPeriod: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[Keys.KEY_LAST_REMINDER_PERIOD] ?: -1L
    }

    val savingsMode: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.KEY_SAVINGS_MODE] ?: "SEPARATE"
    }

    val useDST: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.KEY_USE_DST] ?: false
    }

    val savingsAmount: Flow<Double> = context.dataStore.data.map { prefs ->
        prefs[Keys.KEY_SAVINGS_AMOUNT] ?: 0.0
    }

    suspend fun setCurrencySymbol(value: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.KEY_CURRENCY] = value
        }
    }

    suspend fun setBudgetMode(value: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.KEY_BUDGET_MODE] = value
        }
    }

    suspend fun setBudgetLimit(value: Double) {
        context.dataStore.edit { prefs ->
            prefs[Keys.KEY_BUDGET_LIMIT] = value
        }
    }

    suspend fun setPresets(value: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.KEY_PRESETS] = value
        }
    }

    suspend fun setInstalledAt(value: Long) {
        context.dataStore.edit { prefs ->
            prefs[Keys.KEY_INSTALLED_AT] = value
        }
    }

    suspend fun setNoBudgetDays(value: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.KEY_NO_BUDGET_DAYS] = value
        }
    }

    suspend fun setWeekendDays(value: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.KEY_WEEKEND_DAYS] = value
        }
    }

    suspend fun setWeekendNoBudget(value: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.KEY_WEEKEND_NO_BUDGET] = value
        }
    }

    suspend fun setThemeMode(value: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.KEY_THEME_MODE] = value
        }
    }

    suspend fun setBudgetControl(value: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.KEY_BUDGET_CONTROL] = value
        }
    }

    suspend fun setBudgetA(value: Double) {
        context.dataStore.edit { prefs ->
            prefs[Keys.KEY_BUDGET_A] = value
        }
    }

    suspend fun setBudgetB(value: Double) {
        context.dataStore.edit { prefs ->
            prefs[Keys.KEY_BUDGET_B] = value
        }
    }

    suspend fun setBudgetC(value: Double) {
        context.dataStore.edit { prefs ->
            prefs[Keys.KEY_BUDGET_C] = value
        }
    }

    suspend fun setDayBudgetOverride(value: Double) {
        val periodStart = periodStartMillis(budgetMode.first())
        context.dataStore.edit { prefs ->
            prefs[Keys.KEY_DAY_OVERRIDE] = value
            prefs[Keys.KEY_DAY_OVERRIDE_DATE] = periodStart
        }
    }

    suspend fun setWidgetColor(dark: Boolean, value: String) {
        context.dataStore.edit { prefs ->
            val key = if (dark) Keys.KEY_WIDGET_COLOR_DARK else Keys.KEY_WIDGET_COLOR_LIGHT
            prefs[key] = value
        }
    }

    suspend fun setWidgetButtonSize(widthDp: Int, heightDp: Int) {
        val (width, height) = WidgetButtonSize.normalize(widthDp, heightDp)
        context.dataStore.edit { prefs ->
            prefs[Keys.KEY_WIDGET_BUTTON_WIDTH_DP] = width
            prefs[Keys.KEY_WIDGET_BUTTON_HEIGHT_DP] = height
        }
    }

    suspend fun setRetentionMonths(value: Long) {
        context.dataStore.edit { prefs ->
            prefs[Keys.KEY_RETENTION_MONTHS] = RetentionPolicy.normalizeMonths(value)
        }
    }

    suspend fun setProfileName(value: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.KEY_PROFILE_NAME] = value
        }
    }

    suspend fun setTrackingStartDate(millis: Long) {
        context.dataStore.edit { prefs ->
            prefs[Keys.KEY_TRACKING_START_MILLIS] = millis
        }
    }

    suspend fun setReminderEnabled(value: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.KEY_REMINDER_ENABLED] = value
        }
    }

    suspend fun setLastReminderPeriod(periodStart: Long) {
        context.dataStore.edit { prefs ->
            prefs[Keys.KEY_LAST_REMINDER_PERIOD] = periodStart
        }
    }

    suspend fun setSavingsMode(value: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.KEY_SAVINGS_MODE] = value
        }
    }

    suspend fun setUseDST(value: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.KEY_USE_DST] = value
        }
    }

    suspend fun setSavingsAmount(value: Double) {
        context.dataStore.edit { prefs ->
            prefs[Keys.KEY_SAVINGS_AMOUNT] = value
        }
    }

    fun observeSettings(): Flow<Settings> {
        val base = combine(currencySymbol, budgetMode, budgetLimit, presets, installedAt) { symbol, mode, limit, preset, installed ->
            Settings(
                currencySymbol = symbol,
                budgetMode = mode,
                budgetLimit = limit,
                presets = preset,
                installedAt = installed
            )
        }
        val withNoBudget = combine(base, noBudgetDays) { s, v -> s.copy(noBudgetDays = v) }
        val withWeekend = combine(withNoBudget, weekendDays) { s, v -> s.copy(weekendDays = v) }
        val withWeekendFlag = combine(withWeekend, weekendNoBudget) { s, v -> s.copy(weekendNoBudget = v) }
        val withTheme = combine(withWeekendFlag, themeMode) { s, v -> s.copy(themeMode = v) }
        val withControl = combine(withTheme, budgetControl) { s, v -> s.copy(budgetControl = v) }
        val withA = combine(withControl, budgetA) { s, v -> s.copy(budgetA = v) }
        val withB = combine(withA, budgetB) { s, v -> s.copy(budgetB = v) }
        val withC = combine(withB, budgetC) { s, v -> s.copy(budgetC = v) }
        val withLight = combine(withC, widgetColorLight) { s, v -> s.copy(widgetColorLight = v) }
        val withDark = combine(withLight, widgetColorDark) { s, v -> s.copy(widgetColorDark = v) }
        val withButtonWidth = combine(withDark, widgetButtonWidthDp) { s, v ->
            s.copy(widgetButtonWidthDp = v)
        }
        val withButtonHeight = combine(withButtonWidth, widgetButtonHeightDp) { s, v ->
            s.copy(widgetButtonHeightDp = v)
        }
        val withProfileName = combine(withButtonHeight, profileName) { s, v -> s.copy(profileName = v) }
        val withTrackingStart = combine(withProfileName, trackingStartMillis) { s, v ->
            s.copy(trackingStartMillis = v)
        }
        val withRetention = combine(withTrackingStart, retentionMonths) { s, v ->
            s.copy(retentionMonths = v)
        }
        val withReminder = combine(withRetention, reminderEnabled) { s, v -> s.copy(reminderEnabled = v) }
        val withSavingsMode = combine(withReminder, savingsMode) { s, v -> s.copy(savingsMode = v) }
        val withSavingsAmount = combine(withSavingsMode, savingsAmount) { s, v -> s.copy(savingsAmount = v) }
        return combine(withSavingsAmount, useDST) { s, v -> s.copy(useDST = v) }
    }

    companion object {
        const val DEFAULT_PRESETS = "0,0,0,0,0,0,0,0,0,0"
    }
}
