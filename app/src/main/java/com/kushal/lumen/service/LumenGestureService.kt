package com.kushal.lumen.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.kushal.lumen.MainActivity
import com.kushal.lumen.R
import com.kushal.lumen.engine.LumenRuntime

/**
 * Foreground service that keeps LUMEN's sensor + optional mic gesture engine alive
 * while the screen is off or when multitasking.
 */
class LumenGestureService : Service() {
    override fun onCreate() {
        super.onCreate()
        LumenRuntime.init(applicationContext)
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_TOGGLE_TORCH) {
            LumenRuntime.torch.toggle(fromGesture = false)
        } else if (intent?.action == ACTION_STOP) {
            LumenRuntime.updateSettings { it.copy(backgroundService = false) }
            stopSelf()
            return START_NOT_STICKY
        }

        val notif = buildNotification()
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val base = ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            if (LumenRuntime.gestures.hasMicPermission()) {
                base or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            } else base
        } else 0

        ServiceCompat.startForeground(this, NOTIF_ID, notif, fgsType)
        LumenRuntime.gestures.start()
        return START_STICKY
    }

    override fun onDestroy() {
        if (!LumenRuntime.settings.value.backgroundService) {
            LumenRuntime.gestures.stop()
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createChannel() {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        val ch = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notif_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.notif_channel_desc)
            setShowBadge(false)
        }
        nm.createNotificationChannel(ch)
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val toggleIntent = PendingIntent.getService(
            this, 1,
            Intent(this, LumenGestureService::class.java).setAction(ACTION_TOGGLE_TORCH),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this, 2,
            Intent(this, LumenGestureService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val isOn = LumenRuntime.torchState.value.isOn
        val armed = LumenRuntime.configs.value.values.count { it.enabled }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_tile_lumen)
            .setContentTitle(if (isOn) "FlashGuesture // BEAM ACTIVE" else "FlashGuesture // $armed GESTURES ARMED")
            .setContentText("Motion & acoustic detectors standing by")
            .setContentIntent(openIntent)
            .setOngoing(true)
            .addAction(0, if (isOn) "Turn Off" else "Ignite", toggleIntent)
            .addAction(0, "Pause", stopIntent)
            .build()
    }

    companion object {
        const val CHANNEL_ID = "lumen_engine"
        const val NOTIF_ID = 707
        const val ACTION_TOGGLE_TORCH = "com.kushal.lumen.TOGGLE"
        const val ACTION_STOP = "com.kushal.lumen.STOP"
    }
}
