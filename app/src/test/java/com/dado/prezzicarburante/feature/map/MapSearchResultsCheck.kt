package com.dado.prezzicarburante.feature.map

import com.dado.prezzicarburante.R
import com.dado.prezzicarburante.data.map.MapNetworkWarning
import com.dado.prezzicarburante.data.mimit.OspzJsonReader
import com.dado.prezzicarburante.data.mimit.OspzStation
import com.dado.prezzicarburante.data.mimit.StationCoordinates
import com.dado.prezzicarburante.data.municipality.MunicipalityBoundary
import com.dado.prezzicarburante.data.municipality.MunicipalityPosition
import com.dado.prezzicarburante.feature.search.MunicipalityExclusions
import com.dado.prezzicarburante.feature.search.NearbyForm
import com.dado.prezzicarburante.feature.search.NearbySort
import com.dado.prezzicarburante.feature.search.NearbyStationOrders
import com.dado.prezzicarburante.feature.search.NearbyStatus
import com.dado.prezzicarburante.feature.search.SearchForm
import com.dado.prezzicarburante.feature.search.SearchFuel
import com.dado.prezzicarburante.feature.search.SearchOrigin
import com.dado.prezzicarburante.feature.search.SearchStatus
import com.dado.prezzicarburante.feature.search.ServiceMode
import com.dado.prezzicarburante.feature.search.StationDetailState
import com.dado.prezzicarburante.feature.search.filterNearbyStations
import java.io.File
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin

object MapSearchResultsCheck {
    @JvmStatic
    fun main(args: Array<String>) {
        val directory = File(args.single())
        fun read(province: String) = OspzJsonReader.readArea(directory.resolve("$province.json").readText())
        val milan = read("MI")
        val partial = milan + read("MB")
        val town = checkMunicipality(milan)
        checkNearby(town, partial, partial + read("VA"))
        checkFraming(milan.take(7))
        checkMapInsets()
        checkResizedInsets()
        checkPrices(milan)
        checkLayout()
        checkSelection()
        checkManualReload()
        checkVisitCamera()
        checkVisitStation(checkNotNull(mapSearchResults(town, NearbyForm())))
        checkVisibleLabels()
        checkCoveredTaps()
        checkAmbiguousTaps()
        checkCentre(town)
        checkMapConsentLabels()
        check(mapWarningMessage(null, false) == null)
        check(mapWarningMessage(null, true) == R.string.map_tiles_incomplete)
        for (incomplete in listOf(false, true)) {
            check(mapWarningMessage(MapNetworkWarning.Offline, incomplete) == R.string.map_network_offline)
            check(mapWarningMessage(MapNetworkWarning.Unvalidated, incomplete) == R.string.map_network_unvalidated)
        }
        checkUnavailableMessages(town)
        println("Offline map results passed for active lists, coverage, reference points, centred bounds, camera and station restoration, prices, colours, contrast, label placement, ambiguous taps, selection, station cards, both selection directions, unavailable messages and consent controls.")
    }

    private fun checkUnavailableMessages(town: SearchForm) {
        val active = checkNotNull(mapSearchResults(town, NearbyForm()))
        check(active.stations.isNotEmpty())
        check(mapUnavailableMessage(active, pending = true) == R.string.search_loading)
        check(mapUnavailableMessage(null, pending = true) == R.string.search_loading)
        check(mapUnavailableMessage(null, pending = false) == R.string.map_start_search)
        val empty = active.copy(stations = emptyList(), missingLocationCount = 0)
        fun message(results: MapSearchResults) = mapUnavailableMessage(results, pending = false)
        check(message(empty) == R.string.search_empty)
        for (error in listOf(R.string.search_boundary_error, R.string.search_unresolved_snapshot, R.string.search_all_excluded)) {
            check(message(empty.copy(municipalityMessage = error, missingLocationCount = 1)) == error)
        }
        val nearby = empty.copy(radiusKm = 5)
        check(message(nearby) == R.string.nearby_empty)
        val partial = nearby.copy(coverageWarning = R.string.nearby_partial_coverage)
        check(message(partial) == R.string.map_incomplete)
        check(message(partial.copy(missingLocationCount = 1)) == R.string.map_no_locations)
    }

    private fun checkMapConsentLabels() {
        val statuses = mapOf(
            MapDecision.Loading to R.string.map_choice_loading,
            MapDecision.Ask to R.string.map_choice_ask,
            MapDecision.Session to R.string.map_choice_session,
            MapDecision.Remembered to R.string.map_choice_remembered,
            MapDecision.Saving to R.string.map_choice_saving,
        )
        val errors = mapOf(
            MapDecision.ReadError to R.string.map_read_error,
            MapDecision.WriteError to R.string.map_choice_write_error,
            MapDecision.ResetError to R.string.map_reset_error,
        )
        for (decision in MapDecision.entries) {
            check(decision.accepted == (decision == MapDecision.Session || decision == MapDecision.Remembered))
            check(decision.busy == (decision == MapDecision.Loading || decision == MapDecision.Saving))
            check(decision.canAccept == (decision in setOf(MapDecision.Ask, MapDecision.ReadError, MapDecision.WriteError)))
            val labels = decision.settingsLabels()
            check(labels.status == statuses[decision] && labels.error == errors[decision])
            check((labels.status == null) != (labels.error == null))
            val action = when {
                decision.accepted || decision == MapDecision.ReadError || decision == MapDecision.WriteError ->
                    R.string.map_reset
                decision == MapDecision.ResetError -> R.string.search_retry
                else -> null
            }
            check(labels.reset == action)
        }
    }

