package com.example.timerboxing.data.remote

import com.example.timerboxing.AppStrings
import com.example.timerboxing.R
import android.content.Context
import com.example.timerboxing.domain.model.Workout

class WorkoutStore(private val context: Context) {
    private val preferences = context.getSharedPreferences("workout_settings", Context.MODE_PRIVATE)

    private val workoutPresets get() = workoutPresets(AppStrings { id, args -> context.getString(id, *args) })

    fun legacyFor(userId: String): List<Workout> = synchronized(importLock) {
        if (preferences.getBoolean("profile_import_complete", false)) return@synchronized emptyList()
        val owner = preferences.getString("profile_import_owner", null)
        if (owner != null && owner != userId) return@synchronized emptyList()
        val changes = load().filter { it !in workoutPresets }
        if (changes.isNotEmpty() && owner == null) {
            check(preferences.edit().putString("profile_import_owner", userId).commit()) {
                context.getString(R.string.could_not_prepare_timer_import)
            }
        }
        changes
    }

    fun finishImport() {
        check(preferences.edit().putBoolean("profile_import_complete", true).commit()) {
            context.getString(R.string.could_not_finish_timer_import)
        }
    }

    private companion object {
        val importLock = Any()
    }

    private fun load(): List<Workout> {
        val customWorkouts = preferences.getStringSet("custom_ids", emptySet()).orEmpty()
            .mapNotNull { it.toIntOrNull() }
            .filter { id -> workoutPresets.none { it.id == id } }
            .sorted()
            .map { id ->
                Workout(id, preferences.getString("${id}_name", null) ?: context.getString(R.string.workout_fallback_name),
                    preferences.getString("${id}_category", "Custom") ?: "Custom", 4, 180, 60)
            }
        return (workoutPresets + customWorkouts).map { preset ->
            val prefix = "${preset.id}_"
            preset.copy(
                rounds = preferences.getInt(prefix + "rounds", preset.rounds).coerceIn(1, 99),
                workSeconds = preferences.getInt(prefix + "work", preset.workSeconds).coerceIn(1, 3600),
                restSeconds = preferences.getInt(prefix + "rest", preset.restSeconds).coerceIn(0, 3600),
                prepareSeconds = preferences.getInt(prefix + "prepare", preset.prepareSeconds).coerceIn(0, 300),
                roundWarningSeconds = preferences.getInt(prefix + "warning", preset.roundWarningSeconds).coerceIn(0, 3600),
                periodicAlertSeconds = preferences.getInt(prefix + "periodic", preset.periodicAlertSeconds).coerceIn(0, 3600),
                restWarningEnabled = preferences.getBoolean(prefix + "restWarning", preset.restWarningEnabled)
            )
        }
    }

    fun save(workout: Workout) {
        val prefix = "${workout.id}_"
        preferences.edit()
            .putStringSet("custom_ids", preferences.getStringSet("custom_ids", emptySet()).orEmpty() +
                if (workoutPresets.none { it.id == workout.id }) setOf(workout.id.toString()) else emptySet())
            .putString(prefix + "name", workout.name)
            .putString(prefix + "category", workout.category)
            .putInt(prefix + "rounds", workout.rounds)
            .putInt(prefix + "work", workout.workSeconds)
            .putInt(prefix + "rest", workout.restSeconds)
            .putInt(prefix + "prepare", workout.prepareSeconds)
            .putInt(prefix + "warning", workout.roundWarningSeconds)
            .putInt(prefix + "periodic", workout.periodicAlertSeconds)
            .putBoolean(prefix + "restWarning", workout.restWarningEnabled)
            .apply()
    }
}
