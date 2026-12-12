package com.dado.prezzicarburante.data.mimit

import com.dado.prezzicarburante.feature.search.SearchFuel
import com.dado.prezzicarburante.feature.search.ServiceMode
import java.io.File
import java.io.IOException
import java.time.Instant
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

// The live check is opt-in. The default check replays the two recorded responses.
suspend fun main(args: Array<String>) {
    if (args.contentEquals(arrayOf("--live"))) {
        val stations = OspzMunicipalitySearch().search(19, "MI", "Arese", "1-x")
        println("Decoded HTTPS response for Arese: ${stations.size} stations.")
        return
    }
    require(args.size == 2) { "Expected paths to the municipality and station samples" }
    val areaBody = File(args[0]).readText()
    val stationBody = File(args[1]).readText()
    val expectedRequest = Json.parseToJsonElement(
        """{"region":19,"province":"MI","town":"Arese","fuelType":"1-x","priceOrder":"desc"}""",
    )
    val search = OspzMunicipalitySearch { url, body ->
        check(url == "https://carburanti.mise.gov.it/ospzApi/search/area")
        check(Json.parseToJsonElement(body) == expectedRequest)
        OspzHttpResponse(200, areaBody)
    }
    val area = search.search(19, "MI", "Arese", "1-x")
    val unavailable = OspzMunicipalitySearch { _, _ -> OspzHttpResponse(503, areaBody) }
    val failure = runCatching { unavailable.search(19, "MI", "Arese", "1-x") }.exceptionOrNull()
    check(failure is IOException)

    check(area.map { it.id }.toSet() == setOf(37165L, 12065L, 30892L))
    check(area.size == 3 && area.sumOf { it.fuels.size } == 12)
    val arese = area.single { it.id == 37165L }
    check(arese.location != null)
    check(arese.insertDate == Instant.parse("2026-12-08T11:11:55Z"))
    val self = arese.fuels.single { it.name == "Benzina" && it.isSelf == true }
    check(self.price?.value == 1895L && self.insertDate == null && self.validityDate == null)
    check(area.flatMap { it.fuels }.any { it.name == "HVO Future" })

    val selfOnly = SearchFuel.Petrol.matchingStations(area, ServiceMode.Self)
    val servedOnly = SearchFuel.Petrol.matchingStations(area, ServiceMode.Served)
    val both = SearchFuel.Petrol.matchingStations(area, ServiceMode.Both)
    check(selfOnly.map { it.id } == listOf(30892L, 12065L, 37165L))
    check(servedOnly.map { it.id } == listOf(12065L, 37165L))
    check(selfOnly.flatMap { it.fuels }.all { it.fuelId == 1L && it.isSelf == true })
    check(servedOnly.flatMap { it.fuels }.all { it.fuelId == 1L && it.isSelf == false })
    check(both.sumOf { it.fuels.size } == 5)
    check(SearchFuel.Methane.matchingStations(area, ServiceMode.Served).isEmpty())
    check(ServiceMode.Both.matches(null) && !ServiceMode.Self.matches(null) && !ServiceMode.Served.matches(null))
    check(SearchFuel.Diesel.queryCode(ServiceMode.Self) == "2-1")
    check(SearchFuel.Lpg.queryCode(ServiceMode.Served) == "4-0")
    check(SearchFuel.Methane.queryCode(ServiceMode.Both) == "3-x")

    val detailSource = OspzStationDetail { id ->
        check(id == 15350L)
        OspzHttpResponse(200, stationBody)
    }
    val detail = detailSource.load(15350L)
    val wrongStation = OspzStationDetail { OspzHttpResponse(200, stationBody) }
    check(runCatching { wrongStation.load(30892L) }.exceptionOrNull() is IllegalArgumentException)
    val missingStation = OspzStationDetail { OspzHttpResponse(404, "") }
    check(runCatching { missingStation.load(15350L) }.exceptionOrNull() is IOException)
    check(detail.id == 15350L && detail.location == null && detail.fuels.size == 4)
    val stationFields = Json.parseToJsonElement(stationBody).jsonObject
    for (invalidLocation in listOf("""{"lat":91,"lng":9}""", """{"lat":45}""", """{"lat":45,"lng":"?"}""")) {
        val sample = JsonObject(stationFields + ("location" to Json.parseToJsonElement(invalidLocation)))
        check(OspzJsonReader.readStation(sample.toString()) == detail)
    }
    val petrol = detail.fuels.single { it.name == "Benzina" && it.isSelf == false }
    check(petrol.price?.value == 1899L)
    check(petrol.insertDate == Instant.parse("2026-12-07T10:03:09Z"))
    check(petrol.validityDate == Instant.parse("2026-12-07T10:03:00Z"))

    check(OspzJsonReader.readArea("""{"success":true,"results":[]}""").isEmpty())
    check(runCatching { OspzJsonReader.readArea("""{"success":false,"results":[]}""") }.isFailure)
    val truncated = stationBody.trimEnd().dropLast(1)
    check(runCatching { OspzJsonReader.readStation(truncated) }.isFailure)
    val missingPrice = stationBody.replaceFirst("\"price\":1.899", "\"price\":null")
    check(OspzJsonReader.readStation(missingPrice).fuels.first().price == null)
    val excessPrecision = stationBody.replaceFirst("\"price\":1.899", "\"price\":1.8999")
    check(runCatching { OspzJsonReader.readStation(excessPrecision) }.isFailure)
    println("Verified municipality search (3 stations, 12 prices) and station detail (4 prices).")
}
