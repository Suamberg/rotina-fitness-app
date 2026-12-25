package com.rotinafitness.app.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build

object NotificationChannels {
    const val MEDICATIONS = "medications_exact_channel"
    const val HYDRATION = "hydration_reminder_channel"
    const val REST_TIMER = "workout_rest_channel"

    fun ensureCreated(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val medChannel = NotificationChannel(
            MEDICATIONS,
            "Lembretes de Remédios",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alarmes exatos para medicamentos de uso diário"
            enableVibration(true)
        }

        val waterChannel = NotificationChannel(
            HYDRATION,
            "Lembretes de Água",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Alertas periódicos de hidratação dentro da sua janela acordada"
        }

        val restChannel = NotificationChannel(
            REST_TIMER,
            "Descanso de Treino",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Aviso quando o descanso entre séries termina"
            enableVibration(true)
        }

        manager.createNotificationChannels(listOf(medChannel, waterChannel, restChannel))
    }
}
