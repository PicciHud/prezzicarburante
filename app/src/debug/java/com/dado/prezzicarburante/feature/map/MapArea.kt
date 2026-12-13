package com.dado.prezzicarburante.feature.map

import com.dado.prezzicarburante.data.mimit.StationCoordinates
import kotlin.math.asinh
import kotlin.math.tan

/** Geographic bounds include the optional reference and are independent of station order. */
internal data class MapArea(val north: Double, val east: Double, val south: Double, val west: Double) {
    override fun toString() = "MapArea"
    val singlePoint: Boolean get() = north == south && east == west
}

internal data class MapFraming(val full: MapArea, val initial: MapArea = full) {
    fun area(showAll: Boolean): MapArea = if (showAll) full else initial
}

private fun List<StationCoordinates>.bounds() = MapArea(
    north = maxOf { it.latitude },
    east = maxOf { it.longitude },
    south = minOf { it.latitude },
    west = minOf { it.longitude },
)

// Both axes use the same Web Mercator scale, independent of the screen orientation.
private fun MapArea.projectedSpan(): Double {
    fun y(latitude: Double) = asinh(tan(Math.toRadians(latitude)))
    return maxOf(Math.toRadians(east - west), y(north) - y(south))
}

internal fun MapSearchResults.mapFraming(): MapFraming? {
    if (stations.isEmpty()) return null
    val locations = stations.map { checkNotNull(it.location) }
    val anchor = if (radiusKm == null) municipalityCentre else reference?.point
    fun List<StationCoordinates>.withReference(): MapArea =
        (if (anchor == null) this else this + anchor).bounds()
    val full = locations.withReference()
    if (radiusKm != null || locations.size < 5 || full.singlePoint) return MapFraming(full)

    // Only a unique extreme can shrink the bounds. Skip one row at a time, never a group.
    val candidates = setOf(
        locations.indices.minBy { locations[it].latitude },
        locations.indices.maxBy { locations[it].latitude },
        locations.indices.minBy { locations[it].longitude },
        locations.indices.maxBy { locations[it].longitude },
    )
    val limit = full.projectedSpan() * 0.4
    val reduced = candidates.map { index ->
        locations.filterIndexed { i, _ -> i != index }.withReference()
    }.singleOrNull { candidate ->
        // Keep equality at the 60% boundary despite rounding in the projection.
        limit - candidate.projectedSpan() > 1e-14
    }
    return MapFraming(full, reduced ?: full)
}
