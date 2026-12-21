package com.mascomow.ui.screens.profile

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.material3.CardDefaults
import com.mascomow.ui.components.DogPhoto
import com.mascomow.ui.components.dogPhotos
import com.mascomow.ui.components.FormTextField
import com.mascomow.ui.components.DogSizeSelector
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.imePadding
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
    val editor by viewModel.editorState.collectAsStateWithLifecycle()
    val locationEditor by viewModel.locationEditorState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.loggedOut) {
        if (uiState.loggedOut) onLoggedOut()
    }

    ProfileContent(
        uiState = uiState.copy(editor = editor, locationEditor = locationEditor),
        onRadiusChange = viewModel::onRadiusChange,
        onNotificationsChange = viewModel::onNotificationsChange,
        onLogoutClick = viewModel::onLogoutClick,
        modifier = modifier,
        onEditDog = viewModel::onEditDog,
        onDraftChange = viewModel::onDraftChange,
        onSaveDog = viewModel::onSaveDog,
        onCancelEdit = viewModel::onCancelEdit,
        onUseManualLocationChange = viewModel::onUseManualLocationChange,
        onEditLocation = viewModel::onEditLocation,
        onLocationDraftChange = viewModel::onLocationDraftChange,
        onFindLocation = viewModel::onFindLocation,
        onSaveLocation = viewModel::onSaveLocation,
        onCancelLocation = viewModel::onCancelLocation,
        onPhotoError = viewModel::onPhotoError,
    )
}

