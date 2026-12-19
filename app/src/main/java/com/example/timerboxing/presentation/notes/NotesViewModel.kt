package com.example.timerboxing.presentation.notes

import com.example.timerboxing.AppStrings
import com.example.timerboxing.R
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.timerboxing.domain.model.Note
import com.example.timerboxing.domain.analytics.AppAnalytics
import com.example.timerboxing.domain.repository.NotesRepository
import com.example.timerboxing.presentation.UiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class NotesViewModel(
    private val strings: AppStrings,
    private val repository: NotesRepository,
    private val analytics: AppAnalytics,
) : ViewModel() {
    private val retry = MutableStateFlow(0)
    private val editor = MutableStateFlow(NotesUiState())
    private val content = retry.flatMapLatest {
        repository.observe()
            .map<List<Note>, UiState<Note>> { UiState.Success(it) }
            .onStart { emit(UiState.Loading) }
            .catch { emit(UiState.Error(it.message ?: strings.get(R.string.could_not_load_notes))) }
    }

    val uiState: StateFlow<NotesUiState> = combine(content, editor) { notes, state ->
        state.copy(content = notes)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000, replayExpirationMillis = 0), NotesUiState())

    fun onTitleChange(title: String) {
        if (!editor.value.isSaving) editor.update { it.copy(title = title, actionError = null) }
    }

    fun onRetry() { retry.update { it + 1 } }

    fun onAdd() {
        val title = editor.value.title.trim()
        if (title.isEmpty()) {
            editor.update { it.copy(actionError = strings.get(R.string.enter_a_note)) }
            return
        }
        mutate {
            repository.add(title)
            editor.update { it.copy(title = "") }
            analytics.noteCreated(if (title.length > 50) "long" else "short")
        }
    }

    fun onSetDone(id: String, done: Boolean) = mutate { repository.setDone(id, done) }

    fun onDelete(id: String) = mutate { repository.delete(id) }

    private fun mutate(action: suspend () -> Unit) {
        if (editor.value.isSaving) return
        editor.update { it.copy(isSaving = true, actionError = null) }
        viewModelScope.launch {
            try {
                action()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (exception: Exception) {
                editor.update { it.copy(actionError = exception.message ?: strings.get(R.string.could_not_save_changes_try_again)) }
            } finally {
                editor.update { it.copy(isSaving = false) }
            }
        }
    }
}
