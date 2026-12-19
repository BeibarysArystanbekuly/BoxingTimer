package com.example.timerboxing.presentation.exerciselist

import androidx.compose.runtime.Composable
import com.example.timerboxing.presentation.analytics.TrackScreenView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.lazy.rememberLazyListState
import com.example.timerboxing.presentation.UiState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun ExerciseListRoute(
    onBack: () -> Unit,
    onSavedExercises: () -> Unit,
    savedExercises: SavedExercisesViewModel,
    model: ExerciseListViewModel = koinViewModel(),
) {
    val state by model.uiState.collectAsStateWithLifecycle()
    val bookmarks by savedExercises.uiState.collectAsStateWithLifecycle()
    var selectedId by rememberSaveable { mutableStateOf<Int?>(null) }
    val listState = rememberLazyListState()
    val selected = (state as? UiState.Success)?.items?.firstOrNull { it.id == selectedId }
    BackHandler(selectedId != null) { selectedId = null }
    TrackScreenView(if (selected != null) "exercise_detail" else "exercises")
    if (selected != null) {
        ExerciseDetailScreen(
            selected,
            onBack = { selectedId = null },
            isSaved = bookmarks.items.any { it.id == selected.id },
            onToggleSaved = { savedExercises.toggle(selected) },
        )
    } else {
        ExerciseListScreen(state = state, onRetry = model::onRetry,
            onBack = { if (selectedId != null) selectedId = null else onBack() },
            onExerciseClick = { selectedId = it.id }, listState = listState,
            onSavedExercises = onSavedExercises)
    }
}
