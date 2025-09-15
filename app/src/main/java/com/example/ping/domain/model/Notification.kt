package com.example.ping.domain.model

import java.time.LocalDateTime

data class Notification(
    val id: String,                // UUID
    val userId: String,            // Who the notification is for
    val type: NotificationType,    // ENUM (e.g., STATUS_POSTED, FRIEND_ONLINE)
    val message: String,           // Human-readable text
    val createdAt: LocalDateTime,  // When it happened
    val isRead: Boolean = false    // Whether the user opened it
)

enum class NotificationType {
    STATUS_POSTED,
    FRIEND_ONLINE,
    FRIEND_TAGGED,
    REACTION,
    CUSTOM
}