package com.example.ping.presentation.friends

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ping.domain.model.Friend
import com.example.ping.domain.repository.PingRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FriendsUiState(
    val query: String = "",
    val friends: List<Friend> = emptyList(),
    val suggested: List<Friend> = emptyList(),
    val onlineCount: Int = 0,
    val totalFriendCount: Int = 0,
    val snackbarMessage: String? = null
)

class FriendsViewModel(
    private val repository: PingRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val snackbarMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<FriendsUiState> = combine(
        repository.friends,
        searchQuery,
        snackbarMessage
    ) { allPeople, query, message ->
        val trimmed = query.trim().lowercase()
        val matches = if (trimmed.isEmpty()) {
            allPeople
        } else {
            allPeople.filter {
                it.name.lowercase().contains(trimmed) ||
                    it.username.lowercase().contains(trimmed) ||
                    it.currentActivity.orEmpty().lowercase().contains(trimmed)
            }
        }
        val currentFriends = allPeople.filter { it.isFriend }
        FriendsUiState(
            query = query,
            friends = matches.filter { it.isFriend }
                .sortedWith(compareByDescending<Friend> { it.isOnline }.thenByDescending { it.lastSeen }),
            suggested = matches.filterNot { it.isFriend }
                .sortedByDescending { it.isOnline },
            onlineCount = currentFriends.count { it.isOnline },
            totalFriendCount = currentFriends.size,
            snackbarMessage = message
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FriendsUiState()
    )

    fun onQueryChange(value: String) {
        searchQuery.value = value
    }

    fun addFriend(name: String, username: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            val result = repository.addFriend(name, username)
            if (result.isSuccess) {
                snackbarMessage.value = "Added ${result.getOrNull()?.name ?: username} to your circle"
                onSuccess()
            } else {
                snackbarMessage.value = result.exceptionOrNull()?.message ?: "Could not add friend"
            }
        }
    }

    fun addSuggested(friendId: String) {
        viewModelScope.launch {
            val result = repository.addExistingFriend(friendId)
            snackbarMessage.value = if (result.isSuccess) {
                "Added ${result.getOrNull()?.name ?: "friend"}"
            } else {
                result.exceptionOrNull()?.message ?: "Could not add friend"
            }
        }
    }

    fun removeFriend(friendId: String, friendName: String) {
        viewModelScope.launch {
            val result = repository.removeFriend(friendId)
            snackbarMessage.value = if (result.isSuccess) {
                "Removed $friendName"
            } else {
                result.exceptionOrNull()?.message ?: "Could not remove friend"
            }
        }
    }

    fun consumeSnackbar() {
        snackbarMessage.value = null
    }

    class Factory(private val repository: PingRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = FriendsViewModel(repository) as T
    }
}
