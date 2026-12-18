package com.example.timerboxing.data.repository

import com.example.timerboxing.data.remote.NearbyGymsApi
import com.example.timerboxing.data.remote.GymSearchResponse
import com.google.gson.GsonBuilder
import com.google.gson.Strictness
import com.example.timerboxing.domain.model.BoxingGym
import com.example.timerboxing.domain.model.GymLocation
import com.example.timerboxing.domain.repository.NearbyGymsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import retrofit2.HttpException
import java.io.IOException
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class NearbyGymsRepositoryImpl(private val api: NearbyGymsApi) : NearbyGymsRepository {
    private val gson = GsonBuilder().setStrictness(Strictness.STRICT).create()

    override suspend fun search(location: GymLocation): List<BoxingGym> {
        val query = """[out:json][timeout:25];nwr(around:10000,${location.latitude},${location.longitude})[sport~"boxing"];out body center;"""
        var lastException: Exception? = null
        val pendingEndpoints = ArrayDeque(NearbyGymsApi.ENDPOINTS)
        val retriedEndpoints = mutableSetOf<String>()
        while (pendingEndpoints.isNotEmpty()) {
            val endpoint = pendingEndpoints.removeFirst()
            if (endpoint in retriedEndpoints) delay(1_500L)
            try {
                val response = api.search(endpoint, query).use { body ->
                    val contentType = body.contentType()
                    if (contentType?.subtype != "json") {
                        throw IOException("Gym search returned a non-JSON response from $endpoint")
                    }
                    gson.fromJson(body.string(), GymSearchResponse::class.java)
                }
                if (response == null || !response.remark.isNullOrBlank() || response.elements == null) {
                    throw IOException("Gym search returned an incomplete or invalid response from $endpoint")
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
                val retryable = when (exception) {
                    is HttpException -> exception.code() == 408 || exception.code() in 500..599
                    is IOException -> true
                    else -> false
                }
                if (retryable && retriedEndpoints.add(endpoint)) pendingEndpoints.addLast(endpoint)
            }
        }
        throw GymSearchUnavailableException(lastException)
    }
}

class GymSearchUnavailableException(cause: Exception?) : IOException(
    "The gym search service is temporarily unavailable. Please try again later.",
    cause,
)

private fun distanceMeters(origin: GymLocation, destination: GymLocation): Double {
    val latitudeDelta = Math.toRadians(destination.latitude - origin.latitude)
    val longitudeDelta = Math.toRadians(destination.longitude - origin.longitude)
    val arc = (sin(latitudeDelta / 2) * sin(latitudeDelta / 2) +
        cos(Math.toRadians(origin.latitude)) * cos(Math.toRadians(destination.latitude)) *
        sin(longitudeDelta / 2) * sin(longitudeDelta / 2)).coerceIn(0.0, 1.0)
    return 6371000 * 2 * atan2(sqrt(arc), sqrt(1 - arc))
}
