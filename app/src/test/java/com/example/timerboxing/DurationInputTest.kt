package com.example.timerboxing

import com.example.timerboxing.presentation.workoutsettings.parseDuration
import com.example.timerboxing.presentation.workoutsettings.validDuration
import com.example.timerboxing.presentation.workoutsettings.pickerSecondsRange
import com.example.timerboxing.presentation.workoutsettings.settingRange
import com.example.timerboxing.presentation.workoutsettings.WorkoutSetting
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DurationInputTest {
    @Test
    fun pickerEnforcesRoundMinimumAndMaximum() {
        val range = settingRange(WorkoutSetting.WORK, 180)
        assertEquals(1..59, pickerSecondsRange(0, range))
        assertEquals(0..59, pickerSecondsRange(1, range))
        assertEquals(0..0, pickerSecondsRange(60, range))
    }

    @Test
    fun pickerAllowsOptionalZeroAndLimitsAlertsToRoundDuration() {
        assertEquals(0..59, pickerSecondsRange(0, settingRange(WorkoutSetting.REST, 180)))
        assertEquals(0..0, pickerSecondsRange(5, settingRange(WorkoutSetting.PREPARE, 180)))
        assertEquals(0..30, pickerSecondsRange(1, settingRange(WorkoutSetting.WARNING, 90)))
        assertEquals(0..30, pickerSecondsRange(1, settingRange(WorkoutSetting.PERIODIC, 90)))
    }

    @Test
    fun parsesMinutesAndSeconds() {
        assertEquals(0, parseDuration("00:00"))
        assertEquals(90, parseDuration("01:30"))
        assertEquals(3600, parseDuration("60:00"))
    }

    @Test
    fun rejectsMalformedTimesAndInvalidSeconds() {
        listOf("", "03:", "3:00", "0300", "00:60", "-1:00", "ab:cd").forEach {
            assertNull(parseDuration(it))
        }
    }

    @Test
    fun appliesDurationLimitsAndOptionalZero() {
        assertTrue(validDuration("00:00", 0..300))
        assertFalse(validDuration("00:00", 1..3600))
        assertTrue(validDuration("05:00", 0..300))
        assertFalse(validDuration("05:01", 0..300))
    }
}
