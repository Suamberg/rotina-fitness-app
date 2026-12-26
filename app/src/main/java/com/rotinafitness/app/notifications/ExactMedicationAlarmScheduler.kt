package com.rotinafitness.app.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.rotinafitness.app.data.local.MedicationEntity
import java.util.Calendar

class ExactMedicationAlarmScheduler(private val context: Context) {

    fun scheduleDaily(med: MedicationEntity) {
        val parts = med.scheduleTime.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 8
        val minute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0

        val triggerAt = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }.timeInMillis

        scheduleAt(med, triggerAt)
    }

    fun canScheduleExact(): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
    }

    fun cancel(medicationId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, MedicationAlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            medicationId.hashCode(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    fun scheduleTestAlarmInFiveSeconds() {
        val now = Calendar.getInstance()
        val timeLabel = String.format(
            java.util.Locale.getDefault(),
            "%02d:%02d",
            now.get(Calendar.HOUR_OF_DAY),
            now.get(Calendar.MINUTE)
        )
        val med = MedicationEntity(
            id = "test_alarm_preview",
            name = "Teste de Alarme",
            dosage = "Notificação exata validada no celular!",
            instructions = "",
            scheduleTime = timeLabel,
            stockCount = 0,
            lowStockThreshold = 0,
            isActive = false,
            updatedAt = System.currentTimeMillis()
        )
        scheduleAt(
            med = med,
            triggerAtMillis = System.currentTimeMillis() + 5_000L,
            isTest = true
        )
    }

    fun scheduleAt(med: MedicationEntity, triggerAtMillis: Long, isTest: Boolean = false) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, MedicationAlarmReceiver::class.java).apply {
            putExtra(EXTRA_MED_ID, med.id)
            putExtra(EXTRA_MED_NAME, med.name)
            putExtra(EXTRA_MED_DOSAGE, med.dosage)
            putExtra(EXTRA_MED_TIME, med.scheduleTime)
            putExtra(EXTRA_IS_TEST, isTest)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            med.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        if (canExact) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    companion object {
        const val EXTRA_MED_ID = "extra_med_id"
        const val EXTRA_MED_NAME = "extra_med_name"
        const val EXTRA_MED_DOSAGE = "extra_med_dosage"
        const val EXTRA_MED_TIME = "extra_med_time"
        const val EXTRA_IS_TEST = "extra_is_test"
    }
}
