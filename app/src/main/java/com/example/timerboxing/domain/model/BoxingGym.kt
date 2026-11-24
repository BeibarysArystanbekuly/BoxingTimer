package com.example.timerboxing.domain.model

data class GymLocation(val latitude: Double, val longitude: Double)

data class BoxingGym(
    val id: String,
    val name: String,
    val location: GymLocation,
    val distanceMeters: Double,
)
