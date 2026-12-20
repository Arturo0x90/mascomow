package com.mascomow.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// Delegado de extensión: crea UN solo DataStore (fichero "mascomow_prefs") por aplicación
private val Context.dataStore by preferencesDataStore(name = "mascomow_prefs")

/**
 * Guarda en DataStore Preferences (pares clave-valor) lo que NO es contenido de la base de datos:
 *  - la sesión: id del usuario que ha iniciado sesión (null = nadie);
 *  - los ajustes: radio de búsqueda en km y si las notificaciones están activadas.
 * Cada dato se expone como Flow: la UI se actualiza sola cuando cambia.
 */
class SessionDataStore(private val context: Context) {

    private object Keys {
        val USER_ID = longPreferencesKey("user_id")
        val SEARCH_RADIUS_KM = intPreferencesKey("search_radius_km")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    }

    /** Id del usuario logueado, o null si no hay sesión. */
    val loggedUserId: Flow<Long?> = context.dataStore.data.map { it[Keys.USER_ID] }

    val searchRadiusKm: Flow<Int> =
        context.dataStore.data.map { it[Keys.SEARCH_RADIUS_KM] ?: DEFAULT_RADIUS_KM }

    val notificationsEnabled: Flow<Boolean> =
        context.dataStore.data.map { it[Keys.NOTIFICATIONS_ENABLED] ?: true }

    suspend fun saveSession(userId: Long) {
        context.dataStore.edit { it[Keys.USER_ID] = userId }
    }

    suspend fun clearSession() {
        context.dataStore.edit { it.remove(Keys.USER_ID) }
    }

    suspend fun setSearchRadiusKm(radiusKm: Int) {
        context.dataStore.edit { it[Keys.SEARCH_RADIUS_KM] = radiusKm }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    companion object {
        const val DEFAULT_RADIUS_KM = 10
    }
}
