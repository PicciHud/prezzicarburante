package com.dado.prezzicarburante.feature.map

import com.dado.prezzicarburante.R
import com.dado.prezzicarburante.data.mimit.OspzStation
import com.dado.prezzicarburante.data.mimit.StationCoordinates
import com.dado.prezzicarburante.feature.search.MunicipalityExclusions
import com.dado.prezzicarburante.feature.search.NearbyForm
import com.dado.prezzicarburante.feature.search.NearbyStatus
import com.dado.prezzicarburante.feature.search.SearchForm
import com.dado.prezzicarburante.feature.search.SearchFuel
import com.dado.prezzicarburante.feature.search.SearchStatus
import com.dado.prezzicarburante.feature.search.ServiceMode
import org.maplibre.android.constants.GeometryConstants.MAX_MERCATOR_LATITUDE
import org.maplibre.android.constants.GeometryConstants.MIN_MERCATOR_LATITUDE

internal enum class ReferenceKind(val recentreLabel: Int) {
    Search(R.string.map_recentre),
    Approximate(R.string.map_recentre_approximate),
}

internal data class MapReference(val point: StationCoordinates, val kind: ReferenceKind) {
    override fun toString() = kind.name
}

internal data class MapSearchResults(
    val fuel: SearchFuel,
    val mode: ServiceMode,
    val radiusKm: Int?,
    val stations: List<OspzStation>,
    val missingLocationCount: Int,
    val coverageWarning: Int?,
    val exclusions: MunicipalityExclusions? = null,
    val municipalityMessage: Int? = null,
    val reference: MapReference? = null,
    // Used only by the camera. The overlay and legend receive nearby references only.
    val municipalityCentre: StationCoordinates? = null,
) {
    // A duplicate ID stays ambiguous, even if a third record has the same ID.
    private val stationsById by lazy {
        buildMap<Long, OspzStation?>(stations.size) {
            for (station in stations) {
                put(station.id, if (containsKey(station.id)) null else station)
            }
        }
    }

    fun uniqueStation(id: Long): OspzStation? = stationsById[id]

    val markers by lazy { priceMarkers() }
    val priceScale by lazy { MarkerPriceScale(markers) }
}

// A pending search can still expose the previous results. Never present those as current.
internal fun mapUnavailableMessage(results: MapSearchResults?, pending: Boolean): Int = when {
    pending -> R.string.search_loading
    results == null -> R.string.map_start_search
    results.municipalityMessage != null -> results.municipalityMessage
    results.missingLocationCount > 0 -> R.string.map_no_locations
    results.coverageWarning != null -> R.string.map_incomplete
    results.radiusKm != null -> R.string.nearby_empty
    else -> R.string.search_empty
}

internal fun MapSearchResults.recentreLabel(entry: MapPriceMarker?): Int? = when {
    entry != null -> R.string.map_recentre_station
    radiusKm == null -> R.string.map_recentre_municipality
    else -> reference?.kind?.recentreLabel
}

// Camera targets from List and municipality bounds never become visible nearby references.
internal fun MapSearchResults.recentrePoint(
    fittedCentre: StationCoordinates,
    entry: MapPriceMarker?,
): StationCoordinates? = entry?.point ?: if (radiusKm == null) fittedCentre else reference?.point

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

// A detail response can contain different coordinates and offers. Only the active search defines a marker.
internal fun canShowOnMap(town: SearchForm, nearby: NearbyForm, id: Long): Boolean {
    if (mapSearchPending(town, nearby)) return false
    val isNearby = nearby.status != NearbyStatus.Hidden
    val station = if (isNearby) {
        nearby.stations?.singleOrNull { it.station.id == id }?.station
    } else {
        town.stations?.singleOrNull { it.id == id }
    } ?: return false
    val fuel = if (isNearby) nearby.fuel else town.fuel
    val mode = if (isNearby) nearby.mode else town.mode
    return station.hasMapLocation() && station.fuels.any { it.fuelId == fuel.portalId && mode.matches(it.isSelf) }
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
            coverageWarning = nearby.coverageWarning,
            reference = nearby.origin?.takeIf {
                stations.isNotEmpty() && nearby.status != NearbyStatus.Restored &&
                    it.point.latitude in MIN_MERCATOR_LATITUDE..MAX_MERCATOR_LATITUDE
            }?.let {
                val kind = if (nearby.approximateAgeSeconds == null) ReferenceKind.Search else ReferenceKind.Approximate
                MapReference(it.point, kind)
            },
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
        exclusions = town.exclusions,
        municipalityMessage = message,
        municipalityCentre = town.municipalityCentre?.takeIf { stations.isNotEmpty() },
        coverageWarning = null,
    )
}
