package com.seguimiento.android.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.switchMap
import androidx.lifecycle.viewModelScope
import com.seguimiento.android.data.AppUsageDatabase
import com.seguimiento.android.data.AppUsageEntity
import kotlinx.coroutines.launch

class AppUsageViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppUsageDatabase.getDatabase(application)
    private val appUsageDao = database.appUsageDao()

    private val _showTodayOnly = MutableLiveData(false)

    val allUsageLogs: LiveData<List<AppUsageEntity>> = _showTodayOnly.switchMap { showTodayOnly ->
        if (showTodayOnly) {
            appUsageDao.getTodayUsageLogs()
        } else {
            appUsageDao.getAllUsageLogs()
        }
    }

    fun showTodayLogs() {
        _showTodayOnly.value = true
    }

    fun showAllLogs() {
        _showTodayOnly.value = false
    }

    fun clearAllLogs() {
        viewModelScope.launch {
            appUsageDao.deleteAllLogs()
        }
    }
}