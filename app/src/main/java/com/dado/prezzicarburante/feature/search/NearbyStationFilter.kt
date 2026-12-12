package com.dado.prezzicarburante.feature.search

import com.dado.prezzicarburante.R
import com.dado.prezzicarburante.data.mimit.OspzStation
import com.dado.prezzicarburante.data.mimit.StationCoordinates
import com.dado.prezzicarburante.data.mimit.mergeStationsById
import com.dado.prezzicarburante.data.nearby.nearbyRadiiKm
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

internal data class NearbyStation(val station: OspzStation, val distanceKm: Double)

internal enum class NearbySort(val label: Int) {
    Price(R.string.nearby_sort_price),
    Distance(R.string.nearby_sort_distance);

    fun order(byPrice: List<NearbyStation>): List<NearbyStation> = when (this) {
        Price -> byPrice
        Distance -> byPrice.sortedBy { it.distanceKm }
    }
}

/** Filters already decoded area results. Distances are unrounded and relative to the supplied centre. */
internal fun filterNearbyStations(
    stations: Iterable<OspzStation>,
    centre: StationCoordinates,
    radiusKm: Int,
    fuel: SearchFuel,
    mode: ServiceMode,
): List<NearbyStation> {
    require(radiusKm in nearbyRadiiKm)
    val distances = mutableMapOf<Long, Double>()
    val inside = stations.filter { station ->
        val location = station.location ?: return@filter false
        val distance = centre.distanceKmTo(location)
        if (distance > radiusKm) return@filter false
        distances.putIfAbsent(station.id, distance)
        true
    }
    return fuel.matchingStations(mergeStationsById(inside), mode).map { station ->
        NearbyStation(station, distances.getValue(station.id))
    }
}

private const val EARTH_RADIUS_KM = 6371.0

private fun StationCoordinates.distanceKmTo(other: StationCoordinates): Double {
    val halfLat = sin(Math.toRadians(other.latitude - latitude) / 2)
    val halfLon = sin(Math.toRadians(other.longitude - longitude) / 2)
    val a = (halfLat * halfLat + cos(Math.toRadians(latitude)) * cos(Math.toRadians(other.latitude)) *
        halfLon * halfLon).coerceIn(0.0, 1.0)
    return 2 * EARTH_RADIUS_KM * atan2(sqrt(a), sqrt(1.0 - a))
}
