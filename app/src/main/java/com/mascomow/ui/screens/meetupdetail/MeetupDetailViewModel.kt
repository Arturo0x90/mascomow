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
    val busy: Boolean = false,
    val error: String? = null,
)

/** ViewModel del detalle de una quedada: muestra su información y gestiona unirse/salir. */
class MeetupDetailViewModel(
    private val meetupId: Long,
    private val meetupRepository: MeetupRepository,
    private val settingsRepository: SettingsRepository,
    private val locationProvider: LocationProvider,
    private val meetupNotifier: MeetupNotifier,
) : ViewModel() {

    private val operation = MutableStateFlow<Pair<Boolean, String?>>(false to null)

    private val myLocation = MutableStateFlow<UserLocation?>(null)

    val uiState: StateFlow<MeetupDetailUiState> = combine(
        meetupRepository.observeMeetup(meetupId),
        settingsRepository.notificationsEnabled,
        combine(myLocation, settingsRepository.searchLocation) { device, search ->
            if (search.useManualLocation) UserLocation(search.latitude, search.longitude) else device
        },
        operation,
    ) { meetup, notificationsEnabled, location, operation ->
        MeetupDetailUiState(
            isLoading = false,
            meetup = meetup,
            distanceKm = if (meetup != null && location != null) {
                locationProvider.distanceKm(location, meetup.meetup.latitude, meetup.meetup.longitude)
            } else {
                null
            },
            notificationsEnabled = notificationsEnabled,
            busy = operation.first, error = operation.second,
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
        val isJoining = state.meetup?.isJoined == false
        return isJoining && state.notificationsEnabled && !meetupNotifier.hasNotificationPermission()
    }

    /** Une o saca al usuario de la quedada; al unirse lanza la notificación (si procede). */
    fun onJoinOrLeaveClick() {
        val detail = uiState.value.meetup ?: return
        val meetup = detail.meetup
        if (operation.value.first) return
        operation.value = true to null
        viewModelScope.launch {
            try {
                val isJoining = !detail.isJoined
                meetupRepository.setJoined(meetupId, isJoining)
                if (isJoining && settingsRepository.notificationsEnabled.first()) {
                    meetupNotifier.notifyJoined(meetupId, meetup.title, formatMeetupDate(meetup.dateMillis))
                }
                operation.value = false to null
            } catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
            catch (_: Exception) { operation.value = false to "No se pudo actualizar tu participación. Inténtalo de nuevo." }
        }
    }
}