    private fun checkCamera(results: MapSearchResults, centre: StationCoordinates) {
        val original = checkNotNull(results.mapArea())
        val area = checkNotNull(results.cameraArea())
        check(area.west <= original.west && area.east >= original.east)
        check(area.south <= original.south && area.north >= original.north)
        fun projected(latitude: Double): Double {
            val s = sin(Math.toRadians(latitude))
            return ln((1 + s) / (1 - s)) / 2
        }
        check(abs((area.east + area.west) / 2 - centre.longitude) < 1e-10)
        check(abs((projected(area.north) + projected(area.south)) / 2 - projected(centre.latitude)) < 1e-10)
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
        check(current.recentreLabel(null) == R.string.map_recentre_municipality)
        check(current.recentrePoint(centre, null) == centre)
        check(current.copy(municipalityCentre = null).recentrePoint(fallback, null) == fallback)
        check(current.priceMarkers() == checkNotNull(mapSearchResults(town, NearbyForm())).priceMarkers())
        val one = current.copy(stations = listOf(current.stations.first().copy(location = fallback)))
        val bounds = MapArea(
            maxOf(centre.latitude, fallback.latitude), maxOf(centre.longitude, fallback.longitude),
            minOf(centre.latitude, fallback.latitude), minOf(centre.longitude, fallback.longitude),
        )
        check(!bounds.singlePoint && one.mapArea() == bounds)
        val entry = one.markers.single()
        check(one.recentrePoint(centre, entry) == fallback)
        check(one.recentreLabel(entry) == R.string.map_recentre_station)
        check(one.recentrePoint(centre, null) == centre)
        checkCamera(one, centre)
        val empty = town.copy(municipalityCentre = centre, stations = emptyList())
        val noStations = checkNotNull(mapSearchResults(empty, NearbyForm()))
        check(noStations.reference == null && noStations.municipalityCentre == null && noStations.mapArea() == null)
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
        val branded = markers(ServiceMode.Both, listOf(station.copy(brand = "Api-Ip")))
        checkMarkerLogos(branded.single())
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
        val styles = sorted.priceStyles()
        check(styles[0].isMinimum && styles[0] == styles[1])
        check(!styles[2].isMinimum && styles[2].background == 0xFF454C52.toInt())
        checkPriceScale(sorted.first(), styles[2])

        val form = SearchForm(fuel = SearchFuel.Petrol, mode = ServiceMode.Both, stations = rows)
        val results = checkNotNull(mapSearchResults(form, NearbyForm()))
        check(canShowOnMap(form, NearbyForm(), unavailable.id))
        check(!canShowOnMap(form.copy(stations = rows + unavailable), NearbyForm(), unavailable.id))
        check(!canShowOnMap(form.copy(fuel = SearchFuel.Diesel), NearbyForm(), station.id))
        check(!canShowOnMap(form.copy(mode = ServiceMode.Served), NearbyForm(), unavailable.id))
        check(results.markerIndexFor(sorted, unavailable.id) == sorted.lastIndex)
        check(results.markerIndexFor(sorted.dropLast(1), unavailable.id) == null)
        check(results.markerIndexFor(sorted + sorted.last(), unavailable.id) == null)
        val stale = sorted.last().copy(point = StationCoordinates(0.0, 0.0))
        check(results.markerIndexFor(listOf(stale), unavailable.id) == null)
        // Identical projections keep both minimum ties and the missing price selectable in order.
        val selection = MarkerSelection(sorted.size)
        for (i in sorted.indices) selection.dot(i, 50f, 50f)
        check(selection.tap(50f, 50f, 24f))
        val members = selection.picked.map { checkNotNull(results.stationFor(sorted[it])) }
        check(members.map { it.id } == sorted.map { it.id })
        check(members.map { it.fuels.first().price?.value } == sorted.map { it.thousandths })
        check(results.markers == sorted)
        check(members.map { results.priceScale.style(it.fuels.first().price?.value) } == styles)
        // Only a validated individual card can return to List, including a missing-price station.
        check(results.listSelection(sorted, selection.picked) == null)
        check(!selection.selectFromList(0))
        check(selection.choose(sorted.lastIndex))
        val selected = checkNotNull(results.listSelection(sorted, selection.picked))
        check(selected.stationId == unavailable.id && selected.rowIndex(form, NearbyForm()) == 0)
        check(selected.rowIndex(form.copy(stations = rows + unavailable), NearbyForm()) == null)
        check(selected.rowIndex(form.copy(status = SearchStatus.Loading), NearbyForm()) == null)
        check(selected.rowIndex(SearchForm(), NearbyForm()) == null)
        check(selected.rowIndex(form, NearbyForm(status = NearbyStatus.Idle)) == null)
        check(results.copy(stations = listOf(station)).listSelection(sorted, selection.picked) == null)
        check(results.listSelection(sorted, listOf(sorted.size)) == null)
        selection.clear()
        check(results.listSelection(sorted, selection.picked) == null)
        check(!selection.selectFromList(-1) && !selection.selectFromList(sorted.size))
        check(selection.selectFromList(sorted.lastIndex))
        check(selection.indexAt(0) == sorted.lastIndex && selection.selected == sorted.lastIndex)
        check(!selection.selectFromList(0))
        check(selection.tap(50f, 50f, 24f) && selection.picked.isEmpty())
        val marker = sorted.single { it.id == station.id }
        val ordered = listOf(self, served).sortedBy { checkNotNull(it.price).value }
        check(results.stationFor(marker) == station.copy(fuels = ordered))
        check(results.stationFor(sorted.last()) == unavailable)
        check(results.copy(stations = rows.reversed()).stationFor(marker) == results.stationFor(marker))
        check(results.copy(stations = listOf(tied)).stationFor(marker) == null)
        check(results.copy(stations = listOf(station, station)).stationFor(marker) == null)
        val dense = results.copy(stations = List(1_000) { station.copy(id = it + 1L) })
        for (item in dense.markers) check(dense.stationFor(item)?.id == item.id)
        val repeated = dense.stations.first()
        val ambiguous = dense.copy(stations = dense.stations + repeated + repeated)
        check(ambiguous.uniqueStation(repeated.id) == null)
        check(ambiguous.uniqueStation(dense.stations.last().id) === dense.stations.last())
        check(results.stationFor(marker.copy(point = StationCoordinates(0.0, 0.0))) == null)
        check(results.stationFor(marker.copy(thousandths = null)) == null)
        check(results.copy(fuel = SearchFuel.Diesel).stationFor(marker) == null)
        val selfOnly = results.copy(mode = ServiceMode.Self)
        val servedOnly = results.copy(mode = ServiceMode.Served)
        check(selfOnly.stationFor(marker.copy(thousandths = selfPrice))?.fuels == listOf(self))
        check(servedOnly.stationFor(marker.copy(thousandths = servedPrice))?.fuels == listOf(served))
        val mixed = results.copy(stations = listOf(noSelf.copy(address = null, insertDate = null)))
        val card = checkNotNull(mixed.stationFor(mixed.priceMarkers().single()))
        check(card.address == null && card.insertDate == null && card.fuels == listOf(served, self.copy(price = null)))
        val unspecified = results.copy(stations = listOf(unknown))
        check(unspecified.stationFor(unspecified.priceMarkers().single()) == unknown)
        check(station.hasBothModes() && card.hasBothModes())
        check(!unknown.hasBothModes() && !unavailable.hasBothModes())
        check(!station.copy(fuels = listOf(self, self)).hasBothModes())
        check(!station.copy(fuels = listOf(served, self.copy(isSelf = null))).hasBothModes())
        val sheetScale = results.priceScale
        check(sheetScale.style(ordered.first().price?.value) == styles.first())
        check(sheetScale.style(ordered.last().price?.value).background == 0xFFFF923D.toInt())
        check(sheetScale.style(null) == styles.last())
        // A new search can turn the previous orange offer into the minimum.
        val higherOnly = results.copy(stations = listOf(station.copy(fuels = listOf(ordered.last()))))
        check(higherOnly.priceScale.style(ordered.last().price?.value).isMinimum)

        val format = MarkerPriceFormat()
        for (price in listOf(selfPrice, servedPrice)) {
            check(format.amount(price) == "${price / 1000},${(price % 1000).toString().padStart(3, '0')}")
        }
        for (fuel in SearchFuel.entries) {
            val unit = if (fuel == SearchFuel.Methane) R.string.price_per_kg else R.string.price_per_litre
            check(fuel.priceFormat == unit)
        }
    }

