package com.nursingexam.mcq.auth

/** Input checks done on the phone before anything is sent to Firebase. */
object AuthValidation {
    const val MIN_PASSWORD = 8
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$")

    fun email(email: String): String? = when {
        email.isEmpty() -> "Please enter your email address."
        !EMAIL_REGEX.matches(email) -> "That doesn't look like a valid email address."
        else -> null
    }

    fun newPassword(password: String, confirm: String): String? = when {
        password.length < MIN_PASSWORD -> "Password must be at least $MIN_PASSWORD characters."
        password != confirm -> "The two passwords do not match."
        else -> null
    }
}