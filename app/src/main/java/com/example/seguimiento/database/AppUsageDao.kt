package com.example.seguimiento.database

import androidx.lifecycle.LiveData
import androidx.room.*

/**
 * Data Access Object for app usage events
 */
@Dao
interface AppUsageDao {

    @Query("SELECT * FROM app_usage_events ORDER BY startTime DESC")
    fun getAllUsageEvents(): LiveData<List<AppUsageEntity>>

    @Query("SELECT * FROM app_usage_events WHERE date = :date ORDER BY startTime DESC")
    fun getUsageEventsByDate(date: String): LiveData<List<AppUsageEntity>>

    @Query("SELECT * FROM app_usage_events WHERE packageName = :packageName ORDER BY startTime DESC")
    fun getUsageEventsByPackage(packageName: String): LiveData<List<AppUsageEntity>>

    @Query("SELECT * FROM app_usage_events WHERE date BETWEEN :startDate AND :endDate ORDER BY startTime DESC")
    fun getUsageEventsByDateRange(startDate: String, endDate: String): LiveData<List<AppUsageEntity>>

    @Query("SELECT packageName, appName, SUM(duration) as totalDuration, COUNT(*) as usageCount, MAX(startTime) as lastUsed FROM app_usage_events WHERE date = :date GROUP BY packageName ORDER BY totalDuration DESC")
    fun getDailyAppSummary(date: String): LiveData<List<AppSummary>>

    @Query("SELECT packageName, appName, SUM(duration) as totalDuration, COUNT(*) as usageCount, MAX(startTime) as lastUsed FROM app_usage_events WHERE date BETWEEN :startDate AND :endDate GROUP BY packageName ORDER BY totalDuration DESC")
    fun getAppSummaryByDateRange(startDate: String, endDate: String): LiveData<List<AppSummary>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUsageEvent(event: AppUsageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUsageEvents(events: List<AppUsageEntity>)

    @Update
    suspend fun updateUsageEvent(event: AppUsageEntity)

    @Delete
    suspend fun deleteUsageEvent(event: AppUsageEntity)

    @Query("DELETE FROM app_usage_events WHERE date < :cutoffDate")
    suspend fun deleteOldEvents(cutoffDate: String)

    @Query("DELETE FROM app_usage_events")
    suspend fun deleteAllEvents()
}

/**
 * Data class for app usage summary
 */
data class AppSummary(
    val packageName: String,
    val appName: String,
    val totalDuration: Long,
    val usageCount: Int,
    val lastUsed: Long
)