    private fun checkMarkerLogos(marker: MapPriceMarker) {
        val markers = listOf(
            marker, marker.copy(brand = "Q8"), marker.copy(brand = "Pompe Bianche"), marker.copy(brand = "Agip Eni"),
            marker.copy(brand = "AgipEni"),
        )
        val selection = MarkerSelection(markers.size)
        check(markers.selectedLogoRes(selection) == null)
        check(selection.selectFromList(0) && markers.selectedLogoRes(selection) == R.drawable.ic_brand_ip)
        selection.clear()
        selection.dot(0, 100f, 90f)
        selection.dot(1, 100f, 90f)
        check(selection.tap(100f, 90f, 24f) && markers.selectedLogoRes(selection) == null)
        check(selection.choose(1) && markers.selectedLogoRes(selection) == R.drawable.ic_brand_q8)

        val layout = MarkerLayout(2)
        val width = 90f + markerLogoSpace(90f, 24f, 6f, 240f)
        check(width == 114f && markerLogoSpace(90f, 24f, 6f, 125f) == 0f)
        check(layout.place(100f, 90f, width, 32f, 6f, 240f, 120f, anchorGap = 22f))
        val left = layout.left
        val top = layout.top
        selection.dot(2, left + 8f, top + 16f)
        selection.label(1, left, top, left + width, top + 32f)
        // The extra width blocks a neighbouring badge and the logo tap dismisses the selection.
        check(!layout.place(190f, 90f, 60f, 32f, 6f, 240f, 120f))
        check(!selection.tap(left + 8f, top + 16f, 24f) { _, _ -> true })
        check(selection.tap(left + 8f, top + 16f, 24f) && selection.picked.isEmpty())
        check(markers.selectedLogoRes(selection) == null)
        check(selection.selectFromList(2) && markers.selectedLogoRes(selection) == null)
        selection.clear()
        for (index in 3..4) {
            check(selection.selectFromList(index) && markers.selectedLogoRes(selection) == R.drawable.ic_brand_eni)
            selection.clear()
        }
    }

    private fun checkPriceScale(marker: MapPriceMarker, missing: MarkerStyle) {
        fun at(value: Long?) = marker.copy(thousandths = value)
        check(emptyList<MapPriceMarker>().priceStyles().isEmpty())
        check(listOf(at(null), at(null)).priceStyles() == listOf(missing, missing))
        val minimum = listOf(marker).priceStyles().single()
        check(minimum.isMinimum && minimum.background == 0xFF00643E.toInt())

        // Synthetic offsets exercise the entire scale and integer precision near the price limit.
        val base = Long.MAX_VALUE - 1000L
        val samples = (0..1000).map { at(base + it) }
        val scale = samples.priceStyles()
        check(scale.first() == minimum && scale.drop(1).none { it.isMinimum })
        check(scale[1].background == 0xFF84D68A.toInt())
        check(scale[250].background == 0xFFC2D96E.toInt())
        check(scale[500].background == 0xFFFFDC52.toInt())
        check(scale[750].background == 0xFFFFB748.toInt())
        check(scale.last().background == 0xFFFF923D.toInt())
        val sheet = MarkerPriceScale(listOf(samples.first(), samples[500]))
        check(sheet.style(base) == minimum)
        check(sheet.style(base + 250) == scale[500])
        check(sheet.style(base + 750) == scale.last())
        check(MarkerPriceScale(listOf(at(null))).style(null) == missing)
        val mixed = listOf(samples.last(), samples[250], samples.first(), at(null), samples.first(), samples[750])
        val expected = listOf(scale.last(), scale[250], minimum, missing, minimum, scale[750])
        check(mixed.priceStyles() == expected)
        check(mixed.reversed().priceStyles() == expected.reversed())
        check(samples.takeLast(2).priceStyles() == listOf(minimum, scale.last()))

        fun luminance(color: Int): Double {
            check((color ushr 24) == 255)
            fun linear(shift: Int): Double {
                val channel = ((color ushr shift) and 255) / 255.0
                return if (channel <= 0.04045) channel / 12.92 else ((channel + 0.055) / 1.055).pow(2.4)
            }
            return 0.2126 * linear(16) + 0.7152 * linear(8) + 0.0722 * linear(0)
        }
        for (style in scale + missing) {
            val text = luminance(style.foreground)
            val fill = luminance(style.background)
            check((maxOf(text, fill) + 0.05) / (minOf(text, fill) + 0.05) >= 4.5)
        }
    }

