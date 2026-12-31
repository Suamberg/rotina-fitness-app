package com.rotinafitness.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.rotinafitness.app.MainActivity
import com.rotinafitness.app.R
import com.rotinafitness.app.data.local.AppDatabase
import com.rotinafitness.app.data.local.UserPreferencesStore
import com.rotinafitness.app.data.local.WaterLogEntity
import com.rotinafitness.app.notifications.SupabaseSyncWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.UUID

class HydrationWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateWidgets(context, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_WIDGET_ADD_WATER) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val now = System.currentTimeMillis()
                    val todayKey = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
                    AppDatabase.getInstance(context).appDao().upsertWaterLog(
                        WaterLogEntity(
                            id = UUID.randomUUID().toString(),
                            amountMl = QUICK_ADD_ML,
                            beverageType = "Widget",
                            dateKey = todayKey,
                            loggedAt = now,
                            updatedAt = now,
                            pendingSync = true
                        )
                    )
                    SupabaseSyncWorker.enqueueImmediate(context)
                    refreshAll(context)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    companion object {
        const val ACTION_WIDGET_ADD_WATER = "com.rotinafitness.app.ACTION_WIDGET_ADD_WATER"
        private const val QUICK_ADD_ML = 250

        fun refreshAll(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val componentName = ComponentName(context, HydrationWidgetProvider::class.java)
            val ids = appWidgetManager.getAppWidgetIds(componentName)
            if (ids.isEmpty()) return
            CoroutineScope(Dispatchers.IO).launch {
                updateWidgets(context, appWidgetManager, ids)
            }
        }

        private suspend fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val todayKey = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
            val totalMl = AppDatabase.getInstance(context).appDao().getTotalWaterForDate(todayKey)
            val goalMl = UserPreferencesStore(context).getSnapshot().dailyWaterGoalMl

            val openAppIntent = Intent(context, MainActivity::class.java)
            val openAppPendingIntent = PendingIntent.getActivity(
                context,
                1001,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val addWaterIntent = Intent(context, HydrationWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_ADD_WATER
            }
            val addWaterPendingIntent = PendingIntent.getBroadcast(
                context,
                1002,
                addWaterIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val progressPct = ((totalMl.toFloat() / goalMl.coerceAtLeast(1)) * 100f).toInt().coerceIn(0, 100)
            for (widgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_hydration).apply {
                    setTextViewText(R.id.widget_hydration_value, "$totalMl / $goalMl ml")
                    setProgressBar(R.id.widget_hydration_progress, 100, progressPct, false)
                    setOnClickPendingIntent(R.id.widget_hydration_root, openAppPendingIntent)
                    setOnClickPendingIntent(R.id.widget_hydration_title, openAppPendingIntent)
                    setOnClickPendingIntent(R.id.widget_hydration_value, openAppPendingIntent)
                    setOnClickPendingIntent(R.id.widget_hydration_add_btn, addWaterPendingIntent)
                }
                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }
}
