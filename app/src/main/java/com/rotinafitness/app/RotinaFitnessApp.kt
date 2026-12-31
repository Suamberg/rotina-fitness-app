package com.rotinafitness.app

import android.app.Application
import com.rotinafitness.app.notifications.NotificationChannels
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class RotinaFitnessApp : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        NotificationChannels.ensureCreated(this)
        container = AppContainer(this)
        container.schedulePeriodicSync()
        appScope.launch {
            container.appUpdateManager.cleanupCachedApks()
            container.repository.ensureSeeded()
            container.schedulePeriodicSync()
        }
    }
}
