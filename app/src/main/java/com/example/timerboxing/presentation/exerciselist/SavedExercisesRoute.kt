package com.example.timerboxing.presentation.exerciselist

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.timerboxing.presentation.UiState
import com.example.timerboxing.presentation.analytics.TrackScreenView

@Composable
internal fun SavedExercisesRoute(savedExercises: SavedExercisesViewModel, onBack: () -> Unit) {
    val bookmarks by savedExercises.uiState.collectAsStateWithLifecycle()
    var selectedId by rememberSaveable { mutableStateOf<Int?>(null) }
    val listState = rememberLazyListState()
    val selected = bookmarks.items.firstOrNull { it.id == selectedId }
    BackHandler(selected != null) { selectedId = null }
    TrackScreenView(if (selected == null) "saved_exercises" else "exercise_detail")

    if (selected != null) {
        ExerciseDetailScreen(
            exercise = selected,
            onBack = { selectedId = null },
            isSaved = true,
            onToggleSaved = {
                selectedId = null
                savedExercises.toggle(selected)
            },
        )
    } else {
        ExerciseListScreen(
            state = UiState.Success(bookmarks.items),
            onRetry = {},
            onBack = onBack,
            onExerciseClick = { selectedId = it.id },
            listState = listState,
            title = "Saved exercises",
            emptyMessage = "Save an exercise from its guide to find it here.",
        )
    }
}
