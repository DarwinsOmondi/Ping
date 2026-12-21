package com.example.ping.domain.util

object Validators {
    const val MAX_STATUS_LENGTH = 200
    const val MAX_BIO_LENGTH = 160
    const val MAX_TAGS_PER_STATUS = 5
    const val MIN_PASSWORD_LENGTH = 6

    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val USERNAME_REGEX = Regex("^[a-zA-Z0-9_]{3,20}$")

    fun validateEmail(email: String): String? {
        val trimmed = email.trim()
        return when {
            trimmed.isEmpty() -> "Email is required"
            !EMAIL_REGEX.matches(trimmed) -> "Enter a valid email address"
            else -> null
        }
    }

    fun validatePassword(password: String): String? {
        return when {
            password.isEmpty() -> "Password is required"
            password.length < MIN_PASSWORD_LENGTH -> "Password must be at least $MIN_PASSWORD_LENGTH characters"
            else -> null
        }
    }

    fun validateDisplayName(name: String): String? {
        val trimmed = name.trim()
        return when {
            trimmed.isEmpty() -> "Display name is required"
            trimmed.length < 2 -> "Name must be at least 2 characters"
            trimmed.length > 40 -> "Name must be 40 characters or fewer"
            else -> null
        }
    }

    fun validateUsername(username: String): String? {
        val cleaned = normalizeUsername(username)
        return when {
            cleaned.isEmpty() -> "Username is required"
            !USERNAME_REGEX.matches(cleaned) -> "Use 3–20 letters, numbers, or underscores"
            else -> null
        }
    }

    fun normalizeUsername(username: String): String {
        return username.trim().removePrefix("@").lowercase()
    }

    fun validateStatusContent(content: String): String? {
        val trimmed = content.trim()
        return when {
            trimmed.isEmpty() -> "Share what you're up to before posting"
            trimmed.length > MAX_STATUS_LENGTH -> "Keep your Ping under $MAX_STATUS_LENGTH characters"
            else -> null
        }
    }

    fun normalizeTag(rawTag: String): String {
        return rawTag
            .trim()
            .removePrefix("#")
            .lowercase()
            .replace(Regex("[^a-z0-9_]"), "")
            .take(20)
    }

    fun sanitizeBio(bio: String): String = bio.trim().take(MAX_BIO_LENGTH)
}
