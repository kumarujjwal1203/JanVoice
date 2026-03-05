package com.example.janvoice.ui.fragments

import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import com.bumptech.glide.Glide
import com.example.janvoice.databinding.FragmentCreateProblemBinding
import com.example.janvoice.model.Problem
import com.example.janvoice.model.User
import com.example.janvoice.repository.FirebaseRepository
import com.example.janvoice.utils.Resource
import com.example.janvoice.viewmodel.AuthViewModel
import com.example.janvoice.viewmodel.ProblemViewModel
import com.example.janvoice.viewmodel.ViewModelFactory

class CreateProblemFragment : Fragment() {

    private var _binding: FragmentCreateProblemBinding? = null
    private val binding get() = _binding!!
    private lateinit var problemViewModel: ProblemViewModel
    private lateinit var authViewModel: AuthViewModel
    private var selectedImageUri: Uri? = null
    private var currentUser: User? = null
    private var isEditMode = false
    private var problemId: String? = null
    private var existingProblem: Problem? = null

    private val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            selectedImageUri = it
            binding.ivProblem.setImageURI(it)
            binding.ivProblem.setPadding(0, 0, 0, 0)
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentCreateProblemBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val repository = FirebaseRepository()
        val factory = ViewModelFactory(repository)
        problemViewModel = ViewModelProvider(this, factory)[ProblemViewModel::class.java]
        authViewModel = ViewModelProvider(this, factory)[AuthViewModel::class.java]

        isEditMode = arguments?.getBoolean("isEditMode", false) ?: false
        problemId = arguments?.getString("problemId")

        setupCategoryDropdown()

        binding.toolbar.setNavigationOnClickListener {
            findNavController().navigateUp()
        }

        if (isEditMode) {
            binding.toolbar.title = "Edit Report"
            binding.btnSubmit.text = "Update Report"
            loadProblemData()
        }

        binding.ivProblem.setOnClickListener { pickImage.launch("image/*") }
        binding.btnSubmit.setOnClickListener { submitProblem() }

        repository.getCurrentUserId()?.let { authViewModel.getUserData(it) }

        observeViewModel()
    }

    private fun loadProblemData() {
        problemId?.let { id ->
            problemViewModel.getProblemById(id)
        }
    }

    private fun setupCategoryDropdown() {
        val categories = arrayOf("Roads", "Water", "Electricity", "Waste", "Safety", "Other")
        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, categories)
        binding.actvCategory.setAdapter(adapter)
    }

    private fun submitProblem() {
        val title = binding.etProblemTitle.text.toString().trim()
        val description = binding.etDescription.text.toString().trim()
        val category = binding.actvCategory.text.toString()
        val location = binding.etLocation.text.toString().trim()

        if (title.isEmpty() || description.isEmpty() || category.isEmpty() || location.isEmpty()) {
            Toast.makeText(requireContext(), "Please fill all fields", Toast.LENGTH_SHORT).show()
            return
        }

        if (!isEditMode && selectedImageUri == null) {
            Toast.makeText(requireContext(), "Please upload an image", Toast.LENGTH_SHORT).show()
            return
        }

        val problem = if (isEditMode && existingProblem != null) {
            existingProblem!!.copy(
                title = title,
                description = description,
                category = category,
                location = location
            )
        } else {
            Problem(
                userId = currentUser?.userId ?: "",
                userName = currentUser?.name ?: "Anonymous",
                title = title,
                description = description,
                category = category,
                location = location
            )
        }

        problemViewModel.createProblem(requireContext(), problem, selectedImageUri)
    }

    private fun observeViewModel() {
        authViewModel.userData.observe(viewLifecycleOwner) { resource ->
            if (resource is Resource.Success) {
                currentUser = resource.data
            }
        }

        problemViewModel.singleProblem.observe(viewLifecycleOwner) { resource ->
            if (isEditMode && resource is Resource.Success) {
                existingProblem = resource.data
                existingProblem?.let { 
                    binding.etProblemTitle.setText(it.title)
                    binding.etDescription.setText(it.description)
                    binding.actvCategory.setText(it.category, false)
                    binding.etLocation.setText(it.location)
                    Glide.with(this).load(it.imageUrl).into(binding.ivProblem)
                    binding.ivProblem.setPadding(0, 0, 0, 0)
                }
            }
        }

        problemViewModel.createProblemStatus.observe(viewLifecycleOwner) { resource ->
            when (resource) {
                is Resource.Loading -> {
                    binding.progressBar.visibility = View.VISIBLE
                    binding.btnSubmit.isEnabled = false
                }
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    val msg = if (isEditMode) "Report updated successfully" else "Problem reported successfully"
                    Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
                    findNavController().popBackStack()
                }
                is Resource.Error -> {
                    binding.progressBar.visibility = View.GONE
                    binding.btnSubmit.isEnabled = true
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
