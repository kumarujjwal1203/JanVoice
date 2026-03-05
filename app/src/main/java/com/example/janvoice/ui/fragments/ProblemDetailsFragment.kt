package com.example.janvoice.ui.fragments

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.widget.PopupMenu
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.example.janvoice.R
import com.example.janvoice.adapter.CommentAdapter
import com.example.janvoice.databinding.FragmentProblemDetailsBinding
import com.example.janvoice.model.Comment
import com.example.janvoice.model.Problem
import com.example.janvoice.model.User
import com.example.janvoice.repository.FirebaseRepository
import com.example.janvoice.utils.Resource
import com.example.janvoice.viewmodel.AuthViewModel
import com.example.janvoice.viewmodel.ProblemViewModel
import com.example.janvoice.viewmodel.ViewModelFactory
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class ProblemDetailsFragment : Fragment() {

    private var _binding: FragmentProblemDetailsBinding? = null
    private val binding get() = _binding!!
    private lateinit var problemViewModel: ProblemViewModel
    private lateinit var authViewModel: AuthViewModel
    private lateinit var commentAdapter: CommentAdapter
    private var problemId: String? = null
    private var currentUser: User? = null
    private val repository = FirebaseRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        problemId = arguments?.getString("problemId")
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentProblemDetailsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val factory = ViewModelFactory(repository)
        problemViewModel = ViewModelProvider(this, factory)[ProblemViewModel::class.java]
        authViewModel = ViewModelProvider(this, factory)[AuthViewModel::class.java]

        setupRecyclerView()

        val userId = repository.getCurrentUserId()
        if (userId != null) {
            authViewModel.getUserData(userId)
        }

        problemId?.let { id ->
            // Fetch specific problem details and comments
            problemViewModel.getProblemById(id)
            problemViewModel.getComments(id)
        }

        binding.btnSendComment.setOnClickListener { addComment() }
        
        binding.btnUpvote.setOnClickListener { castVote("SUPPORT") }
        binding.btnDownvote.setOnClickListener { castVote("NOT_SUPPORT") }
        binding.btnUrgent.setOnClickListener { castVote("URGENT") }

        binding.toolbar.setNavigationOnClickListener {
            requireActivity().onBackPressedDispatcher.onBackPressed()
        }

        observeViewModel()
    }

    private fun castVote(type: String) {
        problemId?.let { id ->
            problemViewModel.castVote(id, type)
        }
    }

    private fun setupRecyclerView() {
        commentAdapter = CommentAdapter(repository.getCurrentUserId()) { comment ->
            showDeleteConfirmation(comment)
        }
        binding.rvComments.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = commentAdapter
        }
    }

    private fun showDeleteConfirmation(comment: Comment) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Delete Comment")
            .setMessage("Are you sure you want to delete this comment?")
            .setPositiveButton("Delete") { _, _ ->
                problemViewModel.deleteComment(comment.commentId, comment.problemId)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun addComment() {
        val text = binding.etComment.text.toString().trim()
        if (text.isEmpty()) {
            Toast.makeText(requireContext(), "Comment cannot be empty", Toast.LENGTH_SHORT).show()
            return
        }

        val comment = Comment(
            problemId = problemId ?: "",
            userId = currentUser?.userId ?: "",
            username = currentUser?.name ?: "Anonymous",
            userProfileImage = currentUser?.profileImage ?: "",
            text = text
        )

        problemViewModel.addComment(comment)
        binding.etComment.setText("")
        binding.etComment.clearFocus()
    }

    private fun observeViewModel() {
        authViewModel.userData.observe(viewLifecycleOwner) { resource ->
            if (resource is Resource.Success) {
                currentUser = resource.data
                // Re-update UI when user data is available
                problemViewModel.singleProblem.value?.let { problemResource ->
                    if (problemResource is Resource.Success) {
                        problemResource.data?.let { updateUI(it) }
                    }
                }
            }
        }

        problemViewModel.singleProblem.observe(viewLifecycleOwner) { resource ->
            when (resource) {
                is Resource.Loading -> {
                    // Could show a progress bar for detail loading
                }
                is Resource.Success -> {
                    resource.data?.let { updateUI(it) }
                }
                is Resource.Error -> {
                    Toast.makeText(requireContext(), resource.message, Toast.LENGTH_SHORT).show()
                }
            }
        }

        problemViewModel.comments.observe(viewLifecycleOwner) { resource ->
            if (resource is Resource.Success) {
                val comments = resource.data ?: emptyList()
                commentAdapter.submitList(comments)
                binding.tvCommentCount.text = "${comments.size} Comments"
                
                if (comments.isNotEmpty()) {
                    binding.nestedScrollView.post {
                        binding.nestedScrollView.smoothScrollTo(0, binding.rvComments.bottom)
                    }
                }
            }
        }

        problemViewModel.updateStatusResult.observe(viewLifecycleOwner) { resource ->
            if (resource is Resource.Success) {
                Toast.makeText(requireContext(), "Status updated successfully", Toast.LENGTH_SHORT).show()
            } else if (resource is Resource.Error) {
                Toast.makeText(requireContext(), resource.message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun updateUI(problem: Problem) {
        binding.tvTitle.text = problem.title
        binding.tvDescription.text = problem.description
        
        binding.btnUpvote.text = "👍 ${problem.supportCount}"
        binding.btnUrgent.text = "🔥 ${problem.urgentCount}"
        binding.btnDownvote.text = "👎 ${problem.notSupportCount}"
        binding.priorityMeter.progress = problem.priorityScore

        val statusColor = when (problem.status) {
            "Pending" -> R.color.status_pending
            "In Progress" -> R.color.status_in_progress
            "Resolved", "Solved" -> R.color.status_solved
            "Urgent" -> R.color.status_urgent
            "Rejected" -> R.color.error
            else -> R.color.status_pending
        }
        binding.chipStatus.setChipBackgroundColorResource(statusColor)

        val isOwner = currentUser?.userId == problem.userId
        val isAdmin = currentUser?.role == "ADMIN"
        
        if (isOwner || isAdmin) {
            binding.chipStatus.text = "${problem.status} ▼"
            binding.chipStatus.isClickable = true
            binding.chipStatus.setOnClickListener { showStatusPopupMenu(it, problem.id) }
        } else {
            binding.chipStatus.text = problem.status
            binding.chipStatus.isClickable = false
        }

        updateStatusTracker(problem.status)

        Glide.with(this)
            .load(problem.imageUrl)
            .placeholder(R.drawable.ic_home)
            .into(binding.ivProblem)
            
        val userId = currentUser?.userId
        if (userId != null) {
            val primaryColor = ContextCompat.getColor(requireContext(), R.color.primary)
            val secondaryColor = ContextCompat.getColor(requireContext(), R.color.text_secondary)
            val errorColor = ContextCompat.getColor(requireContext(), R.color.error)
            val urgentColor = ContextCompat.getColor(requireContext(), R.color.status_urgent)

            binding.btnUpvote.iconTint = ColorStateList.valueOf(
                if (problem.supportedBy?.contains(userId) == true) primaryColor else secondaryColor
            )
            binding.btnUrgent.iconTint = ColorStateList.valueOf(
                if (problem.markedUrgentBy?.contains(userId) == true) urgentColor else secondaryColor
            )
            binding.btnDownvote.iconTint = ColorStateList.valueOf(
                if (problem.notSupportedBy?.contains(userId) == true) errorColor else secondaryColor
            )
        }
    }

    private fun updateStatusTracker(status: String) {
        val inactiveColor = ContextCompat.getColor(requireContext(), R.color.text_secondary)
        val pendingColor = ContextCompat.getColor(requireContext(), R.color.status_pending)
        val inProgressColor = ContextCompat.getColor(requireContext(), R.color.status_in_progress)
        val solvedColor = ContextCompat.getColor(requireContext(), R.color.status_solved)
        val errorColor = ContextCompat.getColor(requireContext(), R.color.error)

        binding.tvStepPending.setTextColor(inactiveColor)
        binding.tvStepInProgress.setTextColor(inactiveColor)
        binding.tvStepResolved.setTextColor(inactiveColor)
        binding.tvStepPending.text = "○ Pending"
        binding.tvStepInProgress.text = "○ In Progress"
        binding.tvStepResolved.text = "○ Resolved"
        
        // Reset lines
        binding.line1.setBackgroundColor(inactiveColor)
        binding.line2.setBackgroundColor(inactiveColor)

        when (status) {
            "Pending" -> {
                binding.tvStepPending.setTextColor(pendingColor)
                binding.tvStepPending.text = "● Pending"
            }
            "In Progress" -> {
                binding.tvStepPending.setTextColor(pendingColor)
                binding.tvStepInProgress.setTextColor(inProgressColor)
                binding.tvStepInProgress.text = "● In Progress"
                binding.line1.setBackgroundColor(inProgressColor)
            }
            "Resolved", "Solved" -> {
                binding.tvStepPending.setTextColor(pendingColor)
                binding.tvStepInProgress.setTextColor(inProgressColor)
                binding.tvStepResolved.setTextColor(solvedColor)
                binding.tvStepResolved.text = "● Resolved"
                binding.line1.setBackgroundColor(solvedColor)
                binding.line2.setBackgroundColor(solvedColor)
            }
            "Rejected" -> {
                binding.tvStepPending.setTextColor(pendingColor)
                binding.tvStepResolved.setTextColor(errorColor)
                binding.tvStepResolved.text = "● Rejected"
            }
        }
    }

    private fun showStatusPopupMenu(view: View, problemId: String) {
        val popup = PopupMenu(requireContext(), view)
        popup.menu.add("Pending")
        popup.menu.add("In Progress")
        popup.menu.add("Resolved")
        popup.menu.add("Rejected")
        
        popup.setOnMenuItemClickListener { item ->
            problemViewModel.updateProblemStatus(problemId, item.title.toString())
            true
        }
        popup.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
