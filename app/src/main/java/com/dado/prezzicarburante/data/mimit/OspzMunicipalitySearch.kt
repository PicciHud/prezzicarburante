package com.dado.prezzicarburante.data.mimit

import com.dado.prezzicarburante.data.municipality.Municipality
import java.io.IOException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

internal data class OspzHttpResponse(val status: Int, val body: String)

internal fun interface OspzTransport {
    suspend fun postJson(url: String, body: String): OspzHttpResponse
}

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
        val stations = linkedMapOf<Long, OspzStation>()
        for (station in responses.flatten()) {
            val existing = stations[station.id]
            stations[station.id] = if (existing == null) station else {
                val offers = (existing.fuels + station.fuels).distinctBy { it.fuelId to it.isSelf }
                existing.copy(fuels = offers)
            }
        }
        return stations.values.toList()
    }

    suspend fun search(
        regionId: Int,
        province: String,
        town: String,
        fuelType: String,
    ): List<OspzStation> {
        require(regionId > 0) { "Expected a positive region ID" }
        require(province.isNotBlank() && town.isNotBlank()) { "Expected province and municipality" }
        require(fuelType.isNotBlank()) { "Expected a source fuel filter" }

        val request = buildJsonObject {
            put("region", regionId)
            put("province", province.trim())
            put("town", town.trim())
            put("fuelType", fuelType.trim())
            put("priceOrder", "desc")
        }
        val response = transport.postJson(
            OspzHttpsTransport.AREA_URL,
            request.toString(),
        )
        if (response.status != 200) {
            throw IOException("Municipality search returned HTTP ${response.status}")
        }
        return OspzJsonReader.readArea(response.body)
    }
}
