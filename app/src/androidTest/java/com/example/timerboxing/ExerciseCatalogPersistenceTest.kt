package com.example.timerboxing

import android.content.Context
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.timerboxing.data.local.BoxingDatabase
import com.example.timerboxing.data.repository.CachedExerciseRepository
import com.example.timerboxing.domain.model.Exercise
import com.example.timerboxing.domain.model.ExerciseImage
import com.example.timerboxing.domain.repository.ExerciseRepository
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExerciseCatalogPersistenceTest {
    @Test
    fun exerciseCatalogSurvivesDatabaseReopenAndNetworkFailure(): Unit = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "exercise-test-${UUID.randomUUID()}.db"
        val exercise = Exercise(
            id = 7,
            uuid = "exercise-7",
            categoryId = 1,
            muscleIds = listOf(3),
            equipmentIds = emptyList(),
            name = "Jab",
            images = listOf(ExerciseImage("https://example.com/jab.jpg", "Coach", null)),
        )
        val expected = listOf(exercise, exercise.copy(id = 2, uuid = "exercise-2", name = "Cross"))
        try {
            withDatabase(context, name) { database ->
                val remote = object : ExerciseRepository {
                    override suspend fun getItems() = expected
                }
                val repository = CachedExerciseRepository(remote, database.exerciseCatalog())
                assertEquals(expected, repository.getItems())
            }

            withDatabase(context, name) { database ->
                val remote = object : ExerciseRepository {
                    override suspend fun getItems(): List<Exercise> = throw IOException("Offline")
                }
                val repository = CachedExerciseRepository(remote, database.exerciseCatalog())
                assertEquals(expected, repository.getItems())
            }
        } finally {
            context.deleteDatabase(name)
        }
    }

    private suspend fun withDatabase(
        context: Context,
        name: String,
        block: suspend (BoxingDatabase) -> Unit,
    ) {
        val database = Room.databaseBuilder(context, BoxingDatabase::class.java, name).build()
        try {
            block(database)
        } finally {
            database.close()
        }
    }
}
