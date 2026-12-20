package com.mascomow.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mascomow.R
import com.mascomow.ui.theme.StarYellow
import kotlin.math.roundToInt

/**
 * Cinco estrellas (rellenas hasta la nota redondeada) y la nota media en número.
 * Si [score] es null (sin valoraciones) se pintan todas vacías y un guion.
 */
@Composable
fun StarRating(
    score: Double?,
    modifier: Modifier = Modifier,
    starSize: Dp = 16.dp,
) {
    val filledStars = score?.roundToInt() ?: 0
    val description = if (score != null) {
        stringResource(R.string.rating_description, score)
    } else {
        stringResource(R.string.temperament_unrated)
    }

    Row(
        modifier = modifier.clearAndSetSemantics { contentDescription = description }, // lectores de pantalla
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(5) { index ->
            Icon(
                imageVector = Icons.Filled.Star,
                contentDescription = null,
                tint = if (index < filledStars) StarYellow else MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.size(starSize),
            )
        }
        Spacer(Modifier.width(6.dp))
        Text(
            text = if (score != null) "%.1f".format(score) else "–",
            style = MaterialTheme.typography.labelMedium,
        )
    }
}
