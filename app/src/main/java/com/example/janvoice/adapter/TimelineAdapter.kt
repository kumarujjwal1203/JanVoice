package com.example.janvoice.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.janvoice.databinding.ItemTimelineBinding
import com.example.janvoice.model.StatusUpdate
import java.text.SimpleDateFormat
import java.util.Locale

class TimelineAdapter : ListAdapter<StatusUpdate, TimelineAdapter.TimelineViewHolder>(TimelineDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TimelineViewHolder {
        val binding = ItemTimelineBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return TimelineViewHolder(binding)
    }

    override fun onBindViewHolder(holder: TimelineViewHolder, position: Int) {
        holder.bind(getItem(position), position == itemCount - 1)
    }

    inner class TimelineViewHolder(private val binding: ItemTimelineBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(update: StatusUpdate, isLast: Boolean) {
            binding.tvStatus.text = update.status
            binding.tvMessage.text = update.message
            
            val dateFormat = SimpleDateFormat("MMM dd, yyyy hh:mm a", Locale.getDefault())
            binding.tvTime.text = update.timestamp?.let { dateFormat.format(it.toDate()) } ?: ""

            binding.line.visibility = if (isLast) View.GONE else View.VISIBLE
        }
    }

    class TimelineDiffCallback : DiffUtil.ItemCallback<StatusUpdate>() {
        override fun areItemsTheSame(oldItem: StatusUpdate, newItem: StatusUpdate): Boolean = 
            oldItem.timestamp == newItem.timestamp
        override fun areContentsTheSame(oldItem: StatusUpdate, newItem: StatusUpdate): Boolean = 
            oldItem == newItem
    }
}
