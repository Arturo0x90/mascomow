package com.mascomow.data.repository

import com.mascomow.R
import com.mascomow.data.local.dao.DogDao
import com.mascomow.data.local.dao.UserDao
import com.mascomow.data.local.entity.DogEntity
import com.mascomow.data.local.entity.DogSize
import com.mascomow.data.local.entity.UserEntity
import com.mascomow.data.preferences.SessionDataStore
import com.mascomow.data.security.PasswordHasher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

/** Resultado de intentar registrarse. */
enum class RegisterResult { SUCCESS, EMAIL_ALREADY_USED }

/**
 * Repositorio de autenticación: registro, login, logout y sesión.
 * Es el único que conoce a la vez la tabla de usuarios (Room) y la sesión (DataStore);
 * los ViewModels solo le piden "haz login" y no saben de dónde salen los datos.
 */
class AuthRepository(
    private val userDao: UserDao,
    private val dogDao: DogDao,
    private val sessionDataStore: SessionDataStore,
) {

    /** Id del usuario logueado (null si no hay sesión). Decide la pantalla inicial. */
    val loggedUserId: Flow<Long?> = sessionDataStore.loggedUserId

    /** El usuario logueado (null si no hay sesión). */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeLoggedUser(): Flow<UserEntity?> =
        loggedUserId.flatMapLatest { userId ->
            if (userId == null) flowOf(null) else userDao.observeById(userId)
        }

    /** @return true si el email y la contraseña son correctos (y deja la sesión iniciada). */
    suspend fun login(email: String, password: String): Boolean {
        val user = userDao.getByEmail(email.trim().lowercase()) ?: return false
        // Se compara hash con hash: la contraseña en claro nunca se guarda
        if (user.passwordHash != PasswordHasher.hash(password)) return false
        sessionDataStore.saveSession(user.id)
        return true
    }

    /** Crea el usuario y su perro, e inicia sesión directamente. */
    suspend fun register(
        name: String,
        email: String,
        password: String,
        dogName: String,
        dogBreed: String,
        dogSize: DogSize,
    ): RegisterResult {
        val normalizedEmail = email.trim().lowercase()
        if (userDao.getByEmail(normalizedEmail) != null) return RegisterResult.EMAIL_ALREADY_USED

        val userId = userDao.insert(
            UserEntity(
                name = name.trim(),
                email = normalizedEmail,
                passwordHash = PasswordHasher.hash(password),
            ),
        )
        // DECISIÓN: las dos inserciones no van en una transacción; simplifica y el fallo es improbable.
        // DECISIÓN: sin ubicación real del perro en el registro, lo situamos en el centro de Murcia.
        dogDao.insert(
            DogEntity(
                ownerId = userId,
                name = dogName.trim(),
                breed = dogBreed.trim(),
                size = dogSize,
                latitude = DEFAULT_LATITUDE,
                longitude = DEFAULT_LONGITUDE,
                photoRes = R.drawable.dog_photo_1,
            ),
        )
        sessionDataStore.saveSession(userId)
        return RegisterResult.SUCCESS
    }

    suspend fun logout() = sessionDataStore.clearSession()

    private companion object {
        const val DEFAULT_LATITUDE = 37.9922
        const val DEFAULT_LONGITUDE = -1.1307
    }
}
