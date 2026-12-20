package com.mascomow.ui.common

import androidx.annotation.StringRes
import com.mascomow.R

/**
 * Validaciones básicas de formulario, compartidas por Login y Registro.
 * Cada función devuelve el id del texto de error (de strings.xml) o null si el valor es válido.
 * Así los ViewModels no necesitan un Context para mostrar mensajes.
 */
object FormValidation {

    private const val MIN_PASSWORD_LENGTH = 6

    // Algo@algo.algo: suficiente para una comprobación básica
    private val emailRegex = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")

    @StringRes
    fun emailError(email: String): Int? = when {
        email.isBlank() -> R.string.error_required
        !emailRegex.matches(email.trim()) -> R.string.error_email_invalid
        else -> null
    }

    @StringRes
    fun passwordError(password: String): Int? = when {
        password.isBlank() -> R.string.error_required
        password.length < MIN_PASSWORD_LENGTH -> R.string.error_password_short
        else -> null
    }

    @StringRes
    fun requiredError(value: String): Int? =
        if (value.isBlank()) R.string.error_required else null
}
