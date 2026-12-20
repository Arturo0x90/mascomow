package com.mascomow.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.mascomow.R
import com.mascomow.ui.components.PlaceholderScreen
import com.mascomow.ui.screens.dogdetail.DogDetailScreen
import com.mascomow.ui.screens.home.HomeScreen
import com.mascomow.ui.screens.login.LoginScreen
import com.mascomow.ui.screens.profile.ProfileScreen
import com.mascomow.ui.screens.register.RegisterScreen

/**
 * Grafo de navegación con los 7 destinos de la app.
 * Fase 1: cada destino muestra una pantalla provisional; se sustituirán por las reales fase a fase.
 */
@Composable
fun MascomowNavHost(
    navController: NavHostController,
    startDestination: Any,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = startDestination, // Login o Home, según haya sesión guardada
        modifier = modifier,
    ) {
        composable<Login> {
            LoginScreen(
                onLoginSuccess = { navController.navigateToHomeClearingAuth() },
                onGoToRegister = { navController.navigate(Register) },
            )
        }
        composable<Register> {
            RegisterScreen(
                onRegisterSuccess = { navController.navigateToHomeClearingAuth() },
                onBackToLogin = { navController.popBackStack() },
            )
        }
        composable<Home> {
            HomeScreen(onDogClick = { dogId -> navController.navigate(DogDetail(dogId)) })
        }
        composable<DogDetail> { backStackEntry ->
            // toRoute() reconstruye la data class con los argumentos recibidos
            val route = backStackEntry.toRoute<DogDetail>()
            DogDetailScreen(dogId = route.dogId, onBack = { navController.popBackStack() })
        }
        composable<Meetups> {
            PlaceholderScreen(
                title = stringResource(R.string.screen_meetups),
                links = listOf(
                    stringResource(R.string.placeholder_go_to, stringResource(R.string.screen_meetup_detail)) to
                        { navController.navigate(MeetupDetail(meetupId = 1)) },
                ),
            )
        }
        composable<MeetupDetail> { backStackEntry ->
            val route = backStackEntry.toRoute<MeetupDetail>()
            PlaceholderScreen(title = "${stringResource(R.string.screen_meetup_detail)} #${route.meetupId}")
        }
        composable<Profile> {
            ProfileScreen(
                onLoggedOut = {
                    // Vaciamos toda la pila para que "atrás" no devuelva a una pantalla con sesión
                    navController.navigate(Login) { popUpTo(navController.graph.id) { inclusive = true } }
                },
            )
        }
    }
}

/**
 * Entra en Home y borra Login/Registro de la pila: al pulsar "atrás" desde Home
 * la app se cierra en lugar de volver al formulario de login.
 */
private fun NavHostController.navigateToHomeClearingAuth() {
    navigate(Home) {
        popUpTo(graph.id) { inclusive = true }
    }
}
