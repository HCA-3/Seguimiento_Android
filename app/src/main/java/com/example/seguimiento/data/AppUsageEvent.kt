package com.example.seguimiento.data

import java.util.Date

/**
 * Data class representing an app usage event
 */
data class AppUsageEvent(
    val id: Long = 0,
    val packageName: String,
    val appName: String,
    val startTime: Date,
    val endTime: Date?,
    val duration: Long = 0, // Duration in milliseconds
    val date: String // Date in format "yyyy-MM-dd"
) {
    /**
     * Calculate duration if endTime is available
     */
    fun calculateDuration(): Long {
        return if (endTime != null) {
            endTime.time - startTime.time
        } else {
            0L
        }
    }

    /**
     * Format duration to human readable string
     */
    fun getFormattedDuration(): String {
        val totalSeconds = duration / 1000
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60

        return when {
            hours > 0 -> "${hours}h ${minutes}m ${seconds}s"
            minutes > 0 -> "${minutes}m ${seconds}s"
            else -> "${seconds}s"
        }
    }
}