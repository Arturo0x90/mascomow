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

/**
 * Grafo de navegación con los 7 destinos de la app.
 * Fase 1: cada destino muestra una pantalla provisional; se sustituirán por las reales fase a fase.
 */
@Composable
fun MascomowNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = Login, // Fase 4: dependerá de si hay sesión guardada en DataStore
        modifier = modifier,
    ) {
        composable<Login> {
            PlaceholderScreen(
                title = stringResource(R.string.screen_login),
                links = listOf(
                    stringResource(R.string.placeholder_go_to, stringResource(R.string.screen_register)) to
                        { navController.navigate(Register) },
                    stringResource(R.string.placeholder_go_to, stringResource(R.string.screen_home)) to
                        { navController.navigate(Home) },
                ),
            )
        }
        composable<Register> {
            PlaceholderScreen(title = stringResource(R.string.screen_register))
        }
        composable<Home> {
            PlaceholderScreen(
                title = stringResource(R.string.screen_home),
                links = listOf(
                    stringResource(R.string.placeholder_go_to, stringResource(R.string.screen_dog_detail)) to
                        { navController.navigate(DogDetail(dogId = 1)) },
                ),
            )
        }
        composable<DogDetail> { backStackEntry ->
            // toRoute() reconstruye la data class con los argumentos recibidos
            val route = backStackEntry.toRoute<DogDetail>()
            PlaceholderScreen(title = "${stringResource(R.string.screen_dog_detail)} #${route.dogId}")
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
            PlaceholderScreen(title = stringResource(R.string.screen_profile))
        }
    }
}
