package com.mascomow.ui.screens.meetupdetail

import android.Manifest
import android.annotation.SuppressLint
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mascomow.R
import com.mascomow.data.local.entity.MeetupEntity
import com.mascomow.data.local.entity.MeetupWithCreator
import com.mascomow.ui.components.MascomowTopBar
import com.mascomow.ui.components.formatMeetupDate
import com.mascomow.ui.theme.MascomowTheme
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

// InlinedApi: POST_NOTIFICATIONS solo existe en API 33+, pero únicamente se pide cuando
// MeetupNotifier.hasNotificationPermission() indica que hace falta (nunca en versiones anteriores).
/**
 * "Screen" del detalle de quedada. Al pulsar Unirse, si hace falta, primero se pide el permiso
 * de notificaciones (Android 13+); pase lo que pase con el permiso, después el usuario se une.
 */
@SuppressLint("InlinedApi")
@Composable
fun MeetupDetailScreen(
    meetupId: Long,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MeetupDetailViewModel = koinViewModel(parameters = { parametersOf(meetupId) }),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { _ -> viewModel.onJoinOrLeaveClick() } // concedido o denegado, nos unimos igualmente

    MeetupDetailContent(
        uiState = uiState,
        onBack = onBack,
        onJoinOrLeaveClick = {
            if (viewModel.shouldAskNotificationPermission()) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                viewModel.onJoinOrLeaveClick()
            }
        },
        modifier = modifier,
    )
}

@Composable
fun MeetupDetailContent(
    uiState: MeetupDetailUiState,
    onBack: () -> Unit,
    onJoinOrLeaveClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            MascomowTopBar(
                title = stringResource(R.string.screen_meetup_detail),
                onBack = onBack,
            )
        },
    ) { innerPadding ->
        val meetupWithCreator = uiState.meetup
        when {
            uiState.isLoading -> Box(Modifier.fillMaxSize().padding(innerPadding), Alignment.Center) {
                CircularProgressIndicator()
            }
            meetupWithCreator == null -> Box(Modifier.fillMaxSize().padding(innerPadding), Alignment.Center) {
                Text(stringResource(R.string.meetup_not_found))
            }
            else -> MeetupInfo(
                meetupWithCreator = meetupWithCreator,
                distanceKm = uiState.distanceKm,
                onJoinOrLeaveClick = onJoinOrLeaveClick,
                modifier = Modifier.padding(innerPadding),
                busy = uiState.busy, error = uiState.error,
            )
        }
    }
}

@Composable
private fun MeetupInfo(
    meetupWithCreator: MeetupWithCreator,
    distanceKm: Double?,
    onJoinOrLeaveClick: () -> Unit,
    modifier: Modifier = Modifier,
    busy: Boolean = false,
    error: String? = null,
) {
    val meetup = meetupWithCreator.meetup
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 560.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            com.mascomow.ui.components.DogPhoto(photoName = meetupWithCreator.creatorPhotoName,
                photoUri = meetup.photoUri ?: meetupWithCreator.creatorPhotoUri, description = "Imagen de ${meetup.title}",
                modifier = Modifier.fillMaxWidth().then(Modifier.height(180.dp)))
            Text("${meetupWithCreator.participantCount} asistentes")
            Text(meetup.title, style = MaterialTheme.typography.headlineMedium)
            Text(formatMeetupDate(meetup.dateMillis), style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(R.string.meetup_organizer, meetupWithCreator.creatorDogName),
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                meetup.locationLabel ?: stringResource(R.string.meetup_place, meetup.latitude, meetup.longitude),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (distanceKm != null) {
                Text(
                    stringResource(R.string.distance_km, distanceKm),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            // Mismo botón en dos estados: "Unirme" (relleno) o "Salir" (contorno)
            if (meetupWithCreator.isJoined) {
                Text(stringResource(R.string.meetup_joined), style = MaterialTheme.typography.titleSmall)
                OutlinedButton(
                    onClick = onJoinOrLeaveClick,
                    enabled = !busy,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                ) { Text(stringResource(R.string.action_leave)) }
            } else {
                Button(
                    onClick = onJoinOrLeaveClick,
                    enabled = !busy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                ) { Text(stringResource(R.string.action_join)) }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun MeetupDetailContentPreview() {
    val meetup = MeetupEntity(1, 1, "Paseo por el Malecón", 37.987, -1.133, System.currentTimeMillis(), joined = false)
    MascomowTheme {
        MeetupDetailContent(
            uiState = MeetupDetailUiState(isLoading = false, meetup = MeetupWithCreator(meetup, "Kira"), distanceKm = 1.4),
            onBack = {},
            onJoinOrLeaveClick = {},
        )
    }
}
