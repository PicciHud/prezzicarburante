package com.dado.prezzicarburante.feature.search

import com.dado.prezzicarburante.R
import com.dado.prezzicarburante.data.mimit.OspzStation
import com.dado.prezzicarburante.data.mimit.StationCoordinates
import com.dado.prezzicarburante.data.mimit.mergeStationsById
import com.dado.prezzicarburante.data.nearby.NEARBY_EARTH_RADIUS_KM
import com.dado.prezzicarburante.data.nearby.nearbyRadiiKm
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

internal data class NearbyStation(val station: OspzStation, val distanceKm: Double)

// Build once on the search or restore dispatcher. Both lists share the same rows.
internal data class NearbyStationOrders(val byPrice: List<NearbyStation>) {
    val byDistance = NearbySort.Distance.order(byPrice)
}

internal enum class NearbySort(val label: Int) {
    Price(R.string.nearby_sort_price),
    Distance(R.string.nearby_sort_distance);

    fun order(byPrice: List<NearbyStation>): List<NearbyStation> = when (this) {
        Price -> byPrice
        Distance -> byPrice.sortedBy { it.distanceKm }
    }
}

/** One search retains only in-range rows, in response order across all areas. */
internal class NearbyStationFilter(private val centre: StationCoordinates, private val radiusKm: Int) {
    init {
        require(radiusKm in nearbyRadiiKm)
    }

    private val distances = mutableMapOf<Long, Double>()
    private val inside = mutableListOf<OspzStation>()

    fun addArea(stations: Iterable<OspzStation>) {
        for (station in stations) {
            val location = station.location ?: continue
            val distance = centre.distanceKmTo(location)
            if (distance > radiusKm) continue
            distances.putIfAbsent(station.id, distance)
            inside.add(station)
        }
    }

    // Merge before filtering offers so later areas can contribute complementary service modes.
    fun results(fuel: SearchFuel, mode: ServiceMode): List<NearbyStation> =
        fuel.matchingStations(mergeStationsById(inside), mode).map { station ->
            NearbyStation(station, distances.getValue(station.id))
        }
}

private fun StationCoordinates.distanceKmTo(other: StationCoordinates): Double {
    val halfLat = sin(Math.toRadians(other.latitude - latitude) / 2)
    val halfLon = sin(Math.toRadians(other.longitude - longitude) / 2)
    val a = (halfLat * halfLat + cos(Math.toRadians(latitude)) * cos(Math.toRadians(other.latitude)) *
        halfLon * halfLon).coerceIn(0.0, 1.0)
    return 2 * NEARBY_EARTH_RADIUS_KM * atan2(sqrt(a), sqrt(1.0 - a))
}
