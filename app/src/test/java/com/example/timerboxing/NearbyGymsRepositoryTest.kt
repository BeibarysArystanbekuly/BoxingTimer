package com.example.timerboxing

import com.example.timerboxing.data.remote.GymSearchResponse
import com.example.timerboxing.data.remote.NearbyGymsApi
import com.example.timerboxing.data.repository.NearbyGymsRepositoryImpl
import com.example.timerboxing.domain.model.GymLocation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException

class NearbyGymsRepositoryTest {
    @Test
    fun cancellationDoesNotTryAnotherEndpoint() = runTest {
        var calls = 0
        val cancelled = CancellationException("Search cancelled")
        val api = object : NearbyGymsApi {
            override suspend fun search(url: String, query: String): GymSearchResponse {
                calls++
                throw cancelled
            }
        }
        try {
            NearbyGymsRepositoryImpl(api).search(GymLocation(51.5, -0.1))
            fail("Expected cancellation")
        } catch (exception: CancellationException) {
            assertSame(cancelled, exception)
        }
        assertEquals(1, calls)
    }

    @Test
    fun networkFailureTriesAnotherEndpoint() = runTest {
        val endpoints = mutableListOf<String>()
        val api = object : NearbyGymsApi {
            override suspend fun search(url: String, query: String): GymSearchResponse {
                endpoints.add(url)
                if (endpoints.size == 1) throw IOException("Service unavailable")
                return GymSearchResponse(emptyList(), null)
            }
        }
        assertEquals(emptyList<Any>(), NearbyGymsRepositoryImpl(api).search(GymLocation(51.5, -0.1)))
        assertEquals(2, endpoints.distinct().size)
    }
}
