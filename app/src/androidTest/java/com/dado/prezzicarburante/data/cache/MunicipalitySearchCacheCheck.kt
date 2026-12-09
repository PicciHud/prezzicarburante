package com.dado.prezzicarburante.data.cache

import com.dado.prezzicarburante.data.mimit.OspzHttpResponse
import com.dado.prezzicarburante.data.mimit.OspzMunicipalitySearch
import com.dado.prezzicarburante.data.mimit.OspzStationDetail
import com.dado.prezzicarburante.feature.search.MunicipalitySearchViewModel
import com.dado.prezzicarburante.feature.search.SearchFuel
import com.dado.prezzicarburante.feature.search.SearchStatus
import com.dado.prezzicarburante.feature.search.ServiceMode
import com.dado.prezzicarburante.feature.search.StationDetailState
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

internal suspend fun verifySearchCache(dao: LastSearchDao) = withContext(Dispatchers.Main) {
    withTimeout(15_000) {
        val repository = LastSearchRepository(dao)
        var response = OspzHttpResponse(200, """
            {"success":true,"results":[{"id":30892,"name":"Iper Station Arese",
              "insertDate":"2026-12-07T23:43:14+01:00","location":{"lat":45.56176087890731,"lng":9.053292274475098},
              "fuels":[{"fuelId":3,"name":"Metano","isSelf":true,"price":2.065}]}]}
        """.trimIndent())
        var requests = 0
        val source = OspzMunicipalitySearch { _, _ ->
            requests++
            response
        }
        var detailResponse = OspzHttpResponse(503, "")
        val stationSource = OspzStationDetail { id ->
            check(id == 30892L)
            detailResponse
        }
        suspend fun reopen(): MunicipalitySearchViewModel {
            val vm = MunicipalitySearchViewModel(repository, source, stationSource)
            vm.state.first { it.status != SearchStatus.Restoring }
            return vm
        }

        val search = reopen()
        search.changeRegion(19)
        search.changeProvince("MI")
        search.changeTown("Arese")
        search.changeFuel(SearchFuel.Methane)
        search.changeMode(ServiceMode.Self)
        search.search()
        val saved = search.state.first { it.savedAt != null }
        check(saved.stations?.single()?.fuels?.single()?.price?.value == 2065L)

        response = OspzHttpResponse(503, "")
        val offline = reopen()
        check(requests == 1 && offline.state.value == saved)
        val selection = checkNotNull(offline.state.value.stations).single()
        offline.openStation(selection)
        check(offline.detail.value == StationDetailState.Loading(selection))
        val unavailable = offline.detail.filterIsInstance<StationDetailState.Failed>().first()
        check(unavailable.networkError && unavailable.station == selection)

        detailResponse = OspzHttpResponse(200, """
            {"id":30892,"name":"Iper Station Arese","fuels":[
              {"fuelId":1,"name":"Benzina","isSelf":true,"price":1.875,"validityDate":"2026-12-07T22:43:14Z"},
              {"fuelId":3,"name":"Metano","isSelf":true,"price":2.065,"validityDate":"2026-12-07T06:58:36Z"}]}
        """.trimIndent())
        offline.openStation(unavailable.station)
        check(offline.detail.value == StationDetailState.Loading(selection))
        val complete = offline.detail.filterIsInstance<StationDetailState.Ready>().first()
        check(complete.station.fuels.map { it.fuelId } == listOf(1L, 3L))
        check(complete.station.fuels.last().validityDate == Instant.parse("2026-12-07T06:58:36Z"))
        check(selection.location != null && complete.station.location == selection.location)
        offline.closeStation()
        check(offline.detail.value == null && reopen().state.value == saved)

        offline.search()
        val failed = offline.state.first { it.status == SearchStatus.NetworkError }
        check(failed == saved.copy(status = SearchStatus.NetworkError))

        offline.changeMode(ServiceMode.Served)
        response = OspzHttpResponse(200, "{")
        offline.search()
        val invalid = offline.state.first { it.status == SearchStatus.InvalidResponse }
        check(invalid.stations == null && invalid.savedAt == null)
        check(reopen().state.value == saved)

        response = OspzHttpResponse(200, """{"success":true,"results":[]}""")
        offline.search()
        val empty = offline.state.first { it.status == SearchStatus.Idle && it.savedAt != null }
        check(empty.stations?.isEmpty() == true && empty.mode == ServiceMode.Served)
        check(reopen().state.value == empty && requests == 4)
    }
}
