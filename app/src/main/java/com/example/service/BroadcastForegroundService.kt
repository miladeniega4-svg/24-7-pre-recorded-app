package com.example.service

import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.Live247Application
import com.example.MainActivity
import com.example.R

class BroadcastForegroundService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        BroadcastScheduler.ensureNotificationChannels(this)
        when (intent?.action) {
            ACTION_STOP -> {
                val app = applicationContext as? Live247Application
                app?.container?.liveStreamSdk?.stopLive()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }

            else -> {
                val title = intent?.getStringExtra(EXTRA_TITLE) ?: "24/7 Live Broadcast"
                val status = intent?.getStringExtra(EXTRA_STATUS) ?: "Streaming to Facebook RTMP"
                val notification = buildNotification(title, status)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
            }
        }
        return START_STICKY
    }

    private fun buildNotification(title: String, status: String) =
        NotificationCompat.Builder(this, BroadcastScheduler.CHANNEL_LIVE_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(status)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(
                PendingIntent.getActivity(
                    this,
                    100,
                    Intent(this, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            .addAction(
                0,
                "Stop Live",
                PendingIntent.getService(
                    this,
                    101,
                    Intent(this, BroadcastForegroundService::class.java).apply {
                        action = ACTION_STOP
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            .build()

    companion object {
        const val NOTIFICATION_ID = 24701
        const val ACTION_START = "com.example.action.START_LIVE_SERVICE"
        const val ACTION_STOP = "com.example.action.STOP_LIVE_SERVICE"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_STATUS = "extra_status"

        fun start(context: Context, title: String, status: String) {
            val intent = Intent(context, BroadcastForegroundService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_STATUS, status)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            try {
                context.stopService(Intent(context, BroadcastForegroundService::class.java))
            } catch (_: Exception) {
            }
        }
    }
}
