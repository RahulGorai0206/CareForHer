package com.myapp.careforher.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class MedicineReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val slot = intent.getStringExtra(MedicineReminderScheduler.EXTRA_SLOT) ?: "Medicine reminder"
        val id = intent.getStringExtra(MedicineReminderScheduler.EXTRA_SCHEDULE_ID) ?: slot
        val time = intent.getStringExtra(MedicineReminderScheduler.EXTRA_TIME) ?: "08:00"
        MedicineReminderScheduler.showNotification(context, slot)
        MedicineReminderScheduler.scheduleNext(context, id, slot, time)
    }
}
