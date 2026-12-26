package com.rotinafitness.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.rotinafitness.app.data.local.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = AppDatabase.getInstance(context).appDao()
                val scheduler = ExactMedicationAlarmScheduler(context)
                dao.getActiveMedications().forEach { med ->
                    scheduler.scheduleDaily(med)
                }
                SupabaseSyncWorker.schedulePeriodic(context)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
