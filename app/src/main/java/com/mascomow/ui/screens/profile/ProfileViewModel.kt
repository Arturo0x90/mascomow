package com.mascomow.ui.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mascomow.data.local.entity.DogWithReputation
import com.mascomow.data.repository.AuthRepository
import com.mascomow.data.repository.DogRepository
import com.mascomow.data.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileUiState(
    val isLoading: Boolean = true,
    val userName: String = "",
    val myDog: DogWithReputation? = null,
    val searchRadiusKm: Int = 10,
    val notificationsEnabled: Boolean = true,
    val loggedOut: Boolean = false,
)

/**
 * ViewModel del perfil: junta usuario, mi perro y ajustes en un único estado,
 * y ofrece las acciones: cambiar radio, activar/desactivar notificaciones y cerrar sesión.
 */
class ProfileViewModel(
    private val authRepository: AuthRepository,
    dogRepository: DogRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    // Estado local solo para "he cerrado sesión"; el resto viene de la base de datos y del DataStore
    private val loggedOut = MutableStateFlow(false)

    val uiState: StateFlow<ProfileUiState> = combine(
        authRepository.observeLoggedUser(),
        dogRepository.observeMyDog(),
        settingsRepository.searchRadiusKm,
        settingsRepository.notificationsEnabled,
        loggedOut,
    ) { user, myDog, radiusKm, notificationsEnabled, isLoggedOut ->
        ProfileUiState(
            isLoading = false,
            userName = user?.name.orEmpty(),
            myDog = myDog,
            searchRadiusKm = radiusKm,
            notificationsEnabled = notificationsEnabled,
            loggedOut = isLoggedOut,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProfileUiState(),
    )

    fun onRadiusChange(radiusKm: Int) {
        viewModelScope.launch { settingsRepository.setSearchRadiusKm(radiusKm) }
    }

    fun onNotificationsChange(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setNotificationsEnabled(enabled) }
    }

    fun onLogoutClick() {
        viewModelScope.launch {
            authRepository.logout()
            loggedOut.update { true }
        }
    }
}
