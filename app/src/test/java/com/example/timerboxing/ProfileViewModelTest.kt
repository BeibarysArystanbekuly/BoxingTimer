package com.example.timerboxing

import androidx.lifecycle.ViewModelStore
import com.example.timerboxing.domain.repository.ProfileRepository
import com.example.timerboxing.domain.repository.UserProfile
import com.example.timerboxing.presentation.profile.ProfileViewModel
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val store = ViewModelStore()
    private val repository = FakeProfileRepository()

    @Before
    fun setup() { Dispatchers.setMain(dispatcher) }

    @After
    fun cleanup() {
        store.clear()
        Dispatchers.resetMain()
    }

    private fun model() = ProfileViewModel(testStrings, repository).also { store.put("profile", it) }

    @Test
    fun nameValidationAndTrimming() = runTest(dispatcher) {
        val model = model()
        model.saveName("   ")
        advanceUntilIdle()
        assertEquals(0, repository.calls)
        model.saveName("  Boxer  ")
        advanceUntilIdle()
        assertEquals("Boxer", model.uiState.value.profile.name)
        assertEquals("Name updated.", model.uiState.value.message)
    }

    @Test
    fun emailRemainsUnchangedUntilVerificationAndRefresh() = runTest(dispatcher) {
        val model = model()
        model.changeEmail("  new@example.com  ", "current-password")
        advanceUntilIdle()
        assertEquals("new@example.com", repository.requestedEmail)
        assertEquals("boxer@example.com", model.uiState.value.profile.email)
        assertTrue(model.uiState.value.message!!.contains("Verification sent"))
        repository.currentProfile = repository.currentProfile.copy(email = "new@example.com")
        model.refresh()
        advanceUntilIdle()
        assertEquals("new@example.com", model.uiState.value.profile.email)
    }

    @Test
    fun invalidEmailAndPasswordChangesDoNotReachRepository() = runTest(dispatcher) {
        val model = model()
        model.changeEmail("invalid", "password")
        model.changeEmail("BOXER@example.com", "password")
        model.changeEmail("new@example.com", "")
        model.changePassword("", "new-password", "new-password")
        model.changePassword("password", "short", "short")
        model.changePassword("password", "new-password", "different")
        model.changePassword("password", "password", "password")
        advanceUntilIdle()
        assertEquals(0, repository.calls)
    }

    @Test
    fun failedReauthenticationKeepsDialogOpenAndAllowsRetry() = runTest(dispatcher) {
        val model = model()
        repository.failure = FirebaseAuthInvalidCredentialsException("ERROR_WRONG_PASSWORD", "Wrong password")
        model.changePassword("wrong", "new-password", "new-password")
        advanceUntilIdle()
        assertEquals(0, model.uiState.value.completedChanges)
        assertNotNull(model.uiState.value.error)
        assertFalse(model.uiState.value.isBusy)
        repository.failure = null
        model.changePassword("correct", "new-password", "new-password")
        advanceUntilIdle()
        assertEquals(1, model.uiState.value.completedChanges)
        assertNull(model.uiState.value.error)
    }

    @Test
    fun concurrentChangesAreIgnoredWhileRequestIsPending() = runTest(dispatcher) {
        val model = model()
        val pending = CompletableDeferred<Unit>()
        repository.pending = pending
        model.changeEmail("new@example.com", "password")
        runCurrent()
        model.saveName("Another name")
        model.changePassword("password", "new-password", "new-password")
        model.refresh()
        runCurrent()
        assertEquals(1, repository.calls)
        pending.complete(Unit)
        advanceUntilIdle()
        assertFalse(model.uiState.value.isBusy)
    }

    @Test
    fun localPhotoLoadsEvenWhenAccountRefreshIsOffline() = runTest(dispatcher) {
        val model = model()
        repository.failure = com.google.firebase.FirebaseNetworkException("Offline")
        model.refresh()
        advanceUntilIdle()
        assertArrayEquals(byteArrayOf(1), model.uiState.value.photo)
        assertEquals("No connection. Try again.", model.uiState.value.error)
        assertFalse(model.uiState.value.isBusy)
    }

    @Test
    fun failedPhotoSavePreservesExistingPhotoAndCanBeRetried() = runTest(dispatcher) {
        val model = model()
        model.refresh()
        advanceUntilIdle()
        val originalPhoto = model.uiState.value.photo
        repository.failure = IllegalStateException("Storage unavailable")
        model.savePhoto("content://photo")
        advanceUntilIdle()
        assertArrayEquals(originalPhoto, model.uiState.value.photo)
        assertEquals(0, model.uiState.value.completedChanges)
        repository.failure = null
        model.savePhoto("content://photo")
        advanceUntilIdle()
        assertArrayEquals(byteArrayOf(2), model.uiState.value.photo)
        assertEquals(1, model.uiState.value.completedChanges)
    }

    private class FakeProfileRepository : ProfileRepository {
        override var currentProfile = UserProfile("Boxer", "boxer@example.com")
        var calls = 0
        var requestedEmail = ""
        var failure: Exception? = null
        var pending: CompletableDeferred<Unit>? = null

        private suspend fun request() {
            calls++
            pending?.await()
            failure?.let { throw it }
        }

        override suspend fun refresh() { request() }
        override suspend fun loadPhoto() = byteArrayOf(1)
        override suspend fun saveName(name: String) {
            request()
            currentProfile = currentProfile.copy(name = name)
        }
        override suspend fun savePhoto(uri: String): ByteArray {
            request()
            return byteArrayOf(2)
        }
        override suspend fun changeEmail(email: String, currentPassword: String) {
            request()
            requestedEmail = email
        }
        override suspend fun changePassword(currentPassword: String, newPassword: String) { request() }
    }
}
