package com.example.janvoice.ui.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.janvoice.R
import com.example.janvoice.adapter.NotificationAdapter
import com.example.janvoice.databinding.FragmentNotificationsBinding
import com.example.janvoice.repository.FirebaseRepository
import com.example.janvoice.utils.Resource
import com.example.janvoice.viewmodel.ProblemViewModel
import com.example.janvoice.viewmodel.ViewModelFactory

class NotificationsFragment : Fragment() {

    private var _binding: FragmentNotificationsBinding? = null
    private val binding get() = _binding!!
    private lateinit var notificationAdapter: NotificationAdapter
    private lateinit var problemViewModel: ProblemViewModel
    private val repository = FirebaseRepository()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentNotificationsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        val factory = ViewModelFactory(repository)
        problemViewModel = ViewModelProvider(this, factory)[ProblemViewModel::class.java]

        setupRecyclerView()
        observeViewModel()

        binding.btnMarkAllRead.setOnClickListener {
            problemViewModel.clearAllNotifications()
        }

        val userId = repository.getCurrentUserId()
        if (userId != null) {
            problemViewModel.getNotifications(userId)
        }
    }

    private fun setupRecyclerView() {
        notificationAdapter = NotificationAdapter { notification ->
            if (!notification.isRead) {
                problemViewModel.markNotificationAsRead(notification.id)
            }
            
            if (notification.problemId.isNotEmpty()) {
                val bundle = Bundle().apply {
                    putString("problemId", notification.problemId)
                }
                findNavController().navigate(R.id.problemDetailsFragment, bundle)
            }
        }
        
        binding.rvNotifications.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = notificationAdapter
        }
    }

    private fun observeViewModel() {
        problemViewModel.notifications.observe(viewLifecycleOwner) { resource ->
            when (resource) {
                is Resource.Loading -> {
                    binding.progressBar.visibility = View.VISIBLE
                }
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    val notifications = resource.data ?: emptyList()
                    notificationAdapter.submitList(notifications)
                    
                    if (notifications.isEmpty()) {
                        binding.tvEmpty.visibility = View.VISIBLE
                        binding.btnMarkAllRead.visibility = View.GONE
                    } else {
                        binding.tvEmpty.visibility = View.GONE
                        binding.btnMarkAllRead.visibility = View.VISIBLE
                    }
                }
                is Resource.Error -> {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(requireContext(), resource.message, Toast.LENGTH_SHORT).show()
                }
            }
        }

        problemViewModel.clearNotificationsStatus.observe(viewLifecycleOwner) { resource ->
            when (resource) {
                is Resource.Loading -> binding.progressBar.visibility = View.VISIBLE
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(requireContext(), "All notifications cleared", Toast.LENGTH_SHORT).show()
                }
                is Resource.Error -> {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(requireContext(), resource.message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
