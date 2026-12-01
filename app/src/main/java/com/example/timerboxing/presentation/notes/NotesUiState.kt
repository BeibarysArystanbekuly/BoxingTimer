package com.example.timerboxing.presentation.notes

import com.example.timerboxing.domain.model.Note
import com.example.timerboxing.presentation.UiState

data class NotesUiState(
    val content: UiState<Note> = UiState.Loading,
    val title: String = "",
    val isSaving: Boolean = false,
    val actionError: String? = null,
)
