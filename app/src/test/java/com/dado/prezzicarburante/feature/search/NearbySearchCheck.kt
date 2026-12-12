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
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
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
        withTimeout(5_000L) { verifyLocationRecovery(centre) }
    }

    private suspend fun verifyLocationRecovery(centre: StationCoordinates) {
        val now = 300_000_000_000L
        val providers = listOf("fused", "network")
        val fresh = LocationSample(centre, now)
        val immediate = resolveLocation(
            providers,
            current = { error("A fix younger than 30 seconds must skip acquisition") },
            lastKnown = { provider ->
                val age = if (provider == "network") 29_999_999_999L else 60_000_000_000L
                LocationSample(centre, now - age)
            },
            elapsedNanos = { now },
        )
        check(immediate == SearchLocation(centre))

        for (winner in providers) {
            val otherStarted = CompletableDeferred<Unit>()
            var otherCancelled = false
            val result = resolveLocation(
                providers,
                current = { provider ->
                    if (provider == winner) {
                        otherStarted.await()
                        fresh
                    } else {
                        otherStarted.complete(Unit)
                        try {
                            awaitCancellation()
                        } finally {
                            otherCancelled = true
                        }
                    }
                },
                lastKnown = { LocationSample(centre, now - 30_000_000_000L) },
                elapsedNanos = { now },
            )
            check(result == SearchLocation(centre) && otherCancelled)
        }

        val recovered = resolveLocation(
            providers,
            current = { provider -> fresh.takeIf { provider == "network" } },
            lastKnown = { null },
            elapsedNanos = { now },
        )
        check(recovered == SearchLocation(centre))

        suspend fun fallback(vararg ages: Long) = resolveLocation(
            providers.take(ages.size),
            current = { null },
            lastKnown = { LocationSample(centre, now - ages[providers.indexOf(it)]) },
            elapsedNanos = { now },
        )
        check(fallback(120_000_000_000L) == SearchLocation(centre, 120L))
        check(fallback(120_000_000_001L) == null)
        check(fallback(-1L) == null)
        check(fallback(90_000_000_000L, 45_000_000_000L) == SearchLocation(centre, 45L))
        check(fallback(30_000_000_000L) == SearchLocation(centre, 30L))
        check(fallback() == null)

        var clock = now
        val expired = resolveLocation(
            listOf("network"),
            current = {
                clock += 2_000_000_000L
                null
            },
            lastKnown = { LocationSample(centre, now - 119_000_000_000L) },
            elapsedNanos = { clock },
        )
        check(expired == null)

        var known = LocationSample(centre, now - 85_000_000_000L)
        val refreshed = resolveLocation(
            listOf("fused"),
            current = {
                known = LocationSample(centre, now - 40_000_000_000L)
                null
            },
            lastKnown = { known },
            elapsedNanos = { now },
        )
        check(refreshed == SearchLocation(centre, 40L))

        var reads = 0
        try {
            resolveLocation(
                providers,
                current = { throw CancellationException() },
                lastKnown = {
                    reads++
                    null
                },
                elapsedNanos = { now },
            )
            error("Location cancellation was swallowed")
        } catch (_: CancellationException) {
            check(reads == providers.size) { "Cancelled lookup tried the fallback" }
        }
        println("Location: fast path under 30 s, parallel providers, cancellation and 120 s fallback checked.")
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
