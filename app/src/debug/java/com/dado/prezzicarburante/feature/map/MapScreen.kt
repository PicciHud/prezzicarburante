package com.dado.prezzicarburante.feature.map

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.dado.prezzicarburante.R
import com.dado.prezzicarburante.data.map.MapStyle
import com.dado.prezzicarburante.data.mimit.OspzStation
import com.dado.prezzicarburante.feature.search.DirectionsButton
import com.dado.prezzicarburante.feature.search.MunicipalityWarnings
import com.dado.prezzicarburante.feature.search.SearchFuel
import com.dado.prezzicarburante.feature.search.ServiceMode
import com.dado.prezzicarburante.feature.search.modeLabel
import com.dado.prezzicarburante.feature.search.priceText
import com.dado.prezzicarburante.feature.search.stationCommunication
import com.dado.prezzicarburante.feature.search.stationTitle
import com.dado.prezzicarburante.feature.settings.AboutLink
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun MapScreen(
    results: MapSearchResults?,
    pending: Boolean,
    decision: MapDecision,
    onAccept: () -> Unit,
    onRemember: () -> Unit,
    onReset: () -> Unit,
    onExit: () -> Unit,
) {
    val accepted = decision.accepted
    var notices by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }
    val area = remember(results) { results?.mapArea() }
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                if (results != null && area != null && !pending && accepted) {
                    val mode = if (results.mode == ServiceMode.Both) R.string.map_minimum else results.mode.label
                    stringResource(R.string.map_price_title, stringResource(results.fuel.label), stringResource(mode))
                } else stringResource(R.string.map_preview),
                Modifier.weight(1f).semantics { heading() },
                style = MaterialTheme.typography.titleMedium,
            )
            TextButton(onClick = { notices = true }) { Text(stringResource(R.string.map_notices)) }
        }
        if (pending || area == null || results == null) {
            val message = when {
                pending -> R.string.search_loading
                results == null -> R.string.map_start_search
                results.municipalityMessage != null -> results.municipalityMessage
                results.missingLocationCount > 0 -> R.string.map_no_locations
                results.coverageWarning != null -> R.string.map_incomplete
                results.radiusKm != null -> R.string.nearby_empty
                else -> R.string.search_empty
            }
            MapMessage(R.string.map_search_area, message, onExit = onExit) {
                if (!pending) {
                    results?.coverageWarning?.let { Text(stringResource(it)) }
                    results?.exclusions?.let { MunicipalityWarnings(it) }
                }
            }
        } else if (!accepted) {
            if (decision.busy) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            } else {
                MapMessage(R.string.map_notice_title, R.string.map_notice, onExit) {
                    Text(stringResource(R.string.map_decision), style = MaterialTheme.typography.bodyMedium)
                    val error = when (decision) {
                        MapDecision.ReadError -> R.string.map_read_error
                        MapDecision.WriteError -> R.string.map_write_error
                        MapDecision.ResetError -> R.string.map_reset_error
                        else -> null
                    }
                    if (error != null) Text(stringResource(error), color = MaterialTheme.colorScheme.error)
                    if (decision == MapDecision.ResetError) {
                        Button(onClick = onReset, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.search_retry))
                        }
                    } else {
                        Button(onClick = onAccept, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.map_continue))
                        }
                        OutlinedButton(onClick = onRemember, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.map_remember))
                        }
                    }
                }
            }
        } else {
            val referenceLabel = results.reference?.kind?.label
                ?: if (results.radiusKm != null) R.string.map_restored_position else null
            if (referenceLabel != null) {
                Text(
                    stringResource(referenceLabel), Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            results.exclusions?.let { MunicipalityWarnings(it, Modifier.padding(horizontal = 16.dp)) }
            results.coverageWarning?.let { Text(stringResource(it), Modifier.padding(horizontal = 16.dp)) }
            if (results.missingLocationCount > 0) {
                Text(stringResource(R.string.map_some_missing), Modifier.padding(horizontal = 16.dp))
            }
            key(attempt, area) {
                MapPanel(area, accepted, results, onRetry = { attempt++ }, onExit = onExit)
            }
        }
    }
    if (notices) StyleNotices { notices = false }
}

