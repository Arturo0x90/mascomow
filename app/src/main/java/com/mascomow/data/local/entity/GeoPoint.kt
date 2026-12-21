package com.mascomow.data.local.entity

import kotlin.math.*

/** Unit sphere coordinates let SQLite filter exact great-circle distances without trig functions. */
object GeoPoint {
    fun x(latitude: Double, longitude: Double) = cos(Math.toRadians(latitude)) * cos(Math.toRadians(longitude))
    fun y(latitude: Double, longitude: Double) = cos(Math.toRadians(latitude)) * sin(Math.toRadians(longitude))
    fun z(latitude: Double) = sin(Math.toRadians(latitude))
}
