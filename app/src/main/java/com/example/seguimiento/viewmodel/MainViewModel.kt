package com.example.seguimiento.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.seguimiento.data.AppInfo
import com.example.seguimiento.data.AppUsageEvent
import com.example.seguimiento.database.AppUsageDatabase
import com.example.seguimiento.database.AppUsageEntity
import com.example.seguimiento.service.UsageStatsService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

/**
 * ViewModel for the main activity
 */
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val usageStatsService = UsageStatsService(application)
    private val database = AppUsageDatabase.getDatabase(application)
    private val appUsageDao = database.appUsageDao()
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    private val _appSessionsList = MutableLiveData<List<AppUsageEvent>>()
    val appSessionsList: LiveData<List<AppUsageEvent>> = _appSessionsList

    private val _totalUsageTime = MutableLiveData<Long>()
    val totalUsageTime: LiveData<Long> = _totalUsageTime

    private val _sessionsCount = MutableLiveData<Int>()
    val sessionsCount: LiveData<Int> = _sessionsCount

    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading

    private val _hasPermission = MutableLiveData<Boolean>()
    val hasPermission: LiveData<Boolean> = _hasPermission

    private val _errorMessage = MutableLiveData<String?>()
    val errorMessage: LiveData<String?> = _errorMessage

    init {
        checkPermissionAndLoadData()
    }

    /**
     * Check if usage stats permission is granted and load data
     */
    fun checkPermissionAndLoadData() {
        viewModelScope.launch {
            val hasUsagePermission = withContext(Dispatchers.IO) {
                usageStatsService.hasUsageStatsPermission()
            }

            _hasPermission.value = hasUsagePermission

            if (hasUsagePermission) {
                loadTodayUsageData()
            }
        }
    }

    /**
     * Load today's usage data
     */
    fun loadTodayUsageData() {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            try {
                val todayUsageEvents = withContext(Dispatchers.IO) {
                    usageStatsService.getTodayUsageEvents()
                }

                // Save events to database
                saveUsageEventsToDatabase(todayUsageEvents)

                // Update UI with individual sessions
                _appSessionsList.value = todayUsageEvents
                _totalUsageTime.value = todayUsageEvents.sumOf { it.duration }
                _sessionsCount.value = todayUsageEvents.size

            } catch (e: Exception) {
                _errorMessage.value = "Error loading usage data: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    /**
     * Load usage data for a specific date
     */
    fun loadUsageDataForDate(date: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            try {
                // Get data from database
                val appSummaries = withContext(Dispatchers.IO) {
                    appUsageDao.getDailyAppSummary(date)
                }

                // Convert to AppInfo list (this would need to be observed)
                // For now, we'll use the current implementation

            } catch (e: Exception) {
                _errorMessage.value = "Error loading data for date: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    /**
     * Save usage events to database
     */
    private suspend fun saveUsageEventsToDatabase(events: List<AppUsageEvent>) {
        withContext(Dispatchers.IO) {
            try {
                val entities = events.map { event ->
                    AppUsageEntity(
                        packageName = event.packageName,
                        appName = event.appName,
                        startTime = event.startTime,
                        endTime = event.endTime,
                        duration = event.duration,
                        date = event.date
                    )
                }
                appUsageDao.insertUsageEvents(entities)
            } catch (e: Exception) {
                // Handle database error
                _errorMessage.postValue("Error saving data: ${e.message}")
            }
        }
    }

    /**
     * Format time duration to human readable string
     */
    fun formatDuration(milliseconds: Long): String {
        val totalSeconds = milliseconds / 1000
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60

        return when {
            hours > 0 -> "${hours}h ${minutes}m"
            minutes > 0 -> "${minutes}m"
            else -> "< 1m"
        }
    }

    /**
     * Clear error message
     */
    fun clearError() {
        _errorMessage.value = null
    }

    /**
     * Refresh data
     */
    fun refreshData() {
        checkPermissionAndLoadData()
    }

    /**
     * Clean old data from database (keep last 30 days)
     */
    fun cleanOldData() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                try {
                    val calendar = Calendar.getInstance()
                    calendar.add(Calendar.DAY_OF_YEAR, -30)
                    val cutoffDate = dateFormat.format(calendar.time)
                    appUsageDao.deleteOldEvents(cutoffDate)
                } catch (e: Exception) {
                    // Handle error silently or log
                }
            }
        }
    }
}