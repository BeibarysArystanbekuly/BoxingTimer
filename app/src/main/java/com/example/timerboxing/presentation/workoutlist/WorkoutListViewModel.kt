package com.example.timerboxing.presentation.workoutlist

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.timerboxing.domain.repository.WorkoutRepository
import com.example.timerboxing.domain.model.Workout
import com.example.timerboxing.presentation.UiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class WorkoutListViewModel(private val repository: WorkoutRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(WorkoutListUiState())
    val uiState: StateFlow<WorkoutListUiState> = _uiState.asStateFlow()
    private var loadJob: Job? = null

    init {
        Log.d("WorkoutListViewModel", "init ${System.identityHashCode(this)}")
        viewModelScope.launch { repository.workouts.collect { updateResults() } }
        onRetry()
    }

    fun onSearchChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        updateResults()
    }

    fun onSortChange(sortOrder: WorkoutSortOrder) {
        _uiState.update { it.copy(sortOrder = sortOrder) }
        updateResults()
    }

    fun onRetry() = load(false)

    fun onOpenCreate() {
        _uiState.update { it.copy(isCreateDialogOpen = true, newWorkoutName = "", createError = null) }
    }

    fun onDismissCreate() {
        if (!_uiState.value.isCreating) {
            _uiState.update { it.copy(isCreateDialogOpen = false) }
        }
    }

    fun onNewWorkoutNameChange(name: String) {
        _uiState.update { it.copy(newWorkoutName = name, createError = null) }
    }

    fun onCreateWorkout() {
        val state = _uiState.value
        if (state.isCreating) return
        val name = state.newWorkoutName.trim()
        if (name.isEmpty()) {
            _uiState.update { it.copy(createError = "Enter a workout name.") }
            return
        }
        _uiState.update { it.copy(isCreating = true, createError = null) }
        viewModelScope.launch {
            try {
                val workouts = repository.getItems()
                val id = (workouts.maxOfOrNull { it.id } ?: 0) + 1
                repository.save(Workout(id, name, "Custom", 4, 180, 60))
                _uiState.update { it.copy(isCreating = false, isCreateDialogOpen = false, searchQuery = "") }
                updateResults(loadSucceeded = true)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (exception: Exception) {
                _uiState.update { it.copy(isCreating = false,
                    createError = "Could not create workout. Please try again.") }
            }
        }
    }

    fun onSimulateError() = load(true)

    private fun load(simulateError: Boolean) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(content = UiState.Loading) }
            try {
                check(!simulateError) { "Could not load workouts. Please retry." }
                repository.getItems()
                updateResults(loadSucceeded = true)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (exception: Exception) {
                _uiState.update { it.copy(content = UiState.Error(exception.message ?: "Could not load workouts.")) }
            }
        }
    }

    private fun updateResults(loadSucceeded: Boolean = false) {
        _uiState.update { state ->
            if (!loadSucceeded && state.content !is UiState.Success) return@update state
            val matches = repository.workouts.value.filter {
                it.name.contains(state.searchQuery.trim(), ignoreCase = true)
            }
            state.copy(content = UiState.Success(when (state.sortOrder) {
                WorkoutSortOrder.DEFAULT -> matches
                WorkoutSortOrder.NAME -> matches.sortedBy { it.name }
                WorkoutSortOrder.TIME -> matches.sortedBy { it.totalSeconds }
            }))
        }
    }

    override fun onCleared() {
        Log.d("WorkoutListViewModel", "onCleared ${System.identityHashCode(this)}")
    }
}
