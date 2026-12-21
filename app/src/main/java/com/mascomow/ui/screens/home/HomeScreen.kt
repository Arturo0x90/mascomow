package com.mascomow.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.CircularProgressIndicator
import com.mascomow.ui.components.LocationUnavailableAlert
import com.mascomow.ui.components.SearchEmptyState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mascomow.R
import com.mascomow.data.local.entity.DogEntity
import com.mascomow.data.local.entity.DogSize
import com.mascomow.data.local.entity.DogWithReputation
import com.mascomow.ui.components.DogCard
import com.mascomow.ui.components.rememberLocationPermissionRequester
import com.mascomow.ui.components.labelRes
import com.mascomow.ui.theme.MascomowTheme
import org.koin.androidx.compose.koinViewModel

/** "Screen" de Home: recoge el estado del ViewModel y delega el dibujo en [HomeContent]. */
@Composable
fun HomeScreen(
    onDogClick: (dogId: Long) -> Unit,
    modifier: Modifier = Modifier,
    onChangeLocation: () -> Unit = {},
    viewModel: HomeViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val requestPermission = rememberLocationPermissionRequester(onResult = viewModel::onLocationPermissionResult)

    // Cada vez que Home se muestra, intentamos refrescar la ubicación
    LaunchedEffect(uiState.useManualLocation) {
        if (!uiState.useManualLocation) viewModel.onScreenShown()
    }

    HomeContent(
        uiState = uiState,
        onDogClick = onDogClick,
        onRequestLocationPermission = requestPermission,
        modifier = modifier,
        onExpandRadius = viewModel::onExpandRadius,
        onChangeLocation = onChangeLocation,
        onPageChange = viewModel::onPageChange,
    )
}

@Composable
fun HomeContent(
    uiState: HomeUiState,
    onDogClick: (dogId: Long) -> Unit,
    onRequestLocationPermission: () -> Unit,
    modifier: Modifier = Modifier,
    onExpandRadius: () -> Unit = {},
    onChangeLocation: () -> Unit = {},
    onPageChange: (Int) -> Unit = {},
) {
    if (uiState.isLoading) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }

    // GridCells.Adaptive: tantas columnas como quepan con un mínimo de 160 dp por tarjeta
    // (2 en un móvil, más en una tablet) sin escribir código distinto por tamaño de pantalla.
    Box(modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 160.dp),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp,
                bottom = if (uiState.locationAvailable) 16.dp else 72.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // La cabecera ocupa todo el ancho de la cuadrícula (todas las columnas)
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    Text(stringResource(R.string.screen_home), style = MaterialTheme.typography.headlineMedium)
                    uiState.mySize?.let { size ->
                        val sizeName = stringResource(size.labelRes()).lowercase()
                        Text(
                            text = if (uiState.locationAvailable) {
                                stringResource(R.string.home_subtitle_radius, sizeName, uiState.radiusKm)
                            } else {
                                stringResource(R.string.home_subtitle, sizeName)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (uiState.outsideRadius) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text("No hay perros compatibles dentro del radio. Mostramos otras opciones en páginas de 30.")
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                com.mascomow.ui.components.PageControls(uiState.page, uiState.dogs.size, onPageChange)
            }

            if (uiState.dogs.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    SearchEmptyState(
                        message = if (uiState.page > 0) "No hay más perros. Puedes volver a la página anterior." else stringResource(R.string.home_empty),
                        radiusKm = uiState.radiusKm,
                        onExpandRadius = onExpandRadius,
                        onChangeLocation = onChangeLocation,
                    )
                }
            }

            // key = id: Compose reconoce cada tarjeta aunque cambie el orden de la lista
            items(uiState.dogs, key = { it.dogWithReputation.dog.id }) { homeDog ->
                val dog = homeDog.dogWithReputation.dog
                DogCard(
                    name = dog.name,
                    breed = dog.breed,
                    photoName = dog.photoName,
                    photoUri = dog.photoUri,
                    averageScore = homeDog.dogWithReputation.averageScore,
                    distanceKm = homeDog.distanceKm,
                    onClick = { onDogClick(dog.id) },
                )
            }
        }
        if (!uiState.locationAvailable) {
            LocationUnavailableAlert(Modifier.align(Alignment.BottomEnd).padding(16.dp))
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeContentPreview() {
    val sampleDogs = listOf("Toby", "Nala", "Bruno").mapIndexed { index, name ->
        HomeDog(
            dogWithReputation = DogWithReputation(
                dog = DogEntity(
                    id = index + 1L, ownerId = 1, name = name, breed = "Mestizo", size = DogSize.MEDIANO,
                    latitude = 0.0, longitude = 0.0, photoRes = R.drawable.dog_photo_1,
                ),
                averageScore = 3.5 + index * 0.5,
                reviewCount = 3,
            ),
            distanceKm = 1.5 + index,
        )
    }
    MascomowTheme {
        HomeContent(
            uiState = HomeUiState(isLoading = false, mySize = DogSize.MEDIANO, dogs = sampleDogs),
            onDogClick = {},
            onRequestLocationPermission = {},
        )
    }
}
