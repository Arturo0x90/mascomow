package com.mascomow.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mascomow.R
import com.mascomow.ui.theme.MascomowTheme

/**
 * Tarjeta de un perro para la cuadrícula de Home: foto, nombre, raza, estrellas y distancia.
 * [distanceKm] es null cuando no tenemos la ubicación del usuario (entonces no se muestra).
 */
@Composable
fun DogCard(
    name: String,
    breed: String,
    averageScore: Double?,
    distanceKm: Double?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    photoName: String = "dog_photo_1",
    photoUri: String? = null,
) {
    Card(onClick = onClick, modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        DogPhoto(
            photoName = photoName, photoUri = photoUri,
            description = stringResource(R.string.dog_photo_description, name),
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.3f),
        )
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                breed,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            StarRating(score = averageScore, modifier = Modifier.padding(top = 6.dp))
            if (distanceKm != null) {
                Text(
                    text = stringResource(R.string.distance_km, distanceKm),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 200)
@Composable
private fun DogCardPreview() {
    MascomowTheme {
        DogCard("Toby", "Beagle", 4.3, 2.4, onClick = {}, photoName = "dog_photo_2")
    }
}
