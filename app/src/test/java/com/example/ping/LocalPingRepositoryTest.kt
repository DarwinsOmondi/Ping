package com.example.ping

import com.example.ping.data.local.LocalPingRepository
import com.example.ping.data.local.LocalSnapshot
import com.example.ping.data.local.LocalStore
import com.example.ping.domain.model.AppSettings
import com.example.ping.domain.model.AuthState
import com.example.ping.domain.model.ThemeMode
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeLocalStore : LocalStore {
    var savedSnapshot: LocalSnapshot? = null
    var savedSettings: AppSettings = AppSettings()

    override suspend fun readSnapshot(): LocalSnapshot? = savedSnapshot
    override suspend fun writeSnapshot(snapshot: LocalSnapshot) {
        savedSnapshot = snapshot
        savedSettings = snapshot.settings
    }

    override suspend fun readSettings(): AppSettings = savedSettings
    override suspend fun writeSettings(settings: AppSettings) {
        savedSettings = settings
    }

    override suspend fun clearSnapshot() {
        savedSnapshot = null
    }
}

class LocalPingRepositoryTest {

    private val fixedNow = 1_700_000_000_000L

    private fun createRepo(): Pair<LocalPingRepository, FakeLocalStore> {
        val store = FakeLocalStore()
        val repo = LocalPingRepository(store, clock = { fixedNow })
        return repo to store
    }

    @Test
    fun initialize_seedsDataAndStartsUnauthenticated() = runTest {
        val (repo, store) = createRepo()
        repo.initialize()

        assertTrue(repo.authState.value is AuthState.Unauthenticated)
        assertTrue(repo.statuses.value.isNotEmpty())
        assertTrue(repo.friends.value.isNotEmpty())
        assertNotNull(store.savedSnapshot)
    }

    @Test
    fun signUp_authenticatesAndCreatesWelcomeNotification() = runTest {
        val (repo, _) = createRepo()
        repo.initialize()

        val result = repo.signUp("Alex Kim", "@alex_k", "alex@ping.app", "password123")
        assertTrue(result.isSuccess)
        val auth = repo.authState.value as AuthState.Authenticated
        assertEquals("alex_k", auth.user.username)
        assertTrue(repo.notifications.value.first().message.contains("Welcome to Ping"))
    }

    @Test
    fun postAndDeleteStatus_updatesFeedAndPersists() = runTest {
        val (repo, store) = createRepo()
        repo.initialize()
        repo.enterDemoMode()

        val initialCount = repo.statuses.value.size
        val posted = repo.postStatus(
            content = "Testing my new status!",
            emoji = "💻",
            tags = listOf("#Coding", "kotlin!"),
            imageUriString = null,
            accentColorHex = 0xFF6C63FF
        ).getOrThrow()

        assertEquals(initialCount + 1, repo.statuses.value.size)
        assertEquals(listOf("coding", "kotlin"), posted.tags)
        assertEquals(posted.id, store.savedSnapshot?.statuses?.first()?.id)

        val deleteResult = repo.deleteStatus(posted.id)
        assertTrue(deleteResult.isSuccess)
        assertEquals(initialCount, repo.statuses.value.size)
    }

    @Test
    fun toggleReaction_incrementsAndDecrementsCounts() = runTest {
        val (repo, _) = createRepo()
        repo.initialize()
        repo.enterDemoMode()

        val target = repo.statuses.value.first { "😂" !in it.userReactions }
        val before = target.reactions["😂"] ?: 0

        repo.toggleReaction(target.id, "😂")
        val afterAdd = repo.statuses.value.first { it.id == target.id }
        assertEquals(before + 1, afterAdd.reactions["😂"])
        assertTrue("😂" in afterAdd.userReactions)

        repo.toggleReaction(target.id, "😂")
        val afterRemove = repo.statuses.value.first { it.id == target.id }
        assertEquals(before, afterRemove.reactions["😂"] ?: 0)
        assertFalse("😂" in afterRemove.userReactions)
    }

    @Test
    fun deleteStatus_blocksDeletingAnotherUsersStatus() = runTest {
        val (repo, _) = createRepo()
        repo.initialize()
        repo.enterDemoMode()

        val userId = (repo.authState.value as AuthState.Authenticated).user.id
        val otherStatus = repo.statuses.value.first { it.userId != userId }

        val result = repo.deleteStatus(otherStatus.id)
        assertTrue(result.isFailure)
    }

    @Test
    fun friendsAddAndRemove_updatesCircle() = runTest {
        val (repo, _) = createRepo()
        repo.initialize()
        repo.enterDemoMode()

        val added = repo.addFriend("Nadia", "@nadia_v").getOrThrow()
        assertTrue(repo.friends.value.any { it.id == added.id && it.isFriend })

        val duplicate = repo.addFriend("Nadia", "@nadia_v")
        assertTrue(duplicate.isFailure)

        repo.removeFriend(added.id)
        assertFalse(repo.friends.value.first { it.id == added.id }.isFriend)
    }

    @Test
    fun notificationsMarkReadAndDismiss_updateState() = runTest {
        val (repo, _) = createRepo()
        repo.initialize()
        repo.enterDemoMode()

        val unread = repo.notifications.value.first { !it.isRead }
        repo.markNotificationRead(unread.id)
        assertTrue(repo.notifications.value.first { it.id == unread.id }.isRead)

        repo.markAllNotificationsRead()
        assertTrue(repo.notifications.value.all { it.isRead })

        val countBefore = repo.notifications.value.size
        repo.dismissNotification(unread.id)
        assertEquals(countBefore - 1, repo.notifications.value.size)
    }

    @Test
    fun updateProfileAndSettings_propagateToStateAndStatuses() = runTest {
        val (repo, store) = createRepo()
        repo.initialize()
        repo.enterDemoMode()

        repo.updateProfile("Darwin K", "darwin_k", "Updated bio", null).getOrThrow()
        val auth = repo.authState.value as AuthState.Authenticated
        assertEquals("Darwin K", auth.user.name)
        assertEquals("darwin_k", auth.user.username)
        assertTrue(repo.statuses.value.filter { it.userId == auth.user.id }.all { it.authorName == "Darwin K" })

        val darkSettings = AppSettings(themeMode = ThemeMode.DARK, notifyReactions = false)
        repo.updateSettings(darkSettings)
        assertEquals(ThemeMode.DARK, repo.settings.value.themeMode)
        assertEquals(ThemeMode.DARK, store.savedSettings.themeMode)
    }
}
