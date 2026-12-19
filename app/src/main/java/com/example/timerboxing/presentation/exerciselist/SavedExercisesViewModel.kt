package com.example.timerboxing.presentation.exerciselist

import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.timerboxing.data.repository.SavedExercises
import com.example.timerboxing.domain.model.Exercise
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

internal data class SavedExercisesUiState(
    val items: List<Exercise>,
    val syncError: String?,
)

internal class SavedExercisesViewModel(
    private val store: SavedExercises,
) : ViewModel() {
    private val syncAttempt = MutableStateFlow(0)

    val uiState = snapshotFlow { SavedExercisesUiState(store.items, store.error) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), SavedExercisesUiState(store.items, store.error))

    suspend fun sync() {
        syncAttempt.collectLatest {
            val listener = store.listen()
            try {
                store.migrateLegacy()
                awaitCancellation()
            } finally {
                listener.remove()
            }
        }
    }

    fun toggle(exercise: Exercise) = store.toggle(exercise)

    fun onSyncErrorDismissed(retry: Boolean) {
        store.clearError()
        if (retry) syncAttempt.update { it + 1 }
    }
}
