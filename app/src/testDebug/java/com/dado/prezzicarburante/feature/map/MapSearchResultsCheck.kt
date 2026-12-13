package com.dado.prezzicarburante.feature.map

import com.dado.prezzicarburante.R
import com.dado.prezzicarburante.data.mimit.OspzJsonReader
import com.dado.prezzicarburante.data.mimit.OspzStation
import com.dado.prezzicarburante.data.mimit.StationCoordinates
import com.dado.prezzicarburante.feature.search.NearbyForm
import com.dado.prezzicarburante.feature.search.NearbySort
import com.dado.prezzicarburante.feature.search.NearbyStatus
import com.dado.prezzicarburante.feature.search.SearchForm
import com.dado.prezzicarburante.feature.search.SearchFuel
import com.dado.prezzicarburante.feature.search.SearchStatus
import com.dado.prezzicarburante.feature.search.ServiceMode
import com.dado.prezzicarburante.feature.search.filterNearbyStations
import java.io.File

object MapSearchResultsCheck {
    @JvmStatic
    fun main(args: Array<String>) {
        val directory = File(args.single())
        fun read(province: String) = OspzJsonReader.readArea(directory.resolve("$province.json").readText())
        val milan = read("MI")
        val partial = milan + read("MB")
        val town = checkMunicipality(milan)
        checkNearby(town, partial, partial + read("VA"))
        checkDiagnostics(milan.first())
        println("Offline map results passed for active lists, filters, ordering, coverage, bounds and diagnostics.")
    }

    private fun checkDiagnostics(station: OspzStation) {
        fun classify(vararg points: StationCoordinates): MapFinding {
            val town = SearchForm(stations = points.map { station.copy(location = it) })
            val input = checkNotNull(mapSearchResults(town, NearbyForm()))
            check(input.stations.size == points.size)
            return input.checkLocations()
        }
        val reference = checkNotNull(station.location)
        val distant = StationCoordinates(10.0, 40.0)
        val origin = StationCoordinates(0.0, 0.0)
        check(classify() == MapFinding.Unknown)
        check(classify(reference) == MapFinding.Ordinary)
        check(classify(reference, distant) == MapFinding.OutsideRegion)
        check(classify(distant, origin, reference) == MapFinding.Origin)
        check(classify(origin, distant) == MapFinding.Origin)

        val point = MapArea(45.0, 9.0, 45.0, 9.0)
        check(point.checkExtent() == MapFinding.Point)
        check(point.checkCenter(45.0, 9.0) == MapFinding.Aligned)
        check(point.checkCoverage(0.5f, 0.5f, 0.5f, 0.5f) == MapFinding.Point)
        check(point.copy(east = 9.5).checkExtent() == MapFinding.Local)
        check(point.copy(north = 47.0).checkExtent() == MapFinding.Wide)

        // For 0 to 60 degrees, the inverse Mercator midpoint is atan(1 / sqrt(2)).
        val broad = MapArea(60.0, 10.0, 0.0, 0.0)
        check(broad.checkExtent() == MapFinding.Extreme)
        check(broad.checkCenter(35.26438968, 5.0) == MapFinding.Aligned)
        check(broad.checkCenter(30.0, 5.0) == MapFinding.Offset)
        check(broad.checkCenter(35.26438968, 11.0) == MapFinding.OutsideBounds)
        check(broad.checkCenter(Double.NaN, 5.0) == MapFinding.Unknown)
        check(broad.checkCoverage(0.1f, 0.2f, 0.9f, 0.8f) == MapFinding.Fits)
        check(broad.checkCoverage(0.45f, 0.45f, 0.55f, 0.55f) == MapFinding.Small)
        check(broad.checkCoverage(-0.2f, 0.1f, 0.5f, 0.9f) == MapFinding.Clipped)
        check(broad.checkCoverage(0.1f, Float.NaN, 0.5f, 0.9f) == MapFinding.Unknown)
        check(broad.checkCoverage(0.9f, 0.1f, 0.1f, 0.9f) == MapFinding.Unknown)
    }

