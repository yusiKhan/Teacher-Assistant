package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "teacher_assistant_prefs")

data class AppPreferencesState(
    val onboardingCompleted: Boolean = false,
    val appLanguage: String = "en",
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val dailyReminderEnabled: Boolean = false,
    val weeklyReminderEnabled: Boolean = false,
    val reminderHour: Int = 19,
    val reminderMinute: Int = 0,
    val bonusCredits: Int = 0
)

class PreferencesManager(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DAILY_REMINDER = booleanPreferencesKey("daily_reminder")
        val WEEKLY_REMINDER = booleanPreferencesKey("weekly_reminder")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val BONUS_CREDITS = intPreferencesKey("bonus_credits")
    }

    val preferencesFlow: Flow<AppPreferencesState> = context.dataStore.data.map { prefs ->
        val themeStr = prefs[Keys.THEME_MODE] ?: AppThemeMode.SYSTEM.name
        val themeMode = enumValues<AppThemeMode>().firstOrNull { it.name == themeStr } ?: AppThemeMode.SYSTEM
        AppPreferencesState(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            appLanguage = prefs[Keys.APP_LANGUAGE] ?: "en",
            themeMode = themeMode,
            dailyReminderEnabled = prefs[Keys.DAILY_REMINDER] ?: false,
            weeklyReminderEnabled = prefs[Keys.WEEKLY_REMINDER] ?: false,
            reminderHour = prefs[Keys.REMINDER_HOUR] ?: 19,
            reminderMinute = prefs[Keys.REMINDER_MINUTE] ?: 0,
            bonusCredits = prefs[Keys.BONUS_CREDITS] ?: 0
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setLanguage(language: String) {
        context.dataStore.edit { it[Keys.APP_LANGUAGE] = language }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDailyReminder(enabled: Boolean, hour: Int = 19, minute: Int = 0) {
        context.dataStore.edit {
            it[Keys.DAILY_REMINDER] = enabled
            it[Keys.REMINDER_HOUR] = hour
            it[Keys.REMINDER_MINUTE] = minute
        }
    }

    suspend fun setWeeklyReminder(enabled: Boolean) {
        context.dataStore.edit { it[Keys.WEEKLY_REMINDER] = enabled }
    }

    suspend fun addBonusCredits(amount: Int) {
        if (amount <= 0) return
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.BONUS_CREDITS] ?: 0
            prefs[Keys.BONUS_CREDITS] = current + amount
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit {
            it[Keys.ONBOARDING_COMPLETED] = false
        }
    }

    suspend fun resetAll() {
        context.dataStore.edit { it.clear() }
    }
}
