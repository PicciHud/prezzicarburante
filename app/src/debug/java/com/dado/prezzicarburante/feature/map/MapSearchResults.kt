package com.dado.prezzicarburante.feature.map

import com.dado.prezzicarburante.R
import com.dado.prezzicarburante.data.mimit.OspzStation
import com.dado.prezzicarburante.feature.search.MunicipalityExclusions
import com.dado.prezzicarburante.feature.search.NearbyForm
import com.dado.prezzicarburante.feature.search.NearbyStatus
import com.dado.prezzicarburante.feature.search.SearchForm
import com.dado.prezzicarburante.feature.search.SearchFuel
import com.dado.prezzicarburante.feature.search.SearchStatus
import com.dado.prezzicarburante.feature.search.ServiceMode
import org.maplibre.android.constants.GeometryConstants.MAX_MERCATOR_LATITUDE
import org.maplibre.android.constants.GeometryConstants.MIN_MERCATOR_LATITUDE

internal data class MapSearchResults(
    val fuel: SearchFuel,
    val mode: ServiceMode,
    val radiusKm: Int?,
    val stations: List<OspzStation>,
    val missingLocationCount: Int,
    val excludedZeroPair: Boolean,
    val coverageWarning: Int?,
    val exclusions: MunicipalityExclusions? = null,
    val municipalityMessage: Int? = null,
)

private fun OspzStation.hasZeroPair(): Boolean = location?.let {
    it.latitude == 0.0 && it.longitude == 0.0
} == true

// The station model also accepts polar latitudes outside the basemap's projection.
private fun OspzStation.hasMapLocation(): Boolean {
    val point = location ?: return false
    return !hasZeroPair() && point.latitude in MIN_MERCATOR_LATITUDE..MAX_MERCATOR_LATITUDE
}

// A refresh can retain old rows. Wait for the active search before loading that area.
internal fun mapSearchPending(town: SearchForm, nearby: NearbyForm): Boolean {
    if (nearby.status != NearbyStatus.Hidden) return nearby.busy
    return town.status == SearchStatus.Restoring || town.status == SearchStatus.Loading
}

/** Null means the list has no result to show. An empty search is still a result. */
internal fun mapSearchResults(town: SearchForm, nearby: NearbyForm): MapSearchResults? {
    // Match MunicipalitySearchScreen even while a nearby search is waiting or has failed.
    if (nearby.status != NearbyStatus.Hidden) {
        val rows = nearby.stations ?: return null
        val stations = rows.mapNotNull { row -> row.station.takeIf { it.hasMapLocation() } }
        return MapSearchResults(
            fuel = nearby.fuel,
            mode = nearby.mode,
            radiusKm = nearby.radiusKm,
            stations = stations,
            missingLocationCount = rows.size - stations.size,
            excludedZeroPair = rows.any { it.station.hasZeroPair() },
            coverageWarning = nearby.coverageWarning,
        )
    }

    if (town.status == SearchStatus.Restoring) return null
    val message = when {
        town.status == SearchStatus.BoundaryError -> R.string.search_boundary_error
        town.status == SearchStatus.UnresolvedSnapshot -> R.string.search_unresolved_snapshot
        town.allExcluded -> R.string.search_all_excluded
        else -> null
    }
    if (town.stations == null && message == null) return null
    val rows = town.stations.orEmpty()
    val stations = rows.filter { it.hasMapLocation() }
    return MapSearchResults(
        fuel = town.fuel,
        mode = town.mode,
        radiusKm = null,
        stations = stations,
        missingLocationCount = rows.size - stations.size,
        excludedZeroPair = town.exclusions?.zeroPair == true || rows.any { it.hasZeroPair() },
        exclusions = town.exclusions,
        municipalityMessage = message,
        coverageWarning = null,
    )
}
