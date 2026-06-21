package com.test.vanajagratha.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.test.vanajagratha.MainActivity
import com.test.vanajagratha.R

class GeofenceNotificationHelper(
    private val context: Context
) {

    private val notificationManager = NotificationManagerCompat.from(context)

    init {
        createChannels()
    }

    fun showWarningAlertNotification(zoneId: String) {
        val notification = NotificationCompat.Builder(context, CHANNEL_WARNING)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Wildlife nearby")
            .setContentText("You are entering a wildlife caution zone. Zone: $zoneId")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .setAutoCancel(true)
            .setContentIntent(createContentIntent())
            .build()

        notificationManager.notify(zoneId.hashCode(), notification)
    }

    fun showHighAlertNotification(zoneId: String) {
        val notification = NotificationCompat.Builder(context, CHANNEL_HIGH)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Danger: wildlife very close")
            .setContentText("High-risk wildlife zone entered. Move carefully. Zone: $zoneId")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(createContentIntent())
            .build()

        notificationManager.notify(HIGH_NOTIFICATION_ID_BASE + zoneId.hashCode(), notification)
    }

    private fun createContentIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        return PendingIntent.getActivity(
            context,
            2001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val warningChannel = NotificationChannel(
            CHANNEL_WARNING,
            "Wildlife Warning Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts when user enters nearby wildlife caution zones"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 200, 120, 200)
        }

        val highChannel = NotificationChannel(
            CHANNEL_HIGH,
            "Wildlife High Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "High priority alerts when user enters dangerous wildlife zones"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 400, 200, 400, 200, 400)
        }

        manager.createNotificationChannel(warningChannel)
        manager.createNotificationChannel(highChannel)
    }

    companion object {
        private const val CHANNEL_WARNING = "wildlife_warning_channel"
        private const val CHANNEL_HIGH = "wildlife_high_channel"
        private const val HIGH_NOTIFICATION_ID_BASE = 500000
    }
}