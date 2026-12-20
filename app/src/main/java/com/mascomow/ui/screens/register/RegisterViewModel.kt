package com.mascomow.ui.screens.register

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mascomow.R
import com.mascomow.data.local.entity.DogSize
import com.mascomow.data.repository.AuthRepository
import com.mascomow.data.repository.RegisterResult
import com.mascomow.ui.common.FormValidation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado del formulario de registro: datos de la persona y de su perro, con un posible error por campo. */
data class RegisterUiState(
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val dogName: String = "",
    val dogBreed: String = "",
    val dogSize: DogSize = DogSize.MEDIANO,
    @StringRes val nameError: Int? = null,
    @StringRes val emailError: Int? = null,
    @StringRes val passwordError: Int? = null,
    @StringRes val dogNameError: Int? = null,
    @StringRes val dogBreedError: Int? = null,
    val isLoading: Boolean = false,
    val registerSuccess: Boolean = false,
)

/** ViewModel del registro: valida el formulario y pide a [AuthRepository] crear usuario + perro. */
class RegisterViewModel(private val authRepository: AuthRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

    // Al escribir en un campo, se limpia su error para no mostrar mensajes obsoletos
    fun onNameChange(value: String) = _uiState.update { it.copy(name = value, nameError = null) }
    fun onEmailChange(value: String) = _uiState.update { it.copy(email = value, emailError = null) }
    fun onPasswordChange(value: String) = _uiState.update { it.copy(password = value, passwordError = null) }
    fun onDogNameChange(value: String) = _uiState.update { it.copy(dogName = value, dogNameError = null) }
    fun onDogBreedChange(value: String) = _uiState.update { it.copy(dogBreed = value, dogBreedError = null) }
    fun onDogSizeChange(size: DogSize) = _uiState.update { it.copy(dogSize = size) }

    fun onRegisterClick() {
        val current = _uiState.value
        val withErrors = current.copy(
            nameError = FormValidation.requiredError(current.name),
            emailError = FormValidation.emailError(current.email),
            passwordError = FormValidation.passwordError(current.password),
            dogNameError = FormValidation.requiredError(current.dogName),
            dogBreedError = FormValidation.requiredError(current.dogBreed),
        )
        val hasErrors = listOf(
            withErrors.nameError, withErrors.emailError, withErrors.passwordError,
            withErrors.dogNameError, withErrors.dogBreedError,
        ).any { it != null }
        if (hasErrors) {
            _uiState.value = withErrors
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val result = authRepository.register(
                name = current.name,
                email = current.email,
                password = current.password,
                dogName = current.dogName,
                dogBreed = current.dogBreed,
                dogSize = current.dogSize,
            )
            _uiState.update {
                when (result) {
                    RegisterResult.SUCCESS -> it.copy(isLoading = false, registerSuccess = true)
                    RegisterResult.EMAIL_ALREADY_USED ->
                        it.copy(isLoading = false, emailError = R.string.error_email_in_use)
                }
            }
        }
    }
}
