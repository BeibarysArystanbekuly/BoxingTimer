package com.example.timerboxing.presentation.exerciselist

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ExerciseListRoute(
    onBack: () -> Unit,
    model: ExerciseListViewModel = koinViewModel(),
) {
    val state by model.uiState.collectAsStateWithLifecycle()
    ExerciseListScreen(state = state, onRetry = model::onRetry, onBack = onBack)
}
