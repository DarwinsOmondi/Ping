package com.example.ping.data.local

import com.example.ping.domain.model.AppSettings
import com.example.ping.domain.model.Friend
import com.example.ping.domain.model.Notification
import com.example.ping.domain.model.NotificationType
import com.example.ping.domain.model.Status
import com.example.ping.domain.model.UserProfile

object SeedData {
    private const val MINUTE = 60_000L
    private const val HOUR = 60 * MINUTE
    private const val DAY = 24 * HOUR

    fun defaultUser(now: Long = System.currentTimeMillis()): UserProfile = UserProfile(
        id = "user-darwin",
        name = "Darwin Omondi",
        username = "darwin",
        email = "darwin@ping.app",
        bio = "Building cool apps, sipping Kenyan coffee, and always down for a late-night playlist.",
        profilePicUrl = null,
        isOnline = true,
        lastSeen = now
    )

    fun initialFriends(now: Long = System.currentTimeMillis()): List<Friend> = listOf(
        Friend(
            id = "friend-gilbert",
            name = "Gilbert",
            username = "gilbert_m",
            isOnline = true,
            lastSeen = now - 2 * MINUTE,
            bio = "Music nerd & weekend DJ",
            currentActivity = "Vibing to Burna Boy",
            currentEmoji = "🎧",
            isFriend = true
        ),
        Friend(
            id = "friend-sophia",
            name = "Sophia",
            username = "sophia_w",
            isOnline = true,
            lastSeen = now - 5 * MINUTE,
            bio = "Chasing sunsets & good espresso",
            currentActivity = "Feeling the love at Java House",
            currentEmoji = "😍",
            isFriend = true
        ),
        Friend(
            id = "friend-amina",
            name = "Amina",
            username = "amina_k",
            isOnline = true,
            lastSeen = now - 11 * MINUTE,
            bio = "Product designer sketching everything",
            currentActivity = "Shipping a fresh dark mode concept",
            currentEmoji = "🎨",
            isFriend = true
        ),
        Friend(
            id = "friend-kenji",
            name = "Kenji",
            username = "kenji_t",
            isOnline = false,
            lastSeen = now - 48 * MINUTE,
            bio = "Trail runner & ramen hunter",
            currentActivity = "Cooling down after a 10K run",
            currentEmoji = "🏃",
            isFriend = true
        ),
        Friend(
            id = "friend-maya",
            name = "Maya",
            username = "maya_l",
            isOnline = false,
            lastSeen = now - 3 * HOUR,
            bio = "Books, board games, and rainy afternoons",
            currentActivity = "Deep into a sci-fi novel",
            currentEmoji = "📚",
            isFriend = true
        ),
        // Suggested people to discover & add
        Friend(
            id = "suggested-leo",
            name = "Leo Mwangi",
            username = "leo_codes",
            isOnline = true,
            lastSeen = now - 9 * MINUTE,
            bio = "Android dev & mechanical keyboard tinkerer",
            currentActivity = "Refactoring Compose navigation",
            currentEmoji = "💻",
            isFriend = false
        ),
        Friend(
            id = "suggested-zara",
            name = "Zara Patel",
            username = "zara_eats",
            isOnline = false,
            lastSeen = now - 2 * HOUR,
            bio = "Always hunting for the crispiest samosas",
            currentActivity = "Testing a new ramen spot",
            currentEmoji = "🍕",
            isFriend = false
        )
    )

