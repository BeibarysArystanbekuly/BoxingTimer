package com.example.timerboxing.presentation.workoutsettings

import androidx.compose.ui.res.stringResource
import com.example.timerboxing.R
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import com.example.timerboxing.presentation.components.rememberConfirmation
import com.example.timerboxing.presentation.analytics.TrackScreenView
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle

@Composable
fun WorkoutSettingsRoute(
    onBack: () -> Unit,
    onSaved: (Int) -> Unit,
    model: WorkoutSettingsViewModel,
) {
    TrackScreenView("workout_settings")
    val state by model.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnSaved by rememberUpdatedState(onSaved)
    LaunchedEffect(model, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            model.savedEvents.collect { workoutId ->
                if (workoutId != null && model.consumeSavedEvent(workoutId)) currentOnSaved(workoutId)
            }
        }
    }
    val hasChanges = state.draft?.let { it != settingsDraft(it.workout) } == true
    val requestBack = rememberConfirmation(stringResource(R.string.discard_your_unsaved_workout_changes), hasChanges, onBack)
    BackHandler(enabled = hasChanges || state.isSaving) {
        if (!state.isSaving) requestBack()
    }
    WorkoutSettingsScreen(state, { if (!state.isSaving) requestBack() }, model::onSave, model::onFieldChange,
        model::onRestWarningChange, model::onRetry)
}
