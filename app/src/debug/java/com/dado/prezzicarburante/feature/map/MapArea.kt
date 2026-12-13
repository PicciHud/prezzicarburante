package com.dado.prezzicarburante.feature.map

import com.dado.prezzicarburante.data.mimit.StationCoordinates

/** Geographic bounds include the optional reference and are independent of station order. */
internal data class MapArea(val north: Double, val east: Double, val south: Double, val west: Double) {
    override fun toString() = "MapArea"
    val singlePoint: Boolean get() = north == south && east == west
}

internal fun MapSearchResults.mapArea(): MapArea? {
    if (stations.isEmpty()) return null
    val points = buildList<StationCoordinates> {
        for (station in stations) add(checkNotNull(station.location))
        val anchor = if (radiusKm == null) municipalityCentre else reference?.point
        if (anchor != null) add(anchor)
    }
    return MapArea(
        north = points.maxOf { it.latitude },
        east = points.maxOf { it.longitude },
        south = points.minOf { it.latitude },
        west = points.minOf { it.longitude },
    )
}
