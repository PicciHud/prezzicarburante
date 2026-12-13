package com.dado.prezzicarburante.feature.map

/** Geographic bounds of the visible station results, independent of their ordering. */
internal data class MapArea(val north: Double, val east: Double, val south: Double, val west: Double) {
    val singlePoint: Boolean get() = north == south && east == west
}

internal fun MapSearchResults.mapArea(): MapArea? {
    if (stations.isEmpty()) return null
    val locations = stations.map { checkNotNull(it.location) }
    return MapArea(
        north = locations.maxOf { it.latitude },
        east = locations.maxOf { it.longitude },
        south = locations.minOf { it.latitude },
        west = locations.minOf { it.longitude },
    )
}
