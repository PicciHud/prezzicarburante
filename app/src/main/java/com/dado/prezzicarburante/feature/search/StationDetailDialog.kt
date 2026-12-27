package com.dado.prezzicarburante.feature.search

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.dado.prezzicarburante.R
import com.dado.prezzicarburante.data.mimit.OspzFuelPrice
import com.dado.prezzicarburante.data.mimit.OspzStation
import com.dado.prezzicarburante.data.mimit.StationCoordinates
import kotlinx.coroutines.launch

internal data class DetailPriceChip(val background: Color, val foreground: Color, val isMinimum: Boolean)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StationDetailDialog(
    state: StationDetailState,
    onClose: () -> Unit,
    onLoad: (StationDetailState) -> Unit,
    onToggle: (StationDetailState.Ready) -> Unit,
    fillUpTenths: Int?,
    minimum: Long?,
    mapAction: @Composable (Long, Modifier) -> Unit,
    priceChip: ((Long?) -> DetailPriceChip)? = null,
) {
    val station = state.station
    val searchStation = (state as? StationDetailState.Ready)?.searchStation ?: station
    val expanded = state is StationDetailState.Ready && state.expanded
    val compactScroll = rememberScrollState()
    val expandedScroll = if (expanded) rememberScrollState() else null
    var simulation by rememberSaveable(station.id) { mutableStateOf<Int?>(null) }
    var editing by rememberSaveable(station.id) { mutableStateOf(false) }
    val amount = simulation ?: fillUpTenths
    if (editing) {
        FillUpDialog(
            amount, temporary = true, onDismiss = { editing = false },
            onConfirm = { simulation = it; editing = false },
            onRemove = if (simulation == null) null else ({ simulation = null; editing = false }),
        )
        return
    }
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        // Keep the sheet anchored while the full offer list owns vertical gestures.
        sheetGesturesEnabled = !expanded,
        dragHandle = if (expanded) null else ({ BottomSheetDefaults.DragHandle() }),
        containerColor = colors.surface,
        contentColor = colors.onSurface,
    ) {
        Column(
            if (expanded) Modifier.padding(top = 12.dp) else Modifier.verticalScroll(compactScroll),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StationBrandLogo(searchStation.brand)
                Text(
                    stationTitle(searchStation), Modifier.weight(1f).semantics { heading() },
                    style = MaterialTheme.typography.headlineSmall,
                )
                FilledTonalIconButton(onClick = onClose) {
                    Icon(painterResource(R.drawable.ic_settings_close), stringResource(R.string.detail_close))
                }
            }
            val body = if (expandedScroll != null) {
                Modifier.verticalScroll(expandedScroll, overscrollEffect = null)
            } else {
                Modifier
            }
            Column(
                body.fillMaxWidth()
                    .padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val address = searchStation.address?.takeIf { it.isNotBlank() } ?: station.address
                address?.takeIf { it.isNotBlank() }?.let {
                    Text(it, style = MaterialTheme.typography.bodyLarge, color = colors.onSurfaceVariant)
                }
                SearchOffers(searchStation, priceChip, amount, minimum)
                if (searchStation.fuels.any { it.supportsFillUp }) {
                    FilledTonalButton(
                        onClick = { editing = true },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Text(
                            stringResource(if (simulation == null) R.string.fill_up_simulate else R.string.fill_up_edit),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                if (state is StationDetailState.Ready) {
                    FullOffers(state) {
                        onToggle(state)
                        if (state.expanded) scope.launch { compactScroll.scrollTo(0) }
                    }
                } else {
                    DetailRequest(state, onLoad)
                }
                StationActions(station, R.drawable.ic_about_external, mapAction)
            }
        }
    }
}

@Composable
private fun SearchOffers(
    station: OspzStation,
    priceChip: ((Long?) -> DetailPriceChip)?,
    amount: Int?,
    minimum: Long?,
) {
    val colors = MaterialTheme.colorScheme
    val content = if (priceChip == null) colors.onPrimaryContainer else colors.onSurface
    val estimates = remember(amount, minimum) { amount?.let { FillUpEstimates(it, minimum) } }
    val source = stringResource(R.string.detail_search_offers)
    Surface(
        modifier = Modifier.fillMaxWidth().semantics { paneTitle = source },
        shape = MaterialTheme.shapes.extraLarge,
        color = if (priceChip == null) colors.primaryContainer else colors.surfaceContainer,
        contentColor = content,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (station.fuels.isEmpty()) Text(stringResource(R.string.detail_empty))
            for ((index, offer) in station.cardOffers().withIndex()) {
                if (index > 0) HorizontalDivider(color = content.copy(alpha = 0.2f))
                Column(
                    Modifier.semantics(mergeDescendants = true) { },
                    verticalArrangement = Arrangement.spacedBy(if (priceChip == null) 0.dp else 4.dp),
                ) {
                    Text(offerLabel(offer), style = MaterialTheme.typography.titleMedium)
                    SearchPrice(offer, priceChip?.invoke(offer.price?.value))
                    if (estimates != null) FillUpEstimate(offer, estimates)
                }
            }
            val communication = station.insertDate?.let {
                stringResource(R.string.detail_communication, stationDateFormat.format(it))
            } ?: stringResource(R.string.station_communication_missing)
            Text(communication, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
internal fun FillUpEstimate(offer: OspzFuelPrice, estimates: FillUpEstimates) {
    val estimate = estimates.forOffer(offer) ?: return
    val ink = LocalContentColor.current
    FlowRow(
        Modifier.padding(vertical = 4.dp).semantics(mergeDescendants = true) { },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.fill_up_total, estimates.litres), style = MaterialTheme.typography.bodyMedium)
        Surface(shape = MaterialTheme.shapes.small, color = ink.copy(alpha = 0.09f), contentColor = ink) {
            Text(
                stringResource(R.string.fill_up_amount, estimate.total),
                Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
            )
        }
    }
    when {
        estimate.isMinimum -> Text(stringResource(R.string.fill_up_minimum), style = MaterialTheme.typography.bodySmall)
        estimate.extra != null -> {
            val extra = stringResource(R.string.fill_up_extra, estimate.extra)
            val comparison = stringResource(R.string.fill_up_comparison)
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(extra) }
                    append(' ')
                    append(comparison)
                },
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun SearchPrice(offer: OspzFuelPrice, chip: DetailPriceChip?) {
    if (chip == null) {
        PriceAmount(offer)
        return
    }
    Surface(shape = MaterialTheme.shapes.medium, color = chip.background, contentColor = chip.foreground) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (chip.isMinimum) {
                Icon(
                    painterResource(R.drawable.ic_station_minimum), stringResource(R.string.price_minimum),
                    Modifier.size(28.dp),
                )
            }
            PriceAmount(offer)
        }
    }
}

@Composable
private fun PriceAmount(offer: OspzFuelPrice) {
    val price = offerPrice(offer)
    if (offer.price == null) {
        Text(price, style = MaterialTheme.typography.bodyLarge)
        return
    }
    val amount = MaterialTheme.typography.headlineLarge
    Text(
        buildAnnotatedString {
            append(price)
            addStyle(
                SpanStyle(fontSize = amount.fontSize, fontWeight = amount.fontWeight),
                0, price.indexOfLast(Char::isDigit) + 1,
            )
        },
        style = MaterialTheme.typography.titleMedium, lineHeight = amount.lineHeight,
    )
}

@Composable
private fun DetailRequest(state: StationDetailState, onLoad: (StationDetailState) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (state is StationDetailState.Loading) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Text(stringResource(R.string.detail_loading))
            return@Column
        }
        if (state is StationDetailState.Failed) {
            val error = if (state.networkError) R.string.detail_network_error else R.string.search_data_error
            Text(stringResource(error), color = colors.error)
        }
        val label = if (state is StationDetailState.Failed) R.string.search_retry else R.string.detail_load
        DetailButton(label, expanded = false) { onLoad(state) }
        Text(stringResource(R.string.detail_privacy), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
    }
}

