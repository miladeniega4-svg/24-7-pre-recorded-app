package com.example.service

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.R
import com.example.data.local.BroadcastScheduleEntity

object BroadcastScheduler {
    const val CHANNEL_LIVE_ID = "live247_broadcast_channel"
    const val CHANNEL_SCHEDULE_ID = "live247_schedule_channel"
    const val EXTRA_SCHEDULE_ID = "extra_schedule_id"
    const val EXTRA_SCHEDULE_TITLE = "extra_schedule_title"
    const val EXTRA_IS_COUNTDOWN = "extra_is_countdown"

    fun ensureNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val liveChannel = NotificationChannel(
            CHANNEL_LIVE_ID,
            context.getString(R.string.notification_channel_live_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.notification_channel_live_desc)
            setShowBadge(false)
        }

        val scheduleChannel = NotificationChannel(
            CHANNEL_SCHEDULE_ID,
            context.getString(R.string.notification_channel_schedule_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notification_channel_schedule_desc)
        }

        manager.createNotificationChannel(liveChannel)
        manager.createNotificationChannel(scheduleChannel)
    }

    fun scheduleReminder(context: Context, schedule: BroadcastScheduleEntity) {
        if (!schedule.enabled) {
            cancelReminder(context, schedule.id)
            return
        }
        val triggerAt = schedule.startEpochMillis - (schedule.reminderMinutesBefore * 60_000L)
        val effectiveTrigger = if (triggerAt > System.currentTimeMillis() + 2_000L) {
            triggerAt
        } else if (schedule.startEpochMillis > System.currentTimeMillis() + 2_000L) {
            schedule.startEpochMillis
        } else {
            return
        }

        val intent = Intent(context, ScheduleReminderReceiver::class.java).apply {
            putExtra(EXTRA_SCHEDULE_ID, schedule.id)
            putExtra(EXTRA_SCHEDULE_TITLE, schedule.title)
            putExtra(EXTRA_IS_COUNTDOWN, schedule.isCountdownEvent)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            schedule.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        try {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                effectiveTrigger,
                pendingIntent
            )
        } catch (_: SecurityException) {
            // Gracefully ignore if exact alarm permission is restricted
        }
    }

    fun cancelReminder(context: Context, scheduleId: Long) {
        val intent = Intent(context, ScheduleReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            scheduleId.toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }
}
