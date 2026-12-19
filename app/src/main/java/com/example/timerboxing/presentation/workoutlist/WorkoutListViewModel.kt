package com.example.timerboxing.presentation.workoutlist

import android.content.SharedPreferences
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.timerboxing.domain.repository.WorkoutRepository
import com.example.timerboxing.presentation.UiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val SORT_ORDER_KEY = "sort_order"

class WorkoutListViewModel(
    private val repository: WorkoutRepository,
    private val preferences: SharedPreferences? = null,
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        WorkoutListUiState().let { state ->
            val savedOrder = preferences?.getString(SORT_ORDER_KEY, null)
            val sortOrder = WorkoutSortOrder.entries.firstOrNull { it.name == savedOrder }
            state.copy(sortOrder = sortOrder ?: state.sortOrder)
        },
    )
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
        preferences?.edit()?.putString(SORT_ORDER_KEY, sortOrder.name)?.apply()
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
                repository.create(name)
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

    fun onRequestRename(workoutId: Int) {
        val workout = repository.workouts.value.find { it.id == workoutId } ?: return
        _uiState.update {
            if (it.isRenaming) it else it.copy(
                workoutToRename = workoutId, renameName = workout.name, renameError = null,
            )
        }
    }

    fun onDismissRename() {
        _uiState.update {
            if (it.isRenaming) it else it.copy(workoutToRename = null, renameError = null)
        }
    }

    fun onRenameNameChange(name: String) {
        _uiState.update { it.copy(renameName = name, renameError = null) }
    }

    fun onRenameWorkout() {
        val state = _uiState.value
        val id = state.workoutToRename ?: return
        val name = state.renameName.trim()
        if (state.isRenaming || name.isEmpty()) return
        _uiState.update { it.copy(isRenaming = true, renameError = null) }
        viewModelScope.launch {
            try {
                val workout = checkNotNull(repository.workouts.value.find { it.id == id })
                if (workout.name != name) repository.save(workout.copy(name = name))
                _uiState.update { it.copy(isRenaming = false, workoutToRename = null) }
                updateResults()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (exception: Exception) {
                _uiState.update {
                    it.copy(isRenaming = false, renameError = "Could not rename workout. Please try again.")
                }
            }
        }
    }

    fun onRequestDelete(workoutId: Int) {
        val workout = repository.workouts.value.find { it.id == workoutId } ?: return
        _uiState.update {
            if (it.isDeleting) it else it.copy(workoutToDelete = workout, deleteError = null)
        }
    }

    fun onDismissDelete() {
        _uiState.update {
            if (it.isDeleting) it else it.copy(workoutToDelete = null, deleteError = null)
        }
    }

    fun onDeleteWorkout() {
        val state = _uiState.value
        val workout = state.workoutToDelete ?: return
        if (state.isDeleting) return
        _uiState.update { it.copy(isDeleting = true, deleteError = null) }
        viewModelScope.launch {
            try {
                repository.delete(workout.id)
                _uiState.update { it.copy(isDeleting = false, workoutToDelete = null) }
                updateResults()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (exception: Exception) {
                _uiState.update {
                    it.copy(isDeleting = false, deleteError = "Could not delete workout. Please try again.")
                }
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