    private fun checkMapInsets() {
        val portrait = MapInsets(top = 100, bottom = 60)
        check(portrait.fitPadding(360, 720).contentEquals(intArrayOf(36, 116, 36, 116)))
        check(portrait.fitPadding(720, 360).contentEquals(intArrayOf(20, 100, 20, 100)))
        check(runCatching { portrait.fitPadding(360, 160) }.isFailure)
        check(initialMapZoom(11.25) == 11.25 && initialMapZoom(16.0) == 14.0)
        check(runCatching { initialMapZoom(Double.NaN) }.isFailure)

        val layout = MarkerLayout(2)
        fun place(y: Float) = layout.place(100f, y, 80f, 20f, 5f, 360f, 300f, screenTop = 100f)
        check(!place(99f) && !place(301f))
        check(place(110f) && layout.top == 115f)
        check(place(290f) && layout.top == 265f)
    }

    private fun checkResizedInsets() {
        val original = MapInsets(top = 100, bottom = 60)
        val resized = MapInsets(top = 120, bottom = 72)
        check(original.paddingChange(720, 0, original) == null)
        check(resized.paddingChange(360, 0, original) == resized)

        // A sheet centred from List contributes only its latest height, never the previous padding.
        val selected = MarkerSelection(2)
        check(selected.selectFromList(1) && selected.takeListFocus(1, 200))
        val previous = checkNotNull(original.paddingChange(720, 200, original))
        check(previous == MapInsets(100, 260))
        check(resized.paddingChange(0, 200, previous) == null)
        check(resized.paddingChange(360, 200, previous) == null)
        check(resized.paddingChange(360, 168, previous) == null)
        val next = checkNotNull(resized.paddingChange(360, 100, previous))
        check(next == MapInsets(120, 172))
        check(resized.paddingChange(360, 100, next) == null)
        check(resized.paddingChange(360, 88, next) == MapInsets(120, 160))
        check(resized.paddingChange(360, 0, next) == resized)
        selected.beginFrame()
        check(selected.selected == 1 && !selected.takeListFocus(1, 100))

        val layout = MarkerLayout(1)
        fun place(y: Float, margins: MapInsets) = layout.place(
            100f, y, 80f, 20f, 5f, 360f, 360f - margins.bottom, screenTop = margins.top.toFloat(),
        )
        check(place(110f, original))
        layout.reset()
        check(!place(110f, next) && !place(190f, next))
        check(place(140f, next) && layout.top == 145f)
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
        layout.reset()
        check(layout.place(50f, 60f, 60f, 20f, 6f, 200f, 100f, anchorGap = 16f))
        check(layout.top == 24f)
        layout.reset()
        check(layout.place(50f, 5f, 60f, 20f, 6f, 200f, 100f, anchorGap = 16f))
        check(layout.top == 21f)
        layout.reset()
        check(layout.place(1f, 90f, 90f, 32f, 6f, 200f, 120f, anchorGap = 22f))
        check(layout.top == 36f && layout.pointerX == 22f)
        check(!layout.place(50f, 90f, 90f, 32f, 6f, 200f, 120f, anchorGap = 13f))
        check(layout.place(199f, 10f, 90f, 32f, 6f, 200f, 120f, anchorGap = 13f))
        check(layout.top == 23f && layout.pointerX == 178f)
        layout.reset()
        check(layout.place(100f, 110f, 174f, 48f, 6f, 200f, 120f, anchorGap = 22f))
        check(layout.pointerX == 100f && layout.top == 40f)
    }

    private fun checkVisitCamera() {
        val visit = MapVisitState()
        val centre = StationCoordinates(45.0, 9.0)
        var reads = 0
        visit.capture(loading = false) {
            reads++
            null
        }
        check(reads == 0 && visit.camera == null)
        val fit = visit.initialFit(centre, 16.0)
        check(fit.centre == centre && fit.zoom == INITIAL_ZOOM_LIMIT)
        visit.capture(loading = false) { MapVisitState.Camera(45.5, 9.5, 17.25, 275.0, 35.0) }
        val saved = checkNotNull(visit.camera)
        check(saved.latitude == 45.5 && saved.longitude == 9.5)
        check(saved.zoom == 17.25 && saved.bearing == 275.0 && saved.tilt == 35.0)

        // Stops during a retry and unavailable native state preserve the last valid view.
        visit.capture(loading = true) {
            reads++
            null
        }
        visit.capture(loading = false) { null }
        visit.capture(loading = false) { throw IllegalStateException() }
        visit.capture(loading = false) { throw LinkageError() }
        visit.capture(loading = false) { MapVisitState.Camera(45.0, 9.0, Double.NaN, 0.0, 0.0) }
        check(reads == 0 && visit.camera === saved)
        visit.capture(loading = false) { MapVisitState.Camera(46.0, 10.0, 9.5, 0.0, 0.0) }
        check(visit.camera?.zoom == 9.5 && visit.camera?.bearing == 0.0)
        check(visit.initialFit(StationCoordinates(46.0, 10.0), 9.5) === fit)
        check(visit.fit?.centre == centre && visit.fit?.zoom == INITIAL_ZOOM_LIMIT)

        visit.clear()
        check(visit.camera == null && visit.fit == null)
        check(visit.initialFit(centre, 8.0).zoom == 8.0)
        check(visit.camera == null)
    }

