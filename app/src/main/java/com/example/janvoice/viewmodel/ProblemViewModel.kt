package com.example.janvoice.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.janvoice.model.Comment
import com.example.janvoice.model.Notification
import com.example.janvoice.model.Problem
import com.example.janvoice.model.StatusUpdate
import com.example.janvoice.repository.FirebaseRepository
import com.example.janvoice.utils.ImageUtils
import com.example.janvoice.utils.Resource
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class ProblemViewModel(private val repository: FirebaseRepository) : ViewModel() {

    private val _problems = MutableLiveData<Resource<List<Problem>>>()
    val problems: LiveData<Resource<List<Problem>>> = _problems

    private val _singleProblem = MutableLiveData<Resource<Problem>>()
    val singleProblem: LiveData<Resource<Problem>> = _singleProblem

    private val _userProblems = MutableLiveData<Resource<List<Problem>>>()
    val userProblems: LiveData<Resource<List<Problem>>> = _userProblems

    private val _createProblemStatus = MutableLiveData<Resource<Boolean>>()
    val createProblemStatus: LiveData<Resource<Boolean>> = _createProblemStatus

    private val _updateStatusResult = MutableLiveData<Resource<Boolean>>()
    val updateStatusResult: LiveData<Resource<Boolean>> = _updateStatusResult

    private val _deleteProblemStatus = MutableLiveData<Resource<Boolean>>()
    val deleteProblemStatus: LiveData<Resource<Boolean>> = _deleteProblemStatus

    private val _comments = MutableLiveData<Resource<List<Comment>>>()
    val comments: LiveData<Resource<List<Comment>>> = _comments

    private val _deleteCommentStatus = MutableLiveData<Resource<Boolean>>()
    val deleteCommentStatus: LiveData<Resource<Boolean>> = _deleteCommentStatus

    private val _notifications = MutableLiveData<Resource<List<Notification>>>()
    val notifications: LiveData<Resource<List<Notification>>> = _notifications

    private val _clearNotificationsStatus = MutableLiveData<Resource<Boolean>>()
    val clearNotificationsStatus: LiveData<Resource<Boolean>> = _clearNotificationsStatus

    private var problemsJob: Job? = null
    private var currentFilter: String? = null

    fun getProblems(filter: String = "ALL") {
        // If we are already observing this filter and have data, don't restart the flow
        if (currentFilter == filter && _problems.value is Resource.Success) {
            return
        }
        
        currentFilter = filter
        problemsJob?.cancel()
        problemsJob = viewModelScope.launch {
            repository.getProblems(filter).collectLatest {
                _problems.value = it
            }
        }
    }

    fun getProblemById(problemId: String) {
        viewModelScope.launch {
            _singleProblem.value = Resource.Loading()
            _singleProblem.value = repository.getProblemById(problemId)
        }
    }

    fun getUserProblems(userId: String) {
        viewModelScope.launch {
            repository.getUserProblems(userId).collectLatest {
                _userProblems.value = it
            }
        }
    }

    fun createProblem(context: Context, problem: Problem, imageUri: Uri?) {
        viewModelScope.launch {
            _createProblemStatus.value = Resource.Loading()
            if (imageUri != null) {
                val base64 = ImageUtils.uriToBase64(context, imageUri)
                if (base64 != null) {
                    val uploadResult = repository.uploadImageBase64(base64)
                    if (uploadResult is Resource.Success) {
                        val finalProblem = problem.copy(imageUrl = uploadResult.data!!)
                        _createProblemStatus.value = repository.createProblem(finalProblem)
                    } else {
                        _createProblemStatus.value = Resource.Error(uploadResult.message ?: "Image upload failed")
                    }
                } else {
                    _createProblemStatus.value = Resource.Error("Failed to process image")
                }
            } else {
                _createProblemStatus.value = repository.createProblem(problem)
            }
        }
    }

    fun updateProblemStatus(problemId: String, newStatus: String) {
        viewModelScope.launch {
            _updateStatusResult.value = Resource.Loading()
            _updateStatusResult.value = repository.updateProblemStatus(problemId, newStatus)
        }
    }

    fun addProblemUpdate(problemId: String, statusUpdate: StatusUpdate) {
        viewModelScope.launch {
            _updateStatusResult.value = Resource.Loading()
            _updateStatusResult.value = repository.addProblemUpdate(problemId, statusUpdate)
        }
    }

    fun deleteProblem(problemId: String) {
        val userId = repository.getCurrentUserId() ?: return
        viewModelScope.launch {
            _deleteProblemStatus.value = Resource.Loading()
            _deleteProblemStatus.value = repository.deleteProblem(problemId, userId)
        }
    }

    fun castVote(problemId: String, voteType: String) {
        val userId = repository.getCurrentUserId() ?: return
        viewModelScope.launch {
            repository.castVote(problemId, userId, voteType)
        }
    }

    fun addComment(comment: Comment) {
        viewModelScope.launch {
            repository.addComment(comment)
        }
    }

    fun deleteComment(commentId: String, problemId: String) {
        viewModelScope.launch {
            _deleteCommentStatus.value = Resource.Loading()
            _deleteCommentStatus.value = repository.deleteComment(commentId, problemId)
        }
    }

    fun getComments(problemId: String) {
        viewModelScope.launch {
            repository.getComments(problemId).collectLatest {
                _comments.value = it
            }
        }
    }

    fun getNotifications(userId: String) {
        viewModelScope.launch {
            repository.getNotifications(userId).collectLatest {
                _notifications.value = it
            }
        }
    }

    fun markNotificationAsRead(notificationId: String) {
        viewModelScope.launch {
            repository.markNotificationAsRead(notificationId)
        }
    }

    fun clearAllNotifications() {
        val userId = repository.getCurrentUserId() ?: return
        viewModelScope.launch {
            _clearNotificationsStatus.value = Resource.Loading()
            _clearNotificationsStatus.value = repository.clearAllNotifications(userId)
        }
    }
}