    private fun checkMunicipality(sample: List<OspzStation>): SearchForm {
        val hidden = NearbyForm()
        check(mapSearchResults(SearchForm(), hidden) == null)
        val empty = checkNotNull(mapSearchResults(SearchForm(fuel = SearchFuel.Diesel, stations = emptyList()), hidden))
        check(empty.fuel == SearchFuel.Diesel)
        check(empty.stations.isEmpty() && empty.missingLocationCount == 0 && empty.coverageWarning == null)
        check(empty.mapArea() == null)

        val fuel = SearchFuel.Petrol
        val offers = fuel.matchingStations(sample, ServiceMode.Self).filter { it.location != null }.take(3)
        check(offers.size == 3)
        val missing = offers[1].copy(location = null)
        val rows = listOf(offers.first(), missing, offers.last())
        val town = SearchForm(fuel = fuel, mode = ServiceMode.Self, stations = rows)
        val visible = checkNotNull(mapSearchResults(town, hidden))
        check(visible.fuel == fuel && visible.mode == ServiceMode.Self && visible.radiusKm == null)
        check(visible.stations == listOf(offers.first(), offers.last()) && visible.missingLocationCount == 1)
        check(visible.coverageWarning == null && town.stations == rows && rows.size == 3)
        val unavailable = checkNotNull(mapSearchResults(town.copy(stations = listOf(missing)), hidden))
        check(unavailable.stations.isEmpty() && unavailable.missingLocationCount == 1)
        check(unavailable.mapArea() == null)
        val polar = offers.first().copy(location = StationCoordinates(90.0, 0.0))
        val first = offers.first()
        val point = checkNotNull(first.location)
        val one = checkNotNull(mapSearchResults(town.copy(stations = listOf(first, polar)), hidden))
        val single = checkNotNull(one.mapArea())
        check(single.singlePoint && single.north == point.latitude && single.east == point.longitude)
        check(one.missingLocationCount == 1)
        val same = listOf(first, offers.last().copy(location = point))
        check(checkNotNull(mapSearchResults(town.copy(stations = same), hidden)).mapArea() == single)

        // A refresh may leave the current list visible. Editing filters can clear it.
        check(mapSearchResults(town.copy(status = SearchStatus.Restoring), hidden) == null)
        check(mapSearchPending(town.copy(status = SearchStatus.Restoring), hidden))
        check(mapSearchPending(town.copy(status = SearchStatus.Loading), hidden))
        check(!mapSearchPending(town.copy(status = SearchStatus.NetworkError), hidden))
        for (status in listOf(SearchStatus.Loading, SearchStatus.NetworkError, SearchStatus.CacheWriteError)) {
            check(mapSearchResults(town.copy(status = status), hidden) == visible)
        }
        check(mapSearchResults(town.copy(fuel = SearchFuel.Diesel, stations = null), hidden) == null)
        return town
    }

    private fun checkNearby(town: SearchForm, withoutVarese: List<OspzStation>, candidates: List<OspzStation>) {
        val centre = checkNotNull(withoutVarese.single { it.id == 30892L }.location)
        fun nearbyRows(sample: List<OspzStation>) =
            filterNearbyStations(sample, centre, 5, SearchFuel.Petrol, ServiceMode.Both)

        val complete = nearbyRows(candidates)
        val restored = NearbyForm(radiusKm = 5, status = NearbyStatus.Restored, stationsByPrice = complete)
        check(mapSearchPending(town, NearbyForm(status = NearbyStatus.Searching)))
        check(!mapSearchPending(town.copy(status = SearchStatus.Restoring), restored))
        val byPrice = checkNotNull(mapSearchResults(town.copy(status = SearchStatus.Restoring), restored))
        check(byPrice.stations.size == 39 && byPrice.stations == complete.map { it.station })
        check(byPrice.mode == ServiceMode.Both && byPrice.fuel == SearchFuel.Petrol && byPrice.radiusKm == 5)
        check(byPrice.missingLocationCount == 0 && byPrice.coverageWarning == null)
        val sorted = restored.copy(sort = NearbySort.Distance)
        val byDistance = checkNotNull(mapSearchResults(town, sorted))
        check(byDistance.stations == complete.sortedBy { it.distanceKm }.map { it.station })
        check(byDistance.stations != byPrice.stations)
        // Independently identified extrema of the public 5 km reference set.
        fun location(id: Long) = checkNotNull(candidates.single { it.id == id }.location)
        val bounds = MapArea(
            north = location(60037).latitude, east = location(8741).longitude,
            south = location(36375).latitude, west = location(63490).longitude,
        )
        check(!bounds.singlePoint && byPrice.mapArea() == bounds && byDistance.mapArea() == bounds)
        check(mapSearchResults(town, sorted.copy(status = NearbyStatus.CacheWriteError)) == byDistance)

        val first = complete.first()
        val missing = first.copy(station = first.station.copy(location = null))
        val mixed = restored.copy(stationsByPrice = listOf(missing, complete.last()))
        val mapped = checkNotNull(mapSearchResults(town, mixed))
        check(mapped.stations == listOf(complete.last().station) && mapped.missingLocationCount == 1)

        val partial = sorted.copy(
            status = NearbyStatus.Results,
            stationsByPrice = nearbyRows(withoutVarese),
            coverageWarning = R.string.nearby_partial_coverage,
        )
        val limited = checkNotNull(mapSearchResults(town, partial))
        check(limited.stations.size == 34 && limited.stations == checkNotNull(partial.stations).map { it.station })
        check(limited.coverageWarning == R.string.nearby_partial_coverage)
        check(limited.mapArea() == bounds.copy(north = location(35748).latitude))
        val empty = partial.copy(stationsByPrice = emptyList())
        for (warning in listOf(null, R.string.nearby_partial_coverage, R.string.nearby_sardinia_unavailable)) {
            val result = checkNotNull(mapSearchResults(town, empty.copy(coverageWarning = warning)))
            check(result.stations.isEmpty() && result.missingLocationCount == 0 && result.coverageWarning == warning)
            check(result.mapArea() == null)
        }

        // Hidden is the only nearby state in which the municipality list can be used.
        for (status in NearbyStatus.entries.filter { it != NearbyStatus.Hidden }) {
            check(mapSearchResults(town, NearbyForm(status = status)) == null)
        }
        val returned = checkNotNull(mapSearchResults(town, partial.copy(status = NearbyStatus.Hidden)))
        check(returned == mapSearchResults(town, NearbyForm()))
    }
}
