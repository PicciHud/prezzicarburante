package com.dado.prezzicarburante.feature.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.dado.prezzicarburante.R
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val validityFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", Locale.ITALY)
    .withZone(ZoneId.of("Europe/Rome"))

@Composable
internal fun StationDetailDialog(state: StationDetailState, onClose: () -> Unit, onRetry: (Long) -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = {
            Text(if (state is StationDetailState.Ready) stationTitle(state.station) else stringResource(R.string.detail_title))
        },
        text = {
            when (state) {
                StationDetailState.Loading -> Text(stringResource(R.string.detail_loading))
                is StationDetailState.Failed -> Text(stringResource(
                    if (state.networkError) R.string.detail_network_error else R.string.search_data_error,
                ))
                is StationDetailState.Ready -> Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    state.station.address?.takeIf { it.isNotBlank() }?.let { Text(it) }
                    if (state.station.fuels.isEmpty()) Text(stringResource(R.string.detail_empty))
                    for (offer in state.station.fuels) {
                        val priceFormat = SearchFuel.entries.find { it.portalId == offer.fuelId }?.priceFormat
                            ?: R.string.price_euros
                        Column {
                            Text(
                                stringResource(R.string.detail_offer, offer.name, stringResource(modeLabel(offer.isSelf))),
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(priceText(offer.price, priceFormat))
                            val date = offer.validityDate
                            val validity = if (date == null) {
                                stringResource(R.string.detail_validity_missing)
                            } else {
                                stringResource(R.string.detail_valid_since, validityFormat.format(date))
                            }
                            Text(validity, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.detail_close)) } },
        dismissButton = {
            if (state is StationDetailState.Failed) {
                TextButton(onClick = { onRetry(state.stationId) }) { Text(stringResource(R.string.search_retry)) }
            }
        },
    )
}
