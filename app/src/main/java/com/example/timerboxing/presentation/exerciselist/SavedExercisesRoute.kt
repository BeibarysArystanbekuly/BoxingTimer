package com.example.timerboxing.presentation.exerciselist

import androidx.compose.ui.res.stringResource
import com.example.timerboxing.R
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
            state = bookmarks.content,
            onRetry = savedExercises::onRetry,
            onBack = onBack,
            onExerciseClick = { selectedId = it.id },
            listState = listState,
            title = stringResource(R.string.saved_exercises),
            emptyMessage = stringResource(R.string.save_an_exercise_from_its_guide_to),
        )
    }
}
