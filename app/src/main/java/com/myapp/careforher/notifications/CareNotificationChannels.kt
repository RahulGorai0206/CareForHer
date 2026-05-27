package com.myapp.careforher.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build

object CareNotificationChannels {
    const val BUZZ_CHANNEL_ID = "partner_buzzes"
    private val buzzVibration = longArrayOf(0, 220, 90, 220, 90, 520)

    fun ensureAll(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(
            NotificationChannel(
                BUZZ_CHANNEL_ID,
                "Partner buzzes",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Support buzzes sent by your partner"
                vibrationPattern = buzzVibration
                enableVibration(true)
            }
        )
    }

    fun buzzPattern(): LongArray = buzzVibration.copyOf()
}
