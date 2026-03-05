package com.example.janvoice.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.janvoice.R
import com.example.janvoice.databinding.ItemStatusReportBinding
import com.example.janvoice.model.Problem
import java.text.SimpleDateFormat
import java.util.Locale

class StatusReportAdapter(
    private val onItemClick: (Problem) -> Unit,
    private val onTimelineClick: (Problem) -> Unit,
    private val onUpdateClick: (Problem) -> Unit,
    private val onEditClick: (Problem) -> Unit,
    private val onDeleteClick: (Problem) -> Unit,
    private val onStatusChangeClick: (Problem) -> Unit
) : ListAdapter<Problem, StatusReportAdapter.StatusViewHolder>(StatusDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): StatusViewHolder {
        val binding = ItemStatusReportBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return StatusViewHolder(binding)
    }

    override fun onBindViewHolder(holder: StatusViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class StatusViewHolder(private val binding: ItemStatusReportBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(problem: Problem) {
            binding.tvTitle.text = problem.title
            binding.chipStatus.text = "${problem.status} ▼"
            
            val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
            binding.tvDate.text = problem.createdAt?.let { dateFormat.format(it.toDate()) } ?: ""

            // Progress Logic
            val progress = when (problem.status) {
                "Pending" -> 25
                "Under Review" -> 50
                "In Progress" -> 75
                "Resolved", "Solved" -> 100
                "Rejected" -> 100
                else -> 25
            }
            binding.progressIndicator.progress = progress
            
            // Status Color
            val statusColor = when (problem.status) {
                "Pending" -> R.color.status_pending
                "Under Review" -> R.color.status_in_progress
                "In Progress" -> R.color.primary
                "Resolved", "Solved" -> R.color.status_solved
                "Rejected" -> R.color.error
                else -> R.color.status_pending
            }
            binding.chipStatus.setChipBackgroundColorResource(statusColor)

            // Step indicators highlighting
            val context = binding.root.context
            binding.step1.setTextColor(context.getColor(if (progress >= 25) R.color.primary else R.color.text_hint))
            binding.step2.setTextColor(context.getColor(if (progress >= 50) R.color.primary else R.color.text_hint))
            binding.step3.setTextColor(context.getColor(if (progress >= 75) R.color.primary else R.color.text_hint))
            binding.step4.setTextColor(context.getColor(if (progress >= 100) R.color.primary else R.color.text_hint))

            binding.root.setOnClickListener { onItemClick(problem) }
            binding.btnTimeline.setOnClickListener { onTimelineClick(problem) }
            binding.btnComment.setOnClickListener { onUpdateClick(problem) }
            binding.btnEdit.setOnClickListener { onEditClick(problem) }
            binding.btnDelete.setOnClickListener { onDeleteClick(problem) }
            
            binding.chipStatus.setOnClickListener { onStatusChangeClick(problem) }
        }
    }

    class StatusDiffCallback : DiffUtil.ItemCallback<Problem>() {
        override fun areItemsTheSame(oldItem: Problem, newItem: Problem): Boolean = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Problem, newItem: Problem): Boolean = oldItem == newItem
    }
}
