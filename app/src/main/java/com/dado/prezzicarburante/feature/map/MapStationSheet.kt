package com.dado.prezzicarburante.feature.map

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dado.prezzicarburante.R
import com.dado.prezzicarburante.data.mimit.OspzFuelPrice
import com.dado.prezzicarburante.data.mimit.OspzStation
import com.dado.prezzicarburante.feature.search.SearchFuel
import com.dado.prezzicarburante.feature.search.StationActions
import com.dado.prezzicarburante.feature.search.StationBrandLogo
import com.dado.prezzicarburante.feature.search.modeLabel
import com.dado.prezzicarburante.feature.search.priceText
import com.dado.prezzicarburante.feature.search.stationCommunication
import com.dado.prezzicarburante.feature.search.stationTitle
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

// Keep the sheet inside the map viewport. The map stays interactive below the credit links.
@Composable
internal fun MapStationSheet(
    station: OspzStation,
    fuel: SearchFuel,
    scale: MarkerPriceScale,
    panels: MapPanels,
    onClose: () -> Unit,
    onDetails: (OspzStation) -> Unit,
    onHeight: (Int) -> Unit,
) {
    MapBottomSheet(panels, onClose, onHeight, R.drawable.ic_settings_close) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            StationSummary(station, fuel, scale)
            Text(
                stationCommunication(station), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            StationActions(station, R.drawable.ic_directions) { _, modifier ->
                FilledTonalButton(
                    onClick = { onDetails(station) }, modifier = modifier,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Text(stringResource(R.string.map_station_details))
                }
            }
        }
    }
}

@Composable
private fun StationSummary(station: OspzStation, fuel: SearchFuel, scale: MarkerPriceScale) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val stack = maxWidth < 320.dp * LocalDensity.current.fontScale.coerceAtLeast(1f) ||
            station.fuels.any { it.price == null }
        if (stack) {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                StationHeading(station, Modifier.fillMaxWidth())
                StationOffers(station, fuel, scale)
            }
        } else {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                StationHeading(station, Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                StationOffers(station, fuel, scale)
            }
        }
    }
}

@Composable
private fun StationOffers(station: OspzStation, fuel: SearchFuel, scale: MarkerPriceScale) {
    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (offer in station.fuels) {
            CompactOffer(offer, fuel, scale.style(offer.price?.value))
        }
    }
}

