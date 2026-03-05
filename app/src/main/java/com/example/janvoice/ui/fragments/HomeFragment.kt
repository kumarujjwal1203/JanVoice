package com.example.janvoice.ui.fragments

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.PopupMenu
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.janvoice.R
import com.example.janvoice.adapter.ProblemAdapter
import com.example.janvoice.databinding.FragmentHomeBinding
import com.example.janvoice.model.Problem
import com.example.janvoice.model.User
import com.example.janvoice.repository.FirebaseRepository
import com.example.janvoice.utils.Resource
import com.example.janvoice.viewmodel.AuthViewModel
import com.example.janvoice.viewmodel.ProblemViewModel
import com.example.janvoice.viewmodel.ViewModelFactory

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: ProblemViewModel
    private lateinit var authViewModel: AuthViewModel
    private lateinit var adapter: ProblemAdapter
    private val repository = FirebaseRepository()
    private var currentUser: User? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        val factory = ViewModelFactory(repository)
        viewModel = ViewModelProvider(this, factory)[ProblemViewModel::class.java]
        authViewModel = ViewModelProvider(this, factory)[AuthViewModel::class.java]

        setupRecyclerView()
//
//        binding.fabMap.setOnClickListener {
//            Toast.makeText(requireContext(), "Opening Maps View...", Toast.LENGTH_SHORT).show()
//        }

        // Fetch data whenever view is created (handles returning from backstack)
        viewModel.getProblems()
        
        val userId = repository.getCurrentUserId()
        if (userId != null) {
            authViewModel.getUserData(userId)
        }
        
        observeViewModel()
    }

    private fun setupRecyclerView() {
        if (!::adapter.isInitialized) {
            adapter = ProblemAdapter(
                currentUserId = repository.getCurrentUserId(),
                isAdmin = currentUser?.role == "ADMIN",
                onItemClick = { problem -> navigateToDetails(problem) },
                onVoteClick = { problemId, voteType -> 
                    viewModel.castVote(problemId, voteType)
                    // After voting, refresh user data to update vote counts in profile
                    refreshUserData()
                },
                onCommentClick = { problem -> navigateToDetails(problem) },
                onOptionsClick = { view, problem -> showPopupMenu(view, problem) },
                onStatusClick = { view, problem -> showStatusPopupMenu(view, problem) }
            )
        } else {
            adapter.updateCurrentUserId(repository.getCurrentUserId())
        }

        binding.rvProblems.apply {
            layoutManager = LinearLayoutManager(requireContext())
            this.adapter = this@HomeFragment.adapter
            setHasFixedSize(true)
        }
    }

    private fun refreshUserData() {
        repository.getCurrentUserId()?.let { userId ->
            authViewModel.getUserData(userId)
        }
    }

    private fun showStatusPopupMenu(view: View, problem: Problem) {
        val popup = PopupMenu(requireContext(), view)
        popup.menu.add("Pending")
        popup.menu.add("In Progress")
        popup.menu.add("Resolved")
        popup.menu.add("Rejected")
        
        popup.setOnMenuItemClickListener { item ->
            viewModel.updateProblemStatus(problem.id, item.title.toString())
            true
        }
        popup.show()
    }

    private fun showPopupMenu(view: View, problem: Problem) {
        val popup = PopupMenu(requireContext(), view)
        popup.menu.add("Delete Post")
        popup.setOnMenuItemClickListener { item ->
            if (item.title == "Delete Post") {
                showDeleteConfirmation(problem)
            }
            true
        }
        popup.show()
    }

    private fun showDeleteConfirmation(problem: Problem) {
        AlertDialog.Builder(requireContext())
            .setTitle("Delete Post")
            .setMessage("Are you sure you want to delete this post?")
            .setPositiveButton("Delete") { _, _ ->
                viewModel.deleteProblem(problem.id)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun navigateToDetails(problem: Problem) {
        val bundle = Bundle().apply { putString("problemId", problem.id) }
        findNavController().navigate(R.id.action_home_to_details, bundle)
    }

    private fun observeViewModel() {
        authViewModel.userData.observe(viewLifecycleOwner) { resource ->
            if (resource is Resource.Success) {
                currentUser = resource.data
                if (::adapter.isInitialized) {
                    adapter.updateAdminStatus(currentUser?.role == "ADMIN")
                }
            }
        }

        viewModel.problems.observe(viewLifecycleOwner) { resource ->
            when (resource) {
                is Resource.Loading -> {
                    if (adapter.itemCount == 0) {
                        binding.progressBar.visibility = View.VISIBLE
                    }
                    binding.tvEmptyState.visibility = View.GONE
                }
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    val problems = resource.data ?: emptyList()
                    Log.d("HomeFragment", "Fetched ${problems.size} problems")
                    
                    adapter.submitList(problems) {
                        binding.tvEmptyState.visibility = if (problems.isEmpty()) View.VISIBLE else View.GONE
                    }
                }
                is Resource.Error -> {
                    binding.progressBar.visibility = View.GONE
                    if (adapter.itemCount == 0) {
                        binding.tvEmptyState.visibility = View.VISIBLE
                        binding.tvEmptyState.text = "Error loading reports: ${resource.message}"
                    }
                    Log.e("HomeFragment", "Error: ${resource.message}")
                    Toast.makeText(requireContext(), resource.message, Toast.LENGTH_SHORT).show()
                }
            }
        }

        viewModel.deleteProblemStatus.observe(viewLifecycleOwner) { resource ->
            if (resource is Resource.Success) {
                Toast.makeText(requireContext(), "Post deleted successfully", Toast.LENGTH_SHORT).show()
            } else if (resource is Resource.Error) {
                Toast.makeText(requireContext(), resource.message, Toast.LENGTH_SHORT).show()
            }
        }

        viewModel.updateStatusResult.observe(viewLifecycleOwner) { resource ->
            if (resource is Resource.Success) {
                Toast.makeText(requireContext(), "Status updated", Toast.LENGTH_SHORT).show()
            } else if (resource is Resource.Error) {
                Toast.makeText(requireContext(), resource.message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroyView() {
        binding.rvProblems.adapter = null
        super.onDestroyView()
        _binding = null
    }
}
