package com.example.timerboxing.presentation.workoutsettings

import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.text.font.FontWeight
import com.example.timerboxing.presentation.components.SectionCard
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.example.timerboxing.presentation.format.formatDuration
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.timerboxing.R
import com.example.timerboxing.presentation.components.previewWorkouts
import com.example.timerboxing.ui.theme.Spacing
import com.example.timerboxing.ui.theme.TImerBoxingTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutSettingsScreen(
    uiState: WorkoutSettingsUiState,
    onBack: () -> Unit,
    onSave: () -> Unit,
    onFieldChange: (WorkoutSetting, String) -> Unit,
    onRestWarningChange: (Boolean) -> Unit,
    onRetry: () -> Unit
) {
    val draft = uiState.draft
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.workout_settings)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_back), contentDescription = stringResource(R.string.back_to_workout))
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).imePadding()
                .verticalScroll(rememberScrollState()).padding(Spacing.large),
            verticalArrangement = Arrangement.spacedBy(Spacing.large)
        ) {
            if (uiState.isLoading) {
                CircularProgressIndicator()
            } else if (draft == null) {
                Text(uiState.error ?: stringResource(R.string.this_workout_is_unavailable_go_back_and))
                if (uiState.error != null) Button(onClick = onRetry) { Text(stringResource(R.string.retry)) }
            } else {
                Text(draft.workout.name, style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                SectionCard {
                    draft.fields.forEach { field ->
                        val workSeconds = parseDuration(draft.fields.first { it.setting == WorkoutSetting.WORK }.value) ?: 1
                        SettingInputField(
                            field, { onFieldChange(field.setting, it) },
                            uiState.validationErrors[field.setting], !uiState.isSaving,
                            settingRange(field.setting, workSeconds),
                        )
                    }
                }
                SectionCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.large)
                    ) {
                        Text(stringResource(R.string.signal_with_10_seconds_of_rest_remaining),
                            modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                        Switch(checked = draft.restWarning, onCheckedChange = onRestWarningChange,
                            enabled = !uiState.isSaving)
                    }
                    Text(stringResource(R.string.alerts_use_your_device_s_media_volume),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                uiState.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                Button(
                    enabled = uiState.validationErrors.isEmpty() && !uiState.isSaving,
                    onClick = onSave,
                    shape = RoundedCornerShape(16.dp),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text(if (uiState.isSaving) stringResource(R.string.saving) else stringResource(R.string.save_settings)) }
            }
        }
    }
}

@Composable
fun SettingInputField(
    field: SettingField,
    onValueChange: (String) -> Unit,
    error: String?,
    enabled: Boolean = true,
    durationRange: IntRange = 0..3600,
) {
    var showPicker by rememberSaveable(field.setting) { mutableStateOf(false) }
    if (field.isDuration) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
            OutlinedButton(
                onClick = { showPicker = true }, enabled = enabled,
                shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.medium),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
                ) {
                    Text(stringResource(field.label), modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface)
                    Text(field.value, style = MaterialTheme.typography.titleMedium)
                    Icon(painterResource(R.drawable.ic_dropdown), contentDescription = null)
                }
            }
            error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
        }
        if (showPicker && enabled) {
            DurationPickerDialog(
                title = stringResource(field.label),
                initialSeconds = parseDuration(field.value) ?: durationRange.first,
                range = durationRange,
                onDismiss = { showPicker = false },
                onConfirm = { seconds ->
                    onValueChange(formatDuration(seconds))
                    showPicker = false
                },
            )
        }
        return
    }
    OutlinedTextField(
        value = field.value,
        onValueChange = onValueChange,
        enabled = enabled,
        label = { Text(stringResource(field.label)) },
        shape = RoundedCornerShape(12.dp),
        singleLine = true,
        isError = error != null,
        keyboardOptions = KeyboardOptions(keyboardType = if (field.isDuration) KeyboardType.Ascii else KeyboardType.Number),
        supportingText = { Text(error ?: if (field.isDuration) stringResource(R.string.mm_ss_minutes_seconds) else stringResource(R.string.rounds_range_hint)) },
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun SettingsPreview(state: WorkoutSettingsUiState) {
    TImerBoxingTheme(dynamicColor = false) { WorkoutSettingsScreen(state, {}, {}, { _, _ -> }, {}, {}) }
}

@Preview(showBackground = true)
@Composable
fun WorkoutSettingsPreview() = SettingsPreview(WorkoutSettingsUiState(draft = settingsDraft(previewWorkouts().first()), isLoading = false))

@Preview(showBackground = true)
@Composable
fun LoadingSettingsPreview() = SettingsPreview(WorkoutSettingsUiState())

@Preview(showBackground = true)
@Composable
fun EmptySettingsPreview() = SettingsPreview(WorkoutSettingsUiState(isLoading = false))

@Preview(showBackground = true)
@Composable
fun ErrorSettingsPreview() = SettingsPreview(WorkoutSettingsUiState(isLoading = false, error = stringResource(R.string.could_not_load_settings)))
