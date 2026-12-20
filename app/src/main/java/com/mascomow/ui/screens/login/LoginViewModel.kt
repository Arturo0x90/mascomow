package com.mascomow.ui.screens.login

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mascomow.R
import com.mascomow.data.repository.AuthRepository
import com.mascomow.ui.common.FormValidation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Todo lo que la pantalla de login necesita pintar. Es inmutable: cada cambio crea una copia nueva. */
data class LoginUiState(
    val email: String = "",
    val password: String = "",
    @StringRes val emailError: Int? = null,
    @StringRes val passwordError: Int? = null,
    @StringRes val loginError: Int? = null, // "credenciales incorrectas"
    val isLoading: Boolean = false,
    val loginSuccess: Boolean = false,
)

/**
 * ViewModel del login. Guarda el estado del formulario (sobrevive a giros de pantalla)
 * y habla con [AuthRepository]. La pantalla solo llama a las funciones `onXxx` y pinta [uiState].
 */
class LoginViewModel(private val authRepository: AuthRepository) : ViewModel() {

    // _uiState se modifica solo aquí; fuera se expone como StateFlow de solo lectura
    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onEmailChange(email: String) {
        _uiState.update { it.copy(email = email, emailError = null, loginError = null) }
    }

    fun onPasswordChange(password: String) {
        _uiState.update { it.copy(password = password, passwordError = null, loginError = null) }
    }

    fun onLoginClick() {
        val current = _uiState.value
        val emailError = FormValidation.emailError(current.email)
        val passwordError = FormValidation.passwordError(current.password)
        if (emailError != null || passwordError != null) {
            _uiState.update { it.copy(emailError = emailError, passwordError = passwordError) }
            return // formulario inválido: no llamamos al repositorio
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, loginError = null) }
            val success = authRepository.login(current.email, current.password)
            _uiState.update {
                it.copy(
                    isLoading = false,
                    loginSuccess = success,
                    loginError = if (success) null else R.string.error_login_failed,
                )
            }
        }
    }
}
