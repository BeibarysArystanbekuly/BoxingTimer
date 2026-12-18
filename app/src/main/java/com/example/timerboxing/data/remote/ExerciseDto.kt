package com.example.timerboxing.data.remote

data class ExerciseDto(
    val id: Int,
    val uuid: String,
    val category: ExerciseTermDto,
    val muscles: List<ExerciseTermDto>,
    val equipment: List<ExerciseTermDto>,
    val translations: List<ExerciseTranslationDto> = emptyList(),
    val images: List<ExerciseImageDto> = emptyList(),
    val license: ExerciseLicenseDto? = null
)

data class ExerciseTermDto(val id: Int, val name: String)

data class ExerciseTranslationDto(
    val name: String,
    val description: String,
    val language: Int,
    val notes: List<ExerciseNoteDto> = emptyList(),
    val license_author: String = ""
)

data class ExerciseNoteDto(val comment: String)

data class ExerciseLicenseDto(val full_name: String, val url: String)

data class ExerciseImageDto(
    val image: String,
    val is_main: Boolean = false,
    val license_author: String = "",
    val license: Int? = null
)

data class ExercisePageDto(
    val count: Int,
    val next: String?,
    val previous: String?,
    val results: List<ExerciseDto>
)
