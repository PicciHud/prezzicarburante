package com.dado.prezzicarburante.feature.search

import com.dado.prezzicarburante.R
import com.dado.prezzicarburante.data.mimit.OspzHttpResponse
import com.dado.prezzicarburante.data.mimit.OspzJsonReader
import com.dado.prezzicarburante.data.mimit.OspzTransport
import com.dado.prezzicarburante.data.mimit.StationCoordinates
import com.dado.prezzicarburante.data.mimit.checkOspzBodySize
import com.dado.prezzicarburante.data.nearby.LocationSample
import com.dado.prezzicarburante.data.nearby.NearbyAreaSelector
import com.dado.prezzicarburante.data.nearby.SearchArea
import com.dado.prezzicarburante.data.nearby.resolveLocation
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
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
            // Compare all offers, exact distances and tie order with one batch in request order.
            val batch = requests.flatMap { (_, request) ->
                val province = request.getValue("province").jsonPrimitive.content
                if (failVarese && province == "VA") emptyList()
                else OspzJsonReader.readArea(samples.getValue(province).body)
            }
            check(result.stations == filterNearbyStations(batch, centre, 5, SearchFuel.Petrol, ServiceMode.Both))
            if (failVarese) {
                check(result.outcome == NearbySearchOutcome.Partial && !result.canSave)
                check(result.unavailableAreas == setOf(SearchArea(19, "VA")))
                check(result.coverageWarning == R.string.nearby_partial_coverage)
                println("Arese, VA unavailable: 34 IDs, partial coverage.")
            } else {
                check(result.outcome == NearbySearchOutcome.Complete && result.canSave)
                check(result.unavailableAreas.isEmpty() && result.coverageWarning == null)
                println("Arese: 39 IDs, all three provinces responded.")
            }
        }
        verifyEmptyResults(selector, centre)
        verifySardinia(selector)
        withTimeout(5_000L) { verifyLocationUpdates(centre) }
    }

    private suspend fun verifyEmptyResults(selector: NearbyAreaSelector, centre: StationCoordinates) {
        suspend fun replay(successes: Int): NearbySearchResult {
            var requests = 0
            val search = NearbySearch(selector) { _, _ ->
                requests++
                if (requests <= successes) emptyResponse else OspzHttpResponse(503, "")
            }
            val result = search.search(centre, 5, SearchFuel.Petrol, ServiceMode.Both)
            check(requests == 3 && result.stations.isEmpty())
            check(result.successfulAreaCount == successes && result.unavailableAreas.size == 3 - successes)
            return result
        }

        val complete = replay(3)
        check(complete.outcome == NearbySearchOutcome.Complete && complete.canSave)
        check(complete.coverageWarning == null)
        val partial = replay(1)
        check(partial.outcome == NearbySearchOutcome.Partial && !partial.canSave)
        check(partial.coverageWarning == R.string.nearby_partial_coverage)
        val failed = replay(0)
        check(failed.outcome == NearbySearchOutcome.Failed && !failed.canSave)
        check(failed.coverageWarning == R.string.nearby_search_failed)

        var requests = 0
        val search = NearbySearch(selector) { _, _ ->
            requests++
            throw CancellationException()
        }
        val outside = search.search(StationCoordinates(0.0, 0.0), 50, SearchFuel.Petrol, ServiceMode.Both)
        check(requests == 0 && outside.unavailableAreas.isEmpty())
        check(outside.outcome == NearbySearchOutcome.Failed && !outside.canSave)
        check(outside.coverageWarning == R.string.nearby_search_failed)
        try {
            search.search(centre, 5, SearchFuel.Petrol, ServiceMode.Both)
            error("Area request cancellation was swallowed")
        } catch (_: CancellationException) {
            check(requests == 1)
        }
        println("Empty results: only complete coverage can be saved. No areas and cancellation checked.")
    }

    private suspend fun verifyLocationUpdates(centre: StationCoordinates) {
        val now = 300_000_000_000L
        val providers = listOf("fused", "network")
        val fresh = LocationSample(centre, now)
        val requestedAt = now - 1_000_000L
        val previous = LocationSample(centre, requestedAt - 1L)

        for (winner in providers) {
            val otherStarted = CompletableDeferred<Unit>()
            var otherCancelled = false
            val result = resolveLocation(
                providers,
                requestedAt,
                updates = { provider ->
                    flow {
                        if (provider == winner) {
                            otherStarted.await()
                            emit(previous)
                            emit(fresh)
                        } else {
                            otherStarted.complete(Unit)
                            try {
                                awaitCancellation()
                            } finally {
                                otherCancelled = true
                            }
                        }
                    }
                },
                elapsedNanos = { now },
            )
            check(result == fresh && otherCancelled)
        }

        val recovered = resolveLocation(
            providers,
            requestedAt,
            updates = { provider -> if (provider == "network") flowOf(fresh) else emptyFlow() },
            elapsedNanos = { now },
        )
        check(recovered == fresh)

        suspend fun lookup(vararg ages: Long) = resolveLocation(
            providers.take(ages.size),
            requestedAt,
            updates = { flowOf(LocationSample(centre, now - ages[providers.indexOf(it)])) },
            elapsedNanos = { now },
        )
        check(lookup(1_000_000L) == LocationSample(centre, requestedAt))
        check(lookup(1_000_001L) == null)
        check(lookup(-1L) == null)
        check(lookup(90_000_000_000L, 45_000_000_000L) == null)
        check(lookup(30_000_000_000L) == null)
        check(lookup(120_000_000_000L) == null)
        check(lookup() == null)

        val repeated = resolveLocation(
            providers,
            now + 1L,
            updates = { flowOf(fresh) },
            elapsedNanos = { now + 2L },
        )
        check(repeated == null)

        try {
            resolveLocation(
                providers,
                requestedAt,
                updates = { flow { throw CancellationException() } },
                elapsedNanos = { now },
            )
            error("Location cancellation was swallowed")
        } catch (_: CancellationException) {
            // Expected when the lookup leaves the foreground.
        }
        println("Location: new fix per lookup, parallel providers and cancellation checked.")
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
        check(empty.outcome == NearbySearchOutcome.Complete && empty.canSave)
        check(empty.stations.isEmpty() && empty.unavailableAreas.isEmpty() && empty.coverageWarning == null)
        val invalid = replay { OspzHttpResponse(200, """{"success":false}""") }
        val oversized = replay {
            checkOspzBodySize(4_194_305L)
            emptyResponse
        }
        for (result in listOf(invalid, oversized)) {
            check(result.outcome == NearbySearchOutcome.Failed && !result.canSave)
            check(result.stations.isEmpty() && result.unavailableAreas == setOf(SearchArea(10, null)))
            check(result.coverageWarning == R.string.nearby_sardinia_unavailable)
        }
        println("Sardinia: one regional request per search; empty, invalid and oversized responses checked.")
    }
}
