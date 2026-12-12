package com.dado.prezzicarburante.feature.search

import com.dado.prezzicarburante.R
import com.dado.prezzicarburante.data.mimit.OspzHttpResponse
import com.dado.prezzicarburante.data.mimit.OspzTransport
import com.dado.prezzicarburante.data.mimit.StationCoordinates
import com.dado.prezzicarburante.data.mimit.checkOspzBodySize
import com.dado.prezzicarburante.data.nearby.LocationSample
import com.dado.prezzicarburante.data.nearby.NearbyAreaSelector
import com.dado.prezzicarburante.data.nearby.SearchArea
import com.dado.prezzicarburante.data.nearby.SearchLocation
import com.dado.prezzicarburante.data.nearby.resolveLocation
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

internal object NearbySearchCheck {
    private const val areaUrl = "https://carburanti.mise.gov.it/ospzApi/search/area"
    private val emptyResponse = OspzHttpResponse(200, """{"success":true,"results":[]}""")

    @JvmStatic
    fun main(args: Array<String>) = runBlocking {
        val selector = File(args[0]).inputStream().use { NearbyAreaSelector.read(it) }
        val provinces = listOf("MI", "MB", "VA")
        val samples = provinces.associateWith { province ->
            OspzHttpResponse(200, File(args[1], "$province.json").readText())
        }
        val expectedRequests = provinces.map { province ->
            Json.parseToJsonElement("""{"region":19,"province":"$province","fuelType":"1-x","priceOrder":"desc"}""")
        }
        val centre = StationCoordinates(45.56176087890731, 9.053292274475098)
        for (failVarese in listOf(false, true)) {
            val requests = mutableListOf<Pair<String, JsonObject>>()
            val search = NearbySearch(selector) { url, body ->
                val request = Json.parseToJsonElement(body).jsonObject
                requests.add(url to request)
                val province = request.getValue("province").jsonPrimitive.content
                if (failVarese && province == "VA") OspzHttpResponse(503, "") else samples.getValue(province)
            }
            val result = search.search(centre, 5, SearchFuel.Petrol, ServiceMode.Both)
            check(requests.size == 3 && requests.all { it.first == areaUrl })
            check(requests.map { it.second }.toSet() == expectedRequests.toSet())
            val expectedIds = if (failVarese) areseMilanIds else areseMilanIds + areseVareseIds
            val ids = result.stations.map { it.station.id }
            check(ids.size == expectedIds.size && ids.toSet() == expectedIds)
            if (failVarese) {
                check(result.unavailableAreas == setOf(SearchArea(19, "VA")))
                check(result.coverageWarning == R.string.nearby_partial_coverage)
                println("Arese, VA unavailable: 34 IDs, partial coverage.")
            } else {
                check(result.unavailableAreas.isEmpty() && result.coverageWarning == null)
                println("Arese: 39 IDs, all three provinces responded.")
            }
        }
        verifySardinia(selector)
        verifyLocationRecovery(centre)
    }

    private suspend fun verifyLocationRecovery(centre: StationCoordinates) {
        val now = 300_000_000_000L
        val providers = listOf("fused", "network")
        val fresh = LocationSample(centre, now)
        val attempts = mutableListOf<String>()
        val recovered = resolveLocation(
            providers,
            current = { provider ->
                attempts.add(provider)
                fresh.takeIf { provider == "network" }
            },
            lastKnown = { error("Unexpected fallback after a current fix") },
            elapsedNanos = { now },
        )
        check(attempts == providers && recovered == SearchLocation(centre))

        suspend fun fallback(vararg ages: Long) = resolveLocation(
            providers.take(ages.size),
            current = { null },
            lastKnown = { LocationSample(centre, now - ages[providers.indexOf(it)]) },
            elapsedNanos = { now },
        )
        check(fallback(120_000_000_000L) == SearchLocation(centre, 120L))
        check(fallback(120_000_000_001L) == null)
        check(fallback(-1L) == null)
        check(fallback(90_000_000_000L, 15_000_000_000L) == SearchLocation(centre, 15L))
        check(fallback() == null)
        try {
            resolveLocation(
                providers,
                current = { throw CancellationException() },
                lastKnown = { error("Cancelled lookup used a saved location") },
                elapsedNanos = { now },
            )
            error("Location cancellation was swallowed")
        } catch (_: CancellationException) {
            // Leaving the foreground must cancel the entire lookup.
        }
        println("Location: alternate provider, two-minute cutoff, newest sample and cancellation checked.")
    }

    private suspend fun verifySardinia(selector: NearbyAreaSelector) {
        val elmas = StationCoordinates(39.26468829561399, 9.07204329352014)
        val expected = Json.parseToJsonElement("""{"region":10,"fuelType":"2-1","priceOrder":"desc"}""")
        suspend fun replay(reply: () -> OspzHttpResponse): NearbySearchResult {
            val requests = mutableListOf<Pair<String, JsonObject>>()
            val transport = OspzTransport { url, body ->
                requests.add(url to Json.parseToJsonElement(body).jsonObject)
                reply()
            }
            val result = NearbySearch(selector, transport).search(elmas, 50, SearchFuel.Diesel, ServiceMode.Self)
            check(requests.single() == (areaUrl to expected))
            return result
        }
        val empty = replay { emptyResponse }
        check(empty.stations.isEmpty() && empty.unavailableAreas.isEmpty() && empty.coverageWarning == null)
        val invalid = replay { OspzHttpResponse(200, """{"success":false}""") }
        val oversized = replay {
            checkOspzBodySize(4_194_305L)
            emptyResponse
        }
        for (result in listOf(invalid, oversized)) {
            check(result.stations.isEmpty() && result.unavailableAreas == setOf(SearchArea(10, null)))
            check(result.coverageWarning == R.string.nearby_sardinia_unavailable)
        }
        println("Sardinia: one regional request per search; empty, invalid and oversized responses checked.")
    }
}
