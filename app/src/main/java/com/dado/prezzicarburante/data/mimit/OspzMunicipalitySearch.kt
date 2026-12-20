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
            val rows = search(key.regionId, key.province, key.town, fuelType)
            // A single response can contain distinct prices for the same fuel and service.
            return rows.groupBy { it.id }.values.map { records ->
                val first = records.first()
                if (records.size == 1 && first.fuels.size <= 1) first else {
                    val offers = records.flatMapTo(linkedSetOf()) { it.fuels }
                    first.copy(fuels = offers.toList())
                }
            }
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
