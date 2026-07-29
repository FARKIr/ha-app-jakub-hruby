package com.hadash.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.hadash.ServiceLocator
import com.hadash.data.alerts.AlertNotifier

/**
 * Keeps the process (and with it the WebSocket connection and [AlertMonitor])
 * alive while the app is not on screen, so threshold alerts still arrive.
 *
 * Started only when the user turns background monitoring on.
 */
class MonitorService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val repository = ServiceLocator.repository(this)
        val activeRules = repository.config.value.alerts.count { it.enabled }
        val notification = ServiceLocator.alertMonitor(this).ongoingNotification(activeRules)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceCompat.startForeground(
                this,
                AlertNotifier.ONGOING_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
            )
        } else {
            startForeground(AlertNotifier.ONGOING_NOTIFICATION_ID, notification)
        }

        repository.resumeLiveUpdates()
        return START_STICKY
    }

    companion object {
        /** Starts or stops the service so it matches the user's preference. */
        fun sync(context: Context, enabled: Boolean) {
            val intent = Intent(context, MonitorService::class.java)
            runCatching {
                if (enabled) {
                    ContextCompat.startForegroundService(context, intent)
                } else {
                    context.stopService(intent)
                }
            }
        }
    }
}
