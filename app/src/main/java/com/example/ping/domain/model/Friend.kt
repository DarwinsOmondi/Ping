package com.example.ping.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class Friend(
    val id: String,
    val name: String,
    val username: String,
    val profilePicUrl: String? = null,
    val isOnline: Boolean = false,
    val lastSeen: Long = 0L,
    val bio: String = "",
    val currentActivity: String? = null,
    val currentEmoji: String? = null,
    val isFriend: Boolean = true
)
