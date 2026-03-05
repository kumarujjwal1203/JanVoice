package com.example.janvoice.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.janvoice.model.User
import com.example.janvoice.repository.FirebaseRepository
import com.example.janvoice.utils.Resource
import kotlinx.coroutines.launch

class AuthViewModel(private val repository: FirebaseRepository) : ViewModel() {

    private val _authState = MutableLiveData<Resource<String>>()
    val authState: LiveData<Resource<String>> = _authState

    private val _userData = MutableLiveData<Resource<User>>()
    val userData: LiveData<Resource<User>> = _userData

    private val _updateProfileResult = MutableLiveData<Resource<Boolean>>()
    val updateProfileResult: LiveData<Resource<Boolean>> = _updateProfileResult

    private val _resetPasswordResult = MutableLiveData<Resource<Boolean>>()
    val resetPasswordResult: LiveData<Resource<Boolean>> = _resetPasswordResult

    fun register(user: User, password: String) {
        viewModelScope.launch {
            _authState.value = Resource.Loading()
            _authState.value = repository.registerUser(user, password)
        }
    }

    fun login(email: String, password: String) {
        viewModelScope.launch {
            _authState.value = Resource.Loading()
            _authState.value = repository.loginUser(email, password)
        }
    }

    fun resetPassword(email: String) {
        viewModelScope.launch {
            _resetPasswordResult.value = Resource.Loading()
            _resetPasswordResult.value = repository.sendPasswordResetEmail(email)
        }
    }

    fun getUserData(userId: String) {
        viewModelScope.launch {
            _userData.value = Resource.Loading()
            _userData.value = repository.getUserData(userId)
        }
    }

    fun updateProfile(context: Context, user: User, imageUri: Uri?) {
        viewModelScope.launch {
            _updateProfileResult.value = Resource.Loading()
            _updateProfileResult.value = repository.updateProfile(context, user, imageUri)
        }
    }
}
