package com.dado.prezzicarburante.feature.search

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dado.prezzicarburante.R
import com.dado.prezzicarburante.data.mimit.OspzFuelPrice
import com.dado.prezzicarburante.data.mimit.OspzStation
import java.time.format.DateTimeFormatter
import java.util.Locale

internal fun displayBrand(brand: String?): String? = brand?.trim()?.takeUnless {
    when (it.filterNot(Char::isWhitespace).lowercase(Locale.ROOT)) {
        "", "pompebianche", "bandieranonselezionata" -> true
        else -> false
    }
}

// Consistent positions for comparison across cards, independent of price or response order.
internal fun OspzStation.cardOffers(): List<OspzFuelPrice> = fuels.sortedBy {
    when (it.isSelf) {
        true -> 0
        false -> 1
        null -> 2
    }
}

// Inputs already contain only matching offers. Distance order must not affect the minimum.
internal fun minimumOfferPrice(stations: Sequence<OspzStation>): Long? =
    stations.flatMap { it.fuels.asSequence() }.mapNotNull { it.price?.value }.minOrNull()

internal fun OspzFuelPrice.isMinimum(minimum: Long?): Boolean =
    minimum != null && price?.value == minimum

internal val stationDateFormat = DateTimeFormatter.ofPattern("d MMM yyyy · HH:mm", Locale.ITALY)
    .withZone(italianDateTimeFormat.zone)

@Composable
internal fun StationCard(
    station: OspzStation,
    selectedFuel: SearchFuel,
    mode: ServiceMode,
    minimum: Long?,
    estimates: FillUpEstimates?,
    first: Boolean,
    last: Boolean,
    distanceKm: Double? = null,
    selectionLabel: Int? = null,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val offers = remember(station.fuels) { station.cardOffers() }
    val highlighted = offers.any { it.isMinimum(minimum) }
    val top = if (first) 24.dp else 6.dp
    val bottom = if (last) 24.dp else 6.dp
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(top, top, bottom, bottom),
        color = if (highlighted) colors.primaryContainer else colors.surfaceContainerHigh,
        contentColor = if (highlighted) colors.onPrimaryContainer else colors.onSurface,
        border = if (selectionLabel != null) BorderStroke(2.dp, colors.primary) else null,
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth().padding(start = 12.dp, end = 8.dp, top = 12.dp, bottom = 12.dp)) {
            val priceWidth = maxWidth * 0.36f
            val showCosts = estimates != null && offers.any { it.supportsFillUp }
            val stacked = showCosts || maxWidth < 300.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (selectionLabel != null) {
                    Text(stringResource(selectionLabel), style = MaterialTheme.typography.labelLarge)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StationIdentity(station, distanceKm, Modifier.weight(1f))
                    if (!stacked) {
                        Spacer(Modifier.width(8.dp))
                        Column(
                            modifier = Modifier.widthIn(max = priceWidth),
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            for (offer in offers) {
                                Column(horizontalAlignment = Alignment.End) {
                                    if (mode == ServiceMode.Both || offers.size > 1 || offer.isSelf == null) {
                                        ServiceLabel(offer)
                                    }
                                    CardPrice(offer, selectedFuel, minimum, inlineUnit = offers.size > 1)
                                }
                            }
                        }
                    }
                    Icon(
                        painterResource(R.drawable.ic_station_next), contentDescription = null,
                        modifier = Modifier.padding(start = 4.dp).size(18.dp),
                    )
                }
                if (stacked) {
                    for (offer in offers) {
                        FlowRow(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            itemVerticalAlignment = Alignment.CenterVertically,
                        ) {
                            ServiceLabel(offer)
                            CardPrice(offer, selectedFuel, minimum, inlineUnit = true)
                        }
                        if (estimates != null) FillUpEstimate(offer, estimates)
                    }
                }
            }
        }
    }
}

@Composable
private fun StationIdentity(station: OspzStation, distanceKm: Double?, modifier: Modifier) {
    val communication = stationCommunication(station)
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StationBrandLogo(station.brand)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stationTitle(station), style = MaterialTheme.typography.titleMedium)
            station.address?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium)
            }
            Text(
                station.insertDate?.let { stationDateFormat.format(it) } ?: stringResource(R.string.station_date_missing),
                Modifier.clearAndSetSemantics { contentDescription = communication },
                style = MaterialTheme.typography.bodySmall,
            )
            if (distanceKm != null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(painterResource(R.drawable.ic_station_distance), contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(stringResource(R.string.nearby_distance, distanceKm), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun ServiceLabel(offer: OspzFuelPrice) {
    Text(
        stringResource(modeLabel(offer.isSelf)), Modifier.clearAndSetSemantics { },
        style = MaterialTheme.typography.labelMedium,
    )
}

@Composable
private fun CardPrice(offer: OspzFuelPrice, fuel: SearchFuel, minimum: Long?, inlineUnit: Boolean) {
    val price = priceText(offer.price, fuel.priceFormat)
    val description = stringResource(R.string.station_offer, stringResource(modeLabel(offer.isSelf)), price)
    val modifier = Modifier.clearAndSetSemantics { contentDescription = description }
    if (offer.price == null) {
        Text(price, modifier, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.End)
        return
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (offer.isMinimum(minimum)) {
            Icon(painterResource(R.drawable.ic_station_minimum), stringResource(R.string.price_minimum))
        }
        // The last space in each price format separates the full amount from its unit.
        FlowRow(
            modifier,
            maxItemsInEachRow = if (inlineUnit) 2 else 1,
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                price.substringBeforeLast(' '),
                style = if (inlineUnit) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.End,
            )
            Text(price.substringAfterLast(' '), style = MaterialTheme.typography.labelLarge)
        }
    }
}
