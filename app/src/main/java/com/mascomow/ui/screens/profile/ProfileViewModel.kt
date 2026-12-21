package com.mascomow.ui.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mascomow.data.local.entity.DogWithReputation
import com.mascomow.data.local.entity.DogSize
import com.mascomow.R
import com.mascomow.device.LocationProvider
import com.mascomow.data.preferences.SearchLocationSettings
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import com.mascomow.data.repository.AuthRepository
import com.mascomow.data.repository.DogRepository
import com.mascomow.data.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DogDraft(
    val id: Long,
    val name: String,
    val breed: String,
    val size: DogSize,
    val photoName: String,
    val photoUri: String?,
)

data class ProfileEditorState(
    val draft: DogDraft? = null,
    val saving: Boolean = false,
    val errorRes: Int? = null,
    val saved: Boolean = false,
)

data class LocationDraft(val query: String = "", val latitude: String = "", val longitude: String = "")
data class LocationEditorState(
    val draft: LocationDraft? = null,
    val searching: Boolean = false,
    val saving: Boolean = false,
    val errorRes: Int? = null,
    val saved: Boolean = false,
)

data class ProfileUiState(
    val isLoading: Boolean = true,
    val userName: String = "",
    val myDog: DogWithReputation? = null,
    val searchRadiusKm: Int = 10,
    val notificationsEnabled: Boolean = true,
    val loggedOut: Boolean = false,
    val searchLocation: SearchLocationSettings = SearchLocationSettings(),
    val locationEditor: LocationEditorState = LocationEditorState(),
    val editor: ProfileEditorState = ProfileEditorState(),
)

/**
 * ViewModel del perfil: junta usuario, mi perro y ajustes en un único estado,
 * y ofrece las acciones: cambiar radio, activar/desactivar notificaciones y cerrar sesión.
 */
class ProfileViewModel(
    private val authRepository: AuthRepository,
    private val dogRepository: DogRepository,
    private val settingsRepository: SettingsRepository,
    private val locationProvider: LocationProvider,
) : ViewModel() {

    // Estado local solo para "he cerrado sesión"; el resto viene de la base de datos y del DataStore
    private val loggedOut = MutableStateFlow(false)

    private val editor = MutableStateFlow(ProfileEditorState())
    private val locationEditor = MutableStateFlow(LocationEditorState())
    // Los formularios se exponen directamente: un combine intermedio puede perder teclas rápidas.
    val editorState: StateFlow<ProfileEditorState> = editor.asStateFlow()
    val locationEditorState: StateFlow<LocationEditorState> = locationEditor.asStateFlow()
    private var locationSearchJob: Job? = null

    private val profile = combine(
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
    }

    val uiState: StateFlow<ProfileUiState> = combine(
        profile, settingsRepository.searchLocation,
    ) { state, location -> state.copy(searchLocation = location) }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProfileUiState(),
    )

    fun onEditDog() {
        val dog = uiState.value.myDog?.dog ?: return
        editor.value = ProfileEditorState(draft = DogDraft(dog.id, dog.name, dog.breed,
            dog.size, dog.photoName, dog.photoUri))
    }

    fun onDraftChange(draft: DogDraft) {
        if (!editor.value.saving) editor.update { it.copy(draft = draft, errorRes = null) }
    }

    fun onCancelEdit() {
        if (!editor.value.saving) editor.value = ProfileEditorState()
    }

    fun onPhotoError() { editor.update { it.copy(errorRes = R.string.profile_photo_error) } }

    fun onSaveDog() {
        val draft = editor.value.draft ?: return
        if (editor.value.saving) return
        if (draft.name.isBlank() || draft.breed.isBlank()) {
            editor.update { it.copy(errorRes = R.string.profile_required) }
            return
        }
        editor.update { it.copy(saving = true, errorRes = null) }
        viewModelScope.launch {
            try {
                dogRepository.updateMyDog(draft.id, draft.name, draft.breed, draft.size,
                    draft.photoName, draft.photoUri)
                editor.value = ProfileEditorState(saved = true)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                editor.update { it.copy(saving = false, errorRes = R.string.profile_save_error) }
            }
        }
    }

    fun onUseManualLocationChange(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setUseManualLocation(enabled) }
    }

    fun onEditLocation() {
        val location = uiState.value.searchLocation
        locationEditor.value = LocationEditorState(draft = LocationDraft(location.label,
            location.latitude.toString(), location.longitude.toString()))
    }

    fun onLocationDraftChange(draft: LocationDraft) {
        if (locationEditor.value.saving) return
        locationSearchJob?.cancel()
        locationEditor.update { it.copy(draft = draft, searching = false, errorRes = null) }
    }

    fun onCancelLocation() {
        if (locationEditor.value.saving) return
        locationSearchJob?.cancel()
        locationEditor.value = LocationEditorState()
    }

    fun onFindLocation() {
        val draft = locationEditor.value.draft ?: return
        locationSearchJob?.cancel()
        locationEditor.update { it.copy(searching = true, errorRes = null) }
        locationSearchJob = viewModelScope.launch {
            try {
                val found = locationProvider.findLocation(draft.query)
                locationEditor.update { it.copy(searching = false,
                    errorRes = if (found == null) R.string.location_search_error else null,
                    draft = if (found == null) draft else LocationDraft(found.label,
                        found.location.latitude.toString(), found.location.longitude.toString())) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                locationEditor.update { it.copy(searching = false, errorRes = R.string.location_search_error) }
            }
        }
    }

    fun onSaveLocation() {
        val state = locationEditor.value
        val draft = state.draft ?: return
        if (state.searching || state.saving) return
        val latitude = draft.latitude.trim().replace(',', '.').toDoubleOrNull()
        val longitude = draft.longitude.trim().replace(',', '.').toDoubleOrNull()
        if (latitude == null || !latitude.isFinite() || latitude !in -90.0..90.0 ||
            longitude == null || !longitude.isFinite() || longitude !in -180.0..180.0) {
            locationEditor.update { it.copy(errorRes = R.string.location_invalid_coordinates) }
            return
        }
        locationEditor.update { it.copy(saving = true, errorRes = null) }
        viewModelScope.launch {
            try {
                settingsRepository.saveManualLocation(latitude, longitude,
                    draft.query.trim().ifBlank { "%.4f, %.4f".format(latitude, longitude) })
                locationEditor.value = LocationEditorState(saved = true)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                locationEditor.update { it.copy(saving = false, errorRes = R.string.location_save_error) }
            }
        }
    }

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
