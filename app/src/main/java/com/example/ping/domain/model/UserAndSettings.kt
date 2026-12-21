package com.example.ping.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class UserProfile(
    val id: String,
    val name: String,
    val username: String,
    val email: String = "",
    val bio: String = "",
    val profilePicUrl: String? = null,
    val isOnline: Boolean = true,
    val lastSeen: Long = 0L
)

@Serializable
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

@Serializable
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val notifyFriendOnline: Boolean = true,
    val notifyNewStatus: Boolean = true,
    val notifyReactions: Boolean = true
)

sealed interface AuthState {
    data object Loading : AuthState
    data object Unauthenticated : AuthState
    data class Authenticated(
        val user: UserProfile,
        val isDemoMode: Boolean
    ) : AuthState
}

@Serializable
enum class BackendMode {
    DEMO_LOCAL,
    SUPABASE
}

data class MoodOption(
    val emoji: String,
    val label: String,
    val suggestedTag: String,
    val accentColorHex: Long
)

object PingMoods {
    val presets: List<MoodOption> = listOf(
        MoodOption("🎧", "Music", "music", 0xFF6C63FF),
        MoodOption("☕", "Coffee", "coffee", 0xFFB07248),
        MoodOption("💻", "Coding", "coding", 0xFF3B82F6),
        MoodOption("🏃", "Workout", "fitness", 0xFF10B981),
        MoodOption("📚", "Reading", "reading", 0xFF8B5CF6),
        MoodOption("🎮", "Gaming", "gaming", 0xFFEC4899),
        MoodOption("🍕", "Food", "food", 0xFFF97316),
        MoodOption("✨", "Vibing", "vibes", 0xFFFFB703),
        MoodOption("🚗", "Out & About", "travel", 0xFF06B6D4),
        MoodOption("🎨", "Creating", "creative", 0xFFFF6B6B),
        MoodOption("😴", "Resting", "chill", 0xFF64748B),
        MoodOption("🎉", "Celebrating", "celebrate", 0xFFE11D48)
    )

    val quickReactions: List<String> = listOf("🔥", "❤️", "😂", "👏", "✨")

    val templates: List<Pair<String, String>> = listOf(
        "🎧" to "Listening to ",
        "💻" to "Working on ",
        "☕" to "Grabbing coffee at ",
        "🏃" to "Just finished ",
        "📚" to "Currently reading ",
        "🎬" to "Watching "
    )

    val accentPalette: List<Long> = listOf(
        0xFF6C63FF,
        0xFFFF6B6B,
        0xFF10B981,
        0xFF3B82F6,
        0xFFF97316,
        0xFFEC4899,
        0xFF8B5CF6,
        0xFF0F172A
    )
}
