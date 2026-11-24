package com.example.timerboxing.presentation.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.timerboxing.domain.repository.AuthRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AuthUiState(val isLoading: Boolean = false, val error: String? = null)

class AuthViewModel(private val repository: AuthRepository) : ViewModel() {
    val userId = repository.userIds.stateIn(viewModelScope, SharingStarted.Eagerly, repository.currentUserId)
    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState = _uiState.asStateFlow()

    fun clearError() { _uiState.value = _uiState.value.copy(error = null) }

    fun submit(email: String, password: String, confirmation: String, isSignUp: Boolean) {
        if (_uiState.value.isLoading) return
        val normalizedEmail = email.trim()
        val error = when {
            normalizedEmail.isBlank() || password.isEmpty() -> "Enter your email and password."
            !normalizedEmail.matches(Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) -> "Enter a valid email address."
            isSignUp && password.length < 6 -> "Use at least 6 characters for your password."
            isSignUp && password != confirmation -> "Passwords do not match."
            else -> null
        }
        if (error != null) {
            _uiState.value = AuthUiState(error = error)
            return
        }
        _uiState.value = AuthUiState(isLoading = true)
        viewModelScope.launch {
            try {
                if (isSignUp) repository.signUp(normalizedEmail, password)
                else repository.signIn(normalizedEmail, password)
                _uiState.value = AuthUiState()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (exception: Exception) {
                _uiState.value = AuthUiState(error = exception.toUserMessage())
            }
        }
    }

    fun signOut() {
        repository.signOut()
        _uiState.value = AuthUiState()
    }
}
