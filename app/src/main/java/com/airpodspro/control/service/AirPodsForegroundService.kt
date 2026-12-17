package com.airpodspro.control.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.airpodspro.control.R
import com.airpodspro.control.state.AirPodsRepository
import com.airpodspro.control.state.AirPodsUiState
import com.airpodspro.control.state.ConnectionState
import com.airpodspro.control.ui.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class AirPodsForegroundService : Service() {

    companion object {
        private const val CHANNEL_ID = "airpods_live_status"
        private const val NOTIFICATION_ID = 1001

        fun start(context: Context) {
            val intent = Intent(context, AirPodsForegroundService::class.java)
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, AirPodsForegroundService::class.java))
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var collectJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        AirPodsRepository.initialize(this)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notification = buildNotification(AirPodsRepository.state.value)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        AirPodsRepository.startBleMonitoring()
        if (AirPodsRepository.state.value.connectionState == ConnectionState.DISCONNECTED) {
            AirPodsRepository.connectAirPods()
        }

        collectJob?.cancel()
        collectJob = scope.launch {
            AirPodsRepository.state.collectLatest { state ->
                val nm = getSystemService(NotificationManager::class.java)
                nm.notify(NOTIFICATION_ID, buildNotification(state))
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        collectJob?.cancel()
        AirPodsRepository.stopBleMonitoring()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.notification_channel_desc)
            setShowBadge(false)
        }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun buildNotification(state: AirPodsUiState): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val l = state.leftBattery.percent?.let { "$it%" } ?: "--"
        val r = state.rightBattery.percent?.let { "$it%" } ?: "--"
        val c = state.caseBattery.percent?.let { "$it%" } ?: "--"

        val subtitle = if (state.connectionState == ConnectionState.CONNECTED) {
            "L $l • R $r • Case $c • ${state.noiseControlMode.label}"
        } else {
            state.statusMessage
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_airpods_qs)
            .setContentTitle(state.deviceName)
            .setContentText(subtitle)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(openIntent)
            .build()
    }
}
