package com.example.janvoice.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.example.janvoice.R
import com.example.janvoice.databinding.ItemCommentBinding
import com.example.janvoice.model.Comment
import java.text.SimpleDateFormat
import java.util.Locale

class CommentAdapter(
    private val currentUserId: String?,
    private val onDeleteClick: (Comment) -> Unit
) : ListAdapter<Comment, CommentAdapter.CommentViewHolder>(CommentDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CommentViewHolder {
        val binding = ItemCommentBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return CommentViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CommentViewHolder, position: Int) {
        holder.bind(getItem(position))
        holder.itemView.startAnimation(AnimationUtils.loadAnimation(holder.itemView.context, R.anim.fade_in))
    }

    inner class CommentViewHolder(private val binding: ItemCommentBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(comment: Comment) {
            binding.tvUserName.text = comment.username
            binding.tvCommentText.text = comment.text
            
            val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
            binding.tvTimestamp.text = comment.timestamp?.toDate()?.let { sdf.format(it) } ?: ""

            Glide.with(binding.ivUserProfile.context)
                .load(comment.userProfileImage)
                .placeholder(R.drawable.ic_profile)
                .error(R.drawable.ic_profile)
                .override(200, 200) // Optimize avatar size
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .into(binding.ivUserProfile)

            if (currentUserId != null && comment.userId == currentUserId) {
                binding.ivDelete.visibility = View.VISIBLE
                binding.ivDelete.setOnClickListener { onDeleteClick(comment) }
            } else {
                binding.ivDelete.visibility = View.GONE
            }
        }
    }

    class CommentDiffCallback : DiffUtil.ItemCallback<Comment>() {
        override fun areItemsTheSame(oldItem: Comment, newItem: Comment): Boolean = oldItem.commentId == newItem.commentId
        override fun areContentsTheSame(oldItem: Comment, newItem: Comment): Boolean = oldItem == newItem
    }
}
