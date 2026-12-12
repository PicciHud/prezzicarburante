package com.dado.prezzicarburante.data.mimit

import com.dado.prezzicarburante.data.municipality.Municipality
import com.dado.prezzicarburante.data.nearby.SearchArea
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

internal class OspzMunicipalitySearch(private val transport: OspzTransport = OspzHttpsTransport) {
    suspend fun search(municipality: Municipality, fuelType: String): List<OspzStation> {
        val keys = municipality.requestTowns
        if (keys.size == 1) {
            val key = keys.single()
            return search(key.regionId, key.province, key.town, fuelType)
        }
        require(keys.size == 2)
        val responses = coroutineScope {
            keys.map { key -> async { search(key.regionId, key.province, key.town, fuelType) } }.awaitAll()
        }
        return mergeStationsById(responses.flatten())
    }

    suspend fun search(
        regionId: Int,
        province: String,
        town: String,
        fuelType: String,
    ): List<OspzStation> {
        require(province.isNotBlank() && town.isNotBlank()) { "Expected province and municipality" }
        return transport.searchArea(SearchArea(regionId, province), fuelType, town)
    }
}