    private fun checkVisitStation(results: MapSearchResults) {
        val markers = results.markers
        val entry = markers.first()
        val chosen = markers.last()
        check(entry.id != chosen.id)
        val station = checkNotNull(results.stationFor(chosen))
        val visit = MapVisitState()
        check(visit.restoredIndex(results, markers) == null)
        visit.select(entry.id)
        visit.select(chosen.id)
        visit.initialFit(entry.point, 12.0)
        visit.capture(loading = false) { MapVisitState.Camera(45.0, 9.0, 16.0, 70.0, 15.0, true) }
        visit.capture(loading = true) { null }
        check(visit.camera?.paddedForStation == true)

        // Recreate the overlay twice. Resolve the same card by ID even with different indices.
        for (items in listOf(markers.reversed(), markers)) {
            val selection = MarkerSelection(items.size)
            val index = checkNotNull(visit.restoredIndex(results, items))
            check(!selection.restore(items.size))
            check(selection.restore(index))
            check(selection.selected == index && selection.indexAt(0) == index)
            check(!selection.takeListFocus(index, 240))
            check(!selection.restore(items.indexOf(entry)))
            check(results.listSelection(items, selection.picked)?.stationId == chosen.id)
            check(results.recentrePoint(entry.point, entry) == entry.point)
        }
        check(visit.restoredIndex(results, markers.dropLast(1)) == null)
        check(visit.restoredIndex(results, markers + chosen) == null)
        check(visit.restoredIndex(results, listOf(chosen.copy(point = entry.point, thousandths = -1L))) == null)

        val ready = StationDetailState.Ready(station, station)
        val states = listOf(
            StationDetailState.Local(station), StationDetailState.Loading(station),
            StationDetailState.Failed(station, networkError = true),
            ready, ready.copy(expanded = false),
        )
        for (state in states) {
            check(state.visibleMapDetail(visit.selectedStationId, accepted = true) === state)
            check(state.visibleMapDetail(entry.id, accepted = true) == null)
            check(state.visibleMapDetail(chosen.id, accepted = false) == null)
        }
        visit.select(null)
        check(visit.restoredIndex(results, markers) == null)
        check(ready.visibleMapDetail(visit.selectedStationId, accepted = true) == null)
        visit.select(chosen.id)
        visit.clear()
        check(visit.selectedStationId == null && visit.camera == null)
    }

    private fun checkManualReload() {
        check(canReloadMap(loading = false, incomplete = true, validated = true, reloading = false))
        // An unavailable callback allows an explicit network check, never a concurrent reload.
        check(canReloadMap(false, true, null, false))
        check(!canReloadMap(false, true, null, true))
        check(!canReloadMap(false, false, null, false))
        check(!canReloadMap(true, true, null, false))
        check(!canReloadMap(true, true, true, false))
        check(!canReloadMap(false, false, true, false))
        check(!canReloadMap(false, true, false, false))
        check(!canReloadMap(false, true, true, true))

        val previous = MapRenderAttempt()
        previous.vectorReceived = true
        val current = MapRenderAttempt()
        current.rendered = true
        check(!current.finishIfReady(current))
        previous.rendered = true
        check(!previous.finishIfReady(current))
        current.vectorReceived = true
        current.incomplete = true
        check(current.finishIfReady(current) && current.incomplete)
        check(!current.finishIfReady(current))
        val retry = MapRenderAttempt()
        retry.vectorReceived = true
        check(!retry.finishIfReady(retry))
        retry.rendered = true
        check(!retry.finishIfReady(null))
        check(retry.finishIfReady(retry) && !retry.incomplete)

        // Rebuilding tap targets for the replacement view must not consume List focus twice.
        val selection = MarkerSelection(3)
        check(selection.selectFromList(2))
        check(selection.takeListFocus(2, 100))
        selection.beginFrame()
        check(selection.picked == listOf(2) && selection.indexAt(0) == 2)
        check(!selection.takeListFocus(2, 120))
    }

    private fun checkSelection() {
        val selection = MarkerSelection(4)
        fun tap(x: Float, y: Float, expected: Int) {
            val changed = selection.selected != expected
            check(selection.tap(x, y, 24f) == changed && selection.selected == expected)
            val order = (0..3).map(selection::indexAt)
            check(order.sorted() == (0..3).toList())
            if (expected >= 0) check(order.first() == expected)
            check(order.filter { it != expected } == (0..3).filter { it != expected })
        }

        tap(10f, 10f, -1)
        selection.dot(0, 40f, 60f)
        selection.dot(1, 80f, 60f)
        selection.dot(2, 40f, 45f)
        selection.label(0, 10f, 34f, 70f, 54f)
        tap(40f, 45f, 0) // The visible label covers the third dot.
        check(!selection.takeListFocus(0, 200))
        tap(10f, 34f, -1) // Tap the same price again.
        tap(40f, 25f, -1) // The covered dot cannot win just outside that label.
        check(selection.tap(60f, 60f, 24f))
        check(selection.picked == listOf(0, 1) && selection.selected == -1)
        check(selection.tap(61f, 60f, 24f) && selection.picked.isEmpty())
        tap(80f, 60f, 1)
        tap(104f, 60f, -1)
        tap(104.1f, 60f, -1)
        tap(104f, 60f, 1)
        tap(Float.NaN, 60f, 1)
        tap(150f, 60f, -1)

        // Only a price that survived collision handling gets a label target.
        selection.beginFrame()
        val layout = MarkerLayout(2)
        for (i in 0..1) {
            val x = 70f + 25f * i
            selection.dot(i, x, 80f)
            if (layout.place(x, 80f, 60f, 20f, 6f, 200f, 120f)) {
                selection.label(i, layout.left, layout.top, layout.left + 60f, layout.top + 20f)
            }
        }
        tap(120f, 55f, -1)
        tap(95f, 80f, 1) // The second dot is still visible and can take priority.
        selection.beginFrame()
        check(selection.selected == 1)
        selection.dot(1, 150f, 100f)
        tap(95f, 80f, -1) // Previous frame coordinates are gone.
        tap(150f, 100f, 1)
        selection.dot(0, 150f, 100f)
        tap(150f, 100f, -1) // Selected dot was on top.
        check(selection.tap(150f, 100f, 24f) && selection.picked == listOf(0, 1))
        selection.clear()

        selection.beginFrame()
        selection.reference(90f, 90f, 15f)
        selection.dot(3, 90f, 90f)
        selection.label(3, 60f, 45f, 120f, 65f)
        tap(90f, 90f, -1)
        tap(90f, 110f, -1)
        tap(90f, 55f, 3)
        selection.clear()
        check(selection.selected == -1 && selection.indexAt(0) == 0)
        check(MarkerSelection(4).selected == -1)
    }

