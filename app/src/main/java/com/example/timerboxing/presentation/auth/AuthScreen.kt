package com.example.timerboxing.presentation.auth

import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.timerboxing.R
import com.example.timerboxing.presentation.components.IconBadge
import com.example.timerboxing.presentation.components.SectionCard
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.example.timerboxing.ui.theme.Spacing

@Composable
fun AuthScreen(
    state: AuthUiState,
    onSubmit: (String, String, String, Boolean) -> Unit,
    onClearError: () -> Unit
) {
    var isSignUp by rememberSaveable { mutableStateOf(false) }
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    Scaffold { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).imePadding()
                .verticalScroll(rememberScrollState()).padding(Spacing.large),
            verticalArrangement = Arrangement.spacedBy(Spacing.large)
        ) {
            SectionCard {
                IconBadge(R.drawable.ic_workouts)
                Text(stringResource(R.string.timer_boxing), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                Text(if (isSignUp) stringResource(R.string.create_your_account) else stringResource(R.string.welcome_back),
                    style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            SectionCard {
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it; onClearError() },
                    label = { Text(stringResource(R.string.email)) },
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    isError = state.error != null,
                    enabled = !state.isLoading,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; onClearError() },
                    label = { Text(stringResource(R.string.password)) },
                    shape = RoundedCornerShape(12.dp),
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    isError = state.error != null,
                    enabled = !state.isLoading,
                    modifier = Modifier.fillMaxWidth()
                )
                if (isSignUp) {
                    OutlinedTextField(
                        value = confirmation,
                        onValueChange = { confirmation = it; onClearError() },
                        label = { Text(stringResource(R.string.confirm_password)) },
                        shape = RoundedCornerShape(12.dp),
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        isError = state.error != null,
                        enabled = !state.isLoading,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                if (state.isLoading) CircularProgressIndicator()
                Button(
                    onClick = { onSubmit(email, password, confirmation, isSignUp) },
                    enabled = !state.isLoading,
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (isSignUp) stringResource(R.string.sign_up) else stringResource(R.string.log_in)) }
                TextButton(
                    onClick = {
                        isSignUp = !isSignUp
                        password = ""
                        confirmation = ""
                        onClearError()
                    },
                    enabled = !state.isLoading
                ) { Text(if (isSignUp) stringResource(R.string.already_have_an_account_log_in) else stringResource(R.string.new_here_sign_up)) }
            }
        }
    }
}
