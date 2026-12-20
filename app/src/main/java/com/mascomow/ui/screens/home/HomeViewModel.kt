package com.mascomow.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mascomow.data.local.entity.DogSize
import com.mascomow.data.local.entity.DogWithReputation
import com.mascomow.data.repository.DogRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** Un perro de la cuadrícula: sus datos más la distancia al usuario (null si no hay ubicación). */
data class HomeDog(
    val dogWithReputation: DogWithReputation,
    val distanceKm: Double?,
)

data class HomeUiState(
    val isLoading: Boolean = true,
    val mySize: DogSize? = null,
    val dogs: List<HomeDog> = emptyList(),
)

/**
 * ViewModel de Home: ofrece los perros compatibles (mismo tamaño que el mío).
 * El estado se construye combinando Flows de la base de datos, así que la pantalla
 * se actualiza sola si cambian los datos.
 */
class HomeViewModel(dogRepository: DogRepository) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        dogRepository.observeMyDog(),
        dogRepository.observeCompatibleDogs(),
    ) { myDog, compatibleDogs ->
        HomeUiState(
            isLoading = false,
            mySize = myDog?.dog?.size,
            dogs = compatibleDogs.map { HomeDog(it, distanceKm = null) },
        )
    }.stateIn(
        scope = viewModelScope,
        // Deja de consultar 5 s después de que la pantalla deje de observar (p. ej. al girar no se reinicia)
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(),
    )
}
