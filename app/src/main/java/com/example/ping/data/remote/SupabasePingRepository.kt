package com.example.ping.data.remote

import android.content.Context
import android.net.Uri
import com.example.ping.data.local.LocalPingRepository
import com.example.ping.data.local.LocalStore
import com.example.ping.data.remote.dto.FriendshipDto
import com.example.ping.data.remote.dto.NotificationDto
import com.example.ping.data.remote.dto.ProfileDto
import com.example.ping.data.remote.dto.ReactionDto
import com.example.ping.data.remote.dto.StatusDto
import com.example.ping.domain.model.AppSettings
import com.example.ping.domain.model.AuthState
import com.example.ping.domain.model.BackendMode
import com.example.ping.domain.model.Friend
import com.example.ping.domain.model.Notification
import com.example.ping.domain.model.NotificationType
import com.example.ping.domain.model.Status
import com.example.ping.domain.model.UserProfile
import com.example.ping.domain.repository.PingRepository
import com.example.ping.domain.util.TimeFormatter
import com.example.ping.domain.util.Validators
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.UUID

/**
 * Live Supabase implementation backed by Auth, Postgrest, Storage, and Realtime.
 * Also supports entering offline Demo Mode by delegating seamlessly to [LocalPingRepository].
 */
class SupabasePingRepository(
    private val context: Context,
    private val client: SupabaseClient,
    private val localStore: LocalStore,
    private val demoDelegate: LocalPingRepository
) : PingRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var realtimeJob: Job? = null
    private var usingDemoMode = false

    override val backendMode: BackendMode = BackendMode.SUPABASE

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

    init {
        scope.launch {
            demoDelegate.authState.collect { if (usingDemoMode) _authState.value = it }
        }
        scope.launch {
            demoDelegate.statuses.collect { if (usingDemoMode) _statuses.value = it }
        }
        scope.launch {
            demoDelegate.friends.collect { if (usingDemoMode) _friends.value = it }
        }
        scope.launch {
            demoDelegate.notifications.collect { if (usingDemoMode) _notifications.value = it }
        }
        scope.launch {
            demoDelegate.settings.collect { if (usingDemoMode) _settings.value = it }
        }
    }

    override suspend fun initialize() {
        _settings.value = localStore.readSettings()
        demoDelegate.initialize()
        val sessionUser = runCatching { client.auth.currentUserOrNull() }.getOrNull()
        if (sessionUser != null) {
            usingDemoMode = false
            val profile = fetchOrCreateProfile(
                userId = sessionUser.id,
                email = sessionUser.email.orEmpty()
            )
            if (profile != null) {
                _authState.value = AuthState.Authenticated(user = profile, isDemoMode = false)
                refreshFeed()
                startRealtimeSubscription()
            } else {
                _authState.value = AuthState.Unauthenticated
            }
        } else {
            _authState.value = AuthState.Unauthenticated
        }
    }

    override suspend fun signIn(email: String, password: String): Result<UserProfile> {
        Validators.validateEmail(email)?.let { return Result.failure(IllegalArgumentException(it)) }
        Validators.validatePassword(password)?.let { return Result.failure(IllegalArgumentException(it)) }

        return runCatching {
            usingDemoMode = false
            client.auth.signInWith(Email) {
                this.email = email.trim()
                this.password = password
            }
            val authUser = client.auth.currentUserOrNull()
                ?: error("Sign-in succeeded but no user session was returned.")
            val profile = fetchOrCreateProfile(authUser.id, authUser.email.orEmpty())
                ?: error("Unable to load user profile.")
            setOnlineStatus(true)
            _authState.value = AuthState.Authenticated(user = profile, isDemoMode = false)
            refreshFeed()
            startRealtimeSubscription()
            profile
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

        return runCatching {
            usingDemoMode = false
            val cleanUsername = Validators.normalizeUsername(username)
            client.auth.signUpWith(Email) {
                this.email = email.trim()
                this.password = password
                data = buildJsonObject {
                    put("name", name.trim())
                    put("username", cleanUsername)
                }
            }
            val authUser = client.auth.currentUserOrNull()
                ?: error("Account created! Verify your email to sign in.")
            val profileDto = ProfileDto(
                id = authUser.id,
                name = name.trim(),
                username = cleanUsername,
                email = email.trim().lowercase(),
                bio = "New on Ping! Sharing what I'm up to.",
                isOnline = true,
                lastSeen = TimeFormatter.formatEpochMillisToIso(System.currentTimeMillis())
            )
            client.postgrest.from("profiles").upsert(profileDto)
            val profile = profileDto.toDomain()
            _authState.value = AuthState.Authenticated(user = profile, isDemoMode = false)
            refreshFeed()
            startRealtimeSubscription()
            profile
        }
    }

    override suspend fun enterDemoMode(): Result<UserProfile> {
        stopRealtimeSubscription()
        usingDemoMode = true
        return demoDelegate.enterDemoMode()
    }

    override suspend fun signOut(): Result<Unit> {
        if (usingDemoMode) {
            usingDemoMode = false
            demoDelegate.signOut()
            _authState.value = AuthState.Unauthenticated
            return Result.success(Unit)
        }
        return runCatching {
            stopRealtimeSubscription()
            runCatching { setOnlineStatus(false) }
            client.auth.signOut()
            _statuses.value = emptyList()
            _friends.value = emptyList()
            _notifications.value = emptyList()
            _authState.value = AuthState.Unauthenticated
        }
    }

    override suspend fun refreshFeed(): Result<Unit> {
        if (usingDemoMode) return demoDelegate.refreshFeed()
        val currentUser = currentAuthenticatedUser() ?: return Result.success(Unit)

        return runCatching {
            val profiles = client.postgrest.from("profiles")
                .select()
                .decodeList<ProfileDto>()
            val profileMap = profiles.associateBy { it.id }

            val friendships = client.postgrest.from("friendships")
                .select {
                    filter { eq("user_id", currentUser.id) }
                }
                .decodeList<FriendshipDto>()
            val friendIds = friendships.map { it.friendId }.toSet()

            val rawStatuses = client.postgrest.from("statuses")
                .select {
                    order("created_at", Order.DESCENDING)
                }
                .decodeList<StatusDto>()

            val rawReactions = client.postgrest.from("reactions")
                .select()
                .decodeList<ReactionDto>()
            val reactionsByStatus = rawReactions.groupBy { it.statusId }

            val mappedStatuses = rawStatuses.map { dto ->
                val author = profileMap[dto.userId]
                val statusReactions = reactionsByStatus[dto.id].orEmpty()
                val counts = statusReactions.groupingBy { it.emoji }.eachCount()
                val mine = statusReactions.filter { it.userId == currentUser.id }.map { it.emoji }.toSet()
                Status(
                    id = dto.id.orEmpty(),
                    userId = dto.userId,
                    content = dto.content,
                    emoji = dto.emoji,
                    imageUrl = dto.imageUrl,
                    createdAt = TimeFormatter.parseIsoToEpochMillis(dto.createdAt),
                    tags = dto.tags,
                    authorName = author?.name ?: "Ping User",
                    authorUsername = author?.username ?: "user",
                    authorAvatarUrl = author?.profilePicUrl,
                    authorIsOnline = author?.isOnline ?: false,
                    reactions = counts,
                    userReactions = mine,
                    accentColorHex = dto.accentColorHex
                )
            }
            _statuses.value = mappedStatuses

            val latestStatusByUser = mappedStatuses.groupBy { it.userId }.mapValues { it.value.firstOrNull() }
            _friends.value = profiles
                .filter { it.id != currentUser.id }
                .map { dto ->
                    val latest = latestStatusByUser[dto.id]
                    Friend(
                        id = dto.id,
                        name = dto.name,
                        username = dto.username,
                        profilePicUrl = dto.profilePicUrl,
                        isOnline = dto.isOnline,
                        lastSeen = TimeFormatter.parseIsoToEpochMillis(dto.lastSeen),
                        bio = dto.bio,
                        currentActivity = latest?.content,
                        currentEmoji = latest?.emoji,
                        isFriend = dto.id in friendIds
                    )
                }

            val rawNotifications = client.postgrest.from("notifications")
                .select {
                    filter { eq("user_id", currentUser.id) }
                    order("created_at", Order.DESCENDING)
                }
                .decodeList<NotificationDto>()

            _notifications.value = rawNotifications.map { dto ->
                Notification(
                    id = dto.id.orEmpty(),
                    userId = dto.userId,
                    type = runCatching { NotificationType.valueOf(dto.type) }.getOrDefault(NotificationType.CUSTOM),
                    message = dto.message,
                    createdAt = TimeFormatter.parseIsoToEpochMillis(dto.createdAt),
                    isRead = dto.isRead,
                    actorName = dto.actorName,
                    relatedStatusId = dto.relatedStatusId
                )
            }
        }
    }

    override suspend fun postStatus(
        content: String,
        emoji: String?,
        tags: List<String>,
        imageUriString: String?,
        accentColorHex: Long?
    ): Result<Status> {
        if (usingDemoMode) {
            return demoDelegate.postStatus(content, emoji, tags, imageUriString, accentColorHex)
        }
        Validators.validateStatusContent(content)?.let {
            return Result.failure(IllegalArgumentException(it))
        }
        val currentUser = currentAuthenticatedUser()
            ?: return Result.failure(IllegalStateException("Please sign in first"))

        return runCatching {
            val uploadedUrl = imageUriString?.let { uploadImageIfLocal(currentUser.id, it) }
            val cleanTags = tags
                .map(Validators::normalizeTag)
                .filter { it.isNotEmpty() }
                .distinct()
                .take(Validators.MAX_TAGS_PER_STATUS)

            val inserted = client.postgrest.from("statuses")
                .insert(
                    StatusDto(
                        userId = currentUser.id,
                        content = content.trim(),
                        emoji = emoji?.ifBlank { null },
                        imageUrl = uploadedUrl,
                        tags = cleanTags,
                        accentColorHex = accentColorHex
                    )
                ) {
                    select()
                }
                .decodeSingle<StatusDto>()

            refreshFeed()
            Status(
                id = inserted.id.orEmpty(),
                userId = currentUser.id,
                content = inserted.content,
                emoji = inserted.emoji,
                imageUrl = inserted.imageUrl,
                createdAt = TimeFormatter.parseIsoToEpochMillis(inserted.createdAt)
                    .takeIf { it > 0L } ?: System.currentTimeMillis(),
                tags = inserted.tags,
                authorName = currentUser.name,
                authorUsername = currentUser.username,
                authorAvatarUrl = currentUser.profilePicUrl,
                authorIsOnline = currentUser.isOnline,
                accentColorHex = inserted.accentColorHex
            )
        }
    }

    override suspend fun deleteStatus(statusId: String): Result<Unit> {
        if (usingDemoMode) return demoDelegate.deleteStatus(statusId)
        return runCatching {
            client.postgrest.from("statuses").delete {
                filter { eq("id", statusId) }
            }
            _statuses.value = _statuses.value.filterNot { it.id == statusId }
        }
    }

    override suspend fun toggleReaction(statusId: String, emoji: String): Result<Unit> {
        if (usingDemoMode) return demoDelegate.toggleReaction(statusId, emoji)
        val currentUser = currentAuthenticatedUser()
            ?: return Result.failure(IllegalStateException("Please sign in first"))

        return runCatching {
            val target = _statuses.value.find { it.id == statusId }
            val alreadyReacted = target?.userReactions?.contains(emoji) == true
            if (alreadyReacted) {
                client.postgrest.from("reactions").delete {
                    filter {
                        eq("status_id", statusId)
                        eq("user_id", currentUser.id)
                        eq("emoji", emoji)
                    }
                }
            } else {
                client.postgrest.from("reactions").insert(
                    ReactionDto(
                        statusId = statusId,
                        userId = currentUser.id,
                        emoji = emoji
                    )
                )
            }
            refreshFeed()
        }
    }

    override suspend fun addFriend(name: String, username: String): Result<Friend> {
        if (usingDemoMode) return demoDelegate.addFriend(name, username)
        val currentUser = currentAuthenticatedUser()
            ?: return Result.failure(IllegalStateException("Please sign in first"))
        val cleanUsername = Validators.normalizeUsername(username)

        return runCatching {
            val match = client.postgrest.from("profiles")
                .select {
                    filter { eq("username", cleanUsername) }
                }
                .decodeList<ProfileDto>()
                .firstOrNull()
                ?: throw NoSuchElementException("No Ping user found with @$cleanUsername")

            if (match.id == currentUser.id) {
                throw IllegalArgumentException("You can't add yourself as a friend")
            }
            client.postgrest.from("friendships").insert(
                FriendshipDto(userId = currentUser.id, friendId = match.id)
            )
            refreshFeed()
            _friends.value.first { it.id == match.id }
        }
    }

    override suspend fun addExistingFriend(friendId: String): Result<Friend> {
        if (usingDemoMode) return demoDelegate.addExistingFriend(friendId)
        val currentUser = currentAuthenticatedUser()
            ?: return Result.failure(IllegalStateException("Please sign in first"))

        return runCatching {
            client.postgrest.from("friendships").insert(
                FriendshipDto(userId = currentUser.id, friendId = friendId)
            )
            refreshFeed()
            _friends.value.first { it.id == friendId }
        }
    }

    override suspend fun removeFriend(friendId: String): Result<Unit> {
        if (usingDemoMode) return demoDelegate.removeFriend(friendId)
        val currentUser = currentAuthenticatedUser()
            ?: return Result.failure(IllegalStateException("Please sign in first"))

        return runCatching {
            client.postgrest.from("friendships").delete {
                filter {
                    eq("user_id", currentUser.id)
                    eq("friend_id", friendId)
                }
            }
            refreshFeed()
        }
    }

    override suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        if (usingDemoMode) return demoDelegate.markNotificationRead(notificationId)
        return runCatching {
            client.postgrest.from("notifications").update({
                set("is_read", true)
            }) {
                filter { eq("id", notificationId) }
            }
            _notifications.value = _notifications.value.map {
                if (it.id == notificationId) it.copy(isRead = true) else it
            }
        }
    }

    override suspend fun markAllNotificationsRead(): Result<Unit> {
        if (usingDemoMode) return demoDelegate.markAllNotificationsRead()
        val currentUser = currentAuthenticatedUser() ?: return Result.success(Unit)
        return runCatching {
            client.postgrest.from("notifications").update({
                set("is_read", true)
            }) {
                filter { eq("user_id", currentUser.id) }
            }
            _notifications.value = _notifications.value.map { it.copy(isRead = true) }
        }
    }

    override suspend fun dismissNotification(notificationId: String): Result<Unit> {
        if (usingDemoMode) return demoDelegate.dismissNotification(notificationId)
        return runCatching {
            client.postgrest.from("notifications").delete {
                filter { eq("id", notificationId) }
            }
            _notifications.value = _notifications.value.filterNot { it.id == notificationId }
        }
    }

    override suspend fun updateProfile(
        name: String,
        username: String,
        bio: String,
        profilePicUrl: String?
    ): Result<UserProfile> {
        if (usingDemoMode) return demoDelegate.updateProfile(name, username, bio, profilePicUrl)
        Validators.validateDisplayName(name)?.let { return Result.failure(IllegalArgumentException(it)) }
        Validators.validateUsername(username)?.let { return Result.failure(IllegalArgumentException(it)) }
        val currentUser = currentAuthenticatedUser()
            ?: return Result.failure(IllegalStateException("Please sign in first"))

        return runCatching {
            val uploadedAvatar = profilePicUrl?.let { uploadImageIfLocal(currentUser.id, it, folder = "avatars") }
            val cleanUsername = Validators.normalizeUsername(username)
            val cleanBio = Validators.sanitizeBio(bio)
            client.postgrest.from("profiles").update({
                set("name", name.trim())
                set("username", cleanUsername)
                set("bio", cleanBio)
                set("profile_pic_url", uploadedAvatar)
            }) {
                filter { eq("id", currentUser.id) }
            }
            val updated = currentUser.copy(
                name = name.trim(),
                username = cleanUsername,
                bio = cleanBio,
                profilePicUrl = uploadedAvatar
            )
            _authState.value = AuthState.Authenticated(user = updated, isDemoMode = false)
            refreshFeed()
            updated
        }
    }

    override suspend fun setOnlineStatus(isOnline: Boolean): Result<Unit> {
        if (usingDemoMode) return demoDelegate.setOnlineStatus(isOnline)
        val currentUser = currentAuthenticatedUser() ?: return Result.success(Unit)
        return runCatching {
            client.postgrest.from("profiles").update({
                set("is_online", isOnline)
                set("last_seen", TimeFormatter.formatEpochMillisToIso(System.currentTimeMillis()))
            }) {
                filter { eq("id", currentUser.id) }
            }
            _authState.value = AuthState.Authenticated(
                user = currentUser.copy(isOnline = isOnline),
                isDemoMode = false
            )
        }
    }

    override suspend fun updateSettings(settings: AppSettings): Result<Unit> {
        localStore.writeSettings(settings)
        _settings.value = settings
        return if (usingDemoMode) demoDelegate.updateSettings(settings) else Result.success(Unit)
    }

    override suspend fun resetDemoData(): Result<Unit> {
        return demoDelegate.resetDemoData()
    }

    private fun currentAuthenticatedUser(): UserProfile? {
        return (_authState.value as? AuthState.Authenticated)?.user
    }

    private suspend fun fetchOrCreateProfile(userId: String, email: String): UserProfile? {
        return runCatching {
            val existing = client.postgrest.from("profiles")
                .select {
                    filter { eq("id", userId) }
                }
                .decodeList<ProfileDto>()
                .firstOrNull()
            if (existing != null) {
                existing.toDomain()
            } else {
                val baseName = email.substringBefore("@").ifBlank { "Ping User" }
                val baseUsername = Validators.normalizeUsername(baseName).ifBlank { "user_${userId.take(6)}" }
                val dto = ProfileDto(
                    id = userId,
                    name = baseName.replaceFirstChar { it.uppercase() },
                    username = baseUsername,
                    email = email,
                    isOnline = true,
                    lastSeen = TimeFormatter.formatEpochMillisToIso(System.currentTimeMillis())
                )
                client.postgrest.from("profiles").upsert(dto)
                dto.toDomain()
            }
        }.getOrNull()
    }

    private suspend fun uploadImageIfLocal(
        userId: String,
        uriString: String,
        folder: String = "statuses"
    ): String = withContext(Dispatchers.IO) {
        if (uriString.startsWith("http://") || uriString.startsWith("https://")) {
            return@withContext uriString
        }
        val uri = Uri.parse(uriString)
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Could not read selected image")
        val path = "$folder/$userId/${UUID.randomUUID()}.jpg"
        val bucket = client.storage.from("status-images")
        bucket.upload(path, bytes) {
            upsert = true
        }
        bucket.publicUrl(path)
    }

    private fun startRealtimeSubscription() {
        stopRealtimeSubscription()
        realtimeJob = scope.launch {
            runCatching {
                val channel = client.realtime.channel("public:statuses")
                channel.postgresChangeFlow<PostgresAction>(schema = "public") {
                    table = "statuses"
                }.onEach {
                    refreshFeed()
                }.catch {
                    // Silently ignore transient realtime disconnects
                }.launchIn(this)
                channel.subscribe()
            }
        }
    }

    private fun stopRealtimeSubscription() {
        realtimeJob?.cancel()
        realtimeJob = null
    }

    private fun ProfileDto.toDomain(): UserProfile = UserProfile(
        id = id,
        name = name,
        username = username,
        email = email,
        bio = bio,
        profilePicUrl = profilePicUrl,
        isOnline = isOnline,
        lastSeen = TimeFormatter.parseIsoToEpochMillis(lastSeen)
    )
}
