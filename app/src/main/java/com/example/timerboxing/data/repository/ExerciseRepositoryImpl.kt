package com.example.timerboxing.data.repository

import com.example.timerboxing.AppStrings
import com.example.timerboxing.R
import com.example.timerboxing.data.remote.ExerciseApi
import com.example.timerboxing.data.remote.ExerciseDto
import com.example.timerboxing.domain.model.Exercise
import com.example.timerboxing.domain.model.ExerciseImage
import com.example.timerboxing.domain.repository.ExerciseRepository

class ExerciseRepositoryImpl(private val strings: AppStrings, private val api: ExerciseApi) : ExerciseRepository {
    override suspend fun getItems(): List<Exercise> {
        val exercises = mutableListOf<Exercise>()
        var offset = 0
        do {
            val page = api.getExercises(limit = 100, offset = offset)
            check(page.results.isNotEmpty() || page.next == null) {
                strings.get(R.string.the_exercise_api_returned_an_empty_page)
            }
            exercises.addAll(page.results.mapNotNull { it.toModel() })
            offset += page.results.size
        } while (page.next != null)
        return exercises.distinctBy { it.id }
    }
}

private fun ExerciseDto.toModel(): Exercise? {
    val translation = translations.firstOrNull { it.language == 2 && it.name.isNotBlank() }
        ?: return null
    return Exercise(
        id = id,
        uuid = uuid,
        categoryId = category.id,
        muscleIds = muscles.map { it.id },
        equipmentIds = equipment.map { it.id },
        name = translation.name.trim(),
        description = translation.description,
        category = category.name,
        muscles = muscles.map { it.name },
        equipment = equipment.map { it.name },
        images = images.sortedByDescending { it.is_main }.filter { it.image.startsWith("https://") }
            .map { ExerciseImage(it.image, it.license_author, it.license) },
        recommendations = translation.notes.map { it.comment }.filter { it.isNotBlank() },
        author = translation.license_author,
        licenseName = license?.full_name.orEmpty(),
        licenseUrl = license?.url.orEmpty()
    )
}