@Composable
private fun CompactOffer(offer: OspzFuelPrice, fuel: SearchFuel, style: MarkerStyle) {
    Column(
        Modifier.semantics(mergeDescendants = true) { },
        horizontalAlignment = Alignment.End,
    ) {
        PriceBadge(offer, fuel, style)
        Text(
            stringResource(modeLabel(offer.isSelf)), style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
internal fun MapClusterSheet(
    results: MapSearchResults,
    markers: List<MapPriceMarker>,
    members: List<Int>,
    scale: MarkerPriceScale,
    panels: MapPanels,
    onClose: () -> Unit,
    onHeight: (Int) -> Unit,
    onChoose: (Int) -> Unit,
) {
    val title = stringResource(R.string.map_choose_station)
    MapBottomSheet(panels, onClose, onHeight, R.drawable.ic_sheet_close) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().semantics { paneTitle = title },
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 12.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
                    val count = pluralStringResource(R.plurals.map_group_title, members.size, members.size)
                    Text(
                        stringResource(R.string.map_group_order, count),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(members, key = { it }) { index ->
                val marker = markers[index]
                val station = remember(results, marker) { results.stationFor(marker) } ?: return@items
                StationChoice(station, results.fuel, scale.style(marker.thousandths)) { onChoose(index) }
            }
        }
    }
}

@Composable
private fun StationChoice(station: OspzStation, fuel: SearchFuel, style: MarkerStyle, onChoose: () -> Unit) {
    val offer = station.fuels.first()
    Surface(
        onClick = onChoose,
        modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        BoxWithConstraints(Modifier.padding(12.dp)) {
            val stack = maxWidth < 300.dp * LocalDensity.current.fontScale.coerceAtLeast(1f) || offer.price == null
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StationBrandLogo(station.brand, size = 32.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stationTitle(station), style = MaterialTheme.typography.titleMedium)
                        station.address?.takeIf { it.isNotBlank() }?.let {
                            Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (!stack) CompactOffer(offer, fuel, style)
                    Icon(
                        painterResource(R.drawable.ic_station_next), contentDescription = null,
                        modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary,
                    )
                }
                if (stack) SheetPrice(offer, fuel, style)
            }
        }
    }
}

@Composable
private fun MapBottomSheet(
    panels: MapPanels,
    onClose: () -> Unit,
    onHeight: (Int) -> Unit,
    closeIcon: Int,
    content: @Composable () -> Unit,
) {
    val visible = remember { MutableTransitionState(false).apply { targetState = true } }
    val threshold = with(LocalDensity.current) { 48.dp.toPx() }
    var drag by remember { mutableFloatStateOf(0f) }
    val scope = rememberCoroutineScope()
    var rebound by remember { mutableStateOf<Job?>(null) }
    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds(), contentAlignment = Alignment.BottomCenter) {
        val limit = maxHeight * 0.62f
        AnimatedVisibility(
            visibleState = visible,
            enter = slideInVertically(animationSpec = tween(220)) { it },
        ) {
            val sheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            Surface(
                modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth().heightIn(max = limit)
                    .onSizeChanged { onHeight(it.height) }
                    .graphicsLayer { translationY = drag }.mapPanel(panels, sheetShape)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                shape = sheetShape,
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp,
            ) {
                // Keep a scrollable viewport even when the map has little height left in landscape.
                val short = limit < 128.dp
                val handleHeight = if (short) 16.dp else 48.dp
                Box(Modifier.padding(horizontal = 16.dp)) {
                    Box(Modifier.padding(top = handleHeight, end = if (short) 52.dp else 0.dp)) {
                        content()
                    }
                    Box(
                        Modifier.fillMaxWidth().height(handleHeight).draggable(
                            state = rememberDraggableState { drag = (drag + it).coerceAtLeast(0f) },
                            orientation = Orientation.Vertical,
                            onDragStarted = { rebound?.cancel() },
                            onDragStopped = {
                                if (drag >= threshold) {
                                    onClose()
                                    drag = 0f
                                } else if (drag > 0f) {
                                    rebound = scope.launch {
                                        animate(drag, 0f, animationSpec = tween(150)) { value, _ ->
                                            drag = value
                                        }
                                    }
                                }
                            },
                        ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(Modifier.size(40.dp, 4.dp).background(MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small))
                    }
                    FilledTonalIconButton(
                        onClick = onClose,
                        modifier = Modifier.align(Alignment.TopEnd),
                    ) {
                        Icon(painterResource(closeIcon), stringResource(R.string.detail_close))
                    }
                }
            }
        }
    }
}

@Composable
private fun StationHeading(station: OspzStation, modifier: Modifier) {
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StationBrandLogo(station.brand)
            FlowRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(stationTitle(station), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
                if (station.hasBothModes()) {
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.primary) {
                        Text(
                            stringResource(R.string.mode_both), Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
        station.address?.takeIf { it.isNotBlank() }?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SheetPrice(offer: OspzFuelPrice, fuel: SearchFuel, style: MarkerStyle) {
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        PriceBadge(offer, fuel, style)
        Text(
            stringResource(modeLabel(offer.isSelf)), Modifier.padding(vertical = 8.dp),
            style = MaterialTheme.typography.titleMedium,
        )
    }
}

@Composable
private fun PriceBadge(offer: OspzFuelPrice, fuel: SearchFuel, style: MarkerStyle) {
    val price = priceText(offer.price, fuel.priceFormat)
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = Color(style.background),
        contentColor = Color(style.foreground),
    ) {
        Text(
            if (style.isMinimum) stringResource(R.string.map_lowest_price, price) else price,
            Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            style = if (offer.price == null) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
    }
}
