package com.example.timerboxing.presentation.nearbygyms

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import com.example.timerboxing.R
import com.example.timerboxing.presentation.components.IconBadge
import com.example.timerboxing.presentation.components.MetricBadge
import com.example.timerboxing.presentation.components.SectionCard
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.timerboxing.domain.model.BoxingGym
import com.example.timerboxing.presentation.UiState
import com.example.timerboxing.ui.theme.Spacing
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NearbyGymsScreen(
    state: UiState<BoxingGym>?,
    permissionGranted: Boolean,
    permissionBlocked: Boolean,
    requestInFlight: Boolean,
    onBack: () -> Unit,
    onSearch: () -> Unit,
    onLocationSettings: () -> Unit,
    onOpenGym: (BoxingGym) -> Unit,
    onAttribution: () -> Unit,
) {
    Scaffold(topBar = {
        TopAppBar(title = { Text("Nearby boxing gyms") }, navigationIcon = {
            TextButton(onClick = onBack) { Text("Back") }
        })
    }) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(Spacing.large),
            verticalArrangement = Arrangement.spacedBy(Spacing.large),
        ) {
            item {
                SectionCard {
                    Text("Find boxing gyms within 10 km", style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold)
                    Text("Your approximate location is sent to Private.coffee (or VK Maps as a backup) to search OpenStreetMap data. " +
                        "Distances are approximate; some gyms may not be listed.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (!permissionGranted) {
                item {
                    SectionCard {
                        Text(if (permissionBlocked) "Location permission is blocked. Allow it in app settings to search."
                            else "Allow approximate location to find gyms near you. You can keep using workouts without it.")
                        Button(onClick = onSearch, enabled = !requestInFlight) {
                            Text(if (permissionBlocked) "Open app settings" else "Allow location and search")
                        }
                    }
                }
            } else {
                when (state) {
                    null -> item { Button(onClick = onSearch) { Text("Find nearby gyms") } }
                    UiState.Loading -> item {
                        CircularProgressIndicator()
                        Text("Getting your location and searching for boxing gyms…")
                    }
                    is UiState.Error -> item {
                        Text(state.message, color = MaterialTheme.colorScheme.error)
                        Button(onClick = onSearch) { Text("Retry") }
                        TextButton(onClick = onLocationSettings) { Text("Location settings") }
                    }
                    is UiState.Success -> {
                        if (state.items.isEmpty()) item {
                            Text("No boxing gyms are listed within 10 km of your approximate location.")
                        }
                        items(state.items, key = { it.id }) { gym ->
                            GymCard(gym, onOpenGym)
                        }
                        item { Button(onClick = onSearch) { Text("Search again") } }
                    }
                }
            }
            item { TextButton(onClick = onAttribution) { Text("© OpenStreetMap contributors") } }
        }
    }
}

@Composable
private fun GymCard(gym: BoxingGym, onOpenGym: (BoxingGym) -> Unit) {
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.large)) {
            IconBadge(R.drawable.ic_location)
            Text(gym.name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold)
        }
        MetricBadge("APPROXIMATE DISTANCE",
            String.format(Locale.getDefault(), "%.1f km", gym.distanceMeters / 1000))
        Button(onClick = { onOpenGym(gym) }, modifier = Modifier.fillMaxWidth()) { Text("Open in Maps") }
    }
}
