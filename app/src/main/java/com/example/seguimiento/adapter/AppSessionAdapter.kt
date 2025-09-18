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
import com.example.seguimiento.data.AppUsageEvent
import java.text.SimpleDateFormat
import java.util.*

/**
 * RecyclerView adapter for displaying individual app usage sessions
 */
class AppSessionAdapter(
    private val onItemClick: (AppUsageEvent) -> Unit = {}
) : ListAdapter<AppUsageEvent, AppSessionAdapter.SessionViewHolder>(SessionDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SessionViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_app_session, parent, false)
        return SessionViewHolder(view)
    }

    override fun onBindViewHolder(holder: SessionViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class SessionViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val ivAppIcon: ImageView = itemView.findViewById(R.id.ivAppIcon)
        private val tvAppName: TextView = itemView.findViewById(R.id.tvAppName)
        private val tvOpenTime: TextView = itemView.findViewById(R.id.tvOpenTime)
        private val tvCloseTime: TextView = itemView.findViewById(R.id.tvCloseTime)
        private val tvDuration: TextView = itemView.findViewById(R.id.tvDuration)
        private val tvDate: TextView = itemView.findViewById(R.id.tvDate)

        fun bind(session: AppUsageEvent) {
            tvAppName.text = session.appName

            // Format times in 12-hour format
            val timeFormat = SimpleDateFormat("hh:mm a", Locale.getDefault())
            val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

            // Show opening time
            tvOpenTime.text = "Abierta: ${timeFormat.format(session.startTime)}"

            // Show closing time
            if (session.endTime != null) {
                tvCloseTime.text = "Cerrada: ${timeFormat.format(session.endTime)}"
            } else {
                tvCloseTime.text = "Cerrada: Aún abierta"
            }

            // Show duration
            tvDuration.text = "Duración: ${session.getFormattedDuration()}"

            // Show date
            tvDate.text = "Fecha: ${dateFormat.format(session.startTime)}"

            // Try to get app icon from package manager
            try {
                val packageManager = itemView.context.packageManager
                val appIcon = packageManager.getApplicationIcon(session.packageName)
                ivAppIcon.setImageDrawable(appIcon)
            } catch (e: Exception) {
                ivAppIcon.setImageResource(R.mipmap.ic_launcher)
            }

            // Set click listener
            itemView.setOnClickListener {
                onItemClick(session)
            }
        }
    }

    class SessionDiffCallback : DiffUtil.ItemCallback<AppUsageEvent>() {
        override fun areItemsTheSame(oldItem: AppUsageEvent, newItem: AppUsageEvent): Boolean {
            return oldItem.id == newItem.id && oldItem.startTime == newItem.startTime
        }

        override fun areContentsTheSame(oldItem: AppUsageEvent, newItem: AppUsageEvent): Boolean {
            return oldItem == newItem
        }
    }
}