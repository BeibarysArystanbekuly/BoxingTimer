package com.example.timerboxing.presentation.workoutdetail

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
    onOpenNotificationSettings: () -> Unit = {}
) {
    val workout = uiState.workout
    val isFinished = uiState.phase == WorkoutPhase.FINISHED
    val isRunning = uiState.isRunning
    val hasStarted = uiState.phase != WorkoutPhase.READY
    val isRoundWarning = uiState.phase == WorkoutPhase.WORK && workout != null &&
        workout.roundWarningSeconds > 0 && uiState.remainingSeconds <= workout.roundWarningSeconds
    val backgroundColor = when {
        workout == null || uiState.isLoading || uiState.error != null -> MaterialTheme.colorScheme.background
        isRoundWarning -> Color(0xFFFFD600)
        uiState.phase == WorkoutPhase.WORK -> Color(0xFF2E7D32)
        uiState.phase == WorkoutPhase.REST -> Color(0xFFB71C1C)
        else -> MaterialTheme.colorScheme.background
    }
    val foregroundColor = if (isRoundWarning) Color.Black else MaterialTheme.colorScheme.onBackground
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            workout?.name ?: when {
                                uiState.isLoading -> "Loading workout"
                                uiState.error != null -> "Could not load workout"
                                else -> "Workout not found"
                            },
                            style = TextStyle(
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = foregroundColor
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            painter = painterResource(R.drawable.ic_dropdown),
                            contentDescription = "Select workout",
                            modifier = Modifier.size(28.dp),
                            tint = foregroundColor
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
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
                        MetricBadge("WORK", formatDuration(workout.workSeconds), Modifier.weight(1f))
                        MetricBadge("REST", formatDuration(workout.restSeconds), Modifier.weight(1f))
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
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
                IconButton(
                    onClick = onSettings,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(Spacing.medium)
                ) {
                    Icon(
                        painterResource(R.drawable.ic_settings),
                        contentDescription = "Workout settings",
                        modifier = Modifier.size(36.dp),
                        tint = foregroundColor
                    )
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
