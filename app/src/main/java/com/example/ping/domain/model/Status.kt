package com.example.ping.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class Status(
    val id: String,
    val userId: String,
    val content: String,
    val emoji: String? = null,
    val imageUrl: String? = null,
    val createdAt: Long,
    val tags: List<String> = emptyList(),
    val authorName: String = "",
    val authorUsername: String = "",
    val authorAvatarUrl: String? = null,
    val authorIsOnline: Boolean = false,
    val reactions: Map<String, Int> = emptyMap(),
    val userReactions: Set<String> = emptySet(),
    val accentColorHex: Long? = null
)
