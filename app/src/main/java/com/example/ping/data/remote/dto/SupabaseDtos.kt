package com.example.ping.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ProfileDto(
    val id: String,
    val name: String,
    val username: String,
    val email: String = "",
    val bio: String = "",
    @SerialName("profile_pic_url") val profilePicUrl: String? = null,
    @SerialName("is_online") val isOnline: Boolean = false,
    @SerialName("last_seen") val lastSeen: String? = null
)

@Serializable
data class StatusDto(
    val id: String? = null,
    @SerialName("user_id") val userId: String,
    val content: String,
    val emoji: String? = null,
    @SerialName("image_url") val imageUrl: String? = null,
    val tags: List<String> = emptyList(),
    @SerialName("accent_color_hex") val accentColorHex: Long? = null,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class ReactionDto(
    val id: String? = null,
    @SerialName("status_id") val statusId: String,
    @SerialName("user_id") val userId: String,
    val emoji: String
)

@Serializable
data class FriendshipDto(
    val id: String? = null,
    @SerialName("user_id") val userId: String,
    @SerialName("friend_id") val friendId: String
)

@Serializable
data class NotificationDto(
    val id: String? = null,
    @SerialName("user_id") val userId: String,
    val type: String,
    val message: String,
    @SerialName("is_read") val isRead: Boolean = false,
    @SerialName("actor_name") val actorName: String? = null,
    @SerialName("related_status_id") val relatedStatusId: String? = null,
    @SerialName("created_at") val createdAt: String? = null
)
