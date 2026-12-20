package com.mascomow.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.ui.graphics.vector.ImageVector
import com.mascomow.R

/**
 * Los tres destinos de la navegación principal (barra inferior o raíl lateral).
 * Guardamos aquí la ruta, el texto y el icono para que la barra se construya con un simple bucle.
 */
enum class TopLevelDestination(
    val route: Any,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
) {
    HOME(Home, R.string.nav_home, Icons.Filled.Home),
    MEETUPS(Meetups, R.string.nav_meetups, Icons.Filled.Place),
    PROFILE(Profile, R.string.nav_profile, Icons.Filled.Person),
}
