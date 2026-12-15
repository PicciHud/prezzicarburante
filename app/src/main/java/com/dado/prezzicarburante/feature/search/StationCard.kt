package com.dado.prezzicarburante.feature.search

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dado.prezzicarburante.R
import com.dado.prezzicarburante.data.mimit.OspzFuelPrice
import com.dado.prezzicarburante.data.mimit.OspzStation
import java.util.Locale

internal fun displayBrand(brand: String?): String? = brand?.trim()?.takeUnless {
    when (it.filterNot(Char::isWhitespace).lowercase(Locale.ROOT)) {
        "", "pompebianche", "bandieranonselezionata" -> true
        else -> false
    }
}

private val brandWords = Regex("[\\p{L}\\p{N}]+")

internal fun stationInitials(brand: String?): String? {
    val words = brandWords.findAll(displayBrand(brand) ?: return null).take(2).map { it.value }.toList()
    val first = words.firstOrNull() ?: return null
    val initials = when {
        words.size == 2 -> first.take(1) + words[1].take(1)
        first.length <= 2 -> first
        else -> first.take(1)
    }
    return initials.uppercase(Locale.ITALY).take(2)
}

// Consistent positions for comparison across cards, independent of price or response order.
internal fun OspzStation.cardOffers(): List<OspzFuelPrice> = fuels.sortedBy {
    when (it.isSelf) {
        true -> 0
        false -> 1
        null -> 2
    }
}

@Composable
internal fun StationCard(
    station: OspzStation,
    selectedFuel: SearchFuel,
    distanceKm: Double? = null,
    selectionLabel: Int? = null,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val background = if (colors.surface.luminance() > 0.5f) Color.White
        else colors.onSurface.copy(alpha = 0.07f).compositeOver(colors.surface)
    val offers = remember(station.fuels) { station.cardOffers() }
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = background, contentColor = colors.onSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = if (selectionLabel != null) BorderStroke(2.dp, colors.primary)
            else BorderStroke(1.dp, colors.onSurface.copy(alpha = 0.09f)),
    ) {
        if (selectionLabel != null) {
            Text(
                stringResource(selectionLabel), Modifier.padding(start = 14.dp, top = 10.dp, end = 14.dp),
                style = MaterialTheme.typography.labelLarge, color = colors.primary,
            )
        }
        BoxWithConstraints(Modifier.fillMaxWidth().padding(start = 14.dp, end = 10.dp, top = 14.dp, bottom = 12.dp)) {
            // Give prices a separate row when two columns would crowd the address or split the unit.
            val stacked = maxWidth < 280.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)
            val priceWidth = maxWidth * 0.4f
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StationIdentity(station, distanceKm, Modifier.weight(1f))
                    if (!stacked) {
                        Spacer(Modifier.width(10.dp))
                        Column(
                            modifier = Modifier.widthIn(max = priceWidth),
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            for (offer in offers) {
                                Column(horizontalAlignment = Alignment.End) {
                                    ServiceLabel(offer)
                                    CardPrice(offer, selectedFuel)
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
                            CardPrice(offer, selectedFuel)
                        }
                    }
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().background(colors.primary.copy(alpha = 0.06f))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painterResource(R.drawable.ic_station_clock), contentDescription = null,
                modifier = Modifier.size(16.dp), tint = colors.primary,
            )
            Spacer(Modifier.width(6.dp))
            Text(
                stationCommunication(station),
                style = MaterialTheme.typography.bodySmall.copy(lineBreak = LineBreak.Heading),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun StationIdentity(station: OspzStation, distanceKm: Double?, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val initials = remember(station.brand) { stationInitials(station.brand) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier.clearAndSetSemantics { }.background(colors.primary.copy(alpha = 0.11f), RoundedCornerShape(12.dp))
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp).padding(5.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (initials == null) {
                    Icon(
                        painterResource(R.drawable.ic_station_pump), contentDescription = null,
                        modifier = Modifier.size(26.dp), tint = colors.primary,
                    )
                } else {
                    Text(initials, color = colors.primary, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stationTitle(station), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                station.address?.takeIf { it.isNotBlank() }?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        if (distanceKm != null) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Icon(painterResource(R.drawable.ic_station_distance), contentDescription = null, modifier = Modifier.size(16.dp))
                Text(stringResource(R.string.nearby_distance, distanceKm), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun ServiceLabel(offer: OspzFuelPrice) {
    Text(
        stringResource(modeLabel(offer.isSelf)), style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
    )
}

@Composable
private fun CardPrice(offer: OspzFuelPrice, fuel: SearchFuel) {
    val price = priceText(offer.price, fuel.priceFormat)
    if (offer.price == null) {
        Text(price, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.End)
        return
    }
    val amount = SpanStyle(
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        fontSize = MaterialTheme.typography.headlineSmall.fontSize,
    )
    Text(
        buildAnnotatedString {
            append(price)
            addStyle(amount, 0, price.indexOfLast(Char::isDigit) + 1)
        },
        style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.End,
        lineHeight = MaterialTheme.typography.headlineSmall.lineHeight,
    )
}
