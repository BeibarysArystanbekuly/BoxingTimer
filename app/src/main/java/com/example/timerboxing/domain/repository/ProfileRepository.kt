package com.example.timerboxing.domain.repository

data class UserProfile(val name: String = "", val email: String = "")

interface ProfileRepository {
    val currentProfile: UserProfile
    suspend fun refresh()
    suspend fun saveName(name: String)
    suspend fun savePhoto(uri: String): ByteArray
    suspend fun loadPhoto(): ByteArray?
    suspend fun changeEmail(email: String, currentPassword: String)
    suspend fun changePassword(currentPassword: String, newPassword: String)
}
