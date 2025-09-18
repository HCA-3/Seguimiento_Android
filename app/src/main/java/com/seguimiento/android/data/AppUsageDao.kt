package com.seguimiento.android.data

import androidx.lifecycle.LiveData
import androidx.room.*
import java.util.Date

@Dao
interface AppUsageDao {

    @Query("SELECT * FROM app_usage ORDER BY timestamp DESC")
    fun getAllUsageLogs(): LiveData<List<AppUsageEntity>>

    @Query("SELECT * FROM app_usage WHERE DATE(timestamp/1000, 'unixepoch') = DATE('now') ORDER BY timestamp DESC")
    fun getTodayUsageLogs(): LiveData<List<AppUsageEntity>>

    @Query("SELECT * FROM app_usage WHERE packageName = :packageName ORDER BY timestamp DESC LIMIT 50")
    fun getUsageLogsForApp(packageName: String): LiveData<List<AppUsageEntity>>

    @Query("SELECT DISTINCT packageName, appName FROM app_usage ORDER BY appName ASC")
    fun getAllTrackedApps(): LiveData<List<AppInfo>>

    @Insert
    suspend fun insertUsageLog(appUsage: AppUsageEntity)

    @Insert
    suspend fun insertUsageLogs(appUsages: List<AppUsageEntity>)

    @Query("DELETE FROM app_usage WHERE timestamp < :cutoffDate")
    suspend fun deleteOldLogs(cutoffDate: Date)

    @Query("DELETE FROM app_usage")
    suspend fun deleteAllLogs()

    @Query("SELECT COUNT(*) FROM app_usage")
    suspend fun getLogCount(): Int
}

data class AppInfo(
    val packageName: String,
    val appName: String
)