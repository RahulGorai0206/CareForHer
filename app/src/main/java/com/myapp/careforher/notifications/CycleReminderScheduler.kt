package com.myapp.careforher.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

object CycleReminderScheduler {
    const val CHANNEL_ID = "cycle_reminders"

    fun ensureScheduled(context: Context) {
        createChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        
        // Schedule for 9:00 AM every day
        val time = LocalTime.of(9, 0)
        val now = LocalDateTime.now()
        var target = now.toLocalDate().atTime(time)
        if (target.isBefore(now)) {
            target = target.plusDays(1)
        }
        val triggerMillis = target.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

        alarmManager.setRepeating(
            AlarmManager.RTC_WAKEUP,
            triggerMillis,
            AlarmManager.INTERVAL_DAY,
            pendingIntent(context)
        )
    }

    private fun pendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, CycleReminderReceiver::class.java)
        return PendingIntent.getBroadcast(
            context,
            1001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Cycle reminders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Period and cycle phase reminders"
            vibrationPattern = longArrayOf(0, 180, 90, 180, 90, 420)
            enableVibration(true)
        }
        manager.createNotificationChannel(channel)
    }
}
