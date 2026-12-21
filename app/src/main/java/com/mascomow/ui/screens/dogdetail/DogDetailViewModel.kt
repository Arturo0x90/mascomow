package com.mascomow.ui.screens.dogdetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mascomow.data.local.entity.*
import com.mascomow.data.repository.DogRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class DogDetailUiState(val isLoading: Boolean = true, val dog: DogWithReputation? = null,
    val reviews: List<ReviewWithAuthor> = emptyList(), val canRate: Boolean = false,
    val ownReview: ReviewEntity? = null)
data class RatingEditorState(val open: Boolean = false, val score: Int = 5, val comment: String = "",
    val saving: Boolean = false, val error: String? = null, val saved: Boolean = false)

class DogDetailViewModel(private val dogId: Long, private val dogRepository: DogRepository) : ViewModel() {
    private val editor = MutableStateFlow(RatingEditorState())
    val editorState = editor.asStateFlow()
    val uiState = combine(dogRepository.observeDog(dogId), dogRepository.observeReviews(dogId),
        dogRepository.observeMyDog()) { dog, reviews, ownDog ->
        val userId = ownDog?.dog?.ownerId
        DogDetailUiState(false, dog, reviews, userId != null && dog != null && dog.dog.ownerId != userId,
            reviews.firstOrNull { it.review.authorUserId == userId }?.review)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DogDetailUiState())

    fun onRate() {
        if (!uiState.value.canRate) return
        val review = uiState.value.ownReview
        editor.value = RatingEditorState(open = true, score = review?.score ?: 5, comment = review?.comment.orEmpty())
    }
    fun onRatingChange(score: Int, comment: String) {
        if (!editor.value.saving) editor.value = editor.value.copy(score = score, comment = comment, error = null)
    }
    fun onCancelRating() { if (!editor.value.saving) editor.value = RatingEditorState() }
    fun onSaveRating() {
        val state = editor.value
        if (!state.open || state.saving) return
        if (state.score !in 1..5 || state.comment.trim().length !in 1..1000) {
            editor.value = state.copy(error = "Elige entre 1 y 5 estrellas y escribe un comentario de hasta 1000 caracteres.")
            return
        }
        editor.value = state.copy(saving = true)
        viewModelScope.launch {
            try {
                dogRepository.rateDog(dogId, state.score, state.comment)
                editor.value = RatingEditorState(saved = true)
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { editor.value = editor.value.copy(saving = false, error = "No se pudo guardar la valoración. Inténtalo de nuevo.") }
        }
    }
}
