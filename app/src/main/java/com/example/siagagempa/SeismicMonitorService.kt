package com.example.siagagempa

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.*
import java.util.concurrent.TimeUnit

class SeismicMonitorService : Service() {
    private val serviceJob = Job()
    private val serviceScope = CoroutineScope(Dispatchers.IO + serviceJob)
    private val repository = EarthquakeRepository()
    private var lastQuakeId: String? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createNotificationChannel()
        val notification = createNotification("Monitoring Seismic activity...", "Live Link Active")
        
        // FIX: Correctly handle API levels for Foreground Service start.
        // On API 34+, we MUST specify the type and have the corresponding permission.
        // On API 29-33, we can specify a type (like NONE) or just use the 2-arg version.
        // Direct reference to FOREGROUND_SERVICE_TYPE_SPECIAL_USE on API < 34 will cause a crash.
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            } else {
                startForeground(1, notification)
            }
        } catch (e: Exception) {
            android.util.Log.e("SiagaGempa", "Foreground service start failed", e)
            // Fallback to basic startForeground if the 3-arg one fails or throws
            try {
                startForeground(1, notification)
            } catch (ex: Exception) {
                stopSelf()
            }
        }

        startHighSpeedMonitor()
        return START_STICKY
    }

    private fun startHighSpeedMonitor() {
        serviceScope.launch {
            while (isActive) {
                try {
                    val result = repository.getRecentEarthquakes()
                    if (result is Resource.Success && result.data.isNotEmpty()) {
                        val latest = result.data.first()
                        val currentId = latest.DateTime + latest.Magnitude
                        
                        if (lastQuakeId != null && lastQuakeId != currentId) {
                            sendAlertNotification(latest)
                        }
                        lastQuakeId = currentId
                    }
                } catch (e: Exception) {
                    android.util.Log.e("SiagaGempa", "Monitoring network error", e)
                }
                // Reasonable polling interval for mobile data and battery
                delay(TimeUnit.SECONDS.toMillis(60)) 
            }
        }
    }

    private fun sendAlertNotification(gempa: Gempa) {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val alert = NotificationCompat.Builder(this, "seismic_alerts")
            .setSmallIcon(android.R.drawable.stat_notify_error)
            .setContentTitle("🚨 EARTHQUAKE DETECTED!")
            .setContentText("Mag: ${gempa.Magnitude} - ${gempa.Wilayah}")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .build()
        
        notificationManager.notify(System.currentTimeMillis().toInt(), alert)
    }

    private fun createNotification(title: String, content: String): Notification {
        return NotificationCompat.Builder(this, "monitor_channel")
            .setContentTitle(title)
            .setContentText(content)
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setOngoing(true)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val monitorChannel = NotificationChannel("monitor_channel", "Service Monitor", NotificationManager.IMPORTANCE_LOW)
            val alertChannel = NotificationChannel("seismic_alerts", "Seismic Alerts", NotificationManager.IMPORTANCE_HIGH).apply {
                enableVibration(true)
                description = "Urgent Earthquake Notifications"
            }
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.createNotificationChannel(monitorChannel)
            nm?.createNotificationChannel(alertChannel)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        serviceJob.cancel()
        super.onDestroy()
    }
}
