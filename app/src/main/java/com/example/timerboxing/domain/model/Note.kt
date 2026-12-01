package com.example.timerboxing.domain.model

data class Note(
    val id: String,
    val title: String,
    val done: Boolean = false,
)
