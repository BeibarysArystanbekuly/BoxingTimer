package com.example.timerboxing.presentation.analytics

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.example.timerboxing.domain.analytics.AppAnalytics
import org.koin.compose.koinInject

@Composable
fun TrackScreenView(name: String, analytics: AppAnalytics = koinInject()) {
    LaunchedEffect(Unit) {
        analytics.screenViewed(name)
    }
}
