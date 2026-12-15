package com.dado.prezzicarburante.data.cache

import com.dado.prezzicarburante.data.mimit.OspzHttpResponse
import com.dado.prezzicarburante.data.mimit.OspzMunicipalitySearch
import com.dado.prezzicarburante.data.municipality.MunicipalityBoundary
import com.dado.prezzicarburante.data.municipality.MunicipalityCatalogue
import com.dado.prezzicarburante.feature.search.MunicipalitySearchViewModel
import com.dado.prezzicarburante.feature.search.SearchFuel
import com.dado.prezzicarburante.feature.search.SearchStatus
import com.dado.prezzicarburante.feature.search.ServiceMode
import java.util.concurrent.ConcurrentLinkedQueue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

internal suspend fun verifyPairedSearch(
    dao: LastSearchDao,
    catalogue: MunicipalityCatalogue,
    loadBoundary: (String) -> MunicipalityBoundary,
) = withContext(Dispatchers.Main) {
    withTimeout(15_000) {
        val repository = LastSearchRepository(dao)
        fun response(vararg ids: Int, self: Boolean = true): OspzHttpResponse {
            val rows = ids.joinToString(",") { id ->
                // Interior chord midpoints from the two predecessor probes in MunicipalityBoundaryReaderCheck.
                val point = if (id == 103) """{"lat":45.426906171,"lng":11.587127846}"""
                    else """{"lat":45.436297396,"lng":11.608754487}"""
                """{"id":$id,"location":$point,"fuels":[{"fuelId":1,"name":"Benzina","isSelf":$self,"price":1.8}]}"""
            }
            return OspzHttpResponse(200, """{"success":true,"results":[$rows]}""")
        }
        val requests = ConcurrentLinkedQueue<String>()
        val firstTownAnswered = CompletableDeferred<Unit>()
        var firstResponse = response(101, 102)
        var secondResponse = OspzHttpResponse(503, "")
        val source = OspzMunicipalitySearch { _, body ->
            val query = Json.parseToJsonElement(body).jsonObject
            check(query.getValue("region").jsonPrimitive.content == "17")
            check(query.getValue("province").jsonPrimitive.content == "VI")
            check(query.getValue("fuelType").jsonPrimitive.content == "1-x")
            val town = query.getValue("town").jsonPrimitive.content
            requests.add(town)
            when (town) {
                "Castegnero" -> firstResponse.also { firstTownAnswered.complete(Unit) }
                "Nanto" -> {
                    firstTownAnswered.await()
                    secondResponse
                }
                else -> error("Unexpected predecessor: $town")
            }
        }
        suspend fun reopen(): MunicipalitySearchViewModel {
            val vm = MunicipalitySearchViewModel(repository, { catalogue }, loadBoundary, source)
            vm.setHistoryAvailable(true)
            vm.state.first { it.status != SearchStatus.Restoring }
            return vm
        }

        val vm = reopen()
        vm.changeTown("Castegnero Nanto")
        vm.selectMunicipality("024129")
        vm.changeFuel(SearchFuel.Petrol)
        vm.changeMode(ServiceMode.Both)
        check(requests.isEmpty() && vm.state.value.canSearch)
        val previous = dao.read()
        vm.search()
        val failed = vm.state.first { it.status == SearchStatus.NetworkError }
        check(requests.sorted() == listOf("Castegnero", "Nanto"))
        check(failed.stations == null && dao.read() == previous)

        requests.clear()
        secondResponse = response(102, 103, self = false)
        vm.search()
        val saved = vm.state.first { it.status == SearchStatus.Idle && it.savedAt != null }
        check(requests.sorted() == listOf("Castegnero", "Nanto"))
        val stations = checkNotNull(saved.stations)
        check(stations.map { it.id } == listOf(101L, 102L, 103L))
        check(stations.single { it.id == 102L }.fuels.map { it.isSelf } == listOf(true, false))
        val snapshot = checkNotNull(dao.read())
        check(snapshot.search.istatCode == "024129" && snapshot.search.town == "Castegnero Nanto")
        check(reopen().state.value == saved)

        firstResponse = OspzHttpResponse(200, "{")
        vm.search()
        val invalid = vm.state.first { it.status == SearchStatus.InvalidResponse }
        check(invalid == saved.copy(status = SearchStatus.InvalidResponse) && dao.read() == snapshot)

        firstResponse = response()
        vm.search()
        val oneEmpty = vm.state.first { it.status == SearchStatus.Idle }
        check(oneEmpty.stations?.map { it.id } == listOf(102L, 103L))
        secondResponse = response()
        vm.search()
        val bothEmpty = vm.state.first { it.status == SearchStatus.Idle }
        check(bothEmpty.stations?.isEmpty() == true && bothEmpty.savedAt != null)
        check(reopen().state.value == bothEmpty)
    }
}
