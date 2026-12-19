package com.example.timerboxing

import com.example.timerboxing.domain.model.Workout
import com.example.timerboxing.domain.model.TimerReading
import com.example.timerboxing.domain.model.nextPhaseElapsedMillis
import com.example.timerboxing.domain.model.WorkoutSound.BELL
import com.example.timerboxing.domain.model.WorkoutSound.PERIODIC_ALERT
import com.example.timerboxing.domain.model.WorkoutSound.REST_WARNING
import com.example.timerboxing.domain.model.WorkoutSound.ROUND_WARNING
import com.example.timerboxing.domain.model.soundsAt
import com.example.timerboxing.domain.model.timerReading
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutTimerTest {
    private val workout = Workout(1, "Test", "Boxing", 2, 3, 2)

    @Test
    fun signalsWorkRestAndCompletionWithoutConfiguredWarnings() {
        assertEquals(listOf(BELL), workout.soundsAt(0))
        assertTrue(workout.soundsAt(1).isEmpty())
        assertEquals(listOf(BELL), workout.soundsAt(3))
        assertEquals(listOf(BELL), workout.soundsAt(5))
        assertEquals(listOf(BELL), workout.soundsAt(8))
        assertTrue(workout.soundsAt(9).isEmpty())
    }

    @Test
    fun preparationIsSilentAndBellRingsAtZeroRestRoundBoundaries() {
        val prepared = workout.copy(prepareSeconds = 5, restSeconds = 0)
        assertTrue((0 until prepared.prepareSeconds).all { prepared.soundsAt(it).isEmpty() })
        assertEquals(listOf(BELL), prepared.soundsAt(5))
        assertEquals(listOf(BELL), prepared.soundsAt(8))
        assertEquals(listOf(BELL), prepared.soundsAt(11))
    }

    @Test
    fun signalsWarningsIncludingFullRoundDurationAtStartup() {
        val alerts = workout.copy(workSeconds = 30, roundWarningSeconds = 30,
            periodicAlertSeconds = 10)
        assertEquals(listOf(BELL, ROUND_WARNING), alerts.soundsAt(0))
        assertEquals(listOf(PERIODIC_ALERT), alerts.soundsAt(10))
        assertTrue(alerts.soundsAt(11).isEmpty())
    }

    @Test
    fun preparationPrecedesFirstRoundAndIsIncludedInTotal() {
        val prepared = workout.copy(prepareSeconds = 5)
        assertEquals(13, prepared.totalSeconds)
        assertEquals(TimerReading(1, 5, isPreparing = true), prepared.timerReading(0))
        assertEquals(5000L, prepared.nextPhaseElapsedMillis(1500))
        assertEquals(TimerReading(1, 3), prepared.timerReading(5000))
        assertEquals(8000L, prepared.nextPhaseElapsedMillis(6000))
        assertTrue(prepared.timerReading(13000).isFinished)
    }

    @Test
    fun alertsRespectConfiguredRoundAndRestThresholds() {
        val alerts = workout.copy(workSeconds = 30, restSeconds = 15,
            roundWarningSeconds = 5, periodicAlertSeconds = 10, restWarningEnabled = true)
        assertEquals(listOf(BELL), alerts.soundsAt(0))
        assertEquals(listOf(PERIODIC_ALERT), alerts.soundsAt(10))
        assertEquals(listOf(ROUND_WARNING), alerts.soundsAt(25))
        assertEquals(listOf(REST_WARNING), alerts.soundsAt(35))
        assertTrue(alerts.soundsAt(36).isEmpty())
        assertEquals(listOf(BELL), alerts.soundsAt(alerts.totalSeconds))

        val disabled = alerts.copy(roundWarningSeconds = 0, periodicAlertSeconds = 0,
            restWarningEnabled = false)
        assertTrue(disabled.soundsAt(10).isEmpty())
        assertTrue(disabled.soundsAt(25).isEmpty())
        assertTrue(disabled.soundsAt(35).isEmpty())
    }

    @Test
    fun keepsBothCuesWhenTheirTimesCoincide() {
        val alerts = workout.copy(workSeconds = 30, restSeconds = 10,
            roundWarningSeconds = 10, periodicAlertSeconds = 10, restWarningEnabled = true)
        assertEquals(listOf(ROUND_WARNING, PERIODIC_ALERT), alerts.soundsAt(20))
        assertEquals(listOf(BELL, REST_WARNING), alerts.soundsAt(30))
        assertTrue(alerts.soundsAt(31).isEmpty())
    }

    @Test
    fun skipMovesToExactRestAndWorkBoundaries() {
        assertEquals(3000L, workout.nextPhaseElapsedMillis(1250))
        assertEquals(5000L, workout.nextPhaseElapsedMillis(3500))
        assertEquals(TimerReading(2, 3), workout.timerReading(workout.nextPhaseElapsedMillis(3500)))
    }

    @Test
    fun skipFinalRoundCompletesWorkout() {
        assertEquals(8000L, workout.nextPhaseElapsedMillis(5500))
        assertEquals(8000L, workout.nextPhaseElapsedMillis(8000))
    }

    @Test
    fun skipWithNoRestMovesDirectlyToNextRound() {
        val noRest = workout.copy(restSeconds = 0)
        val skippedTime = noRest.nextPhaseElapsedMillis(1250)
        assertEquals(3000L, skippedTime)
        assertEquals(TimerReading(2, 3), noRest.timerReading(skippedTime))
    }

    @Test
    fun transitionsFromWorkToRestToNextRound() {
        assertEquals(TimerReading(1, 3), workout.timerReading(0))
        assertEquals(TimerReading(1, 1), workout.timerReading(2999))
        assertEquals(TimerReading(1, 2, isRest = true), workout.timerReading(3000))
        assertEquals(TimerReading(2, 3), workout.timerReading(5000))
    }

    @Test
    fun finishesWithoutRestAfterLastRound() {
        assertEquals(8, workout.totalSeconds)
        assertFalse(workout.timerReading(7999).isFinished)
        assertEquals(TimerReading(2, 0, isFinished = true), workout.timerReading(8000))
        assertTrue(workout.timerReading(100000).isFinished)
    }

    @Test
    fun zeroRestStartsNextRoundImmediately() {
        val noRest = workout.copy(restSeconds = 0)
        assertEquals(TimerReading(2, 3), noRest.timerReading(3000))
        assertTrue(noRest.timerReading(6000).isFinished)
    }

    @Test
    fun singleRoundHasNoRest() {
        val singleRound = workout.copy(rounds = 1)
        assertEquals(3, singleRound.totalSeconds)
        assertTrue(singleRound.timerReading(3000).isFinished)
    }
}
