package com.example.janvoice.ui.fragments

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.PopupMenu
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.example.janvoice.R
import com.example.janvoice.adapter.ProblemAdapter
import com.example.janvoice.databinding.FragmentProfileBinding
import com.example.janvoice.model.Problem
import com.example.janvoice.model.User
import com.example.janvoice.repository.FirebaseRepository
import com.example.janvoice.utils.Resource
import com.example.janvoice.viewmodel.AuthViewModel
import com.example.janvoice.viewmodel.ProblemViewModel
import com.example.janvoice.viewmodel.ViewModelFactory
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!
    private lateinit var authViewModel: AuthViewModel
    private lateinit var problemViewModel: ProblemViewModel
    private lateinit var adapter: ProblemAdapter
    private var currentUser: User? = null
    private val repository = FirebaseRepository()

    private val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { uploadProfileImage(it) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val factory = ViewModelFactory(repository)
        authViewModel = ViewModelProvider(this, factory)[AuthViewModel::class.java]
        problemViewModel = ViewModelProvider(this, factory)[ProblemViewModel::class.java]

        setupRecyclerView()

        val userId = repository.getCurrentUserId()
        if (userId != null) {
            authViewModel.getUserData(userId)
            problemViewModel.getUserProblems(userId)
        }

        binding.btnLogout.setOnClickListener {
            showLogoutConfirmation()
        }

        binding.fabEditProfile.setOnClickListener {
            pickImage.launch("image/*")
        }

        observeViewModel()
    }

    private fun showLogoutConfirmation() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Logout")
            .setMessage("Are you sure you want to logout from JanVoice?")
            .setPositiveButton("Logout") { _, _ ->
                repository.logout()
                val intent = Intent(requireContext(), com.example.janvoice.ui.activities.AuthActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun uploadProfileImage(uri: Uri) {
        currentUser?.let { user ->
            authViewModel.updateProfile(requireContext(), user, uri)
        }
    }

    private fun setupRecyclerView() {
        if (!::adapter.isInitialized) {
            adapter = ProblemAdapter(
                currentUserId = repository.getCurrentUserId(),
                isAdmin = currentUser?.role == "ADMIN",
                onItemClick = { problem -> navigateToDetails(problem) },
                onVoteClick = { problemId, voteType -> problemViewModel.castVote(problemId, voteType) },
                onCommentClick = { problem -> navigateToDetails(problem) },
                onOptionsClick = { view, problem -> showPopupMenu(view, problem) },
                onStatusClick = { view, problem -> showStatusPopupMenu(view, problem) }
            )
        }

        binding.rvUserProblems.apply {
            layoutManager = LinearLayoutManager(requireContext())
            this.adapter = this@ProfileFragment.adapter
            setHasFixedSize(true)
        }
    }

    private fun showStatusPopupMenu(view: View, problem: Problem) {
        val popup = PopupMenu(requireContext(), view)
        popup.menu.add("Pending")
        popup.menu.add("In Progress")
        popup.menu.add("Resolved")
        popup.menu.add("Rejected")

        popup.setOnMenuItemClickListener { item ->
            problemViewModel.updateProblemStatus(problem.id, item.title.toString())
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
                problemViewModel.deleteProblem(problem.id)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun navigateToDetails(problem: Problem) {
        val bundle = Bundle().apply { putString("problemId", problem.id) }
        findNavController().navigate(R.id.problemDetailsFragment, bundle)
    }

    private fun observeViewModel() {
        authViewModel.userData.observe(viewLifecycleOwner) { resource ->
            if (resource is Resource.Success) {
                currentUser = resource.data
                val user = resource.data
                binding.tvName.text = user?.name ?: "User Name"
                binding.tvEmail.text = user?.email ?: "user@example.com"
                binding.tvBio.text = user?.bio ?: "No bio provided"
                binding.tvCity.text = user?.city ?: "No location set"
                
                Glide.with(this)
                    .load(user?.profileImage)
                    .placeholder(R.drawable.ic_profile)
                    .error(R.drawable.ic_profile)
                    .override(300, 300)
                    .diskCacheStrategy(DiskCacheStrategy.ALL)
                    .into(binding.ivProfile)

                if (::adapter.isInitialized) {
                    adapter.updateAdminStatus(currentUser?.role == "ADMIN")
                }
            }
        }

        authViewModel.updateProfileResult.observe(viewLifecycleOwner) { resource ->
            when (resource) {
                is Resource.Loading -> Toast.makeText(requireContext(), "Updating profile...", Toast.LENGTH_SHORT).show()
                is Resource.Success -> {
                    Toast.makeText(requireContext(), "Profile updated successfully", Toast.LENGTH_SHORT).show()
                    currentUser?.userId?.let { authViewModel.getUserData(it) }
                }
                is Resource.Error -> Toast.makeText(requireContext(), resource.message, Toast.LENGTH_SHORT).show()
            }
        }

        problemViewModel.userProblems.observe(viewLifecycleOwner) { resource ->
            when (resource) {
                is Resource.Loading -> { }
                is Resource.Success -> {
                    val problems = resource.data ?: emptyList()
                    Log.d("ProfileFragment", "User problems: ${problems.size}")
                    adapter.submitList(problems)
                    binding.tvPostCount.text = problems.size.toString()
                }
                is Resource.Error -> {
                    Log.e("ProfileFragment", "Error: ${resource.message}")
                    Toast.makeText(requireContext(), resource.message, Toast.LENGTH_SHORT).show()
                }
            }
        }

        problemViewModel.deleteProblemStatus.observe(viewLifecycleOwner) { resource ->
            if (resource is Resource.Success) {
                Toast.makeText(requireContext(), "Post deleted", Toast.LENGTH_SHORT).show()
            } else if (resource is Resource.Error) {
                Toast.makeText(requireContext(), resource.message, Toast.LENGTH_SHORT).show()
            }
        }

        problemViewModel.updateStatusResult.observe(viewLifecycleOwner) { resource ->
            if (resource is Resource.Success) {
                Toast.makeText(requireContext(), "Status updated", Toast.LENGTH_SHORT).show()
            } else if (resource is Resource.Error) {
                Toast.makeText(requireContext(), resource.message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroyView() {
        binding.rvUserProblems.adapter = null
        super.onDestroyView()
        _binding = null
    }
}
