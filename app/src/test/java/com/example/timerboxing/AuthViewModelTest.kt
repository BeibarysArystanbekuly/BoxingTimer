package com.example.timerboxing

import androidx.lifecycle.ViewModelStore
import com.example.timerboxing.domain.repository.AuthRepository
import com.example.timerboxing.presentation.auth.AuthViewModel
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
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
class AuthViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val store = ViewModelStore()
    private val repository = FakeAuthRepository()

    @Before
    fun setup() { Dispatchers.setMain(dispatcher) }

    @After
    fun cleanup() {
        store.clear()
        Dispatchers.resetMain()
    }

    private fun model() = AuthViewModel(testStrings, repository).also { store.put("auth", it) }

    @Test
    fun mismatchedPasswordsDoNotCreateAnAccount() = runTest(dispatcher) {
        val model = model()
        model.submit("boxer@example.com", "secret123", "different", true)
        advanceUntilIdle()
        assertEquals("Passwords do not match.", model.uiState.value.error)
        assertEquals(0, repository.calls)
    }

    @Test
    fun signUpTrimsEmailAndSignsInThenSignOutClearsSession() = runTest(dispatcher) {
        val model = model()
        model.submit(" boxer@example.com ", "secret123", "secret123", true)
        advanceUntilIdle()
        assertTrue(repository.createdAccount)
        assertEquals("boxer@example.com", repository.email)
        assertEquals("user", model.uiState.value.userId)
        assertFalse(model.uiState.value.isLoading)
        model.signOut()
        advanceUntilIdle()
        assertNull(model.uiState.value.userId)
    }

    @Test
    fun failedLoginCanBeRetriedWithoutApplyingSignUpPasswordLengthRule() = runTest(dispatcher) {
        val model = model()
        repository.failure = FirebaseNetworkException("Network unavailable")
        model.submit("boxer@example.com", "short", "", false)
        advanceUntilIdle()
        assertEquals("No connection. Try again.", model.uiState.value.error)
        assertNull(model.uiState.value.userId)
        repository.failure = null
        model.submit("boxer@example.com", "short", "", false)
        advanceUntilIdle()
        assertEquals("user", model.uiState.value.userId)
        assertNull(model.uiState.value.error)
    }

    @Test
    fun repeatedSubmitWhilePendingSendsOnlyOneRequest() = runTest(dispatcher) {
        val model = model()
        val pending = CompletableDeferred<Unit>()
        repository.pending = pending
        model.submit("boxer@example.com", "secret123", "", false)
        runCurrent()
        model.submit("boxer@example.com", "secret123", "", false)
        runCurrent()
        assertEquals(1, repository.calls)
        assertTrue(model.uiState.value.isLoading)
        pending.complete(Unit)
        advanceUntilIdle()
        assertFalse(model.uiState.value.isLoading)
    }

    @Test
    fun firebaseFailuresShowActionableMessagesAndClearLoading() = runTest(dispatcher) {
        val model = model()
        val failures = listOf(
            FirebaseAuthWeakPasswordException("ERROR_WEAK_PASSWORD", "Weak password", "Use a symbol.") to "Use a symbol.",
            FirebaseAuthInvalidCredentialsException("ERROR_INVALID_CREDENTIAL", "Invalid credentials") to "Wrong email or password.",
            FirebaseAuthUserCollisionException("ERROR_EMAIL_ALREADY_IN_USE", "Existing user") to "This email already has an account.",
            IllegalStateException("Internal implementation details") to "Something went wrong. Try again."
        )
        for ((failure, message) in failures) {
            repository.failure = failure
            model.submit("boxer@example.com", "secret123", "secret123", true)
            advanceUntilIdle()
            assertEquals(message, model.uiState.value.error)
            assertFalse(model.uiState.value.isLoading)
            assertNull(model.uiState.value.userId)
            model.clearError()
            assertNull(model.uiState.value.error)
        }
    }

    @Test
    fun existingSessionIsAvailableImmediately() = runTest(dispatcher) {
        repository.userIds.value = "existing"
        assertEquals("existing", model().uiState.value.userId)
    }

    private class FakeAuthRepository : AuthRepository {
        override val userIds = MutableStateFlow<String?>(null)
        override val currentUserId get() = userIds.value
        var calls = 0
        var email = ""
        var createdAccount = false
        var failure: Exception? = null
        var pending: CompletableDeferred<Unit>? = null

        override suspend fun signIn(email: String, password: String) {
            calls++
            this.email = email
            pending?.await()
            failure?.let { throw it }
            userIds.value = "user"
        }

        override suspend fun signUp(email: String, password: String) {
            createdAccount = true
            signIn(email, password)
        }

        override fun signOut() { userIds.value = null }
    }
}
