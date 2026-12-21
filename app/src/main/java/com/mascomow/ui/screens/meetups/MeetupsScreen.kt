package com.mascomow.ui.screens.meetups

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import com.mascomow.ui.components.SearchSummary
import com.mascomow.ui.components.SearchEmptyState
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mascomow.R
import com.mascomow.data.local.entity.MeetupEntity
import com.mascomow.data.local.entity.MeetupWithCreator
import com.mascomow.device.UserLocation
import com.mascomow.ui.components.LocationBanner
import com.mascomow.ui.components.formatMeetupDate
import com.mascomow.ui.components.rememberLocationPermissionRequester
import com.mascomow.ui.theme.MascomowTheme
import org.koin.androidx.compose.koinViewModel

/**
 * "Screen" de Quedadas (funcionalidad avanzada: sensor de ubicación).
 * Aquí vive el lanzador del permiso, porque pedir un permiso necesita la Activity y es cosa de la UI.
 */
@Composable
fun MeetupsScreen(
    onMeetupClick: (meetupId: Long) -> Unit,
    modifier: Modifier = Modifier,
    onChangeLocation: () -> Unit = {},
    viewModel: MeetupsViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val requestPermission = rememberLocationPermissionRequester(onResult = viewModel::onLocationPermissionResult)

    // rememberSaveable: recuerda que ya se preguntó, incluso tras girar la pantalla
    var alreadyAsked by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(uiState.useManualLocation) {
        if (uiState.useManualLocation) return@LaunchedEffect
        val hasPermission = viewModel.onScreenShown()
        // La primera vez que se entra sin permiso, se muestra el diálogo del sistema
        if (!hasPermission && !alreadyAsked) {
            alreadyAsked = true
            requestPermission()
        }
    }

    MeetupsContent(
        uiState = uiState,
        onRequestPermission = requestPermission,
        onMeetupClick = onMeetupClick,
        modifier = modifier,
        onExpandRadius = viewModel::onExpandRadius,
        onChangeLocation = onChangeLocation,
    )
}

@Composable
fun MeetupsContent(
    uiState: MeetupsUiState,
    onRequestPermission: () -> Unit,
    onMeetupClick: (meetupId: Long) -> Unit,
    modifier: Modifier = Modifier,
    onExpandRadius: () -> Unit = {},
    onChangeLocation: () -> Unit = {},
) {
    if (uiState.isLoading) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    // En pantallas anchas la lista se limita a 720 dp y se centra, para que no quede estirada
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(stringResource(R.string.screen_meetups), style = MaterialTheme.typography.headlineMedium)
            }
            item {
                SearchSummary(uiState.manualLocationLabel.takeIf { uiState.useManualLocation }, uiState.myLocation != null, uiState.radiusKm,
                    stringResource(R.string.meetups_results, uiState.meetups.size))
            }
            if (!uiState.useManualLocation) {
                item { LocationSection(uiState = uiState, onRequestPermission = onRequestPermission) }
            }
            if (uiState.meetups.isEmpty()) {
                item {
                    SearchEmptyState(stringResource(R.string.meetups_empty, uiState.radiusKm),
                        uiState.radiusKm, onExpandRadius, onChangeLocation)
                }
            }

            items(uiState.meetups, key = { it.meetup.meetup.id }) { item ->
                MeetupCard(item = item, onClick = { onMeetupClick(item.meetup.meetup.id) })
            }
        }
    }
}

/** Muestra mi ubicación aproximada o, si no hay, el motivo y cómo arreglarlo. */
@Composable
private fun LocationSection(uiState: MeetupsUiState, onRequestPermission: () -> Unit) {
    when (uiState.locationStatus) {
        LocationStatus.LOADING -> Text(stringResource(R.string.location_loading))
        LocationStatus.AVAILABLE -> uiState.myLocation?.let { location ->
            // Redondeamos a 2 decimales (~1 km): es una ubicación aproximada
            Text(
                text = stringResource(R.string.location_approx, location.latitude, location.longitude),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        LocationStatus.PERMISSION_DENIED -> LocationBanner(
            message = stringResource(R.string.location_permission_needed),
            buttonLabel = stringResource(R.string.location_grant),
            onButtonClick = onRequestPermission,
        )
        LocationStatus.UNAVAILABLE -> LocationBanner(
            message = stringResource(R.string.location_unavailable),
            buttonLabel = stringResource(R.string.location_retry),
            onButtonClick = onRequestPermission,
        )
    }
}

@Composable
private fun MeetupCard(item: MeetupItem, onClick: () -> Unit) {
    val meetup = item.meetup.meetup
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(meetup.title, style = MaterialTheme.typography.titleMedium)
            Text(formatMeetupDate(meetup.dateMillis), style = MaterialTheme.typography.bodyMedium)
            Text(
                stringResource(R.string.meetup_organizer, item.meetup.creatorDogName),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (item.distanceKm != null) {
                Text(
                    stringResource(R.string.distance_km, item.distanceKm),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            if (meetup.joined) {
                Text(stringResource(R.string.meetup_joined), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun MeetupsContentPreview() {
    val meetup = MeetupEntity(1, 1, "Paseo por el Malecón", 37.98, -1.13, System.currentTimeMillis(), joined = true)
    MascomowTheme {
        MeetupsContent(
            uiState = MeetupsUiState(
                isLoading = false,                locationStatus = LocationStatus.AVAILABLE,
                myLocation = UserLocation(37.99, -1.13),
                meetups = listOf(MeetupItem(MeetupWithCreator(meetup, "Kira"), distanceKm = 1.2)),
            ),
            onRequestPermission = {},
            onMeetupClick = {},
        )
    }
}
