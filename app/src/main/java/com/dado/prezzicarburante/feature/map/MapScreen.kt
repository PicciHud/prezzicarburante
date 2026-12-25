package com.dado.prezzicarburante.feature.map

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.dado.prezzicarburante.R
import com.dado.prezzicarburante.data.map.MapNetworkWarning
import com.dado.prezzicarburante.data.map.MapStyle
import com.dado.prezzicarburante.data.mimit.OspzStation
import com.dado.prezzicarburante.feature.search.MapListSelection
import com.dado.prezzicarburante.feature.search.SearchFuel
import com.dado.prezzicarburante.feature.search.ServiceMode
import com.dado.prezzicarburante.feature.search.UnavailableCoordinatesWarning
import com.dado.prezzicarburante.feature.search.unavailableWarningCount
import com.dado.prezzicarburante.feature.settings.AboutLink

@Composable
internal fun MapScreen(
    results: MapSearchResults?,
    municipality: String,
    pending: Boolean,
    decision: MapDecision,
    requestedStationId: Long?,
    onAccept: () -> Unit,
    onRemember: () -> Unit,
    onReset: () -> Unit,
    onExit: () -> Unit,
    detailSheet: (@Composable (onClose: () -> Unit) -> Unit)?,
    onDetails: (OspzStation) -> Unit,
    onSelection: (MapListSelection?) -> Unit,
) {
    val accepted = decision.accepted
    var attempt by remember { mutableIntStateOf(0) }
    val area = remember(results) { results?.cameraArea() }
    // Keep the request through the notice and startup retries, never across replacement results.
    val session = remember(results, pending) { Any() }
    val entrySession = remember { session }
    val entryStationId = requestedStationId.takeIf { session === entrySession }
    var focusPending by remember { mutableStateOf(requestedStationId != null) }
    Column(Modifier.fillMaxSize()) {
        if (pending || area == null || results == null) {
            val message = mapUnavailableMessage(results, pending)
            val title = when {
                pending -> R.string.map_preview
                results == null -> R.string.map_start_title
                else -> R.string.map_search_area
            }
            MapMessage(title, message, onExit, loading = pending) {
                if (!pending) {
                    results?.coverageWarning?.let { Text(stringResource(it)) }
                    results?.exclusions?.unavailableWarningCount?.let { UnavailableCoordinatesWarning(it) }
                }
            }
        } else if (!accepted) {
            MapNotice(decision, onAccept, onRemember, onReset, onExit)
        } else {
            val visit = remember(session) { MapVisitState() }
            DisposableEffect(visit) {
                onDispose {
                    visit.clear()
                    onSelection(null)
                }
            }
            key(attempt, area, visit) {
                MapPanel(
                    area, accepted, visit, results, municipality, entryStationId, focusPending,
                    onTargetHandled = { focusPending = false },
                    onRetry = { attempt++ }, onExit = onExit, detailSheet = detailSheet,
                    onDetails = onDetails, onSelection = onSelection,
                )
            }
        }
    }
}

