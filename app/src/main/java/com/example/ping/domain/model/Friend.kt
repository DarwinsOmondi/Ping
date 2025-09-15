package com.example.ping.domain.model

data class Friend(
    val id: String,             // UUID from Supabase auth
    val name: String,           // Display name
    val username: String,       // Unique handle
    val profilePicUrl: String?, // Avatar photo
    val isOnline: Boolean,      // True if currently active
    val lastSeen: Long          // Epoch millis for last activity
)

