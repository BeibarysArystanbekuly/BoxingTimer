package com.example.timerboxing.presentation.workoutsettings

import com.example.timerboxing.domain.model.Workout

enum class WorkoutSetting { ROUNDS, WORK, REST, PREPARE, WARNING, PERIODIC }

data class SettingField(
    val setting: WorkoutSetting,
    @param:androidx.annotation.StringRes val label: Int,
    val value: String,
    val isDuration: Boolean
)

data class WorkoutSettingsDraft(
    val workout: Workout,
    val fields: List<SettingField>,
    val restWarning: Boolean
)

data class WorkoutSettingsUiState(
    val draft: WorkoutSettingsDraft? = null,
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val validationErrors: Map<WorkoutSetting, String> = emptyMap(),
    val error: String? = null
)
