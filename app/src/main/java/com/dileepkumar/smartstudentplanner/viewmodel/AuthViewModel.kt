package com.dileepkumar.smartstudentplanner.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dileepkumar.smartstudentplanner.data.entities.StudentProfileEntity
import com.dileepkumar.smartstudentplanner.data.repository.StudentRepository
import com.dileepkumar.smartstudentplanner.utils.Constants
import kotlinx.coroutines.launch

sealed class AuthState {
    object Idle : AuthState()
    object Loading : AuthState()
    data class Success(val studentId: String) : AuthState()
    data class Error(val message: String) : AuthState()
}

class AuthViewModel(
    private val studentRepository: StudentRepository
) : ViewModel() {

    private val _authState = MutableLiveData<AuthState>(AuthState.Idle)
    val authState: LiveData<AuthState> = _authState

    fun login(email: String, pass: String) {
        if (email.isBlank() || pass.isBlank()) {
            _authState.value = AuthState.Error("Please enter email and password.")
            return
        }

        _authState.value = AuthState.Loading
        viewModelScope.launch {
            val result = studentRepository.loginStudent(email, pass)
            result.onSuccess { uid ->
                _authState.value = AuthState.Success(uid)
            }.onFailure { err ->
                _authState.value = AuthState.Error(err.localizedMessage ?: "Login failed.")
            }
        }
    }

    fun register(name: String, email: String, pass: String) {
        if (name.isBlank() || email.isBlank() || pass.isBlank()) {
            _authState.value = AuthState.Error("Please fill all required fields.")
            return
        }

        _authState.value = AuthState.Loading
        viewModelScope.launch {
            val result = studentRepository.registerStudent(name, email, pass)
            result.onSuccess { uid ->
                _authState.value = AuthState.Success(uid)
            }.onFailure { err ->
                _authState.value = AuthState.Error(err.localizedMessage ?: "Registration failed.")
            }
        }
    }

    fun continueAsGuest() {
        _authState.value = AuthState.Loading
        viewModelScope.launch {
            val guest = StudentProfileEntity(
                id = Constants.DEFAULT_GUEST_ID,
                name = Constants.DEFAULT_GUEST_NAME,
                email = "guest@studenfy.app",
                password = "",
                isGuest = true,
                targetAttendance = 75
            )
            studentRepository.saveOrUpdateStudent(guest)
            _authState.value = AuthState.Success(guest.id)
        }
    }

    fun resetPassword(email: String, newPass: String = "123456", onResult: (Boolean, String) -> Unit) {
        if (email.isBlank()) {
            onResult(false, "Please enter your email.")
            return
        }
        viewModelScope.launch {
            val res = studentRepository.resetPassword(email, newPass)
            res.onSuccess { msg ->
                onResult(true, msg)
            }.onFailure { err ->
                onResult(false, err.localizedMessage ?: "Failed to reset password.")
            }
        }
    }
}
