package com.example.service

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

class ScheduleReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        BroadcastScheduler.ensureNotificationChannels(context)
        val title = intent.getStringExtra(BroadcastScheduler.EXTRA_SCHEDULE_TITLE)
            ?: "Scheduled Live Broadcast"
        val isCountdown = intent.getBooleanExtra(BroadcastScheduler.EXTRA_IS_COUNTDOWN, false)
        val id = intent.getLongExtra(BroadcastScheduler.EXTRA_SCHEDULE_ID, System.currentTimeMillis()).toInt()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            id,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val body = if (isCountdown) {
            "Your New Year Countdown broadcast is starting soon. Ready to go live to Facebook 1 & 2."
        } else {
            "Starting soon — open 24/7 Live to monitor your dual Facebook RTMP broadcast."
        }

        val notification = NotificationCompat.Builder(context, BroadcastScheduler.CHANNEL_SCHEDULE_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        NotificationManagerCompat.from(context).notify(id, notification)
    }
}
