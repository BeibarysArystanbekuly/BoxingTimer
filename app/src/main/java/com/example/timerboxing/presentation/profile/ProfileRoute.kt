package com.example.timerboxing.presentation.profile

import androidx.compose.ui.res.stringResource
import com.example.timerboxing.R
import androidx.compose.runtime.Composable
import com.example.timerboxing.presentation.components.rememberConfirmation
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.timerboxing.BoxingApplication
import com.example.timerboxing.presentation.analytics.TrackScreenView
import com.example.timerboxing.presentation.permission.NotificationPermissionState
import com.example.timerboxing.presentation.permission.rememberNotificationPermissionController
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ProfileRoute(
    onEditProfile: () -> Unit,
    onSignOut: () -> Unit,
    onSavedExercises: () -> Unit,
    model: ProfileViewModel = koinViewModel(),
) {
    TrackScreenView("profile")
    val state by model.uiState.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { model.refresh() }
    val context = LocalContext.current
    val permission = rememberNotificationPermissionController(context)
    val openSettings = permission.state == NotificationPermissionState.Granted ||
        permission.state == NotificationPermissionState.Denied
    val requestSignOut = rememberConfirmation(stringResource(R.string.are_you_sure_you_want_to_sign), onConfirm = onSignOut)
    ProfileScreen(
        state = state,
        photo = rememberProfilePhoto(state.photo),
        onEditProfile = onEditProfile,
        onRetry = model::refresh,
        notificationActionLabel = if (openSettings) stringResource(R.string.notification_settings) else stringResource(R.string.enable_notifications),
        onNotifications = {
            (context.applicationContext as BoxingApplication).pushTokens.sync()
            if (openSettings) permission.openSettings() else permission.requestPermission()
        },
        onSignOut = requestSignOut,
        onSavedExercises = onSavedExercises,
    )
}
