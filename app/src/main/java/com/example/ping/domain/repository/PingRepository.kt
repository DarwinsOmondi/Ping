package com.example.ping.domain.repository

import com.example.ping.domain.model.AppSettings
import com.example.ping.domain.model.AuthState
import com.example.ping.domain.model.BackendMode
import com.example.ping.domain.model.Friend
import com.example.ping.domain.model.Notification
import com.example.ping.domain.model.Status
import com.example.ping.domain.model.UserProfile
import kotlinx.coroutines.flow.StateFlow

interface PingRepository {
    val backendMode: BackendMode
    val authState: StateFlow<AuthState>
    val statuses: StateFlow<List<Status>>
    val friends: StateFlow<List<Friend>>
    val notifications: StateFlow<List<Notification>>
    val settings: StateFlow<AppSettings>

    suspend fun initialize()

    suspend fun signIn(email: String, password: String): Result<UserProfile>
    suspend fun signUp(name: String, username: String, email: String, password: String): Result<UserProfile>
    suspend fun enterDemoMode(): Result<UserProfile>
    suspend fun signOut(): Result<Unit>

    suspend fun refreshFeed(): Result<Unit>
    suspend fun postStatus(
        content: String,
        emoji: String?,
        tags: List<String>,
        imageUriString: String?,
        accentColorHex: Long?
    ): Result<Status>

    suspend fun deleteStatus(statusId: String): Result<Unit>
    suspend fun toggleReaction(statusId: String, emoji: String): Result<Unit>

    suspend fun addFriend(name: String, username: String): Result<Friend>
    suspend fun addExistingFriend(friendId: String): Result<Friend>
    suspend fun removeFriend(friendId: String): Result<Unit>

    suspend fun markNotificationRead(notificationId: String): Result<Unit>
    suspend fun markAllNotificationsRead(): Result<Unit>
    suspend fun dismissNotification(notificationId: String): Result<Unit>

    suspend fun updateProfile(
        name: String,
        username: String,
        bio: String,
        profilePicUrl: String?
    ): Result<UserProfile>

    suspend fun setOnlineStatus(isOnline: Boolean): Result<Unit>
    suspend fun updateSettings(settings: AppSettings): Result<Unit>
    suspend fun resetDemoData(): Result<Unit>
}
