package com.dado.prezzicarburante.feature.search

import com.dado.prezzicarburante.data.mimit.OspzStation
import com.dado.prezzicarburante.data.mimit.StationCoordinates
import com.dado.prezzicarburante.data.municipality.MunicipalityBoundary
import com.dado.prezzicarburante.data.municipality.MunicipalityPosition
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal data class MunicipalityExclusions(
    val outside: Int,
    val unavailable: Int,
    val zeroPair: Boolean,
)

// Candidates already match the submitted town keys and offers. Room stores the same offer subset.
internal suspend fun SearchForm.withCheckedStations(
    candidates: List<OspzStation>,
    centreForMap: ((MunicipalityBoundary) -> StationCoordinates?)? = null,
    loadBoundary: (String) -> MunicipalityBoundary,
): SearchForm {
    val code = requireNotNull(selected).istatCode
    val cleared = copy(status = SearchStatus.Idle, stations = null, municipalityCentre = null, exclusions = null, savedAt = null)
    if (candidates.isEmpty()) return cleared.copy(stations = emptyList())

    val context = currentCoroutineContext()
    var outside = 0
    var unavailable = 0
    var zeroPair = false
    val boundary: MunicipalityBoundary
    val eligible = try {
        context.ensureActive()
        boundary = loadBoundary(code)
        candidates.filter { station ->
            context.ensureActive()
            val point = station.location
            when (boundary.classify(point)) {
                MunicipalityPosition.Inside, MunicipalityPosition.Boundary -> true
                MunicipalityPosition.Outside -> {
                    outside++
                    false
                }
                MunicipalityPosition.Unavailable -> {
                    unavailable++
                    if (point != null && point.latitude == 0.0 && point.longitude == 0.0) zeroPair = true
                    false
                }
            }
        }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        return cleared.copy(status = SearchStatus.BoundaryError)
    }
    val exclusions = if (eligible.size == candidates.size) null
        else MunicipalityExclusions(outside, unavailable, zeroPair)
    val centre = if (eligible.isEmpty()) null else centreForMap?.invoke(boundary)
    return cleared.copy(stations = eligible, exclusions = exclusions, municipalityCentre = centre)
}
