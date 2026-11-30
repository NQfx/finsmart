package com.finsmart.app.util

object Validator {

    private val EMAIL_RE = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun email(value: String): String? = when {
        value.isBlank() -> "Введите email"
        !value.matches(EMAIL_RE) -> "Некорректный email"
        else -> null
    }

    fun password(value: String): String? = when {
        value.isBlank() -> "Введите пароль"
        value.length < 8 -> "Пароль должен быть не короче 8 символов"
        else -> null
    }
}
