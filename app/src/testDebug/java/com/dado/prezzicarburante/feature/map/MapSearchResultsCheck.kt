package com.dado.prezzicarburante.feature.map

import com.dado.prezzicarburante.R
import com.dado.prezzicarburante.data.mimit.OspzJsonReader
import com.dado.prezzicarburante.data.mimit.OspzStation
import com.dado.prezzicarburante.data.mimit.StationCoordinates
import com.dado.prezzicarburante.data.municipality.MunicipalityBoundary
import com.dado.prezzicarburante.data.municipality.MunicipalityPosition
import com.dado.prezzicarburante.feature.search.MunicipalityExclusions
import com.dado.prezzicarburante.feature.search.NearbyForm
import com.dado.prezzicarburante.feature.search.NearbySort
import com.dado.prezzicarburante.feature.search.NearbyStatus
import com.dado.prezzicarburante.feature.search.SearchForm
import com.dado.prezzicarburante.feature.search.SearchFuel
import com.dado.prezzicarburante.feature.search.SearchOrigin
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
        checkFraming(milan.take(7))
        checkPrices(milan)
        checkLayout()
        checkCentre(town)
        println("Offline map results passed for active lists, coverage, reference points, framing, diagnostics, prices and label placement.")
    }

    private fun checkCentre(town: SearchForm) {
        // Synthetic rings around the public Arese probe, including a hole around the centroid.
        val x = 504159000L
        val y = 5045359377L
        fun ring(r: Long) = longArrayOf(
            x - r, y - r, x - r, y + r, x + r, y + r, x + r, y - r, x - r, y - r,
        )
        val solid = MunicipalityBoundary(listOf(listOf(ring(1000000))))
        val centre = checkNotNull(municipalityCentre(solid))
        check(solid.classify(centre) == MunicipalityPosition.Inside)
        val hole = longArrayOf(x, y - 100000, x + 100000, y, x, y + 100000, x - 100000, y, x, y - 100000)
        val cut = MunicipalityBoundary(listOf(listOf(ring(1000000), hole)))
        check(cut.classify(centre) == MunicipalityPosition.Outside)
        val fallback = checkNotNull(municipalityCentre(cut))
        check(cut.classify(fallback) == MunicipalityPosition.Inside)
        val current = checkNotNull(mapSearchResults(town.copy(municipalityCentre = centre), NearbyForm()))
        check(current.reference == null && current.municipalityCentre == centre)
        check(current.priceMarkers() == checkNotNull(mapSearchResults(town, NearbyForm())).priceMarkers())
        val one = current.copy(stations = listOf(current.stations.first().copy(location = fallback)))
        val bounds = MapArea(
            maxOf(centre.latitude, fallback.latitude), maxOf(centre.longitude, fallback.longitude),
            minOf(centre.latitude, fallback.latitude), minOf(centre.longitude, fallback.longitude),
        )
        check(!bounds.singlePoint && one.mapFraming() == MapFraming(bounds))
        val empty = town.copy(municipalityCentre = centre, stations = emptyList())
        val noStations = checkNotNull(mapSearchResults(empty, NearbyForm()))
        check(noStations.reference == null && noStations.municipalityCentre == null && noStations.mapFraming() == null)
        check(mapSearchResults(town, NearbyForm(status = NearbyStatus.Idle)) == null)
    }

    private fun checkPrices(sample: List<OspzStation>) {
        val station = sample.first()
        val self = station.fuels.single { it.isSelf == true }
        val served = station.fuels.single { it.isSelf == false }
        val selfPrice = checkNotNull(self.price).value
        val servedPrice = checkNotNull(served.price).value
        check(selfPrice != servedPrice)
        fun markers(
            mode: ServiceMode, rows: List<OspzStation> = listOf(station), fuel: SearchFuel = SearchFuel.Petrol,
        ) = checkNotNull(mapSearchResults(SearchForm(fuel = fuel, mode = mode, stations = rows), NearbyForm()))
            .priceMarkers()

        check(markers(ServiceMode.Both).single().thousandths == minOf(selfPrice, servedPrice))
        check(markers(ServiceMode.Self).single().thousandths == selfPrice)
        check(markers(ServiceMode.Served).single().thousandths == servedPrice)
        check(markers(ServiceMode.Both, fuel = SearchFuel.Diesel).isEmpty())
        val unknown = station.copy(fuels = listOf(self.copy(isSelf = null)))
        check(markers(ServiceMode.Both, listOf(unknown)).single().thousandths == selfPrice)
        check(markers(ServiceMode.Self, listOf(unknown)).isEmpty())
        val noSelf = station.copy(fuels = listOf(self.copy(price = null), served))
        check(markers(ServiceMode.Both, listOf(noSelf)).single().thousandths == servedPrice)
        check(markers(ServiceMode.Self, listOf(noSelf)).single().thousandths == null)
        val unavailable = sample[1].copy(fuels = listOf(self.copy(price = null)))
        val tied = sample[2].copy(fuels = station.fuels)
        val rows = listOf(unavailable, station, tied)
        val sorted = markers(ServiceMode.Both, rows)
        check(sorted == markers(ServiceMode.Both, rows.reversed()))
        check(sorted.map { it.id } == listOf(station.id, tied.id).sorted() + unavailable.id)
        val format = MarkerPriceFormat()
        for (price in listOf(selfPrice, servedPrice)) {
            check(format.amount(price) == "${price / 1000},${(price % 1000).toString().padStart(3, '0')}")
        }
        for (fuel in SearchFuel.entries) {
            val unit = if (fuel == SearchFuel.Methane) R.string.price_per_kg else R.string.price_per_litre
            check(fuel.priceFormat == unit)
        }
    }

    private fun checkLayout() {
        val layout = MarkerLayout(4)
        fun place(x: Float, y: Float, width: Float = 60f) =
            layout.place(x, y, width, 20f, 5f, 200f, 100f)
        layout.reservePoint(50f, 60f, 12f)
        check(place(50f, 60f) && layout.top + 20f < 48f)
        layout.reset()
        check(place(50f, 60f) && layout.left == 20f && layout.top == 35f)
        check(!place(50f, 60f) && !place(110f, 60f))
        check(place(115f, 60f))
        check(!place(-1f, 50f) && !place(100f, Float.NaN) && !place(100f, 101f))
        layout.reset()
        check(place(50f, 60f))
        check(place(199f, 3f) && layout.left == 135f && layout.top == 8f)
        check(place(1f, 99f) && layout.left == 5f)
        check(!place(100f, 50f, width = 199f))
    }

    private fun checkFraming(sample: List<OspzStation>) {
        fun town(points: List<StationCoordinates?>): MapSearchResults {
            val rows = points.mapIndexed { i, point -> sample[i].copy(location = point) }
            val form = SearchForm(stations = rows)
            val results = checkNotNull(mapSearchResults(form, NearbyForm()))
            check(form.stations == rows && rows.map { it.location } == points)
            return results
        }
        fun east(longitude: Double) = StationCoordinates(45.0, longitude)
        val origin = StationCoordinates(0.0, 0.0)
        val zeroOnly = town(listOf(origin, origin, null))
        check(zeroOnly.mapFraming() == null && zeroOnly.missingLocationCount == 3)
        check(zeroOnly.priceMarkers().isEmpty())
        check(town(listOf(east(0.0), StationCoordinates(0.0, 9.0))).stations.size == 2)

        val group = listOf(east(9.0), east(9.05), east(9.1), east(9.2))
        val isolated = east(10.0)
        val points = group + isolated
        val mixed = town(points + listOf(origin, null))
        val framing = checkNotNull(mixed.mapFraming())
        val all = MapArea(45.0, 10.0, 45.0, 9.0)
        check(framing.area(false) == all.copy(east = 9.2))
        check(framing.area(true) == all)
        val anchored = checkNotNull(mixed.copy(municipalityCentre = east(8.99)).mapFraming())
        check(anchored.initial == all.copy(west = 8.99, east = 9.2))
        check(anchored.full == all.copy(west = 8.99))
        check(mixed.stations.map { it.location } == points && mixed.missingLocationCount == 2)
        check(mixed.priceMarkers().map { it.point }.toSet() == points.toSet())
        check(mixed.checkLocations() == MapFinding.Origin)
        check(town(points.reversed()).mapFraming() == framing)
        check(mixed.copy(radiusKm = 5).mapFraming() == MapFraming(all))

        // Count only usable rows, and do not trim a second point or split a tied extreme.
        check(town(points.drop(1) + origin).mapFraming() == MapFraming(all.copy(west = 9.05)))
        check(town(points + isolated).mapFraming() == MapFraming(all))
        check(town(List(5) { group.first() }).mapFraming() == MapFraming(all.copy(east = 9.0)))
        check(town(List(4) { group.first() } + isolated).mapFraming() == MapFraming(all, all.copy(east = 9.0)))
        val nested = group.take(3) + east(9.01) + east(9.3) + isolated
        check(town(nested).mapFraming() == MapFraming(all, all.copy(east = 9.3)))

        // The exact 60% reduction keeps the full view. The projected north-south span matters too.
        fun edge(lon: Double) = town(group.take(3) + east(lon) + isolated).mapFraming()
        check(edge(9.4) == MapFraming(all))
        check(edge(9.401) == MapFraming(all))
        check(edge(9.399) == MapFraming(all, all.copy(east = 9.399)))
        val tall = group.take(3) + StationCoordinates(45.3, 9.1) + isolated
        check(town(tall).mapFraming() == MapFraming(all.copy(north = 45.3)))
        val north = group + StationCoordinates(46.0, 9.1)
        check(town(north).mapFraming() == MapFraming(all.copy(north = 46.0, east = 9.2), all.copy(east = 9.2)))
    }

    private fun checkDiagnostics(station: OspzStation) {
        fun classify(vararg points: StationCoordinates): MapFinding {
            val town = SearchForm(stations = points.map { station.copy(location = it) })
            val input = checkNotNull(mapSearchResults(town, NearbyForm()))
            check(input.stations.size == points.count { it.latitude != 0.0 || it.longitude != 0.0 })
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
        check(empty.mapFraming() == null && empty.municipalityMessage == null)
        val exclusions = MunicipalityExclusions(outside = 2, unavailable = 1, zeroPair = true)
        val excluded = SearchForm(stations = emptyList(), exclusions = exclusions)
        val rejected = checkNotNull(mapSearchResults(excluded, hidden))
        check(rejected.mapFraming() == null && rejected.priceMarkers().isEmpty())
        check(rejected.exclusions == exclusions && rejected.municipalityMessage == R.string.search_all_excluded)
        for ((status, message) in listOf(
            SearchStatus.BoundaryError to R.string.search_boundary_error,
            SearchStatus.UnresolvedSnapshot to R.string.search_unresolved_snapshot,
        )) {
            val result = checkNotNull(mapSearchResults(SearchForm(status = status), hidden))
            check(result.municipalityMessage == message && result.mapFraming() == null)
        }

        val fuel = SearchFuel.Petrol
        val offers = fuel.matchingStations(sample, ServiceMode.Self).filter { it.location != null }.take(3)
        check(offers.size == 3)
        val filtered = checkNotNull(mapSearchResults(excluded.copy(stations = offers), hidden))
        check(filtered.exclusions == exclusions && filtered.municipalityMessage == null && filtered.excludedZeroPair)
        check(filtered.stations == offers && filtered.priceMarkers().map { it.id }.toSet() == offers.map { it.id }.toSet())
        val missing = offers[1].copy(location = null)
        val rows = listOf(offers.first(), missing, offers.last())
        val town = SearchForm(fuel = fuel, mode = ServiceMode.Self, stations = rows)
        val visible = checkNotNull(mapSearchResults(town, hidden))
        check(visible.fuel == fuel && visible.mode == ServiceMode.Self && visible.radiusKm == null)
        check(visible.stations == listOf(offers.first(), offers.last()) && visible.missingLocationCount == 1)
        check(visible.coverageWarning == null && town.stations == rows && rows.size == 3)
        val unavailable = checkNotNull(mapSearchResults(town.copy(stations = listOf(missing)), hidden))
        check(unavailable.stations.isEmpty() && unavailable.missingLocationCount == 1)
        check(unavailable.mapFraming() == null)
        val polar = offers.first().copy(location = StationCoordinates(90.0, 0.0))
        val first = offers.first()
        val point = checkNotNull(first.location)
        val one = checkNotNull(mapSearchResults(town.copy(stations = listOf(first, polar)), hidden))
        val single = checkNotNull(one.mapFraming()).initial
        check(single.singlePoint && single.north == point.latitude && single.east == point.longitude)
        check(one.missingLocationCount == 1)
        val same = listOf(first, offers.last().copy(location = point))
        check(checkNotNull(mapSearchResults(town.copy(stations = same), hidden)).mapFraming() == MapFraming(single))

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
        check(mapSearchResults(town.copy(exclusions = MunicipalityExclusions(1, 2, true)), restored) == byPrice)
        val one = restored.copy(status = NearbyStatus.Results, origin = SearchOrigin(centre), stationsByPrice = complete.take(1))
        val active = checkNotNull(mapSearchResults(town.copy(municipalityCentre = centre), one))
        check(active.municipalityCentre == null && active.reference == MapReference(centre, ReferenceKind.Search))
        check(active.priceMarkers().size == 1)
        val fit = checkNotNull(active.mapFraming()).initial
        check(centre.latitude in fit.south..fit.north && centre.longitude in fit.west..fit.east)
        check(mapSearchResults(town, one.copy(approximateAgeSeconds = 0))?.reference?.kind == ReferenceKind.Approximate)
        check(byPrice.reference == null && mapSearchResults(town, one.copy(status = NearbyStatus.Restored))?.reference == null)
        check(byPrice.stations.size == 39 && byPrice.stations == complete.map { it.station })
        check(byPrice.mode == ServiceMode.Both && byPrice.fuel == SearchFuel.Petrol && byPrice.radiusKm == 5)
        check(byPrice.missingLocationCount == 0 && byPrice.coverageWarning == null)
        val sorted = restored.copy(sort = NearbySort.Distance)
        val byDistance = checkNotNull(mapSearchResults(town, sorted))
        check(byDistance.stations == complete.sortedBy { it.distanceKm }.map { it.station })
        check(byDistance.stations != byPrice.stations)
        val markers = byPrice.priceMarkers()
        check(markers.size == 39 && markers == byDistance.priceMarkers())
        check(markers.map { it.thousandths } == complete.map { row ->
            row.station.fuels.mapNotNull { it.price?.value }.minOrNull()
        })
        // Independently identified extrema of the public 5 km reference set.
        fun location(id: Long) = checkNotNull(candidates.single { it.id == id }.location)
        val bounds = MapArea(
            north = location(60037).latitude, east = location(8741).longitude,
            south = location(36375).latitude, west = location(63490).longitude,
        )
        check(!bounds.singlePoint && byPrice.mapFraming() == MapFraming(bounds))
        check(byDistance.mapFraming() == byPrice.mapFraming())
        check(mapSearchResults(town, sorted.copy(status = NearbyStatus.CacheWriteError)) == byDistance)

        val first = complete.first()
        val missing = first.copy(station = first.station.copy(location = null))
        val mixed = restored.copy(stationsByPrice = listOf(missing, complete.last()))
        val mapped = checkNotNull(mapSearchResults(town, mixed))
        check(mapped.stations == listOf(complete.last().station) && mapped.missingLocationCount == 1)
        val origin = first.copy(station = first.station.copy(location = StationCoordinates(0.0, 0.0)))
        val zero = checkNotNull(mapSearchResults(town, restored.copy(stationsByPrice = listOf(origin))))
        check(zero.mapFraming() == null && zero.missingLocationCount == 1 && zero.excludedZeroPair)

        val partial = sorted.copy(
            status = NearbyStatus.Results,
            stationsByPrice = nearbyRows(withoutVarese),
            coverageWarning = R.string.nearby_partial_coverage,
        )
        val limited = checkNotNull(mapSearchResults(town, partial))
        check(limited.stations.size == 34 && limited.stations == checkNotNull(partial.stations).map { it.station })
        check(limited.coverageWarning == R.string.nearby_partial_coverage)
        check(limited.priceMarkers().size == 34)
        check(limited.mapFraming() == MapFraming(bounds.copy(north = location(35748).latitude)))
        val empty = partial.copy(stationsByPrice = emptyList())
        for (warning in listOf(null, R.string.nearby_partial_coverage, R.string.nearby_sardinia_unavailable)) {
            val result = checkNotNull(mapSearchResults(town, empty.copy(coverageWarning = warning)))
            check(result.stations.isEmpty() && result.missingLocationCount == 0 && result.coverageWarning == warning)
            check(result.mapFraming() == null)
        }

        // Hidden is the only nearby state in which the municipality list can be used.
        for (status in NearbyStatus.entries.filter { it != NearbyStatus.Hidden }) {
            check(mapSearchResults(town, NearbyForm(status = status)) == null)
        }
        val returned = checkNotNull(mapSearchResults(town, partial.copy(status = NearbyStatus.Hidden)))
        check(returned == mapSearchResults(town, NearbyForm()))
    }
}
