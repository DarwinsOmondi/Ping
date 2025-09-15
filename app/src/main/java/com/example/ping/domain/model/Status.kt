package com.example.ping.domain.model

import java.time.LocalDateTime

data class Status(
    val id: String,
    val userId: String,
    val content: String,
    val emoji: String?,
    val imageUrl: String?,
    val createdAt: LocalDateTime,
    val tags: List<String> = emptyList()
)
