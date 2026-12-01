package com.example.timerboxing.presentation.workoutlist

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun WorkoutListRoute(
    onWorkoutClick: (Int) -> Unit,
    onBrowseExercises: () -> Unit = {},
    onFindGyms: () -> Unit = {},
    onSignOut: () -> Unit = {},
    onNotes: () -> Unit = {},
    model: WorkoutListViewModel = koinViewModel(),
) {
    val state by model.uiState.collectAsStateWithLifecycle()
    WorkoutListScreen(state, onWorkoutClick, model::onSearchChange, model::onSortChange,
        model::onRetry, model::onSimulateError, onBrowseExercises, onFindGyms, onSignOut, onNotes)
}
