package com.example.timerboxing.presentation.workoutsettings

import androidx.compose.runtime.Composable
import com.example.timerboxing.presentation.analytics.TrackScreenView
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun WorkoutSettingsRoute(
    onBack: () -> Unit,
    onSaved: (Int) -> Unit,
    model: WorkoutSettingsViewModel = koinViewModel(),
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
    WorkoutSettingsScreen(state, onBack, model::onSave, model::onFieldChange,
        model::onRestWarningChange, model::onRetry)
}
