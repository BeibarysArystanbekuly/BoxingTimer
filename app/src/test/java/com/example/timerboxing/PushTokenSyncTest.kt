package com.example.timerboxing

import com.example.timerboxing.notifications.PushTokenSync
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PushTokenSyncTest {
    @Test
    fun signedOutUsersDoNotFetchOrSaveTokens() = runTest {
        val sync = PushTokenSync({ null }, { error("Must not fetch") }, { _, _ -> error("Must not save") })
        sync.sync()
        sync.sync("refreshed")
    }

    @Test
    fun signInFetchesTokenAndRefreshUsesProvidedToken() = runTest {
        val saved = mutableListOf<Pair<String, String>>()
        var fetches = 0
        val sync = PushTokenSync({ "owner" }, { fetches++; "initial" }, { userId, token -> saved.add(userId to token) })
        sync.sync()
        sync.sync("refreshed")
        assertEquals(1, fetches)
        assertEquals(listOf("owner" to "initial", "owner" to "refreshed"), saved)
    }

    @Test
    fun accountChangeDuringTokenFetchDoesNotWriteToOldAccount() = runTest {
        var userId: String? = "first"
        val token = CompletableDeferred<String>()
        val saved = mutableListOf<String>()
        val sync = PushTokenSync({ userId }, { token.await() }, { owner, _ -> saved.add(owner) })
        val pending = launch { sync.sync() }
        runCurrent()
        userId = "second"
        token.complete("device-token")
        pending.join()
        assertTrue(saved.isEmpty())
        sync.sync()
        assertEquals(listOf("second"), saved)
    }
}