@Composable
private fun MapMessage(
    title: Int,
    body: Int,
    onExit: () -> Unit,
    action: Int? = null,
    onAction: () -> Unit = {},
    details: @Composable () -> Unit = {},
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(title), style = MaterialTheme.typography.headlineSmall)
        Text(stringResource(body))
        details()
        if (action != null) {
            Button(onClick = onAction, modifier = Modifier.fillMaxWidth()) { Text(stringResource(action)) }
        }
        OutlinedButton(onClick = onExit, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.map_back))
        }
    }
}

@Composable
private fun ColumnScope.MapPanel(
    area: MapArea,
    accepted: Boolean,
    results: MapSearchResults,
    onRetry: () -> Unit,
    onExit: () -> Unit,
) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val markers = remember(results) { results.priceMarkers() }
    val preview = remember(owner, context, area) {
        MapPreview(context.applicationContext, scope, MapStyle.Liberty, accepted, area)
    }
    DisposableEffect(preview) {
        owner.lifecycle.addObserver(preview)
        onDispose {
            owner.lifecycle.removeObserver(preview)
            preview.close()
        }
    }
    if (preview.failed) {
        MapMessage(R.string.map_failed, R.string.map_failure_detail, onExit, R.string.search_retry, onRetry)
        return
    }
    Box(Modifier.fillMaxWidth().weight(1f)) {
        preview.content?.let { data ->
            key(data) {
                var picked by remember(results) { mutableStateOf<MapPick?>(null) }
                AndroidView(
                    factory = { preview.mount(it, data) },
                    update = {
                        preview.updatePrices(data, markers, results.fuel, results.reference) { picked = it }
                    },
                    modifier = Modifier.fillMaxSize(),
                    onReset = null,
                    onRelease = { if (preview.content === data) preview.close() },
                )
                picked?.let { pick ->
                    val station = remember(results, pick.marker) { results.stationFor(pick.marker) }
                    if (station != null) {
                        key(pick.marker.id) {
                            MapStationCard(station, results.fuel, pick.cardAtTop) { preview.clearSelection(data) }
                        }
                    }
                }
            }
        }
        if (preview.loading) {
            Surface(
                modifier = Modifier.align(Alignment.Center),
                shape = MaterialTheme.shapes.large,
                tonalElevation = 4.dp,
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(stringResource(R.string.map_loading), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
    Surface(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surface) {
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            AboutLink(R.string.map_provider, R.string.map_provider_url)
            AboutLink(R.string.map_tiles, R.string.map_tiles_url)
            AboutLink(R.string.map_osm, R.string.map_osm_url)
        }
    }
}

@Composable
private fun MapStationCard(station: OspzStation, fuel: SearchFuel, atTop: Boolean, onClose: () -> Unit) {
    // Keep the map size fixed and leave the opposite half available for gestures.
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val alignment = if (atTop) Alignment.TopCenter else Alignment.BottomCenter
        ElevatedCard(
            modifier = Modifier.align(alignment).widthIn(max = 420.dp).fillMaxWidth()
                .heightIn(max = maxHeight / 2).padding(8.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
        ) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(stationTitle(station), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
                station.address?.takeIf { it.isNotBlank() }?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium)
                }
                for (offer in station.fuels) {
                    Text(
                        stringResource(
                            R.string.detail_offer,
                            stringResource(modeLabel(offer.isSelf)),
                            priceText(offer.price, fuel.priceFormat),
                        ),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                Text(stationCommunication(station), style = MaterialTheme.typography.bodySmall)
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onClose) { Text(stringResource(R.string.detail_close)) }
                    station.location?.let { DirectionsButton(it) }
                }
            }
        }
    }
}

@Composable
private fun StyleNotices(onClose: () -> Unit) {
    val assets = LocalContext.current.assets
    val unavailable = stringResource(R.string.map_notices_error)
    val text by produceState<String?>(null, assets, unavailable) {
        value = withContext(Dispatchers.IO) {
            try {
                listOf("NOTICE.txt", "licenses/openfreemap-styles.txt", "licenses/liberty.txt", "licenses/dark.txt")
                    .joinToString("\n\n") { name -> assets.open("map/$name").bufferedReader().use { it.readText() } }
            } catch (_: IOException) {
                unavailable
            }
        }
    }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.map_notices)) },
        text = {
            val content = text
            if (content == null) {
                CircularProgressIndicator()
            } else {
                SelectionContainer {
                    Text(content, Modifier.verticalScroll(rememberScrollState()), style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onClose) { Text(stringResource(R.string.detail_close)) }
        },
    )
}
