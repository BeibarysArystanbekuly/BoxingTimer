package com.example.timerboxing.data.remote

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp

data class NoteDto(
    @set:DocumentId var id: String = "",
    var title: String = "",
    var done: Boolean = false,
    @get:ServerTimestamp var createdAt: Timestamp? = null,
)
