package com.dado.prezzicarburante.feature.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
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
internal fun NearbySearchScreen(
    form: NearbyForm,
    viewModel: NearbySearchViewModel,
    onSearch: () -> Unit,
    openStation: (OspzStation) -> Unit,
    selection: MapListSelection?,
    selectedIndex: Int?,
) {
    if (form.status == NearbyStatus.ConfirmApproximate) {
        AlertDialog(
            onDismissRequest = viewModel::leave,
            title = { Text(stringResource(R.string.nearby_approximate_title)) },
            text = { Text(stringResource(R.string.nearby_approximate_message)) },
            confirmButton = {
                TextButton(onClick = viewModel::continueWithApproximate) {
                    Text(stringResource(R.string.nearby_approximate_continue))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::leave) { Text(stringResource(R.string.search_heading)) }
            },
        )
    }
    val listState = rememberLazyListState()
    RevealMapStation(listState, selection, selectedIndex, form.stations.orEmpty().size)
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().safeDrawingPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SearchPair(
                firstFraction = 0.54f,
                first = { modifier ->
                    SearchControl(
                        stringResource(R.string.search_by_town), R.drawable.ic_search_back, modifier,
                        onClick = viewModel::leave,
                    )
                },
                second = { modifier ->
                    FilterPicker(
                        R.string.nearby_radius, R.drawable.ic_search_target, form.radiusKm, nearbyRadiiKm.toList(),
                        { stringResource(R.string.nearby_radius_km, it) }, viewModel::changeRadius, modifier,
                    )
                },
            )
        }
        item {
            SearchFilters(form.fuel, form.mode, viewModel::changeFuel, viewModel::changeMode)
        }
        item {
            SearchButton(R.string.nearby_submit, enabled = !form.busy, onClick = onSearch)
        }
        form.approximateAgeSeconds?.let { age ->
            item { Text(stringResource(R.string.nearby_approximate_age, age / 60, age % 60)) }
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
            NearbyStatus.CacheWriteError -> R.string.search_cache_write_error
            else -> null
        }
        message?.let { item { StatusText(it) } }
        form.savedAt?.let { time ->
            item { Text(stringResource(R.string.search_saved_at, italianDateTimeFormat.format(time))) }
        }
        form.stations?.let { stations ->
            if (form.status == NearbyStatus.Restored && stations.isNotEmpty()) {
                item { Text(stringResource(R.string.nearby_saved_distances), style = MaterialTheme.typography.bodySmall) }
            }
            form.coverageWarning?.let { item { StatusText(it) } }
            if (stations.isEmpty() && form.coverageWarning == null) {
                item { StatusText(R.string.nearby_empty) }
            }
            if (stations.isNotEmpty()) {
                item {
                    FilterPicker(
                        R.string.nearby_sort, R.drawable.ic_search_sort, form.sort, NearbySort.entries,
                        { stringResource(it.label) }, viewModel::changeSort, showTitle = true,
                    )
                }
            }
            itemsIndexed(stations, key = { _, row -> row.station.id }) { index, row ->
                val label = if (index == selectedIndex) selection?.label else null
                StationCard(row.station, form.fuel, row.distanceKm, label) { openStation(row.station) }
            }
        }
    }
}
