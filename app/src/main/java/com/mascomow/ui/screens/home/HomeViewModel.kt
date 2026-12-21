package com.mascomow.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mascomow.data.local.entity.*
import com.mascomow.data.repository.*
import com.mascomow.device.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class HomeDog(val dogWithReputation: DogWithReputation, val distanceKm: Double?)
data class HomeUiState(
    val isLoading: Boolean = true,
    val mySize: DogSize? = null,
    val radiusKm: Int = 10,
    val useManualLocation: Boolean = true,
    val manualLocationLabel: String = "Murcia",
    val locationAvailable: Boolean = false,
    val dogs: List<HomeDog> = emptyList(),
    val page: Int = 0,
    val outsideRadius: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    dogRepository: DogRepository,
    private val settingsRepository: SettingsRepository,
    private val locationProvider: LocationProvider,
) : ViewModel() {
    private val myLocation = MutableStateFlow<UserLocation?>(null)
    private val page = MutableStateFlow(0)

    val uiState: StateFlow<HomeUiState> = combine(settingsRepository.searchRadiusKm,
        myLocation, settingsRepository.searchLocation, dogRepository.observeMyDog()) { radius, device, search, myDog ->
        val location = if (search.useManualLocation) UserLocation(search.latitude, search.longitude) else device
        HomeUiState(isLoading = false, mySize = myDog?.dog?.size, radiusKm = radius, useManualLocation = search.useManualLocation,
            manualLocationLabel = search.label, locationAvailable = location != null) to location
    }.flatMapLatest { (base, location) ->
        page.value = 0
        page.flatMapLatest { index ->
            dogRepository.observeCompatibleDogs(SearchPage(location, base.radiusKm, index)).map { dogs ->
                base.copy(page = index,
                    outsideRadius = dogs.firstOrNull()?.outsideRadius == true,
                    dogs = dogs.map { HomeDog(it, location?.let { point ->
                        NearbySearch.distanceKm(point, it.dog.latitude, it.dog.longitude) }) })
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    fun onPageChange(next: Int) { page.value = next.coerceAtLeast(0) }
    fun onExpandRadius() { viewModelScope.launch { settingsRepository.setSearchRadiusKm(50) } }
    fun onScreenShown() { viewModelScope.launch { myLocation.value = locationProvider.getCurrentLocation() } }
    fun onLocationPermissionResult(granted: Boolean) { if (granted) onScreenShown() }
}
