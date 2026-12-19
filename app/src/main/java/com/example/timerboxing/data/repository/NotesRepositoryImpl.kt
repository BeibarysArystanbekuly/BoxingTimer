package com.example.timerboxing.data.repository

import com.example.timerboxing.AppStrings
import com.example.timerboxing.R
import com.example.timerboxing.data.remote.NoteDto
import com.example.timerboxing.domain.model.Note
import com.example.timerboxing.domain.repository.AuthRepository
import com.example.timerboxing.domain.repository.NotesRepository
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class NotesRepositoryImpl(
    private val strings: AppStrings,
    private val db: FirebaseFirestore,
    private val auth: AuthRepository,
) : NotesRepository {
    private fun notes(userId: String) = db.collection("users").document(userId).collection("notes")

    private fun currentNotes() = notes(checkNotNull(auth.currentUserId) { strings.get(R.string.please_sign_in_again) })

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observe(): Flow<List<Note>> = auth.userIds.distinctUntilChanged().flatMapLatest { userId ->
        if (userId == null) {
            flowOf(emptyList())
        } else {
            notes(userId).orderBy("createdAt", Query.Direction.DESCENDING).snapshots().map { snapshot ->
                snapshot.toObjects(NoteDto::class.java).map { Note(it.id, it.title, it.done) }
            }
        }
    }

    override suspend fun add(title: String) {
        val trimmed = title.trim()
        require(trimmed.isNotEmpty()) { strings.get(R.string.enter_a_note) }
        currentNotes().add(NoteDto(title = trimmed)).await()
    }

    override suspend fun setDone(id: String, done: Boolean) {
        currentNotes().document(id).update("done", done).await()
    }

    override suspend fun delete(id: String) {
        currentNotes().document(id).delete().await()
    }
}
