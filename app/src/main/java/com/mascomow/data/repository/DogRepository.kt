package com.mascomow.data.repository

import com.mascomow.data.local.dao.DogDao
import com.mascomow.data.local.dao.ReviewDao
import com.mascomow.data.local.entity.DogWithReputation
import com.mascomow.data.local.entity.ReviewWithAuthor
import com.mascomow.data.preferences.SessionDataStore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.first
import com.mascomow.data.local.entity.DogSize

/**
 * Repositorio de perros y valoraciones.
 * Sabe quién es "mi perro" (a partir de la sesión) para ofrecer los perros compatibles.
 * Recibe el punto de búsqueda del ViewModel y filtra/pagina en SQLite.
 * Solo devuelve hasta 30 perros por consulta, también sin ubicación o fuera del radio.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DogRepository(
    private val dogDao: DogDao,
    private val reviewDao: ReviewDao,
    private val sessionDataStore: SessionDataStore,
) {

    /** Mi perro (el del usuario logueado). `flatMapLatest` cambia de consulta si cambia la sesión. */
    fun observeMyDog(): Flow<DogWithReputation?> =
        sessionDataStore.loggedUserId.flatMapLatest { userId ->
            if (userId == null) flowOf(null) else dogDao.observeDogOfOwner(userId)
        }

    fun observeCompatibleDogs(request: SearchPage): Flow<List<DogWithReputation>> =
        observeMyDog().flatMapLatest { myDog ->
            if (myDog == null) flowOf(emptyList()) else dogDao.observePage(
                PageQuery.build(request, true, myDog.dog.ownerId, myDog.dog.size.name))
        }

    suspend fun rateDog(dogId: Long, score: Int, comment: String) {
        require(score in 1..5 && comment.trim().length in 1..1000)
        val userId = checkNotNull(sessionDataStore.loggedUserId.first())
        val dog = checkNotNull(dogDao.observeDog(dogId).first())
        require(dog.dog.ownerId != userId) { "No puedes valorar a tu propio perro" }
        reviewDao.saveRating(dogId, userId, score, comment.trim())
    }

    suspend fun updateMyDog(dogId: Long, name: String, breed: String, size: DogSize,
        photoName: String, photoUri: String?) {
        require(name.isNotBlank() && breed.isNotBlank())
        val ownerId = checkNotNull(sessionDataStore.loggedUserId.first())
        check(dogDao.updateProfile(dogId, ownerId, name.trim(), breed.trim(), size, photoName, photoUri) == 1)
    }

    fun observeDog(dogId: Long): Flow<DogWithReputation?> = dogDao.observeDog(dogId)

    fun observeReviews(dogId: Long): Flow<List<ReviewWithAuthor>> = reviewDao.observeReviewsOfDog(dogId)
}
