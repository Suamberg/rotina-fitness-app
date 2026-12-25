package com.rotinafitness.app.notifications

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.rotinafitness.app.data.local.AppDatabase
import com.rotinafitness.app.data.local.UserPreferencesStore
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

class HydrationReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = UserPreferencesStore(applicationContext).getSnapshot()
        if (!prefs.waterRemindersEnabled) return Result.success()

        val currentHour = LocalTime.now().hour
        if (currentHour < prefs.wakeHour || currentHour > prefs.sleepHour) {
            return Result.success()
        }

        val todayKey = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        val totalToday = AppDatabase.getInstance(applicationContext).appDao().getTotalWaterForDate(todayKey)
        if (totalToday >= prefs.dailyWaterGoalMl) {
            return Result.success()
        }

        val canNotify = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

        if (canNotify) {
            NotificationChannels.ensureCreated(applicationContext)
            val remaining = prefs.dailyWaterGoalMl - totalToday
            val notification = NotificationCompat.Builder(applicationContext, NotificationChannels.HYDRATION)
                .setSmallIcon(android.R.drawable.ic_menu_compass)
                .setContentTitle("Hora de beber água")
                .setContentText("Faltam $remaining ml para atingir sua meta de hoje (${prefs.dailyWaterGoalMl} ml).")
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(applicationContext).notify(HYDRATION_NOTIFICATION_ID, notification)
        }

        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "hydration_periodic_reminder"
        private const val HYDRATION_NOTIFICATION_ID = 4001

        fun scheduleOrCancel(context: Context, enabled: Boolean) {
            val workManager = WorkManager.getInstance(context)
            if (enabled) {
                val request = PeriodicWorkRequestBuilder<HydrationReminderWorker>(2, TimeUnit.HOURS)
                    .build()
                workManager.enqueueUniquePeriodicWork(
                    WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    request
                )
            } else {
                workManager.cancelUniqueWork(WORK_NAME)
            }
        }
    }
}
