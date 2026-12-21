package com.mascomow.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun PageControls(page: Int, count: Int, onPageChange: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = { onPageChange(page - 1) }, enabled = page > 0) { Text("Anterior") }
            Text("Página ${page + 1}")
            TextButton(onClick = { onPageChange(page + 1) }, enabled = count == 30) { Text("Siguiente") }
        }
        Text("Hasta 30 resultados por página", style = MaterialTheme.typography.bodySmall)
    }
}
