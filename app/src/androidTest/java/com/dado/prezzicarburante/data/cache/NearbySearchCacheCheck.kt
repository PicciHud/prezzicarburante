package com.dado.prezzicarburante.data.cache

import com.dado.prezzicarburante.R
import com.dado.prezzicarburante.data.mimit.OspzHttpResponse
import com.dado.prezzicarburante.data.mimit.OspzMunicipalitySearch
import com.dado.prezzicarburante.data.mimit.OspzStationDetail
import com.dado.prezzicarburante.data.mimit.StationCoordinates
import com.dado.prezzicarburante.data.municipality.MunicipalityCatalogue
import com.dado.prezzicarburante.data.nearby.NearbyAreaSelector
import com.dado.prezzicarburante.data.nearby.SearchLocation
import com.dado.prezzicarburante.data.settings.AppSettings
import com.dado.prezzicarburante.data.settings.PreferredFuel
import com.dado.prezzicarburante.data.settings.PreferredServiceMode
import com.dado.prezzicarburante.feature.search.MunicipalitySearchViewModel
import com.dado.prezzicarburante.feature.search.NearbyForm
import com.dado.prezzicarburante.feature.search.NearbySearch
import com.dado.prezzicarburante.feature.search.NearbySearchViewModel
import com.dado.prezzicarburante.feature.search.NearbySort
import com.dado.prezzicarburante.feature.search.NearbyStatus
import com.dado.prezzicarburante.feature.search.SearchForm
import com.dado.prezzicarburante.feature.search.SearchFuel
import com.dado.prezzicarburante.feature.search.SearchStatus
import com.dado.prezzicarburante.feature.search.ServiceMode
import com.dado.prezzicarburante.feature.search.StationDetailState
import com.dado.prezzicarburante.feature.search.searchDefaults
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

