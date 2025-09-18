package com.example.seguimiento.data

import android.graphics.drawable.Drawable

/**
 * Data class representing app information
 */
data class AppInfo(
    val packageName: String,
    val appName: String,
    val icon: Drawable?,
    val totalUsageTime: Long = 0, // Total usage time in milliseconds
    val lastUsed: String = "", // Last used date
    val usageCount: Int = 0 // Number of times the app was opened
) {
    /**
     * Format total usage time to human readable string
     */
    fun getFormattedTotalUsage(): String {
        val totalSeconds = totalUsageTime / 1000
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60

        return when {
            hours > 0 -> "${hours}h ${minutes}m"
            minutes > 0 -> "${minutes}m"
            else -> "< 1m"
        }
    }
}