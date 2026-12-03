package com.example.creditflow.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.creditflow.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.creditFlowDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "creditflow_preferences"
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val SHOP_NAME = stringPreferencesKey("shop_name")
        val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
        val UPCOMING_REMINDERS_ENABLED = booleanPreferencesKey("upcoming_reminders_enabled")
        val OVERDUE_REMINDERS_ENABLED = booleanPreferencesKey("overdue_reminders_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val DUE_SOON_THRESHOLD_DAYS = intPreferencesKey("due_soon_threshold_days")
    }

    val preferencesFlow: Flow<UserPreferences> = context.creditFlowDataStore.data.map { prefs ->
        UserPreferences(
            shopName = prefs[Keys.SHOP_NAME] ?: "",
            remindersEnabled = prefs[Keys.REMINDERS_ENABLED] ?: false,
            upcomingRemindersEnabled = prefs[Keys.UPCOMING_REMINDERS_ENABLED] ?: true,
            overdueRemindersEnabled = prefs[Keys.OVERDUE_REMINDERS_ENABLED] ?: true,
            reminderHour = prefs[Keys.REMINDER_HOUR] ?: 9,
            reminderMinute = prefs[Keys.REMINDER_MINUTE] ?: 0,
            dueSoonThresholdDays = (prefs[Keys.DUE_SOON_THRESHOLD_DAYS] ?: 3).coerceIn(1, 14)
        )
    }

    suspend fun getSnapshot(): UserPreferences = preferencesFlow.first()

    suspend fun updateShopName(name: String) {
        context.creditFlowDataStore.edit { it[Keys.SHOP_NAME] = name.trim().take(48) }
    }

    suspend fun updateRemindersEnabled(enabled: Boolean) {
        context.creditFlowDataStore.edit { it[Keys.REMINDERS_ENABLED] = enabled }
    }

    suspend fun updateUpcomingRemindersEnabled(enabled: Boolean) {
        context.creditFlowDataStore.edit { it[Keys.UPCOMING_REMINDERS_ENABLED] = enabled }
    }

    suspend fun updateOverdueRemindersEnabled(enabled: Boolean) {
        context.creditFlowDataStore.edit { it[Keys.OVERDUE_REMINDERS_ENABLED] = enabled }
    }

    suspend fun updateReminderTime(hour: Int, minute: Int) {
        context.creditFlowDataStore.edit {
            it[Keys.REMINDER_HOUR] = hour.coerceIn(0, 23)
            it[Keys.REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun updateDueSoonThresholdDays(days: Int) {
        context.creditFlowDataStore.edit {
            it[Keys.DUE_SOON_THRESHOLD_DAYS] = days.coerceIn(1, 14)
        }
    }
}
