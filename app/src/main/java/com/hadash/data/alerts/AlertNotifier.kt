package com.hadash.data.alerts

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.hadash.MainActivity
import com.hadash.R
import com.hadash.data.model.AlertRule

/** Posts the notifications raised by [AlertMonitor]. */
class AlertNotifier(private val context: Context) {

    private val manager = NotificationManagerCompat.from(context)

    init {
        createChannels()
    }

    /** On Android 13+ the user has to grant notifications explicitly. */
    fun canPost(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            manager.areNotificationsEnabled()
        }

    // canPost() is the runtime check lint cannot see through.
    @SuppressLint("MissingPermission")
    fun notifyAlert(rule: AlertRule, message: String, recovered: Boolean) {
        if (!canPost()) return
        val notification = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_alert)
            .setContentTitle(if (recovered) "${rule.displayName} · v normálu" else rule.displayName)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(if (recovered) NotificationCompat.PRIORITY_DEFAULT else NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent())
            .build()
        runCatching { manager.notify(rule.id.hashCode(), notification) }
    }

    /** The persistent notification required by the background monitoring service. */
    fun buildOngoingNotification(activeRules: Int): Notification =
        NotificationCompat.Builder(context, CHANNEL_SERVICE)
            .setSmallIcon(R.drawable.ic_alert)
            .setContentTitle("HA Dash hlídá entity")
            .setContentText(
                if (activeRules == 1) "1 aktivní hlídání" else "$activeRules aktivních hlídání"
            )
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setOngoing(true)
            .setShowWhen(false)
            .setContentIntent(openAppIntent())
            .build()

    private fun openAppIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun createChannels() {
        val system = context.getSystemService(NotificationManager::class.java) ?: return
        system.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ALERTS,
                "Upozornění na entity",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply { description = "Překročení prahů a změny stavů, které si hlídáš" }
        )
        system.createNotificationChannel(
            NotificationChannel(
                CHANNEL_SERVICE,
                "Hlídání na pozadí",
                NotificationManager.IMPORTANCE_MIN,
            ).apply { description = "Trvalé oznámení, díky kterému hlídání běží i po zavření aplikace" }
        )
    }

    companion object {
        const val CHANNEL_ALERTS = "alerts"
        const val CHANNEL_SERVICE = "monitor"
        const val ONGOING_NOTIFICATION_ID = 4711
    }
}
