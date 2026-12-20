package com.mascomow.ui.screens.meetupdetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mascomow.data.local.entity.MeetupWithCreator
import com.mascomow.data.repository.MeetupRepository
import com.mascomow.data.repository.SettingsRepository
import com.mascomow.device.LocationProvider
import com.mascomow.device.MeetupNotifier
import com.mascomow.device.UserLocation
import com.mascomow.ui.components.formatMeetupDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MeetupDetailUiState(
    val isLoading: Boolean = true,
    val meetup: MeetupWithCreator? = null, // null con isLoading=false: no existe
    val distanceKm: Double? = null,
    val notificationsEnabled: Boolean = true,
)

/** ViewModel del detalle de una quedada: muestra su información y gestiona unirse/salir. */
class MeetupDetailViewModel(
    private val meetupId: Long,
    private val meetupRepository: MeetupRepository,
    private val settingsRepository: SettingsRepository,
    private val locationProvider: LocationProvider,
    private val meetupNotifier: MeetupNotifier,
) : ViewModel() {

    private val myLocation = MutableStateFlow<UserLocation?>(null)

    val uiState: StateFlow<MeetupDetailUiState> = combine(
        meetupRepository.observeMeetup(meetupId),
        settingsRepository.notificationsEnabled,
        myLocation,
    ) { meetup, notificationsEnabled, location ->
        MeetupDetailUiState(
            isLoading = false,
            meetup = meetup,
            distanceKm = if (meetup != null && location != null) {
                locationProvider.distanceKm(location, meetup.meetup.latitude, meetup.meetup.longitude)
            } else {
                null
            },
            notificationsEnabled = notificationsEnabled,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MeetupDetailUiState(),
    )

    init {
        // Si ya hay permiso de ubicación, la distancia aparece; si no, simplemente no se muestra
        viewModelScope.launch { myLocation.value = locationProvider.getCurrentLocation() }
    }

    /**
     * ¿Hay que pedir antes el permiso de notificaciones? Solo si vamos a UNIRNOS,
     * el usuario tiene las notificaciones activadas en ajustes y el sistema aún no nos dejó.
     */
    fun shouldAskNotificationPermission(): Boolean {
        val state = uiState.value
        val isJoining = state.meetup?.meetup?.joined == false
        return isJoining && state.notificationsEnabled && !meetupNotifier.hasNotificationPermission()
    }

    /** Une o saca al usuario de la quedada; al unirse lanza la notificación (si procede). */
    fun onJoinOrLeaveClick() {
        val meetup = uiState.value.meetup?.meetup ?: return
        viewModelScope.launch {
            val isJoining = !meetup.joined
            meetupRepository.setJoined(meetupId, isJoining)

            // Se avisa solo si las notificaciones están activadas en ajustes (y el notifier comprueba el permiso)
            if (isJoining && settingsRepository.notificationsEnabled.first()) {
                meetupNotifier.notifyJoined(meetupId, meetup.title, formatMeetupDate(meetup.dateMillis))
            }
        }
    }
}
