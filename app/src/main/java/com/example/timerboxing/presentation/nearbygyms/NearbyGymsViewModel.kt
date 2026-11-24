package com.example.timerboxing.presentation.nearbygyms

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.timerboxing.domain.model.BoxingGym
import com.example.timerboxing.domain.model.GymLocation
import com.example.timerboxing.domain.repository.NearbyGymsRepository
import com.example.timerboxing.presentation.UiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class NearbyGymsViewModel(
    private val locate: suspend () -> GymLocation,
    private val repository: NearbyGymsRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow<UiState<BoxingGym>?>(null)
    val uiState = _uiState.asStateFlow()
    private var loadJob: Job? = null

    fun onRetry() = load()

    fun onPermissionLost() {
        loadJob?.cancel()
        _uiState.value = null
    }

    private fun load() {
        loadJob?.cancel()
        _uiState.value = UiState.Loading
        loadJob = viewModelScope.launch {
            try {
                _uiState.value = UiState.Success(repository.search(locate()))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (exception: Exception) {
                _uiState.value = UiState.Error(
                    when (exception) {
                        is HttpException -> "The gym search service responded with an error (HTTP ${exception.code()}). Please retry."
                        is UnknownHostException -> "No internet connection on device. Check your network or emulator connection and retry."
                        is SocketTimeoutException -> "The gym search service timed out. Please tap Retry."
                        else -> exception.message ?: "Could not load nearby gyms. Please retry."
                    },
                )
            }
        }
    }
}
