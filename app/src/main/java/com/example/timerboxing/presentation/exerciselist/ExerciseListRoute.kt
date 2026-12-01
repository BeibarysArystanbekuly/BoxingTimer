package com.example.timerboxing.presentation.exerciselist

import androidx.compose.runtime.Composable
import com.example.timerboxing.presentation.analytics.TrackScreenView
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ExerciseListRoute(
    onBack: () -> Unit,
    model: ExerciseListViewModel = koinViewModel(),
) {
    TrackScreenView("exercises")
    val state by model.uiState.collectAsStateWithLifecycle()
    ExerciseListScreen(state = state, onRetry = model::onRetry, onBack = onBack)
}