    private fun checkVisibleLabels() {
        val selection = MarkerSelection(1_000)
        // List entry can select any marker before the first frame.
        check(!selection.selectFromList(1_000))
        check(selection.selectFromList(999))
        selection.beginFrame()
        for (rank in 999 downTo 0) {
            val index = selection.indexAt(rank)
            if (index == 7 || index == 42 || index == 999) selection.dot(index, 50f, 60f)
        }
        check((0 until selection.drawnCount).map(selection::labelCandidate) == listOf(999, 7, 42))
        selection.beginFrame()
        check(selection.drawnCount == 0)
        selection.label(999, 70f, 20f, 130f, 40f)
        selection.label(7, 10f, 20f, 70f, 40f)
        check(selection.tap(70f, 30f, 24f) && selection.selected == 7)
        check(selection.tap(100f, 30f, 24f) && selection.selected == 999)
        selection.clear()

        // Reusing the first target must discard both old rectangles and their indices.
        selection.beginFrame()
        selection.label(42, 140f, 20f, 200f, 40f)
        selection.dot(8, 40f, 30f)
        check(!selection.tap(100f, 30f, 24f))
        check(selection.tap(40f, 30f, 24f) && selection.selected == 8)
        check(selection.tap(140f, 40f, 24f) && selection.selected == 42)
        selection.beginFrame()
        check(selection.tap(140f, 40f, 24f) && selection.picked.isEmpty())
        check(!selection.tap(140f, 40f, 24f))
    }

    private fun checkCoveredTaps() {
        val selection = MarkerSelection(4)
        var panelTop = 100f
        fun tap(x: Float, y: Float) = selection.tap(x, y, 24f) { cx, cy ->
            cy < 30f || (cy >= panelTop && cx >= 50f)
        }

        // A tap just outside a panel must not reach a hidden dot or price.
        selection.dot(0, 60f, 100f)
        selection.dot(1, 60f, 25f)
        selection.label(1, 50f, 10f, 80f, 25f)
        check(!tap(60f, 99f) && !tap(60f, 31f) && !tap(60f, 20f))

        // Keep exposed neighbours in price order, including dots beside a narrow sheet.
        selection.dot(2, 45f, 105f)
        check(tap(60f, 99f) && selection.selected == 2)
        check(!tap(60f, 100f) && selection.selected == 2)
        selection.clear()
        selection.dot(3, 60f, 90f)
        check(tap(60f, 99f) && selection.picked == listOf(2, 3))
        check(selection.choose(3))
        selection.clear()

        // Dragging a sheet exposes the original dots without a new camera frame.
        panelTop = 120f
        check(tap(60f, 99f) && selection.picked == listOf(0, 2, 3))
        selection.clear()
        panelTop = 100f
        selection.label(0, 50f, 55f, 80f, 75f)
        check(tap(60f, 65f) && selection.selected == 0) // The price itself is still visible.
    }

    private fun checkAmbiguousTaps() {
        val selection = MarkerSelection(6)
        selection.dot(0, 74f, 50f) // Exactly at the edge of the tap.
        selection.dot(1, 50f, 50f)
        selection.dot(2, 50f, 50f)
        selection.dot(3, 74.1f, 50f)
        selection.dot(4, 70f, 70f) // Outside the circular target.
        selection.dot(5, 96f, 50f) // A neighbour of 0, outside the tap.
        selection.label(1, 20f, 18f, 80f, 44f)
        check(selection.tap(50f, 50f, 24f))
        check(selection.picked == listOf(0, 1, 2) && selection.selected == -1)
        check((0..5).map(selection::indexAt) == (0..5).toList())
        check(!selection.choose(3) && selection.choose(2))
        check(!selection.takeListFocus(2, 200))
        check(selection.selected == 2 && selection.indexAt(0) == 2)
        check(selection.tap(50f, 50f, 24f) && selection.picked.isEmpty())
        check(!selection.choose(2))

        // A visible label identifies one station, even if several dots are within reach.
        check(selection.tap(50f, 43f, 24f) && selection.selected == 1)
        check(selection.tap(50f, 43f, 24f) && selection.picked.isEmpty())
        check(selection.tap(50f, 50f, 48f) && selection.picked == (0..5).toList())
        check(selection.tap(50f, 43f, 24f) && selection.selected == 1)
        selection.clear()

        // Blue reference and a covering label exclude their hidden dots from nearby taps.
        selection.beginFrame()
        selection.reference(20f, 50f, 15f)
        selection.dot(0, 20f, 50f)
        selection.dot(1, 40f, 50f)
        selection.dot(2, 60f, 50f)
        selection.label(1, 55f, 45f, 90f, 55f)
        check(!selection.tap(20f, 50f, 24f))
        check(selection.tap(40f, 50f, 24f) && selection.selected == 1)
        selection.clear()
        selection.beginFrame()
        selection.dot(4, 50f, 50f)
        check(selection.tap(50f, 50f, 24f) && selection.selected == 4)
        check(!selection.tap(Float.NaN, 50f, 24f) && selection.selected == 4)
        check(selection.tap(150f, 150f, 24f) && selection.picked.isEmpty())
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
        check(zeroOnly.mapArea() == null && zeroOnly.missingLocationCount == 3)
        check(zeroOnly.priceMarkers().isEmpty())
        check(town(listOf(east(0.0), StationCoordinates(0.0, 9.0))).stations.size == 2)

        val group = listOf(east(9.0), east(9.05), east(9.1), east(9.2))
        val isolated = east(10.0)
        val points = group + isolated
        val mixed = town(points + listOf(origin, null))
        // A single isolated station used to be left outside the initial fit.
        val all = MapArea(45.0, 10.0, 45.0, 9.0)
        check(mixed.mapArea() == all && mixed.cameraArea() == all)
        val asymmetric = town(points + StationCoordinates(46.0, 9.1))
        checkCamera(asymmetric.copy(municipalityCentre = east(9.05)), east(9.05))
        val north = StationCoordinates(46.0, 10.0)
        checkCamera(asymmetric.copy(municipalityCentre = north), north)
        check(zeroOnly.cameraArea() == null)
        check(mixed.stations.map { it.location } == points && mixed.missingLocationCount == 2)
        check(mixed.priceMarkers().map { it.point }.toSet() == points.toSet())
        check(mixed.copy(municipalityCentre = east(8.99)).mapArea() == all.copy(west = 8.99))
        check(town(points.reversed()).mapArea() == all)
        check(town(points + isolated).mapArea() == all)
        check(town(List(4) { group.first() } + isolated).mapArea() == all)
        check(town(List(5) { group.first() }).mapArea() == all.copy(east = 9.0))

        for (point in listOf(east(8.0), isolated, StationCoordinates(46.0, 9.1), StationCoordinates(44.0, 9.1))) {
            val area = checkNotNull(town(group + point).mapArea())
            check(point.latitude in area.south..area.north && point.longitude in area.west..area.east)
        }
    }

