package com.example.ping.presentation.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ping.domain.model.AuthState
import com.example.ping.domain.model.Status
import com.example.ping.domain.model.UserProfile
import com.example.ping.domain.repository.PingRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProfileUiState(
    val user: UserProfile? = null,
    val myPosts: List<Status> = emptyList(),
    val friendCount: Int = 0,
    val totalReactionsReceived: Int = 0,
    val isSaving: Boolean = false,
    val snackbarMessage: String? = null
)

class ProfileViewModel(
    private val repository: PingRepository
) : ViewModel() {

    private val isSaving = MutableStateFlow(false)
    private val snackbarMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<ProfileUiState> = combine(
        repository.authState,
        repository.statuses,
        repository.friends,
        isSaving,
        snackbarMessage
    ) { auth, statuses, friends, saving, message ->
        val user = (auth as? AuthState.Authenticated)?.user
        val myPosts = if (user != null) statuses.filter { it.userId == user.id } else emptyList()
        ProfileUiState(
            user = user,
            myPosts = myPosts,
            friendCount = friends.count { it.isFriend },
            totalReactionsReceived = myPosts.sumOf { post -> post.reactions.values.sum() },
            isSaving = saving,
            snackbarMessage = message
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProfileUiState()
    )

    fun toggleOnline(isOnline: Boolean) {
        viewModelScope.launch {
            val result = repository.setOnlineStatus(isOnline)
            result.exceptionOrNull()?.let {
                snackbarMessage.value = it.message ?: "Failed to update status"
            }
        }
    }

    fun updateProfile(
        name: String,
        username: String,
        bio: String,
        profilePicUrl: String?,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            isSaving.value = true
            val result = repository.updateProfile(name, username, bio, profilePicUrl)
            isSaving.value = false
            if (result.isSuccess) {
                snackbarMessage.value = "Profile updated"
                onSuccess()
            } else {
                snackbarMessage.value = result.exceptionOrNull()?.message ?: "Could not update profile"
            }
        }
    }

    fun deleteStatus(statusId: String) {
        viewModelScope.launch {
            val result = repository.deleteStatus(statusId)
            snackbarMessage.value = if (result.isSuccess) {
                "Ping deleted"
            } else {
                result.exceptionOrNull()?.message ?: "Could not delete Ping"
            }
        }
    }

    fun consumeSnackbar() {
        snackbarMessage.value = null
    }

    class Factory(private val repository: PingRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = ProfileViewModel(repository) as T
    }
}
