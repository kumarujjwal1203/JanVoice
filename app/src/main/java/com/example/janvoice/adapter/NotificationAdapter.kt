package com.example.janvoice.adapter

import android.graphics.Typeface
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.janvoice.R
import com.example.janvoice.databinding.ItemNotificationBinding
import com.example.janvoice.model.Notification
import java.text.SimpleDateFormat
import java.util.Locale

class NotificationAdapter(private val onNotificationClick: (Notification) -> Unit) :
    ListAdapter<Notification, NotificationAdapter.NotificationViewHolder>(NotificationDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NotificationViewHolder {
        val binding = ItemNotificationBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return NotificationViewHolder(binding)
    }

    override fun onBindViewHolder(holder: NotificationViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class NotificationViewHolder(private val binding: ItemNotificationBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(notification: Notification) {
            binding.tvTitle.text = notification.title
            binding.tvMessage.text = notification.message
            
            val sdf = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
            binding.tvTime.text = sdf.format(notification.timestamp.toDate())

            // Handling Read/Unread status visually
            if (notification.isRead) {
                binding.unreadDot.visibility = View.GONE
                binding.tvTitle.setTypeface(null, Typeface.NORMAL)
                binding.notificationCard.setCardBackgroundColor(ContextCompat.getColor(binding.root.context, R.color.surface))
                binding.notificationCard.strokeWidth = 0
            } else {
                binding.unreadDot.visibility = View.VISIBLE
                binding.tvTitle.setTypeface(null, Typeface.BOLD)
                // Slight highlight for unread
                binding.notificationCard.setCardBackgroundColor(ContextCompat.getColor(binding.root.context, R.color.unread_notification_bg))
                binding.notificationCard.strokeWidth = 2
                binding.notificationCard.strokeColor = ContextCompat.getColor(binding.root.context, R.color.primary_light)
            }

            // Icon logic based on type
            val iconRes = when (notification.type) {
                "STATUS_UPDATE" -> R.drawable.ic_status
                "VOTE" -> R.drawable.ic_support
                "COMMENT" -> R.drawable.ic_comment
                "ADMIN_RESPONSE" -> R.drawable.ic_admin
                "NEARBY_PROBLEM" -> R.drawable.ic_location
                "COMMUNITY_ALERT" -> R.drawable.ic_alert
                else -> R.drawable.ic_notifications
            }
            binding.ivIcon.setImageResource(iconRes)

            binding.root.setOnClickListener { onNotificationClick(notification) }
        }
    }

    class NotificationDiffCallback : DiffUtil.ItemCallback<Notification>() {
        override fun areItemsTheSame(oldItem: Notification, newItem: Notification): Boolean =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: Notification, newItem: Notification): Boolean =
            oldItem == newItem
    }
}
