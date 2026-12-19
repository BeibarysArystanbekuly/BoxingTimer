package com.example.timerboxing.presentation.notes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import com.example.timerboxing.R
import com.example.timerboxing.presentation.UiState
import com.example.timerboxing.presentation.components.EmptyState
import com.example.timerboxing.ui.theme.Spacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesScreen(
    state: NotesUiState,
    onBack: () -> Unit,
    onTitleChange: (String) -> Unit,
    onAdd: () -> Unit,
    onSetDone: (String, Boolean) -> Unit,
    onDelete: (String) -> Unit,
    onRetry: () -> Unit,
) {
    Scaffold(topBar = {
        TopAppBar(title = { Text("Workout notes") }, navigationIcon = {
            TextButton(onClick = onBack) { Text("Back") }
        })
    }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(Spacing.large),
            verticalArrangement = Arrangement.spacedBy(Spacing.small),
        ) {
            item {
                OutlinedTextField(
                    value = state.title,
                    onValueChange = onTitleChange,
                    label = { Text("New note") },
                    enabled = !state.isSaving,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(onClick = onAdd, enabled = !state.isSaving && state.title.isNotBlank()) {
                    Text("Add note")
                }
                if (state.isSaving) Text("Saving changes…")
                state.actionError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
            when (val content = state.content) {
                UiState.Loading -> item { CircularProgressIndicator() }
                is UiState.Error -> item {
                    Text(content.message, color = MaterialTheme.colorScheme.error)
                    Button(onClick = onRetry) { Text("Retry") }
                }
                is UiState.Success -> {
                    if (content.items.isEmpty()) item {
                        EmptyState(
                            icon = R.drawable.ic_workouts,
                            message = "No notes yet. Add your first training goal."
                        )
                    }
                    items(content.items, key = { it.id }) { note ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = note.done,
                                onCheckedChange = { onSetDone(note.id, it) },
                                enabled = !state.isSaving,
                                modifier = Modifier.semantics { contentDescription = "Mark ${note.title} done" },
                            )
                            Text(note.title, modifier = Modifier.weight(1f),
                                textDecoration = if (note.done) TextDecoration.LineThrough else TextDecoration.None)
                            TextButton(onClick = { onDelete(note.id) }, enabled = !state.isSaving,
                                modifier = Modifier.semantics { contentDescription = "Delete ${note.title}" }) {
                                Text("Delete")
                            }
                        }
                    }
                }
            }
        }
    }
}