internal suspend fun verifyNearbySearchCache(
    dao: LastSearchDao,
    catalogue: MunicipalityCatalogue,
    selector: NearbyAreaSelector,
) = withContext(Dispatchers.Main) {
    withTimeout(15_000) {
        val cache = LastSearchRepository(dao)
        val municipality = LastSearch(19, "MI", "Arese", 1, "x", 1000, istatCode = "015009")
        cache.save(municipality, emptyList())
        val previous = checkNotNull(dao.read())
        val town = MunicipalitySearchViewModel(cache, { catalogue }, { error("Empty result needs no boundary") })
        town.setHistoryAvailable(true)
        check(town.state.first { it.status != SearchStatus.Restoring }.savedAt?.toEpochMilli() == 1000L)

        // Two public rows from the Arese MI fixture, in reverse price order.
        val milan = OspzHttpResponse(200, """
            {"success":true,"results":[
              {"id":3555,"location":{"lat":45.55996995230018,"lng":9.039123033065835},"fuels":[
                {"price":2.089,"name":"Benzina","fuelId":1,"isSelf":false},
                {"price":1.879,"name":"Benzina","fuelId":1,"isSelf":true}]},
              {"id":27031,"location":{"lat":45.547463865626085,"lng":9.03128583068849},"fuels":[
                {"price":1.839,"name":"Benzina","fuelId":1,"isSelf":true}]}]}
        """.trimIndent())
        val empty = OspzHttpResponse(200, """{"success":true,"results":[]}""")
        val failure = OspzHttpResponse(503, "")
        val centre = StationCoordinates(45.56176087890731, 9.053292274475098)
        var reply: suspend (String) -> OspzHttpResponse = { if (it == "MI") milan else failure }
        var lookups = 0
        val vm = NearbySearchViewModel(cache, {
            lookups++
            SearchLocation(centre, null)
        }, retainOrigin = true) {
            NearbySearch(selector) { _, body ->
                reply(Json.parseToJsonElement(body).jsonObject.getValue("province").jsonPrimitive.content)
            }
        }
        val defaults = AppSettings(mode = PreferredServiceMode.Self, radiusKm = 5).searchDefaults()
        town.updateDefaults(defaults)
        vm.updateDefaults(defaults)
        check(!vm.prepare())
        vm.open(town.state.value.copy(status = SearchStatus.Restoring))
        vm.open(town.state.value.copy(status = SearchStatus.Loading))
        check(vm.state.value.status == NearbyStatus.Hidden)
        vm.open(town.state.value)
        val initial = vm.state.value
        check(initial.status == NearbyStatus.Idle && !initial.busy && initial.stations == null)
        check(initial.fuel == SearchFuel.Petrol && initial.mode == ServiceMode.Self && initial.radiusKm == 5)
        check(town.state.value.mode == ServiceMode.Both && dao.read() == previous)
        vm.changeFuel(SearchFuel.Lpg)
        check(vm.state.value.mode == ServiceMode.Served)
        vm.changeMode(ServiceMode.Both)
        vm.changeRadius(10)
        check(vm.state.value.mode == ServiceMode.Both)
        vm.changeMode(ServiceMode.Self)
        vm.changeFuel(SearchFuel.Lpg)
        check(vm.state.value.mode == ServiceMode.Self)
        vm.changeFuel(SearchFuel.Methane)
        check(vm.state.value.mode == ServiceMode.Self)
        vm.changeRadius(5)
        vm.changeFuel(SearchFuel.Petrol)
        check(vm.state.value == initial)
        fun start(fuel: SearchFuel = initial.fuel) {
            if (vm.state.value.status == NearbyStatus.Hidden) vm.open(town.state.value)
            vm.changeFuel(fuel)
            check(vm.prepare())
            check(!vm.prepare())
            check(vm.state.value.origin == null)
            vm.permissionResult(preciseGranted = true, approximateGranted = true)
        }
        suspend fun runSearch(fuel: SearchFuel = initial.fuel): NearbyForm {
            start(fuel)
            val form = vm.state.first { !it.busy }
            check(form.status == NearbyStatus.Results)
            return form
        }

        val partial = runSearch()
        check(partial.origin?.point == centre)
        check(partial.coverageWarning == R.string.nearby_partial_coverage && partial.stations?.size == 2)
        check(partial.sort == NearbySort.Price && partial.savedAt == null)
        vm.changeSort(NearbySort.Distance)
        vm.onListHidden()
        vm.updateDefaults(AppSettings().searchDefaults())
        check(vm.state.value == partial.copy(sort = NearbySort.Distance))
        vm.updateDefaults(defaults)
        check(vm.state.value.stations?.map { it.station.id } == listOf(3555L, 27031L))
        check(dao.read() == previous)

        reply = { if (it == "MI") milan else empty }
        val complete = runSearch()
        check(complete.origin?.point == centre)
        check(complete.sort == NearbySort.Distance)
        check(complete.stations?.map { it.station.id } == listOf(3555L, 27031L))
        val saved = checkNotNull(dao.read())
        check(saved.search == LastSearch(null, null, null, 1, "1", checkNotNull(complete.savedAt).toEpochMilli(), radiusKm = 5))
        check(saved.stations.map { it.stationId } == listOf(27031L, 3555L))
        check(saved.stations.map { it.distanceKm } == checkNotNull(complete.stationsByPrice).map { it.distanceKm })
        check(saved.stations.first().latitude == 45.547463865626085 && saved.stations.first().longitude == 9.03128583068849)
        check(saved.offers.map { it.priceInThousandths } == listOf(1839L, 1879L) && saved.offers.all { it.isSelf == true })
        town.state.first { it.savedAt == null }

        reply = { failure }
        start()
        val failed = vm.state.first { !it.busy }
        check(failed.status == NearbyStatus.Failed && failed.stations?.isEmpty() == true)
        check(failed.coverageWarning == R.string.nearby_search_failed && failed.savedAt == null)
        check(failed.origin == null && dao.read() == saved)

        // A retry goes through permission handling again, even with unchanged filters.
        val beforeRetry = lookups
        reply = { if (it == "MI") empty else failure }
        check(vm.prepare() && !vm.prepare())
        check(vm.state.value == initial.copy(status = NearbyStatus.AwaitingPermission, sort = NearbySort.Distance))
        check(lookups == beforeRetry)
        vm.permissionResult(preciseGranted = true, approximateGranted = true)
        val partialEmpty = vm.state.first { !it.busy }
        check(lookups == beforeRetry + 1 && partialEmpty.status == NearbyStatus.Results)
        check(partialEmpty.coverageWarning == R.string.nearby_partial_coverage && partialEmpty.stations?.isEmpty() == true)
        check(partialEmpty.savedAt == null && dao.read() == saved)

        val started = CompletableDeferred<Unit>()
        val cancelled = CompletableDeferred<Unit>()
        reply = {
            started.complete(Unit)
            try {
                awaitCancellation()
            } finally {
                cancelled.complete(Unit)
            }
        }
        start()
        started.await()
        vm.leave()
        cancelled.await()
        check(vm.state.value.status == NearbyStatus.Hidden && dao.read() == saved)
        verifyNearbyRestore(dao, catalogue, complete, retrySettings = true)
        verifyLocationInterruption(cache)
        check(dao.read() == saved)

        reply = { empty }
        val noMatches = runSearch(SearchFuel.Diesel)
        check(noMatches.origin == null)
        val savedEmpty = checkNotNull(dao.read())
        check(savedEmpty.search == saved.search.copy(fuelId = 2, fetchedAt = checkNotNull(noMatches.savedAt).toEpochMilli()))
        check(savedEmpty.stations.isEmpty() && savedEmpty.offers.isEmpty())
        verifyNearbyRestore(dao, catalogue, noMatches, retrySettings = true)
        check(dao.read() == savedEmpty)

        vm.changeFuel(SearchFuel.Lpg)
        check(vm.state.value.mode == ServiceMode.Served)
        vm.changeMode(ServiceMode.Self)
        val lpgSelf = runSearch(SearchFuel.Lpg)
        check(lpgSelf.mode == ServiceMode.Self && lpgSelf.savedAt != null)
        verifyNearbyRestore(dao, catalogue, lpgSelf)
        // Reset live results, manual overrides, the nearby origin and both forms together.
        reply = { if (it == "MI") milan else empty }
        val visible = runSearch()
        check(visible.origin != null && visible.savedAt != null)
        val next = defaults.copy(fuel = SearchFuel.Lpg, lpgMode = ServiceMode.Both, radiusKm = 15)
        town.resetSearches(next, vm)
        check(town.state.value == SearchForm(fuel = SearchFuel.Lpg, mode = ServiceMode.Both))
        check(vm.state.value == NearbyForm(15, SearchFuel.Lpg, ServiceMode.Both, NearbyStatus.Idle))
        check(cache.savedCriteria.value == null && dao.read() == null)

        // A cancelled request must not refill the cleared slot.
        val inFlight = CompletableDeferred<Unit>()
        val stopped = CompletableDeferred<Unit>()
        reply = {
            inFlight.complete(Unit)
            try {
                awaitCancellation()
            } finally {
                stopped.complete(Unit)
            }
        }
        vm.changeRadius(5)
        start()
        inFlight.await()
        town.resetSearches(defaults, vm)
        stopped.await()
        check(dao.read() == null && vm.state.value == initial)

        cache.save(municipality, emptyList())
        check(dao.read() == previous)
        vm.leave()
        val restoring = MunicipalitySearchViewModel(cache, { catalogue }, { error("Empty result needs no boundary") })
        restoring.setHistoryAvailable(false, vm)
        restoring.resetSearches(next, vm)
        check(restoring.state.value == SearchForm(fuel = SearchFuel.Lpg, mode = ServiceMode.Both))
        check(vm.state.value == NearbyForm(15, SearchFuel.Lpg, ServiceMode.Both))
        check(dao.read() == null)
        restoring.changeTown("Arese")
        restoring.selectMunicipality("015009")
        restoring.changeFuel(SearchFuel.Petrol)
        restoring.changeMode(ServiceMode.Both)
        check(restoring.state.value.selected != null && restoring.state.value.stations == null)
    }
}

