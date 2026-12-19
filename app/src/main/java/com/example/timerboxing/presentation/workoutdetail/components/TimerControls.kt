package com.example.timerboxing.presentation.workoutdetail.components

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
    onNext: () -> Unit
) {
    val buttonColor = Color(0xFFCCCCCC)
    val buttonColors = IconButtonDefaults.filledIconButtonColors(
        containerColor = buttonColor,
        contentColor = Color(0xFF454545),
    )
    val playOffset by animateDpAsState(
        targetValue = if (isPaused) (-48).dp else 0.dp,
        animationSpec = tween(ControlAnimationDurationMillis),
        label = "Play button position",
    )
    Box(modifier = Modifier.fillMaxWidth()) {
        val playInteraction = remember { MutableInteractionSource() }
        val isPlayPressed by playInteraction.collectIsPressedAsState()
        FilledIconButton(
            onClick = onPlayPause,
            interactionSource = playInteraction,
            modifier = Modifier.align(Alignment.Center).offset(x = playOffset)
                .size(80.dp).timerPressHalo(isPlayPressed),
            shape = CircleShape,
            colors = buttonColors,
        ) {
            Icon(
                painterResource(if (isRunning) R.drawable.ic_pause else R.drawable.ic_play),
                contentDescription = when {
                    isRunning -> "Pause workout"
                    isFinished -> "Restart workout"
                    isPaused -> "Resume workout"
                    else -> "Start workout"
                },
                modifier = Modifier.size(28.dp),
            )
        }
        AnimatedVisibility(
            visible = isPaused,
            modifier = Modifier.align(Alignment.Center).offset(x = 48.dp),
            enter = fadeIn(tween(ControlAnimationDurationMillis)) + scaleIn(tween(ControlAnimationDurationMillis), initialScale = 0.85f),
            exit = fadeOut(tween(ControlAnimationDurationMillis)) + scaleOut(tween(ControlAnimationDurationMillis), targetScale = 0.85f),
        ) {
            val stopInteraction = remember { MutableInteractionSource() }
            val isStopPressed by stopInteraction.collectIsPressedAsState()
            FilledIconButton(
                onClick = onStop,
                enabled = isPaused,
                interactionSource = stopInteraction,
                modifier = Modifier.size(80.dp).timerPressHalo(isStopPressed),
                shape = CircleShape,
                colors = buttonColors,
            ) {
                Icon(
                    painterResource(R.drawable.ic_stop),
                    contentDescription = "Stop and reset workout",
                    modifier = Modifier.size(28.dp),
                )
            }
        }
        if (isRunning || isPaused) {
            Box(
                modifier = Modifier.align(Alignment.CenterEnd).size(48.dp).clickable(
                    interactionSource = null,
                    indication = ripple(bounded = true, color = Color.White),
                    role = Role.Button,
                    onClick = onNext,
                ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(R.drawable.ic_next),
                    contentDescription = "Skip to next phase",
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
