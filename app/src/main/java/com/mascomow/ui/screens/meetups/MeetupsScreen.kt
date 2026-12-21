package com.mascomow.ui.screens.meetups

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import com.mascomow.data.local.catalog.MeetupPlaces
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.foundation.layout.heightIn
import com.mascomow.ui.components.DogPhoto
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.FilterChip
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import com.mascomow.data.repository.MeetupOrder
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
import com.mascomow.ui.components.LocationUnavailableAlert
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
    val editor by viewModel.editorState.collectAsStateWithLifecycle()
    LaunchedEffect(editor.createdId) {
        editor.createdId?.let { id -> viewModel.onCreatedHandled(); onMeetupClick(id) }
    }
    editor.draft?.let {
        MeetupEditor(editor, viewModel::onDraftChange, viewModel::onMunicipalityChange,
            viewModel::onPlaceSelected, viewModel::onPhotoError,
            viewModel::onCancelCreate, viewModel::onSaveMeetup)
    }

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
        onPageChange = viewModel::onPageChange,
        onOrderChange = viewModel::onOrderChange,
        onCreate = viewModel::onCreate,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MeetupsContent(
    uiState: MeetupsUiState,
    onRequestPermission: () -> Unit,
    onMeetupClick: (meetupId: Long) -> Unit,
    modifier: Modifier = Modifier,
    onExpandRadius: () -> Unit = {},
    onChangeLocation: () -> Unit = {},
    onPageChange: (Int) -> Unit = {},
    onOrderChange: (MeetupOrder) -> Unit = {},
    onCreate: () -> Unit = {},
) {
    if (uiState.isLoading) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    // En pantallas anchas la lista se limita a 720 dp y se centra, para que no quede estirada
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp,
                bottom = if (uiState.myLocation == null) 72.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(stringResource(R.string.screen_meetups), style = MaterialTheme.typography.headlineMedium)
            }
            item { Button(onClick = onCreate, modifier = Modifier.fillMaxWidth()) { Text("Crear quedada") } }
            item {
                Column {
                    Text("Ordenar por", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MeetupOrder.entries.forEach { order ->
                            FilterChip(selected = uiState.order == order,
                                enabled = order == MeetupOrder.RECOMMENDED || uiState.myLocation != null,
                                onClick = { onOrderChange(order) }, label = { Text(order.label) })
                        }
                    }
                }
            }
            if (uiState.outsideRadius) {
                item { Text("No hay quedadas dentro del radio. Mostramos otras opciones en páginas de 30.") }
            }
            item { com.mascomow.ui.components.PageControls(uiState.page, uiState.meetups.size, onPageChange) }
            if (uiState.meetups.isEmpty()) {
                item {
                    SearchEmptyState(if (uiState.page > 0) "No hay más quedadas. Puedes volver a la página anterior." else stringResource(R.string.meetups_empty, uiState.radiusKm),
                        uiState.radiusKm, onExpandRadius, onChangeLocation)
                }
            }

            items(uiState.meetups, key = { it.meetup.meetup.id }) { item ->
                MeetupCard(item = item, onClick = { onMeetupClick(item.meetup.meetup.id) })
            }
        }
        if (uiState.myLocation == null && uiState.locationStatus != LocationStatus.LOADING) {
            LocationUnavailableAlert(Modifier.align(Alignment.BottomEnd).padding(16.dp))
        }
    }
}

@Composable
private fun MeetupCard(item: MeetupItem, onClick: () -> Unit) {
    val meetup = item.meetup.meetup
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        com.mascomow.ui.components.DogPhoto(photoName = item.meetup.creatorPhotoName,
            photoUri = meetup.photoUri ?: item.meetup.creatorPhotoUri, description = "Imagen de ${meetup.title}",
            modifier = Modifier.fillMaxWidth().height(150.dp))
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(meetup.title, style = MaterialTheme.typography.titleMedium)
            meetup.locationLabel?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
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
            Text("${item.meetup.participantCount} asistentes", style = MaterialTheme.typography.labelLarge)
            if (item.meetup.isJoined) {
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

@Composable
private fun MeetupEditor(state: MeetupEditorState,
    onChange: (MeetupDraft) -> Unit, onMunicipalityChange: (String) -> Unit,
    onPlaceSelected: (String) -> Unit, onPhotoError: () -> Unit,
    onCancel: () -> Unit, onSave: () -> Unit) {
    val draft = state.draft ?: return
    val saving = state.saving
    val context = LocalContext.current
    val currentDraft by rememberUpdatedState(draft)
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                onChange(currentDraft.copy(photoUri = uri.toString()))
            } catch (_: SecurityException) { onPhotoError() }
        }
    }
    AlertDialog(onDismissRequest = { if (!saving) onCancel() }, title = { Text("Crear quedada") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Imagen de la quedada", style = MaterialTheme.typography.titleSmall)
                if (draft.photoUri != null) {
                    DogPhoto("dog_photo_1", draft.photoUri, "Imagen seleccionada para la quedada",
                        Modifier.fillMaxWidth().height(140.dp))
                }
                Button(onClick = { photoPicker.launch(arrayOf("image/*")) }, enabled = !saving,
                    modifier = Modifier.fillMaxWidth()) {
                    Text(if (draft.photoUri == null) "Añadir imagen" else "Cambiar imagen")
                }
                OutlinedTextField(value = draft.title, onValueChange = { onChange(draft.copy(title = it)) },
                    label = { Text("Título de la quedada") }, enabled = !saving, modifier = Modifier.fillMaxWidth())
                MeetupPlaceDropdown(
                    label = "Municipio",
                    value = draft.municipality,
                    options = MeetupPlaces.municipalities.map { it to it },
                    enabled = !saving,
                    onSelect = onMunicipalityChange,
                )
                MeetupPlaceDropdown(
                    label = "Lugar de encuentro",
                    value = draft.selectedPlace?.name.orEmpty(),
                    options = MeetupPlaces.inMunicipality(draft.municipality).map { it.id to it.name },
                    enabled = !saving && draft.municipality.isNotBlank(),
                    onSelect = onPlaceSelected,
                )
                OutlinedTextField(value = draft.date, onValueChange = { onChange(draft.copy(date = it)) },
                    label = { Text("Fecha (AAAA-MM-DD)") }, enabled = !saving, singleLine = true)
                OutlinedTextField(value = draft.time, onValueChange = { onChange(draft.copy(time = it)) },
                    label = { Text("Hora (HH:mm)") }, enabled = !saving, singleLine = true)
                Text("Hora local del dispositivo. Te unirás automáticamente como organizador.")
                state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = { TextButton(onClick = onSave, enabled = !saving) { Text(if (saving) "Guardando…" else "Crear") } },
        dismissButton = { TextButton(onClick = onCancel, enabled = !saving) { Text("Cancelar") } })
}

@Composable
private fun MeetupPlaceDropdown(
    label: String,
    value: String,
    options: List<Pair<String, String>>,
    enabled: Boolean,
    onSelect: (String) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Box {
            OutlinedButton(onClick = { expanded = true }, enabled = enabled,
                modifier = Modifier.fillMaxWidth()) {
                Text(value.ifBlank { "Selecciona ${label.lowercase()}" }, modifier = Modifier.weight(1f))
                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
            }
            DropdownMenu(expanded = expanded && enabled, onDismissRequest = { expanded = false },
                modifier = Modifier.heightIn(max = 260.dp).widthIn(max = 320.dp)) {
                options.forEach { (id, name) ->
                    DropdownMenuItem(text = { Text(name) }, onClick = {
                        expanded = false
                        onSelect(id)
                    })
                }
            }
        }
    }
}
