package com.dado.prezzicarburante.feature.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.dado.prezzicarburante.R
import com.dado.prezzicarburante.data.mimit.OspzStation
import com.dado.prezzicarburante.data.nearby.nearbyRadiiKm

@Composable
internal fun NearbyControls(form: NearbyForm, changeRadius: (Int) -> Unit, onSearch: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.nearby_privacy), style = MaterialTheme.typography.bodySmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FilterPicker(
                R.string.nearby_radius, form.radiusKm, nearbyRadiiKm.toList(),
                { stringResource(R.string.nearby_radius_km, it) }, changeRadius,
            )
            Button(onClick = onSearch, enabled = !form.busy) { Text(stringResource(R.string.nearby_action)) }
        }
    }
}

@Composable
internal fun NearbySearchScreen(
    form: NearbyForm,
    viewModel: NearbySearchViewModel,
    onSearch: (SearchFuel, ServiceMode) -> Unit,
    openStation: (OspzStation) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().safeDrawingPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Text(stringResource(R.string.nearby_action), style = MaterialTheme.typography.headlineMedium) }
        item {
            TextButton(onClick = viewModel::leave) { Text(stringResource(R.string.search_heading)) }
        }
        item {
            FilterPicker(R.string.search_fuel, form.fuel, SearchFuel.entries, { stringResource(it.label) }, viewModel::changeFuel)
        }
        item {
            FilterPicker(R.string.search_mode, form.mode, ServiceMode.entries, { stringResource(it.label) }, viewModel::changeMode)
        }
        item { NearbyControls(form, viewModel::changeRadius) { onSearch(form.fuel, form.mode) } }
        form.fallbackAgeSeconds?.let { age ->
            item { Text(stringResource(R.string.nearby_recent_location, age)) }
        }
        if (form.busy) item { CircularProgressIndicator() }
        val message = when (form.status) {
            NearbyStatus.AwaitingPermission -> R.string.nearby_permission_pending
            NearbyStatus.Denied -> R.string.nearby_permission_denied
            NearbyStatus.Locating -> R.string.nearby_locating
            NearbyStatus.Interrupted -> R.string.nearby_interrupted
            NearbyStatus.Unavailable -> R.string.nearby_location_unavailable
            NearbyStatus.Searching -> R.string.search_loading
            NearbyStatus.Failed -> R.string.nearby_search_failed
            else -> null
        }
        message?.let { item { StatusText(it) } }
        form.result?.let { result ->
            result.coverageWarning?.let { item { StatusText(it) } }
            if (result.stations.isEmpty() && result.coverageWarning == null) {
                item { StatusText(R.string.nearby_empty) }
            }
            items(result.stations, key = { it.station.id }) { row ->
                StationCard(row.station, form.fuel, row.distanceKm) { openStation(row.station) }
            }
        }
    }
}
