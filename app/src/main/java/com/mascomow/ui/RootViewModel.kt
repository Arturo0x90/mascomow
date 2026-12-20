package com.mascomow.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mascomow.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** [isLoggedIn] es null mientras se lee el DataStore (unos milisegundos al arrancar). */
data class RootUiState(val isLoggedIn: Boolean? = null)

/**
 * ViewModel de la raíz: decide la pantalla inicial según haya o no sesión guardada.
 * Lee la sesión UNA vez (first()) al arrancar: el `startDestination` del NavHost no debe
 * cambiar después, la navegación posterior (login/logout) se hace con navigate().
 */
class RootViewModel(authRepository: AuthRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(RootUiState())
    val uiState: StateFlow<RootUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            _uiState.value = RootUiState(isLoggedIn = authRepository.loggedUserId.first() != null)
        }
    }
}
