package com.dado.prezzicarburante.feature.search

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.dado.prezzicarburante.R
import com.dado.prezzicarburante.data.mimit.OspzStation
import com.dado.prezzicarburante.data.mimit.PriceInThousandths
import java.math.BigDecimal
import java.text.NumberFormat
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

internal val italianDateTimeFormat: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", Locale.ITALY).withZone(ZoneId.of("Europe/Rome"))

@Composable
internal fun MunicipalitySearchScreen(
    viewModel: MunicipalitySearchViewModel,
    nearby: NearbySearchViewModel,
    onNearby: (SearchFuel, ServiceMode) -> Unit,
) {
    val form by viewModel.state.collectAsState()
    val focus = LocalFocusManager.current
    val submit = {
        focus.clearFocus()
        viewModel.search()
    }
    val detail by viewModel.detail.collectAsState()
    detail?.let { StationDetailDialog(it, viewModel::closeStation, viewModel::openStation) }
    val listState = rememberLazyListState()
    val nearbyForm by nearby.state.collectAsState()
    if (nearbyForm.status != NearbyStatus.Hidden) {
        BackHandler(enabled = detail == null, onBack = nearby::leave)
        NearbySearchScreen(nearbyForm, nearby, onNearby, viewModel::openStation)
        return
    }
    if (form.status == SearchStatus.Restoring) {
        Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().imePadding(),
        state = listState,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Text(stringResource(R.string.search_heading), style = MaterialTheme.typography.headlineMedium) }
        item {
            OutlinedTextField(
                value = form.town, onValueChange = viewModel::changeTown,
                label = { Text(stringResource(R.string.search_town)) },
                supportingText = {
                    val selected = form.selected
                    val legacyTown = form.legacyTown
                    Text(when {
                        selected != null -> stringResource(R.string.search_area, selected.displayProvince, selected.displayRegion)
                        legacyTown != null -> {
                            val region = stringArrayResource(R.array.ospz_regions)
                                .firstOrNull { it.substringBefore('|').toIntOrNull() == legacyTown.regionId }
                                ?.substringAfter('|')
                            val area = if (region == null) legacyTown.province
                                else stringResource(R.string.search_area, legacyTown.province, region)
                            stringResource(R.string.search_saved_area, area)
                        }
                        else -> stringResource(R.string.search_town_hint)
                    })
                },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                enabled = !form.catalogueUnavailable,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
            )
        }
        form.suggestions?.let { matches ->
            if (matches.isEmpty()) item { StatusText(R.string.search_town_no_match) }
            items(matches, key = { it.istatCode }) { place ->
                ListItem(
                    headlineContent = { Text(place.officialName) },
                    supportingContent = { Text(stringResource(R.string.search_area, place.displayProvince, place.displayRegion)) },
                    modifier = Modifier.clickable {
                        viewModel.selectMunicipality(place.istatCode)
                        focus.clearFocus()
                    },
                )
            }
        }
        if (form.catalogueUnavailable) item { StatusText(R.string.search_catalogue_unavailable) }
        item {
            FilterPicker(R.string.search_fuel, form.fuel, SearchFuel.entries, { stringResource(it.label) }, viewModel::changeFuel)
        }
        item {
            FilterPicker(R.string.search_mode, form.mode, ServiceMode.entries, { stringResource(it.label) }, viewModel::changeMode)
        }
        item {
            Text(stringResource(R.string.search_privacy), style = MaterialTheme.typography.bodySmall)
            Button(onClick = submit, enabled = form.canSearch && form.status != SearchStatus.Loading) {
                val retry = form.status == SearchStatus.NetworkError || form.status == SearchStatus.InvalidResponse ||
                    form.status == SearchStatus.BoundaryError
                Text(stringResource(if (retry) R.string.search_retry else R.string.search_submit))
            }
        }
        item {
            val next = nearbyForm.forNewSearch(form)
            if (next.fuel != form.fuel || next.mode != form.mode) {
                Text(
                    stringResource(R.string.nearby_filters, stringResource(next.fuel.label), stringResource(next.mode.label)),
                    style = MaterialTheme.typography.titleSmall,
                )
            }
            NearbyControls(next, nearby::changeRadius, enabled = form.status != SearchStatus.Loading) {
                focus.clearFocus()
                onNearby(next.fuel, next.mode)
            }
        }
        when (form.status) {
            SearchStatus.Idle, SearchStatus.Restoring -> Unit
            SearchStatus.Loading -> item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    StatusText(R.string.search_loading)
                }
            }
            SearchStatus.NetworkError, SearchStatus.InvalidResponse -> item {
                StatusText(when {
                    form.selected?.requestTowns?.size == 2 -> R.string.search_paired_incomplete
                    form.status == SearchStatus.NetworkError -> R.string.search_network_error
                    else -> R.string.search_data_error
                })
            }
            SearchStatus.BoundaryError -> item { StatusText(R.string.search_boundary_error) }
            SearchStatus.UnresolvedSnapshot -> item { StatusText(R.string.search_unresolved_snapshot) }
            SearchStatus.CacheReadError -> item { StatusText(R.string.search_cache_read_error) }
            SearchStatus.CacheWriteError -> item { StatusText(R.string.search_cache_write_error) }
        }
        form.savedAt?.let { time ->
            item { Text(stringResource(R.string.search_saved_at, italianDateTimeFormat.format(time))) }
        }
        form.exclusions?.let { item { MunicipalityWarnings(it) } }
        form.stations?.let { stations ->
            if (stations.isEmpty()) {
                item { StatusText(if (form.allExcluded) R.string.search_all_excluded else R.string.search_empty) }
            } else {
                items(stations) { station ->
                    StationCard(station, form.fuel) { viewModel.openStation(station) }
                }
            }
        }
    }
}

