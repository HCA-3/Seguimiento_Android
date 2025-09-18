package com.example.seguimiento.service

import android.app.usage.UsageStats
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import com.example.seguimiento.data.AppInfo
import com.example.seguimiento.data.AppUsageEvent
import java.text.SimpleDateFormat
import java.util.*

/**
 * Service to handle app usage statistics
 */
class UsageStatsService(private val context: Context) {

    private val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
    private val packageManager = context.packageManager
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    /**
     * Get usage statistics for today
     */
    fun getTodayUsageStats(): List<AppInfo> {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        val startTime = calendar.timeInMillis
        val endTime = System.currentTimeMillis()

        return getUsageStats(startTime, endTime)
    }

    /**
     * Get usage statistics for a specific date range
     */
    fun getUsageStats(startTime: Long, endTime: Long): List<AppInfo> {
        val usageStats = usageStatsManager.queryUsageStats(
            UsageStatsManager.INTERVAL_DAILY,
            startTime,
            endTime
        )

        val appInfoList = mutableListOf<AppInfo>()

        for (usageStat in usageStats) {
            if (usageStat.totalTimeInForeground > 0 && !isSystemApp(usageStat.packageName)) {
                val appInfo = getAppInfo(usageStat)
                if (appInfo != null) {
                    appInfoList.add(appInfo)
                }
            }
        }

        return appInfoList.sortedByDescending { it.totalUsageTime }
    }

    /**
     * Get detailed usage events for today
     */
    fun getTodayUsageEvents(): List<AppUsageEvent> {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        val startTime = calendar.timeInMillis
        val endTime = System.currentTimeMillis()

        return getUsageEvents(startTime, endTime)
    }

    /**
     * Get detailed usage events for a specific date range
     */
    fun getUsageEvents(startTime: Long, endTime: Long): List<AppUsageEvent> {
        val usageEvents = usageStatsManager.queryEvents(startTime, endTime)
        val appUsageEvents = mutableListOf<AppUsageEvent>()
        val activeApps = mutableMapOf<String, Date>()

        while (usageEvents.hasNextEvent()) {
            val event = android.app.usage.UsageEvents.Event()
            usageEvents.getNextEvent(event)

            val packageName = event.packageName
            val eventTime = Date(event.timeStamp)
            val appName = getAppName(packageName)

            when (event.eventType) {
                android.app.usage.UsageEvents.Event.ACTIVITY_RESUMED -> {
                    // App started
                    activeApps[packageName] = eventTime
                }
                android.app.usage.UsageEvents.Event.ACTIVITY_PAUSED -> {
                    // App paused/stopped
                    val startTime = activeApps[packageName]
                    if (startTime != null) {
                        val duration = eventTime.time - startTime.time
                        // Record all user sessions (even brief ones)
                        if (duration > 500) {
                            val usageEvent = AppUsageEvent(
                                packageName = packageName,
                                appName = appName,
                                startTime = startTime,
                                endTime = eventTime,
                                duration = duration,
                                date = dateFormat.format(startTime)
                            )
                            appUsageEvents.add(usageEvent)
                        }
                        activeApps.remove(packageName)
                    }
                }
            }
        }

        // Handle apps that are still active
        for ((packageName, startTime) in activeApps) {
            if (!isSystemApp(packageName)) {
                val duration = System.currentTimeMillis() - startTime.time
                // Record all active sessions (even brief ones)
                if (duration > 500) { // Reduced to 0.5 seconds
                    val usageEvent = AppUsageEvent(
                        packageName = packageName,
                        appName = getAppName(packageName),
                        startTime = startTime,
                        endTime = null, // Still active
                        duration = duration,
                        date = dateFormat.format(startTime)
                    )
                    appUsageEvents.add(usageEvent)
                }
            }
        }

        return appUsageEvents.sortedByDescending { it.startTime }
    }

    /**
     * Convert UsageStats to AppInfo
     */
    private fun getAppInfo(usageStats: UsageStats): AppInfo? {
        return try {
            val applicationInfo = packageManager.getApplicationInfo(usageStats.packageName, 0)
            val appName = packageManager.getApplicationLabel(applicationInfo).toString()
            val icon = packageManager.getApplicationIcon(applicationInfo)
            val lastUsed = dateFormat.format(Date(usageStats.lastTimeUsed))

            AppInfo(
                packageName = usageStats.packageName,
                appName = appName,
                icon = icon,
                totalUsageTime = usageStats.totalTimeInForeground,
                lastUsed = lastUsed,
                usageCount = 1 // This would need to be calculated from events
            )
        } catch (e: PackageManager.NameNotFoundException) {
            null
        }
    }

    /**
     * Get app name from package name
     */
    private fun getAppName(packageName: String): String {
        return try {
            val applicationInfo = packageManager.getApplicationInfo(packageName, 0)
            packageManager.getApplicationLabel(applicationInfo).toString()
        } catch (e: PackageManager.NameNotFoundException) {
            packageName
        }
    }

    /**
     * Check if usage access permission is granted
     */
    fun hasUsageStatsPermission(): Boolean {
        val usageStats = usageStatsManager.queryUsageStats(
            UsageStatsManager.INTERVAL_DAILY,
            System.currentTimeMillis() - 1000 * 60,
            System.currentTimeMillis()
        )
        return usageStats.isNotEmpty()
    }

    /**
     * Check if an app is a system app that should be filtered out
     */
    private fun isSystemApp(packageName: String): Boolean {
        return try {
            val applicationInfo = packageManager.getApplicationInfo(packageName, 0)

            // Filter out system apps and common system packages
            val isSystemApp = (applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val isUpdatedSystemApp = (applicationInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0

            // List of system packages and background services to exclude
            val systemPackages = setOf(
                "com.android.systemui",
                "android",
                "com.android.launcher",
                "com.android.launcher3",
                "com.android.settings",
                "com.google.android.gms",
                "com.google.android.gsf",
                "com.android.phone",
                "com.android.dialer",
                "com.android.contacts",
                "com.android.inputmethod",
                "com.android.keyboard",
                "com.google.android.inputmethod",
                "com.samsung.android",
                "com.sec.android",
                "com.android.bluetooth",
                "com.android.nfc",
                "com.android.providers",
                "com.android.server",
                "com.android.shell",
                "com.google.android.packageinstaller",
                "com.android.packageinstaller",
                "com.google.android.apps.nexuslauncher",
                "com.miui.home",
                "com.huawei.android.launcher",
                "com.oneplus.launcher",
                "com.android.chrome", // Browser can be background
                "com.google.android.webview",
                "com.android.webview",
                "com.google.android.tts",
                "com.android.captiveportallogin",
                "com.google.android.permissioncontroller",
                "com.android.permissioncontroller"
            )

            // Check if it's a system app or in our exclusion list
            isSystemApp || systemPackages.any { packageName.startsWith(it) }

        } catch (e: PackageManager.NameNotFoundException) {
            true // If we can't find the package, assume it's a system app
        }
    }
}