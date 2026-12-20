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
            return mergeSingleTownStations(search(key.regionId, key.province, key.town, fuelType))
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

/** Keep the first station record and deduplicate only fully identical offers, in encounter order. */
internal fun mergeSingleTownStations(rows: List<OspzStation>): List<OspzStation> {
    val firstById = linkedMapOf<Long, OspzStation>()
    val repeated = mutableMapOf<Long, MutableSet<OspzFuelPrice>>()
    for (row in rows) {
        val first = firstById.putIfAbsent(row.id, row) ?: continue
        repeated.getOrPut(row.id) { first.fuels.toCollection(linkedSetOf()) }.addAll(row.fuels)
    }
    return firstById.map { (id, first) ->
        val merged = repeated[id]
        val offers = first.fuels
        when {
            merged != null -> first.copy(fuels = merged.toList())
            offers.size <= 1 -> first
            offers.size == 2 && offers[0] != offers[1] -> first
            else -> first.copy(fuels = offers.distinct())
        }
    }
}
