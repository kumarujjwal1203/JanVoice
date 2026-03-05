package com.example.janvoice.ui.fragments

import android.os.Bundle
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.PopupMenu
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.janvoice.R
import com.example.janvoice.adapter.StatusReportAdapter
import com.example.janvoice.adapter.TimelineAdapter
import com.example.janvoice.databinding.DialogTimelineBinding
import com.example.janvoice.databinding.FragmentStatusBinding
import com.example.janvoice.model.Problem
import com.example.janvoice.model.StatusUpdate
import com.example.janvoice.repository.FirebaseRepository
import com.example.janvoice.utils.Resource
import com.example.janvoice.viewmodel.ProblemViewModel
import com.example.janvoice.viewmodel.ViewModelFactory
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.tabs.TabLayout

class StatusFragment : Fragment() {

    private var _binding: FragmentStatusBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: ProblemViewModel
    private lateinit var adapter: StatusReportAdapter
    private val repository = FirebaseRepository()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentStatusBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val factory = ViewModelFactory(repository)
        viewModel = ViewModelProvider(this, factory)[ProblemViewModel::class.java]

        setupRecyclerView()
        setupTabs()
        observeViewModel()

        repository.getCurrentUserId()?.let { userId ->
            viewModel.getUserProblems(userId)
        }
    }

    private fun setupRecyclerView() {
        adapter = StatusReportAdapter(
            onItemClick = { problem -> navigateToDetails(problem) },
            onTimelineClick = { problem -> showTimeline(problem) },
            onUpdateClick = { problem -> showUpdateDialog(problem) },
            onEditClick = { problem -> navigateToEdit(problem) },
            onDeleteClick = { problem -> showDeleteConfirmation(problem) },
            onStatusChangeClick = { problem -> showStatusPopupMenu(problem) }
        )
        binding.rvUserProblems.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@StatusFragment.adapter
        }
    }

    private fun showStatusPopupMenu(problem: Problem) {
        val holder = binding.rvUserProblems.findViewHolderForAdapterPosition(adapter.currentList.indexOf(problem))
        val view = holder?.itemView?.findViewById<View>(R.id.chipStatus) ?: return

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

    private fun navigateToDetails(problem: Problem) {
        val bundle = Bundle().apply { putString("problemId", problem.id) }
        findNavController().navigate(R.id.problemDetailsFragment, bundle)
    }

    private fun showUpdateDialog(problem: Problem) {
        val input = EditText(requireContext())
        input.hint = getString(R.string.update_hint)
        input.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.add_update)
            .setView(input)
            .setPositiveButton(R.string.add) { _, _ ->
                val text = input.text.toString().trim()
                if (text.isNotEmpty()) {
                    val update = StatusUpdate(problem.status, text)
                    viewModel.addProblemUpdate(problem.id, update)
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun setupTabs() {
        binding.tabLayout.removeAllTabs()
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText(R.string.tab_all))
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText(R.string.tab_pending))
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText(R.string.tab_in_progress))
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText(R.string.tab_resolved))
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText(R.string.tab_rejected))

        binding.tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                filterList(tab?.position ?: 0)
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })
    }

    private fun filterList(position: Int) {
        val resource = viewModel.userProblems.value
        if (resource is Resource.Success) {
            val fullList = resource.data ?: emptyList()
            val filteredList = when (position) {
                1 -> fullList.filter { it.status == "Pending" }
                2 -> fullList.filter { it.status == "In Progress" }
                3 -> fullList.filter { it.status == "Resolved" || it.status == "Solved" }
                4 -> fullList.filter { it.status == "Rejected" }
                else -> fullList
            }
            adapter.submitList(filteredList)
            updateEmptyState(filteredList.isEmpty())
        }
    }

    private fun showTimeline(problem: Problem) {
        val dialog = BottomSheetDialog(requireContext())
        val dialogBinding = DialogTimelineBinding.inflate(layoutInflater)
        dialog.setContentView(dialogBinding.root)

        val timeline = if (problem.statusHistory.isNullOrEmpty()) {
            listOf(StatusUpdate("Reported", "Your report has been successfully submitted.", problem.createdAt))
        } else {
            problem.statusHistory
        }

        val timelineAdapter = TimelineAdapter()
        dialogBinding.rvTimeline.layoutManager = LinearLayoutManager(requireContext())
        dialogBinding.rvTimeline.adapter = timelineAdapter
        timelineAdapter.submitList(timeline)

        dialogBinding.btnClose.setOnClickListener { dialog.dismiss() }
        dialog.show()
    }

    private fun navigateToEdit(problem: Problem) {
        val bundle = Bundle().apply { 
            putString("problemId", problem.id)
            putBoolean("isEditMode", true)
        }
        findNavController().navigate(R.id.navigation_create, bundle)
    }

    private fun showDeleteConfirmation(problem: Problem) {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.delete)
            .setMessage("Are you sure you want to delete this report? This action cannot be undone.")
            .setPositiveButton(R.string.delete) { _, _ ->
                viewModel.deleteProblem(problem.id)
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun observeViewModel() {
        viewModel.userProblems.observe(viewLifecycleOwner) { resource ->
            when (resource) {
                is Resource.Loading -> {
                    binding.progressBar.visibility = View.VISIBLE
                    binding.tvEmptyState.visibility = View.GONE
                }
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    val list = resource.data ?: emptyList()
                    
                    // Update stats
                    binding.tvTotalCount.text = list.size.toString()
                    binding.tvPendingCount.text = list.count { it.status == "Pending" }.toString()
                    binding.tvResolvedCount.text = list.count { it.status == "Resolved" || it.status == "Solved" }.toString()

                    filterList(binding.tabLayout.selectedTabPosition)
                }
                is Resource.Error -> {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(requireContext(), resource.message, Toast.LENGTH_SHORT).show()
                }
            }
        }

        viewModel.deleteProblemStatus.observe(viewLifecycleOwner) { resource ->
            if (resource is Resource.Success) {
                Toast.makeText(requireContext(), "Report deleted", Toast.LENGTH_SHORT).show()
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

    private fun updateEmptyState(isEmpty: Boolean) {
        binding.tvEmptyState.visibility = if (isEmpty) View.VISIBLE else View.GONE
        if (isEmpty) {
            binding.tvEmptyState.text = getString(R.string.no_reports_found)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
