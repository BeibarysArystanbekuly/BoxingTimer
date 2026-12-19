package com.example.timerboxing.presentation.workoutdetail

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.ui.semantics.stateDescription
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
import com.example.timerboxing.presentation.components.previewWorkouts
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
    val isPaused = uiState.hasActiveSession && !isRunning
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val phaseLabel = when (uiState.phase) {
        WorkoutPhase.READY -> stringResource(R.string.ready)
        WorkoutPhase.PREPARATION -> stringResource(R.string.preparation)
        WorkoutPhase.WORK -> stringResource(R.string.work_uppercase)
        WorkoutPhase.REST -> stringResource(R.string.rest_uppercase)
        WorkoutPhase.FINISHED -> stringResource(R.string.finished)
    }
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
    val openWorkoutSettings: () -> Unit = {
        if (settingsLocked) settingsNotice++ else onSettings()
    }
    val pressColor = if (isRoundWarning || foregroundColor == Color.Black) Color.Black else Color.White
    CompositionLocalProvider(
        LocalRippleConfiguration provides RippleConfiguration(
            color = pressColor,
            rippleAlpha = RippleAlpha(draggedAlpha = 0.16f, focusedAlpha = 0.12f,
                hoveredAlpha = 0.08f, pressedAlpha = 0.24f),
        ),
    ) {
        if (isLandscape && workout != null && !uiState.isLoading && uiState.error == null) {
            LandscapeWorkoutTimer(
                workout = workout,
                uiState = uiState,
                phaseLabel = phaseLabel,
                backgroundColor = backgroundColor,
                foregroundColor = when {
                    isRoundWarning -> Color.Black
                    phaseColorsActive -> Color.White
                    else -> foregroundColor
                },
                workouts = if (settingsLocked) emptyList() else workouts,
                onWorkoutSelected = onWorkoutSelected,
                onBack = onBack,
                onSettings = openWorkoutSettings,
                showSettingsNotice = settingsNotice > 0,
                onPlayPause = onPlayPause,
                onStop = onStop,
                onNext = onNext,
                notificationSettings = onOpenNotificationSettings.takeIf { isNotificationPermissionDenied },
            )
            return@CompositionLocalProvider
        }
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
                                uiState.isLoading -> stringResource(R.string.loading_workout)
                                uiState.error != null -> stringResource(R.string.could_not_load_workout)
                                else -> stringResource(R.string.workout_not_found)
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
                                contentDescription = stringResource(R.string.back_to_workouts),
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
                        Button(onClick = onRetry) { Text(stringResource(R.string.retry)) }
                    } else if (workout == null) {
                        Text(stringResource(R.string.this_workout_is_unavailable_go_back_and))
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MetricBadge(
                                stringResource(R.string.work_uppercase),
                                formatDuration(workout.workSeconds),
                                Modifier.weight(1f),
                                containerColor = metricBackground,
                                contentColor = if (phaseColorsActive) Color.White else colors.onSurface,
                                labelColor = if (phaseColorsActive) Color.White else colors.onSurfaceVariant,
                            )
                            MetricBadge(
                                stringResource(R.string.rest_uppercase),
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
                            Text(
                                if (isPaused) stringResource(R.string.timer_paused, phaseLabel) else phaseLabel,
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
                            stringResource(R.string.timer_round, uiState.currentRound, workout.rounds),
                            style = TextStyle(
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Bold,
                                color = foregroundColor
                            )
                        )

                        Spacer(modifier = Modifier.height(32.dp))

                        TimerControls(
                            isRunning = isRunning,
                            isPaused = isPaused,
                            isFinished = isFinished,
                            onPlayPause = onPlayPause,
                            onStop = onStop,
                            onNext = onNext
                        )

                        if (isNotificationPermissionDenied) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                stringResource(R.string.notifications_are_off_the_workout_continues_without),
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                            Button(onClick = onOpenNotificationSettings) {
                                Text(stringResource(R.string.open_notification_settings))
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
                        WorkoutSettingsButton(openWorkoutSettings, foregroundColor)
                        if (settingsNotice > 0) {
                            WorkoutSettingsNotice(Modifier.weight(1f, fill = false))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LandscapeWorkoutTimer(
    workout: Workout,
    uiState: WorkoutDetailUiState,
    phaseLabel: String,
    backgroundColor: Color,
    foregroundColor: Color,
    workouts: List<Workout>,
    onWorkoutSelected: (Int) -> Unit,
    onBack: () -> Unit,
    onSettings: () -> Unit,
    showSettingsNotice: Boolean,
    onPlayPause: () -> Unit,
    onStop: () -> Unit,
    onNext: () -> Unit,
    notificationSettings: (() -> Unit)?,
) {
    val isPaused = uiState.hasActiveSession && !uiState.isRunning
    val phaseDescription = if (isPaused) stringResource(R.string.timer_paused, phaseLabel) else phaseLabel
    Surface(color = backgroundColor, contentColor = foregroundColor) {
        BoxWithConstraints(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 4.dp),
        ) {
            val buttonSize = minOf(maxHeight * 0.24f, (maxWidth / 2 - 120.dp) / 2)
                .coerceIn(48.dp, 104.dp)
            Column(Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack, enabled = !uiState.hasActiveSession) {
                        Icon(painterResource(R.drawable.ic_back), contentDescription = stringResource(R.string.back_to_workouts))
                    }
                    LandscapeTimerMetric(stringResource(R.string.work), workout.workSeconds, Modifier.weight(1f))
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        WorkoutPicker(workout.name, workout.id, workouts, onWorkoutSelected, foregroundColor)
                    }
                    LandscapeTimerMetric(stringResource(R.string.rest), workout.restSeconds, Modifier.weight(1f))
                    if (notificationSettings != null) {
                        IconButton(onClick = notificationSettings) {
                            Icon(
                                painterResource(R.drawable.ic_notification),
                                contentDescription = stringResource(R.string.notifications_are_off_open_notification_settings),
                            )
                        }
                    } else {
                        Spacer(Modifier.size(48.dp))
                    }
                }

                Column(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            formatDuration(uiState.remainingSeconds),
                            modifier = Modifier.fillMaxWidth(0.8f)
                                .semantics { stateDescription = phaseDescription },
                            style = TextStyle(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum",
                                textAlign = TextAlign.Center,
                            ),
                            maxLines = 1,
                            softWrap = false,
                            autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = 420.sp),
                        )
                    }
                    if (uiState.phase == WorkoutPhase.PREPARATION || uiState.phase == WorkoutPhase.FINISHED) {
                        Text(phaseDescription, style = MaterialTheme.typography.labelLarge)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(R.string.timer_round, uiState.currentRound, workout.rounds),
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                            .height(buttonSize).wrapContentHeight(),
                        style = TextStyle(fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
                        maxLines = 1,
                        autoSize = TextAutoSize.StepBased(
                            minFontSize = 12.sp,
                            maxFontSize = (buttonSize.value * 0.55f).sp,
                        ),
                    )
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        TimerControls(
                            isRunning = uiState.isRunning,
                            isPaused = isPaused,
                            isFinished = uiState.phase == WorkoutPhase.FINISHED,
                            onPlayPause = onPlayPause,
                            onStop = onStop,
                            onNext = onNext,
                            modifier = Modifier.weight(1f),
                            landscapeButtonSize = buttonSize,
                        )
                        WorkoutSettingsButton(onSettings, foregroundColor)
                    }
                }
            }
            if (showSettingsNotice) {
                WorkoutSettingsNotice(
                    Modifier.align(Alignment.BottomEnd).padding(bottom = buttonSize + 8.dp)
                        .widthIn(max = 320.dp),
                )
            }
        }
    }
}

