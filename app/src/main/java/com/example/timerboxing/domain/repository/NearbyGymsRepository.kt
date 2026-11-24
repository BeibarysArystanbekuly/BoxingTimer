package com.example.timerboxing.domain.repository

import com.example.timerboxing.domain.model.BoxingGym
import com.example.timerboxing.domain.model.GymLocation

interface NearbyGymsRepository {
    suspend fun search(location: GymLocation): List<BoxingGym>
}
