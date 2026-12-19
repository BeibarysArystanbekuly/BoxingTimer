package com.example.timerboxing.presentation.workoutlist.components

import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.foundation.combinedClickable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.timerboxing.R
import com.example.timerboxing.presentation.components.previewWorkouts
import com.example.timerboxing.domain.model.Workout
import com.example.timerboxing.presentation.format.formatDuration
import com.example.timerboxing.ui.theme.Spacing
import com.example.timerboxing.ui.theme.TImerBoxingTheme
import com.example.timerboxing.ui.theme.WorkoutBlue
import com.example.timerboxing.ui.theme.WorkoutBlueContainer
import com.example.timerboxing.ui.theme.OnWorkoutBlueContainer

@Composable
fun WorkoutCard(
    workout: Workout,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit = {},
) {
    Card(
        modifier = modifier.fillMaxWidth().combinedClickable(
            onClick = onClick,
            onLongClick = onLongClick,
            onLongClickLabel = stringResource(R.string.workout_options),
        ),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
    ) {
        Column(
            modifier = Modifier.padding(Spacing.large),
            verticalArrangement = Arrangement.spacedBy(Spacing.large),
        ) {
            // Header Row: Workout Title, Total Duration & Play Action
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = workout.name,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.workout_total, formatDuration(workout.totalSeconds)),
                        style = MaterialTheme.typography.labelMedium,
                        color = WorkoutBlue,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = WorkoutBlueContainer,
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(R.drawable.ic_play),
                            contentDescription = stringResource(R.string.start_workout_card),
                            tint = OnWorkoutBlueContainer,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            // Stat Blocks: Rounds, Work, Rest
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
            ) {
                StatBadge(
                    label = stringResource(R.string.rounds),
                    value = workout.rounds.toString(),
                    modifier = Modifier.weight(1f),
                )
                StatBadge(
                    label = stringResource(R.string.work_uppercase),
                    value = formatDuration(workout.workSeconds),
                    modifier = Modifier.weight(1f),
                )
                StatBadge(
                    label = stringResource(R.string.rest_uppercase),
                    value = formatDuration(workout.restSeconds),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun StatBadge(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f),
    ) {
        Column(
            modifier = Modifier.padding(vertical = Spacing.medium, horizontal = Spacing.small),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    letterSpacing = 0.8.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun WorkoutCardLightPreview() {
    TImerBoxingTheme(dynamicColor = false) {
        Box(modifier = Modifier.padding(16.dp)) {
            WorkoutCard(workout = previewWorkouts().first())
        }
    }
}

@Preview(showBackground = true)
@Composable
fun WorkoutCardDarkPreview() {
    TImerBoxingTheme(dynamicColor = false) {
        Box(modifier = Modifier.padding(16.dp)) {
            WorkoutCard(workout = previewWorkouts().first())
        }
    }
}
