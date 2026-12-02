package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.database.CycleCareDatabase
import com.example.data.database.entity.CycleSettingsEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = CycleCareDatabase.getInstance(context)
                val settings = db.cycleSettingsDao().getSettings() ?: CycleSettingsEntity()
                val reminders = db.reminderDao().getAllReminders()
                ReminderScheduler.scheduleAll(context, settings, reminders)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
