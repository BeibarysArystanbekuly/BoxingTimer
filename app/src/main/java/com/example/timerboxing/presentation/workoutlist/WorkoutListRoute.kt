package com.example.timerboxing.presentation.workoutlist

import androidx.compose.runtime.Composable
import com.example.timerboxing.presentation.analytics.TrackScreenView
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun WorkoutListRoute(
    onWorkoutClick: (Int) -> Unit,
    model: WorkoutListViewModel,
) {
    TrackScreenView("workouts")
    val state by model.uiState.collectAsStateWithLifecycle()
    WorkoutListScreen(
        uiState = state,
        onWorkoutClick = onWorkoutClick,
        onSearchChange = model::onSearchChange,
        onSortChange = model::onSortChange,
        onRetry = model::onRetry,
        onOpenCreate = model::onOpenCreate,
        onDismissCreate = model::onDismissCreate,
        onNewWorkoutNameChange = model::onNewWorkoutNameChange,
        onCreateWorkout = model::onCreateWorkout,
        onRequestDelete = model::onRequestDelete,
        onDismissDelete = model::onDismissDelete,
        onDeleteWorkout = model::onDeleteWorkout,
        onRequestRename = model::onRequestRename,
        onDismissRename = model::onDismissRename,
        onRenameNameChange = model::onRenameNameChange,
        onRenameWorkout = model::onRenameWorkout,
    )
}
