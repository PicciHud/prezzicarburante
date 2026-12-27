package com.dado.prezzicarburante.data.cache

import com.dado.prezzicarburante.data.mimit.OspzHttpResponse
import com.dado.prezzicarburante.data.mimit.OspzMunicipalitySearch
import com.dado.prezzicarburante.data.mimit.OspzStationDetail
import com.dado.prezzicarburante.data.mimit.StationCoordinates
import com.dado.prezzicarburante.data.municipality.MunicipalityBoundary
import com.dado.prezzicarburante.data.municipality.MunicipalityCatalogue
import com.dado.prezzicarburante.data.settings.AppSettings
import com.dado.prezzicarburante.data.settings.PreferredFuel
import com.dado.prezzicarburante.data.settings.PreferredServiceMode
import com.dado.prezzicarburante.feature.search.MunicipalityExclusions
import com.dado.prezzicarburante.feature.search.MunicipalitySearchViewModel
import com.dado.prezzicarburante.feature.search.SearchFuel
import com.dado.prezzicarburante.feature.search.SearchStatus
import com.dado.prezzicarburante.feature.search.ServiceMode
import com.dado.prezzicarburante.feature.search.StationDetailState
import com.dado.prezzicarburante.feature.search.directionsLocation
import com.dado.prezzicarburante.feature.search.tryLaunchDirections
import com.dado.prezzicarburante.feature.search.searchDefaults
import java.time.Instant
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

