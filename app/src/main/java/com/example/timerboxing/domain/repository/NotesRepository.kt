package com.example.timerboxing.domain.repository

import com.example.timerboxing.domain.model.Note
import kotlinx.coroutines.flow.Flow

interface NotesRepository {
    fun observe(): Flow<List<Note>>
    suspend fun add(title: String)
    suspend fun setDone(id: String, done: Boolean)
    suspend fun delete(id: String)
}
