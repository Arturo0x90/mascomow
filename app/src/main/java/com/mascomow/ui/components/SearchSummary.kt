package com.mascomow.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mascomow.R

@Composable
fun SearchSummary(manualLocationLabel: String?, locationAvailable: Boolean, radiusKm: Int, results: String) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(if (manualLocationLabel != null) stringResource(R.string.search_manual, manualLocationLabel)
                else stringResource(if (locationAvailable) R.string.search_device else R.string.search_no_location),
                style = MaterialTheme.typography.titleSmall)
            Text(results, style = MaterialTheme.typography.titleLarge)
            Text(if (locationAvailable) stringResource(R.string.search_radius, radiusKm)
                else stringResource(R.string.search_all), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.search_source_hint), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun SearchEmptyState(message: String, radiusKm: Int,
    onExpandRadius: () -> Unit, onChangeLocation: () -> Unit) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(message, style = MaterialTheme.typography.bodyLarge)
            Text(stringResource(R.string.search_data_hint), style = MaterialTheme.typography.bodyMedium)
            Button(onClick = onChangeLocation) { Text(stringResource(R.string.search_change_location)) }
            if (radiusKm < 50) {
                OutlinedButton(onClick = onExpandRadius) { Text(stringResource(R.string.search_expand)) }
            }
        }
    }
}
