package com.example.timerboxing

import com.example.timerboxing.data.remote.NearbyGymsApi
import com.example.timerboxing.data.repository.GymSearchUnavailableException
import com.example.timerboxing.data.repository.NearbyGymsRepositoryImpl
import com.example.timerboxing.domain.model.GymLocation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import retrofit2.Retrofit
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class NearbyGymsRepositoryTest {
    private val location = GymLocation(51.5, -0.1)
    private val requests = mutableListOf<Request>()
    private val gyms = """{"elements":[
        {"type":"way","id":2,"center":{"lat":51.51,"lon":-0.1},"tags":{"name":"Far gym"}},
        {"type":"node","id":1,"lat":51.5,"lon":-0.1,"tags":{"name":"Near gym"}}
    ]}"""

    @Test
    fun htmlSuccessResponseFallsBackAndKeepsNodeAndWayCoordinates() = runTest {
        val repository = repository { attempt ->
            if (attempt == 1) Reply("<html>Database unavailable</html>", "text/html")
            else Reply(gyms)
        }
        val result = repository.search(location)
        assertEquals(listOf("Near gym", "Far gym"), result.map { it.name })
        assertEquals(location, result.first().location)
        assertEquals(0.0, result.first().distanceMeters, 0.01)
        assertEquals(NearbyGymsApi.ENDPOINTS, requests.map { it.url.toString() })
        val query = (requests.first().body as FormBody).value(0)
        assertTrue(query.contains("around:10000,51.5,-0.1"))
        assertTrue(query.endsWith("out body center;"))
    }

    @Test
    fun temporaryGatewayFailureRecoversWithoutAnotherUserSearch() = runTest {
        val repository = repository { attempt ->
            when (attempt) {
                1, 3 -> Reply("<html>Database unavailable</html>", "text/html")
                2 -> Reply("Gateway timeout", "text/html", 504)
                else -> Reply(gyms)
            }
        }
        assertEquals(2, repository.search(location).size)
        assertEquals(NearbyGymsApi.ENDPOINTS + NearbyGymsApi.ENDPOINTS, requests.map { it.url.toString() })
        assertTrue(testScheduler.currentTime >= 3_000L)
    }

    @Test
    fun permanentHttpErrorsAreNotRetried() = runTest {
        try {
            repository { Reply("Bad request", "text/plain", 400) }.search(location)
            fail("Expected service error")
        } catch (exception: GymSearchUnavailableException) {
            assertEquals(NearbyGymsApi.ENDPOINTS.size, requests.size)
        }
    }

    @Test
    fun unavailableServersAreRetriedOnlyOnce() = runTest {
        try {
            repository { Reply("Gateway timeout", "text/html", 504) }.search(location)
            fail("Expected service error")
        } catch (exception: GymSearchUnavailableException) {
            assertEquals(2 * NearbyGymsApi.ENDPOINTS.size, requests.size)
        }
    }

    @Test
    fun cancellationDuringBackoffStopsFurtherRequests() = runTest {
        var calls = 0
        val api = object : NearbyGymsApi {
            override suspend fun search(url: String, query: String): ResponseBody {
                calls++
                throw IOException("Connection reset")
            }
        }
        val search = launch { NearbyGymsRepositoryImpl(api).search(location) }
        runCurrent()
        assertEquals(NearbyGymsApi.ENDPOINTS.size, calls)
        search.cancel()
        search.join()
        assertEquals(NearbyGymsApi.ENDPOINTS.size, calls)
    }

    @Test
    fun malformedJsonFallsBack() = runTest {
        val repository = repository { attempt ->
            if (attempt == 1) Reply("<html>Not JSON</html>") else Reply(gyms)
        }
        assertEquals(2, repository.search(location).size)
        assertEquals(2, requests.size)
    }

    @Test
    fun httpFailureFallsBack() = runTest {
        val repository = repository { attempt ->
            if (attempt == 1) Reply("Unavailable", "text/plain", 502) else Reply(gyms)
        }
        assertEquals(2, repository.search(location).size)
    }

    @Test
    fun partialResultsWithRuntimeErrorAreNotReportedAsSuccess() = runTest {
        val repository = repository { attempt ->
            if (attempt == 1) Reply("""{"elements":[],"remark":"runtime error: timeout"}""")
            else Reply(gyms)
        }
        assertEquals(2, repository.search(location).size)
    }

    @Test
    fun validEmptyResultDoesNotTryAnotherServer() = runTest {
        assertTrue(repository { Reply("""{"elements":[]}""") }.search(location).isEmpty())
        assertEquals(1, requests.size)
    }

    @Test
    fun allInvalidResponsesProduceSafeErrorWithDiagnosticCause() = runTest {
        for (payload in listOf("<html>Error</html>", "null", "{}", "{broken")) {
            requests.clear()
            try {
                repository { Reply(payload) }.search(location)
                fail("Expected service error")
            } catch (exception: GymSearchUnavailableException) {
                assertEquals(
                    "The gym search service is temporarily unavailable. Please try again later.",
                    exception.message,
                )
                assertTrue(exception.cause != null)
                val expectedAttempts = if (payload == "null" || payload == "{}") 4 else 2
                assertEquals(expectedAttempts, requests.size)
            }
        }
    }

    @Test
    fun cancellationDoesNotTryAnotherServer() = runTest {
        var calls = 0
        val api = object : NearbyGymsApi {
            override suspend fun search(url: String, query: String): ResponseBody {
                calls++
                throw CancellationException("Cancelled")
            }
        }
        try {
            NearbyGymsRepositoryImpl(api).search(location)
            fail("Expected cancellation")
        } catch (exception: CancellationException) {
            assertEquals(1, calls)
        }
    }

    private fun repository(reply: (Int) -> Reply): NearbyGymsRepositoryImpl {
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            requests.add(chain.request())
            val response = reply(requests.size)
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(response.code)
                .message("Test response")
                .body(response.body.toResponseBody(response.contentType.toMediaType()))
                .build()
        }.build()
        val api = Retrofit.Builder()
            .baseUrl(NearbyGymsApi.BASE_URL)
            .client(client)
            .build()
            .create(NearbyGymsApi::class.java)
        return NearbyGymsRepositoryImpl(api)
    }

    private data class Reply(
        val body: String,
        val contentType: String = "application/json",
        val code: Int = 200,
    )
}
