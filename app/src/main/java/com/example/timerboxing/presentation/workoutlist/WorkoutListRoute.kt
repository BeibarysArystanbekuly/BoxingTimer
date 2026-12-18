package com.example.timerboxing.presentation.workoutlist

import androidx.compose.runtime.Composable
import com.example.timerboxing.presentation.analytics.TrackScreenView
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun WorkoutListRoute(
    onWorkoutClick: (Int) -> Unit,
    model: WorkoutListViewModel = koinViewModel(),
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
    )
}