@Composable
private fun LandscapeTimerMetric(label: String, seconds: Int, modifier: Modifier) {
    Text(
        stringResource(R.string.timer_metric, label, formatDuration(seconds)),
        modifier = modifier,
        style = MaterialTheme.typography.titleLarge.copy(
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        ),
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = 22.sp),
    )
}

@Composable
private fun WorkoutSettingsButton(onClick: () -> Unit, contentColor: Color) {
    IconButton(onClick = onClick) {
        Icon(
            painterResource(R.drawable.ic_settings),
            contentDescription = stringResource(R.string.workout_settings),
            modifier = Modifier.size(36.dp),
            tint = contentColor,
        )
    }
}

@Composable
private fun WorkoutSettingsNotice(modifier: Modifier) {
    Surface(
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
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
                    onClickLabel = stringResource(R.string.choose_workout),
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
                                stringResource(R.string.workout_summary, workout.rounds, formatDuration(workout.workSeconds), formatDuration(workout.restSeconds)),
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
        WorkoutDetailScreen(WorkoutDetailUiState(workout = previewWorkouts().first(),
            remainingSeconds = previewWorkouts().first().workSeconds, isLoading = false), onBack = {})
    }
}

@Preview(showBackground = true)
@Composable
fun WorkoutDetailDarkPreview() {
    TImerBoxingTheme(dynamicColor = false) {
        WorkoutDetailScreen(WorkoutDetailUiState(workout = previewWorkouts().first(),
            remainingSeconds = previewWorkouts().first().workSeconds, isLoading = false), onBack = {})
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
        WorkoutDetailScreen(WorkoutDetailUiState(isLoading = false, error = stringResource(R.string.could_not_load_workout_error)), {})
    }
}
