package com.example.core.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R

class SmartNotificationManager(private val context: Context) {
    companion object {
        const val CHANNEL_NETWORK = "router_network_alerts"
        const val CHANNEL_QUOTA = "router_quota_alerts"
        const val CHANNEL_UPDATES = "router_app_updates"
    }

    init {
        ensureChannels()
    }

    private fun ensureChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val channels = listOf(
                NotificationChannel(
                    CHANNEL_NETWORK,
                    "Network & Device Alerts",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply { description = "Alerts for new devices, disconnections, and outages" },
                NotificationChannel(
                    CHANNEL_QUOTA,
                    "Internet Quota Alerts",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply { description = "Alerts at 50%, 75%, 90%, and 100% quota usage" },
                NotificationChannel(
                    CHANNEL_UPDATES,
                    "App Updates",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply { description = "Notifications when a new Router Salahovich update is published" }
            )
            channels.forEach { manager.createNotificationChannel(it) }
        }
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun notify(channelId: String, notificationId: Int, title: String, message: String) {
        if (!hasNotificationPermission()) return
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }
}
