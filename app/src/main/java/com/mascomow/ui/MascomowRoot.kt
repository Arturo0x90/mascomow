package com.mascomow.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.window.core.layout.WindowSizeClass
import com.mascomow.ui.navigation.Home
import com.mascomow.ui.navigation.Login
import com.mascomow.ui.navigation.MascomowNavHost
import com.mascomow.ui.navigation.TopLevelDestination
import org.koin.androidx.compose.koinViewModel

/**
 * Raíz de la UI: crea el NavController y elige la navegación principal según el ancho de pantalla:
 *  - pantalla compacta (móvil en vertical): NavigationBar abajo;
 *  - pantalla mediana o expandida (tablet, móvil en horizontal, plegable): NavigationRail a la izquierda.
 * La navegación principal solo aparece en Home, Meetups y Profile (no en Login, Registro ni detalles).
 */
@Composable
fun MascomowRoot(rootViewModel: RootViewModel = koinViewModel()) {
    val rootState by rootViewModel.uiState.collectAsStateWithLifecycle()

    // Hasta saber si hay sesión no pintamos nada (evita un parpadeo de la pantalla de login)
    val isLoggedIn = rootState.isLoggedIn ?: return

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val showNavigation = TopLevelDestination.entries.any { currentDestination.isIn(it) }

    // Clase de tamaño de ventana (WindowSizeClass): se recalcula sola al girar o redimensionar
    val windowSizeClass = currentWindowAdaptiveInfoV2().windowSizeClass
    val useRail = windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)

    Row(modifier = Modifier.fillMaxSize()) {
        if (showNavigation && useRail) {
            MainNavigationRail(navController = navController, currentDestination = currentDestination)
        }
        Scaffold(
            modifier = Modifier.weight(1f),
            bottomBar = {
                if (showNavigation && !useRail) {
                    MainNavigationBar(navController = navController, currentDestination = currentDestination)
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
}

/** ¿El destino actual (o alguno de sus padres) es este destino principal? */
private fun NavDestination?.isIn(top: TopLevelDestination): Boolean =
    this?.hierarchy?.any { it.hasRoute(top.route::class) } == true

@Composable
private fun MainNavigationBar(navController: NavHostController, currentDestination: NavDestination?) {
    NavigationBar {
        TopLevelDestination.entries.forEach { top ->
            NavigationBarItem(
                selected = currentDestination.isIn(top),
                onClick = { navController.navigateToTopLevel(top) },
                icon = { Icon(top.icon, contentDescription = null) },
                label = { Text(stringResource(top.labelRes)) },
            )
        }
    }
}

@Composable
private fun MainNavigationRail(navController: NavHostController, currentDestination: NavDestination?) {
    NavigationRail {
        TopLevelDestination.entries.forEach { top ->
            NavigationRailItem(
                selected = currentDestination.isIn(top),
                onClick = { navController.navigateToTopLevel(top) },
                icon = { Icon(top.icon, contentDescription = null) },
                label = { Text(stringResource(top.labelRes)) },
            )
        }
    }
}

/**
 * Navega a un destino principal sin apilar copias: vuelve a Home,
 * guarda y restaura el estado de cada pestaña.
 */
fun NavHostController.navigateToTopLevel(destination: TopLevelDestination) {
    navigate(destination.route) {
        // Home es siempre la base de la pila principal (tanto si arrancamos con sesión como si venimos del login)
        popUpTo(Home) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
