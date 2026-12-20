package com.mascomow.ui.screens.profile

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mascomow.R
import com.mascomow.data.local.entity.DogEntity
import com.mascomow.data.local.entity.DogSize
import com.mascomow.data.local.entity.DogWithReputation
import com.mascomow.ui.components.StarRating
import com.mascomow.ui.components.labelRes
import com.mascomow.ui.theme.MascomowTheme
import kotlin.math.roundToInt
import org.koin.androidx.compose.koinViewModel

private const val MIN_RADIUS_KM = 1f
private const val MAX_RADIUS_KM = 50f

/** "Screen" del perfil: avisa a la navegación cuando se cierra la sesión. */
@Composable
fun ProfileScreen(
    onLoggedOut: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.loggedOut) {
        if (uiState.loggedOut) onLoggedOut()
    }

    ProfileContent(
        uiState = uiState,
        onRadiusChange = viewModel::onRadiusChange,
        onNotificationsChange = viewModel::onNotificationsChange,
        onLogoutClick = viewModel::onLogoutClick,
        modifier = modifier,
    )
}

@Composable
fun ProfileContent(
    uiState: ProfileUiState,
    onRadiusChange: (Int) -> Unit,
    onNotificationsChange: (Boolean) -> Unit,
    onLogoutClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (uiState.isLoading) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 560.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.profile_greeting, uiState.userName),
                style = MaterialTheme.typography.headlineMedium,
            )

            Text(stringResource(R.string.profile_my_dog), style = MaterialTheme.typography.titleMedium)
            MyDogCard(uiState.myDog)

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            Text(stringResource(R.string.profile_settings), style = MaterialTheme.typography.titleMedium)
            RadiusSetting(radiusKm = uiState.searchRadiusKm, onRadiusChangeFinished = onRadiusChange)
            NotificationsSetting(enabled = uiState.notificationsEnabled, onCheckedChange = onNotificationsChange)

            OutlinedButton(
                onClick = onLogoutClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
            ) {
                Text(stringResource(R.string.action_logout))
            }
        }
    }
}

@Composable
private fun MyDogCard(myDog: DogWithReputation?) {
    Card(modifier = Modifier.fillMaxWidth()) {
        if (myDog == null) {
            Text(stringResource(R.string.profile_no_dog), modifier = Modifier.padding(16.dp))
            return@Card
        }
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Image(
                painter = painterResource(myDog.dog.photoRes),
                contentDescription = stringResource(R.string.dog_photo_description, myDog.dog.name),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape),
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(myDog.dog.name, style = MaterialTheme.typography.titleLarge)
                Text(
                    "${myDog.dog.breed} · ${stringResource(myDog.dog.size.labelRes())}",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    stringResource(myDog.temperament.labelRes()),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                StarRating(score = myDog.averageScore)
            }
        }
    }
}

/**
 * Deslizador del radio. Mientras se arrastra, el valor vive en un estado local de la UI;
 * solo al soltar (onValueChangeFinished) se guarda en DataStore, para no escribir en disco en cada píxel.
 */
@Composable
private fun RadiusSetting(radiusKm: Int, onRadiusChangeFinished: (Int) -> Unit) {
    var sliderValue by remember(radiusKm) { mutableFloatStateOf(radiusKm.toFloat()) }
    Column {
        Text(stringResource(R.string.settings_radius, sliderValue.roundToInt()))
        Slider(
            value = sliderValue,
            onValueChange = { sliderValue = it },
            onValueChangeFinished = { onRadiusChangeFinished(sliderValue.roundToInt()) },
            valueRange = MIN_RADIUS_KM..MAX_RADIUS_KM,
            steps = (MAX_RADIUS_KM - MIN_RADIUS_KM).toInt() - 1, // un paso por kilómetro
        )
    }
}

@Composable
private fun NotificationsSetting(enabled: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.settings_notifications))
            Text(
                stringResource(R.string.settings_notifications_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = enabled, onCheckedChange = onCheckedChange)
    }
}

@Preview(showBackground = true)
@Composable
private fun ProfileContentPreview() {
    val dog = DogEntity(
        id = 1, ownerId = 1, name = "Kira", breed = "Border Collie", size = DogSize.MEDIANO,
        latitude = 0.0, longitude = 0.0, photoRes = R.drawable.dog_photo_2,
    )
    MascomowTheme {
        ProfileContent(
            uiState = ProfileUiState(
                isLoading = false, userName = "Demo",
                myDog = DogWithReputation(dog, averageScore = 4.7, reviewCount = 3),
            ),
            onRadiusChange = {}, onNotificationsChange = {}, onLogoutClick = {},
        )
    }
}
