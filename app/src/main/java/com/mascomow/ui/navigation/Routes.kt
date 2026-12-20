package com.mascomow.ui.navigation

import kotlinx.serialization.Serializable

/*
 * Rutas type-safe (Tema 1): cada destino es un objeto o una data class @Serializable.
 * - Las pantallas sin parámetros son `object`.
 * - Las pantallas con parámetros son `data class`; en el destino se recuperan con `backStackEntry.toRoute<Ruta>()`.
 * Así el compilador comprueba los tipos de los argumentos, sin strings ni "?id={id}".
 */

@Serializable
object Login

@Serializable
object Register

@Serializable
object Home

@Serializable
data class DogDetail(val dogId: Long)

@Serializable
object Meetups

@Serializable
data class MeetupDetail(val meetupId: Long)

@Serializable
object Profile
