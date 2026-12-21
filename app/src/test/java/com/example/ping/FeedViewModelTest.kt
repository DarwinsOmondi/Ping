package com.example.ping

import com.example.ping.data.local.LocalPingRepository
import com.example.ping.data.local.LocalSnapshot
import com.example.ping.data.local.LocalStore
import com.example.ping.domain.model.AppSettings
import com.example.ping.presentation.feed.FeedFilter
import com.example.ping.presentation.feed.FeedViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FeedViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val fixedNow = 1_700_000_000_000L

    private class MemoryStore : LocalStore {
        var snapshot: LocalSnapshot? = null
        var settings: AppSettings = AppSettings()
        override suspend fun readSnapshot(): LocalSnapshot? = snapshot
        override suspend fun writeSnapshot(snapshot: LocalSnapshot) {
            this.snapshot = snapshot
            this.settings = snapshot.settings
        }
        override suspend fun readSettings(): AppSettings = settings
        override suspend fun writeSettings(settings: AppSettings) { this.settings = settings }
        override suspend fun clearSnapshot() { snapshot = null }
    }

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun feedViewModel_groupsAndFiltersByTagAndFriends() = runTest {
        val repo = LocalPingRepository(MemoryStore(), clock = { fixedNow })
        repo.initialize()
        repo.enterDemoMode()

        val viewModel = FeedViewModel(repo, clock = { fixedNow })
        val collector = backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        val initial = viewModel.uiState.value
        assertTrue(initial.sections.isNotEmpty())
        assertTrue(initial.onlineFriends.isNotEmpty())
        assertTrue(initial.availableTags.contains("music"))

        viewModel.toggleTag("music")
        advanceUntilIdle()
        val tagged = viewModel.uiState.value
        assertEquals("music", tagged.selectedTag)
        val allItems = tagged.sections.flatMap { it.items }
        assertTrue(allItems.isNotEmpty())
        assertTrue(allItems.all { "music" in it.tags })

        // Toggling same tag clears it
        viewModel.toggleTag("music")
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.selectedTag)

        // Filter to friends only
        viewModel.setFilter(FeedFilter.FRIENDS)
        advanceUntilIdle()
        assertEquals(FeedFilter.FRIENDS, viewModel.uiState.value.activeFilter)
        assertTrue(viewModel.uiState.first().sections.isNotEmpty())

        collector.cancel()
    }
}
