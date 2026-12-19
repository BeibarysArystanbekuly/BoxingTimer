package com.example.timerboxing.presentation.exerciselist

import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.text.font.FontWeight
import com.example.timerboxing.presentation.components.SectionCard
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import com.example.timerboxing.R
import com.example.timerboxing.domain.model.Exercise
import com.example.timerboxing.presentation.UiState
import com.example.timerboxing.ui.theme.Spacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseListScreen(
    state: UiState<Exercise>,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    onExerciseClick: (Exercise) -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    onSavedExercises: (() -> Unit)? = null,
    title: String = stringResource(R.string.exercises),
    emptyMessage: String = stringResource(R.string.no_exercises_available),
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                actions = {
                    if (onSavedExercises != null) {
                        IconButton(onClick = onSavedExercises) {
                            Icon(painterResource(R.drawable.ic_bookmark), contentDescription = stringResource(R.string.saved_exercises))
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_back), contentDescription = stringResource(R.string.back))
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentAlignment = Alignment.Center
        ) {
            when (state) {
                UiState.Loading -> CircularProgressIndicator()
                is UiState.Success -> {
                    if (state.items.isEmpty()) {
                        com.example.timerboxing.presentation.components.EmptyState(
                            icon = R.drawable.ic_workouts,
                            message = emptyMessage
                        )
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(Spacing.large),
                            verticalArrangement = Arrangement.spacedBy(Spacing.medium)
                        ) {
                            items(state.items, key = { it.id }) { exercise ->
                                ExerciseCard(exercise) { onExerciseClick(exercise) }
                            }
                        }
                    }
                }
                is UiState.Error -> {
                    Column(
                        modifier = Modifier.padding(Spacing.large),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Spacing.medium)
                    ) {
                        Text(state.message, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                        Button(onClick = onRetry) { Text(stringResource(R.string.retry)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExerciseCard(exercise: Exercise, onClick: () -> Unit) {
    SectionCard(modifier = Modifier.clickable(onClickLabel = stringResource(R.string.view_exercise), onClick = onClick)) {
        Text(exercise.name.ifBlank { stringResource(R.string.exercise_name_unavailable) }, style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold)
        Text(exercise.category, color = MaterialTheme.colorScheme.primary)
        Text(exercise.equipment.joinToString().ifBlank { stringResource(R.string.equipment_not_specified) },
            style = MaterialTheme.typography.bodyMedium)
        Text(stringResource(R.string.view_instructions_and_tips), style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary)
    }
}
