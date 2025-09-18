package com.seguimiento.android.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import com.seguimiento.android.R
import com.seguimiento.android.data.AppUsageDatabase
import com.seguimiento.android.data.AppUsageEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Date

class AppUsageTrackingService : Service() {

    private lateinit var usageStatsManager: UsageStatsManager
    private lateinit var packageManager: PackageManager
    private lateinit var database: AppUsageDatabase
    private lateinit var handler: Handler
    private lateinit var trackingRunnable: Runnable

    private var lastEventTime = 0L
    private val serviceScope = CoroutineScope(Dispatchers.IO)

    companion object {
        private const val NOTIFICATION_ID = 1
        private const val CHANNEL_ID = "app_tracking_channel"
        private const val TRACKING_INTERVAL = 10000L // 10 seconds - optimizado para menor consumo
    }

    override fun onCreate() {
        super.onCreate()

        usageStatsManager = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        packageManager = packageManager
        database = AppUsageDatabase.getDatabase(this)
        handler = Handler(Looper.getMainLooper())

        createNotificationChannel()
        startForeground(NOTIFICATION_ID, createNotification())

        setupTracking()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.service_title),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.service_description)
                setShowBadge(false)
            }

            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.service_title))
            .setContentText(getString(R.string.service_description))
            .setSmallIcon(android.R.drawable.ic_menu_info_details)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setShowWhen(false)
            .build()
    }

    private fun setupTracking() {
        lastEventTime = System.currentTimeMillis() - TRACKING_INTERVAL

        trackingRunnable = object : Runnable {
            override fun run() {
                trackAppUsage()
                handler.postDelayed(this, TRACKING_INTERVAL)
            }
        }

        handler.post(trackingRunnable)
    }

    private fun trackAppUsage() {
        val currentTime = System.currentTimeMillis()

        try {
            val usageEvents = usageStatsManager.queryEvents(lastEventTime, currentTime)
            val events = mutableListOf<AppUsageEntity>()

            while (usageEvents.hasNextEvent()) {
                val event = UsageEvents.Event()
                usageEvents.getNextEvent(event)

                when (event.eventType) {
                    UsageEvents.Event.ACTIVITY_RESUMED,
                    UsageEvents.Event.ACTIVITY_PAUSED -> {
                        val appName = getAppName(event.packageName)
                        val eventType = when (event.eventType) {
                            UsageEvents.Event.ACTIVITY_RESUMED -> "OPENED"
                            UsageEvents.Event.ACTIVITY_PAUSED -> "CLOSED"
                            else -> "UNKNOWN"
                        }

                        events.add(
                            AppUsageEntity(
                                packageName = event.packageName,
                                appName = appName,
                                timestamp = Date(event.timeStamp),
                                eventType = eventType
                            )
                        )
                    }
                }
            }

            if (events.isNotEmpty()) {
                serviceScope.launch {
                    database.appUsageDao().insertUsageLogs(events)
                }
            }

            lastEventTime = currentTime

        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun getAppName(packageName: String): String {
        return try {
            val applicationInfo = packageManager.getApplicationInfo(packageName, 0)
            packageManager.getApplicationLabel(applicationInfo).toString()
        } catch (e: PackageManager.NameNotFoundException) {
            packageName
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(trackingRunnable)
    }
}