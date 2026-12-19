package com.dado.prezzicarburante.feature.map

import com.dado.prezzicarburante.R
import com.dado.prezzicarburante.data.mimit.OspzFuelPrice
import com.dado.prezzicarburante.data.mimit.OspzStation
import com.dado.prezzicarburante.data.mimit.StationCoordinates
import com.dado.prezzicarburante.feature.search.MapListSelection
import com.dado.prezzicarburante.feature.search.stationBrandLogoRes
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

internal data class MapPriceMarker(val id: Long, val point: StationCoordinates, val thousandths: Long?, val brand: String?)

internal fun List<MapPriceMarker>.selectedLogoRes(selection: MarkerSelection): Int? =
    stationBrandLogoRes(getOrNull(selection.selected)?.brand)

// Keep the full price when a narrow viewport cannot contain the extra tile.
internal fun markerLogoSpace(priceWidth: Float, tile: Float, gap: Float, screenWidth: Float): Float =
    if (priceWidth + tile + 2 * gap <= screenWidth) tile else 0f

private fun MapSearchResults.matchingOffers(station: OspzStation) =
    station.fuels.filter { it.fuelId == fuel.portalId && mode.matches(it.isSelf) }

// Marker order can differ from list order, especially for distance-sorted nearby results.
internal fun MapSearchResults.stationFor(marker: MapPriceMarker): OspzStation? {
    val station = stations.singleOrNull { it.id == marker.id } ?: return null
    if (station.location != marker.point) return null
    val offers = matchingOffers(station).sortedWith(
        compareBy(nullsLast()) { offer: OspzFuelPrice -> offer.price?.value },
    )
    if (offers.isEmpty() || offers.first().price?.value != marker.thousandths) return null
    return station.copy(fuels = offers)
}

internal fun MapSearchResults.listSelection(markers: List<MapPriceMarker>, picked: List<Int>): MapListSelection? {
    val marker = markers.getOrNull(picked.singleOrNull() ?: return null) ?: return null
    val station = stationFor(marker) ?: return null
    return MapListSelection(station.id, radiusKm != null, R.string.map_selected_station)
}

internal fun MapSearchResults.markerIndexFor(markers: List<MapPriceMarker>, stationId: Long): Int? {
    val index = markers.indices.singleOrNull { markers[it].id == stationId } ?: return null
    return index.takeIf { stationFor(markers[it]) != null }
}

// Price order also determines which labels get space first.
internal fun MapSearchResults.priceMarkers(): List<MapPriceMarker> =
    stations.mapNotNull { station ->
        val point = station.location ?: return@mapNotNull null
        val offers = matchingOffers(station)
        if (offers.isEmpty()) return@mapNotNull null
        MapPriceMarker(station.id, point, offers.mapNotNull { it.price?.value }.minOrNull(), station.brand)
    }.sortedWith(compareBy(nullsLast()) { marker: MapPriceMarker -> marker.thousandths }.thenBy { it.id })

internal data class MarkerStyle(val background: Int, val foreground: Int, val isMinimum: Boolean = false)

private val lowestPrice = MarkerStyle(0xFF00643E.toInt(), 0xFFFFFFFF.toInt(), isMinimum = true)
private val missingPrice = MarkerStyle(0xFF454C52.toInt(), 0xFFFFFFFF.toInt())
private const val GREEN = 0x84D68A
private const val YELLOW = 0xFFDC52
private const val ORANGE = 0xFF923D

// All offers on a sheet use the marker range. Additional offers must not change the map colours.
internal class MarkerPriceScale(markers: List<MapPriceMarker>) {
    private val low: Long?
    private val high: Long?

    init {
        val amounts = markers.mapNotNull { it.thousandths }
        low = amounts.minOrNull()
        high = amounts.maxOrNull()
    }

    fun style(price: Long?): MarkerStyle = markerStyle(price, low, high)
}