    fun initialStatuses(
        user: UserProfile = defaultUser(),
        now: Long = System.currentTimeMillis()
    ): List<Status> = listOf(
        Status(
            id = "status-1",
            userId = "friend-gilbert",
            content = "Vibing to Burna Boy on repeat while cleaning up my desk. Weekend energy started early.",
            emoji = "🎧",
            createdAt = now - 12 * MINUTE,
            tags = listOf("music", "chill"),
            authorName = "Gilbert",
            authorUsername = "gilbert_m",
            authorIsOnline = true,
            reactions = mapOf("🔥" to 5, "❤️" to 3),
            userReactions = setOf("🔥"),
            accentColorHex = 0xFF6C63FF
        ),
        Status(
            id = "status-2",
            userId = "friend-sophia",
            content = "Grabbing an iced oat latte and feeling the love. Honestly the best reset between meetings.",
            emoji = "😍",
            createdAt = now - 36 * MINUTE,
            tags = listOf("coffee", "vibes"),
            authorName = "Sophia",
            authorUsername = "sophia_w",
            authorIsOnline = true,
            reactions = mapOf("❤️" to 7, "✨" to 4),
            userReactions = emptySet(),
            accentColorHex = 0xFFFF6B6B
        ),
        Status(
            id = "status-3",
            userId = user.id,
            content = "Polishing the new Ping app screens with dark mode and real-time moods!",
            emoji = "💻",
            createdAt = now - 2 * HOUR,
            tags = listOf("coding", "android"),
            authorName = user.name,
            authorUsername = user.username,
            authorIsOnline = user.isOnline,
            reactions = mapOf("👏" to 6, "🔥" to 4),
            userReactions = emptySet(),
            accentColorHex = 0xFF3B82F6
        ),
        Status(
            id = "status-4",
            userId = "friend-amina",
            content = "Sketching micro-interactions for our side project. Color palettes finally clicked.",
            emoji = "🎨",
            createdAt = now - 4 * HOUR,
            tags = listOf("creative", "design"),
            authorName = "Amina",
            authorUsername = "amina_k",
            authorIsOnline = true,
            reactions = mapOf("✨" to 5, "👏" to 2),
            userReactions = setOf("✨"),
            accentColorHex = 0xFFEC4899
        ),
        Status(
            id = "status-5",
            userId = "friend-kenji",
            content = "Morning 10K done before sunrise! Legs are tired, morale is at 100%.",
            emoji = "🏃",
            createdAt = now - DAY - 2 * HOUR,
            tags = listOf("fitness", "morning"),
            authorName = "Kenji",
            authorUsername = "kenji_t",
            authorIsOnline = false,
            reactions = mapOf("👏" to 9, "🔥" to 3),
            userReactions = emptySet(),
            accentColorHex = 0xFF10B981
        ),
        Status(
            id = "status-6",
            userId = "friend-maya",
            content = "Curled up with tea and finishing the last chapter of Project Hail Mary.",
            emoji = "📚",
            createdAt = now - 2 * DAY - 3 * HOUR,
            tags = listOf("reading", "chill"),
            authorName = "Maya",
            authorUsername = "maya_l",
            authorIsOnline = false,
            reactions = mapOf("❤️" to 4, "✨" to 2),
            userReactions = emptySet(),
            accentColorHex = 0xFF8B5CF6
        )
    )

    fun initialNotifications(
        userId: String = "user-darwin",
        now: Long = System.currentTimeMillis()
    ): List<Notification> = listOf(
        Notification(
            id = "notif-1",
            userId = userId,
            type = NotificationType.STATUS_POSTED,
            message = "Gilbert posted: \"Vibing to Burna Boy on repeat\"",
            createdAt = now - 12 * MINUTE,
            isRead = false,
            actorName = "Gilbert",
            relatedStatusId = "status-1"
        ),
        Notification(
            id = "notif-2",
            userId = userId,
            type = NotificationType.REACTION,
            message = "Sophia reacted ❤️ to your status",
            createdAt = now - 40 * MINUTE,
            isRead = false,
            actorName = "Sophia",
            relatedStatusId = "status-3"
        ),
        Notification(
            id = "notif-3",
            userId = userId,
            type = NotificationType.FRIEND_ONLINE,
            message = "Amina just came online",
            createdAt = now - 2 * HOUR,
            isRead = false,
            actorName = "Amina"
        ),
        Notification(
            id = "notif-4",
            userId = userId,
            type = NotificationType.FRIEND_TAGGED,
            message = "Kenji tagged you in #fitness",
            createdAt = now - DAY,
            isRead = true,
            actorName = "Kenji",
            relatedStatusId = "status-5"
        ),
        Notification(
            id = "notif-5",
            userId = userId,
            type = NotificationType.CUSTOM,
            message = "Welcome to Ping! Share what you're doing right now.",
            createdAt = now - 2 * DAY,
            isRead = true
        )
    )

    fun initialSnapshot(now: Long = System.currentTimeMillis()): LocalSnapshot {
        val user = defaultUser(now)
        return LocalSnapshot(
            user = user,
            isSignedIn = false,
            statuses = initialStatuses(user, now),
            friends = initialFriends(now),
            notifications = initialNotifications(user.id, now),
            settings = AppSettings()
        )
    }
}
