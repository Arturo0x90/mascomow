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
 * Los filtros que dependen de la ubicación (distancia y radio) los aplica el ViewModel,
 * porque la ubicación es del dispositivo y no de la base de datos.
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

    /** Perros del mismo tamaño que el mío (sin incluirlo a él). */
    fun observeCompatibleDogs(): Flow<List<DogWithReputation>> =
        observeMyDog().flatMapLatest { myDog ->
            if (myDog == null) {
                flowOf(emptyList())
            } else {
                dogDao.observeCompatibleDogs(size = myDog.dog.size, excludedOwnerId = myDog.dog.ownerId)
            }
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
