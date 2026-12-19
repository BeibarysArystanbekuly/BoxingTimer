package com.example.timerboxing.presentation.workoutlist

import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.painterResource
import com.example.timerboxing.R
import com.example.timerboxing.domain.model.Workout
import androidx.compose.ui.tooling.preview.Preview
import com.example.timerboxing.presentation.components.previewWorkouts
import com.example.timerboxing.presentation.UiState
import com.example.timerboxing.presentation.workoutlist.components.WorkoutCard
import com.example.timerboxing.ui.theme.Spacing
import com.example.timerboxing.ui.theme.TImerBoxingTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutListScreen(
    uiState: WorkoutListUiState,
    onWorkoutClick: (Int) -> Unit = {},
    onSearchChange: (String) -> Unit = {},
    onSortChange: (WorkoutSortOrder) -> Unit = {},
    onRetry: () -> Unit = {},
    onOpenCreate: () -> Unit = {},
    onDismissCreate: () -> Unit = {},
    onNewWorkoutNameChange: (String) -> Unit = {},
    onCreateWorkout: () -> Unit = {},
    onRequestDelete: ((Int) -> Unit)? = null,
    onDismissDelete: () -> Unit = {},
    onDeleteWorkout: () -> Unit = {},
    onRequestRename: ((Int) -> Unit)? = null,
    onDismissRename: () -> Unit = {},
    onRenameNameChange: (String) -> Unit = {},
    onRenameWorkout: () -> Unit = {},
) {
    var workoutOptions by remember { mutableStateOf<Workout?>(null) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    Scaffold(
        topBar = {
            TopAppBar(title = { Text(stringResource(R.string.workouts)) })
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onOpenCreate,
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
                modifier = stringResource(R.string.create_workout).let { label -> Modifier.semantics { contentDescription = label } },
            ) {
                Text("+", fontSize = 32.sp)
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(start = Spacing.large, top = Spacing.large,
                end = Spacing.large, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(Spacing.large)
        ) {
            item {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchChange,
                    label = { Text(stringResource(R.string.search_workouts)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Box {
                    TextButton(onClick = { sortMenuExpanded = true }) {
                        Icon(painterResource(R.drawable.ic_sort), contentDescription = null)
                        Text(stringResource(R.string.sort), modifier = Modifier.padding(start = Spacing.medium))
                    }
                    DropdownMenu(expanded = sortMenuExpanded, onDismissRequest = { sortMenuExpanded = false }) {
                        WorkoutSortOrder.entries.forEach { order ->
                            DropdownMenuItem(
                                text = { Text(when (order) {
                                    WorkoutSortOrder.DEFAULT -> stringResource(R.string.sort_default)
                                    WorkoutSortOrder.NAME -> stringResource(R.string.by_name)
                                    WorkoutSortOrder.TIME -> stringResource(R.string.by_time)
                                }) },
                                leadingIcon = {
                                    RadioButton(selected = uiState.sortOrder == order, onClick = null)
                                },
                                onClick = {
                                    onSortChange(order)
                                    sortMenuExpanded = false
                                },
                            )
                        }
                    }
                }
            }
            when (val content = uiState.content) {
                UiState.Loading -> item { CircularProgressIndicator() }
                is UiState.Error -> item {
                    Text(content.message, color = MaterialTheme.colorScheme.error)
                    Button(onClick = onRetry) { Text(stringResource(R.string.retry)) }
                }
                is UiState.Success -> {
                    if (content.items.isEmpty()) {
                        item {
                            com.example.timerboxing.presentation.components.EmptyState(
                                icon = R.drawable.ic_workouts,
                                message = stringResource(R.string.no_workouts_match_your_search)
                            )
                        }
                    }
                    items(content.items, key = { it.id }) { workout ->
                        WorkoutCard(
                            workout,
                            onClick = { onWorkoutClick(workout.id) },
                            onLongClick = if (onRequestRename != null && onRequestDelete != null) {
                                { workoutOptions = workout }
                            } else null,
                        )
                    }
                }
            }
        }
    }
    workoutOptions?.let { workout ->
        AlertDialog(
            onDismissRequest = { workoutOptions = null },
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(workout.name, style = MaterialTheme.typography.titleLarge)
                    Text(stringResource(R.string.choose_an_action), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(Spacing.small),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = {
                            workoutOptions = null
                            onRequestRename?.invoke(workout.id)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.rename_workout))
                    }
                    OutlinedButton(
                        onClick = {
                            workoutOptions = null
                            onRequestDelete?.invoke(workout.id)
                        },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.delete_workout))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { workoutOptions = null }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (uiState.workoutToRename != null) {
        AlertDialog(
            onDismissRequest = onDismissRename,
            title = { Text(stringResource(R.string.rename_workout)) },
            text = {
                OutlinedTextField(
                    value = uiState.renameName,
                    onValueChange = onRenameNameChange,
                    label = { Text(stringResource(R.string.workout_name)) },
                    singleLine = true,
                    enabled = !uiState.isRenaming,
                    isError = uiState.renameError != null,
                    supportingText = uiState.renameError?.let { message -> { Text(message) } },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = onRenameWorkout,
                    enabled = !uiState.isRenaming && uiState.renameName.isNotBlank(),
                ) { Text(if (uiState.isRenaming) stringResource(R.string.renaming) else stringResource(R.string.rename)) }
            },
            dismissButton = {
                TextButton(onClick = onDismissRename, enabled = !uiState.isRenaming) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    uiState.workoutToDelete?.let { workout ->
        AlertDialog(
            onDismissRequest = onDismissDelete,
            title = { Text(stringResource(R.string.delete_workout_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
                    Text(stringResource(R.string.delete_workout_confirmation, workout.name))
                    uiState.deleteError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                TextButton(onClick = onDeleteWorkout, enabled = !uiState.isDeleting) {
                    Text(if (uiState.isDeleting) stringResource(R.string.deleting) else stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDelete, enabled = !uiState.isDeleting) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (uiState.isCreateDialogOpen) {
        AlertDialog(
            onDismissRequest = onDismissCreate,
            title = { Text(stringResource(R.string.profile_name)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
                    OutlinedTextField(
                        value = uiState.newWorkoutName,
                        onValueChange = onNewWorkoutNameChange,
                        label = { Text(stringResource(R.string.input_new_profile_name)) },
                        singleLine = true,
                        enabled = !uiState.isCreating,
                        isError = uiState.createError != null,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    uiState.createError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Button(
                        onClick = onCreateWorkout,
                        enabled = !uiState.isCreating && uiState.newWorkoutName.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary,
                        ),
                    ) {
                        Text(if (uiState.isCreating) stringResource(R.string.creating) else stringResource(R.string.create))
                    }
                }
            },
        )
    }
}

@Preview(showBackground = true)
@Composable
fun WorkoutListPreview() {
    TImerBoxingTheme(dynamicColor = false) { WorkoutListScreen(WorkoutListUiState(content = UiState.Success(previewWorkouts()))) }
}

@Preview(showBackground = true)
@Composable
fun WorkoutListDarkPreview() {
    TImerBoxingTheme(dynamicColor = false) { WorkoutListScreen(WorkoutListUiState(content = UiState.Success(previewWorkouts()))) }
}

@Preview(showBackground = true)
@Composable
fun EmptyWorkoutListPreview() {
    TImerBoxingTheme(dynamicColor = false) { WorkoutListScreen(WorkoutListUiState(content = UiState.Success(emptyList()))) }
}

@Preview(showBackground = true)
@Composable
fun LoadingWorkoutListPreview() {
    TImerBoxingTheme { WorkoutListScreen(WorkoutListUiState()) }
}

@Preview(showBackground = true)
@Composable
fun ErrorWorkoutListPreview() {
    TImerBoxingTheme { WorkoutListScreen(WorkoutListUiState(content = UiState.Error(stringResource(R.string.could_not_load_workouts)))) }
}
