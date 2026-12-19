package com.example.timerboxing.presentation.exerciselist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.text.HtmlCompat
import coil.compose.SubcomposeAsyncImage
import com.example.timerboxing.R
import com.example.timerboxing.domain.model.Exercise
import com.example.timerboxing.presentation.components.SectionCard
import com.example.timerboxing.ui.theme.Spacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseDetailScreen(
    exercise: Exercise,
    onBack: () -> Unit,
    isSaved: Boolean,
    onToggleSaved: () -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = onToggleSaved) {
                val icon = if (isSaved) R.drawable.ic_bookmark_filled else R.drawable.ic_bookmark
                Icon(painterResource(icon), if (isSaved) "Remove saved exercise" else "Save exercise")
            }
        },
        topBar = {
            TopAppBar(
                title = { Text("Exercise guide") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_back), contentDescription = "Back to exercises")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(
                start = Spacing.large, end = Spacing.large,
                top = Spacing.large, bottom = 88.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.medium)
        ) {
            item {
                Text(exercise.name, style = MaterialTheme.typography.headlineMedium)
                Text(exercise.category, color = MaterialTheme.colorScheme.primary)
            }
            if (exercise.images.isEmpty()) {
                item { SectionCard { Text("No demonstration images available for this exercise.") } }
            }
            itemsIndexed(exercise.images, key = { _, image -> image.url }) { index, image ->
                SectionCard {
                    SubcomposeAsyncImage(
                        model = image.url,
                        contentDescription = "${exercise.name}, demonstration ${index + 1}",
                        modifier = Modifier.fillMaxWidth().height(240.dp),
                        contentScale = ContentScale.Fit,
                        loading = {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        },
                        error = {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("Image could not be loaded")
                            }
                        }
                    )
                    Text("Image: ${image.author.ifBlank { "wger contributors" }}",
                        style = MaterialTheme.typography.labelSmall)
                    TextButton(onClick = { uriHandler.openUri(image.url) }) { Text("View original image") }
                    image.licenseId?.let { licenseId ->
                        TextButton(onClick = { uriHandler.openUri("https://wger.de/api/v2/license/$licenseId/") }) {
                            Text("Image license")
                        }
                    }
                }
            }
            item {
                SectionCard {
                    Text("Muscles & equipment", style = MaterialTheme.typography.titleLarge)
                    Text("Muscles: ${exercise.muscles.joinToString().ifBlank { "Not specified" }}")
                    Text("Equipment: ${exercise.equipment.joinToString().ifBlank { "Not specified" }}")
                }
            }
            item {
                SectionCard {
                    Text("How to do it", style = MaterialTheme.typography.titleLarge)
                    ExerciseHtml(exercise.description.ifBlank { "Instructions are not available yet." })
                }
            }
            item {
                SectionCard {
                    Text("Sets, reps & rest", style = MaterialTheme.typography.titleLarge)
                    Text("Not specified by wger. Use the sets, repetitions or duration, and rest from your workout plan.")
                }
            }
            item {
                SectionCard {
                    Text("Technique tips", style = MaterialTheme.typography.titleLarge)
                    if (exercise.recommendations.isEmpty()) {
                        Text("No additional technique notes available. Follow the exercise instructions above.")
                    } else {
                        exercise.recommendations.forEach { ExerciseHtml(it) }
                    }
                }
            }
            item {
                SectionCard {
                    Text("Source: wger", style = MaterialTheme.typography.titleMedium)
                    Text(exercise.author.ifBlank { "wger contributors" })
                    if (exercise.licenseName.isNotBlank()) Text(exercise.licenseName)
                    TextButton(onClick = {
                        uriHandler.openUri("https://wger.de/api/v2/exerciseinfo/${exercise.id}/")
                    }) { Text("View source") }
                    if (exercise.licenseUrl.startsWith("https://")) {
                        TextButton(onClick = { uriHandler.openUri(exercise.licenseUrl) }) { Text("Content license") }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExerciseHtml(html: String) {
    val text = remember(html) {
        HtmlCompat.fromHtml(html, HtmlCompat.FROM_HTML_MODE_COMPACT).toString().trim()
    }
    Text(text, style = MaterialTheme.typography.bodyLarge)
}
