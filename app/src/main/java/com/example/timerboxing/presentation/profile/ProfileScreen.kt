package com.example.timerboxing.presentation.profile

import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.ui.text.font.FontWeight
import com.example.timerboxing.presentation.components.IconBadge
import com.example.timerboxing.presentation.components.SectionCard
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.timerboxing.R
import com.example.timerboxing.ui.theme.Spacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    state: ProfileUiState,
    photo: ImageBitmap?,
    onEditProfile: () -> Unit,
    onRetry: () -> Unit,
    notificationActionLabel: String,
    onNotifications: () -> Unit,
    onSignOut: () -> Unit,
    onSavedExercises: () -> Unit,
) {
    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.profile)) }) }) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(Spacing.large),
            verticalArrangement = Arrangement.spacedBy(Spacing.extraLarge),
        ) {
            item {
                SectionCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.large),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Spacing.medium),
                    ) {
                        if (photo != null) {
                            Image(
                                photo, contentDescription = stringResource(R.string.profile_photo), contentScale = ContentScale.Crop,
                                modifier = Modifier.size(96.dp).clip(CircleShape)
                                    .border(3.dp, Color.White, CircleShape),
                            )
                        } else {
                            Icon(
                                painterResource(R.drawable.ic_profile), contentDescription = stringResource(R.string.default_profile_photo),
                                modifier = Modifier.size(96.dp)
                                    .border(3.dp, Color.White, CircleShape)
                                    .padding(Spacing.large), tint = Color.White,
                            )
                        }
                        Text(state.profile.name.ifBlank { stringResource(R.string.your_profile) }, style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold)
                        Text(
                            state.profile.email, style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = onEditProfile,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Color.Black,
                            ),
                        ) {
                            Icon(painterResource(R.drawable.ic_edit), contentDescription = null,
                                modifier = Modifier.size(18.dp))
                            Text(stringResource(R.string.edit_profile), modifier = Modifier.padding(start = Spacing.medium))
                        }
                    }
                }
            }
            if (state.error != null) {
                item {
                    Text(state.error, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = onRetry, enabled = !state.isBusy) { Text(stringResource(R.string.retry)) }
                }
            }
            item {
                OutlinedButton(onClick = onSavedExercises, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.saved_exercises))
                }
            }
            item { Text(stringResource(R.string.settings), style = MaterialTheme.typography.headlineMedium) }
            item {
                Card(onClick = onNotifications, modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))) {
                    Row(
                        modifier = Modifier.padding(Spacing.extraLarge),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.large),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconBadge(R.drawable.ic_settings)
                        Text(notificationActionLabel, modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Icon(painterResource(R.drawable.ic_next), contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item {
                OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.sign_out)) }
            }
        }
    }
}
