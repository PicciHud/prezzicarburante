package com.dado.prezzicarburante.feature.map

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.dado.prezzicarburante.R
import com.dado.prezzicarburante.data.map.MapStyle
import com.dado.prezzicarburante.feature.search.MapListSelection
import com.dado.prezzicarburante.feature.search.ServiceMode
import com.dado.prezzicarburante.feature.search.UnavailableCoordinatesWarning
import com.dado.prezzicarburante.feature.search.unavailableWarningCount
import com.dado.prezzicarburante.feature.settings.AboutLink
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun MapScreen(
    results: MapSearchResults?,
    pending: Boolean,
    decision: MapDecision,
    requestedStationId: Long?,
    onAccept: () -> Unit,
    onRemember: () -> Unit,
    onReset: () -> Unit,
    onExit: () -> Unit,
    onSelection: (MapListSelection?) -> Unit,
) {
    val accepted = decision.accepted
    var attempt by remember { mutableIntStateOf(0) }
    val area = remember(results) { results?.cameraArea() }
    // Keep the request through the notice and startup retries, never across replacement results.
    var target by remember { mutableStateOf(requestedStationId) }
    DisposableEffect(results, pending) {
        onDispose { target = null }
    }
    Column(Modifier.fillMaxSize()) {
        Text(
            if (results != null && area != null && !pending && accepted) {
                val mode = if (results.mode == ServiceMode.Both) R.string.map_minimum else results.mode.label
                stringResource(R.string.map_price_title, stringResource(results.fuel.label), stringResource(mode))
            } else stringResource(R.string.map_preview),
            Modifier.padding(horizontal = 16.dp, vertical = 8.dp).semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
        )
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
                    results?.exclusions?.unavailableWarningCount?.let { UnavailableCoordinatesWarning(it) }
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
            results.exclusions?.unavailableWarningCount?.let {
                UnavailableCoordinatesWarning(it, Modifier.padding(horizontal = 16.dp))
            }
            results.coverageWarning?.let { Text(stringResource(it), Modifier.padding(horizontal = 16.dp)) }
            if (results.missingLocationCount > 0) {
                Text(stringResource(R.string.map_some_missing), Modifier.padding(horizontal = 16.dp))
            }
            key(attempt, area) {
                MapPanel(
                    area, accepted, results, target, onTargetHandled = { target = null },
                    onRetry = { attempt++ }, onExit = onExit, onSelection = onSelection,
                )
            }
        }
    }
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
    target: Long?,
    onTargetHandled: () -> Unit,
    onRetry: () -> Unit,
    onExit: () -> Unit,
    onSelection: (MapListSelection?) -> Unit,
) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val markers = remember(results) { results.priceMarkers() }
    val requestedIndex = remember(results, target) { target?.let { results.markerIndexFor(markers, it) } }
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
    if (results.radiusKm != null && results.reference == null) {
        Text(
            stringResource(R.string.map_restored_position),
            Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
    // Keep the linked credits next to the map without obscuring prices or the station sheet.
    FlowRow(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.End) {
        AboutLink(R.string.map_tiles, R.string.map_tiles_url, compact = true)
        AboutLink(R.string.map_osm_short, R.string.map_osm_url, compact = true)
    }
    Box(Modifier.fillMaxWidth().weight(1f)) {
        preview.content?.let { data ->
            key(data) {
                var picked by remember(results) { mutableStateOf(emptyList<Int>()) }
                var sheetHeight by remember(results, picked) { mutableIntStateOf(0) }
                DisposableEffect(results) {
                    onDispose { onSelection(null) }
                }
                AndroidView(
                    factory = { context -> preview.mount(context, data, requestedIndex?.let { markers[it].point }) },
                    update = {
                        preview.updatePrices(data, markers, results.fuel, results.reference) { indices ->
                            picked = indices
                            onSelection(results.listSelection(markers, indices))
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                    onReset = null,
                    onRelease = { if (preview.content === data) preview.close() },
                )
                if (!preview.loading && target != null) {
                    LaunchedEffect(data, markers, target) {
                        onTargetHandled()
                        requestedIndex?.let { index ->
                            preview.selectFromList(data, markers, index)
                        }
                    }
                }
                if (!preview.loading && results.reference != null) {
                    val bottom = with(LocalDensity.current) { sheetHeight.toDp() }
                    Surface(
                        onClick = preview::recentre,
                        modifier = Modifier.align(Alignment.BottomEnd)
                            .padding(end = 16.dp, bottom = bottom + 16.dp).size(48.dp),
                        shape = CircleShape,
                        color = Color.White,
                        contentColor = Color.Black,
                        shadowElevation = 4.dp,
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_map_recentre),
                            contentDescription = stringResource(results.reference.kind.recentreLabel),
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
                if (picked.isNotEmpty()) {
                    val scale = remember(markers) { MarkerPriceScale(markers) }
                    val close = { preview.clearSelection(data) }
                    key(picked) {
                        if (picked.size > 1) {
                            MapClusterSheet(
                                results, markers, picked, scale, close, onHeight = { sheetHeight = it },
                            ) { index ->
                                preview.chooseStation(data, markers, index)
                            }
                        } else {
                            val index = picked.single()
                            val marker = markers[index]
                            val station = remember(results, marker) { results.stationFor(marker) }
                            if (station != null) {
                                MapStationSheet(station, results.fuel, scale, close) { height ->
                                    sheetHeight = height
                                    preview.stationMeasured(data, markers, index, height)
                                }
                            }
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
}

@Composable
internal fun StyleNotices(onClose: () -> Unit) {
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
        icon = { Icon(painterResource(R.drawable.ic_about_license), contentDescription = null) },
        title = { Text(stringResource(R.string.map_notices_title)) },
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
