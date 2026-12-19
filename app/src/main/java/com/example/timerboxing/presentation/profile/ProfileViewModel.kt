package com.example.timerboxing.presentation.profile

import com.example.timerboxing.AppStrings
import com.example.timerboxing.R
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.timerboxing.domain.repository.ProfileRepository
import com.example.timerboxing.domain.repository.UserProfile
import com.example.timerboxing.presentation.auth.toUserMessage
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ProfileUiState(
    val profile: UserProfile = UserProfile(),
    val photo: ByteArray? = null,
    val isBusy: Boolean = false,
    val error: String? = null,
    val message: String? = null,
    val completedChanges: Int = 0,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as ProfileUiState

        if (profile != other.profile) return false
        if (photo != null) {
            if (other.photo == null) return false
            if (!photo.contentEquals(other.photo)) return false
        } else if (other.photo != null) return false
        if (isBusy != other.isBusy) return false
        if (error != other.error) return false
        if (message != other.message) return false
        return completedChanges == other.completedChanges
    }

    override fun hashCode(): Int {
        var result = profile.hashCode()
        result = (31 * result) + (photo?.contentHashCode() ?: 0)
        result = (31 * result) + isBusy.hashCode()
        result = (31 * result) + (error?.hashCode() ?: 0)
        result = (31 * result) + (message?.hashCode() ?: 0)
        result = (31 * result) + completedChanges
        return result
    }
}

class ProfileViewModel(private val strings: AppStrings, private val repository: ProfileRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(ProfileUiState(profile = repository.currentProfile))
    val uiState = _uiState.asStateFlow()

    fun refresh() = perform {
        _uiState.value = _uiState.value.copy(profile = repository.currentProfile)
        val photo = repository.loadPhoto()
        _uiState.value = _uiState.value.copy(photo = photo)
        repository.refresh()
        _uiState.value = _uiState.value.copy(profile = repository.currentProfile)
    }

    fun saveName(name: String) {
        val trimmedName = name.trim()
        if (!validate(trimmedName.isNotEmpty() && trimmedName.length <= 80, strings.get(R.string.enter_a_name_between_1_and_80))) return
        perform(strings.get(R.string.name_updated)) { repository.saveName(trimmedName) }
    }

    fun savePhoto(uri: String) = perform(strings.get(R.string.profile_photo_saved_on_this_device)) {
        val photo = repository.savePhoto(uri)
        _uiState.value = _uiState.value.copy(photo = photo)
    }

    fun changeEmail(email: String, currentPassword: String) {
        val trimmedEmail = email.trim()
        if (!validate(trimmedEmail.matches(Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")), strings.get(R.string.enter_a_valid_email_address))) return
        if (!validate(!trimmedEmail.equals(_uiState.value.profile.email, ignoreCase = true), strings.get(R.string.enter_a_different_email_address))) return
        if (!validate(currentPassword.isNotEmpty(), strings.get(R.string.enter_your_current_password))) return
        perform(strings.get(R.string.verification_sent, trimmedEmail)) {
            repository.changeEmail(trimmedEmail, currentPassword)
        }
    }

    fun changePassword(currentPassword: String, newPassword: String, confirmation: String) {
        if (!validate(currentPassword.isNotEmpty(), strings.get(R.string.enter_your_current_password))) return
        if (!validate(newPassword.length >= 6, strings.get(R.string.choose_a_new_password_minimum))) return
        if (!validate(newPassword == confirmation, strings.get(R.string.passwords_do_not_match))) return
        if (!validate(newPassword != currentPassword, strings.get(R.string.choose_a_password_different_from_your_current))) return
        perform(strings.get(R.string.password_updated)) { repository.changePassword(currentPassword, newPassword) }
    }

    fun clearFeedback() {
        _uiState.value = _uiState.value.copy(error = null, message = null)
    }

    private fun validate(valid: Boolean, message: String): Boolean {
        if (_uiState.value.isBusy) return false
        if (!valid) _uiState.value = _uiState.value.copy(error = message, message = null)
        return valid
    }

    private fun perform(message: String? = null, action: suspend () -> Unit) {
        if (_uiState.value.isBusy) return
        _uiState.value = _uiState.value.copy(isBusy = true, error = null)
        viewModelScope.launch {
            try {
                action()
                _uiState.value = _uiState.value.copy(
                    profile = repository.currentProfile,
                    message = message ?: _uiState.value.message,
                    completedChanges = _uiState.value.completedChanges + if (message != null) 1 else 0,
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (exception: Exception) {
                val error = when (exception) {
                    is IOException -> strings.get(R.string.could_not_read_or_save_your_photo)
                    is SecurityException -> strings.get(R.string.photo_access_expired_please_choose_the_photo)
                    else -> exception.toUserMessage(strings)
                }
                _uiState.value = _uiState.value.copy(error = error, message = null)
            } finally {
                _uiState.value = _uiState.value.copy(isBusy = false)
            }
        }
    }
}
