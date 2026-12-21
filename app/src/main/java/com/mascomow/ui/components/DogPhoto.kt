package com.mascomow.ui.components

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.mascomow.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Nombres estables en Room: los identificadores R pueden cambiar al actualizar el APK. */
val dogPhotos = listOf(
    R.drawable.dog_photo_1, R.drawable.dog_photo_2, R.drawable.dog_photo_3,
    R.drawable.dog_photo_4, R.drawable.dog_photo_5, R.drawable.dog_photo_6,
    R.drawable.dog_photo_7, R.drawable.dog_photo_8, R.drawable.dog_photo_9,
    R.drawable.dog_photo_10, R.drawable.dog_photo_11, R.drawable.dog_photo_12,
)

fun dogPhotoResource(name: String): Int =
    dogPhotos.getOrElse((name.removePrefix("dog_photo_").toIntOrNull() ?: 1) - 1) { dogPhotos.first() }

@Composable
fun DogPhoto(photoName: String, photoUri: String?, description: String?, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    // Decodificación fuera del hilo UI y tamaño limitado para fotos grandes de la galería.
    val bitmap by produceState<ImageBitmap?>(null, photoUri) {
        value = null
        if (photoUri != null) value = withContext(Dispatchers.IO) {
            runCatching {
                val uri = Uri.parse(photoUri)
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                val options = BitmapFactory.Options().apply {
                    inSampleSize = 1
                    while (bounds.outWidth / inSampleSize > 1200 || bounds.outHeight / inSampleSize > 1200) {
                        inSampleSize *= 2
                    }
                }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, options)?.asImageBitmap()
                }
            }.getOrNull()
        }
    }
    if (bitmap != null) {
        Image(bitmap = bitmap!!, contentDescription = description, contentScale = ContentScale.Crop, modifier = modifier)
    } else {
        Image(painter = painterResource(dogPhotoResource(photoName)), contentDescription = description,
            contentScale = ContentScale.Crop, modifier = modifier)
    }
}
