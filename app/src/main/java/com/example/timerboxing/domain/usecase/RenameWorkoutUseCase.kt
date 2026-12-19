package com.example.timerboxing.domain.usecase

import com.example.timerboxing.domain.repository.WorkoutRepository

internal class RenameWorkoutUseCase(private val repository: WorkoutRepository) {
    suspend operator fun invoke(workoutId: Int, name: String) {
        val workout = checkNotNull(repository.workouts.value.find { it.id == workoutId })
        if (workout.name != name) repository.save(workout.copy(name = name))
    }
}
