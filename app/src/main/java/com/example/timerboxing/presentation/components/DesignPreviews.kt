package com.example.timerboxing.presentation.components

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.example.timerboxing.data.remote.workoutPresets
import com.example.timerboxing.domain.model.BoxingGym
import com.example.timerboxing.domain.model.Exercise
import com.example.timerboxing.domain.model.GymLocation
import com.example.timerboxing.domain.repository.UserProfile
import com.example.timerboxing.presentation.UiState
import com.example.timerboxing.presentation.auth.AuthScreen
import com.example.timerboxing.presentation.auth.AuthUiState
import com.example.timerboxing.presentation.browse.BrowseScreen
import com.example.timerboxing.presentation.exerciselist.ExerciseListScreen
import com.example.timerboxing.presentation.nearbygyms.NearbyGymsScreen
import com.example.timerboxing.presentation.profile.EditProfileScreen
import com.example.timerboxing.presentation.profile.ProfileScreen
import com.example.timerboxing.presentation.profile.ProfileUiState
import com.example.timerboxing.presentation.workoutdetail.WorkoutDetailScreen
import com.example.timerboxing.presentation.workoutdetail.WorkoutDetailUiState
import com.example.timerboxing.presentation.workoutdetail.WorkoutPhase
import com.example.timerboxing.presentation.workoutsettings.WorkoutSettingsScreen
import com.example.timerboxing.presentation.workoutsettings.WorkoutSettingsUiState
import com.example.timerboxing.presentation.workoutsettings.settingsDraft
import com.example.timerboxing.ui.theme.TImerBoxingTheme

@Preview(name = "Dark", showBackground = true, widthDp = 360, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Large text", showBackground = true, widthDp = 320, fontScale = 1.5f)
private annotation class DesignPreview

private val previewProfile = ProfileUiState(profile = UserProfile("Alex Morgan", "alex@example.com"))

@DesignPreview
@Composable
private fun BrowseDesignPreview() {
    TImerBoxingTheme(dynamicColor = false) { BrowseScreen({}, {}) }
}

@DesignPreview
@Composable
private fun ProfileDesignPreview() {
    TImerBoxingTheme(dynamicColor = false) {
        ProfileScreen(previewProfile, null, {}, {}, "Notification settings", {}, {}, {})
    }
}

@DesignPreview
@Composable
private fun EditProfileDesignPreview() {
    TImerBoxingTheme(dynamicColor = false) {
        EditProfileScreen(previewProfile, null, {}, {}, { _, _ -> }, { _, _, _ -> }, {}, {}, {})
    }
}

class AuthPreviewStates : PreviewParameterProvider<AuthUiState> {
    override val values = sequenceOf(AuthUiState(), AuthUiState(isLoading = true),
        AuthUiState(error = "Could not sign in. Please try again."))
}

@DesignPreview
@Composable
private fun AuthDesignPreview(@PreviewParameter(AuthPreviewStates::class) state: AuthUiState) {
    TImerBoxingTheme(dynamicColor = false) { AuthScreen(state, { _, _, _, _ -> }, {}) }
}

class ExercisePreviewStates : PreviewParameterProvider<UiState<Exercise>> {
    override val values = sequenceOf(UiState.Loading, UiState.Error("Could not load exercises."),
        UiState.Success(emptyList()), UiState.Success(listOf(Exercise(1, "preview", 1, listOf(1, 2), listOf(1)))))
}

@DesignPreview
@Composable
private fun ExercisesDesignPreview(@PreviewParameter(ExercisePreviewStates::class) state: UiState<Exercise>) {
    TImerBoxingTheme(dynamicColor = false) { ExerciseListScreen(state, {}, {}) }
}

class GymPreviewStates : PreviewParameterProvider<UiState<BoxingGym>?> {
    override val values = sequenceOf(null, UiState.Loading, UiState.Error("Could not find nearby gyms."),
        UiState.Success(emptyList()), UiState.Success(listOf(
            BoxingGym("preview", "Community Boxing Club", GymLocation(0.0, 0.0), 1250.0))))
}

@DesignPreview
@Composable
private fun GymsDesignPreview(@PreviewParameter(GymPreviewStates::class) state: UiState<BoxingGym>?) {
    TImerBoxingTheme(dynamicColor = false) {
        NearbyGymsScreen(state, true, false, false, {}, {}, {}, {}, {})
    }
}

@DesignPreview
@Composable
private fun GymPermissionDesignPreview() {
    TImerBoxingTheme(dynamicColor = false) {
        NearbyGymsScreen(null, false, true, false, {}, {}, {}, {}, {})
    }
}

class TimerPreviewStates : PreviewParameterProvider<WorkoutDetailUiState> {
    override val values = WorkoutPhase.entries.asSequence().map { phase ->
        WorkoutDetailUiState(workout = workoutPresets.first(), phase = phase,
            remainingSeconds = 90, isLoading = false,
            isRunning = phase != WorkoutPhase.READY && phase != WorkoutPhase.FINISHED)
    } + sequenceOf(WorkoutDetailUiState(workout = workoutPresets.first(), phase = WorkoutPhase.WORK,
        remainingSeconds = 45, isRunning = false, isLoading = false))
}

@DesignPreview
@Composable
private fun TimerDesignPreview(@PreviewParameter(TimerPreviewStates::class) state: WorkoutDetailUiState) {
    TImerBoxingTheme(dynamicColor = false) { WorkoutDetailScreen(state, {}) }
}

@DesignPreview
@Composable
private fun SettingsDesignPreview() {
    TImerBoxingTheme(dynamicColor = false) {
        WorkoutSettingsScreen(WorkoutSettingsUiState(draft = settingsDraft(workoutPresets.first()),
            isLoading = false), {}, {}, { _, _ -> }, {}, {})
    }
}
