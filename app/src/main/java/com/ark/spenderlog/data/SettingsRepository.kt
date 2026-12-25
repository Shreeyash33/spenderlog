package com.ark.spenderlog.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ark.spenderlog.util.WidgetButtonSize
import com.ark.spenderlog.util.periodStartMillis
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
    val widgetTheme: String = "default",
    val retentionMonths: Long = 0L,
    val profileName: String = "",
    val trackingStartMillis: Long = 0L,
    val reminderEnabled: Boolean = false,
    val widgetButtonWidthDp: Int = 0,
    val widgetButtonHeightDp: Int = 0,
    val savingsMode: String = "COMPUTED",
    val savingsAmount: Double = 0.0,
    val useDST: Boolean = true,
    val weekStartDay: Int = 1,
    val reminderHour: Int = 23,
    val reminderMinute: Int = 0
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
        val KEY_WIDGET_THEME = stringPreferencesKey("widget_theme")
        val KEY_WIDGET_BUTTON_WIDTH_DP = intPreferencesKey("widget_button_width_dp")
        val KEY_WIDGET_BUTTON_HEIGHT_DP = intPreferencesKey("widget_button_height_dp")
        val KEY_RETENTION_MONTHS = longPreferencesKey("retention_months")
        val KEY_PROFILE_NAME = stringPreferencesKey("profile_name")
        val KEY_TRACKING_START_MILLIS = longPreferencesKey("tracking_start_millis")
        val KEY_DAY_OVERRIDE = doublePreferencesKey("day_override_value")
        val KEY_DAY_OVERRIDE_DATE = longPreferencesKey("day_override_date")
        val KEY_REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val KEY_LAST_REMINDER_PERIOD = longPreferencesKey("last_reminder_period")
        val KEY_REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val KEY_REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val KEY_SAVINGS_MODE = stringPreferencesKey("savings_mode")
        val KEY_SAVINGS_AMOUNT = doublePreferencesKey("savings_amount")
        val KEY_USE_DST = booleanPreferencesKey("use_dst")
        val KEY_WEEK_START_DAY = intPreferencesKey("week_start_day")
        val KEY_LAST_SAVINGS_PERIOD_END = longPreferencesKey("last_savings_period_end")
    }

    val currencySymbol: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.KEY_CURRENCY] ?: "$"
    }

    val budgetMode: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.KEY_BUDGET_MODE] ?: "DAILY"
    }

    val budgetLimit: Flow<Double> = context.dataStore.data.map { prefs ->
        prefs[Keys.KEY_BUDGET_LIMIT] ?: 0.0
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

    val widgetTheme: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.KEY_WIDGET_THEME] ?: "default"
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
        prefs[Keys.KEY_REMINDER_ENABLED] ?: true
    }

    val lastReminderPeriod: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[Keys.KEY_LAST_REMINDER_PERIOD] ?: -1L
    }

    val savingsMode: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.KEY_SAVINGS_MODE] ?: "COMPUTED"
    }

    val useDST: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.KEY_USE_DST] ?: true
    }

    val weekStartDay: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[Keys.KEY_WEEK_START_DAY] ?: 1
    }

    val reminderHour: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[Keys.KEY_REMINDER_HOUR] ?: 23
    }

    val reminderMinute: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[Keys.KEY_REMINDER_MINUTE] ?: 0
    }

    val lastSavingsPeriodEnd: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[Keys.KEY_LAST_SAVINGS_PERIOD_END] ?: 0L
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
        val periodStart = periodStartMillis(budgetMode.first(), System.currentTimeMillis(), weekStartDay.first())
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

    suspend fun setWidgetTheme(value: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.KEY_WIDGET_THEME] = value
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

    suspend fun saveSettings(settings: Settings) {
        val installedAt = if (settings.installedAt == Long.MAX_VALUE) {
            System.currentTimeMillis()
        } else {
            settings.installedAt
        }
        context.dataStore.edit { prefs ->
            prefs[Keys.KEY_CURRENCY] = settings.currencySymbol
            prefs[Keys.KEY_BUDGET_MODE] = settings.budgetMode
            prefs[Keys.KEY_BUDGET_LIMIT] = settings.budgetLimit
            prefs[Keys.KEY_PRESETS] = settings.presets
            prefs[Keys.KEY_INSTALLED_AT] = installedAt
            prefs[Keys.KEY_NO_BUDGET_DAYS] = settings.noBudgetDays
            prefs[Keys.KEY_WEEKEND_DAYS] = settings.weekendDays
            prefs[Keys.KEY_WEEKEND_NO_BUDGET] = settings.weekendNoBudget
            prefs[Keys.KEY_THEME_MODE] = settings.themeMode
            prefs[Keys.KEY_BUDGET_CONTROL] = settings.budgetControl
            prefs[Keys.KEY_BUDGET_A] = settings.budgetA
            prefs[Keys.KEY_BUDGET_B] = settings.budgetB
            prefs[Keys.KEY_BUDGET_C] = settings.budgetC
            prefs[Keys.KEY_WIDGET_COLOR_LIGHT] = settings.widgetColorLight
            prefs[Keys.KEY_WIDGET_COLOR_DARK] = settings.widgetColorDark
            prefs[Keys.KEY_WIDGET_THEME] = settings.widgetTheme
            prefs[Keys.KEY_WIDGET_BUTTON_WIDTH_DP] = settings.widgetButtonWidthDp
            prefs[Keys.KEY_WIDGET_BUTTON_HEIGHT_DP] = settings.widgetButtonHeightDp
            prefs[Keys.KEY_RETENTION_MONTHS] = RetentionPolicy.normalizeMonths(settings.retentionMonths)
            prefs[Keys.KEY_PROFILE_NAME] = settings.profileName
            prefs[Keys.KEY_TRACKING_START_MILLIS] = settings.trackingStartMillis
            prefs[Keys.KEY_REMINDER_ENABLED] = settings.reminderEnabled
            prefs[Keys.KEY_REMINDER_HOUR] = settings.reminderHour
            prefs[Keys.KEY_REMINDER_MINUTE] = settings.reminderMinute
            prefs[Keys.KEY_SAVINGS_MODE] = settings.savingsMode
            prefs[Keys.KEY_SAVINGS_AMOUNT] = settings.savingsAmount
            prefs[Keys.KEY_USE_DST] = settings.useDST
            prefs[Keys.KEY_WEEK_START_DAY] = settings.weekStartDay
        }
    }

    suspend fun setLastSavingsPeriodEnd(periodStart: Long) {
        context.dataStore.edit { prefs ->
            prefs[Keys.KEY_LAST_SAVINGS_PERIOD_END] = periodStart
        }
    }

    suspend fun setSavingsAmount(value: Double) {
        context.dataStore.edit { prefs ->
            prefs[Keys.KEY_SAVINGS_AMOUNT] = value
        }
    }

    fun observeSettings(): Flow<Settings> = combine(
        currencySymbol, budgetMode, budgetLimit, presets, installedAt,
        noBudgetDays, weekendDays, weekendNoBudget, themeMode, budgetControl,
        budgetA, budgetB, budgetC, widgetColorLight, widgetColorDark,
        widgetTheme,
        widgetButtonWidthDp, widgetButtonHeightDp, profileName, trackingStartMillis,
        retentionMonths, reminderEnabled, savingsMode, savingsAmount, useDST
    ) { values ->
        Settings(
            currencySymbol = values[0] as String,
            budgetMode = values[1] as String,
            budgetLimit = values[2] as Double,
            presets = values[3] as String,
            installedAt = values[4] as Long,
            noBudgetDays = values[5] as String,
            weekendDays = values[6] as String,
            weekendNoBudget = values[7] as Boolean,
            themeMode = values[8] as String,
            budgetControl = values[9] as String,
            budgetA = values[10] as Double,
            budgetB = values[11] as Double,
            budgetC = values[12] as Double,
            widgetColorLight = values[13] as String,
            widgetColorDark = values[14] as String,
            widgetTheme = values[15] as String,
            widgetButtonWidthDp = values[16] as Int,
            widgetButtonHeightDp = values[17] as Int,
            profileName = values[18] as String,
            trackingStartMillis = values[19] as Long,
            retentionMonths = values[20] as Long,
            reminderEnabled = values[21] as Boolean,
            savingsMode = values[22] as String,
            savingsAmount = values[23] as Double,
            useDST = values[24] as Boolean,
            weekStartDay = if (values.size > 25) values[25] as Int else 1,
            reminderHour = if (values.size > 26) values[26] as Int else 23,
            reminderMinute = if (values.size > 27) values[27] as Int else 0
        )
    }

    companion object {
        const val DEFAULT_PRESETS = "0,0,0,0,0,0,0,0,0,0"
    }
}

