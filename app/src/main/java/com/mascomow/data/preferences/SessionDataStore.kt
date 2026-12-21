package com.mascomow.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged

// Delegado de extensión: crea UN solo DataStore (fichero "mascomow_prefs") por aplicación
private val Context.dataStore by preferencesDataStore(name = "mascomow_prefs")

/**
 * Guarda en DataStore Preferences (pares clave-valor) lo que NO es contenido de la base de datos:
 *  - la sesión: id del usuario que ha iniciado sesión (null = nadie);
 *  - los ajustes: radio de búsqueda en km y si las notificaciones están activadas.
 * Cada dato se expone como Flow: la UI se actualiza sola cuando cambia.
 */
data class SearchLocationSettings(
    val useManualLocation: Boolean = true,
    val latitude: Double = 37.9922,
    val longitude: Double = -1.1307,
    val label: String = "Murcia",
)

class SessionDataStore(private val context: Context) {

    private object Keys {
        val USER_ID = longPreferencesKey("user_id")
        val SEARCH_RADIUS_KM = intPreferencesKey("search_radius_km")
        val USE_MANUAL_LOCATION = booleanPreferencesKey("use_manual_location")
        val MANUAL_LATITUDE = doublePreferencesKey("manual_latitude")
        val MANUAL_LONGITUDE = doublePreferencesKey("manual_longitude")
        val MANUAL_LABEL = stringPreferencesKey("manual_label")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    }

    /** Id del usuario logueado, o null si no hay sesión. */
    val loggedUserId: Flow<Long?> = context.dataStore.data.map { it[Keys.USER_ID] }.distinctUntilChanged()

    val searchRadiusKm: Flow<Int> =
        context.dataStore.data.map { (it[Keys.SEARCH_RADIUS_KM] ?: DEFAULT_RADIUS_KM).coerceIn(1, 50) }.distinctUntilChanged()

    val notificationsEnabled: Flow<Boolean> =
        context.dataStore.data.map { it[Keys.NOTIFICATIONS_ENABLED] ?: true }.distinctUntilChanged()

    val searchLocation: Flow<SearchLocationSettings> = context.dataStore.data.map {
        SearchLocationSettings(
            useManualLocation = it[Keys.USE_MANUAL_LOCATION] ?: true,
            latitude = it[Keys.MANUAL_LATITUDE] ?: 37.9922,
            longitude = it[Keys.MANUAL_LONGITUDE] ?: -1.1307,
            label = it[Keys.MANUAL_LABEL] ?: "Murcia",
        )
    }.distinctUntilChanged()

    suspend fun setUseManualLocation(enabled: Boolean) {
        context.dataStore.edit { it[Keys.USE_MANUAL_LOCATION] = enabled }
    }

    suspend fun saveManualLocation(latitude: Double, longitude: Double, label: String) {
        require(latitude.isFinite() && latitude in -90.0..90.0)
        require(longitude.isFinite() && longitude in -180.0..180.0)
        context.dataStore.edit {
            it[Keys.USE_MANUAL_LOCATION] = true
            it[Keys.MANUAL_LATITUDE] = latitude
            it[Keys.MANUAL_LONGITUDE] = longitude
            it[Keys.MANUAL_LABEL] = label
        }
    }

    suspend fun saveSession(userId: Long) {
        context.dataStore.edit { it[Keys.USER_ID] = userId }
    }

    suspend fun clearSession() {
        context.dataStore.edit { it.remove(Keys.USER_ID) }
    }

    suspend fun setSearchRadiusKm(radiusKm: Int) {
        context.dataStore.edit { it[Keys.SEARCH_RADIUS_KM] = radiusKm.coerceIn(1, 50) }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    companion object {
        const val DEFAULT_RADIUS_KM = 10
    }
}
