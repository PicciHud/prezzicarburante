package com.dado.prezzicarburante.feature.search

import com.dado.prezzicarburante.R
import com.dado.prezzicarburante.data.mimit.OspzHttpsTransport
import com.dado.prezzicarburante.data.mimit.OspzStation
import com.dado.prezzicarburante.data.mimit.OspzTransport
import com.dado.prezzicarburante.data.mimit.StationCoordinates
import com.dado.prezzicarburante.data.mimit.searchArea
import com.dado.prezzicarburante.data.nearby.NearbyAreaSelector
import com.dado.prezzicarburante.data.nearby.SearchArea
import com.dado.prezzicarburante.data.nearby.sardiniaArea
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

internal enum class NearbySearchOutcome { Complete, Partial, Failed }

internal data class NearbySearchResult(
    val stations: List<NearbyStation>,
    val unavailableAreas: Set<SearchArea>,
    val successfulAreaCount: Int,
) {
    // A valid empty response counts even when no stations survive local filtering.
    val outcome = when {
        successfulAreaCount == 0 -> NearbySearchOutcome.Failed
        unavailableAreas.isEmpty() -> NearbySearchOutcome.Complete
        else -> NearbySearchOutcome.Partial
    }

    val canSave: Boolean get() = outcome == NearbySearchOutcome.Complete

    val coverageWarning: Int? get() = when {
        sardiniaArea in unavailableAreas -> R.string.nearby_sardinia_unavailable
        outcome == NearbySearchOutcome.Failed -> R.string.nearby_search_failed
        outcome == NearbySearchOutcome.Partial -> R.string.nearby_partial_coverage
        else -> null
    }
}

internal class NearbySearch(
    private val selector: NearbyAreaSelector,
    private val transport: OspzTransport = OspzHttpsTransport,
) {
    suspend fun search(
        centre: StationCoordinates,
        radiusKm: Int,
        fuel: SearchFuel,
        mode: ServiceMode,
    ): NearbySearchResult = withContext(Dispatchers.IO) {
        val areas = selector.select(centre.latitude, centre.longitude, radiusKm)
        val candidates = mutableListOf<OspzStation>()
        val unavailable = mutableSetOf<SearchArea>()
        val fuelType = fuel.queryCode(mode)
        for (area in areas) {
            ensureActive()
            try {
                candidates.addAll(transport.searchArea(area, fuelType))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                unavailable.add(area)
            }
        }
        NearbySearchResult(
            stations = filterNearbyStations(candidates, centre, radiusKm, fuel, mode),
            unavailableAreas = unavailable,
            successfulAreaCount = areas.size - unavailable.size,
        )
    }
}
