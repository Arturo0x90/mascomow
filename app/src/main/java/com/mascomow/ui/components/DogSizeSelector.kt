package com.mascomow.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.mascomow.data.local.entity.DogSize

/** Selector de una sola opción entre los tres tamaños. */
@Composable
fun DogSizeSelector(selected: DogSize, onSelected: (DogSize) -> Unit) {
    val sizes = DogSize.entries
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        sizes.forEachIndexed { index, size ->
            SegmentedButton(
                selected = size == selected,
                onClick = { onSelected(size) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = sizes.size),
            ) {
                Text(stringResource(size.labelRes()))
            }
        }
    }
}
