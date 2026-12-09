package com.dado.prezzicarburante.data.cache

import com.dado.prezzicarburante.data.mimit.OspzHttpResponse
import com.dado.prezzicarburante.data.mimit.OspzMunicipalitySearch
import com.dado.prezzicarburante.feature.search.MunicipalitySearchViewModel
import com.dado.prezzicarburante.feature.search.SearchFuel
import com.dado.prezzicarburante.feature.search.SearchStatus
import com.dado.prezzicarburante.feature.search.ServiceMode
import kotlinx.coroutines.Dispatchers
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
        suspend fun reopen(): MunicipalitySearchViewModel {
            val vm = MunicipalitySearchViewModel(repository, source)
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
