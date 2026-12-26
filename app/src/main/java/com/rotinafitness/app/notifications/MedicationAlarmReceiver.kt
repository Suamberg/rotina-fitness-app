package com.rotinafitness.app.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.rotinafitness.app.MainActivity
import com.rotinafitness.app.data.local.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar

class MedicationAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        NotificationChannels.ensureCreated(context)

        val medId = intent.getStringExtra(ExactMedicationAlarmScheduler.EXTRA_MED_ID) ?: return
        val name = intent.getStringExtra(ExactMedicationAlarmScheduler.EXTRA_MED_NAME) ?: "Medicamento"
        val dosage = intent.getStringExtra(ExactMedicationAlarmScheduler.EXTRA_MED_DOSAGE).orEmpty()
        val time = intent.getStringExtra(ExactMedicationAlarmScheduler.EXTRA_MED_TIME) ?: "08:00"
        val isTest = intent.getBooleanExtra(ExactMedicationAlarmScheduler.EXTRA_IS_TEST, false)

        val canNotify = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

        if (canNotify) {
            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val contentIntent = PendingIntent.getActivity(
                context,
                medId.hashCode(),
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val title = if (isTest) "Teste de Alarme: $name" else "Hora do remédio: $name"
            val content = if (dosage.isNotBlank()) {
                if (isTest) dosage else "Dose: $dosage ($time)"
            } else {
                "Horário programado: $time"
            }
            val notification = NotificationCompat.Builder(context, NotificationChannels.MEDICATIONS)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle(title)
                .setContentText(content)
                .setContentIntent(contentIntent)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(context).notify(medId.hashCode(), notification)
        }

        if (isTest) return

        // Reagenda para o dia seguinte apenas se o remédio continuar ativo no banco local
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val med = AppDatabase.getInstance(context).appDao().getMedicationById(medId)
                if (med != null && med.isActive) {
                    val nextDay = Calendar.getInstance().apply {
                        val parts = med.scheduleTime.split(":")
                        set(Calendar.HOUR_OF_DAY, parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 8)
                        set(Calendar.MINUTE, parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                        add(Calendar.DAY_OF_YEAR, 1)
                    }.timeInMillis
                    ExactMedicationAlarmScheduler(context).scheduleAt(med, nextDay)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
