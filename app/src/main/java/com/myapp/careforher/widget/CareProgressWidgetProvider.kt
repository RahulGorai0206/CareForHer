package com.myapp.careforher.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.myapp.careforher.MainActivity
import com.myapp.careforher.R
import com.myapp.careforher.data.local.CareDatabase
import com.myapp.careforher.data.repository.OfflineCareRepository
import com.myapp.careforher.domain.Role
import com.myapp.careforher.sync.FirebaseSyncGateway
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

class CareProgressWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        updateWidgets(context, manager, ids)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_BUZZ) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                runCatching {
                    val dao = CareDatabase.get(context).careDao()
                    val gateway = FirebaseSyncGateway(context)
                    OfflineCareRepository(dao, gateway).sendBuzz(LocalDate.now(), "movement")
                    updateAll(context)
                }
                pendingResult.finish()
            }
        }
        if (intent.action == ACTION_REFRESH) {
            updateAll(context)
        }
    }

    companion object {
        private const val ACTION_BUZZ = "com.myapp.careforher.widget.BUZZ"
        private const val ACTION_REFRESH = "com.myapp.careforher.widget.REFRESH"

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, CareProgressWidgetProvider::class.java)
            updateWidgets(context, manager, manager.getAppWidgetIds(component))
        }

        private fun updateWidgets(context: Context, manager: AppWidgetManager, ids: IntArray) {
            if (ids.isEmpty()) return
            CoroutineScope(Dispatchers.IO).launch {
                val dao = CareDatabase.get(context).careDao()
                val log = dao.getDailyLog(LocalDate.now().toString())
                val scheduleCount = dao.getMedicineSchedules().count { it.enabled }
                val completedMedicines = log?.completedMedicineIds
                    ?.split(",")
                    ?.count { it.isNotBlank() }
                    ?: 0
                val completed = completedMedicines + listOf(
                    log?.balancedMeals == true,
                    log?.movement == true
                ).count { it }
                val total = scheduleCount + 2
                val progress = if (total == 0) 0 else (completed * 100) / total
                val buzzes = log?.buzzCount ?: 0
                val role = FirebaseSyncGateway(context).currentRole()

                withContext(Dispatchers.Main) {
                    ids.forEach { id ->
                        manager.updateAppWidget(
                            id,
                            buildViews(
                                context = context,
                                progress = progress,
                                completed = completed,
                                total = total,
                                buzzes = buzzes,
                                showBuzz = role == Role.Partner
                            )
                        )
                    }
                }
            }
        }

        private fun buildViews(
            context: Context,
            progress: Int,
            completed: Int,
            total: Int,
            buzzes: Int,
            showBuzz: Boolean
        ): RemoteViews {
            return RemoteViews(context.packageName, R.layout.widget_care_progress).apply {
                setTextViewText(R.id.widget_title, "Care for Her")
                setTextViewText(R.id.widget_progress_text, "$completed of $total done")
                setTextViewText(R.id.widget_buzz_count, "$buzzes buzzes")
                setProgressBar(R.id.widget_progress_bar, 100, progress, false)
                setViewVisibility(R.id.widget_buzz_button, if (showBuzz) View.VISIBLE else View.GONE)
                setOnClickPendingIntent(R.id.widget_root, openAppIntent(context))
                setOnClickPendingIntent(R.id.widget_buzz_button, buzzIntent(context))
                setOnClickPendingIntent(R.id.widget_refresh_button, refreshIntent(context))
            }
        }

        private fun openAppIntent(context: Context): PendingIntent {
            return PendingIntent.getActivity(
                context,
                3401,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun buzzIntent(context: Context): PendingIntent {
            return PendingIntent.getBroadcast(
                context,
                3402,
                Intent(context, CareProgressWidgetProvider::class.java).setAction(ACTION_BUZZ),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun refreshIntent(context: Context): PendingIntent {
            return PendingIntent.getBroadcast(
                context,
                3403,
                Intent(context, CareProgressWidgetProvider::class.java).setAction(ACTION_REFRESH),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
