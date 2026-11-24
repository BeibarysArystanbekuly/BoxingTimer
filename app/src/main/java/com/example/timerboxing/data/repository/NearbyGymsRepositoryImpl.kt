package com.example.timerboxing.data.repository

import com.example.timerboxing.data.remote.NearbyGymsApi
import com.example.timerboxing.domain.model.BoxingGym
import com.example.timerboxing.domain.model.GymLocation
import com.example.timerboxing.domain.repository.NearbyGymsRepository
import kotlinx.coroutines.CancellationException
import java.io.IOException
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class NearbyGymsRepositoryImpl(private val api: NearbyGymsApi) : NearbyGymsRepository {
    override suspend fun search(location: GymLocation): List<BoxingGym> {
        val query = """[out:json][timeout:25];(nwr(around:10000,${location.latitude},${location.longitude})[sport~"boxing"];);out center tags;"""
        val endpoints = listOf(
            "https://overpass-api.de/api/interpreter",
            "https://overpass.kumi.systems/api/interpreter",
            "https://overpass.private.coffee/api/interpreter",
        )
        var lastException: Exception? = null
        for (endpoint in endpoints) {
            try {
                val response = api.search(endpoint, query)
                if (!response.remark.isNullOrBlank() || response.elements == null) {
                    throw IOException(
                        if (!response.remark.isNullOrBlank()) "Overpass search error: ${response.remark}"
                        else "The gym search service returned an invalid response. Please retry.",
                    )
                }
                return response.elements.mapNotNull { element ->
                    val latitude = element.lat ?: element.center?.lat ?: return@mapNotNull null
                    val longitude = element.lon ?: element.center?.lon ?: return@mapNotNull null
                    val position = GymLocation(latitude, longitude)
                    BoxingGym(
                        id = "${element.type}/${element.id}",
                        name = element.tags?.get("name") ?: "Boxing gym",
                        location = position,
                        distanceMeters = distanceMeters(location, position),
                    )
                }.distinctBy { it.id }.sortedBy { it.distanceMeters }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (exception: Exception) {
                lastException = exception
            }
        }
        throw lastException ?: IOException("Could not reach any gym search service endpoints.")
    }
}

private fun distanceMeters(origin: GymLocation, destination: GymLocation): Double {
    val latitudeDelta = Math.toRadians(destination.latitude - origin.latitude)
    val longitudeDelta = Math.toRadians(destination.longitude - origin.longitude)
    val arc = (sin(latitudeDelta / 2) * sin(latitudeDelta / 2) +
        cos(Math.toRadians(origin.latitude)) * cos(Math.toRadians(destination.latitude)) *
        sin(longitudeDelta / 2) * sin(longitudeDelta / 2)).coerceIn(0.0, 1.0)
    return 6371000 * 2 * atan2(sqrt(arc), sqrt(1 - arc))
}
