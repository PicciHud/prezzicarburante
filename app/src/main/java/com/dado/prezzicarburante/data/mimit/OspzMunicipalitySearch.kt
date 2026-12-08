package com.dado.prezzicarburante.data.mimit

import java.io.IOException
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

internal data class OspzHttpResponse(val status: Int, val body: String)

internal fun interface OspzTransport {
    suspend fun postJson(url: String, body: String): OspzHttpResponse
}

internal class OspzMunicipalitySearch(private val transport: OspzTransport) {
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
            "https://carburanti.mise.gov.it/ospzApi/search/area",
            request.toString(),
        )
        if (response.status != 200) {
            throw IOException("Municipality search returned HTTP ${response.status}")
        }
        return OspzJsonReader.readArea(response.body)
    }
}
