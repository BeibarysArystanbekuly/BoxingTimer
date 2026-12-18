package com.example.timerboxing.presentation.workoutsettings

fun parseDuration(value: String): Int? {
    if (!value.matches(Regex("[0-9]{2}:[0-9]{2}"))) return null
    val minutes = value.substring(0, 2).toInt()
    val seconds = value.substring(3, 5).toInt()
    if (seconds > 59) return null
    return minutes * 60 + seconds
}

fun validDuration(value: String, range: IntRange): Boolean =
    parseDuration(value)?.let { it in range } == true

internal fun settingRange(setting: WorkoutSetting, workSeconds: Int): IntRange = when (setting) {
    WorkoutSetting.ROUNDS -> 1..99
    WorkoutSetting.WORK -> 1..3600
    WorkoutSetting.REST -> 0..3600
    WorkoutSetting.PREPARE -> 0..300
    WorkoutSetting.WARNING, WorkoutSetting.PERIODIC -> 0..workSeconds.coerceIn(1, 3600)
}

internal fun pickerSecondsRange(minutes: Int, range: IntRange): IntRange {
    val minimum = if (minutes == range.first / 60) range.first % 60 else 0
    val maximum = if (minutes == range.last / 60) range.last % 60 else 59
    return minimum..maximum
}
