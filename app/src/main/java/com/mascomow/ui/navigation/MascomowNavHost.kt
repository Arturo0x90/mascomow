package com.mascomow.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.mascomow.ui.navigateToTopLevel
import com.mascomow.ui.screens.dogdetail.DogDetailScreen
import com.mascomow.ui.screens.home.HomeScreen
import com.mascomow.ui.screens.login.LoginScreen
import com.mascomow.ui.screens.meetupdetail.MeetupDetailScreen
import com.mascomow.ui.screens.meetups.MeetupsScreen
import com.mascomow.ui.screens.profile.ProfileScreen
import com.mascomow.ui.screens.register.RegisterScreen

/**
 * Grafo de navegación con los 7 destinos de la app.
 * Cada destino se enlaza con su pantalla; la navegación sale de la pantalla como lambdas (onXxx).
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
            HomeScreen(onDogClick = { dogId -> navController.navigate(DogDetail(dogId)) },
                onChangeLocation = { navController.navigateToTopLevel(TopLevelDestination.PROFILE) })
        }
        composable<DogDetail> { backStackEntry ->
            // toRoute() reconstruye la data class con los argumentos recibidos
            val route = backStackEntry.toRoute<DogDetail>()
            DogDetailScreen(dogId = route.dogId, onBack = { navController.popBackStack() })
        }
        composable<Meetups> {
            MeetupsScreen(onMeetupClick = { meetupId -> navController.navigate(MeetupDetail(meetupId)) },
                onChangeLocation = { navController.navigateToTopLevel(TopLevelDestination.PROFILE) })
        }
        composable<MeetupDetail> { backStackEntry ->
            val route = backStackEntry.toRoute<MeetupDetail>()
            MeetupDetailScreen(meetupId = route.meetupId, onBack = { navController.popBackStack() })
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
