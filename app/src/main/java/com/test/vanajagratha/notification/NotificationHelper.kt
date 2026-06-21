package com.test.vanajagratha.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.test.vanajagratha.R
import com.test.vanajagratha.data.model.WildlifeReport

object NotificationHelper {

    const val CHANNEL_CRITICAL = "critical_alerts"
    const val CHANNEL_NEARBY = "nearby_alerts"
    const val CHANNEL_INFO = "info_alerts"

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE)
                as NotificationManager

        val criticalChannel = NotificationChannel(
            CHANNEL_CRITICAL,
            "Critical wildlife alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Very close wildlife threat alerts"
            enableVibration(true)
        }

        val nearbyChannel = NotificationChannel(
            CHANNEL_NEARBY,
            "Nearby wildlife alerts",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Wildlife activity nearby"
        }

        val infoChannel = NotificationChannel(
            CHANNEL_INFO,
            "General wildlife updates",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "General alert updates"
        }

        manager.createNotificationChannel(criticalChannel)
        manager.createNotificationChannel(nearbyChannel)
        manager.createNotificationChannel(infoChannel)
    }

    fun showAlert(
        context: Context,
        report: WildlifeReport,
        distanceMeters: Int
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

            if (!granted) return
        }

        val channelId = when {
            distanceMeters <= 500 -> CHANNEL_CRITICAL
            distanceMeters <= 2000 -> CHANNEL_NEARBY
            else -> CHANNEL_INFO
        }

        val title = when {
            distanceMeters <= 500 -> "High alert"
            distanceMeters <= 2000 -> "Nearby wildlife alert"
            else -> "Wildlife update"
        }

        val body = buildString {
            append(report.animalType.ifBlank { "Wild animal" })
            append(" reported near ")
            append(report.locality.ifBlank { "your area" })
            append(" • ")
            append(distanceMeters)
            append(" m away")
        }

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(
                if (distanceMeters <= 500) {
                    NotificationCompat.PRIORITY_HIGH
                } else {
                    NotificationCompat.PRIORITY_DEFAULT
                }
            )
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context)
            .notify(report.reportId.hashCode(), notification)
    }
}