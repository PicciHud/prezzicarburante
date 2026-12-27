package com.dado.prezzicarburante.feature.search

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
    fillUpTenths: Int?,
    minimum: Long?,
    handleBack: Boolean,
    clearSelection: () -> Unit,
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
    var editing by rememberSaveable { mutableStateOf(false) }
    val stations = form.stations
    val submitLabel = stringResource(R.string.nearby_submit, form.radiusKm)
    val submit = {
        editing = false
        onSearch()
    }
    BackHandler(enabled = handleBack) {
        if (editing && stations != null) editing = false else viewModel.leave()
    }
    if (stations != null && (!editing || selectedIndex != null)) {
        if (selectedIndex != null) LaunchedEffect(selection) { editing = false }
        val estimates = remember(form.stationsByPrice, fillUpTenths) { fillUpTenths?.let { FillUpEstimates(it) } }
        SearchResultsList(selection, selectedIndex, stations.size) {
            item {
                SearchResultsHeader(
                    stringResource(R.string.nearby_action),
                    stringResource(R.string.nearby_radius, stringResource(R.string.nearby_radius_km, form.radiusKm)),
                    stations.size, form.fuel, form.mode,
                ) {
                    clearSelection()
                    editing = true
                }
            }
            if (form.status == NearbyStatus.CacheWriteError) item { StatusText(R.string.search_cache_write_error) }
            form.savedAt?.let { time -> item { LastSearchTime(time) } }
            form.approximateAgeSeconds?.let { age ->
                item { Text(stringResource(R.string.nearby_approximate_age, age / 60, age % 60)) }
            }
            if (form.status == NearbyStatus.Restored && stations.isNotEmpty()) {
                item { Text(stringResource(R.string.nearby_saved_distances), style = MaterialTheme.typography.bodySmall) }
            }
            form.coverageWarning?.let { item { StatusText(it) } }
            if (form.status == NearbyStatus.Failed) {
                item { SearchButton(submitLabel, true, submit) }
            } else if (stations.isEmpty() && form.coverageWarning == null) {
                item { StatusText(R.string.nearby_empty) }
            }
            if (stations.isNotEmpty()) {
                item {
                    FilterPicker(
                        R.string.nearby_sort_title, R.string.nearby_sort, form.sort, NearbySort.entries,
                        { stringResource(it.label) }, viewModel::changeSort, showTitle = true,
                        modifier = Modifier.padding(vertical = 8.dp), icon = R.drawable.ic_search_sort,
                    )
                }
            }
            itemsIndexed(stations, key = { _, row -> row.station.id }) { index, row ->
                val label = if (index == selectedIndex) selection?.label else null
                StationCard(
                    row.station, form.fuel, form.mode, minimum, estimates,
                    first = index == 0, last = index == stations.lastIndex,
                    distanceKm = row.distanceKm, selectionLabel = label,
                ) { openStation(row.station) }
            }
        }
        return
    }
    LazyColumn(
        state = rememberLazyListState(),
        modifier = Modifier.fillMaxSize().safeDrawingPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = SearchFormArrangement,
    ) {
        item { SearchHeader() }
        item { SearchModeSelector(nearby = true, onSwitch = viewModel::leave) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterPicker(
                    R.string.settings_radius, R.string.nearby_radius, form.radiusKm, nearbyRadiiKm.toList(),
                    { stringResource(R.string.nearby_radius_km, it) }, viewModel::changeRadius,
                )
                Text(
                    stringResource(R.string.nearby_radius_hint),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            SearchFilters(form.fuel, form.mode, viewModel::changeFuel, viewModel::changeMode)
        }
        item { SearchButton(submitLabel, !form.busy, submit) }
        if (stations == null) form.approximateAgeSeconds?.let { age ->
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
            NearbyStatus.Failed -> if (stations == null) R.string.nearby_search_failed else null
            else -> null
        }
        message?.let { item { StatusText(it) } }
    }
}
