package com.mascomow.ui

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mascomow.ui.navigation.Home
import com.mascomow.ui.navigation.Login
import com.mascomow.ui.navigation.MascomowNavHost
import com.mascomow.ui.navigation.TopLevelDestination
import org.koin.androidx.compose.koinViewModel

/**
 * Raíz de la UI: crea el NavController y dibuja la barra de navegación principal
 * solo cuando estamos en Home, Meetups o Profile (no en Login, Registro ni detalles).
 */
@Composable
fun MascomowRoot(rootViewModel: RootViewModel = koinViewModel()) {
    val rootState by rootViewModel.uiState.collectAsStateWithLifecycle()

    // Hasta saber si hay sesión no pintamos nada (evita un parpadeo de la pantalla de login)
    val isLoggedIn = rootState.isLoggedIn ?: return

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    // ¿El destino actual es uno de los tres principales?
    val showNavigation = TopLevelDestination.entries.any { top ->
        currentDestination?.hierarchy?.any { it.hasRoute(top.route::class) } == true
    }

    Scaffold(
        bottomBar = {
            if (showNavigation) {
                MainNavigationBar(navController = navController)
            }
        },
    ) { innerPadding ->
        MascomowNavHost(
            navController = navController,
            startDestination = if (isLoggedIn) Home else Login,
            // consumeWindowInsets: avisa a las pantallas hijas de que este padding ya cubre las barras del sistema
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
        )
    }
}

@Composable
private fun MainNavigationBar(navController: NavHostController) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    NavigationBar {
        TopLevelDestination.entries.forEach { top ->
            val selected = currentDestination?.hierarchy?.any { it.hasRoute(top.route::class) } == true
            NavigationBarItem(
                selected = selected,
                onClick = { navController.navigateToTopLevel(top) },
                icon = { Icon(top.icon, contentDescription = null) },
                label = { Text(stringResource(top.labelRes)) },
            )
        }
    }
}

/**
 * Navega a un destino principal sin apilar copias: vuelve al inicio del grafo,
 * guarda y restaura el estado de cada pestaña.
 */
fun NavHostController.navigateToTopLevel(destination: TopLevelDestination) {
    navigate(destination.route) {
        popUpTo(graph.startDestinationId) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
