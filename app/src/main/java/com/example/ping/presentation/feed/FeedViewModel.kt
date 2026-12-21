package com.example.ping.presentation.feed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ping.domain.model.AuthState
import com.example.ping.domain.model.Friend
import com.example.ping.domain.model.Status
import com.example.ping.domain.model.UserProfile
import com.example.ping.domain.repository.PingRepository
import com.example.ping.domain.util.TimeFormatter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class FeedFilter {
    ALL,
    FRIENDS
}

data class FeedSection(
    val title: String,
    val items: List<Status>
)

data class FeedUiState(
    val currentUser: UserProfile? = null,
    val isDemoMode: Boolean = true,
    val onlineFriends: List<Friend> = emptyList(),
    val sections: List<FeedSection> = emptyList(),
    val activeFilter: FeedFilter = FeedFilter.ALL,
    val selectedTag: String? = null,
    val availableTags: List<String> = emptyList(),
    val isRefreshing: Boolean = false,
    val snackbarMessage: String? = null
)

class FeedViewModel(
    private val repository: PingRepository,
    private val clock: () -> Long = { System.currentTimeMillis() }
) : ViewModel() {

    private val activeFilter = MutableStateFlow(FeedFilter.ALL)
    private val selectedTag = MutableStateFlow<String?>(null)
    private val isRefreshing = MutableStateFlow(false)
    private val snackbarMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<FeedUiState> = combine(
        repository.authState,
        repository.statuses,
        repository.friends,
        activeFilter,
        selectedTag
    ) { auth, statuses, friends, filter, tag ->
        val authenticated = auth as? AuthState.Authenticated
        val currentUser = authenticated?.user
        val friendIds = friends.filter { it.isFriend }.map { it.id }.toSet()

        val filtered = statuses.filter { status ->
            val matchesFilter = when (filter) {
                FeedFilter.ALL -> true
                FeedFilter.FRIENDS -> status.userId in friendIds || status.userId == currentUser?.id
            }
            val matchesTag = tag == null || status.tags.any { it.equals(tag, ignoreCase = true) }
            matchesFilter && matchesTag
        }

        val now = clock()
        val bucketOrder = listOf("Today", "Yesterday", "Earlier")
        val grouped = filtered.groupBy { TimeFormatter.formatDayBucket(it.createdAt, now) }
        val sections = bucketOrder.mapNotNull { label ->
            grouped[label]?.takeIf { it.isNotEmpty() }?.let { FeedSection(label, it) }
        }

        val popularTags = statuses
            .flatMap { it.tags }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key }
            .take(8)

        FeedUiState(
            currentUser = currentUser,
            isDemoMode = authenticated?.isDemoMode ?: true,
            onlineFriends = friends.filter { it.isFriend }.sortedByDescending { it.isOnline },
            sections = sections,
            activeFilter = filter,
            selectedTag = tag,
            availableTags = popularTags
        )
    }.combine(
        combine(isRefreshing, snackbarMessage) { refreshing, message -> refreshing to message }
    ) { state, (refreshing, message) ->
        state.copy(isRefreshing = refreshing, snackbarMessage = message)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FeedUiState()
    )

    fun setFilter(filter: FeedFilter) {
        activeFilter.value = filter
    }

    fun toggleTag(tag: String) {
        selectedTag.value = if (selectedTag.value.equals(tag, ignoreCase = true)) null else tag
    }

    fun clearTagFilter() {
        selectedTag.value = null
    }

    fun refresh() {
        viewModelScope.launch {
            isRefreshing.value = true
            val result = repository.refreshFeed()
            isRefreshing.value = false
            result.exceptionOrNull()?.let {
                snackbarMessage.value = it.message ?: "Failed to refresh feed"
            }
        }
    }

    fun toggleReaction(statusId: String, emoji: String) {
        viewModelScope.launch {
            val result = repository.toggleReaction(statusId, emoji)
            result.exceptionOrNull()?.let {
                snackbarMessage.value = it.message ?: "Couldn't update reaction"
            }
        }
    }

    fun deleteStatus(statusId: String) {
        viewModelScope.launch {
            val result = repository.deleteStatus(statusId)
            snackbarMessage.value = if (result.isSuccess) {
                "Ping deleted"
            } else {
                result.exceptionOrNull()?.message ?: "Couldn't delete Ping"
            }
        }
    }

    fun consumeSnackbar() {
        snackbarMessage.value = null
    }

    class Factory(private val repository: PingRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = FeedViewModel(repository) as T
    }
}