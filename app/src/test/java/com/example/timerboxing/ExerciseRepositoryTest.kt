package com.example.timerboxing

import com.example.timerboxing.data.remote.ExerciseApi
import com.example.timerboxing.data.remote.ExerciseDto
import com.example.timerboxing.data.remote.ExercisePageDto
import com.example.timerboxing.data.remote.ExerciseTermDto
import com.example.timerboxing.data.remote.ExerciseTranslationDto
import com.example.timerboxing.data.remote.ExerciseImageDto
import com.example.timerboxing.data.remote.ExerciseNoteDto
import com.example.timerboxing.data.repository.ExerciseRepositoryImpl
import com.example.timerboxing.domain.model.Exercise
import java.io.IOException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.fail
import org.junit.Test

class ExerciseRepositoryTest {
    @Test
    fun mapsAllPagesToDomainModels() = runTest {
        val offsets = mutableListOf<Int>()
        val api = object : ExerciseApi {
            override suspend fun getExercises(limit: Int, offset: Int): ExercisePageDto {
                assertEquals(100, limit)
                offsets.add(offset)
                return ExercisePageDto(
                    count = 2,
                    next = if (offset == 0) "https://wger.de/api/v2/exercise/?offset=1" else null,
                    previous = null,
                    results = listOf(ExerciseDto(offset + 1, "uuid-$offset",
                        ExerciseTermDto(4, "Arms"),
                        listOf(ExerciseTermDto(2, "Biceps"), ExerciseTermDto(3, "Triceps")),
                        listOf(ExerciseTermDto(7, "Dumbbell")),
                        translations = listOf(ExerciseTranslationDto("Curl", "Lift slowly", 2))))
                )
            }
        }

        val items = ExerciseRepositoryImpl(testStrings, api).getItems()

        assertEquals(listOf(0, 1), offsets)
        assertEquals(
            listOf(
                Exercise(1, "uuid-0", 4, listOf(2, 3), listOf(7), "Curl", "Lift slowly",
                    "Arms", listOf("Biceps", "Triceps"), listOf("Dumbbell")),
                Exercise(2, "uuid-1", 4, listOf(2, 3), listOf(7), "Curl", "Lift slowly",
                    "Arms", listOf("Biceps", "Triceps"), listOf("Dumbbell"))
            ),
            items
        )
    }

    @Test
    fun selectsEnglishAndMapsImagesAndTipsWhileSkippingUnnamedEntries() = runTest {
        val entry = ExerciseDto(1, "uuid", ExerciseTermDto(4, "Arms"), emptyList(), emptyList(),
            translations = listOf(
                ExerciseTranslationDto("German name", "German instructions", 1),
                ExerciseTranslationDto("Curl", "<p>Lift slowly</p>", 2,
                    listOf(ExerciseNoteDto("Keep elbows still")))
            ),
            images = listOf(
                ExerciseImageDto("https://wger.de/secondary.webp"),
                ExerciseImageDto("https://wger.de/main.webp", is_main = true),
                ExerciseImageDto("http://insecure.example/image.png")
            ))
        val api = object : ExerciseApi {
            override suspend fun getExercises(limit: Int, offset: Int) = ExercisePageDto(
                2, null, null, listOf(entry, entry.copy(id = 2, translations = emptyList())))
        }

        val items = ExerciseRepositoryImpl(testStrings, api).getItems()

        assertEquals(1, items.size)
        assertEquals("Curl", items.single().name)
        assertEquals("<p>Lift slowly</p>", items.single().description)
        assertEquals(listOf("Keep elbows still"), items.single().recommendations)
        assertEquals(listOf("https://wger.de/main.webp", "https://wger.de/secondary.webp"),
            items.single().images.map { it.url })
    }

    @Test
    fun propagatesApiFailure() = runTest {
        val failure = IOException("Network unavailable")
        val api = object : ExerciseApi {
            override suspend fun getExercises(limit: Int, offset: Int): ExercisePageDto = throw failure
        }

        try {
            ExerciseRepositoryImpl(testStrings, api).getItems()
            fail("Expected the API failure")
        } catch (exception: IOException) {
            assertSame(failure, exception)
        }
    }
}
