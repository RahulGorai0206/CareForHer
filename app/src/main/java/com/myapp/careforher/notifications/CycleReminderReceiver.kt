package com.myapp.careforher.notifications

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.myapp.careforher.R
import com.myapp.careforher.data.local.CareDatabase
import com.myapp.careforher.domain.CyclePredictor
import com.myapp.careforher.domain.Role
import com.myapp.careforher.sync.FirebaseSyncGateway
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit

class CycleReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = CareDatabase.get(context).careDao()
                val role = FirebaseSyncGateway(context).currentRole()
                val cycleEntities = dao.getCycleLogs()
                
                // Map entities to domain models
                val cycles = cycleEntities.map { entity ->
                    com.myapp.careforher.domain.CycleLog(
                        id = entity.id,
                        startDate = LocalDate.parse(entity.startDate),
                        endDate = entity.endDate?.let { LocalDate.parse(it) },
                        flowIntensity = entity.flowIntensity,
                        cycleType = entity.cycleType,
                        physicalSymptoms = entity.physicalSymptoms?.split(",")?.filter { it.isNotBlank() } ?: emptyList(),
                        moods = entity.moods?.split(",")?.filter { it.isNotBlank() } ?: emptyList(),
                        painLevel = entity.painLevel,
                        discharge = entity.discharge,
                        medications = entity.medications?.split(",")?.filter { it.isNotBlank() } ?: emptyList(),
                        basalTemp = entity.basalTemp,
                        notes = entity.notes ?: ""
                    )
                }

                val today = LocalDate.now()
                val latest = cycles.maxByOrNull { it.startDate }
                var isMenstruating = false
                if (latest != null) {
                    if (latest.endDate == null || !latest.endDate.isBefore(today)) {
                        isMenstruating = true
                    }
                }

                val prediction = CyclePredictor.predict(cycles, today)

                if (isMenstruating) {
                    // Send "Log your flow" notification
                    val title = if (role == Role.Patient) "Checking in on you" else "She might need you ❤️"
                    val text = if (role == Role.Patient) {
                        "Logging your symptoms helps us understand your body better. How is today going?"
                    } else {
                        "Her period is active today. Extra hugs and patience go a long way."
                    }
                    showNotification(context, title, text)
                } else if (prediction.windowStart != null) {
                    val daysUntil = ChronoUnit.DAYS.between(today, prediction.windowStart)
                    if (daysUntil in 0..2) {
                        // Send "Period approaching" notification
                        val title = if (role == Role.Patient) "Gentle reminder" else "Care reminder"
                        val text = if (role == Role.Patient) {
                            "Your body is preparing for its next cycle in $daysUntil days. Take it easy!"
                        } else {
                            "Her cycle begins in $daysUntil days. Maybe grab her favorite snacks?"
                        }
                        showNotification(context, title, text)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun showNotification(context: Context, title: String, text: String) {
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val notification = NotificationCompat.Builder(context, CycleReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(title.hashCode(), notification)
    }
}
