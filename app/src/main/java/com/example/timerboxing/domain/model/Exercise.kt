package com.example.timerboxing.domain.model

data class Exercise(
    val id: Int,
    val uuid: String,
    val categoryId: Int,
    val muscleIds: List<Int>,
    val equipmentIds: List<Int>,
    val name: String = "Name unavailable",
    val description: String = "",
    val category: String = "",
    val muscles: List<String> = emptyList(),
    val equipment: List<String> = emptyList(),
    val images: List<ExerciseImage> = emptyList(),
    val recommendations: List<String> = emptyList(),
    val author: String = "",
    val licenseName: String = "",
    val licenseUrl: String = ""
)

data class ExerciseImage(val url: String, val author: String, val licenseId: Int?)
