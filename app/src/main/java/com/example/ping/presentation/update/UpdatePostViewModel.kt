package com.example.ping.presentation.update

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ping.domain.model.PingMoods
import com.example.ping.domain.repository.PingRepository
import com.example.ping.domain.util.Validators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UpdatePostUiState(
    val content: String = "",
    val selectedEmoji: String? = "✨",
    val tagInput: String = "",
    val tags: List<String> = emptyList(),
    val selectedImageUri: String? = null,
    val selectedAccentColorHex: Long = PingMoods.accentPalette.first(),
    val isPosting: Boolean = false,
    val errorMessage: String? = null,
    val postedSuccessfully: Boolean = false
)

class UpdatePostViewModel(
    private val repository: PingRepository,
    initialEmoji: String? = null
) : ViewModel() {

    private val initialMood = PingMoods.presets.find { it.emoji == initialEmoji }

    private val _uiState = MutableStateFlow(
        UpdatePostUiState(
            selectedEmoji = initialEmoji?.ifBlank { null } ?: "✨",
            selectedAccentColorHex = initialMood?.accentColorHex ?: PingMoods.accentPalette.first(),
            tags = initialMood?.let { listOf(it.suggestedTag) } ?: emptyList()
        )
    )
    val uiState: StateFlow<UpdatePostUiState> = _uiState.asStateFlow()

    fun applyInitialEmoji(emoji: String?) {
        if (emoji.isNullOrBlank()) return
        val mood = PingMoods.presets.find { it.emoji == emoji }
        _uiState.update { state ->
            state.copy(
                selectedEmoji = emoji,
                selectedAccentColorHex = mood?.accentColorHex ?: state.selectedAccentColorHex,
                tags = if (mood != null && mood.suggestedTag !in state.tags && state.tags.size < Validators.MAX_TAGS_PER_STATUS) {
                    state.tags + mood.suggestedTag
                } else state.tags
            )
        }
    }

    fun onContentChange(value: String) {
        if (value.length <= Validators.MAX_STATUS_LENGTH) {
            _uiState.update { it.copy(content = value, errorMessage = null) }
        }
    }

    fun selectMood(emoji: String) {
        val mood = PingMoods.presets.find { it.emoji == emoji }
        _uiState.update { state ->
            val toggled = if (state.selectedEmoji == emoji) null else emoji
            state.copy(
                selectedEmoji = toggled,
                selectedAccentColorHex = mood?.accentColorHex ?: state.selectedAccentColorHex
            )
        }
    }

    fun applyTemplate(emoji: String, text: String) {
        val mood = PingMoods.presets.find { it.emoji == emoji }
        _uiState.update { state ->
            state.copy(
                content = text,
                selectedEmoji = emoji,
                selectedAccentColorHex = mood?.accentColorHex ?: state.selectedAccentColorHex,
                errorMessage = null
            )
        }
    }

    fun selectAccentColor(colorHex: Long) {
        _uiState.update { it.copy(selectedAccentColorHex = colorHex) }
    }

    fun onTagInputChange(value: String) {
        _uiState.update { it.copy(tagInput = value, errorMessage = null) }
    }

    fun addTag(rawTag: String = _uiState.value.tagInput) {
        val clean = Validators.normalizeTag(rawTag)
        if (clean.isEmpty()) return
        _uiState.update { state ->
            if (state.tags.size >= Validators.MAX_TAGS_PER_STATUS || clean in state.tags) {
                state.copy(tagInput = "")
            } else {
                state.copy(tags = state.tags + clean, tagInput = "")
            }
        }
    }

    fun removeTag(tag: String) {
        _uiState.update { state -> state.copy(tags = state.tags - tag) }
    }

    fun setImageUri(uriString: String?) {
        _uiState.update { it.copy(selectedImageUri = uriString, errorMessage = null) }
    }

    fun post() {
        val state = _uiState.value
        val pendingTags = if (state.tagInput.isNotBlank()) {
            val extra = Validators.normalizeTag(state.tagInput)
            if (extra.isNotEmpty() && extra !in state.tags && state.tags.size < Validators.MAX_TAGS_PER_STATUS) {
                state.tags + extra
            } else state.tags
        } else state.tags

        val validationError = Validators.validateStatusContent(state.content)
        if (validationError != null) {
            _uiState.update { it.copy(errorMessage = validationError) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isPosting = true, errorMessage = null) }
            val result = repository.postStatus(
                content = state.content,
                emoji = state.selectedEmoji,
                tags = pendingTags,
                imageUriString = state.selectedImageUri,
                accentColorHex = state.selectedAccentColorHex
            )
            if (result.isSuccess) {
                _uiState.value = UpdatePostUiState(postedSuccessfully = true)
            } else {
                _uiState.update {
                    it.copy(
                        isPosting = false,
                        errorMessage = result.exceptionOrNull()?.message ?: "Failed to post Ping"
                    )
                }
            }
        }
    }

    fun consumePostedFlag() {
        _uiState.update { it.copy(postedSuccessfully = false) }
    }

    class Factory(
        private val repository: PingRepository,
        private val initialEmoji: String? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            UpdatePostViewModel(repository, initialEmoji) as T
    }
}
