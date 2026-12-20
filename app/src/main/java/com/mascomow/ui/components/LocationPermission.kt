package com.mascomow.ui.components

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Prepara el diálogo del sistema para pedir el permiso de ubicación aproximada.
 * Devuelve una función: al llamarla se muestra el diálogo; [onResult] recibe true/false.
 * Se usa en Home y en Quedadas (rememberLauncherForActivityResult es la forma Compose de pedir permisos).
 */
@Composable
fun rememberLocationPermissionRequester(onResult: (granted: Boolean) -> Unit): () -> Unit {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission(), onResult)
    return { launcher.launch(Manifest.permission.ACCESS_COARSE_LOCATION) }
}

/** Aviso con botón que se muestra cuando falta la ubicación (degradación elegante: la app sigue usable). */
@Composable
fun LocationBanner(
    message: String,
    buttonLabel: String,
    onButtonClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(message, style = MaterialTheme.typography.bodyMedium)
            Button(onClick = onButtonClick, modifier = Modifier.padding(top = 8.dp)) { Text(buttonLabel) }
        }
    }
}
