package com.dado.prezzicarburante.feature.map

import com.dado.prezzicarburante.data.mimit.OspzStation
import com.dado.prezzicarburante.feature.search.NearbyForm
import com.dado.prezzicarburante.feature.search.NearbyStatus
import com.dado.prezzicarburante.feature.search.SearchForm
import com.dado.prezzicarburante.feature.search.SearchFuel
import com.dado.prezzicarburante.feature.search.SearchStatus
import com.dado.prezzicarburante.feature.search.ServiceMode

internal data class MapSearchResults(
    val fuel: SearchFuel,
    val mode: ServiceMode,
    val radiusKm: Int?,
    val stations: List<OspzStation>,
    val missingLocationCount: Int,
    val coverageWarning: Int?,
)

/** Null means the list has no result to show. An empty search is still a result. */
internal fun mapSearchResults(town: SearchForm, nearby: NearbyForm): MapSearchResults? {
    // Match MunicipalitySearchScreen even while a nearby search is waiting or has failed.
    if (nearby.status != NearbyStatus.Hidden) {
        val rows = nearby.stations ?: return null
        val stations = rows.mapNotNull { row -> row.station.takeIf { it.location != null } }
        return MapSearchResults(
            fuel = nearby.fuel,
            mode = nearby.mode,
            radiusKm = nearby.radiusKm,
            stations = stations,
            missingLocationCount = rows.size - stations.size,
            coverageWarning = nearby.coverageWarning,
        )
    }

    if (town.status == SearchStatus.Restoring) return null
    val rows = town.stations ?: return null
    val stations = rows.filter { it.location != null }
    return MapSearchResults(
        fuel = town.fuel,
        mode = town.mode,
        radiusKm = null,
        stations = stations,
        missingLocationCount = rows.size - stations.size,
        coverageWarning = null,
    )
}
