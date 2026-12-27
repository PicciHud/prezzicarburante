package com.dado.prezzicarburante.feature.search

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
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
import kotlinx.coroutines.flow.first

internal val italianDateTimeFormat: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", Locale.ITALY).withZone(ZoneId.of("Europe/Rome"))

private enum class MunicipalityView { Results, Edit, Form }

@Composable
internal fun MunicipalitySearchScreen(
    viewModel: MunicipalitySearchViewModel,
    nearby: NearbySearchViewModel,
    onNearby: () -> Unit,
    fillUpTenths: Int?,
    selection: MapListSelection?,
    clearSelection: () -> Unit,
    mapAction: @Composable (Long, Modifier) -> Unit,
) {
    val form by viewModel.state.collectAsState()
    val defaultMunicipality by viewModel.defaultMunicipality.collectAsState()
    val focus = LocalFocusManager.current
    var view by rememberSaveable { mutableStateOf(MunicipalityView.Results) }
    val submit = {
        view = MunicipalityView.Results
        focus.clearFocus()
        clearSelection()
        viewModel.search()
    }
    val detail by viewModel.detail.collectAsState()
    val nearbyForm by nearby.state.collectAsState()
    val minimum = remember(form.stations, nearbyForm.stations, nearbyForm.status) { activeMinimum(form, nearbyForm) }
    detail?.let {
        StationDetailDialog(
            it, viewModel::closeStation, viewModel::loadStationDetail, viewModel::toggleStationOffers,
            fillUpTenths, minimum, mapAction,
        )
    }
    val formState = rememberLazyListState()
    val selectedIndex = remember(selection, form, nearbyForm) { selection?.rowIndex(form, nearbyForm) }
    if (selection != null && selectedIndex == null) {
        LaunchedEffect(selection) { clearSelection() }
    }
    val openStation: (OspzStation) -> Unit = { station ->
        if (selection != null && selection.stationId != station.id) clearSelection()
        viewModel.openStation(station)
    }
    if (nearbyForm.status != NearbyStatus.Hidden) {
        NearbySearchScreen(
            nearbyForm, nearby, fillUpTenths, minimum, handleBack = detail == null, clearSelection = clearSelection,
            onSearch = {
                clearSelection()
                onNearby()
            },
            openStation = openStation, selection = selection, selectedIndex = selectedIndex,
        )
        return
    }
    if (form.status == SearchStatus.Restoring) {
        Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }
    val retry = form.status == SearchStatus.NetworkError || form.status == SearchStatus.InvalidResponse ||
        form.status == SearchStatus.BoundaryError
    val stations = form.stations.takeUnless { form.status == SearchStatus.Loading }
    val showingResults = stations != null && (view == MunicipalityView.Results || selectedIndex != null)
    fun showForm(destination: MunicipalityView) {
        clearSelection()
        formState.requestScrollToItem(0)
        view = destination
    }
    // Back from results must not create a loop with Back from an explicit edit.
    BackHandler(enabled = detail == null && (showingResults || (view == MunicipalityView.Edit && stations != null))) {
        if (showingResults) showForm(MunicipalityView.Form) else view = MunicipalityView.Results
    }
    if (stations != null && showingResults) {
        if (selectedIndex != null) LaunchedEffect(selection) { view = MunicipalityView.Results }
        val estimates = remember(stations, fillUpTenths) { fillUpTenths?.let { FillUpEstimates(it) } }
        SearchResultsList(selection, selectedIndex, stations.size) {
            item {
                SearchResultsHeader(form.town, municipalityHint(form), stations.size, form.fuel, form.mode) {
                    showForm(MunicipalityView.Edit)
                }
            }
            municipalityStatus(form)
            if (retry) item { SearchButton(stringResource(R.string.search_retry), true, submit) }
            form.savedAt?.let { time -> item { LastSearchTime(time) } }
            form.exclusions?.unavailableWarningCount?.let { item { UnavailableCoordinatesWarning(it) } }
            if (stations.isEmpty()) {
                item { StatusText(if (form.allExcluded) R.string.search_all_excluded else R.string.search_empty) }
            } else {
                item {
                    Text(
                        stringResource(R.string.search_price_order), Modifier.padding(vertical = 8.dp),
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
                itemsIndexed(stations) { index, station ->
                    val label = if (index == selectedIndex) selection?.label else null
                    StationCard(
                        station, form.fuel, form.mode, minimum, estimates,
                        first = index == 0, last = index == stations.lastIndex, selectionLabel = label,
                    ) { openStation(station) }
                }
            }
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().imePadding(),
        state = formState,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = SearchFormArrangement,
    ) {
        item { SearchHeader() }
        item {
            SearchModeSelector(
                nearby = false,
                nearbyEnabled = form.status != SearchStatus.Loading,
                onSwitch = {
                    focus.clearFocus()
                    nearby.open(form)
                },
            )
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MunicipalityField(form, viewModel::changeTown, { focus.clearFocus() })
                Text(
                    municipalityHint(form),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                defaultMunicipality?.takeIf { it.istatCode != form.selected?.istatCode }?.let { place ->
                    TextButton(
                        enabled = form.status != SearchStatus.Loading,
                        onClick = {
                            focus.clearFocus()
                            view = MunicipalityView.Edit
                            viewModel.useDefaultMunicipality()
                        },
                    ) {
                        Text(stringResource(R.string.search_use_default, place.officialName, place.displayProvince))
                    }
                }
            }
        }
        form.suggestions?.let { matches ->
            if (matches.isEmpty()) item { StatusText(R.string.search_town_no_match) }
            items(matches, key = { it.istatCode }) { place ->
                ListItem(
                    leadingContent = { Icon(painterResource(R.drawable.ic_search_back), contentDescription = null) },
                    headlineContent = { Text(place.officialName) },
                    supportingContent = { Text(stringResource(R.string.search_area, place.displayProvince, place.displayRegion)) },
                    modifier = Modifier.clickable {
                        view = MunicipalityView.Edit
                        viewModel.selectMunicipality(place.istatCode)
                        focus.clearFocus()
                    },
                )
            }
        }
        if (form.catalogueUnavailable) item { StatusText(R.string.search_catalogue_unavailable) }
        item {
            SearchFilters(
                form.fuel, form.mode,
                onFuelChange = {
                    view = MunicipalityView.Edit
                    viewModel.changeFuel(it)
                },
                onModeChange = {
                    view = MunicipalityView.Edit
                    viewModel.changeMode(it)
                },
            )
        }
        item {
            SearchButton(
                stringResource(if (retry) R.string.search_retry else R.string.search_submit),
                enabled = form.canSearch && form.status != SearchStatus.Loading,
                onClick = submit,
            )
        }
        municipalityStatus(form)
    }
}

private fun LazyListScope.municipalityStatus(form: SearchForm) {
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
        SearchStatus.HistoryUnavailable -> item { StatusText(R.string.search_history_unavailable) }
        SearchStatus.CacheWriteError -> item { StatusText(R.string.search_cache_write_error) }
    }
}

@Composable
internal fun SearchResultsList(
    selection: MapListSelection?,
    selectedIndex: Int?,
    stationCount: Int,
    content: LazyListScope.() -> Unit,
) {
    val state = rememberLazyListState()
    RevealMapStation(state, selection, selectedIndex, stationCount)
    LazyColumn(
        state = state,
        modifier = Modifier.fillMaxSize().safeDrawingPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        item { SearchHeader() }
        content()
    }
}

@Composable
private fun RevealMapStation(
    state: LazyListState,
    selection: MapListSelection?,
    selectedIndex: Int?,
    stationCount: Int,
) {
    if (selection == null || selectedIndex == null) return
    // Both lists end with station rows. Count the measured header items, including optional warnings.
    // Do this only on return, so sorting or scrolling by hand cannot trigger a second jump.
    LaunchedEffect(selection) {
        val layout = snapshotFlow { state.layoutInfo }.first { it.totalItemsCount >= stationCount }
        val target = layout.totalItemsCount - stationCount + selectedIndex
        val visible = layout.visibleItemsInfo.firstOrNull { it.index == target }
        if (visible == null || visible.offset < layout.viewportStartOffset ||
            visible.offset + visible.size > layout.viewportEndOffset
        ) {
            state.scrollToItem(target)
        }
    }
}

// Keep out-of-bounds counts internal, without reserving a list item or map space for them.
internal val MunicipalityExclusions.unavailableWarningCount: Int?
    get() = unavailable.takeIf { it > 0 }

@Composable
internal fun UnavailableCoordinatesWarning(count: Int, modifier: Modifier = Modifier) {
    Text(
        pluralStringResource(R.plurals.search_unavailable, count, count),
        modifier = modifier, style = MaterialTheme.typography.bodyMedium,
    )
}

@Composable
internal fun StatusText(message: Int) {
    Text(stringResource(message), modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
}

@Composable
private fun MunicipalityField(
    form: SearchForm,
    onTownChange: (String) -> Unit,
    onDone: () -> Unit,
) {
    val title = stringResource(R.string.search_town)
    val enabled = !form.catalogueUnavailable
    val interactions = remember { MutableInteractionSource() }
    val focused by interactions.collectIsFocusedAsState()
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceContainerHigh,
        contentColor = if (enabled) colors.onSurface else colors.onSurface.copy(alpha = 0.38f),
        border = if (focused) BorderStroke(2.dp, colors.primary) else null,
    ) {
        val style = MaterialTheme.typography.titleMedium
        BasicTextField(
            value = form.town,
            onValueChange = onTownChange,
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = title },
            textStyle = style.copy(color = LocalContentColor.current),
            singleLine = true,
            enabled = enabled,
            interactionSource = interactions,
            cursorBrush = SolidColor(colors.primary),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            decorationBox = { input ->
                Box(
                    Modifier.fillMaxWidth().heightIn(min = searchControlHeight)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (form.town.isEmpty()) {
                        Text(
                            title, Modifier.clearAndSetSemantics { }, style = style,
                            color = if (enabled) colors.onSurfaceVariant else LocalContentColor.current,
                        )
                    }
                    input()
                }
            },
        )
    }
}

@Composable
private fun municipalityHint(form: SearchForm): String {
    val selected = form.selected
    val legacyTown = form.legacyTown
    return when {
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
internal fun stationTitle(station: OspzStation): String =
    displayBrand(station.brand) ?: station.name?.trim()?.takeIf { it.isNotEmpty() }
        ?: stringResource(R.string.station_fallback, station.id)

@Composable
internal fun stationCommunication(station: OspzStation): String =
    station.insertDate?.let { date ->
        stringResource(R.string.station_last_communication, italianDateTimeFormat.format(date))
    } ?: stringResource(R.string.station_communication_missing)
