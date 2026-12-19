package com.example.timerboxing.presentation.workoutsettings

import androidx.compose.ui.res.stringResource
import android.view.ContextThemeWrapper
import android.view.ViewGroup
import android.widget.NumberPicker
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.timerboxing.ui.theme.Spacing
import com.example.timerboxing.R

@Composable
internal fun DurationPickerDialog(
    title: String,
    initialSeconds: Int,
    range: IntRange,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    val initial = initialSeconds.coerceIn(range)
    var minutes by rememberSaveable { mutableIntStateOf(initial / 60) }
    var seconds by rememberSaveable { mutableIntStateOf(initial % 60) }
    val secondsRange = pickerSecondsRange(minutes, range)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.large),
            ) {
                DurationWheel(
                    label = stringResource(R.string.min), accessibilityLabel = stringResource(R.string.minutes),
                    value = minutes, range = range.first / 60..range.last / 60,
                    modifier = Modifier.weight(1f),
                    onValueChange = { selectedMinutes ->
                        minutes = selectedMinutes
                        seconds = seconds.coerceIn(pickerSecondsRange(selectedMinutes, range))
                    },
                )
                DurationWheel(
                    label = stringResource(R.string.sec), accessibilityLabel = stringResource(R.string.seconds),
                    value = seconds.coerceIn(secondsRange), range = secondsRange,
                    modifier = Modifier.weight(1f),
                    onValueChange = { seconds = it },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(minutes * 60 + seconds.coerceIn(secondsRange)) }) { Text(stringResource(R.string.ok)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun DurationWheel(
    label: String,
    accessibilityLabel: String,
    value: Int,
    range: IntRange,
    modifier: Modifier = Modifier,
    onValueChange: (Int) -> Unit,
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.titleMedium)
        AndroidView(
            modifier = Modifier.fillMaxWidth().height(180.dp),
            factory = { context ->
                val theme = R.style.Theme_TImerBoxing
                NumberPicker(ContextThemeWrapper(context, theme)).apply {
                    descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
                    setFormatter { number -> number.toString().padStart(2, '0') }
                    contentDescription = accessibilityLabel
                }
            },
            update = { picker ->
                if (picker.minValue != range.first || picker.maxValue != range.last) {
                    picker.minValue = 0
                    picker.maxValue = range.last
                    picker.minValue = range.first
                }
                picker.wrapSelectorWheel = false
                if (picker.value != value) picker.value = value
                picker.setOnValueChangedListener { _, _, selected -> onValueChange(selected) }
            },
        )
    }
}