internal suspend fun verifySearchCache(
    dao: LastSearchDao,
    catalogue: MunicipalityCatalogue,
    loadBoundary: (String) -> MunicipalityBoundary,
) = withContext(Dispatchers.Main) {
    withTimeout(15_000) {
        val repository = LastSearchRepository(dao)
        fun success(vararg rows: String) = OspzHttpResponse(200, """{"success":true,"results":[${rows.joinToString(",")}]}""")
        val offer = """{"fuelId":3,"name":"Metano","isSelf":true,"price":2.065}"""
        val local = """
            {"id":30892,"name":"Iper Station Arese",
              "insertDate":"2026-12-07T23:43:14+01:00","location":{"lat":45.56176087890731,"lng":9.053292274475098},
              "fuels":[$offer]}
        """.trimIndent()
        var response = success(local)
        var requests = 0
        var requestedFuel = ""
        val source = OspzMunicipalitySearch { _, body ->
            val query = Json.parseToJsonElement(body).jsonObject
            check(query.getValue("region").jsonPrimitive.content == "19")
            check(query.getValue("province").jsonPrimitive.content == "MI")
            check(query.getValue("town").jsonPrimitive.content == "Arese")
            requestedFuel = query.getValue("fuelType").jsonPrimitive.content
            requests++
            response
        }
        var detailRequests = 0
        var detailResponse: suspend () -> OspzHttpResponse = { OspzHttpResponse(503, "") }
        val stationSource = OspzStationDetail { id ->
            check(id == 30892L)
            detailRequests++
            detailResponse()
        }
        suspend fun reopen(boundary: (String) -> MunicipalityBoundary = loadBoundary): MunicipalitySearchViewModel {
            val vm = MunicipalitySearchViewModel(repository, { catalogue }, boundary, source, stationSource)
            vm.setHistoryAvailable(true)
            vm.state.first { it.status != SearchStatus.Restoring }
            return vm
        }

        val search = reopen()
        val defaults = AppSettings(fuel = PreferredFuel.Diesel, mode = PreferredServiceMode.Served).searchDefaults()
        val restoredEmpty = search.state.value
        check(restoredEmpty.stations?.isEmpty() == true && restoredEmpty.savedAt != null)
        val beforeShortcut = checkNotNull(dao.read())
        search.updateDefaults(defaults.copy(defaultMunicipalityIstatCode = "015146"))
        check(search.state.value == restoredEmpty && requests == 0)
        search.useDefaultMunicipality()
        val preferred = search.state.value
        check(preferred.selected?.istatCode == "015146" && preferred.town == "Milano")
        check(preferred.fuel == restoredEmpty.fuel && preferred.mode == restoredEmpty.mode)
        check(preferred.savedAt == null && preferred.stations == null && preferred.canSearch)
        search.changeTown("Cas")
        check(!search.state.value.suggestions.isNullOrEmpty())
        search.useDefaultMunicipality()
        check(search.state.value == preferred.copy(fuel = SearchFuel.Diesel, mode = ServiceMode.Served))
        check(dao.read() == beforeShortcut && requests == 0)
        search.updateDefaults(defaults.copy(defaultMunicipalityIstatCode = "999999"))
        search.changeTown("")
        search.useDefaultMunicipality()
        check(search.defaultMunicipality.value == null && !search.state.value.canSearch)
        search.changeTown("castro")
        check(search.state.value.fuel == SearchFuel.Diesel && search.state.value.mode == ServiceMode.Served)
        check(search.state.value.suggestions.orEmpty().take(2).map { it.displayProvince } == listOf("BG", "LE"))
        search.selectMunicipality("075096")
        check(search.state.value.selected?.displayRegion == "Puglia")
        search.changeTown("Setteville")
        search.selectMunicipality("025075")
        check(search.state.value.canSearch && requests == 0)
        search.changeTown("ARESE")
        search.search()
        check(search.state.value.selected == null && !search.state.value.canSearch && requests == 0)
        search.selectMunicipality("015009")
        check(search.state.value.canSearch && search.state.value.suggestions == null && requests == 0)
        search.updateDefaults(AppSettings(fuel = PreferredFuel.Methane, mode = PreferredServiceMode.Self).searchDefaults())
        search.search()
        search.updateDefaults(defaults)
        val saved = search.state.first { it.savedAt != null }
        check(requestedFuel == "3-1" && saved.fuel == SearchFuel.Methane && saved.mode == ServiceMode.Self)
        check(saved.stations?.single()?.fuels?.single()?.price?.value == 2065L)
        val snapshotBeforeRetry = checkNotNull(dao.read())
        val deferred = MunicipalitySearchViewModel(repository, { catalogue }, loadBoundary, source)
        check(deferred.state.value.status == SearchStatus.Restoring)
        deferred.setHistoryAvailable(false)
        val blank = deferred.state.first { it.status != SearchStatus.Restoring }
        check(blank.status == SearchStatus.HistoryUnavailable && blank.stations == null && blank.savedAt == null)
        deferred.updateDefaults(defaults.copy(defaultMunicipalityIstatCode = "015146"))
        deferred.setHistoryAvailable(true)
        check(deferred.state.first { it.status != SearchStatus.Restoring } == saved)
        check(dao.read() == snapshotBeforeRetry && requests == 1)

        // Even a matching failed search must not recover a snapshot while reset status is unknown.
        var attempts = 0
        val unavailableSource = OspzMunicipalitySearch { _, _ ->
            attempts++
            OspzHttpResponse(503, "")
        }
        val blocked = MunicipalitySearchViewModel(repository, { catalogue }, loadBoundary, unavailableSource)
        blocked.setHistoryAvailable(false)
        blocked.state.first { it.status != SearchStatus.Restoring }
        blocked.changeTown("Arese")
        blocked.selectMunicipality("015009")
        blocked.changeFuel(SearchFuel.Methane)
        blocked.changeMode(ServiceMode.Self)
        check(blocked.state.value.stations == null && blocked.state.value.canSearch)
        blocked.search()
        val noFallback = blocked.state.first { it.status == SearchStatus.NetworkError }
        check(noFallback.stations == null && noFallback.savedAt == null && attempts == 1)
        blocked.setHistoryAvailable(true)
        check(blocked.state.value == noFallback)
        blocked.search()
        val recovered = blocked.state.first { it.status == SearchStatus.NetworkError }
        check(recovered.stations == saved.stations && recovered.savedAt == saved.savedAt && attempts == 2)
        check(dao.read() == snapshotBeforeRetry)

        search.openStation(checkNotNull(saved.stations).single())
        check(search.detail.value is StationDetailState.Local && detailRequests == 0)
        search.closeStation()

        response = OspzHttpResponse(503, "")
        val offline = reopen()
        offline.updateDefaults(defaults)
        check(requests == 1 && offline.state.value == saved)
        val selection = checkNotNull(offline.state.value.stations).single()
        offline.openStation(selection)
        val preview = offline.detail.value as StationDetailState.Local
        check(preview.station == selection && detailRequests == 0)
        offline.loadStationDetail(preview)
        offline.loadStationDetail(preview)
        check(offline.detail.value == StationDetailState.Loading(selection))
        val unavailable = offline.detail.filterIsInstance<StationDetailState.Failed>().first()
        check(unavailable.networkError && unavailable.station == selection)
        offline.loadStationDetail(preview)
        check(offline.detail.value === unavailable && detailRequests == 1)

        detailResponse = {
            OspzHttpResponse(200, """
                {"id":30892,"name":"Iper Station Arese","fuels":[
                  {"fuelId":1,"name":"Benzina","isSelf":true,"price":1.875,"validityDate":"2026-12-07T22:43:14Z"},
                  {"fuelId":3,"name":"Metano","isSelf":true,"price":2.065,"validityDate":"2026-12-07T06:58:36Z"}]}
            """.trimIndent())
        }
        offline.loadStationDetail(unavailable)
        check(offline.detail.value == StationDetailState.Loading(selection))
        val complete = offline.detail.filterIsInstance<StationDetailState.Ready>().first()
        check(complete.expanded && complete.searchStation == selection)
        check(complete.searchStation.fuels.single().fuelId == 3L)
        check(complete.station.fuels.first().validityDate == Instant.parse("2026-12-07T22:43:14Z"))
        check(complete.station.fuels.map { it.fuelId } == listOf(1L, 3L))
        check(complete.station.fuels.last().validityDate == Instant.parse("2026-12-07T06:58:36Z"))
        check(selection.location != null && complete.station.location == selection.location)
        offline.loadStationDetail(complete)
        check(offline.detail.value === complete && detailRequests == 2)

        offline.toggleStationOffers(complete)
        val collapsed = offline.detail.value as StationDetailState.Ready
        check(collapsed == complete.copy(expanded = false))
        offline.toggleStationOffers(complete)
        offline.loadStationDetail(collapsed)
        check(offline.detail.value === collapsed && detailRequests == 2)
        offline.toggleStationOffers(collapsed)
        check(offline.detail.value == complete && detailRequests == 2)
        check(offline.state.value == saved && dao.read() == snapshotBeforeRetry)
        offline.closeStation()
        check(offline.detail.value == null && reopen().state.value == saved)

        val started = CompletableDeferred<Unit>()
        val cancelled = CompletableDeferred<Unit>()
        detailResponse = {
            started.complete(Unit)
            try {
                awaitCancellation()
            } finally {
                cancelled.complete(Unit)
            }
        }
        offline.openStation(selection)
        val reopened = offline.detail.value as StationDetailState.Local
        offline.toggleStationOffers(complete)
        offline.loadStationDetail(preview)
        check(reopened.station == selection && offline.detail.value === reopened && detailRequests == 2)
        offline.loadStationDetail(reopened)
        started.await()
        offline.closeStation()
        cancelled.await()
        offline.loadStationDetail(reopened)
        check(offline.detail.value == null && detailRequests == 3)

        check(tryLaunchDirections {})
        check(!tryLaunchDirections { throw android.content.ActivityNotFoundException() })
        check(!tryLaunchDirections { throw SecurityException() })
        val zeroLocation = selection.copy(location = StationCoordinates(0.0, 0.0))
        check(zeroLocation.directionsLocation == null)
        detailResponse = {
            OspzHttpResponse(200, """{"id":30892,"location":{"lat":0,"lng":0},"fuels":[$offer]}""")
        }
        for ((row, expected) in listOf(selection to selection.location, zeroLocation to null)) {
            offline.openStation(row)
            offline.loadStationDetail(checkNotNull(offline.detail.value))
            val ready = offline.detail.filterIsInstance<StationDetailState.Ready>().first()
            check(ready.station.location == expected)
            offline.closeStation()
        }
        detailResponse = { OspzHttpResponse(200, local) }
        offline.openStation(zeroLocation)
        offline.loadStationDetail(checkNotNull(offline.detail.value))
        val located = offline.detail.filterIsInstance<StationDetailState.Ready>().first()
        check(located.station.directionsLocation == selection.location)
        offline.closeStation()
        check(offline.state.value == saved && dao.read() == snapshotBeforeRetry)

        offline.search()
        val failed = offline.state.first { it.status == SearchStatus.NetworkError }
        check(failed == saved.copy(status = SearchStatus.NetworkError))
        offline.updateDefaults(AppSettings().searchDefaults())
        check(offline.state.value == failed && requestedFuel == "3-1")

        offline.changeMode(ServiceMode.Served)
        response = OspzHttpResponse(200, "{")
        offline.search()
        val invalid = offline.state.first { it.status == SearchStatus.InvalidResponse }
        check(invalid.stations == null && invalid.savedAt == null)
        offline.updateDefaults(defaults)
        check(offline.state.value == invalid && requests == 3)
        offline.updateDefaults(AppSettings().searchDefaults())
        check(reopen().state.value == saved)

        response = OspzHttpResponse(200, """{"success":true,"results":[]}""")
        offline.search()
        val empty = offline.state.first { it.status == SearchStatus.Idle && it.savedAt != null }
        check(empty.stations?.isEmpty() == true && empty.mode == ServiceMode.Served)
        check(requestedFuel == "3-0")
        check(reopen().state.value == empty && requests == 4)

        offline.changeTown("Setteville")
        check(offline.state.value.fuel == SearchFuel.Petrol && offline.state.value.mode == ServiceMode.Both)
        offline.changeFuel(SearchFuel.Lpg)
        check(offline.state.value.mode == ServiceMode.Served)
        offline.updateDefaults(AppSettings().searchDefaults().copy(lpgMode = ServiceMode.Self))
        check(offline.state.value.mode == ServiceMode.Self)
        offline.changeMode(ServiceMode.Both)
        val changed = AppSettings().searchDefaults().copy(lpgMode = ServiceMode.Self, mode = ServiceMode.Self)
        offline.updateDefaults(changed)
        check(offline.state.value.mode == ServiceMode.Both && offline.state.value.modeEdited)
        offline.updateDefaults(AppSettings().searchDefaults())
        check(offline.state.value.mode == ServiceMode.Served && !offline.state.value.modeEdited)
        check(offline.state.value.fuel == SearchFuel.Lpg && offline.state.value.fuelEdited)
        offline.changeMode(ServiceMode.Both)
        offline.changeFuel(SearchFuel.Lpg)
        check(offline.state.value.mode == ServiceMode.Both)
        offline.changeFuel(SearchFuel.Methane)
        check(offline.state.value.mode == ServiceMode.Both)
        offline.changeFuel(SearchFuel.Lpg)
        offline.updateDefaults(defaults)
        check(offline.state.value.fuel == SearchFuel.Diesel && !offline.state.value.fuelEdited)
        check(offline.state.value.mode == ServiceMode.Served && !offline.state.value.modeEdited)
        offline.selectMunicipality("025075")
        val draft = offline.state.value
        check(draft.canSearch && draft.stations == null)
        offline.changeMode(ServiceMode.Self)
        offline.updateDefaults(defaults.copy(fuel = SearchFuel.Methane))
        check(offline.state.value == draft.copy(fuel = SearchFuel.Methane, mode = ServiceMode.Self, modeEdited = true))
        offline.updateDefaults(AppSettings().searchDefaults())
        check(offline.state.value == draft.copy(fuel = SearchFuel.Petrol, mode = ServiceMode.Both))
        check(reopen().state.value == empty && requests == 4)

        // The live and restored paths must use the installed asset, including its APK offset.
        offline.changeTown("Arese")
        offline.selectMunicipality("015009")
        offline.changeFuel(SearchFuel.Methane)
        offline.changeMode(ServiceMode.Self)
        val missing = """{"id":101,"fuels":[$offer]}"""
        val outside = """{"id":102,"location":{"lat":45.82927,"lng":13.331759},"fuels":[$offer]}"""
        response = success(local, missing, outside)
        offline.search()
        val mixed = offline.state.first { it.status == SearchStatus.Idle }
        val counts = MunicipalityExclusions(outside = 1, unavailable = 1)
        check(mixed.stations == saved.stations && mixed.exclusions == counts && mixed.savedAt != null)
        val snapshot = checkNotNull(dao.read())
        check(snapshot.stations.single().stationId == selection.id && snapshot.offers.size == 1)
        check(reopen().state.value == mixed.copy(exclusions = null))

        response = success(missing, outside)
        offline.search()
        val excluded = offline.state.first { it.status == SearchStatus.Idle }
        check(excluded.allExcluded && excluded.exclusions == counts && excluded.savedAt == null)
        check(dao.read() == snapshot)
        offline.changeMode(ServiceMode.Served)
        check(offline.state.value.stations == null && offline.state.value.exclusions == null)

        val broken = reopen { throw java.io.IOException() }
        check(broken.state.value.status == SearchStatus.BoundaryError && broken.state.value.stations == null)
        response = success(local)
        broken.search()
        val failure = broken.state.first { it.status != SearchStatus.Loading }
        check(failure.status == SearchStatus.BoundaryError && failure.stations == null && dao.read() == snapshot)

        val beforeRestore = requests
        val row = snapshot.stations.single()
        val storedOffer = snapshot.offers.single()
        val legacy = snapshot.copy(
            search = snapshot.search.copy(istatCode = null),
            stations = listOf(
                row,
                row.copy(stationId = 101, position = 1, latitude = 91.0),
                row.copy(stationId = 102, position = 2, latitude = 45.82927, longitude = 13.331759),
            ),
            offers = listOf(storedOffer, storedOffer.copy(stationId = 101), storedOffer.copy(stationId = 102)),
        )
        dao.replace(legacy)
        val restored = reopen()
        check(restored.state.value == mixed && dao.read() == legacy && requests == beforeRestore)
        response = OspzHttpResponse(503, "")
        restored.search()
        check(restored.state.first { it.status == SearchStatus.NetworkError } == mixed.copy(status = SearchStatus.NetworkError))
        check(dao.read() == legacy)
        val rejected = legacy.copy(stations = legacy.stations.drop(1), offers = legacy.offers.drop(1))
        dao.replace(rejected)
        val hidden = reopen().state.value
        check(hidden.allExcluded && hidden.exclusions == counts && hidden.savedAt == mixed.savedAt)
        check(dao.read() == rejected)
        for (criteria in listOf(
            snapshot.search.copy(istatCode = "000000"),
            LastSearch(17, "VI", "Nanto", 3, "1", 1000),
        )) {
            val unknown = snapshot.copy(search = criteria)
            dao.replace(unknown)
            val unresolved = reopen().state.value
            check(unresolved.status == SearchStatus.UnresolvedSnapshot && !unresolved.canSearch)
            check(unresolved.stations == null && dao.read() == unknown && requests == beforeRestore + 1)
        }
        // A new explicit search can still complete. A later successful settings read must not replace it.
        response = success(local)
        val fresh = MunicipalitySearchViewModel(repository, { catalogue }, loadBoundary, source)
        fresh.setHistoryAvailable(false)
        fresh.state.first { it.status != SearchStatus.Restoring }
        fresh.changeTown("Arese")
        fresh.selectMunicipality("015009")
        fresh.changeFuel(SearchFuel.Methane)
        fresh.changeMode(ServiceMode.Self)
        fresh.search()
        val live = fresh.state.first { it.status != SearchStatus.Loading }
        check(live.status == SearchStatus.Idle && live.savedAt != null && live.stations == saved.stations)
        fresh.setHistoryAvailable(true)
        check(fresh.state.value == live && requests == beforeRestore + 2)

        // Simulate overlapping rows using petrol offers from the MI fixture.
        val petrol = """{"fuelId":1,"name":"Benzina","isSelf":true,"price":1.875}"""
        val otherPrice = petrol.replace("1.875", "1.879")
        val served = otherPrice.replace("true", "false")
        response = success(
            local.replace(offer, "$petrol,$petrol"),
            """{"id":30892,"fuels":[$petrol,$otherPrice,$served]}""",
        )
        fresh.changeFuel(SearchFuel.Petrol)
        fresh.changeMode(ServiceMode.Both)
        fresh.search()
        val merged = fresh.state.first { it.status != SearchStatus.Loading }
        check(merged.status == SearchStatus.Idle && merged.savedAt != null)
        check(requestedFuel == "1-x" && requests == beforeRestore + 3)
        val station = checkNotNull(merged.stations).single()
        check(station.id == selection.id && station.location == selection.location)
        check(station.fuels.map { it.isSelf to it.price?.value } ==
            listOf(true to 1875L, true to 1879L, false to 1879L))
        val persisted = checkNotNull(dao.read())
        check(persisted.stations.single().stationId == station.id && persisted.offers.size == 3)
        check(reopen().state.value == merged && requests == beforeRestore + 3)
        dao.replace(snapshot)
    }
}
