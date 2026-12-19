package com.example.timerboxing.presentation.exerciselist

import androidx.compose.ui.res.stringResource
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
    val exerciseName = exercise.name.ifBlank { stringResource(R.string.exercise_name_unavailable) }
    val uriHandler = LocalUriHandler.current
    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = onToggleSaved) {
                val icon = if (isSaved) R.drawable.ic_bookmark_filled else R.drawable.ic_bookmark
                Icon(painterResource(icon), if (isSaved) stringResource(R.string.remove_saved_exercise) else stringResource(R.string.save_exercise))
            }
        },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.exercise_guide)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_back), contentDescription = stringResource(R.string.back_to_exercises))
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
                Text(exerciseName, style = MaterialTheme.typography.headlineMedium)
                Text(exercise.category, color = MaterialTheme.colorScheme.primary)
            }
            if (exercise.images.isEmpty()) {
                item { SectionCard { Text(stringResource(R.string.no_demonstration_images_available_for_this_exercise)) } }
            }
            itemsIndexed(exercise.images, key = { _, image -> image.url }) { index, image ->
                SectionCard {
                    SubcomposeAsyncImage(
                        model = image.url,
                        contentDescription = stringResource(R.string.exercise_demonstration, exerciseName, index + 1),
                        modifier = Modifier.fillMaxWidth().height(240.dp),
                        contentScale = ContentScale.Fit,
                        loading = {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        },
                        error = {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(stringResource(R.string.image_could_not_be_loaded))
                            }
                        }
                    )
                    Text(stringResource(R.string.exercise_image_credit, image.author.ifBlank { stringResource(R.string.wger_contributors) }),
                        style = MaterialTheme.typography.labelSmall)
                    TextButton(onClick = { uriHandler.openUri(image.url) }) { Text(stringResource(R.string.view_original_image)) }
                    image.licenseId?.let { licenseId ->
                        TextButton(onClick = { uriHandler.openUri("https://wger.de/api/v2/license/$licenseId/") }) {
                            Text(stringResource(R.string.image_license))
                        }
                    }
                }
            }
            item {
                SectionCard {
                    Text(stringResource(R.string.muscles_equipment), style = MaterialTheme.typography.titleLarge)
                    Text(stringResource(R.string.exercise_muscles, exercise.muscles.joinToString().ifBlank { stringResource(R.string.not_specified) }))
                    Text(stringResource(R.string.exercise_equipment, exercise.equipment.joinToString().ifBlank { stringResource(R.string.not_specified) }))
                }
            }
            item {
                SectionCard {
                    Text(stringResource(R.string.how_to_do_it), style = MaterialTheme.typography.titleLarge)
                    ExerciseHtml(exercise.description.ifBlank { stringResource(R.string.instructions_are_not_available_yet) })
                }
            }
            item {
                SectionCard {
                    Text(stringResource(R.string.sets_reps_rest), style = MaterialTheme.typography.titleLarge)
                    Text(stringResource(R.string.not_specified_by_wger_use_the_sets))
                }
            }
            item {
                SectionCard {
                    Text(stringResource(R.string.technique_tips), style = MaterialTheme.typography.titleLarge)
                    if (exercise.recommendations.isEmpty()) {
                        Text(stringResource(R.string.no_additional_technique_notes_available_follow_the))
                    } else {
                        exercise.recommendations.forEach { ExerciseHtml(it) }
                    }
                }
            }
            item {
                SectionCard {
                    Text(stringResource(R.string.source_wger), style = MaterialTheme.typography.titleMedium)
                    Text(exercise.author.ifBlank { stringResource(R.string.wger_contributors) })
                    if (exercise.licenseName.isNotBlank()) Text(exercise.licenseName)
                    TextButton(onClick = {
                        uriHandler.openUri("https://wger.de/api/v2/exerciseinfo/${exercise.id}/")
                    }) { Text(stringResource(R.string.view_source)) }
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
