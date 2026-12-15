package com.dado.prezzicarburante.feature.search

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.dado.prezzicarburante.R
import com.dado.prezzicarburante.data.mimit.OspzFuelPrice
import com.dado.prezzicarburante.data.mimit.StationCoordinates

@Composable
internal fun StationDetailDialog(
    state: StationDetailState,
    onClose: () -> Unit,
    onLoad: (StationDetailState) -> Unit,
    mapAction: @Composable (Long) -> Unit,
    municipality: Boolean,
) {
    val station = state.station
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stationTitle(station)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                station.address?.takeIf { it.isNotBlank() }?.let { Text(it) }
                if (municipality) {
                    DetailRequest(state, onLoad, compact = true)
                } else {
                    mapAction(station.id)
                }
                if (state !is StationDetailState.Ready) {
                    Text(stringResource(R.string.detail_search_offers), style = MaterialTheme.typography.titleSmall)
                    Text(stationCommunication(station), style = MaterialTheme.typography.bodySmall)
                }
                if (station.fuels.isEmpty()) Text(stringResource(R.string.detail_empty))
                for (offer in station.fuels) {
                    StationOffer(offer, showValidity = state is StationDetailState.Ready)
                }
                if (municipality) {
                    mapAction(station.id)
                } else {
                    DetailRequest(state, onLoad, compact = false)
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.detail_close)) } },
        dismissButton = {
            station.location?.let { DirectionsButton(it) }
        },
    )
}

@Composable
private fun DetailRequest(state: StationDetailState, onLoad: (StationDetailState) -> Unit, compact: Boolean) {
    when (state) {
        is StationDetailState.Local -> {
            if (compact) {
                FilledTonalButton(
                    onClick = { onLoad(state) },
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                ) {
                    Text(stringResource(R.string.detail_load), style = MaterialTheme.typography.labelMedium)
                }
            } else {
                Button(onClick = { onLoad(state) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.detail_load))
                }
            }
        }
        is StationDetailState.Loading -> Text(stringResource(R.string.detail_loading))
        is StationDetailState.Failed -> {
            val error = if (state.networkError) R.string.detail_network_error else R.string.search_data_error
            Text(stringResource(error))
            TextButton(onClick = { onLoad(state) }) { Text(stringResource(R.string.search_retry)) }
        }
        is StationDetailState.Ready -> Unit
    }
    if (state is StationDetailState.Local || state is StationDetailState.Failed) {
        Text(stringResource(R.string.detail_privacy), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun StationOffer(offer: OspzFuelPrice, showValidity: Boolean) {
    val priceFormat = SearchFuel.entries.find { it.portalId == offer.fuelId }?.priceFormat ?: R.string.price_euros
    Column {
        Text(
            stringResource(R.string.detail_offer, offer.name, stringResource(modeLabel(offer.isSelf))),
            style = MaterialTheme.typography.titleSmall,
        )
        Text(priceText(offer.price, priceFormat))
        if (showValidity) {
            val validity = offer.validityDate?.let { date ->
                stringResource(R.string.detail_valid_since, italianDateTimeFormat.format(date))
            } ?: stringResource(R.string.detail_validity_missing)
            Text(validity, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun DirectionsButton(location: StationCoordinates) {
    val context = LocalContext.current
    TextButton(onClick = { openDirections(context, location) }) { Text(stringResource(R.string.detail_directions)) }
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
