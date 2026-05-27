package com.myapp.careforher.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.myapp.careforher.R
import com.myapp.careforher.data.local.CareDatabase
import com.myapp.careforher.domain.Role
import com.myapp.careforher.sync.FirebaseSyncGateway
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

object MedicineReminderScheduler {
    const val CHANNEL_ID = "medicine_reminders"
    const val EXTRA_SLOT = "slot"
    const val EXTRA_SCHEDULE_ID = "schedule_id"
    const val EXTRA_TIME = "time"

    fun ensureScheduled(context: Context) {
        CareNotificationChannels.ensureAll(context)
        createChannel(context)
        if (FirebaseSyncGateway(context).currentRole() != Role.Patient) return
        CoroutineScope(Dispatchers.IO).launch {
            CareDatabase.get(context).careDao().getMedicineSchedules()
                .filter { it.enabled }
                .forEach { schedule ->
                    runCatching {
                        schedule(
                            context = context,
                            id = schedule.id,
                            slot = schedule.name,
                            time = LocalTime.parse(schedule.time).minusMinutes(5)
                        )
                    }
                }
        }
    }

    fun scheduleNext(context: Context, id: String, slot: String, time: String) {
        schedule(
            context = context,
            id = id,
            slot = slot,
            time = LocalTime.parse(time)
        )
    }

    fun cancelMedicine(context: Context, id: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(pendingIntent(context, id, "Medicine reminder", LocalTime.MIDNIGHT))
    }

    fun showNotification(context: Context, slot: String) {
        createChannel(context)
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(slot)
            .setContentText("A gentle Care for Her reminder to log this dose.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVibrate(longArrayOf(0, 180, 90, 180, 90, 420))
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(slot.hashCode(), notification)
    }

    private fun schedule(context: Context, id: String, slot: String, time: LocalTime) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            nextTriggerMillis(time),
            pendingIntent(context, id, slot, time)
        )
    }

    private fun pendingIntent(context: Context, id: String, slot: String, time: LocalTime): PendingIntent {
        val intent = Intent(context, MedicineReminderReceiver::class.java)
            .putExtra(EXTRA_SLOT, slot)
            .putExtra(EXTRA_SCHEDULE_ID, id)
            .putExtra(EXTRA_TIME, time.toString())
        return PendingIntent.getBroadcast(
            context,
            id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun nextTriggerMillis(time: LocalTime): Long {
        val now = LocalDateTime.now()
        val today = now.toLocalDate().atTime(time)
        val target = if (today.isAfter(now)) today else today.plusDays(1)
        return target.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    private fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Medicine reminders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Medicine schedule reminders"
            vibrationPattern = longArrayOf(0, 180, 90, 180, 90, 420)
            enableVibration(true)
        }
        manager.createNotificationChannel(channel)
    }
}
