package com.example.timerboxing.notifications

internal class PushTokenSync(
    private val currentUserId: () -> String?,
    private val fetchToken: suspend () -> String,
    private val saveToken: suspend (String, String) -> Unit,
) {
    suspend fun sync(newToken: String? = null) {
        val userId = currentUserId() ?: return
        val token = newToken ?: fetchToken()
        if (currentUserId() != userId) return
        saveToken(userId, token)
    }
}
