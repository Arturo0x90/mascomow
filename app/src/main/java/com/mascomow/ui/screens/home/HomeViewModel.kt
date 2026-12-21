package com.mascomow.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mascomow.data.local.entity.DogSize
import com.mascomow.data.local.entity.DogWithReputation
import com.mascomow.data.repository.DogRepository
import com.mascomow.data.repository.SettingsRepository
import com.mascomow.device.LocationProvider
import com.mascomow.device.UserLocation
import com.mascomow.device.NearbySearch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Un perro de la cuadrícula: sus datos más la distancia al usuario (null si no hay ubicación). */
data class HomeDog(
    val dogWithReputation: DogWithReputation,
    val distanceKm: Double?,
)

data class HomeUiState(
    val isLoading: Boolean = true,
    val mySize: DogSize? = null,
    val radiusKm: Int = 10,
    val useManualLocation: Boolean = true,
    val manualLocationLabel: String = "Murcia",
    val locationAvailable: Boolean = false,
    val dogs: List<HomeDog> = emptyList(),
)

/**
 * ViewModel de Home: ofrece los perros compatibles (mismo tamaño que el mío).
 *  - Con ubicación: calcula la distancia, descarta los que están fuera del radio de ajustes
 *    y ordena de más cerca a más lejos.
 *  - Sin ubicación (permiso denegado o GPS apagado): enseña todos sin distancia ni orden especial.
 * El estado se construye combinando Flows, así que la pantalla se actualiza sola si cambian los datos.
 */
class HomeViewModel(
    dogRepository: DogRepository,
    private val settingsRepository: SettingsRepository,
    private val locationProvider: LocationProvider,
) : ViewModel() {

    fun onExpandRadius() { viewModelScope.launch { settingsRepository.setSearchRadiusKm(50) } }

    private val myLocation = MutableStateFlow<UserLocation?>(null)

    val uiState: StateFlow<HomeUiState> = combine(
        dogRepository.observeMyDog(),
        dogRepository.observeCompatibleDogs(),
        settingsRepository.searchRadiusKm,
        myLocation,
        settingsRepository.searchLocation,
    ) { myDog, compatibleDogs, radiusKm, deviceLocation, searchLocation ->
        val location = if (searchLocation.useManualLocation) UserLocation(searchLocation.latitude, searchLocation.longitude) else deviceLocation
        HomeUiState(
            isLoading = false,
            mySize = myDog?.dog?.size,
            radiusKm = radiusKm,
            useManualLocation = searchLocation.useManualLocation,
            manualLocationLabel = searchLocation.label,
            locationAvailable = location != null,
            dogs = dogsNearby(compatibleDogs, location, radiusKm),
        )
    }.stateIn(
        scope = viewModelScope,
        // Deja de consultar 5 s después de que la pantalla deje de observar (p. ej. al girar no se reinicia)
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(),
    )

    /** La pantalla es visible: intentamos obtener la ubicación (devuelve null si no hay permiso). */
    fun onScreenShown() {
        viewModelScope.launch { myLocation.value = locationProvider.getCurrentLocation() }
    }

    /** Resultado del diálogo de permiso: si lo han dado, cargamos ya la ubicación. */
    fun onLocationPermissionResult(granted: Boolean) {
        if (granted) onScreenShown()
    }

    private fun dogsNearby(
        dogs: List<DogWithReputation>,
        location: UserLocation?,
        radiusKm: Int,
    ): List<HomeDog> {
        return NearbySearch.withinRadius(dogs, location, radiusKm) {
            UserLocation(it.dog.latitude, it.dog.longitude)
        }.map { (dog, distance) -> HomeDog(dog, distance) }
    }
}