@Composable
internal fun MunicipalityWarnings(counts: MunicipalityExclusions, modifier: Modifier = Modifier) {
    Column(modifier) {
        if (counts.outside > 0) {
            Text(
                pluralStringResource(R.plurals.search_outside, counts.outside, counts.outside),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (counts.unavailable > 0) {
            Text(
                pluralStringResource(R.plurals.search_unavailable, counts.unavailable, counts.unavailable),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
internal fun StatusText(message: Int) {
    Text(stringResource(message), modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
}

@Composable
internal fun <T> FilterPicker(
    title: Int,
    selected: T,
    options: List<T>,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }) {
            Text(stringResource(title, label(selected)))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(text = { Text(label(option)) }, onClick = {
                    expanded = false
                    onSelect(option)
                })
            }
        }
    }
}

@Composable
internal fun priceText(price: PriceInThousandths?, unitFormat: Int): String {
    if (price == null) return stringResource(R.string.price_missing)
    val format = remember {
        NumberFormat.getNumberInstance(Locale.ITALY).apply {
            minimumFractionDigits = 3
            maximumFractionDigits = 3
        }
    }
    return stringResource(unitFormat, format.format(BigDecimal.valueOf(price.value, 3)))
}

internal fun modeLabel(isSelf: Boolean?): Int = when (isSelf) {
    true -> R.string.mode_self
    false -> R.string.mode_served
    null -> R.string.mode_unknown
}

@Composable
internal fun stationTitle(station: OspzStation): String {
    val brand = station.brand.orEmpty().trim()
    return when (brand.filterNot(Char::isWhitespace).lowercase(Locale.ROOT)) {
        "", "pompebianche", "bandieranonselezionata" ->
            station.name?.trim()?.takeIf { it.isNotEmpty() } ?: stringResource(R.string.station_fallback, station.id)
        else -> brand
    }
}

@Composable
internal fun StationCard(station: OspzStation, selectedFuel: SearchFuel, distanceKm: Double? = null, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stationTitle(station), style = MaterialTheme.typography.titleMedium)
            station.address?.takeIf { it.isNotBlank() }?.let { Text(it) }
            distanceKm?.let {
                Text(stringResource(R.string.nearby_distance, it), style = MaterialTheme.typography.bodyMedium)
            }
            val communication = station.insertDate?.let { date ->
                stringResource(R.string.station_last_communication, italianDateTimeFormat.format(date))
            } ?: stringResource(R.string.station_communication_missing)
            Text(communication, style = MaterialTheme.typography.bodySmall)
            for (fuel in station.fuels) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(modeLabel(fuel.isSelf)))
                    Text(priceText(fuel.price, selectedFuel.priceFormat), style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}
