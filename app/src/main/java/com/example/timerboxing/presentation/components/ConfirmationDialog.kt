package com.example.timerboxing.presentation.components

import androidx.compose.ui.res.stringResource
import com.example.timerboxing.R
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

@Composable
internal fun rememberConfirmation(
    question: String,
    required: Boolean = true,
    onConfirm: () -> Unit,
): () -> Unit {
    var showDialog by rememberSaveable { mutableStateOf(false) }
    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(question) },
            confirmButton = {
                TextButton(onClick = {
                    showDialog = false
                    onConfirm()
                }) { Text(stringResource(R.string.yes)) }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) { Text(stringResource(R.string.no)) }
            },
        )
    }
    return { if (required) showDialog = true else onConfirm() }
}
