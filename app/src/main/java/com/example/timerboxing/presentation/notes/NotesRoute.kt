package com.example.timerboxing.presentation.notes

import androidx.compose.runtime.Composable
import com.example.timerboxing.presentation.analytics.TrackScreenView
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun NotesRoute(onBack: () -> Unit, model: NotesViewModel = koinViewModel()) {
    TrackScreenView("notes")
    val state by model.uiState.collectAsStateWithLifecycle()
    NotesScreen(state, onBack, model::onTitleChange, model::onAdd, model::onSetDone,
        model::onDelete, model::onRetry)
}
