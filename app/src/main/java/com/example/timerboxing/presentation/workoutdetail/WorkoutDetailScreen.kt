package com.example.timerboxing.presentation.workoutdetail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.clickable
import androidx.compose.material3.DropdownMenu
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.delay
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.Role
import com.example.timerboxing.domain.model.Workout
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import com.example.timerboxing.presentation.components.MetricBadge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.RippleConfiguration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.timerboxing.R
import com.example.timerboxing.presentation.format.formatDuration
import com.example.timerboxing.data.remote.workoutPresets
import com.example.timerboxing.presentation.workoutdetail.components.TimerControls
import com.example.timerboxing.ui.theme.Spacing
import com.example.timerboxing.ui.theme.TImerBoxingTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutDetailScreen(
    uiState: WorkoutDetailUiState,
    onBack: () -> Unit,
    onSettings: () -> Unit = {},
    onPlayPause: () -> Unit = {},
    onStop: () -> Unit = {},
    onNext: () -> Unit = {},
    onRetry: () -> Unit = {},
    isNotificationPermissionDenied: Boolean = false,
    onOpenNotificationSettings: () -> Unit = {},
    workouts: List<Workout> = emptyList(),
    onWorkoutSelected: (Int) -> Unit = {}
) {
    val workout = uiState.workout
    val isFinished = uiState.phase == WorkoutPhase.FINISHED
    val isRunning = uiState.isRunning
    val hasStarted = uiState.phase != WorkoutPhase.READY
    val settingsLocked = uiState.hasActiveSession
    var settingsNotice by remember(workout?.id, settingsLocked) { mutableStateOf(0) }
    LaunchedEffect(settingsNotice) {
        if (settingsNotice > 0) {
            delay(3500)
            settingsNotice = 0
        }
    }
    val isRoundWarning = uiState.phase == WorkoutPhase.WORK && workout != null &&
        workout.roundWarningSeconds > 0 && uiState.remainingSeconds <= workout.roundWarningSeconds
    val backgroundColor = when {
        workout == null || uiState.isLoading || uiState.error != null -> MaterialTheme.colorScheme.background
        isRoundWarning -> Color(0xFFFFD600)
        uiState.phase == WorkoutPhase.WORK -> Color(0xFF2E7D32)
        uiState.phase == WorkoutPhase.REST -> Color(0xFFB71C1C)
        else -> MaterialTheme.colorScheme.background
    }
    val foregroundColor = if (isRoundWarning) Color.White else MaterialTheme.colorScheme.onBackground
    val phaseColorsActive = uiState.phase == WorkoutPhase.WORK || uiState.phase == WorkoutPhase.REST
    val colors = MaterialTheme.colorScheme
    val metricBackground = if (phaseColorsActive) lerp(backgroundColor, Color.Black, 0.62f)
        else colors.surfaceContainerHighest
    val phaseBackground = if (phaseColorsActive) lerp(backgroundColor, Color.Black, 0.48f)
        else colors.primaryContainer
    val pressColor = if (isRoundWarning || foregroundColor == Color.Black) Color.Black else Color.White
    CompositionLocalProvider(
        LocalRippleConfiguration provides RippleConfiguration(
            color = pressColor,
            rippleAlpha = RippleAlpha(draggedAlpha = 0.16f, focusedAlpha = 0.12f,
                hoveredAlpha = 0.08f, pressedAlpha = 0.24f),
        ),
    ) {
        Scaffold(
            containerColor = backgroundColor,
            contentColor = foregroundColor,
            topBar = {
                CenterAlignedTopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = backgroundColor,
                        titleContentColor = foregroundColor,
                        navigationIconContentColor = foregroundColor,
                    ),
                    title = {
                        WorkoutPicker(
                            title = workout?.name ?: when {
                                uiState.isLoading -> "Loading workout"
                                uiState.error != null -> "Could not load workout"
                                else -> "Workout not found"
                            },
                            selectedId = workout?.id,
                            workouts = if (uiState.hasActiveSession) emptyList() else workouts,
                            onWorkoutSelected = onWorkoutSelected,
                            contentColor = foregroundColor,
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack, enabled = !uiState.hasActiveSession) {
                            Icon(
                                painterResource(R.drawable.ic_back),
                                contentDescription = "Back to workouts",
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = Spacing.large, vertical = Spacing.medium),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator()
                    } else if (uiState.error != null) {
                        Text(uiState.error)
                        Button(onClick = onRetry) { Text("Retry") }
                    } else if (workout == null) {
                        Text("This workout is unavailable. Go back and choose another workout.")
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MetricBadge(
                                "WORK",
                                formatDuration(workout.workSeconds),
                                Modifier.weight(1f),
                                containerColor = metricBackground,
                                contentColor = if (phaseColorsActive) Color.White else colors.onSurface,
                                labelColor = if (phaseColorsActive) Color.White else colors.onSurfaceVariant,
                            )
                            MetricBadge(
                                "REST",
                                formatDuration(workout.restSeconds),
                                Modifier.weight(1f),
                                containerColor = metricBackground,
                                contentColor = if (phaseColorsActive) Color.White else colors.onSurface,
                                labelColor = if (phaseColorsActive) Color.White else colors.onSurfaceVariant,
                            )
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = phaseBackground,
                            contentColor = if (phaseColorsActive) Color.White else colors.onPrimaryContainer,
                        ) {
                            val phaseLabel = when (uiState.phase) {
                                WorkoutPhase.READY -> "READY"
                                WorkoutPhase.PREPARATION -> "PREPARATION"
                                WorkoutPhase.WORK -> "WORK"
                                WorkoutPhase.REST -> "REST"
                                WorkoutPhase.FINISHED -> "FINISHED"
                            }
                            Text(
                                if (hasStarted && !isRunning && !isFinished) "$phaseLabel · PAUSED" else phaseLabel,
                                modifier = Modifier.padding(horizontal = Spacing.large, vertical = Spacing.medium),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        Text(
                            formatDuration(uiState.remainingSeconds),
                            style = TextStyle(
                                fontSize = 96.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-2).sp,
                                color = foregroundColor
                            )
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        Text(
                            "Round ${uiState.currentRound}/${workout.rounds}",
                            style = TextStyle(
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Bold,
                                color = foregroundColor
                            )
                        )

                        Spacer(modifier = Modifier.height(32.dp))

                        TimerControls(
                            isRunning = isRunning,
                            isPaused = hasStarted && !isRunning && !isFinished,
                            isFinished = isFinished,
                            onPlayPause = onPlayPause,
                            onStop = onStop,
                            onNext = onNext
                        )

                        if (isNotificationPermissionDenied) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                "Notifications are off. The workout continues without notification alerts.",
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                            Button(onClick = onOpenNotificationSettings) {
                                Text("Open notification settings")
                            }
                        }

                        Spacer(modifier = Modifier.height(32.dp))
                    }
                }

                if (workout != null && !uiState.isLoading && uiState.error == null) {
                    Row(
                        modifier = Modifier.align(Alignment.BottomStart).padding(Spacing.medium),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
                    ) {
                        IconButton(onClick = {
                            if (settingsLocked) settingsNotice++ else onSettings()
                        }) {
                            Icon(
                                painterResource(R.drawable.ic_settings),
                                contentDescription = "Workout settings",
                                modifier = Modifier.size(36.dp),
                                tint = foregroundColor,
                            )
                        }
                        if (settingsNotice > 0) {
                            Surface(
                                modifier = Modifier.weight(1f, fill = false)
                                    .semantics { liveRegion = LiveRegionMode.Polite },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.inverseSurface,
                                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                                shadowElevation = 6.dp,
                            ) {
                                Text(
                                    stringResource(R.string.workout_settings_reset_timer),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkoutPicker(
    title: String,
    selectedId: Int?,
    workouts: List<Workout>,
    onWorkoutSelected: (Int) -> Unit,
    contentColor: Color,
) {
    var expanded by remember(selectedId, workouts.isNotEmpty()) { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val itemShape = RoundedCornerShape(14.dp)

    Box {
        Row(
            modifier = Modifier
                .clip(itemShape)
                .clickable(
                    enabled = workouts.isNotEmpty(),
                    role = Role.Button,
                    onClickLabel = "Choose workout",
                    onClick = { expanded = true },
                )
                .sizeIn(minHeight = 48.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                title,
                modifier = Modifier.weight(1f, fill = false),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (workouts.isNotEmpty()) {
                Icon(
                    painterResource(R.drawable.ic_dropdown),
                    contentDescription = null,
                    modifier = Modifier.size(24.dp).rotate(if (expanded) 180f else 0f),
                    tint = contentColor,
                )
            }
        }

        DropdownMenu(
            expanded = expanded && workouts.isNotEmpty(),
            onDismissRequest = { expanded = false },
            modifier = Modifier.widthIn(max = 296.dp).heightIn(max = 340.dp),
            shape = RoundedCornerShape(22.dp),
            containerColor = colors.surfaceContainerHigh,
            border = BorderStroke(1.dp, colors.outlineVariant),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                workouts.forEach { workout ->
                    val selected = workout.id == selectedId
                    Surface(
                        shape = itemShape,
                        color = if (selected) colors.primaryContainer else colors.surfaceContainerHigh,
                        contentColor = if (selected) colors.onPrimaryContainer else colors.onSurface,
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(min = 248.dp)
                                .clip(itemShape)
                                .selectable(selected = selected, role = Role.RadioButton) {
                                    expanded = false
                                    if (!selected) onWorkoutSelected(workout.id)
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                workout.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                "${workout.rounds} rounds · ${formatDuration(workout.workSeconds)} work · ${formatDuration(workout.restSeconds)} rest",
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun WorkoutDetailPreview() {
    TImerBoxingTheme(dynamicColor = false) {
        WorkoutDetailScreen(WorkoutDetailUiState(workout = workoutPresets.first(),
            remainingSeconds = workoutPresets.first().workSeconds, isLoading = false), onBack = {})
    }
}

@Preview(showBackground = true)
@Composable
fun WorkoutDetailDarkPreview() {
    TImerBoxingTheme(dynamicColor = false) {
        WorkoutDetailScreen(WorkoutDetailUiState(workout = workoutPresets.first(),
            remainingSeconds = workoutPresets.first().workSeconds, isLoading = false), onBack = {})
    }
}

@Preview(showBackground = true)
@Composable
fun LoadingWorkoutDetailPreview() {
    TImerBoxingTheme { WorkoutDetailScreen(WorkoutDetailUiState(), {}) }
}

@Preview(showBackground = true)
@Composable
fun EmptyWorkoutDetailPreview() {
    TImerBoxingTheme { WorkoutDetailScreen(WorkoutDetailUiState(isLoading = false), {}) }
}

@Preview(showBackground = true)
@Composable
fun ErrorWorkoutDetailPreview() {
    TImerBoxingTheme {
        WorkoutDetailScreen(WorkoutDetailUiState(isLoading = false, error = "Could not load workout."), {})
    }
}
