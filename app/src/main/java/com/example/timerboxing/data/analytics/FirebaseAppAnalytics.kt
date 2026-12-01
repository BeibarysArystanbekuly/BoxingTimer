package com.example.timerboxing.data.analytics

import com.example.timerboxing.domain.analytics.AppAnalytics
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.logEvent

class FirebaseAppAnalytics(private val analytics: FirebaseAnalytics) : AppAnalytics {
    override fun noteCreated(length: String) {
        analytics.logEvent("note_created") {
            param("length", length)
        }
    }

    override fun screenViewed(name: String) {
        analytics.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW) {
            param(FirebaseAnalytics.Param.SCREEN_NAME, name)
            param(FirebaseAnalytics.Param.SCREEN_CLASS, "MainActivity")
        }
    }
}
