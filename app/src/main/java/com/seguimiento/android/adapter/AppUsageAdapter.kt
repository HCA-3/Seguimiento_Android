package com.seguimiento.android.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.seguimiento.android.data.AppUsageEntity
import com.seguimiento.android.databinding.ItemAppUsageBinding
import java.text.SimpleDateFormat
import java.util.Locale

class AppUsageAdapter : ListAdapter<AppUsageEntity, AppUsageAdapter.ViewHolder>(DiffCallback()) {

    private val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemAppUsageBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(private val binding: ItemAppUsageBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(appUsage: AppUsageEntity) {
            binding.apply {
                tvAppName.text = appUsage.appName
                tvPackageName.text = appUsage.packageName
                tvDate.text = dateFormat.format(appUsage.timestamp)
                tvTime.text = timeFormat.format(appUsage.timestamp)


                // Traducir y colorear el tipo de evento
                val (eventText, eventColor) = when (appUsage.eventType) {
                    "OPENED" -> Pair(
                        binding.root.context.getString(R.string.event_opened),
                        android.graphics.Color.parseColor("#4CAF50") // Verde
                    )
                    "CLOSED" -> Pair(
                        binding.root.context.getString(R.string.event_closed),
                        android.graphics.Color.parseColor("#F44336") // Rojo
                    )
                    else -> Pair(
                        binding.root.context.getString(R.string.event_unknown),
                        android.graphics.Color.parseColor("#FF9800") // Naranja
                    )
                }
                tvEventType.text = eventText
                tvEventType.setTextColor(eventColor)
            }
        }
    }

    class DiffCallback : DiffUtil.ItemCallback<AppUsageEntity>() {
        override fun areItemsTheSame(oldItem: AppUsageEntity, newItem: AppUsageEntity): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: AppUsageEntity, newItem: AppUsageEntity): Boolean {
            return oldItem == newItem
        }
    }
}