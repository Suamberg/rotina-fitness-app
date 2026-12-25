package com.rotinafitness.app.notifications

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.rotinafitness.app.data.local.MedicationEntity
import java.util.Calendar

class MedicationAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        NotificationChannels.ensureCreated(context)

        val medId = intent.getStringExtra(ExactMedicationAlarmScheduler.EXTRA_MED_ID) ?: return
        val name = intent.getStringExtra(ExactMedicationAlarmScheduler.EXTRA_MED_NAME) ?: "Medicamento"
        val dosage = intent.getStringExtra(ExactMedicationAlarmScheduler.EXTRA_MED_DOSAGE).orEmpty()
        val time = intent.getStringExtra(ExactMedicationAlarmScheduler.EXTRA_MED_TIME) ?: "08:00"

        val canNotify = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

        if (canNotify) {
            val content = if (dosage.isNotBlank()) "Dose: $dosage ($time)" else "Horário programado: $time"
            val notification = NotificationCompat.Builder(context, NotificationChannels.MEDICATIONS)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle("Hora do remédio: $name")
                .setContentText(content)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(context).notify(medId.hashCode(), notification)
        }

        // Reagenda automaticamente para o dia seguinte
        val nextDay = Calendar.getInstance().apply {
            val parts = time.split(":")
            set(Calendar.HOUR_OF_DAY, parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 8)
            set(Calendar.MINUTE, parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, 1)
        }.timeInMillis

        ExactMedicationAlarmScheduler(context).scheduleAt(
            MedicationEntity(
                id = medId,
                name = name,
                dosage = dosage,
                instructions = "",
                scheduleTime = time,
                stockCount = 0,
                lowStockThreshold = 0,
                updatedAt = System.currentTimeMillis()
            ),
            nextDay
        )
    }
}
