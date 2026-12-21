package com.example.ping.data.local

import com.example.ping.domain.model.AppSettings
import com.example.ping.domain.model.AuthState
import com.example.ping.domain.model.BackendMode
import com.example.ping.domain.model.Friend
import com.example.ping.domain.model.Notification
import com.example.ping.domain.model.NotificationType
import com.example.ping.domain.model.Status
import com.example.ping.domain.model.UserProfile
import com.example.ping.domain.repository.PingRepository
import com.example.ping.domain.util.Validators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

class LocalPingRepository(
    private val localStore: LocalStore,
    private val clock: () -> Long = { System.currentTimeMillis() }
) : PingRepository {

    override val backendMode: BackendMode = BackendMode.DEMO_LOCAL

    private val mutex = Mutex()
    private var snapshot: LocalSnapshot = SeedData.initialSnapshot(clock())

    private val _authState = MutableStateFlow<AuthState>(AuthState.Loading)
    override val authState: StateFlow<AuthState> = _authState.asStateFlow()

    private val _statuses = MutableStateFlow<List<Status>>(emptyList())
    override val statuses: StateFlow<List<Status>> = _statuses.asStateFlow()

    private val _friends = MutableStateFlow<List<Friend>>(emptyList())
    override val friends: StateFlow<List<Friend>> = _friends.asStateFlow()

    private val _notifications = MutableStateFlow<List<Notification>>(emptyList())
    override val notifications: StateFlow<List<Notification>> = _notifications.asStateFlow()

    private val _settings = MutableStateFlow(AppSettings())
    override val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    override suspend fun initialize() {
        mutex.withLock {
            val saved = localStore.readSnapshot()
            snapshot = saved ?: SeedData.initialSnapshot(clock()).also {
                localStore.writeSnapshot(it)
            }
            emitAllLocked()
        }
    }

    override suspend fun signIn(email: String, password: String): Result<UserProfile> {
        Validators.validateEmail(email)?.let { return Result.failure(IllegalArgumentException(it)) }
        Validators.validatePassword(password)?.let { return Result.failure(IllegalArgumentException(it)) }

        return mutex.withLock {
            val now = clock()
            val cleanEmail = email.trim().lowercase()
            val baseUser = snapshot.user ?: SeedData.defaultUser(now)
            val displayName = if (baseUser.email.equals(cleanEmail, ignoreCase = true)) {
                baseUser.name
            } else {
                cleanEmail.substringBefore("@")
                    .replace(Regex("[._-]+"), " ")
                    .split(" ")
                    .filter { it.isNotBlank() }
                    .joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } }
                    .ifBlank { baseUser.name }
            }
            val signedInUser = baseUser.copy(
                name = displayName,
                email = cleanEmail,
                isOnline = true,
                lastSeen = now
            )
            snapshot = snapshot.copy(
                user = signedInUser,
                isSignedIn = true
            )
            persistAndEmitLocked()
            Result.success(signedInUser)
        }
    }

    override suspend fun signUp(
        name: String,
        username: String,
        email: String,
        password: String
    ): Result<UserProfile> {
        Validators.validateDisplayName(name)?.let { return Result.failure(IllegalArgumentException(it)) }
        Validators.validateUsername(username)?.let { return Result.failure(IllegalArgumentException(it)) }
        Validators.validateEmail(email)?.let { return Result.failure(IllegalArgumentException(it)) }
        Validators.validatePassword(password)?.let { return Result.failure(IllegalArgumentException(it)) }

        return mutex.withLock {
            val now = clock()
            val cleanUsername = Validators.normalizeUsername(username)
            val newUser = UserProfile(
                id = "user-${UUID.randomUUID()}",
                name = name.trim(),
                username = cleanUsername,
                email = email.trim().lowercase(),
                bio = "New on Ping! Sharing what I'm up to.",
                isOnline = true,
                lastSeen = now
            )
            val welcomeNotification = Notification(
                id = "notif-${UUID.randomUUID()}",
                userId = newUser.id,
                type = NotificationType.CUSTOM,
                message = "Welcome to Ping, ${newUser.name}! Post your first status.",
                createdAt = now,
                isRead = false
            )
            snapshot = snapshot.copy(
                user = newUser,
                isSignedIn = true,
                statuses = snapshot.statuses.ifEmpty { SeedData.initialStatuses(newUser, now) },
                friends = snapshot.friends.ifEmpty { SeedData.initialFriends(now) },
                notifications = listOf(welcomeNotification) + snapshot.notifications
            )
            persistAndEmitLocked()
            Result.success(newUser)
        }
    }

    override suspend fun enterDemoMode(): Result<UserProfile> {
        return mutex.withLock {
            val now = clock()
            val user = (snapshot.user ?: SeedData.defaultUser(now)).copy(
                isOnline = true,
                lastSeen = now
            )
            val seed = if (snapshot.statuses.isEmpty()) SeedData.initialSnapshot(now) else snapshot
            snapshot = seed.copy(
                user = user,
                isSignedIn = true
            )
            persistAndEmitLocked()
            Result.success(user)
        }
    }

    override suspend fun signOut(): Result<Unit> {
        return mutex.withLock {
            snapshot = snapshot.copy(isSignedIn = false)
            persistAndEmitLocked()
            Result.success(Unit)
        }
    }

    override suspend fun refreshFeed(): Result<Unit> {
        return mutex.withLock {
            emitAllLocked()
            Result.success(Unit)
        }
    }

    override suspend fun postStatus(
        content: String,
        emoji: String?,
        tags: List<String>,
        imageUriString: String?,
        accentColorHex: Long?
    ): Result<Status> {
        Validators.validateStatusContent(content)?.let {
            return Result.failure(IllegalArgumentException(it))
        }
        val currentUser = snapshot.user
            ?: return Result.failure(IllegalStateException("Please sign in first"))

        return mutex.withLock {
            val now = clock()
            val cleanTags = tags
                .map(Validators::normalizeTag)
                .filter { it.isNotEmpty() }
                .distinct()
                .take(Validators.MAX_TAGS_PER_STATUS)

            val newStatus = Status(
                id = "status-${UUID.randomUUID()}",
                userId = currentUser.id,
                content = content.trim(),
                emoji = emoji?.ifBlank { null },
                imageUrl = imageUriString?.ifBlank { null },
                createdAt = now,
                tags = cleanTags,
                authorName = currentUser.name,
                authorUsername = currentUser.username,
                authorAvatarUrl = currentUser.profilePicUrl,
                authorIsOnline = currentUser.isOnline,
                reactions = emptyMap(),
                userReactions = emptySet(),
                accentColorHex = accentColorHex
            )

            val updatedUser = currentUser.copy(lastSeen = now)
            val newNotif = if (snapshot.settings.notifyNewStatus) {
                Notification(
                    id = "notif-${UUID.randomUUID()}",
                    userId = currentUser.id,
                    type = NotificationType.STATUS_POSTED,
                    message = "You shared a new Ping${emoji?.let { " $it" } ?: ""}",
                    createdAt = now,
                    isRead = true,
                    actorName = currentUser.name,
                    relatedStatusId = newStatus.id
                )
            } else null

            snapshot = snapshot.copy(
                user = updatedUser,
                statuses = listOf(newStatus) + snapshot.statuses,
                notifications = if (newNotif != null) listOf(newNotif) + snapshot.notifications else snapshot.notifications
            )
            persistAndEmitLocked()
            Result.success(newStatus)
        }
    }

    override suspend fun deleteStatus(statusId: String): Result<Unit> {
        return mutex.withLock {
            val existing = snapshot.statuses.find { it.id == statusId }
                ?: return Result.failure(NoSuchElementException("Status not found"))
            val currentUser = snapshot.user
            if (currentUser != null && existing.userId != currentUser.id) {
                return Result.failure(SecurityException("You can only delete your own Pings"))
            }
            snapshot = snapshot.copy(
                statuses = snapshot.statuses.filterNot { it.id == statusId }
            )
            persistAndEmitLocked()
            Result.success(Unit)
        }
    }

    override suspend fun toggleReaction(statusId: String, emoji: String): Result<Unit> {
        return mutex.withLock {
            val currentUser = snapshot.user
                ?: return Result.failure(IllegalStateException("Please sign in first"))

            var reactedStatus: Status? = null
            var addedReaction = false

            val updatedStatuses = snapshot.statuses.map { status ->
                if (status.id != statusId) return@map status
                val currentCount = status.reactions[emoji] ?: 0
                val alreadyReacted = emoji in status.userReactions
                val updatedMap = status.reactions.toMutableMap()
                val updatedSet = status.userReactions.toMutableSet()

                if (alreadyReacted) {
                    val nextCount = (currentCount - 1).coerceAtLeast(0)
                    if (nextCount == 0) updatedMap.remove(emoji) else updatedMap[emoji] = nextCount
                    updatedSet.remove(emoji)
                } else {
                    updatedMap[emoji] = currentCount + 1
                    updatedSet.add(emoji)
                    addedReaction = true
                }
                status.copy(
                    reactions = updatedMap,
                    userReactions = updatedSet
                ).also { reactedStatus = it }
            }

            if (reactedStatus == null) {
                return Result.failure(NoSuchElementException("Status not found"))
            }

            val updatedNotifs = if (
                addedReaction &&
                snapshot.settings.notifyReactions &&
                reactedStatus!!.userId != currentUser.id
            ) {
                listOf(
                    Notification(
                        id = "notif-${UUID.randomUUID()}",
                        userId = currentUser.id,
                        type = NotificationType.REACTION,
                        message = "You reacted $emoji to ${reactedStatus!!.authorName}'s Ping",
                        createdAt = clock(),
                        isRead = true,
                        actorName = currentUser.name,
                        relatedStatusId = statusId
                    )
                ) + snapshot.notifications
            } else {
                snapshot.notifications
            }

            snapshot = snapshot.copy(
                statuses = updatedStatuses,
                notifications = updatedNotifs
            )
            persistAndEmitLocked()
            Result.success(Unit)
        }
    }

    override suspend fun addFriend(name: String, username: String): Result<Friend> {
        Validators.validateDisplayName(name)?.let { return Result.failure(IllegalArgumentException(it)) }
        Validators.validateUsername(username)?.let { return Result.failure(IllegalArgumentException(it)) }

        return mutex.withLock {
            val cleanUsername = Validators.normalizeUsername(username)
            val existing = snapshot.friends.find { it.username.equals(cleanUsername, ignoreCase = true) }
            if (existing != null && existing.isFriend) {
                return Result.failure(IllegalArgumentException("@$cleanUsername is already your friend"))
            }

            val now = clock()
            val addedFriend = if (existing != null) {
                existing.copy(isFriend = true)
            } else {
                Friend(
                    id = "friend-${UUID.randomUUID()}",
                    name = name.trim(),
                    username = cleanUsername,
                    isOnline = false,
                    lastSeen = now,
                    bio = "Connected on Ping",
                    isFriend = true
                )
            }

            val nextFriends = if (existing != null) {
                snapshot.friends.map { if (it.id == existing.id) addedFriend else it }
            } else {
                listOf(addedFriend) + snapshot.friends
            }

            val notif = Notification(
                id = "notif-${UUID.randomUUID()}",
                userId = snapshot.user?.id.orEmpty(),
                type = NotificationType.CUSTOM,
                message = "You added ${addedFriend.name} (@${addedFriend.username}) as a friend",
                createdAt = now,
                isRead = false,
                actorName = addedFriend.name
            )

            snapshot = snapshot.copy(
                friends = nextFriends,
                notifications = listOf(notif) + snapshot.notifications
            )
            persistAndEmitLocked()
            Result.success(addedFriend)
        }
    }

    override suspend fun addExistingFriend(friendId: String): Result<Friend> {
        return mutex.withLock {
            val target = snapshot.friends.find { it.id == friendId }
                ?: return Result.failure(NoSuchElementException("User not found"))
            val updated = target.copy(isFriend = true)
            val notif = if (snapshot.settings.notifyFriendOnline) {
                Notification(
                    id = "notif-${UUID.randomUUID()}",
                    userId = snapshot.user?.id.orEmpty(),
                    type = if (updated.isOnline) NotificationType.FRIEND_ONLINE else NotificationType.CUSTOM,
                    message = if (updated.isOnline) {
                        "${updated.name} is online right now!"
                    } else {
                        "You are now friends with ${updated.name}"
                    },
                    createdAt = clock(),
                    isRead = false,
                    actorName = updated.name
                )
            } else null

            snapshot = snapshot.copy(
                friends = snapshot.friends.map { if (it.id == friendId) updated else it },
                notifications = if (notif != null) listOf(notif) + snapshot.notifications else snapshot.notifications
            )
            persistAndEmitLocked()
            Result.success(updated)
        }
    }

    override suspend fun removeFriend(friendId: String): Result<Unit> {
        return mutex.withLock {
            val updatedFriends = snapshot.friends.map { friend ->
                if (friend.id == friendId) friend.copy(isFriend = false) else friend
            }
            snapshot = snapshot.copy(friends = updatedFriends)
            persistAndEmitLocked()
            Result.success(Unit)
        }
    }

    override suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        return mutex.withLock {
            snapshot = snapshot.copy(
                notifications = snapshot.notifications.map { notif ->
                    if (notif.id == notificationId) notif.copy(isRead = true) else notif
                }
            )
            persistAndEmitLocked()
            Result.success(Unit)
        }
    }

    override suspend fun markAllNotificationsRead(): Result<Unit> {
        return mutex.withLock {
            snapshot = snapshot.copy(
                notifications = snapshot.notifications.map { it.copy(isRead = true) }
            )
            persistAndEmitLocked()
            Result.success(Unit)
        }
    }

    override suspend fun dismissNotification(notificationId: String): Result<Unit> {
        return mutex.withLock {
            snapshot = snapshot.copy(
                notifications = snapshot.notifications.filterNot { it.id == notificationId }
            )
            persistAndEmitLocked()
            Result.success(Unit)
        }
    }

    override suspend fun updateProfile(
        name: String,
        username: String,
        bio: String,
        profilePicUrl: String?
    ): Result<UserProfile> {
        Validators.validateDisplayName(name)?.let { return Result.failure(IllegalArgumentException(it)) }
        Validators.validateUsername(username)?.let { return Result.failure(IllegalArgumentException(it)) }

        return mutex.withLock {
            val current = snapshot.user
                ?: return Result.failure(IllegalStateException("Please sign in first"))
            val updatedUser = current.copy(
                name = name.trim(),
                username = Validators.normalizeUsername(username),
                bio = Validators.sanitizeBio(bio),
                profilePicUrl = profilePicUrl?.ifBlank { null },
                lastSeen = clock()
            )
            val updatedStatuses = snapshot.statuses.map { status ->
                if (status.userId == current.id) {
                    status.copy(
                        authorName = updatedUser.name,
                        authorUsername = updatedUser.username,
                        authorAvatarUrl = updatedUser.profilePicUrl
                    )
                } else {
                    status
                }
            }
            snapshot = snapshot.copy(
                user = updatedUser,
                statuses = updatedStatuses
            )
            persistAndEmitLocked()
            Result.success(updatedUser)
        }
    }

    override suspend fun setOnlineStatus(isOnline: Boolean): Result<Unit> {
        return mutex.withLock {
            val current = snapshot.user
                ?: return Result.failure(IllegalStateException("Please sign in first"))
            val updatedUser = current.copy(isOnline = isOnline, lastSeen = clock())
            val updatedStatuses = snapshot.statuses.map { status ->
                if (status.userId == current.id) status.copy(authorIsOnline = isOnline) else status
            }
            snapshot = snapshot.copy(
                user = updatedUser,
                statuses = updatedStatuses
            )
            persistAndEmitLocked()
            Result.success(Unit)
        }
    }

    override suspend fun updateSettings(settings: AppSettings): Result<Unit> {
        return mutex.withLock {
            snapshot = snapshot.copy(settings = settings)
            persistAndEmitLocked()
            Result.success(Unit)
        }
    }

    override suspend fun resetDemoData(): Result<Unit> {
        return mutex.withLock {
            val currentSettings = snapshot.settings
            val fresh = SeedData.initialSnapshot(clock()).copy(
                isSignedIn = true,
                settings = currentSettings
            )
            snapshot = fresh
            persistAndEmitLocked()
            Result.success(Unit)
        }
    }

    private suspend fun persistAndEmitLocked() {
        localStore.writeSnapshot(snapshot)
        emitAllLocked()
    }

    private fun emitAllLocked() {
        _settings.value = snapshot.settings
        _statuses.value = snapshot.statuses.sortedByDescending { it.createdAt }
        _friends.value = snapshot.friends
        _notifications.value = snapshot.notifications.sortedByDescending { it.createdAt }
        val user = snapshot.user
        _authState.value = if (snapshot.isSignedIn && user != null) {
            AuthState.Authenticated(user = user, isDemoMode = true)
        } else {
            AuthState.Unauthenticated
        }
    }
}
