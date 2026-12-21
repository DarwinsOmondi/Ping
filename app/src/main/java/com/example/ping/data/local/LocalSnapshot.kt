package com.example.ping.data.local

import com.example.ping.domain.model.AppSettings
import com.example.ping.domain.model.Friend
import com.example.ping.domain.model.Notification
import com.example.ping.domain.model.Status
import com.example.ping.domain.model.UserProfile
import kotlinx.serialization.Serializable

@Serializable
data class LocalSnapshot(
    val user: UserProfile? = null,
    val isSignedIn: Boolean = false,
    val statuses: List<Status> = emptyList(),
    val friends: List<Friend> = emptyList(),
    val notifications: List<Notification> = emptyList(),
    val settings: AppSettings = AppSettings()
)

interface LocalStore {
    suspend fun readSnapshot(): LocalSnapshot?
    suspend fun writeSnapshot(snapshot: LocalSnapshot)
    suspend fun readSettings(): AppSettings
    suspend fun writeSettings(settings: AppSettings)
    suspend fun clearSnapshot()
}
