package com.mascomow.ui.screens.meetups

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mascomow.data.local.catalog.MeetupPlaces
import com.mascomow.data.local.entity.MeetupWithCreator
import com.mascomow.data.repository.*
import com.mascomow.device.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.*
import java.time.format.DateTimeFormatter

enum class LocationStatus { LOADING, AVAILABLE, PERMISSION_DENIED, UNAVAILABLE }
data class MeetupItem(val meetup: MeetupWithCreator, val distanceKm: Double?)
data class MeetupsUiState(
    val isLoading: Boolean = true,
    val locationStatus: LocationStatus = LocationStatus.LOADING,
    val myLocation: UserLocation? = null,
    val radiusKm: Int = 10,
    val useManualLocation: Boolean = true,
    val manualLocationLabel: String = "Murcia",
    val meetups: List<MeetupItem> = emptyList(),
    val page: Int = 0,
    val order: MeetupOrder = MeetupOrder.RECOMMENDED,
    val outsideRadius: Boolean = false,
)

data class MeetupDraft(
    val title: String = "",
    val municipality: String = "",
    val placeId: String? = null,
    val photoUri: String? = null,
    val date: String = LocalDate.now().plusDays(1).toString(),
    val time: String = "18:00",
) {
    val selectedPlace get() = MeetupPlaces.find(municipality, placeId)
}
data class MeetupEditorState(val draft: MeetupDraft? = null, val saving: Boolean = false,
    val error: String? = null, val createdId: Long? = null)

@OptIn(ExperimentalCoroutinesApi::class)
class MeetupsViewModel(
    private val meetupRepository: MeetupRepository,
    private val settingsRepository: SettingsRepository,
    private val locationProvider: LocationProvider,
) : ViewModel() {
    private val locationStatus = MutableStateFlow(LocationStatus.LOADING)
    private val myLocation = MutableStateFlow<UserLocation?>(null)
    private val page = MutableStateFlow(0)
    private val order = MutableStateFlow(MeetupOrder.RECOMMENDED)
    private val editor = MutableStateFlow(MeetupEditorState())
    val editorState = editor.asStateFlow()

    val uiState: StateFlow<MeetupsUiState> = combine(settingsRepository.searchRadiusKm,
        myLocation, locationStatus, settingsRepository.searchLocation, order) { radius, device, status, search, sort ->
        val location = if (search.useManualLocation) UserLocation(search.latitude, search.longitude) else device
        MeetupsUiState(isLoading = false, radiusKm = radius, useManualLocation = search.useManualLocation,
            manualLocationLabel = search.label, myLocation = location, order = if (location == null) MeetupOrder.RECOMMENDED else sort,
            locationStatus = if (search.useManualLocation) LocationStatus.AVAILABLE else status)
    }.flatMapLatest { base ->
        page.value = 0
        page.flatMapLatest { index ->
            meetupRepository.observeMeetups(SearchPage(base.myLocation, base.radiusKm, index, base.order)).map { rows ->
                base.copy(page = index, outsideRadius = rows.firstOrNull()?.outsideRadius == true,
                    meetups = rows.map { MeetupItem(it, base.myLocation?.let { point ->
                        NearbySearch.distanceKm(point, it.meetup.latitude, it.meetup.longitude) }) })
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MeetupsUiState())

    fun onPageChange(next: Int) { page.value = next.coerceAtLeast(0) }
    fun onOrderChange(value: MeetupOrder) { order.value = value }
    fun onExpandRadius() { viewModelScope.launch { settingsRepository.setSearchRadiusKm(50) } }
    fun onScreenShown(): Boolean {
        val permission = locationProvider.hasLocationPermission()
        if (permission) loadLocation() else locationStatus.value = LocationStatus.PERMISSION_DENIED
        return permission
    }
    fun onLocationPermissionResult(granted: Boolean) {
        if (granted) loadLocation() else locationStatus.value = LocationStatus.PERMISSION_DENIED
    }
    private fun loadLocation() {
        viewModelScope.launch {
            locationStatus.value = LocationStatus.LOADING
            myLocation.value = locationProvider.getCurrentLocation()
            locationStatus.value = if (myLocation.value == null) LocationStatus.UNAVAILABLE else LocationStatus.AVAILABLE
        }
    }
    fun onCreate() {
        editor.value = MeetupEditorState(draft = MeetupDraft())
    }
    fun onDraftChange(draft: MeetupDraft) {
        if (!editor.value.saving) editor.value = editor.value.copy(draft = draft, error = null)
    }
    fun onPhotoError() {
        editor.value = editor.value.copy(error = "No se pudo abrir la imagen. Selecciona otra.")
    }
    fun onMunicipalityChange(municipality: String) {
        if (editor.value.saving || municipality !in MeetupPlaces.municipalities) return
        val draft = editor.value.draft ?: return
        if (draft.municipality != municipality) {
            editor.value = editor.value.copy(draft = draft.copy(municipality = municipality, placeId = null), error = null)
        }
    }
    fun onPlaceSelected(placeId: String) {
        if (editor.value.saving) return
        val draft = editor.value.draft ?: return
        if (MeetupPlaces.find(draft.municipality, placeId) == null) return
        editor.value = editor.value.copy(draft = draft.copy(placeId = placeId), error = null)
    }
    fun onCancelCreate() {
        if (!editor.value.saving) editor.value = MeetupEditorState()
    }
    fun onCreatedHandled() { editor.value = MeetupEditorState() }
    fun onSaveMeetup() {
        val draft = editor.value.draft ?: return
        if (editor.value.saving) return
        val place = draft.selectedPlace
        val date = try { LocalDate.parse(draft.date.trim()).atTime(LocalTime.parse(draft.time.trim(),
            DateTimeFormatter.ofPattern("HH:mm").withResolverStyle(java.time.format.ResolverStyle.STRICT)))
            .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli() } catch (_: Exception) { null }
        val error = when {
            draft.title.trim().length !in 3..120 -> "El título debe tener entre 3 y 120 caracteres."
            draft.photoUri.isNullOrBlank() -> "Añade una imagen para la quedada."
            place == null -> "Selecciona el municipio y el lugar de encuentro."
            date == null || date <= System.currentTimeMillis() -> "Introduce una fecha y hora futuras válidas."
            else -> null
        }
        if (error != null) { editor.value = editor.value.copy(error = error); return }
        editor.value = editor.value.copy(saving = true, error = null)
        viewModelScope.launch {
            try {
                val id = meetupRepository.create(draft.title, place!!.latitude, place.longitude, date!!, draft.photoUri!!, place.label)
                editor.value = MeetupEditorState(createdId = id)
                page.value = 0
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { editor.value = editor.value.copy(saving = false, error = "No se pudo guardar la quedada. Inténtalo de nuevo.") }
        }
    }
}