private suspend fun verifyLocationInterruption(cache: LastSearchRepository) {
    val started = CompletableDeferred<Unit>()
    val stopped = CompletableDeferred<Unit>()
    val nearby = NearbySearchViewModel(
        cache,
        locate = {
            started.complete(Unit)
            try {
                awaitCancellation()
            } finally {
                stopped.complete(Unit)
            }
        },
        loadSearch = { error("Leaving the list must not initiate an area search") },
    )
    nearby.open(SearchForm())
    nearby.changeFuel(SearchFuel.Diesel)
    nearby.changeMode(ServiceMode.Self)
    check(nearby.prepare())
    nearby.permissionResult(preciseGranted = false, approximateGranted = false)
    check(nearby.state.value.status == NearbyStatus.Denied && !started.isCompleted)

    check(nearby.prepare())
    nearby.onListHidden()
    nearby.permissionResult(preciseGranted = true, approximateGranted = true)
    check(nearby.state.value.status == NearbyStatus.Interrupted && !started.isCompleted)

    check(nearby.prepare())
    nearby.permissionResult(preciseGranted = false, approximateGranted = true)
    nearby.onListHidden()
    nearby.continueWithApproximate()
    check(nearby.state.value.status == NearbyStatus.Interrupted && !started.isCompleted)

    check(nearby.prepare())
    nearby.permissionResult(preciseGranted = true, approximateGranted = true)
    started.await()
    nearby.onListHidden()
    stopped.await()
    val form = nearby.state.value
    check(form.status == NearbyStatus.Interrupted && form.fuel == SearchFuel.Diesel && form.mode == ServiceMode.Self)
}

