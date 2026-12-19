package com.example.timerboxing.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.example.timerboxing.AppStrings
import com.example.timerboxing.data.remote.workoutPresets

@Composable
internal fun previewWorkouts() = LocalContext.current.let { context ->
    workoutPresets(AppStrings { id, args -> context.getString(id, *args) })
}
