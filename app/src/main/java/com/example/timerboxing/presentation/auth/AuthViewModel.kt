package com.example.timerboxing.presentation.auth

import com.example.timerboxing.AppStrings
import com.example.timerboxing.R
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.timerboxing.domain.repository.AuthRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val userId: String? = null,
)

class AuthViewModel(private val strings: AppStrings, private val repository: AuthRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(AuthUiState(userId = repository.currentUserId))
    val uiState = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.userIds.collect { userId -> _uiState.update { it.copy(userId = userId) } }
        }
    }

    fun clearError() { _uiState.update { it.copy(error = null) } }

    fun submit(email: String, password: String, confirmation: String, isSignUp: Boolean) {
        if (_uiState.value.isLoading) return
        val normalizedEmail = email.trim()
        val error = when {
            normalizedEmail.isBlank() || password.isEmpty() -> strings.get(R.string.enter_your_email_and_password)
            !normalizedEmail.matches(Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) -> strings.get(R.string.enter_a_valid_email_address)
            isSignUp && password.length < 6 -> strings.get(R.string.use_at_least_6_characters_for_your)
            isSignUp && password != confirmation -> strings.get(R.string.passwords_do_not_match)
            else -> null
        }
        if (error != null) {
            _uiState.update { it.copy(error = error) }
            return
        }
        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            try {
                if (isSignUp) repository.signUp(normalizedEmail, password)
                else repository.signIn(normalizedEmail, password)
                _uiState.update { it.copy(isLoading = false, error = null) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (exception: Exception) {
                _uiState.update { it.copy(isLoading = false, error = exception.toUserMessage(strings)) }
            }
        }
    }

    fun signOut() {
        repository.signOut()
        _uiState.update { it.copy(isLoading = false, error = null) }
    }
}