private suspend fun verifyNearbyRestore(
    dao: LastSearchDao,
    catalogue: MunicipalityCatalogue,
    expected: NearbyForm,
    retrySettings: Boolean = false,
) {
    val cache = LastSearchRepository(dao)
    var lookups = 0
    var areaRequests = 0
    var detailRequests = 0
    val nearby = NearbySearchViewModel(
        cache,
        locate = {
            lookups++
            null
        },
        loadSearch = { error("Restoring a search must not initialize the nearby service") },
    )
    val town = MunicipalitySearchViewModel(
        cache, { catalogue },
        loadBoundary = { error("Nearby restoration must skip municipal boundaries") },
        source = OspzMunicipalitySearch { _, _ ->
            areaRequests++
            OspzHttpResponse(503, "")
        },
        stationSource = OspzStationDetail {
            detailRequests++
            OspzHttpResponse(503, "")
        },
    )
    if (retrySettings) {
        town.setHistoryAvailable(false, nearby)
        val hidden = town.state.first { it.status != SearchStatus.Restoring }
        check(hidden.status == SearchStatus.HistoryUnavailable && hidden.stations == null)
        check(nearby.state.value.status == NearbyStatus.Hidden && nearby.state.value.stations == null)
        check(lookups == 0 && areaRequests == 0 && detailRequests == 0)
    }
    town.setHistoryAvailable(true, nearby)
    val early = AppSettings(
        fuel = PreferredFuel.Lpg, mode = PreferredServiceMode.Served, radiusKm = 20,
        defaultMunicipalityIstatCode = "015146",
    ).searchDefaults()
    town.updateDefaults(early)
    nearby.updateDefaults(early)
    val form = town.state.first { it.status != SearchStatus.Restoring }
    check(form.status == SearchStatus.Idle && form.savedAt == null && form.stations == null)
    check(form.fuel == SearchFuel.Lpg && form.mode == ServiceMode.Served)
    check(form.selected?.istatCode == "015146" && form.canSearch)
    val restored = expected.copy(status = NearbyStatus.Restored, sort = NearbySort.Price, origin = null)
    nearby.onListHidden()
    check(nearby.state.value == restored)
    val updated = AppSettings(fuel = PreferredFuel.Methane, mode = PreferredServiceMode.Both, radiusKm = 15).searchDefaults()
    nearby.updateDefaults(updated)
    town.updateDefaults(updated)
    check(nearby.state.value == restored)
    check(lookups == 0 && areaRequests == 0 && detailRequests == 0)

    val stations = checkNotNull(restored.stations)
    if (stations.isNotEmpty()) {
        check(stations.map { it.station.id } == listOf(27031L, 3555L))
        nearby.changeSort(NearbySort.Distance)
        nearby.onListHidden()
        check(nearby.state.value == restored.copy(sort = NearbySort.Distance))
        check(nearby.state.value.stations == stations.reversed())
        check(lookups == 0 && areaRequests == 0 && detailRequests == 0)
        val first = checkNotNull(nearby.state.value.stations).first()
        town.openStation(first.station)
        val preview = town.detail.value as StationDetailState.Local
        check(preview.station == first.station && detailRequests == 0)
        town.loadStationDetail(preview)
        val offline = town.detail.filterIsInstance<StationDetailState.Failed>().first()
        check(detailRequests == 1 && offline.station == first.station)
        town.closeStation()
        town.openStation(first.station)
        check(town.detail.value is StationDetailState.Local && detailRequests == 1)
        town.closeStation()
        nearby.changeSort(NearbySort.Price)
        check(nearby.state.value == restored && nearby.state.value.stations == stations)
        nearby.changeRadius(10)
        check(nearby.state.value.stations == null && nearby.state.value.savedAt == null)
    }
    nearby.leave()
    check(nearby.state.value.status == NearbyStatus.Hidden && lookups == 0 && areaRequests == 0)
    nearby.open(town.state.value)
    val fresh = nearby.state.value
    check(fresh.fuel == SearchFuel.Methane && fresh.mode == ServiceMode.Both && fresh.radiusKm == 15)
    nearby.leave()
    nearby.updateDefaults(early)
    town.updateDefaults(early)
    town.changeFuel(SearchFuel.Petrol)
    nearby.open(town.state.value)
    val manual = nearby.state.value
    check(manual.status == NearbyStatus.Idle && manual.fuel == SearchFuel.Petrol)
    check(manual.mode == ServiceMode.Served && manual.radiusKm == 20)
    nearby.leave()
    town.changeMode(ServiceMode.Self)
    val before = town.state.value
    nearby.open(before)
    nearby.changeRadius(50)
    nearby.updateDefaults(early.copy(radiusKm = 15))
    check(nearby.state.value == manual.copy(mode = ServiceMode.Self, radiusKm = 50))
    nearby.updateDefaults(updated)
    val edited = manual.copy(fuel = SearchFuel.Methane, mode = ServiceMode.Both, radiusKm = 50)
    check(nearby.state.value == edited)
    nearby.updateDefaults(updated.copy(fuel = SearchFuel.Lpg))
    check(nearby.state.value == edited.copy(fuel = SearchFuel.Lpg, mode = ServiceMode.Served))
    nearby.updateDefaults(updated)
    nearby.onListHidden()
    nearby.permissionResult(preciseGranted = true, approximateGranted = true)
    check(nearby.state.value == edited)
    check(nearby.prepare())
    check(nearby.state.value == edited.copy(status = NearbyStatus.AwaitingPermission))
    check(town.state.value == before)
    nearby.leave()
    check(nearby.state.value.radiusKm == 15)
    check(lookups == 0 && areaRequests == 0)
    val lpg = early.copy(mode = ServiceMode.Self)
    nearby.updateDefaults(lpg)
    check(SearchForm().withDefaults(lpg).mode == ServiceMode.Served)
    check(nearby.state.value.mode == ServiceMode.Served)
    val separate = lpg.copy(lpgMode = ServiceMode.Both)
    nearby.updateDefaults(separate)
    check(nearby.state.value.mode == ServiceMode.Both)
    nearby.open(SearchForm())
    nearby.changeFuel(SearchFuel.Methane)
    check(nearby.state.value.mode == ServiceMode.Self)
    nearby.changeFuel(SearchFuel.Lpg)
    check(nearby.state.value.mode == ServiceMode.Both)
    nearby.changeMode(ServiceMode.Self)
    nearby.updateDefaults(separate.copy(mode = ServiceMode.Both))
    check(nearby.state.value.mode == ServiceMode.Self)
    nearby.updateDefaults(lpg)
    check(nearby.state.value.mode == ServiceMode.Served)
    check(nearby.state.value.status == NearbyStatus.Idle && nearby.state.value.fuel == SearchFuel.Lpg)
    nearby.leave()
    town.changeFuel(SearchFuel.Lpg)
    check(town.state.value.mode == ServiceMode.Served)
    nearby.open(town.state.value)
    check(nearby.state.value.fuel == SearchFuel.Lpg && nearby.state.value.mode == ServiceMode.Served)
    nearby.leave()
    town.changeMode(ServiceMode.Both)
    nearby.open(town.state.value)
    check(nearby.state.value.mode == ServiceMode.Both)
    nearby.leave()
    check(lookups == 0 && areaRequests == 0)
    town.changeTown("Arese")
    town.selectMunicipality("015009")
    town.search()
    town.state.first { it.status == SearchStatus.NetworkError }
    check(areaRequests == 1 && nearby.state.value.status == NearbyStatus.Hidden)
}
