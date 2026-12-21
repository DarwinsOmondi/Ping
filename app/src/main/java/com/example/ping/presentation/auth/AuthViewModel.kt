package com.example.ping.presentation.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ping.domain.model.BackendMode
import com.example.ping.domain.repository.PingRepository
import com.example.ping.domain.util.Validators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val isSignUpMode: Boolean = false,
    val name: String = "",
    val username: String = "",
    val email: String = "",
    val password: String = "",
    val passwordVisible: Boolean = false,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val backendMode: BackendMode = BackendMode.DEMO_LOCAL
)

class AuthViewModel(
    private val repository: PingRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AuthUiState(backendMode = repository.backendMode)
    )
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun toggleMode() {
        _uiState.update { it.copy(isSignUpMode = !it.isSignUpMode, errorMessage = null) }
    }

    fun onNameChange(value: String) {
        _uiState.update { it.copy(name = value, errorMessage = null) }
    }

    fun onUsernameChange(value: String) {
        _uiState.update { it.copy(username = value, errorMessage = null) }
    }

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, errorMessage = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, errorMessage = null) }
    }

    fun togglePasswordVisibility() {
        _uiState.update { it.copy(passwordVisible = !it.passwordVisible) }
    }

    fun submit() {
        val state = _uiState.value
        val validationError = if (state.isSignUpMode) {
            Validators.validateDisplayName(state.name)
                ?: Validators.validateUsername(state.username)
                ?: Validators.validateEmail(state.email)
                ?: Validators.validatePassword(state.password)
        } else {
            Validators.validateEmail(state.email)
                ?: Validators.validatePassword(state.password)
        }

        if (validationError != null) {
            _uiState.update { it.copy(errorMessage = validationError) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            val result = if (state.isSignUpMode) {
                repository.signUp(
                    name = state.name,
                    username = state.username,
                    email = state.email,
                    password = state.password
                )
            } else {
                repository.signIn(
                    email = state.email,
                    password = state.password
                )
            }
            _uiState.update { current ->
                current.copy(
                    isSubmitting = false,
                    errorMessage = result.exceptionOrNull()?.message
                )
            }
        }
    }

    fun continueInDemoMode() {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            val result = repository.enterDemoMode()
            _uiState.update { current ->
                current.copy(
                    isSubmitting = false,
                    errorMessage = result.exceptionOrNull()?.message
                )
            }
        }
    }

    class Factory(private val repository: PingRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = AuthViewModel(repository) as T
    }
}
