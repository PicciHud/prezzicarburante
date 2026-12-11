package com.dado.prezzicarburante.data.mimit

import com.dado.prezzicarburante.data.nearby.SearchArea
import java.io.IOException
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

internal data class OspzHttpResponse(val status: Int, val body: String)

internal fun interface OspzTransport {
    suspend fun postJson(url: String, body: String): OspzHttpResponse
}

internal suspend fun OspzTransport.searchArea(
    area: SearchArea,
    fuelType: String,
    town: String? = null,
): List<OspzStation> {
    require(area.regionId > 0 && fuelType.isNotBlank())
    val request = buildJsonObject {
        put("region", area.regionId)
        area.province?.let { put("province", it.trim()) }
        town?.let { put("town", it.trim()) }
        put("fuelType", fuelType.trim())
        put("priceOrder", "desc")
    }
    val response = postJson(OspzHttpsTransport.AREA_URL, request.toString())
    if (response.status != 200) throw IOException("Area search returned HTTP ${response.status}")
    return OspzJsonReader.readArea(response.body)
}