@Composable
private fun offerLabel(offer: OspzFuelPrice): String =
    stringResource(R.string.detail_offer, offer.name, stringResource(modeLabel(offer.isSelf)))

@Composable
private fun offerPrice(offer: OspzFuelPrice): String {
    val format = SearchFuel.entries.find { it.portalId == offer.fuelId }?.priceFormat ?: R.string.price_euros
    return priceText(offer.price, format)
}

@Composable
private fun DetailButton(label: Int, expanded: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    FilledTonalButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = colors.surfaceContainerHigh, contentColor = colors.primary,
        ),
    ) {
        Text(stringResource(label), Modifier.weight(1f, fill = false), textAlign = TextAlign.Center)
        Spacer(Modifier.width(8.dp))
        Icon(
            painterResource(R.drawable.ic_expand_more), contentDescription = null,
            modifier = Modifier.size(18.dp).rotate(if (expanded) 180f else 0f),
        )
    }
}

@Composable
private fun FullOffers(state: StationDetailState.Ready, onToggle: () -> Unit) {
    val offers = state.station.fuels
    if (state.expanded) {
        Text(
            stringResource(R.string.detail_all_fuels),
            Modifier.semantics {
                heading()
                liveRegion = LiveRegionMode.Polite
            },
            style = MaterialTheme.typography.titleLarge,
        )
        if (offers.isEmpty()) {
            Text(stringResource(R.string.detail_empty))
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                offers.forEachIndexed { index, offer ->
                    FullOffer(offer, first = index == 0, last = index == offers.lastIndex)
                }
            }
        }
    }
    val label = if (state.expanded) R.string.detail_collapse else R.string.detail_expand
    DetailButton(label, state.expanded, onToggle)
}

