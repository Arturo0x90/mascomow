package com.mascomow.device

import android.Manifest
import android.annotation.SuppressLint
import android.location.Geocoder
import android.location.Address
import android.os.Build
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Posición del usuario (grados). Clase propia para que los ViewModels no dependan de android.location. */
data class UserLocation(val latitude: Double, val longitude: Double)
data class NamedLocation(val location: UserLocation, val label: String)

/**
 * Envuelve el sensor de ubicación (FusedLocationProviderClient de Google Play Services).
 * Los ViewModels usan esta clase en lugar de las APIs de Android directamente.
 *
 * DECISIÓN: ubicación "de una sola vez" (getCurrentLocation), sin actualizaciones continuas:
 * gasta menos batería y es suficiente para ordenar perros y quedadas por distancia.
 * DECISIÓN: permiso ACCESS_COARSE_LOCATION (ubicación aproximada): con ~2 km de precisión sobra
 * para decidir "cerca / lejos", y pedimos al usuario el mínimo de privacidad necesario.
 */
class LocationProvider(private val context: Context) {

    private val fusedClient = LocationServices.getFusedLocationProviderClient(context)

    fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    /**
     * Pide la ubicación actual una vez.
     * @return la ubicación, o null si no hay permiso o no se ha podido obtener
     *         (GPS apagado, sin Play Services...): la app sigue funcionando sin distancias.
     */
    @SuppressLint("MissingPermission") // lo comprobamos justo debajo con hasLocationPermission()
    suspend fun getCurrentLocation(): UserLocation? {
        if (!hasLocationPermission()) return null

        // Convertimos el callback de Google (Task) en una función suspend con "await" manual
        return withTimeoutOrNull(10_000) { suspendCancellableCoroutine { continuation ->
            val cancellation = CancellationTokenSource()
            continuation.invokeOnCancellation { cancellation.cancel() }

            fusedClient
                .getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cancellation.token)
                .addOnSuccessListener { location ->
                    if (continuation.isActive) continuation.resume(location?.let { UserLocation(it.latitude, it.longitude) })
                }
                .addOnFailureListener { if (continuation.isActive) continuation.resume(null) }
        } }
    }

    /** Búsqueda por texto, acotada a cinco direcciones para elegir el punto de encuentro. */
    @Suppress("DEPRECATION")
    suspend fun searchLocations(query: String): List<NamedLocation> {
        if (query.isBlank()) return emptyList()
        check(Geocoder.isPresent()) { "No hay servicio de búsqueda de direcciones en este dispositivo." }
        val geocoder = Geocoder(context, java.util.Locale.getDefault())
        val addresses = if (Build.VERSION.SDK_INT >= 33) {
            withTimeoutOrNull(10_000) {
                suspendCancellableCoroutine<List<Address>> { continuation ->
                    geocoder.getFromLocationName(query.trim(), 5, object : Geocoder.GeocodeListener {
                        override fun onGeocode(addresses: MutableList<Address>) {
                            if (continuation.isActive) continuation.resume(addresses)
                        }
                        override fun onError(errorMessage: String?) {
                            if (continuation.isActive) continuation.resumeWith(Result.failure(
                                java.io.IOException("No se pudo consultar el servicio de direcciones.")))
                        }
                    })
                }
            } ?: throw java.io.IOException("La búsqueda ha tardado demasiado.")
        } else {
            withContext(Dispatchers.IO) { geocoder.getFromLocationName(query.trim(), 5).orEmpty() }
        }
        return addresses.filter { it.hasLatitude() && it.hasLongitude() }.map {
            NamedLocation(UserLocation(it.latitude, it.longitude),
                it.getAddressLine(0) ?: listOfNotNull(it.featureName, it.locality, it.countryName)
                    .distinct().joinToString(", ").ifBlank { query.trim() })
        }.distinctBy { it.location }
    }

    /** Conserva la búsqueda de una sola dirección usada por el perfil. */
    suspend fun findLocation(query: String): NamedLocation? = searchLocations(query).firstOrNull()

    /** Distancia en km, en línea recta, entre la ubicación del usuario y un punto. */
    fun distanceKm(from: UserLocation, latitude: Double, longitude: Double): Double {
        return NearbySearch.distanceKm(from, latitude, longitude)
    }
}
