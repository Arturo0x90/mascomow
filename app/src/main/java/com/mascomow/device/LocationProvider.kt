package com.mascomow.device

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

/** Posición del usuario (grados). Clase propia para que los ViewModels no dependan de android.location. */
data class UserLocation(val latitude: Double, val longitude: Double)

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
        return suspendCancellableCoroutine { continuation ->
            val cancellation = CancellationTokenSource()
            continuation.invokeOnCancellation { cancellation.cancel() }

            fusedClient
                .getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cancellation.token)
                .addOnSuccessListener { location ->
                    continuation.resume(location?.let { UserLocation(it.latitude, it.longitude) })
                }
                .addOnFailureListener { continuation.resume(null) }
        }
    }

    /** Distancia en km, en línea recta, entre la ubicación del usuario y un punto. */
    fun distanceKm(from: UserLocation, latitude: Double, longitude: Double): Double {
        val results = FloatArray(1) // distanceBetween devuelve el resultado en metros dentro del array
        Location.distanceBetween(from.latitude, from.longitude, latitude, longitude, results)
        return results[0] / 1000.0
    }
}
