package com.mascomow.data.repository

import com.mascomow.data.preferences.SessionDataStore
import kotlinx.coroutines.flow.Flow

/**
 * Repositorio de ajustes (radio de búsqueda y notificaciones).
 * DECISIÓN: repositorio aparte (además de Auth/Dog/Meetup) para que los ViewModels
 * nunca accedan directamente al DataStore y se respete Screen → ViewModel → Repository.
 */
class SettingsRepository(private val sessionDataStore: SessionDataStore) {

    val searchRadiusKm: Flow<Int> = sessionDataStore.searchRadiusKm
    val notificationsEnabled: Flow<Boolean> = sessionDataStore.notificationsEnabled

    suspend fun setSearchRadiusKm(radiusKm: Int) = sessionDataStore.setSearchRadiusKm(radiusKm)

    suspend fun setNotificationsEnabled(enabled: Boolean) = sessionDataStore.setNotificationsEnabled(enabled)
}
