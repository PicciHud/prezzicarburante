package com.dado.prezzicarburante.data.mimit

import java.io.IOException

internal class OspzStationDetail(
    private val getStation: suspend (Long) -> OspzHttpResponse = OspzHttpsTransport::getStation,
) {
    suspend fun load(id: Long): OspzStation {
        val response = getStation(id)
        if (response.status != 200) throw IOException("Station detail returned HTTP ${response.status}")
        val station = OspzJsonReader.readStation(response.body)
        require(station.id == id) { "Unexpected station in detail response" }
        return station
    }
}
