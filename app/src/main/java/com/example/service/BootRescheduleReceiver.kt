package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.Live247Application
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? Live247Application ?: return@launch
                val schedules = app.container.repository.getEnabledSchedulesOnce()
                schedules.forEach { BroadcastScheduler.scheduleReminder(context, it) }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
