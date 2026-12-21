package com.mascomow.ui.screens.dogdetail

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Button
import androidx.compose.material3.Slider
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mascomow.R
import com.mascomow.data.local.entity.DogEntity
import com.mascomow.data.local.entity.DogSize
import com.mascomow.data.local.entity.DogWithReputation
import com.mascomow.data.local.entity.ReviewEntity
import com.mascomow.data.local.entity.ReviewWithAuthor
import com.mascomow.ui.components.DogPhoto
import com.mascomow.ui.components.MascomowTopBar
import com.mascomow.ui.components.StarRating
import com.mascomow.ui.components.labelRes
import com.mascomow.ui.theme.MascomowTheme
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

/** "Screen" del detalle: crea su ViewModel pasándole el dogId que llegó por la ruta. */
@Composable
fun DogDetailScreen(
    dogId: Long,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DogDetailViewModel = koinViewModel(parameters = { parametersOf(dogId) }),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val editor by viewModel.editorState.collectAsStateWithLifecycle()
    if (editor.open) {
        AlertDialog(onDismissRequest = viewModel::onCancelRating, title = { Text("Valorar sociabilidad") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${editor.score} de 5 estrellas")
                    StarRating(score = editor.score.toDouble())
                    Slider(value = editor.score.toFloat(), onValueChange = {
                        viewModel.onRatingChange(it.toInt(), editor.comment)
                    }, valueRange = 1f..5f, steps = 3, enabled = !editor.saving)
                    OutlinedTextField(value = editor.comment, onValueChange = {
                        viewModel.onRatingChange(editor.score, it)
                    }, label = { Text("Tu experiencia con este perro") }, enabled = !editor.saving,
                        supportingText = { Text("${editor.comment.length}/1000") })
                    editor.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = { TextButton(onClick = viewModel::onSaveRating, enabled = !editor.saving) {
                Text(if (editor.saving) "Guardando…" else "Guardar")
            } },
            dismissButton = { TextButton(onClick = viewModel::onCancelRating, enabled = !editor.saving) { Text("Cancelar") } })
    }
    DogDetailContent(uiState = uiState, onBack = onBack, modifier = modifier, onRate = viewModel::onRate,
        ratingSaved = editor.saved)
}

@Composable
fun DogDetailContent(
    uiState: DogDetailUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onRate: () -> Unit = {},
    ratingSaved: Boolean = false,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            MascomowTopBar(title = uiState.dog?.dog?.name ?: stringResource(R.string.screen_dog_detail), onBack = onBack)
        },
    ) { innerPadding ->
        val dog = uiState.dog
        when {
            uiState.isLoading -> Box(Modifier.fillMaxSize().padding(innerPadding), Alignment.Center) {
                CircularProgressIndicator()
            }
            dog == null -> Box(Modifier.fillMaxSize().padding(innerPadding), Alignment.Center) {
                Text(stringResource(R.string.dog_not_found))
            }
            else -> DogDetailList(dog = dog, reviews = uiState.reviews, modifier = Modifier.padding(innerPadding),
                canRate = uiState.canRate, hasReview = uiState.ownReview != null, onRate = onRate, ratingSaved = ratingSaved)
        }
    }
}

/** Una sola LazyColumn: primero la ficha del perro y después una fila por valoración. */
@Composable
private fun DogDetailList(
    dog: DogWithReputation,
    reviews: List<ReviewWithAuthor>,
    modifier: Modifier = Modifier,
    canRate: Boolean = false,
    hasReview: Boolean = false,
    onRate: () -> Unit = {},
    ratingSaved: Boolean = false,
) {
    // En pantallas anchas la lista se limita a 720 dp y se centra, para que no quede estirada
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(16.dp),
        ) {
            item { DogHeader(dog) }
            if (canRate) {
                item { Button(onClick = onRate, modifier = Modifier.fillMaxWidth()) {
                    Text(if (hasReview) "Editar mi valoración" else "Valorar a este perro")
                } }
            }
            if (ratingSaved) { item { Text("Valoración guardada.") } }
            item {
                Text(
                    text = stringResource(R.string.reviews_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            if (reviews.isEmpty()) {
                item { Text(stringResource(R.string.reviews_empty)) }
            }
            items(reviews, key = { it.review.id }) { ReviewItem(it) }
        }
    }
}

@Composable
private fun DogHeader(dogWithReputation: DogWithReputation) {
    val dog = dogWithReputation.dog
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        DogPhoto(
            photoName = dog.photoName, photoUri = dog.photoUri,
            description = stringResource(R.string.dog_photo_description, dog.name),
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.6f),
        )
        Text(dog.name, style = MaterialTheme.typography.headlineMedium)
        Text(
            text = "${dog.breed} · ${stringResource(dog.size.labelRes())}",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            // Etiqueta de carácter derivada de la media (ver Temperament)
            AssistChip(
                onClick = {},
                label = { Text(stringResource(dogWithReputation.temperament.labelRes())) },
            )
            StarRating(score = dogWithReputation.averageScore, starSize = 20.dp)
        }
        Text(
            text = pluralStringResource(
                R.plurals.reviews_count, dogWithReputation.reviewCount, dogWithReputation.reviewCount,
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ReviewItem(reviewWithAuthor: ReviewWithAuthor) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(reviewWithAuthor.authorName, style = MaterialTheme.typography.titleSmall)
                StarRating(score = reviewWithAuthor.review.score.toDouble())
            }
            Text(reviewWithAuthor.review.comment, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DogDetailContentPreview() {
    val dog = DogEntity(
        id = 1, ownerId = 1, name = "Toby", breed = "Beagle", size = DogSize.MEDIANO,
        latitude = 0.0, longitude = 0.0, photoRes = R.drawable.dog_photo_1,
    )
    MascomowTheme {
        DogDetailContent(
            uiState = DogDetailUiState(
                isLoading = false,
                dog = DogWithReputation(dog, averageScore = 4.5, reviewCount = 2),
                reviews = listOf(
                    ReviewWithAuthor(ReviewEntity(1, 1, 2, 5, "Súper sociable."), "Lucía"),
                    ReviewWithAuthor(ReviewEntity(2, 1, 3, 4, "Muy buen compañero."), "Pablo"),
                ),
            ),
            onBack = {},
        )
    }
}
