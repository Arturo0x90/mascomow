package com.mascomow.data.repository

import com.mascomow.data.preferences.SessionDataStore
import kotlinx.coroutines.flow.Flow

/**
 * Repositorio de ajustes (radio de búsqueda y notificaciones).
 * DECISIÓN: repositorio aparte (además de Auth/Dog/Meetup) para que los ViewModels
 * nunca accedan directamente al DataStore y se respete Screen → ViewModel → Repository.
 */
class SettingsRepository(private val sessionDataStore: SessionDataStore) {

    val searchLocation = sessionDataStore.searchLocation
    suspend fun setUseManualLocation(enabled: Boolean) = sessionDataStore.setUseManualLocation(enabled)
    suspend fun saveManualLocation(latitude: Double, longitude: Double, label: String) =
        sessionDataStore.saveManualLocation(latitude, longitude, label)

    val searchRadiusKm: Flow<Int> = sessionDataStore.searchRadiusKm
    val notificationsEnabled: Flow<Boolean> = sessionDataStore.notificationsEnabled

    suspend fun setSearchRadiusKm(radiusKm: Int) = sessionDataStore.setSearchRadiusKm(radiusKm)

    suspend fun setNotificationsEnabled(enabled: Boolean) = sessionDataStore.setNotificationsEnabled(enabled)
}
