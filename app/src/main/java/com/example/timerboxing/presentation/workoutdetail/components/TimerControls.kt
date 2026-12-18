package com.example.timerboxing.presentation.workoutdetail.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.draw.shadow
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.timerboxing.R
import com.example.timerboxing.ui.theme.Spacing
import com.example.timerboxing.ui.theme.TImerBoxingTheme
import com.example.timerboxing.ui.theme.WorkoutBlue
import com.example.timerboxing.ui.theme.OnWorkoutBlue
import com.example.timerboxing.ui.theme.WorkoutBlueContainer
import com.example.timerboxing.ui.theme.OnWorkoutBlueContainer

@Composable
fun TimerControls(
    isRunning: Boolean,
    isPaused: Boolean,
    isFinished: Boolean,
    onPlayPause: () -> Unit,
    onStop: () -> Unit,
    onNext: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium)
    ) {
        if (isRunning || isPaused) {
            FilledTonalIconButton(
                onClick = onNext, modifier = Modifier.size(48.dp), shape = CircleShape,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = WorkoutBlueContainer,
                    contentColor = OnWorkoutBlueContainer,
                ),
            ) {
                Icon(
                    painterResource(R.drawable.ic_next),
                    contentDescription = "Skip to next round or rest",
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        FilledIconButton(
            onClick = onPlayPause,
            modifier = Modifier.size(96.dp).shadow(4.dp, CircleShape),
            shape = CircleShape,
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = WorkoutBlue,
                contentColor = OnWorkoutBlue,
            ),
        ) {
            Icon(
                painterResource(if (isRunning) R.drawable.ic_pause else R.drawable.ic_play),
                contentDescription = when {
                    isRunning -> "Pause workout"
                    isFinished -> "Restart workout"
                    isPaused -> "Resume workout"
                    else -> "Start workout"
                },
                modifier = Modifier.size(48.dp)
            )
        }
        if (isPaused) {
            FilledTonalIconButton(
                onClick = onStop,
                modifier = Modifier.size(64.dp),
                shape = CircleShape,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                )
            ) {
                Icon(
                    painterResource(R.drawable.ic_stop),
                    contentDescription = "Stop and reset workout",
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PausedTimerControlsPreview() {
    TImerBoxingTheme(dynamicColor = false) {
        TimerControls(false, true, false, {}, {}, {})
    }
}

@Preview(showBackground = true)
@Composable
fun RunningTimerControlsPreview() {
    TImerBoxingTheme(dynamicColor = false) {
        TimerControls(true, false, false, {}, {}, {})
    }
}
