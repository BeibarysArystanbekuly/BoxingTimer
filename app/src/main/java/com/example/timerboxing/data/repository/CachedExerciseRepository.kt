package com.example.timerboxing.data.repository

import android.database.sqlite.SQLiteException
import android.util.Log
import com.example.timerboxing.data.local.CachedExercise
import com.example.timerboxing.data.local.ExerciseCatalogDao
import com.example.timerboxing.domain.model.Exercise
import com.example.timerboxing.domain.repository.ExerciseRepository
import com.google.gson.Gson
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private fun CachedExercise.toDomain(gson: Gson): Exercise =
    gson.fromJson(payload, Exercise::class.java)

private fun Exercise.toCachedExercise(position: Int, gson: Gson): CachedExercise =
    CachedExercise(position = position, payload = gson.toJson(this))

internal class CachedExerciseRepository(
    private val remote: ExerciseRepository,
    private val catalog: ExerciseCatalogDao,
) : ExerciseRepository {
    private val gson = Gson()
    private val refreshLock = Mutex()

    override suspend fun getItems(): List<Exercise> = withContext(Dispatchers.IO) {
        refreshLock.withLock {
            val exercises = try {
                remote.getItems()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                val saved = try {
                    catalog.observeCatalog().first()
                        .map { it.toDomain(gson) }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (cacheFailure: Exception) {
                    failure.addSuppressed(cacheFailure)
                    throw failure
                }
                if (saved.isEmpty()) throw failure
                return@withLock saved
            }

            try {
                catalog.replaceCatalog(exercises.mapIndexed { index, exercise ->
                    exercise.toCachedExercise(index, gson)
                })
            } catch (failure: SQLiteException) {
                Log.w("ExerciseCatalog", "Could not save the exercise catalog.", failure)
            }
            exercises
        }
    }
}