@Composable
fun ProfileContent(
    uiState: ProfileUiState,
    onRadiusChange: (Int) -> Unit,
    onNotificationsChange: (Boolean) -> Unit,
    onLogoutClick: () -> Unit,
    modifier: Modifier = Modifier,
    onEditDog: () -> Unit = {},
    onDraftChange: (DogDraft) -> Unit = {},
    onSaveDog: () -> Unit = {},
    onCancelEdit: () -> Unit = {},
    onUseManualLocationChange: (Boolean) -> Unit = {},
    onEditLocation: () -> Unit = {},
    onLocationDraftChange: (LocationDraft) -> Unit = {},
    onFindLocation: () -> Unit = {},
    onSaveLocation: () -> Unit = {},
    onCancelLocation: () -> Unit = {},
    onPhotoError: () -> Unit = {},
) {
    if (uiState.isLoading) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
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
            if (uiState.editor.draft == null) {
                Button(onClick = onEditDog, enabled = uiState.myDog != null, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.profile_edit_dog))
                }
                if (uiState.editor.saved) Text(stringResource(R.string.profile_saved),
                    color = MaterialTheme.colorScheme.primary)
            } else {
                DogEditor(uiState.editor, onDraftChange, onSaveDog, onCancelEdit, onPhotoError)
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            Text(stringResource(R.string.profile_settings), style = MaterialTheme.typography.titleMedium)
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RadiusSetting(radiusKm = uiState.searchRadiusKm, onRadiusChangeFinished = onRadiusChange)
                    Text(stringResource(R.string.settings_radius_hint), style = MaterialTheme.typography.bodySmall)
                    HorizontalDivider()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.settings_manual_location), style = MaterialTheme.typography.titleSmall)
                            Text(stringResource(R.string.settings_manual_location_hint), style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(checked = uiState.searchLocation.useManualLocation, onCheckedChange = onUseManualLocationChange)
                    }
                }
            }
            if (uiState.searchLocation.useManualLocation) {
                Text(stringResource(R.string.search_manual, uiState.searchLocation.label),
                    style = MaterialTheme.typography.titleSmall)
                Text("${uiState.searchLocation.latitude}, ${uiState.searchLocation.longitude}",
                    style = MaterialTheme.typography.bodySmall)
            }
            if (uiState.locationEditor.draft == null) {
                OutlinedButton(onClick = onEditLocation, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.search_change_location))
                }
                if (uiState.locationEditor.saved) Text(stringResource(R.string.location_saved),
                    color = MaterialTheme.colorScheme.primary)
            } else {
                LocationEditor(uiState.locationEditor, onLocationDraftChange, onFindLocation, onSaveLocation, onCancelLocation)
            }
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
            DogPhoto(
                photoName = myDog.dog.photoName,
                photoUri = myDog.dog.photoUri,
                description = stringResource(R.string.dog_photo_description, myDog.dog.name),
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DogEditor(
    state: ProfileEditorState,
    onChange: (DogDraft) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    onPhotoError: () -> Unit,
) {
    val draft = state.draft ?: return
    // TextFieldState procesa las teclas sin esperar a recomponer un Flow derivado.
    val name = rememberTextFieldState(draft.name)
    val breed = rememberTextFieldState(draft.breed)
    val currentDraft = { draft.copy(name = name.text.toString(), breed = breed.text.toString()) }
    val context = LocalContext.current
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                onChange(currentDraft().copy(photoUri = uri.toString()))
            } catch (_: SecurityException) { onPhotoError() }
        }
    }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.profile_edit_dog), style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(state = name, label = { Text(stringResource(R.string.field_dog_name)) },
                enabled = !state.saving, lineLimits = TextFieldLineLimits.SingleLine, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(state = breed, label = { Text(stringResource(R.string.field_dog_breed)) },
                enabled = !state.saving, lineLimits = TextFieldLineLimits.SingleLine, modifier = Modifier.fillMaxWidth())
            Text(stringResource(R.string.field_dog_size))
            DogSizeSelector(draft.size, { if (!state.saving) onChange(currentDraft().copy(size = it)) })
            Text(stringResource(R.string.profile_choose_photo), style = MaterialTheme.typography.titleSmall)
            DogPhoto(draft.photoName, draft.photoUri, stringResource(R.string.dog_photo_description, draft.name),
                Modifier.size(100.dp).clip(CircleShape))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(dogPhotos) { index, photo ->
                    val name = "dog_photo_${index + 1}"
                    Card(onClick = { if (!state.saving) onChange(currentDraft().copy(photoName = name, photoUri = null)) },
                        border = if (draft.photoName == name && draft.photoUri == null)
                            BorderStroke(3.dp, MaterialTheme.colorScheme.primary) else null) {
                        Image(painterResource(photo), stringResource(R.string.profile_sample_photo, index + 1),
                            Modifier.size(64.dp), contentScale = ContentScale.Crop)
                    }
                }
            }
            OutlinedButton(onClick = { photoPicker.launch(arrayOf("image/*")) }, enabled = !state.saving) {
                Text(stringResource(R.string.profile_gallery))
            }
            state.errorRes?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TextButton(onClick = onCancel, enabled = !state.saving) { Text(stringResource(R.string.action_cancel)) }
                Button(onClick = { onChange(currentDraft()); onSave() }, enabled = !state.saving) {
                    Text(stringResource(if (state.saving) R.string.profile_saving else R.string.action_save))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LocationEditor(state: LocationEditorState, onChange: (LocationDraft) -> Unit,
    onFind: () -> Unit, onSave: () -> Unit, onCancel: () -> Unit) {
    val draft = state.draft ?: return
    val query = rememberTextFieldState(draft.query)
    val latitude = rememberTextFieldState(draft.latitude)
    val longitude = rememberTextFieldState(draft.longitude)
    // Solo se sincronizan resultados programáticos (búsqueda), nunca cada pulsación.
    LaunchedEffect(draft) {
        query.edit { replace(0, length, draft.query) }
        latitude.edit { replace(0, length, draft.latitude) }
        longitude.edit { replace(0, length, draft.longitude) }
    }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.search_change_location), style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(state = query, label = { Text(stringResource(R.string.location_address)) },
                enabled = !state.saving && !state.searching, lineLimits = TextFieldLineLimits.SingleLine,
                modifier = Modifier.fillMaxWidth())
            OutlinedButton(onClick = { onChange(LocationDraft(query = query.text.toString())); onFind() },
                enabled = query.text.isNotBlank() && !state.searching && !state.saving) {
                Text(stringResource(if (state.searching) R.string.location_searching else R.string.location_find))
            }
            Text(stringResource(R.string.location_coordinates_hint), style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(state = latitude, label = { Text(stringResource(R.string.location_latitude)) },
                enabled = !state.saving && !state.searching, lineLimits = TextFieldLineLimits.SingleLine,
                modifier = Modifier.fillMaxWidth())
            OutlinedTextField(state = longitude, label = { Text(stringResource(R.string.location_longitude)) },
                enabled = !state.saving && !state.searching, lineLimits = TextFieldLineLimits.SingleLine,
                modifier = Modifier.fillMaxWidth())
            state.errorRes?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TextButton(onClick = onCancel, enabled = !state.saving) { Text(stringResource(R.string.action_cancel)) }
                Button(onClick = {
                    val lat = latitude.text.toString()
                    val lon = longitude.text.toString()
                    val coordinatesChanged = lat != draft.latitude || lon != draft.longitude
                    val queryChanged = query.text.toString() != draft.query
                    onChange(LocationDraft(
                        query = if (coordinatesChanged) "" else query.text.toString(),
                        latitude = if (queryChanged && !coordinatesChanged) "" else lat,
                        longitude = if (queryChanged && !coordinatesChanged) "" else lon,
                    ))
                    onSave()
                }, enabled = !state.saving && !state.searching) {
                    Text(stringResource(if (state.saving) R.string.profile_saving else R.string.location_use))
                }
            }
        }
    }
}
