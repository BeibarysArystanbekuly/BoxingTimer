package com.example.timerboxing.presentation.workoutdetail.components

import androidx.compose.ui.res.stringResource
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.timerboxing.R
import com.example.timerboxing.ui.theme.TImerBoxingTheme

private const val ControlAnimationDurationMillis = 260

@Composable
fun TimerControls(
    isRunning: Boolean,
    isPaused: Boolean,
    isFinished: Boolean,
    onPlayPause: () -> Unit,
    onStop: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
    landscapeButtonSize: Dp? = null,
) {
    val buttonColor = Color(0xFFCCCCCC)
    val buttonColors = IconButtonDefaults.filledIconButtonColors(
        containerColor = buttonColor,
        contentColor = Color(0xFF454545),
    )
    val buttonSize = landscapeButtonSize ?: 80.dp
    val iconSize = if (landscapeButtonSize != null) buttonSize * 0.38f else 28.dp
    val playPosition = when {
        landscapeButtonSize == null -> if (isPaused) (-48).dp else 0.dp
        isPaused -> -(buttonSize / 2 + 36.dp)
        isRunning -> (-30).dp
        else -> 0.dp
    }
    val stopPosition = if (landscapeButtonSize != null) buttonSize / 2 - 24.dp else 48.dp
    val nextPosition by animateDpAsState(
        targetValue = if (isPaused) buttonSize + 12.dp else buttonSize / 2 + 6.dp,
        animationSpec = tween(ControlAnimationDurationMillis),
        label = "Skip button position",
    )
    val playOffset by animateDpAsState(
        targetValue = playPosition,
        animationSpec = tween(ControlAnimationDurationMillis),
        label = "Play button position",
    )
    Box(modifier = modifier.fillMaxWidth()) {
        val playInteraction = remember { MutableInteractionSource() }
        val isPlayPressed by playInteraction.collectIsPressedAsState()
        FilledIconButton(
            onClick = onPlayPause,
            interactionSource = playInteraction,
            modifier = Modifier.align(Alignment.Center).offset(x = playOffset)
                .size(buttonSize).timerPressHalo(isPlayPressed),
            shape = CircleShape,
            colors = buttonColors,
        ) {
            Icon(
                painterResource(if (isRunning) R.drawable.ic_pause else R.drawable.ic_play),
                contentDescription = when {
                    isRunning -> stringResource(R.string.pause_workout)
                    isFinished -> stringResource(R.string.restart_workout)
                    isPaused -> stringResource(R.string.resume_workout)
                    else -> stringResource(R.string.start_workout)
                },
                modifier = Modifier.size(iconSize),
            )
        }
        AnimatedVisibility(
            visible = isPaused,
            modifier = Modifier.align(Alignment.Center).offset(x = stopPosition),
            enter = fadeIn(tween(ControlAnimationDurationMillis)) + scaleIn(tween(ControlAnimationDurationMillis), initialScale = 0.85f),
            exit = fadeOut(tween(ControlAnimationDurationMillis)) + scaleOut(tween(ControlAnimationDurationMillis), targetScale = 0.85f),
        ) {
            val stopInteraction = remember { MutableInteractionSource() }
            val isStopPressed by stopInteraction.collectIsPressedAsState()
            FilledIconButton(
                onClick = onStop,
                enabled = isPaused,
                interactionSource = stopInteraction,
                modifier = Modifier.size(buttonSize).timerPressHalo(isStopPressed),
                shape = CircleShape,
                colors = buttonColors,
            ) {
                Icon(
                    painterResource(R.drawable.ic_stop),
                    contentDescription = stringResource(R.string.stop_and_reset_workout),
                    modifier = Modifier.size(iconSize),
                )
            }
        }
        if (isRunning || isPaused) {
            val position = if (landscapeButtonSize != null) {
                Modifier.align(Alignment.Center).offset(x = nextPosition)
            } else {
                Modifier.align(Alignment.CenterEnd)
            }
            Box(
                modifier = position.size(48.dp).clickable(
                    interactionSource = null,
                    indication = ripple(bounded = true, color = Color.White),
                    role = Role.Button,
                    onClick = onNext,
                ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(R.drawable.ic_next),
                    contentDescription = stringResource(R.string.skip_to_next_phase),
                    modifier = Modifier.size(32.dp),
                    tint = buttonColor,
                )
            }
        }
    }
}

private fun Modifier.timerPressHalo(isPressed: Boolean): Modifier = drawBehind {
    if (isPressed) {
        drawCircle(Color.White.copy(alpha = 0.24f), radius = size.minDimension / 2 + 7.dp.toPx())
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
