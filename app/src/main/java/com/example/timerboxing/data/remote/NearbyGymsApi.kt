package com.example.timerboxing.data.remote

import okhttp3.ResponseBody
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.Url

interface NearbyGymsApi {
    @FormUrlEncoded
    @POST
    @Headers(
        "User-Agent: TimerBoxingApp/1.0 (Android; com.example.timerboxing)",
        "Accept: application/json",
    )
    suspend fun search(
        @Url url: String,
        @Field("data") query: String,
    ): ResponseBody

    companion object {
        const val BASE_URL = "https://overpass.private.coffee/api/"
        val ENDPOINTS = listOf(
            "${BASE_URL}interpreter",
            "https://maps.vk.com/osm/tools/overpass/api/interpreter",
        )
    }
}

data class GymSearchResponse(val elements: List<GymElement>?, val remark: String?)

data class GymElement(
    val type: String,
    val id: Long,
    val lat: Double?,
    val lon: Double?,
    val center: GymCenter?,
    val tags: Map<String, String>?,
)

data class GymCenter(val lat: Double, val lon: Double)
