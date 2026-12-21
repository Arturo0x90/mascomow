package com.mascomow.device

import kotlin.math.*

object NearbySearch {
    fun distanceKm(from: UserLocation, latitude: Double, longitude: Double): Double {
        val latDelta = Math.toRadians(latitude - from.latitude)
        val lonDelta = Math.toRadians(longitude - from.longitude)
        val a = sin(latDelta / 2).pow(2) + cos(Math.toRadians(from.latitude)) *
            cos(Math.toRadians(latitude)) * sin(lonDelta / 2).pow(2)
        return 6371.0088 * 2 * asin(sqrt(a.coerceIn(0.0, 1.0)))
    }

    /** Siempre filtra la lista completa, nunca el resultado del radio anterior. */
    fun <T> withinRadius(items: List<T>, center: UserLocation?, radiusKm: Int,
        coordinates: (T) -> UserLocation): List<Pair<T, Double?>> {
        if (center == null) return items.map { it to null }
        return items.map { item ->
            val point = coordinates(item)
            item to distanceKm(center, point.latitude, point.longitude)
        }.filter { it.second <= radiusKm }.sortedBy { it.second }
    }
}
