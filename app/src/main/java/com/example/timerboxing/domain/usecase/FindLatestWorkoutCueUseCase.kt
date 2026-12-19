package com.example.timerboxing.domain.usecase

import com.example.timerboxing.domain.model.Workout
import com.example.timerboxing.domain.model.WorkoutSound
import com.example.timerboxing.domain.model.soundsAt

internal class FindLatestWorkoutCueUseCase {
    data class Cue(val elapsedSecond: Int, val sounds: List<WorkoutSound>)

    operator fun invoke(workout: Workout, previousElapsedMillis: Long, elapsedMillis: Long): Cue? {
        val previousSecond = (previousElapsedMillis / 1000L).toInt()
        val currentSecond = (elapsedMillis / 1000L).toInt()
        for (second in currentSecond downTo (previousSecond + 1)) {
            val sounds = workout.soundsAt(second)
            if (sounds.isNotEmpty()) return Cue(second, sounds)
        }
        return null
    }
}
