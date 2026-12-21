package com.example.ping.presentation.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ping.domain.model.Notification
import com.example.ping.domain.repository.PingRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class NotificationFilter {
    ALL,
    UNREAD
}

data class NotificationsUiState(
    val items: List<Notification> = emptyList(),
    val unreadCount: Int = 0,
    val activeFilter: NotificationFilter = NotificationFilter.ALL
)

class NotificationsViewModel(
    private val repository: PingRepository
) : ViewModel() {

    private val activeFilter = MutableStateFlow(NotificationFilter.ALL)

    val uiState: StateFlow<NotificationsUiState> = combine(
        repository.notifications,
        activeFilter
    ) { notifications, filter ->
        val filtered = when (filter) {
            NotificationFilter.ALL -> notifications
            NotificationFilter.UNREAD -> notifications.filterNot { it.isRead }
        }
        NotificationsUiState(
            items = filtered,
            unreadCount = notifications.count { !it.isRead },
            activeFilter = filter
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = NotificationsUiState()
    )

    fun setFilter(filter: NotificationFilter) {
        activeFilter.value = filter
    }

    fun markRead(notificationId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(notificationId)
        }
    }

    fun markAllRead() {
        viewModelScope.launch {
            repository.markAllNotificationsRead()
        }
    }

    fun dismiss(notificationId: String) {
        viewModelScope.launch {
            repository.dismissNotification(notificationId)
        }
    }

    class Factory(private val repository: PingRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = NotificationsViewModel(repository) as T
    }
}
