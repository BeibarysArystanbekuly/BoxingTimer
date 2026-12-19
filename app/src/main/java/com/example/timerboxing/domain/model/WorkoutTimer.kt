package com.example.timerboxing.domain.model

data class TimerReading(
    val round: Int,
    val remainingSeconds: Int,
    val isRest: Boolean = false,
    val isFinished: Boolean = false,
    val isPreparing: Boolean = false
)

fun Workout.nextPhaseElapsedMillis(elapsedMillis: Long): Long {
    val reading = timerReading(elapsedMillis)
    if (reading.isFinished) return totalSeconds * 1000L
    if (reading.isPreparing) return prepareSeconds * 1000L
    val roundStartSeconds = prepareSeconds + (reading.round - 1L) * (workSeconds + restSeconds)
    val nextPhaseSeconds = roundStartSeconds + workSeconds + if (reading.isRest) restSeconds else 0
    return nextPhaseSeconds.coerceAtMost(totalSeconds.toLong()) * 1000L
}

fun Workout.timerReading(elapsedMillis: Long): TimerReading {
    val elapsedSeconds = elapsedMillis.coerceAtLeast(0) / 1000
    if (elapsedSeconds >= totalSeconds) {
        return TimerReading(rounds, 0, isFinished = true)
    }
    if (elapsedSeconds < prepareSeconds) {
        return TimerReading(1, prepareSeconds - elapsedSeconds.toInt(), isPreparing = true)
    }
    val trainingSeconds = elapsedSeconds - prepareSeconds
    val cycleSeconds = workSeconds + restSeconds
    val round = (trainingSeconds / cycleSeconds).toInt() + 1
    val secondsInCycle = (trainingSeconds % cycleSeconds).toInt()
    val isRest = secondsInCycle >= workSeconds
    val remaining = if (isRest) cycleSeconds - secondsInCycle else workSeconds - secondsInCycle
    return TimerReading(round, remaining, isRest)
}

enum class WorkoutSound { BELL, ROUND_WARNING, REST_WARNING, PERIODIC_ALERT }

fun Workout.soundsAt(elapsedSeconds: Int): List<WorkoutSound> {
    if (elapsedSeconds !in 0..totalSeconds) return emptyList()
    val reading = timerReading(elapsedSeconds * 1000L)
    if (reading.isPreparing) return emptyList()
    if (reading.isFinished) return listOf(WorkoutSound.BELL)

    return buildList {
        val isPhaseStart = if (reading.isRest) {
            reading.remainingSeconds == restSeconds
        } else {
            reading.remainingSeconds == workSeconds
        }
        if (isPhaseStart) add(WorkoutSound.BELL)

        if (reading.isRest) {
            if (restWarningEnabled && reading.remainingSeconds == 10) {
                add(WorkoutSound.REST_WARNING)
            }
        } else {
            if (roundWarningSeconds > 0 && reading.remainingSeconds == roundWarningSeconds) {
                add(WorkoutSound.ROUND_WARNING)
            }
            val secondsIntoRound = workSeconds - reading.remainingSeconds
            if (periodicAlertSeconds > 0 && secondsIntoRound > 0 &&
                secondsIntoRound % periodicAlertSeconds == 0
            ) {
                add(WorkoutSound.PERIODIC_ALERT)
            }
        }
    }
}
