package com.example.seguimiento.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.seguimiento.R
import com.example.seguimiento.data.AppInfo
import java.text.SimpleDateFormat
import java.util.*

/**
 * RecyclerView adapter for displaying app usage information
 */
class AppUsageAdapter(
    private val onItemClick: (AppInfo) -> Unit = {}
) : ListAdapter<AppInfo, AppUsageAdapter.AppUsageViewHolder>(AppUsageDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AppUsageViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_app_usage, parent, false)
        return AppUsageViewHolder(view)
    }

    override fun onBindViewHolder(holder: AppUsageViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class AppUsageViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val ivAppIcon: ImageView = itemView.findViewById(R.id.ivAppIcon)
        private val tvAppName: TextView = itemView.findViewById(R.id.tvAppName)
        private val tvUsageTime: TextView = itemView.findViewById(R.id.tvUsageTime)
        private val tvLastUsed: TextView = itemView.findViewById(R.id.tvLastUsed)
        private val tvUsageCount: TextView = itemView.findViewById(R.id.tvUsageCount)
        private val usageBar: View = itemView.findViewById(R.id.usageBar)

        fun bind(appInfo: AppInfo) {
            tvAppName.text = appInfo.appName
            tvUsageTime.text = "Duración: ${appInfo.getFormattedTotalUsage()}"

            // Format last used time to show date and time in 12-hour format
            if (appInfo.lastUsed.isNotEmpty()) {
                try {
                    val inputFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                    val outputDateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                    val outputTimeFormat = SimpleDateFormat("hh:mm a", Locale.getDefault())
                    val date = inputFormat.parse(appInfo.lastUsed)
                    val formattedDate = date?.let { outputDateFormat.format(it) } ?: appInfo.lastUsed

                    // For current date, show time; for other dates, show date
                    val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                    if (appInfo.lastUsed == today) {
                        // Show current time for today's usage
                        val currentTime = outputTimeFormat.format(Date())
                        tvLastUsed.text = "Hoy a las $currentTime"
                    } else {
                        tvLastUsed.text = "Fecha: $formattedDate"
                    }
                } catch (e: Exception) {
                    tvLastUsed.text = "Fecha: ${appInfo.lastUsed}"
                }
            } else {
                val currentTime = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
                tvLastUsed.text = "Hoy a las $currentTime"
            }

            // Show number of times opened instead of usage count
            tvUsageCount.text = "${appInfo.usageCount}x"

            // Set app icon
            if (appInfo.icon != null) {
                ivAppIcon.setImageDrawable(appInfo.icon)
            } else {
                ivAppIcon.setImageResource(R.mipmap.ic_launcher)
            }

            // Set usage bar color based on usage time
            val usageBarColor = when {
                appInfo.totalUsageTime > 3600000 -> R.color.usage_bar_high // > 1 hour
                appInfo.totalUsageTime > 1800000 -> R.color.usage_bar_medium // > 30 minutes
                else -> R.color.usage_bar_low
            }
            usageBar.setBackgroundResource(usageBarColor)

            // Set click listener
            itemView.setOnClickListener {
                onItemClick(appInfo)
            }
        }
    }

    class AppUsageDiffCallback : DiffUtil.ItemCallback<AppInfo>() {
        override fun areItemsTheSame(oldItem: AppInfo, newItem: AppInfo): Boolean {
            return oldItem.packageName == newItem.packageName
        }

        override fun areContentsTheSame(oldItem: AppInfo, newItem: AppInfo): Boolean {
            return oldItem == newItem
        }
    }
}