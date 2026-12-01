package com.example.timerboxing.presentation.workoutlist

import androidx.compose.runtime.Composable
import com.example.timerboxing.presentation.analytics.TrackScreenView
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import com.example.timerboxing.BoxingApplication
import com.example.timerboxing.presentation.permission.NotificationPermissionState
import com.example.timerboxing.presentation.permission.rememberNotificationPermissionController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun WorkoutListRoute(
    onWorkoutClick: (Int) -> Unit,
    onBrowseExercises: () -> Unit = {},
    onFindGyms: () -> Unit = {},
    onSignOut: () -> Unit = {},
    onNotes: () -> Unit = {},
    model: WorkoutListViewModel = koinViewModel(),
) {
    TrackScreenView("workouts")
    val state by model.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val permission = rememberNotificationPermissionController(context)
    val openSettings = permission.state == NotificationPermissionState.Granted ||
        permission.state == NotificationPermissionState.Denied
    WorkoutListScreen(state, onWorkoutClick, model::onSearchChange, model::onSortChange,
        model::onRetry, model::onSimulateError, onBrowseExercises, onFindGyms, onSignOut, onNotes,
        notificationActionLabel = if (openSettings) "Notification settings" else "Enable notifications",
        onNotifications = {
            (context.applicationContext as BoxingApplication).pushTokens.sync()
            if (openSettings) permission.openSettings() else permission.requestPermission()
        })
}
