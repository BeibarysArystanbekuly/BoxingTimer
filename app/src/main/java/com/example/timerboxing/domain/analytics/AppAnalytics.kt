package com.example.timerboxing.domain.analytics

interface AppAnalytics {
    fun noteCreated(length: String)
    fun screenViewed(name: String)
}
