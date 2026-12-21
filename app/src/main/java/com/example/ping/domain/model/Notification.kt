package com.example.ping.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class Notification(
    val id: String,
    val userId: String,
    val type: NotificationType,
    val message: String,
    val createdAt: Long,
    val isRead: Boolean = false,
    val actorName: String? = null,
    val relatedStatusId: String? = null
)

@Serializable
enum class NotificationType {
    STATUS_POSTED,
    FRIEND_ONLINE,
    FRIEND_TAGGED,
    REACTION,
    CUSTOM
}