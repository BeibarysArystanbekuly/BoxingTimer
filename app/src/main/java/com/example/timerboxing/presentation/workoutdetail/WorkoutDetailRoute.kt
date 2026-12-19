package com.example.timerboxing.presentation.workoutdetail

import android.app.Activity
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import com.example.timerboxing.presentation.analytics.TrackScreenView
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.example.timerboxing.presentation.permission.NotificationPermissionState
import com.example.timerboxing.presentation.permission.rememberNotificationPermissionController
import com.example.timerboxing.presentation.workoutdetail.platform.WorkoutLifecycleObserver
import com.example.timerboxing.presentation.workoutdetail.platform.rememberWorkoutSignal

@Composable
fun WorkoutDetailRoute(
    onBack: () -> Unit,
    onSettings: () -> Unit,
    model: WorkoutDetailViewModel,
    onWorkoutSelected: (Int) -> Unit = {},
) {
    TrackScreenView("workout_detail")
    val state by model.uiState.collectAsStateWithLifecycle()
    val workouts by model.workouts.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    val notificationPermission = rememberNotificationPermissionController(context)
    val activity = remember(context) {
        generateSequence(context) { (it as? ContextWrapper)?.baseContext }
            .filterIsInstance<Activity>().firstOrNull()
    }
    val view = LocalView.current
    val hostLifecycleOwner = activity as? androidx.lifecycle.LifecycleOwner ?: lifecycleOwner
    val workoutSignal = rememberWorkoutSignal()
    DisposableEffect(view, state.isRunning) {
        val previous = view.keepScreenOn
        if (state.isRunning) view.keepScreenOn = true
        onDispose { view.keepScreenOn = previous }
    }
    DisposableEffect(hostLifecycleOwner, activity, model, workoutSignal) {
        val observer = WorkoutLifecycleObserver(
            isChangingConfigurations = { activity?.isChangingConfigurations == true },
            onBackground = {
                model.onPause()
                workoutSignal?.stopAll()
            }
        )
        hostLifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            hostLifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    LaunchedEffect(workoutSignal, model, state.isRunning, state.phase) {
        val timer = model.uiState.value
        if (timer.phase == WorkoutPhase.PREPARATION ||
            (!timer.isRunning && timer.phase != WorkoutPhase.FINISHED)
        ) {
            workoutSignal?.stopAll()
        }
    }
    LaunchedEffect(model, lifecycleOwner, workoutSignal) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            model.signals.collect { event ->
                if (event != null && model.consumeSignal(event)) {
                    event.sounds.forEach { workoutSignal?.play(it) }
                }
            }
        }
    }
    val navigateBack = {
        if (!model.uiState.value.hasActiveSession) onBack()
    }
    BackHandler(onBack = navigateBack)
    WorkoutDetailScreen(state, navigateBack, onSettings,
        model::onPlayPause, model::onStop, model::onNext, model::onRetry,
        notificationPermission.state == NotificationPermissionState.Denied,
        notificationPermission.openSettings,
        workouts = workouts,
        onWorkoutSelected = { workoutId ->
            if (!model.uiState.value.hasActiveSession) {
                model.onStop()
                onWorkoutSelected(workoutId)
            }
        })
}
