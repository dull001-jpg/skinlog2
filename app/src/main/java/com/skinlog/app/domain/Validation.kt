package com.skinlog.app.domain

/** Each function returns an error message, or null when the input is acceptable. */
object Validation {
    private val email = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")

    fun name(value: String, field: String = "Name", max: Int = 80): String? = when {
        value.isBlank() -> "$field is required"
        value.trim().length > max -> "$field must be $max characters or fewer"
        else -> null
    }

    fun text(value: String, max: Int = 4000): String? =
        if (value.length > max) "Must be $max characters or fewer" else null

    fun email(value: String): String? = if (email.matches(value.trim())) null else "Enter a valid email"

    fun password(value: String): String? = if (value.length < 8) "Use at least 8 characters" else null

    fun postBody(value: String): String? = when {
        value.isBlank() -> "Write something first"
        value.trim().length > 1000 -> "Posts are limited to 1000 characters"
        else -> null
    }
}
