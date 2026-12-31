package com.rotinafitness.app

import android.content.Context
import com.rotinafitness.app.data.local.AppDatabase
import com.rotinafitness.app.data.local.SecureAuthSessionStore
import com.rotinafitness.app.data.local.UserPreferencesStore
import com.rotinafitness.app.data.remote.SupabaseRestClient
import com.rotinafitness.app.data.repository.FitnessRepository
import com.rotinafitness.app.notifications.ExactMedicationAlarmScheduler
import com.rotinafitness.app.notifications.HydrationReminderWorker
import com.rotinafitness.app.notifications.RestTimerNotifier
import com.rotinafitness.app.notifications.SupabaseSyncWorker
import com.rotinafitness.app.update.AppUpdateManager
import com.rotinafitness.app.widget.HydrationWidgetProvider

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val database = AppDatabase.getInstance(appContext)
    private val preferencesStore = UserPreferencesStore(appContext)
    private val authSessionStore = SecureAuthSessionStore(appContext)
    private val supabaseClient = SupabaseRestClient()
    private val alarmScheduler = ExactMedicationAlarmScheduler(appContext)
    val restTimerNotifier = RestTimerNotifier(appContext)
    val appUpdateManager = AppUpdateManager(appContext)

    val repository: FitnessRepository = FitnessRepository(
        dao = database.appDao(),
        prefs = preferencesStore,
        authStore = authSessionStore,
        supabase = supabaseClient,
        alarmScheduler = alarmScheduler,
        scheduleWaterReminders = { enabled ->
            HydrationReminderWorker.scheduleOrCancel(appContext, enabled)
        },
        enqueueBackgroundSync = {
            SupabaseSyncWorker.enqueueImmediate(appContext)
        },
        onWaterChanged = {
            HydrationWidgetProvider.refreshAll(appContext)
        }
    )

    fun schedulePeriodicSync() {
        if (supabaseClient.isConfigured) {
            SupabaseSyncWorker.schedulePeriodic(appContext)
        }
    }
}