internal fun markerStyle(price: Long?, low: Long?, high: Long?): MarkerStyle {
    if (price == null || low == null || high == null || price < low) return missingPrice
    if (price == low) return lowestPrice
    // A second offer can exceed every per-station minimum, even with just one marker.
    val fraction = if (price >= high) 1.0 else (price - low).toDouble() / (high - low)
    val color = if (fraction <= 0.5) {
        blend(GREEN, YELLOW, fraction * 2)
    } else {
        blend(YELLOW, ORANGE, fraction * 2 - 1)
    }
    return MarkerStyle(color, 0xFF17231E.toInt())
}

internal fun List<MapPriceMarker>.priceStyles(): List<MarkerStyle> {
    val scale = MarkerPriceScale(this)
    return map { scale.style(it.thousandths) }
}

internal fun OspzStation.hasBothModes(): Boolean =
    fuels.any { it.isSelf == true } && fuels.any { it.isSelf == false }

private fun blend(start: Int, end: Int, fraction: Double): Int {
    fun channel(shift: Int): Int {
        val from = (start shr shift) and 255
        val to = (end shr shift) and 255
        return (from + (to - from) * fraction).roundToInt()
    }
    return 0xFF000000.toInt() or (channel(16) shl 16) or (channel(8) shl 8) or channel(0)
}

internal class MarkerPriceFormat {
    private val format = NumberFormat.getNumberInstance(Locale.ITALY).apply {
        minimumFractionDigits = 3
        maximumFractionDigits = 3
    }

    fun amount(thousandths: Long): String = format.format(BigDecimal.valueOf(thousandths, 3))
}

// Reserve the selected price first, then the remaining labels in price order. Reuse the rectangles across frames.
internal class MarkerLayout(capacity: Int) {
    private val boxes = FloatArray(capacity * 4)
    private var used = 0
    private var hasReference = false
    var left = 0f
        private set
    var top = 0f
        private set

    var pointerX = 0f
        private set

    fun reset() {
        used = 0
        hasReference = false
    }

    fun reservePoint(x: Float, y: Float, radius: Float) {
        hasReference = true
        boxes[used++] = x - radius
        boxes[used++] = y - radius
        boxes[used++] = x + radius
        boxes[used++] = y + radius
    }

    fun place(
        x: Float, y: Float, width: Float, height: Float, gap: Float,
        screenWidth: Float, screenHeight: Float, anchorGap: Float = gap, screenTop: Float = 0f,
    ): Boolean {
        val maxLeft = screenWidth - width - gap
        if (x !in 0f..screenWidth || y !in screenTop..screenHeight || maxLeft < gap) return false
        left = (x - width / 2).coerceIn(gap, maxLeft)
        val right = left + width
        var above = y - anchorGap - height
        var below = y + anchorGap
        // Allow a station at the reference itself. Move its price clear of the icon.
        if (hasReference && left < boxes[2] + gap && right + gap > boxes[0]) {
            if (above < boxes[3] + gap && above + height + gap > boxes[1]) above = boxes[1] - gap - height
            if (below < boxes[3] + gap && below + height + gap > boxes[1]) below = boxes[3] + gap
        }
        top = if (above >= screenTop + gap) above else below
        if (top + height + gap > screenHeight) return false
        val start = minOf(y, top)
        val end = maxOf(y, top + height)
        var index = if (hasReference) 4 else 0
        while (index < used) {
            if (left < boxes[index + 2] + gap && right + gap > boxes[index] &&
                start < boxes[index + 3] + gap && end + gap > boxes[index + 1]
            ) return false
            index += 4
        }
        // Keep the pointer base on the straight part of a pill clamped to a screen edge.
        pointerX = if (width > height) x.coerceIn(left + height / 2, right - height / 2) else left + width / 2
        boxes[used++] = left
        boxes[used++] = start
        boxes[used++] = right
        boxes[used++] = end
        return true
    }
}
