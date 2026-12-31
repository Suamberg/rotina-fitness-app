package com.rotinafitness.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(name = "user_prefs")

enum class AppThemeMode(val storageKey: String, val labelPt: String) {
    SYSTEM("system", "Automático"),
    LIGHT("light", "Claro"),
    DARK("dark", "Escuro");

    fun next(): AppThemeMode = when (this) {
        SYSTEM -> LIGHT
        LIGHT -> DARK
        DARK -> SYSTEM
    }

    companion object {
        fun fromStorageKey(raw: String?): AppThemeMode =
            entries.firstOrNull { it.storageKey.equals(raw, ignoreCase = true) } ?: SYSTEM
    }
}

data class UserPreferences(
    val dailyWaterGoalMl: Int = 2500,
    val wakeHour: Int = 7,
    val sleepHour: Int = 22,
    val waterRemindersEnabled: Boolean = true,
    val lastSyncIso: String? = null,
    val lastSyncUserId: String? = null,
    val initialSeedCompleted: Boolean = false,
    val themeMode: String = AppThemeMode.SYSTEM.storageKey
)

class UserPreferencesStore(private val context: Context) {

    private object Keys {
        val DAILY_WATER_GOAL_ML = intPreferencesKey("daily_water_goal_ml")
        val WAKE_HOUR = intPreferencesKey("wake_hour")
        val SLEEP_HOUR = intPreferencesKey("sleep_hour")
        val WATER_REMINDERS_ENABLED = booleanPreferencesKey("water_reminders_enabled")
        val LAST_SYNC_ISO = stringPreferencesKey("last_sync_iso")
        val LAST_SYNC_USER_ID = stringPreferencesKey("last_sync_user_id")
        val INITIAL_SEED_COMPLETED = booleanPreferencesKey("initial_seed_completed")
        val THEME_MODE = stringPreferencesKey("theme_mode")
    }

    val preferences: Flow<UserPreferences> = context.userPreferencesDataStore.data.map { prefs ->
        UserPreferences(
            dailyWaterGoalMl = prefs[Keys.DAILY_WATER_GOAL_ML] ?: 2500,
            wakeHour = prefs[Keys.WAKE_HOUR] ?: 7,
            sleepHour = prefs[Keys.SLEEP_HOUR] ?: 22,
            waterRemindersEnabled = prefs[Keys.WATER_REMINDERS_ENABLED] ?: true,
            lastSyncIso = prefs[Keys.LAST_SYNC_ISO],
            lastSyncUserId = prefs[Keys.LAST_SYNC_USER_ID],
            initialSeedCompleted = prefs[Keys.INITIAL_SEED_COMPLETED] ?: false,
            themeMode = prefs[Keys.THEME_MODE] ?: AppThemeMode.SYSTEM.storageKey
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

    suspend fun setLastSyncCursor(userId: String, updatedAtIso: String) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.LAST_SYNC_USER_ID] = userId
            prefs[Keys.LAST_SYNC_ISO] = updatedAtIso
        }
    }

    suspend fun clearLastSyncCursor() {
        context.userPreferencesDataStore.edit { prefs ->
            prefs.remove(Keys.LAST_SYNC_ISO)
            prefs.remove(Keys.LAST_SYNC_USER_ID)
        }
    }

    suspend fun setInitialSeedCompleted(completed: Boolean = true) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.INITIAL_SEED_COMPLETED] = completed
        }
    }

    suspend fun setThemeMode(modeKey: String) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = AppThemeMode.fromStorageKey(modeKey).storageKey
        }
    }
}
