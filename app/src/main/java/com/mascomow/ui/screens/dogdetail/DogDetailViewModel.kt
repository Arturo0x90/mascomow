package com.mascomow.ui.screens.dogdetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mascomow.data.local.entity.DogWithReputation
import com.mascomow.data.local.entity.ReviewWithAuthor
import com.mascomow.data.repository.DogRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class DogDetailUiState(
    val isLoading: Boolean = true,
    val dog: DogWithReputation? = null, // null con isLoading=false: el perro no existe
    val reviews: List<ReviewWithAuthor> = emptyList(),
)

/**
 * ViewModel del detalle de un perro. Recibe el [dogId] por constructor
 * (la ruta DogDetail(dogId) lo trae y el NavHost se lo pasa a la pantalla).
 */
class DogDetailViewModel(
    dogId: Long,
    dogRepository: DogRepository,
) : ViewModel() {

    val uiState: StateFlow<DogDetailUiState> = combine(
        dogRepository.observeDog(dogId),
        dogRepository.observeReviews(dogId),
    ) { dog, reviews ->
        DogDetailUiState(isLoading = false, dog = dog, reviews = reviews)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DogDetailUiState(),
    )
}