@Composable
private fun FullOffer(offer: OspzFuelPrice, first: Boolean, last: Boolean) {
    val colors = MaterialTheme.colorScheme
    val top = if (first) 16.dp else 4.dp
    val bottom = if (last) 16.dp else 4.dp
    Surface(
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) { },
        shape = RoundedCornerShape(top, top, bottom, bottom),
        color = colors.surfaceContainerHigh, contentColor = colors.onSurface,
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(offerLabel(offer), Modifier.padding(end = 8.dp), style = MaterialTheme.typography.bodyMedium)
                Text(offerPrice(offer), style = MaterialTheme.typography.titleMedium)
            }
            val validity = offer.validityDate?.let { date ->
                stringResource(R.string.detail_valid_since, stationDateFormat.format(date))
            } ?: stringResource(R.string.detail_validity_missing)
            Text(validity, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
    }
}

@Composable
internal fun StationActions(
    station: OspzStation,
    directionsIcon: Int,
    secondaryAction: @Composable (Long, Modifier) -> Unit,
) {
    val context = LocalContext.current
    BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 4.dp)) {
        val stack = maxWidth < 300.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val action = (if (stack) Modifier.fillMaxWidth() else Modifier.weight(1f)).heightIn(min = 52.dp)
            secondaryAction(station.id, action)
            station.directionsLocation?.let { location ->
                Button(
                    onClick = { openDirections(context, location) }, modifier = action,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Text(
                        stringResource(R.string.detail_directions), Modifier.weight(1f, fill = false),
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        painterResource(directionsIcon), contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

internal fun openDirections(context: Context, location: StationCoordinates) {
    val point = "${location.latitude},${location.longitude}"
    val intent = Intent(Intent.ACTION_VIEW, "geo:$point?q=$point".toUri())
    if (!tryLaunchDirections { context.startActivity(intent) }) {
        Toast.makeText(context, R.string.detail_maps_unavailable, Toast.LENGTH_LONG).show()
    }
}

internal fun tryLaunchDirections(launch: () -> Unit): Boolean = try {
    launch()
    true
} catch (_: ActivityNotFoundException) {
    false
} catch (_: SecurityException) {
    false
}