    private fun checkMunicipality(sample: List<OspzStation>): SearchForm {
        val hidden = NearbyForm()
        check(mapSearchResults(SearchForm(), hidden) == null)
        val empty = checkNotNull(mapSearchResults(SearchForm(fuel = SearchFuel.Diesel, stations = emptyList()), hidden))
        check(empty.fuel == SearchFuel.Diesel)
        check(empty.stations.isEmpty() && empty.missingLocationCount == 0 && empty.coverageWarning == null)
        check(empty.mapArea() == null && empty.municipalityMessage == null)
        val exclusions = MunicipalityExclusions(outside = 2, unavailable = 1)
        val excluded = SearchForm(stations = emptyList(), exclusions = exclusions)
        val rejected = checkNotNull(mapSearchResults(excluded, hidden))
        check(rejected.mapArea() == null && rejected.priceMarkers().isEmpty())
        check(rejected.exclusions == exclusions && rejected.municipalityMessage == R.string.search_all_excluded)
        for ((status, message) in listOf(
            SearchStatus.BoundaryError to R.string.search_boundary_error,
            SearchStatus.UnresolvedSnapshot to R.string.search_unresolved_snapshot,
        )) {
            val result = checkNotNull(mapSearchResults(SearchForm(status = status), hidden))
            check(result.municipalityMessage == message && result.mapArea() == null)
        }

        val fuel = SearchFuel.Petrol
        val offers = fuel.matchingStations(sample, ServiceMode.Self).filter { it.location != null }.take(3)
        check(offers.size == 3)
        val filtered = checkNotNull(mapSearchResults(excluded.copy(stations = offers), hidden))
        check(filtered.exclusions == exclusions && filtered.municipalityMessage == null)
        check(filtered.stations == offers && filtered.priceMarkers().map { it.id }.toSet() == offers.map { it.id }.toSet())
        val missing = offers[1].copy(location = null)
        val rows = listOf(offers.first(), missing, offers.last())
        val town = SearchForm(fuel = fuel, mode = ServiceMode.Self, stations = rows)
        val visible = checkNotNull(mapSearchResults(town, hidden))
        check(visible.fuel == fuel && visible.mode == ServiceMode.Self && visible.radiusKm == null)
        check(visible.stations == listOf(offers.first(), offers.last()) && visible.missingLocationCount == 1)
        check(visible.coverageWarning == null && town.stations == rows && rows.size == 3)
        val markers = visible.priceMarkers()
        val last = markers.indexOfFirst { it.id == rows.last().id }
        check(canShowOnMap(town, hidden, rows.last().id))
        check(visible.markerIndexFor(markers, rows.last().id) == last)
        check(!canShowOnMap(town, hidden, missing.id))
        check(!canShowOnMap(town.copy(status = SearchStatus.Loading), hidden, rows.last().id))
        check(!canShowOnMap(town, NearbyForm(status = NearbyStatus.Idle), rows.last().id))
        check(visible.listSelection(markers, listOf(last))?.rowIndex(town, hidden) == rows.lastIndex)
        val unavailable = checkNotNull(mapSearchResults(town.copy(stations = listOf(missing)), hidden))
        check(unavailable.stations.isEmpty() && unavailable.missingLocationCount == 1)
        check(unavailable.mapArea() == null)
        val polar = offers.first().copy(location = StationCoordinates(90.0, 0.0))
        check(!canShowOnMap(town.copy(stations = listOf(polar)), hidden, polar.id))
        val first = offers.first()
        val point = checkNotNull(first.location)
        val one = checkNotNull(mapSearchResults(town.copy(stations = listOf(first, polar)), hidden))
        val single = checkNotNull(one.mapArea())
        check(single.singlePoint && single.north == point.latitude && single.east == point.longitude)
        check(one.missingLocationCount == 1)
        val same = listOf(first, offers.last().copy(location = point))
        val coincident = checkNotNull(mapSearchResults(town.copy(stations = same), hidden))
        check(coincident.mapArea() == single)
        val overlapping = coincident.priceMarkers()
        val requested = same.last().id
        val index = checkNotNull(coincident.markerIndexFor(overlapping, requested))
        val selection = MarkerSelection(overlapping.size)
        check(selection.selectFromList(index))
        check(!selection.takeListFocus(index, 0) && !selection.takeListFocus(index + 1, 200))
        check(selection.takeListFocus(index, 200) && !selection.takeListFocus(index, 240))
        check(coincident.listSelection(overlapping, selection.picked)?.stationId == requested)
        selection.clear()
        check(selection.selectFromList(index))
        selection.clear()
        check(!selection.takeListFocus(index, 200))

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
        val restored = NearbyForm(radiusKm = 5, status = NearbyStatus.Restored, orders = NearbyStationOrders(complete))
        check(mapSearchPending(town, NearbyForm(status = NearbyStatus.Searching)))
        check(!mapSearchPending(town.copy(status = SearchStatus.Restoring), restored))
        val byPrice = checkNotNull(mapSearchResults(town.copy(status = SearchStatus.Restoring), restored))
        check(mapSearchResults(town.copy(exclusions = MunicipalityExclusions(1, 2)), restored) == byPrice)
        val one = restored.copy(
            status = NearbyStatus.Results, origin = SearchOrigin(centre), orders = NearbyStationOrders(complete.take(1)),
        )
        val active = checkNotNull(mapSearchResults(town.copy(municipalityCentre = centre), one))
        check(active.municipalityCentre == null && active.reference == MapReference(centre, ReferenceKind.Search))
        val otherCentre = checkNotNull(complete.first { it.station.location != centre }.station.location)
        check(active.recentrePoint(otherCentre, null) == centre && active.recentreLabel(null) == R.string.map_recentre)
        check(byPrice.recentrePoint(otherCentre, null) == null && byPrice.recentreLabel(null) == null)
        checkCamera(active, centre)
        checkCamera(checkNotNull(mapSearchResults(town, one.copy(
            approximateAgeSeconds = 0, orders = NearbyStationOrders(complete),
        ))), centre)
        check(byPrice.cameraArea() == byPrice.mapArea())
        check(active.priceMarkers().size == 1)
        val fit = checkNotNull(active.mapArea())
        check(centre.latitude in fit.south..fit.north && centre.longitude in fit.west..fit.east)
        val approximate = checkNotNull(mapSearchResults(town, one.copy(approximateAgeSeconds = 0)))
        check(approximate.reference?.kind == ReferenceKind.Approximate)
        check(approximate.recentrePoint(otherCentre, null) == centre)
        check(approximate.recentreLabel(null) == R.string.map_recentre_approximate)
        val entry = byPrice.markers.first { it.point != centre }
        val fromList = byPrice.copy(reference = active.reference)
        for (results in listOf(fromList, byPrice.copy(reference = approximate.reference), byPrice)) {
            val index = checkNotNull(results.markerIndexFor(results.markers, entry.id))
            val initial = results.markers[index]
            check(results.recentreLabel(initial) == R.string.map_recentre_station)
            check(results.recentrePoint(centre, initial) == entry.point)
        }
        check(byPrice.reference == null && mapSearchResults(town, one.copy(status = NearbyStatus.Restored))?.reference == null)
        check(byPrice.stations.size == 39 && byPrice.stations == complete.map { it.station })
        check(byPrice.mode == ServiceMode.Both && byPrice.fuel == SearchFuel.Petrol && byPrice.radiusKm == 5)
        check(byPrice.missingLocationCount == 0 && byPrice.coverageWarning == null)
        val sorted = restored.copy(sort = NearbySort.Distance)
        check(sorted.copy(sort = NearbySort.Price).stations === complete)
        check(sorted.copy(sort = NearbySort.Price).copy(sort = NearbySort.Distance).stations === sorted.stations)
        val tied = complete.map { it.copy(distanceKm = 1.0) }
        check(NearbyStationOrders(tied).byDistance == tied)
        val byDistance = checkNotNull(mapSearchResults(town, sorted))
        check(byDistance.stations == complete.sortedBy { it.distanceKm }.map { it.station })
        check(byDistance.stations != byPrice.stations)
        val markers = byPrice.priceMarkers()
        check(markers.size == 39 && markers == byDistance.priceMarkers())
        for ((index, marker) in markers.withIndex()) {
            val card = checkNotNull(byPrice.stationFor(marker))
            check(card == byDistance.stationFor(marker))
            check(canShowOnMap(town, restored, card.id) && canShowOnMap(town, sorted, card.id))
            check(!canShowOnMap(town, sorted.copy(status = NearbyStatus.Searching), card.id))
            check(byDistance.markerIndexFor(markers, card.id) == index)
            val selected = checkNotNull(byDistance.listSelection(markers, listOf(index)))
            check(selected.rowIndex(town, restored) == byPrice.stations.indexOfFirst { it.id == marker.id })
            check(selected.rowIndex(town, sorted) == byDistance.stations.indexOfFirst { it.id == marker.id })
            check(selected.rowIndex(town, NearbyForm()) == null)
            check(selected.rowIndex(town, sorted.copy(status = NearbyStatus.Searching)) == null)
            check(card.id == marker.id && card.location == marker.point)
            check(card.fuels.first().price?.value == marker.thousandths)
        }
        val styles = markers.priceStyles()
        check(styles == byDistance.priceMarkers().priceStyles())
        check(markers.indices.all { styles[it].isMinimum == (markers[it].thousandths == markers.first().thousandths) })
        check(markers.map { it.thousandths } == complete.map { row ->
            row.station.fuels.mapNotNull { it.price?.value }.minOrNull()
        })
        // Independently identified extrema of the public 5 km reference set.
        fun location(id: Long) = checkNotNull(candidates.single { it.id == id }.location)
        val bounds = MapArea(
            north = location(60037).latitude, east = location(8741).longitude,
            south = location(36375).latitude, west = location(63490).longitude,
        )
        check(!bounds.singlePoint && byPrice.mapArea() == bounds)
        check(byDistance.mapArea() == byPrice.mapArea())
        check(mapSearchResults(town, sorted.copy(status = NearbyStatus.CacheWriteError)) == byDistance)

        val first = complete.first()
        val missing = first.copy(station = first.station.copy(location = null))
        val mixed = restored.copy(orders = NearbyStationOrders(listOf(missing, complete.last())))
        val mapped = checkNotNull(mapSearchResults(town, mixed))
        check(mapped.stations == listOf(complete.last().station) && mapped.missingLocationCount == 1)
        val origin = first.copy(station = first.station.copy(location = StationCoordinates(0.0, 0.0)))
        check(!canShowOnMap(town, restored.copy(orders = NearbyStationOrders(listOf(origin))), origin.station.id))
        val zero = checkNotNull(mapSearchResults(town, restored.copy(orders = NearbyStationOrders(listOf(origin)))))
        check(zero.mapArea() == null && zero.missingLocationCount == 1)

        val partial = sorted.copy(
            status = NearbyStatus.Results,
            orders = NearbyStationOrders(nearbyRows(withoutVarese)),
            coverageWarning = R.string.nearby_partial_coverage,
        )
        val limited = checkNotNull(mapSearchResults(town, partial))
        check(limited.stations.size == 34 && limited.stations == checkNotNull(partial.stations).map { it.station })
        check(limited.coverageWarning == R.string.nearby_partial_coverage)
        check(limited.priceMarkers().size == 34)
        val partialPick = checkNotNull(limited.listSelection(limited.priceMarkers(), listOf(1)))
        check(canShowOnMap(town, partial, partialPick.stationId))
        check(limited.markerIndexFor(limited.priceMarkers(), partialPick.stationId) == 1)
        val partialIndex = checkNotNull(partialPick.rowIndex(town, partial))
        check(limited.stations[partialIndex].id == partialPick.stationId)
        check(markers.count { limited.stationFor(it) != null } == 34)
        check(limited.mapArea() == bounds.copy(north = location(35748).latitude))
        val empty = partial.copy(orders = NearbyStationOrders(emptyList()))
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
