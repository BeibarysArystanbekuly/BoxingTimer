package com.example.timerboxing

import androidx.lifecycle.ViewModelStore
import com.example.timerboxing.data.repository.GymSearchUnavailableException
import com.example.timerboxing.domain.model.BoxingGym
import com.example.timerboxing.domain.model.GymLocation
import com.example.timerboxing.domain.repository.NearbyGymsRepository
import com.example.timerboxing.presentation.UiState
import com.example.timerboxing.presentation.nearbygyms.NearbyGymsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class NearbyGymsViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val store = ViewModelStore()
    private val position = GymLocation(51.5, -0.1)

    @Before
    fun setup() { Dispatchers.setMain(dispatcher) }

    @After
    fun cleanup() {
        store.clear()
        Dispatchers.resetMain()
    }

    @Test
    fun networkFailureThenRetryLoadsGymsAndGetsLocationAgain() = runTest(dispatcher) {
        var locationCalls = 0
        var searchCalls = 0
        val gyms = listOf(BoxingGym("node/1", "Boxing club", position, 100.0))
        val repository = object : NearbyGymsRepository {
            override suspend fun search(location: GymLocation): List<BoxingGym> {
                assertEquals(position, location)
                searchCalls++
                if (searchCalls == 1) throw IOException("Offline")
                return gyms
            }
        }
        val model = NearbyGymsViewModel({ locationCalls++; position }, repository)
        store.put("gyms", model)
        assertNull(model.uiState.value)
        model.onRetry()
        assertEquals(UiState.Loading, model.uiState.value)
        advanceUntilIdle()
        assertTrue(model.uiState.value is UiState.Error)
        model.onRetry()
        assertEquals(UiState.Loading, model.uiState.value)
        advanceUntilIdle()
        assertEquals(UiState.Success(gyms), model.uiState.value)
        assertEquals(2, locationCalls)
    }

    @Test
    fun serviceFailureShowsReadableMessageWithoutParserDetails() = runTest(dispatcher) {
        val repository = object : NearbyGymsRepository {
            override suspend fun search(location: GymLocation): List<BoxingGym> {
                throw GymSearchUnavailableException(IOException("JsonReader: malformed JSON"))
            }
        }
        val model = NearbyGymsViewModel({ position }, repository)
        store.put("gyms", model)
        model.onRetry()
        advanceUntilIdle()
        assertEquals(
            UiState.Error("The gym search service is temporarily unavailable. Please try again later."),
            model.uiState.value,
        )
    }

    @Test
    fun permissionLossCancelsSearchWithoutShowingAnError() = runTest(dispatcher) {
        var cancelled = false
        val repository = object : NearbyGymsRepository {
            override suspend fun search(location: GymLocation): List<BoxingGym> {
                try { awaitCancellation() } finally { cancelled = true }
            }
        }
        val model = NearbyGymsViewModel({ position }, repository)
        store.put("gyms", model)
        model.onRetry()
        runCurrent()
        model.onPermissionLost()
        advanceUntilIdle()
        assertTrue(cancelled)
        assertNull(model.uiState.value)
    }

}
