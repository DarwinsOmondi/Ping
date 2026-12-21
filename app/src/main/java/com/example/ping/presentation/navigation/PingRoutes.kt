package com.example.ping.presentation.navigation

object PingRoutes {
    const val AUTH = "auth"
    const val FEED = "home"
    const val FRIENDS = "friends"
    const val UPDATE = "update"
    const val NOTIFICATIONS = "notifications"
    const val PROFILE = "profile"
    const val SETTINGS = "settings"

    fun updateWithMood(emoji: String?): String {
        return if (emoji.isNullOrBlank()) {
            UPDATE
        } else {
            "$UPDATE?emoji=${android.net.Uri.encode(emoji)}"
        }
    }
}
