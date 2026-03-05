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
import com.example.janvoice.databinding.ItemProblemBinding
import com.example.janvoice.model.Problem

class ProblemAdapter(
    private var currentUserId: String?,
    private var isAdmin: Boolean = false,
    private val onItemClick: (Problem) -> Unit,
    private val onVoteClick: (String, String) -> Unit,
    private val onCommentClick: (Problem) -> Unit,
    private val onOptionsClick: (View, Problem) -> Unit,
    private val onStatusClick: (View, Problem) -> Unit
) : ListAdapter<Problem, ProblemAdapter.ProblemViewHolder>(ProblemDiffCallback()) {

    fun updateAdminStatus(isAdmin: Boolean) {
        this.isAdmin = isAdmin
        notifyDataSetChanged()
    }

    fun updateCurrentUserId(userId: String?) {
        this.currentUserId = userId
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProblemViewHolder {
        val binding = ItemProblemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ProblemViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ProblemViewHolder, position: Int) {
        val problem = getItem(position)
        holder.bind(problem)
        holder.itemView.startAnimation(AnimationUtils.loadAnimation(holder.itemView.context, R.anim.slide_up))
    }

    inner class ProblemViewHolder(private val binding: ItemProblemBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(problem: Problem) {
            binding.tvTitle.text = problem.title
            binding.tvDescription.text = problem.description
            
            binding.btnSupport.text = "👍 ${problem.supportCount}"
            binding.btnUrgent.text = "🔥 ${problem.urgentCount}"
            binding.btnNotSupport.text = "👎 ${problem.notSupportCount}"
            binding.btnComment.text = "💬 ${problem.commentCount}"
            binding.priorityMeter.progress = problem.priorityScore

            val isOwner = currentUserId != null && problem.userId == currentUserId
            
            if (isOwner || isAdmin) {
                binding.chipStatus.text = "${problem.status} ▼"
                binding.chipStatus.isClickable = true
                binding.chipStatus.setOnClickListener { onStatusClick(it, problem) }
            } else {
                binding.chipStatus.text = problem.status
                binding.chipStatus.isClickable = false
            }

            val statusColor = when (problem.status) {
                "Pending" -> R.color.status_pending
                "In Progress" -> R.color.status_in_progress
                "Solved", "Resolved" -> R.color.status_solved
                "Urgent" -> R.color.status_urgent
                "Rejected" -> R.color.error
                else -> R.color.status_pending
            }
            binding.chipStatus.setChipBackgroundColorResource(statusColor)

            Glide.with(binding.ivProblem.context)
                .load(problem.imageUrl)
                .placeholder(R.drawable.ic_home)
                .error(R.drawable.ic_home)
                .override(800, 600)
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .into(binding.ivProblem)

            // Show options only if current user is the owner or admin
            if (isOwner || isAdmin) {
                binding.btnOptions.visibility = View.VISIBLE
            } else {
                binding.btnOptions.visibility = View.GONE
            }

            binding.root.setOnClickListener { onItemClick(problem) }
            binding.btnSupport.setOnClickListener { onVoteClick(problem.id, "SUPPORT") }
            binding.btnUrgent.setOnClickListener { onVoteClick(problem.id, "URGENT") }
            binding.btnNotSupport.setOnClickListener { onVoteClick(problem.id, "NOT_SUPPORT") }
            binding.btnComment.setOnClickListener { onCommentClick(problem) }
            binding.btnOptions.setOnClickListener { onOptionsClick(it, problem) }
        }
    }

    class ProblemDiffCallback : DiffUtil.ItemCallback<Problem>() {
        override fun areItemsTheSame(oldItem: Problem, newItem: Problem): Boolean = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Problem, newItem: Problem): Boolean = oldItem == newItem
    }
}
