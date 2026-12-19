package com.example.timerboxing.domain.repository

import com.example.timerboxing.domain.model.Workout
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface WorkoutRepository {
    val workouts: StateFlow<List<Workout>>

    fun observeWorkout(workoutId: Int): Flow<Workout?>

    suspend fun getItems(): List<Workout>

    suspend fun create(name: String) {
        val id = (getItems().maxOfOrNull { it.id } ?: 0) + 1
        save(Workout(id, name, "Custom", 4, 180, 60))
    }

    suspend fun delete(workoutId: Int) { error("Workout deletion is unavailable.") }

    suspend fun save(workout: Workout)
}