@Composable
private fun MapNotice(
    decision: MapDecision,
    onAccept: () -> Unit,
    onRemember: () -> Unit,
    onReset: () -> Unit,
    onExit: () -> Unit,
) {
    val body = when (decision) {
        MapDecision.Loading -> R.string.map_reading_choice
        MapDecision.Saving -> R.string.map_updating_choice
        else -> R.string.map_notice
    }
    MapMessage(
        R.string.map_notice_title, body, onExit, icon = R.drawable.ic_about_privacy,
        loading = decision.busy,
    ) {
        if (decision.canAccept) {
            MapPolicyLink()
            Text(
                stringResource(R.string.map_decision), style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val error = when (decision) {
            MapDecision.ReadError -> R.string.map_read_error
            MapDecision.WriteError -> R.string.map_write_error
            MapDecision.ResetError -> R.string.map_reset_error
            else -> null
        }
        if (error != null) {
            Surface(
                Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
            ) {
                Text(stringResource(error), Modifier.padding(12.dp))
            }
        }
        val action = Modifier.fillMaxWidth().heightIn(min = 52.dp)
        if (decision == MapDecision.ResetError) {
            Button(onClick = onReset, modifier = action) { Text(stringResource(R.string.search_retry)) }
        } else if (decision.canAccept) {
            Button(onClick = onAccept, modifier = action) {
                Text(stringResource(R.string.map_continue), textAlign = TextAlign.Center)
            }
            FilledTonalButton(onClick = onRemember, modifier = action) {
                Text(stringResource(R.string.map_remember), textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun MapMessage(
    title: Int,
    body: Int,
    onExit: () -> Unit,
    icon: Int = R.drawable.ic_map,
    loading: Boolean = false,
    failed: Boolean = false,
    details: @Composable () -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    key(title, body) {
        Box(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                color = colors.surfaceContainerLow,
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = if (failed) colors.errorContainer else colors.primaryContainer,
                        contentColor = if (failed) colors.onErrorContainer else colors.onPrimaryContainer,
                    ) {
                        Icon(painterResource(icon), null, Modifier.padding(14.dp).size(28.dp))
                    }
                    Text(
                        stringResource(title), Modifier.semantics { heading() },
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                    Text(
                        stringResource(body), Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    details()
                    TextButton(onClick = onExit, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.map_back), textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.MapPanel(
    area: MapArea,
    accepted: Boolean,
    visit: MapVisitState,
    results: MapSearchResults,
    municipality: String,
    entryStationId: Long?,
    focusPending: Boolean,
    onTargetHandled: () -> Unit,
    onRetry: () -> Unit,
    onExit: () -> Unit,
    detailSheet: (@Composable (onClose: () -> Unit) -> Unit)?,
    onDetails: (OspzStation) -> Unit,
    onSelection: (MapListSelection?) -> Unit,
) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val markers = remember(results) { results.markers }
    // Only the initial sheet opening is consumed. Marker taps never replace the entry point.
    val requestedIndex = remember(results, entryStationId) {
        entryStationId?.let { results.markerIndexFor(markers, it) }
    }
    val entry = requestedIndex?.let { markers[it] }
    val preview = remember(owner, context, area) {
        MapPreview(context.applicationContext, scope, MapStyle.Liberty, accepted, area, visit)
    }
    DisposableEffect(preview) {
        owner.lifecycle.addObserver(preview)
        onDispose {
            owner.lifecycle.removeObserver(preview)
            preview.close()
        }
    }
    detailSheet?.invoke {
        // The native overlay may still be restarting after a background stop.
        preview.content?.let { preview.clearSelection(it) }
        if (visit.selectedStationId != null) {
            visit.select(null)
            onSelection(null)
        }
    }
    if (preview.failed) {
        MapMessage(
            R.string.map_failed, R.string.map_failure_detail, onExit,
            icon = R.drawable.ic_settings_info, failed = true,
        ) {
            Button(onClick = onRetry, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                Text(stringResource(R.string.search_retry))
            }
        }
        return
    }
    BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
        var top by remember { mutableIntStateOf(0) }
        var bottom by remember { mutableIntStateOf(0) }
        val data = preview.content
        var picked by remember(data, results) { mutableStateOf(emptyList<Int>()) }
        var sheetHeight by remember(data, results, picked) { mutableIntStateOf(0) }
        val density = LocalDensity.current
        val sheetOffset = if (detailSheet == null) with(density) { sheetHeight.toDp() } else 0.dp
        val reserved = with(density) { (top + bottom).toDp() }
        if (data != null && top > 0 && bottom > 0) {
            key(data) {
                val insets = MapInsets(top, bottom)
                AndroidView(
                    factory = { context ->
                        preview.mount(context, data, entry?.point, insets)
                    },
                    update = {
                        preview.updatePrices(data, markers, results.fuel, results.reference, insets) { indices ->
                            picked = indices
                            val selection = results.listSelection(markers, indices)
                            visit.select(selection?.stationId)
                            onSelection(selection)
                        }
                    },
                    modifier = Modifier.fillMaxSize().onGloballyPositioned { preview.panels.map = it },
                    onReset = null,
                    onRelease = { if (preview.content === data) preview.close() },
                )
                if (!preview.loading) {
                    LaunchedEffect(data, markers) {
                        if (focusPending && entryStationId != null) {
                            onTargetHandled()
                            requestedIndex?.let { preview.selectFromList(data, markers, it) }
                        } else if (visit.selectedStationId != null) {
                            val index = visit.restoredIndex(results, markers)
                            if (index != null) {
                                preview.restoreStation(data, markers, index)
                            } else {
                                visit.select(null)
                                onSelection(null)
                            }
                        }
                    }
                }
                if (detailSheet == null && picked.isNotEmpty()) {
                    val scale = results.priceScale
                    val close = { preview.clearSelection(data) }
                    Box(Modifier.fillMaxSize().padding(top = reserved)) {
                        key(picked) {
                            if (picked.size > 1) {
                                MapClusterSheet(
                                    results, markers, picked, scale, preview.panels, close, onHeight = { sheetHeight = it },
                                ) { index ->
                                    preview.chooseStation(data, markers, index)
                                }
                            } else {
                                val index = picked.single()
                                val marker = markers[index]
                                val station = remember(results, marker) { results.stationFor(marker) }
                                if (station != null) {
                                    MapStationSheet(station, results.fuel, scale, preview.panels, close, onDetails) { height ->
                                        sheetHeight = height
                                        preview.stationMeasured(data, markers, index, height)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        // Leave the links visible when the summary has to scroll on short or large-text screens.
        val headerLimit = if (maxHeight < 360.dp || density.fontScale > 1.3f) 0.5f else 0.4f
        MapSummary(
            results, municipality, preview.networkWarning, !preview.loading && preview.incompleteTiles,
            preview.canReload, preview.reloading, preview::reload, preview.panels,
            Modifier.align(Alignment.TopCenter).heightIn(max = maxHeight * headerLimit)
                .onSizeChanged { if (it.height > 0) top = it.height },
        )
        MapControls(
            results, preview, entry,
            Modifier.align(Alignment.BottomCenter).padding(bottom = sheetOffset)
                .heightIn(max = (maxHeight * 0.25f).coerceAtLeast(64.dp).coerceAtMost(maxHeight * 0.35f))
                .onSizeChanged { if (it.height > 0) bottom = it.height },
        )
        if (preview.loading) {
            Surface(
                modifier = Modifier.align(Alignment.Center).padding(
                    start = 16.dp, end = 16.dp,
                    top = with(density) { top.toDp() }, bottom = with(density) { bottom.toDp() },
                ).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 4.dp,
            ) {
                Row(Modifier.verticalScroll(rememberScrollState()).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 3.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(stringResource(R.string.map_loading), style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

internal fun mapWarningMessage(networkWarning: MapNetworkWarning?, incompleteTiles: Boolean): Int? =
    when (networkWarning) {
        MapNetworkWarning.Offline -> R.string.map_network_offline
        MapNetworkWarning.Unvalidated -> R.string.map_network_unvalidated
        null -> if (incompleteTiles) R.string.map_tiles_incomplete else null
    }

@Composable
private fun MapSummary(
    results: MapSearchResults,
    municipality: String,
    networkWarning: MapNetworkWarning?,
    incompleteTiles: Boolean,
    canReload: Boolean,
    reloading: Boolean,
    onReload: () -> Unit,
    panels: MapPanels,
    modifier: Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val area = results.radiusKm?.let { stringResource(R.string.map_nearby_area, it) } ?: municipality
    val mode = if (results.mode == ServiceMode.Both) R.string.search_mode_both else results.mode.label
    Column(
        modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().weight(1f, fill = false)
                .mapPanel(panels, MaterialTheme.shapes.extraLarge),
            shape = MaterialTheme.shapes.extraLarge,
            color = colors.surface,
            shadowElevation = 4.dp,
        ) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                FlowRow(
                    Modifier.fillMaxWidth().semantics(mergeDescendants = true) { heading() },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(area, Modifier.padding(end = 8.dp), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(R.string.map_price_title, stringResource(results.fuel.label), stringResource(mode)),
                        style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant,
                    )
                }
                val message = mapWarningMessage(networkWarning, incompleteTiles)
                if (message != null) {
                    // Light error tones in dark or dynamic themes can wash out white text.
                    val warningRed = remember(colors.error) {
                        colors.error.takeIf { it.luminance() <= 0.18f } ?: lightColorScheme().error
                    }
                    Column(
                        Modifier.fillMaxWidth()
                            .background(warningRed, MaterialTheme.shapes.small)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            stringResource(message),
                            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                            color = Color.White, style = MaterialTheme.typography.bodyMedium,
                        )
                        if (networkWarning == null && (canReload || reloading)) {
                            OutlinedButton(
                                onClick = onReload,
                                enabled = canReload,
                                modifier = Modifier.align(Alignment.CenterHorizontally).heightIn(min = 48.dp),
                                border = BorderStroke(1.dp, Color.White),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = Color.White, disabledContentColor = Color.White,
                                ),
                            ) {
                                if (reloading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp,
                                    )
                                    Spacer(Modifier.width(8.dp))
                                }
                                Text(
                                    stringResource(if (reloading) R.string.map_reloading else R.string.map_reload),
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }
                ProvideTextStyle(MaterialTheme.typography.bodySmall) {
                    results.coverageWarning?.let { Text(stringResource(it)) }
                    if (results.missingLocationCount > 0) Text(stringResource(R.string.map_some_missing))
                    if (results.radiusKm != null && results.reference == null) {
                        Text(stringResource(R.string.map_restored_position))
                    }
                }
            }
        }
        Surface(
            modifier = Modifier.mapPanel(panels, MaterialTheme.shapes.medium),
            shape = MaterialTheme.shapes.medium, color = colors.surface,
        ) {
            FlowRow(horizontalArrangement = Arrangement.End) {
                AboutLink(R.string.map_tiles, R.string.map_tiles_url, compact = true)
                AboutLink(R.string.map_osm_short, R.string.map_osm_url, compact = true)
            }
        }
    }
}

@Composable
private fun MapControls(
    results: MapSearchResults,
    preview: MapPreview,
    entry: MapPriceMarker?,
    modifier: Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f)) {
            Surface(
                modifier = Modifier.mapPanel(preview.panels, MaterialTheme.shapes.large),
                shape = MaterialTheme.shapes.large, color = colors.surface, shadowElevation = 2.dp,
            ) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp)) {
                    val legend = if (results.fuel == SearchFuel.Methane) R.string.map_legend_kg else R.string.map_legend_litre
                    Text(stringResource(legend), style = MaterialTheme.typography.labelLarge)
                    if (results.mode == ServiceMode.Both) {
                        Text(stringResource(R.string.map_minimum), style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
        results.recentreLabel(entry)?.let { label ->
            Surface(
                onClick = { preview.recentre(results, entry) }, enabled = !preview.loading && !preview.reloading,
                modifier = Modifier.size(48.dp).mapPanel(preview.panels, CircleShape), shape = CircleShape,
                color = colors.surface, contentColor = colors.primary, shadowElevation = 4.dp,
            ) {
                Icon(
                    painterResource(R.drawable.ic_map_recentre),
                    contentDescription = stringResource(label),
                    modifier = Modifier.padding(12.dp),
                )
            }
        }
    }
}
