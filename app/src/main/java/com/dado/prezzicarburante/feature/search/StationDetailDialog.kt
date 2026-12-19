package com.dado.prezzicarburante.feature.search

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.dado.prezzicarburante.R
import com.dado.prezzicarburante.data.mimit.OspzFuelPrice
import com.dado.prezzicarburante.data.mimit.OspzStation
import com.dado.prezzicarburante.data.mimit.StationCoordinates

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StationDetailDialog(
    state: StationDetailState,
    onClose: () -> Unit,
    onLoad: (StationDetailState) -> Unit,
    mapAction: @Composable (Long, Modifier) -> Unit,
) {
    val station = state.station
    val colors = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surface,
        contentColor = colors.onSurface,
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stationTitle(station), Modifier.weight(1f).semantics { heading() },
                    style = MaterialTheme.typography.headlineSmall,
                )
                FilledTonalIconButton(onClick = onClose) {
                    Icon(painterResource(R.drawable.ic_settings_close), stringResource(R.string.detail_close))
                }
            }
            station.address?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = MaterialTheme.typography.bodyLarge, color = colors.onSurfaceVariant)
            }
            if (state is StationDetailState.Ready) {
                if (station.fuels.isEmpty()) Text(stringResource(R.string.detail_empty))
                for (offer in station.fuels) FullOffer(offer)
            } else {
                SearchOffers(station)
                DetailRequest(state, onLoad)
            }
            StationActions(station, mapAction)
        }
    }
}

@Composable
private fun SearchOffers(station: OspzStation) {
    val colors = MaterialTheme.colorScheme
    val source = stringResource(R.string.detail_search_offers)
    Surface(
        modifier = Modifier.fillMaxWidth().semantics { paneTitle = source },
        shape = MaterialTheme.shapes.extraLarge,
        color = colors.primaryContainer, contentColor = colors.onPrimaryContainer,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (station.fuels.isEmpty()) Text(stringResource(R.string.detail_empty))
            for ((index, offer) in station.cardOffers().withIndex()) {
                if (index > 0) HorizontalDivider(color = colors.onPrimaryContainer.copy(alpha = 0.2f))
                Column(Modifier.semantics(mergeDescendants = true) { }) {
                    Text(offerLabel(offer), style = MaterialTheme.typography.titleMedium)
                    val price = offerPrice(offer)
                    if (offer.price == null) {
                        Text(price, style = MaterialTheme.typography.bodyLarge)
                    } else {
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
        FilledTonalButton(
            onClick = { onLoad(state) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = colors.surfaceContainerHigh, contentColor = colors.primary,
            ),
        ) {
            val label = if (state is StationDetailState.Failed) R.string.search_retry else R.string.detail_load
            Text(stringResource(label), Modifier.weight(1f, fill = false), textAlign = TextAlign.Center)
            Spacer(Modifier.width(8.dp))
            Icon(painterResource(R.drawable.ic_expand_more), contentDescription = null, modifier = Modifier.size(18.dp))
        }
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
private fun FullOffer(offer: OspzFuelPrice) {
    Column {
        Text(offerLabel(offer), style = MaterialTheme.typography.titleSmall)
        Text(offerPrice(offer))
        val validity = offer.validityDate?.let { date ->
            stringResource(R.string.detail_valid_since, italianDateTimeFormat.format(date))
        } ?: stringResource(R.string.detail_validity_missing)
        Text(validity, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun StationActions(station: OspzStation, mapAction: @Composable (Long, Modifier) -> Unit) {
    val context = LocalContext.current
    BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 4.dp)) {
        val stack = maxWidth < 300.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val action = (if (stack) Modifier.fillMaxWidth() else Modifier.weight(1f)).heightIn(min = 52.dp)
            mapAction(station.id, action)
            station.location?.let { location ->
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
                        painterResource(R.drawable.ic_about_external), contentDescription = null,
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
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, R.string.detail_maps_unavailable, Toast.LENGTH_LONG).show()
    }
}
