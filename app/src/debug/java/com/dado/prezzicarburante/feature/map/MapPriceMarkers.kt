package com.dado.prezzicarburante.feature.map

import com.dado.prezzicarburante.data.mimit.StationCoordinates
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

internal data class MapPriceMarker(val id: Long, val point: StationCoordinates, val thousandths: Long?)

// Use the full result even when the initial municipality camera omits a distant point.
internal fun MapSearchResults.priceMarkers(): List<MapPriceMarker> =
    stations.mapNotNull { station ->
        val point = station.location ?: return@mapNotNull null
        val offers = station.fuels.filter { it.fuelId == fuel.portalId && mode.matches(it.isSelf) }
        if (offers.isEmpty()) return@mapNotNull null
        MapPriceMarker(station.id, point, offers.mapNotNull { it.price?.value }.minOrNull())
    }.sortedWith(compareBy(nullsLast()) { marker: MapPriceMarker -> marker.thousandths }.thenBy { it.id })

internal class MarkerPriceFormat {
    private val format = NumberFormat.getNumberInstance(Locale.ITALY).apply {
        minimumFractionDigits = 3
        maximumFractionDigits = 3
    }

    fun amount(thousandths: Long): String = format.format(BigDecimal.valueOf(thousandths, 3))
}

// Reserve the label and its anchor in price order. Reuse the rectangles across frames.
internal class MarkerLayout(capacity: Int) {
    private val boxes = FloatArray(capacity * 4)
    private var used = 0
    private var hasReference = false
    var left = 0f
        private set
    var top = 0f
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
        screenWidth: Float, screenHeight: Float,
    ): Boolean {
        val maxLeft = screenWidth - width - gap
        if (x !in 0f..screenWidth || y !in 0f..screenHeight || maxLeft < gap) return false
        left = (x - width / 2).coerceIn(gap, maxLeft)
        val right = left + width
        var above = y - gap - height
        var below = y + gap
        // Allow a station at the reference itself. Move its price clear of the icon.
        if (hasReference && left < boxes[2] + gap && right + gap > boxes[0]) {
            if (above < boxes[3] + gap && above + height + gap > boxes[1]) above = boxes[1] - gap - height
            if (below < boxes[3] + gap && below + height + gap > boxes[1]) below = boxes[3] + gap
        }
        top = if (above >= gap) above else below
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
        boxes[used++] = left
        boxes[used++] = start
        boxes[used++] = right
        boxes[used++] = end
        return true
    }
}
