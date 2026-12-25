package com.rotinafitness.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(name = "user_prefs")

data class UserPreferences(
    val dailyWaterGoalMl: Int = 2500,
    val wakeHour: Int = 7,
    val sleepHour: Int = 22,
    val waterRemindersEnabled: Boolean = true
)

class UserPreferencesStore(private val context: Context) {

    private object Keys {
        val DAILY_WATER_GOAL_ML = intPreferencesKey("daily_water_goal_ml")
        val WAKE_HOUR = intPreferencesKey("wake_hour")
        val SLEEP_HOUR = intPreferencesKey("sleep_hour")
        val WATER_REMINDERS_ENABLED = booleanPreferencesKey("water_reminders_enabled")
    }

    val preferences: Flow<UserPreferences> = context.userPreferencesDataStore.data.map { prefs ->
        UserPreferences(
            dailyWaterGoalMl = prefs[Keys.DAILY_WATER_GOAL_ML] ?: 2500,
            wakeHour = prefs[Keys.WAKE_HOUR] ?: 7,
            sleepHour = prefs[Keys.SLEEP_HOUR] ?: 22,
            waterRemindersEnabled = prefs[Keys.WATER_REMINDERS_ENABLED] ?: true
        )
    }

    suspend fun getSnapshot(): UserPreferences = preferences.first()

    suspend fun setDailyWaterGoalMl(goalMl: Int) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.DAILY_WATER_GOAL_ML] = goalMl.coerceIn(500, 10000)
        }
    }

    suspend fun setWaterRemindersEnabled(enabled: Boolean) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.WATER_REMINDERS_ENABLED] = enabled
        }
    }

    suspend fun setWindowHours(wakeHour: Int, sleepHour: Int) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.WAKE_HOUR] = wakeHour.coerceIn(0, 23)
            prefs[Keys.SLEEP_HOUR] = sleepHour.coerceIn(0, 23)
        }
    }
}
