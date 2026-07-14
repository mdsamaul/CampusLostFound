package com.campus.lostfound.ui.auth

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.campus.lostfound.data.repository.AuthRepository
import com.campus.lostfound.util.Event
import com.campus.lostfound.util.UiState
import kotlinx.coroutines.launch

class AuthViewModel(
    private val repo: AuthRepository = AuthRepository()
) : ViewModel() {

    private val _loginState = MutableLiveData<UiState<Unit>>(UiState.Idle)
    val loginState: LiveData<UiState<Unit>> = _loginState

    private val _registerState = MutableLiveData<UiState<Unit>>(UiState.Idle)
    val registerState: LiveData<UiState<Unit>> = _registerState

    private val _resetState = MutableLiveData<Event<Result<Unit>>>()
    val resetState: LiveData<Event<Result<Unit>>> = _resetState

    val isLoggedIn: Boolean get() = repo.isLoggedIn

    fun login(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _loginState.value = UiState.Error("Please enter email and password")
            return
        }
        _loginState.value = UiState.Loading
        viewModelScope.launch {
            val result = repo.login(email.trim(), password)
            _loginState.value = result.fold(
                onSuccess = { UiState.Success(Unit) },
                onFailure = { UiState.Error(it.message ?: "Login failed") }
            )
        }
    }

    fun register(name: String, studentId: String, email: String, password: String, confirmPassword: String) {
        when {
            name.isBlank() || studentId.isBlank() || email.isBlank() || password.isBlank() -> {
                _registerState.value = UiState.Error("Please fill in all fields")
                return
            }
            password.length < 6 -> {
                _registerState.value = UiState.Error("Password must be at least 6 characters")
                return
            }
            password != confirmPassword -> {
                _registerState.value = UiState.Error("Passwords do not match")
                return
            }
        }
        _registerState.value = UiState.Loading
        viewModelScope.launch {
            val result = repo.register(name.trim(), studentId.trim(), email.trim(), password)
            _registerState.value = result.fold(
                onSuccess = { UiState.Success(Unit) },
                onFailure = { UiState.Error(it.message ?: "Registration failed") }
            )
        }
    }

    fun sendPasswordReset(email: String) {
        if (email.isBlank()) return
        viewModelScope.launch {
            val result = repo.sendPasswordReset(email.trim())
            _resetState.value = Event(result)
        }
    }
}
