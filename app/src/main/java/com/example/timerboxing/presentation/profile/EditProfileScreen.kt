package com.example.timerboxing.presentation.profile

import androidx.compose.ui.res.stringResource
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import com.example.timerboxing.presentation.components.rememberConfirmation
import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.timerboxing.presentation.components.SectionCard
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.painterResource
import com.example.timerboxing.R
import com.example.timerboxing.ui.theme.Spacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileScreen(
    state: ProfileUiState,
    photo: ImageBitmap?,
    onSaveName: (String) -> Unit,
    onChoosePhoto: () -> Unit,
    onChangeEmail: (String, String) -> Unit,
    onChangePassword: (String, String, String) -> Unit,
    onClearFeedback: () -> Unit,
    onRefresh: () -> Unit,
    onBack: () -> Unit,
) {
    var name by remember(state.profile.name) { mutableStateOf(state.profile.name) }
    val hasChanges = name.trim() != state.profile.name
    val requestBack = rememberConfirmation(stringResource(R.string.discard_your_unsaved_profile_changes), hasChanges, onBack)
    BackHandler(enabled = hasChanges) { requestBack() }
    var editor by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(state.completedChanges) { editor = null }
    if (editor != null) {
        AccountEditDialog(
            isEmail = editor == "email",
            state = state,
            onDismiss = { editor = null; onClearFeedback() },
            onChangeEmail = onChangeEmail,
            onChangePassword = onChangePassword,
        )
    }
    Scaffold(topBar = {
        TopAppBar(title = { Text(stringResource(R.string.edit_profile)) }, navigationIcon = {
            IconButton(onClick = requestBack) {
                Icon(painterResource(R.drawable.ic_back), contentDescription = stringResource(R.string.back_to_profile))
            }
        })
    }) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(Spacing.large),
            verticalArrangement = Arrangement.spacedBy(Spacing.large),
        ) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.medium),
                ) {
                    if (photo != null) {
                        Image(photo, contentDescription = stringResource(R.string.profile_photo), contentScale = ContentScale.Crop,
                            modifier = Modifier.size(96.dp).clip(CircleShape))
                    } else {
                        Icon(painterResource(R.drawable.ic_profile), contentDescription = stringResource(R.string.default_profile_photo),
                            modifier = Modifier.size(96.dp), tint = MaterialTheme.colorScheme.primary)
                    }
                    TextButton(onClick = onChoosePhoto, enabled = !state.isBusy) { Text(stringResource(R.string.change_photo)) }
                    Text(
                        stringResource(R.string.photo_is_saved_on_this_device_only),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(state.profile.email, style = MaterialTheme.typography.bodyLarge)
                }
            }
            item {
                SectionCard {
                    OutlinedTextField(
                        value = name, onValueChange = { name = it }, label = { Text(stringResource(R.string.name)) },
                        singleLine = true, enabled = !state.isBusy, modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        isError = state.error != null,
                    )
                    Button(onClick = { onSaveName(name) }, enabled = !state.isBusy && name.trim() != state.profile.name) {
                        Text(stringResource(R.string.save_name))
                    }
                }
            }
            item {
                if (state.isBusy) CircularProgressIndicator()
                state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                state.message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
                TextButton(onClick = onRefresh, enabled = !state.isBusy) { Text(stringResource(R.string.refresh_profile)) }
            }
            item {
                SectionCard {
                    Text(stringResource(R.string.account), style = MaterialTheme.typography.headlineMedium)
                    OutlinedButton(
                        onClick = { onClearFeedback(); editor = "email" },
                        enabled = !state.isBusy, modifier = Modifier.fillMaxWidth(),
                    ) { Text(stringResource(R.string.change_email)) }
                    OutlinedButton(
                        onClick = { onClearFeedback(); editor = "password" },
                        enabled = !state.isBusy, modifier = Modifier.fillMaxWidth(),
                    ) { Text(stringResource(R.string.change_password)) }
                }
            }
        }
    }
}

@Composable
private fun AccountEditDialog(
    isEmail: Boolean,
    state: ProfileUiState,
    onDismiss: () -> Unit,
    onChangeEmail: (String, String) -> Unit,
    onChangePassword: (String, String, String) -> Unit,
) {
    var email by remember { mutableStateOf("") }
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    val hasChanges = email.isNotEmpty() || currentPassword.isNotEmpty() ||
        newPassword.isNotEmpty() || confirmation.isNotEmpty()
    val requestDismiss = rememberConfirmation(
        if (isEmail) stringResource(R.string.discard_your_unsaved_email_change) else stringResource(R.string.discard_your_unsaved_password_change),
        hasChanges,
        onDismiss,
    )
    AlertDialog(
        onDismissRequest = { if (!state.isBusy) requestDismiss() },
        title = { Text(if (isEmail) stringResource(R.string.change_email) else stringResource(R.string.change_password)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.medium),
            ) {
                    if (isEmail) {
                        Text(stringResource(R.string.we_will_send_a_verification_link_to))
                        OutlinedTextField(
                            value = email, onValueChange = { email = it }, label = { Text(stringResource(R.string.new_email)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            singleLine = true, enabled = !state.isBusy,
                            shape = RoundedCornerShape(12.dp),
                        )
                    }
                PasswordField(stringResource(R.string.current_password), currentPassword, !state.isBusy) { currentPassword = it }
                if (!isEmail) {
                    PasswordField(stringResource(R.string.new_password), newPassword, !state.isBusy) { newPassword = it }
                    PasswordField(stringResource(R.string.confirm_new_password), confirmation, !state.isBusy) { confirmation = it }
                }
                    if (state.isBusy) CircularProgressIndicator()
                    state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(enabled = !state.isBusy, onClick = {
                if (isEmail) onChangeEmail(email, currentPassword)
                else onChangePassword(currentPassword, newPassword, confirmation)
            }) { Text(if (isEmail) stringResource(R.string.send_verification) else stringResource(R.string.update_password)) }
        },
        dismissButton = { TextButton(onClick = requestDismiss, enabled = !state.isBusy) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun PasswordField(label: String, value: String, enabled: Boolean, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value, onValueChange = onValueChange, label = { Text(label) },
        singleLine = true, enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
    )
}
