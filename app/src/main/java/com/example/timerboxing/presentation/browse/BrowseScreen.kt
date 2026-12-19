package com.example.timerboxing.presentation.browse

import androidx.compose.ui.res.stringResource
import android.content.ActivityNotFoundException
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.timerboxing.presentation.components.IconBadge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import com.example.timerboxing.R
import com.example.timerboxing.ui.theme.Spacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowseScreen(onExercises: () -> Unit) {
    val context = LocalContext.current
    val gymQuery = stringResource(R.string.boxing_gyms_near_me)
    val mapsUnavailable = stringResource(R.string.install_google_maps_or_a_browser_to)
    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.browse)) }) }) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(Spacing.large),
            verticalArrangement = Arrangement.spacedBy(Spacing.large),
        ) {
            item {
                Text(stringResource(R.string.explore_your_training), style = MaterialTheme.typography.headlineMedium)
            }
            item {
                BrowseCard(
                    title = stringResource(R.string.exercises),
                    description = stringResource(R.string.discover_exercises_for_your_next_workout),
                    icon = R.drawable.ic_workouts,
                    onClick = onExercises,
                )
            }
            item {
                BrowseCard(
                    title = stringResource(R.string.nearby_gyms),
                    description = stringResource(R.string.search_for_boxing_gyms_in_google_maps),
                    icon = R.drawable.ic_location,
                    onClick = {
                        val uri = "https://www.google.com/maps/search/".toUri().buildUpon()
                            .appendQueryParameter("api", "1")
                            .appendQueryParameter("query", gymQuery)
                            .build()
                        val intent = Intent(Intent.ACTION_VIEW, uri)
                        try {
                            context.startActivity(Intent(intent).setPackage("com.google.android.apps.maps"))
                        } catch (_: ActivityNotFoundException) {
                            try {
                                context.startActivity(intent)
                            } catch (_: ActivityNotFoundException) {
                                Toast.makeText(
                                    context,
                                    mapsUnavailable,
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun BrowseCard(title: String, description: String, icon: Int, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))) {
        Row(
            modifier = Modifier.padding(Spacing.extraLarge),
            horizontalArrangement = Arrangement.spacedBy(Spacing.large),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconBadge(icon)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(painterResource(R.drawable.ic_next), contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
