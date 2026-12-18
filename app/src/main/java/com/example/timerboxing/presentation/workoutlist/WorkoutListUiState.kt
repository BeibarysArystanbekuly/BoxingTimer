package com.example.timerboxing.presentation.workoutlist

import com.example.timerboxing.presentation.UiState
import com.example.timerboxing.domain.model.Workout

enum class WorkoutSortOrder { DEFAULT, NAME, TIME }

data class WorkoutListUiState(
    val content: UiState<Workout> = UiState.Loading,
    val searchQuery: String = "",
    val sortOrder: WorkoutSortOrder = WorkoutSortOrder.DEFAULT,
    val isCreateDialogOpen: Boolean = false,
    val newWorkoutName: String = "",
    val isCreating: Boolean = false,
    val createError: String? = null,
)
