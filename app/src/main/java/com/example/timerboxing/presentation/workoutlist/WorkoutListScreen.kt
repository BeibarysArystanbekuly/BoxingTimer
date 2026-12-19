package com.example.timerboxing.presentation.workoutlist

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
import com.example.timerboxing.data.remote.workoutPresets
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
            TopAppBar(title = { Text("Workouts") })
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onOpenCreate,
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
                modifier = Modifier.semantics { contentDescription = "Create workout" },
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
                    label = { Text("Search workouts") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Box {
                    TextButton(onClick = { sortMenuExpanded = true }) {
                        Icon(painterResource(R.drawable.ic_sort), contentDescription = null)
                        Text("Sort", modifier = Modifier.padding(start = Spacing.medium))
                    }
                    DropdownMenu(expanded = sortMenuExpanded, onDismissRequest = { sortMenuExpanded = false }) {
                        WorkoutSortOrder.entries.forEach { order ->
                            DropdownMenuItem(
                                text = { Text(when (order) {
                                    WorkoutSortOrder.DEFAULT -> "Default"
                                    WorkoutSortOrder.NAME -> "By name"
                                    WorkoutSortOrder.TIME -> "By time"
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
                    Button(onClick = onRetry) { Text("Retry") }
                }
                is UiState.Success -> {
                    if (content.items.isEmpty()) {
                        item {
                            Text(
                                "No workouts match your search.",
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(vertical = Spacing.extraLarge)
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
                    Text("Choose an action", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                        Text("Rename workout")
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
                        Text("Delete workout")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { workoutOptions = null }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (uiState.workoutToRename != null) {
        AlertDialog(
            onDismissRequest = onDismissRename,
            title = { Text("Rename workout") },
            text = {
                OutlinedTextField(
                    value = uiState.renameName,
                    onValueChange = onRenameNameChange,
                    label = { Text("Workout name") },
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
                ) { Text(if (uiState.isRenaming) "Renaming…" else "Rename") }
            },
            dismissButton = {
                TextButton(onClick = onDismissRename, enabled = !uiState.isRenaming) { Text("Cancel") }
            },
        )
    }

    uiState.workoutToDelete?.let { workout ->
        AlertDialog(
            onDismissRequest = onDismissDelete,
            title = { Text("Delete workout?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
                    Text("Delete \"${workout.name}\"?")
                    uiState.deleteError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                TextButton(onClick = onDeleteWorkout, enabled = !uiState.isDeleting) {
                    Text(if (uiState.isDeleting) "Deleting…" else "Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDelete, enabled = !uiState.isDeleting) {
                    Text("Cancel")
                }
            },
        )
    }

    if (uiState.isCreateDialogOpen) {
        AlertDialog(
            onDismissRequest = onDismissCreate,
            title = { Text("Profile name") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
                    OutlinedTextField(
                        value = uiState.newWorkoutName,
                        onValueChange = onNewWorkoutNameChange,
                        label = { Text("Input new profile name") },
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
                        Text(if (uiState.isCreating) "Creating…" else "Create!")
                    }
                }
            },
        )
    }
}

@Preview(showBackground = true)
@Composable
fun WorkoutListPreview() {
    TImerBoxingTheme(dynamicColor = false) { WorkoutListScreen(WorkoutListUiState(content = UiState.Success(workoutPresets))) }
}

@Preview(showBackground = true)
@Composable
fun WorkoutListDarkPreview() {
    TImerBoxingTheme(dynamicColor = false) { WorkoutListScreen(WorkoutListUiState(content = UiState.Success(workoutPresets))) }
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
    TImerBoxingTheme { WorkoutListScreen(WorkoutListUiState(content = UiState.Error("Could not load workouts."))) }
}
