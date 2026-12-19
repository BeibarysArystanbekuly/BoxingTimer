package com.example.timerboxing

import androidx.lifecycle.ViewModelStore
import com.example.timerboxing.domain.model.Note
import com.example.timerboxing.domain.analytics.AppAnalytics
import com.example.timerboxing.domain.repository.NotesRepository
import com.example.timerboxing.presentation.UiState
import com.example.timerboxing.presentation.notes.NotesViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NotesViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val store = ViewModelStore()
    private val repository = FakeNotesRepository()
    private val noteEvents = mutableListOf<String>()
    private val analytics = object : AppAnalytics {
        override fun noteCreated(length: String) { noteEvents.add(length) }
        override fun screenViewed(name: String) = Unit
    }

    @Before
    fun setup() { Dispatchers.setMain(dispatcher) }

    @After
    fun cleanup() {
        store.clear()
        Dispatchers.resetMain()
    }

    private fun model() = NotesViewModel(testStrings, repository, analytics).also { store.put("notes", it) }

    @Test
    fun liveUpdatesReplaceTheListAndRetryRecoversFromListenerFailure() = runTest(dispatcher) {
        repository.readFailure = IllegalStateException("Permission denied")
        val model = model()
        assertEquals(UiState.Loading, model.uiState.value.content)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.uiState.collect {} }
        runCurrent()
        assertEquals(UiState.Error("Permission denied"), model.uiState.value.content)
        repository.readFailure = null
        model.onRetry()
        runCurrent()
        assertEquals(UiState.Success<Note>(emptyList()), model.uiState.value.content)
        repository.notes.value = listOf(Note("first", "Console edit", true))
        runCurrent()
        assertEquals(UiState.Success(repository.notes.value), model.uiState.value.content)
        repository.notes.value = emptyList()
        runCurrent()
        assertEquals(UiState.Success<Note>(emptyList()), model.uiState.value.content)
    }

    @Test
    fun failedAddKeepsDraftAndRetryTrimsTitleAndBlocksDuplicateWrites() = runTest(dispatcher) {
        val model = model()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.uiState.collect {} }
        runCurrent()
        model.onTitleChange("  Footwork  ")
        repository.writeFailure = IllegalStateException("Write denied")
        model.onAdd()
        runCurrent()
        assertEquals("  Footwork  ", model.uiState.value.title)
        assertEquals("Write denied", model.uiState.value.actionError)
        assertTrue(noteEvents.isEmpty())
        assertFalse(model.uiState.value.isSaving)
        repository.writeFailure = null
        val pending = CompletableDeferred<Unit>()
        repository.pending = pending
        model.onAdd()
        model.onAdd()
        runCurrent()
        assertTrue(model.uiState.value.isSaving)
        assertEquals(2, repository.addCalls)
        assertTrue(noteEvents.isEmpty())
        pending.complete(Unit)
        runCurrent()
        assertEquals("Footwork", repository.notes.value.single().title)
        assertEquals(listOf("short"), noteEvents)
        assertEquals("", model.uiState.value.title)
        assertNull(model.uiState.value.actionError)
        assertFalse(model.uiState.value.isSaving)
    }

    @Test
    fun blankNotesAreRejectedAndDoneAndDeleteFollowRepositoryUpdates() = runTest(dispatcher) {
        val model = model()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.uiState.collect {} }
        runCurrent()
        model.onTitleChange(" ")
        model.onAdd()
        runCurrent()
        assertEquals(0, repository.addCalls)
        assertEquals("Enter a note.", model.uiState.value.actionError)
        repository.notes.value = listOf(Note("first", "Footwork"))
        model.onSetDone("first", true)
        runCurrent()
        assertEquals(UiState.Success(listOf(Note("first", "Footwork", true))), model.uiState.value.content)
        model.onDelete("first")
        runCurrent()
        assertEquals(UiState.Success<Note>(emptyList()), model.uiState.value.content)
    }

    @Test
    fun noteCreationReportsLengthBoundaryWithoutReportingEditsOrDeletes() = runTest(dispatcher) {
        val model = model()
        model.onTitleChange("  " + "a".repeat(50) + "  ")
        model.onAdd()
        runCurrent()
        model.onTitleChange("b".repeat(51))
        model.onAdd()
        runCurrent()
        model.onSetDone("first", true)
        runCurrent()
        model.onDelete("first")
        runCurrent()
        model.onTitleChange(" ")
        model.onAdd()
        runCurrent()
        assertEquals(listOf("short", "long"), noteEvents)
    }

    private class FakeNotesRepository : NotesRepository {
        val notes = MutableStateFlow<List<Note>>(emptyList())
        var readFailure: Exception? = null
        var writeFailure: Exception? = null
        var pending: CompletableDeferred<Unit>? = null
        var addCalls = 0

        override fun observe() = flow {
            readFailure?.let { throw it }
            emitAll(notes)
        }

        override suspend fun add(title: String) {
            addCalls++
            pending?.await()
            writeFailure?.let { throw it }
            notes.value = notes.value + Note("first", title)
        }

        override suspend fun setDone(id: String, done: Boolean) {
            notes.value = notes.value.map { if (it.id == id) it.copy(done = done) else it }
        }

        override suspend fun delete(id: String) {
            notes.value = notes.value.filterNot { it.id == id }
        }
    }
}
