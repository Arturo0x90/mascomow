package com.mascomow.ui.screens.meetups

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mascomow.data.local.entity.MeetupWithCreator
import com.mascomow.data.repository.MeetupRepository
import com.mascomow.data.repository.SettingsRepository
import com.mascomow.device.LocationProvider
import com.mascomow.device.UserLocation
import com.mascomow.device.NearbySearch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Situación de la ubicación del usuario. */
enum class LocationStatus {
    LOADING, // pidiendo la ubicación
    AVAILABLE, // tenemos la ubicación
    PERMISSION_DENIED, // el usuario no ha dado el permiso
    UNAVAILABLE, // hay permiso pero no se pudo obtener (GPS apagado, etc.)
}

/** Una quedada con su distancia al usuario (null si no hay ubicación). */
data class MeetupItem(val meetup: MeetupWithCreator, val distanceKm: Double?)

data class MeetupsUiState(
    val isLoading: Boolean = true,
    val locationStatus: LocationStatus = LocationStatus.LOADING,
    val myLocation: UserLocation? = null,
    val radiusKm: Int = 10,
    val useManualLocation: Boolean = true,
    val manualLocationLabel: String = "Murcia",
    val meetups: List<MeetupItem> = emptyList(),
)

/**
 * ViewModel de Quedadas. Combina las quedadas de la base de datos con la ubicación del usuario:
 *  - con ubicación: solo las que están dentro del radio de ajustes, de más cerca a más lejos;
 *  - sin ubicación: todas, por fecha, sin distancia.
 */
class MeetupsViewModel(
    meetupRepository: MeetupRepository,
    private val settingsRepository: SettingsRepository,
    private val locationProvider: LocationProvider,
) : ViewModel() {

    private val locationStatus = MutableStateFlow(LocationStatus.LOADING)
    fun onExpandRadius() { viewModelScope.launch { settingsRepository.setSearchRadiusKm(50) } }

    private val myLocation = MutableStateFlow<UserLocation?>(null)

    val uiState: StateFlow<MeetupsUiState> = combine(
        meetupRepository.observeMeetups(),
        settingsRepository.searchRadiusKm,
        myLocation,
        locationStatus,
        settingsRepository.searchLocation,
    ) { meetups, radiusKm, deviceLocation, status, searchLocation ->
        val location = if (searchLocation.useManualLocation) UserLocation(searchLocation.latitude, searchLocation.longitude) else deviceLocation
        MeetupsUiState(
            isLoading = false,            locationStatus = if (searchLocation.useManualLocation) LocationStatus.AVAILABLE else status,
            useManualLocation = searchLocation.useManualLocation,
            manualLocationLabel = searchLocation.label,
            myLocation = location,
            radiusKm = radiusKm,
            meetups = nearbyMeetups(meetups, location, radiusKm),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MeetupsUiState(),
    )

    /**
     * La pantalla ya es visible: si ya hay permiso, pedimos la ubicación.
     * @return true si el permiso ya estaba concedido (la pantalla decide si hay que mostrar el diálogo)
     */
    fun onScreenShown(): Boolean {
        val hasPermission = locationProvider.hasLocationPermission()
        if (hasPermission) {
            loadLocation()
        } else {
            locationStatus.value = LocationStatus.PERMISSION_DENIED
        }
        return hasPermission
    }

    /** Resultado del diálogo de permiso del sistema. */
    fun onLocationPermissionResult(granted: Boolean) {
        if (granted) loadLocation() else locationStatus.value = LocationStatus.PERMISSION_DENIED
    }

    private fun loadLocation() {
        viewModelScope.launch {
            locationStatus.value = LocationStatus.LOADING
            val location = locationProvider.getCurrentLocation()
            myLocation.update { location }
            locationStatus.value = if (location != null) LocationStatus.AVAILABLE else LocationStatus.UNAVAILABLE
        }
    }

    private fun nearbyMeetups(
        meetups: List<MeetupWithCreator>,
        location: UserLocation?,
        radiusKm: Int,
    ): List<MeetupItem> {
        return NearbySearch.withinRadius(meetups, location, radiusKm) {
            UserLocation(it.meetup.latitude, it.meetup.longitude)
        }.map { (meetup, distance) -> MeetupItem(meetup, distance) }
    }
}
