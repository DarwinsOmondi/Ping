package com.example.ping.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ping.domain.model.AppSettings
import com.example.ping.domain.model.AuthState
import com.example.ping.domain.model.BackendMode
import com.example.ping.domain.model.ThemeMode
import com.example.ping.domain.repository.PingRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val backendMode: BackendMode = BackendMode.DEMO_LOCAL,
    val isDemoSession: Boolean = true,
    val userEmail: String = "",
    val snackbarMessage: String? = null
)

class SettingsViewModel(
    private val repository: PingRepository
) : ViewModel() {

    private val snackbarMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SettingsUiState> = combine(
        repository.settings,
        repository.authState,
        snackbarMessage
    ) { settings, auth, message ->
        val authenticated = auth as? AuthState.Authenticated
        SettingsUiState(
            settings = settings,
            backendMode = repository.backendMode,
            isDemoSession = authenticated?.isDemoMode ?: true,
            userEmail = authenticated?.user?.email.orEmpty(),
            snackbarMessage = message
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(backendMode = repository.backendMode)
    )

    fun setThemeMode(mode: ThemeMode) {
        update { it.copy(themeMode = mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        update { it.copy(dynamicColor = enabled) }
    }

    fun setNotifyFriendOnline(enabled: Boolean) {
        update { it.copy(notifyFriendOnline = enabled) }
    }

    fun setNotifyNewStatus(enabled: Boolean) {
        update { it.copy(notifyNewStatus = enabled) }
    }

    fun setNotifyReactions(enabled: Boolean) {
        update { it.copy(notifyReactions = enabled) }
    }

    fun resetDemoData() {
        viewModelScope.launch {
            val result = repository.resetDemoData()
            snackbarMessage.value = if (result.isSuccess) {
                "Demo data restored"
            } else {
                result.exceptionOrNull()?.message ?: "Could not reset demo data"
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            repository.signOut()
        }
    }

    fun consumeSnackbar() {
        snackbarMessage.value = null
    }

    private fun update(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            val updated = transform(repository.settings.value)
            repository.updateSettings(updated)
        }
    }

    class Factory(private val repository: PingRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = SettingsViewModel(repository) as T
    }
}
