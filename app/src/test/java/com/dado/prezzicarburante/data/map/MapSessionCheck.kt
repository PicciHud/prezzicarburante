package com.dado.prezzicarburante.data.map

import java.io.File
import java.io.IOException
import kotlin.reflect.KClass
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Call
import okhttp3.Callback
import okhttp3.EventListener
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.asResponseBody
import okio.Buffer
import okio.ForwardingSource
import okio.Timeout
import okio.buffer
import org.maplibre.android.tile.TileOperation

object MapSessionCheck {
    private const val BASE = "https://tiles.openfreemap.org/planet"
    private const val FIRST = "$BASE/20261122_124456_pt"
    private const val SECOND = "$BASE/20261123_000000_pt"

    @JvmStatic
    fun main(args: Array<String>) {
        val styles = File(args.single())
        runBlocking {
            withTimeout(5_000) {
                checkPrivacyFailures()
                checkMetadataFailures()
                checkCancellation()
                checkConnectivity()
                checkTileRecovery()
                checkStyleSwitch(styles)
                checkRendererTeardown()
            }
        }
        println("Offline map session checks passed for privacy, metadata, cancellation, connectivity, tile recovery and both bundled styles.")
    }

    private suspend fun denied(action: suspend () -> Unit) {
        try {
            action()
        } catch (_: IOException) {
            return
        }
        error("Unexpected map session or resource accepted")
    }

    private suspend fun checkPrivacyFailures() {
        val declined = Trial()
        denied { declined.open(accepted = false) }
        check(declined.sdk.steps.isEmpty() && declined.factories == 0)
        for (failure in listOf("init", "http", "regions", "zero", "journal")) {
            val trial = Trial(MapPrivacyCheck.FakeSdk(failAt = failure))
            denied { trial.open() }
            check(trial.factories == 0 && trial.sent == 0)
        }
        for (pass in 1..3) {
            val trial = Trial(MapPrivacyCheck.FakeSdk(failStorageOn = pass))
            denied { trial.open() }
            check(trial.factories == 0 && trial.sent == 0)
        }
    }

    private fun metadata(prefix: String) =
        """{"tilejson":"3.0.0","tiles":["$prefix/{z}/{x}/{y}.pbf"],"minzoom":1,"maxzoom":3}""".encodeToByteArray()

    private suspend fun checkMetadataFailures() {
        val trial = Trial()
        for (payload in listOf(
            byteArrayOf(123),
            metadata("https://other.invalid/planet/20261122_124456_pt"),
            metadata("$FIRST/.."),
            ByteArray(MapResourceKind.TileJson.maxBytes + 1),
        )) {
            trial.payload = payload
            denied { trial.open() }
        }
        trial.payload = metadata(FIRST)
        trial.status = 302
        denied { trial.open() }
        check(trial.sent == 5 && trial.factories == 5 && trial.renderers == 0)
        trial.status = 200
        trial.open()
        check(trial.sent == 6 && trial.renderers == 1)
    }

    private suspend fun checkCancellation() = coroutineScope {
        val stalled = Trial(MapPrivacyCheck.FakeSdk(failAt = "stall"))
        val preparing = async { stalled.open() }
        stalled.sdk.started.await()
        preparing.cancelAndJoin()
        check(preparing.isCancelled && stalled.factories == 0)

        val trial = Trial()
        val pending = CompletableDeferred<OfflineCall>()
        trial.holdMetadata = pending
        val opening = async { trial.open() }
        val call = pending.await()
        opening.cancelAndJoin()
        check(opening.isCancelled && call.isCanceled())
        // Simulate an already received reply delivered after the caller cancelled.
        call.deliverAfterCancellation()
        check(trial.sent == 1 && trial.renderers == 0)
    }

    private suspend fun checkConnectivity() = coroutineScope {
        // The fallback must check the network again on every tap, including during handover.
        val unavailable = MapConnectivity<Int>(
            this, onNetworkChange = { error("Retired callback") }, show = { error("Unexpected banner") },
        )
        check(!unavailable.register { throw IllegalStateException("Registration unavailable") })
        unavailable.available(1)
        unavailable.capabilities(1, internet = true, validated = true)
        var active: Int? = null
        check(readMapNetwork({ active }) { error("No network") } == MapNetworkWarning.Offline)
        active = 1
        check(readMapNetwork({ active }) { throw SecurityException() } == MapNetworkWarning.Unvalidated)
        check(readMapNetwork({ active }) { false } == MapNetworkWarning.Unvalidated)
        check(readMapNetwork({ active }) { active = 2; true } == MapNetworkWarning.Unvalidated)
        check(readMapNetwork({ active }) { it == 2 } == null)

        // Release each grace period explicitly without relying on wall-clock timing.
        val timers = Channel<CompletableDeferred<Unit>>(Channel.UNLIMITED)
        val events = Channel<MapNetworkWarning?>(Channel.UNLIMITED)
        val initialStates = mutableListOf<MapNetworkWarning?>()
        val online = MapConnectivity<Int>(
            this, onNetworkChange = { initialStates.add(it) }, show = { error("Unexpected banner") },
        )
        online.available(1)
        check(initialStates.isEmpty())
        repeat(2) { online.capabilities(1, internet = true, validated = true) }
        check(initialStates.size == 1 && initialStates.single() == null)
        online.available(2)
        online.lost(1)
        online.capabilities(1, internet = true, validated = true)
        check(initialStates.last() == MapNetworkWarning.Unvalidated)
        online.capabilities(2, internet = true, validated = true)
        check(initialStates == listOf(null, MapNetworkWarning.Unvalidated, null))
        online.close()

        val overrides = mutableListOf<Boolean?>()
        val network = MapNetworkOverride { overrides.add(it) }
        val state = MapConnectivity<Int>(
            this,
            onNetworkChange = network::update,
            waitForHandover = {
                val timer = CompletableDeferred<Unit>()
                timers.send(timer)
                timer.await()
            },
            show = { events.trySend(it).getOrThrow() },
        )
        state.initiallyOffline()
        check(overrides == listOf(false))
        val initial = timers.receive()
        check(events.tryReceive().isFailure)
        initial.complete(Unit)
        check(events.receive() == MapNetworkWarning.Offline)

        state.available(1)
        state.capabilities(1, internet = true, validated = false)
        state.capabilities(1, internet = true, validated = false)
        timers.receive().complete(Unit)
        check(events.receive() == MapNetworkWarning.Unvalidated)
        check(overrides == listOf(false))
        state.capabilities(1, internet = true, validated = true)
        state.capabilities(1, internet = true, validated = true)
        check(overrides == listOf(false, null))
        check(events.receive() == null)

        // A brief outage and a late loss from the old network must not show a warning.
        state.lost(1)
        val brief = timers.receive()
        state.available(2)
        state.capabilities(2, internet = true, validated = true)
        brief.complete(Unit)
        check(events.receive() == null)
        state.lost(1)
        state.capabilities(1, internet = false, validated = false)
        yield()
        check(events.tryReceive().isFailure && timers.tryReceive().isFailure)
        check(overrides == listOf(false, null, false, null))
        overrides.clear()
        state.capabilities(2, internet = false, validated = true)
        timers.receive().complete(Unit)
        check(events.receive() == MapNetworkWarning.Unvalidated)

        // Unvalidated Internet by itself does not force the SDK offline.
        check(overrides.isEmpty())
        state.lost(2)
        timers.receive().complete(Unit)
        check(events.receive() == MapNetworkWarning.Offline)
        state.available(3)
        state.capabilities(3, internet = true, validated = true)
        check(events.receive() == null)
        state.lost(3)
        val closing = timers.receive()
        state.close()
        // The request owner restores automatic detection after blocking HTTP.
        check(overrides == listOf(false, null, false))
        network.restore()
        network.restore()
        closing.complete(Unit)
        state.available(4)
        state.capabilities(4, internet = true, validated = true)
        state.initiallyOffline()
        yield()
        check(events.tryReceive().isFailure && timers.tryReceive().isFailure)
        check(overrides == listOf(false, null, false, null))

        // If the SDK throws during validation, teardown can still restore it.
        overrides.clear()
        val failing = MapNetworkOverride {
            overrides.add(it)
            if (overrides.size == 2) throw IllegalStateException()
        }
        failing.update(MapNetworkWarning.Offline)
        failing.update(MapNetworkWarning.Unvalidated)
        failing.update(MapNetworkWarning.Offline)
        failing.update(null)
        failing.restore()
        failing.restore()
        check(overrides == listOf(false, null, null))
    }

    private fun checkTileRecovery() {
        val recovery = MapRecovery()
        val first = MapTileKey("openmaptiles", 0, 0, 2, 0, 2)
        val second = first.copy(x = 1)
        val relief = first.copy(source = "ne2_shaded")
        fun deadline() = recovery.deadline { true }
        fun complete(key: MapTileKey) {
            recovery.observe(key, TileOperation.LoadFromNetwork, 20_000)
            recovery.observe(key, TileOperation.EndParse, 20_001)
        }

        check(first.matchesZoom(2.9, 0, 14))
        check(!first.matchesZoom(3.0, 0, 14))
        check(!first.matchesZoom(2.0, 3, 14))
        check(first.copy(overscaledZ = 4).matchesZoom(4.5, 0, 2))
        check(relief.matchesZoom(1.0, 0, 14))
        check(!relief.copy(z = 6).matchesZoom(7.0, 0, 14))

        recovery.observe(first, TileOperation.RequestedFromCache, 0)
        check(deadline() == null)
        recovery.observe(first, TileOperation.RequestedFromNetwork, 0)
        check(deadline() == 10_000L)
        recovery.observe(first, TileOperation.Cancelled, 100)
        check(deadline() == null)

        recovery.observe(first, TileOperation.RequestedFromNetwork, 110)
        recovery.observe(first, TileOperation.LoadFromNetwork, 120)
        recovery.observe(first, TileOperation.EndParse, 130)
        check(!recovery.tracking)

        recovery.observe(first, TileOperation.Error, 200)
        recovery.observe(first, TileOperation.Error, 500)
        recovery.observe(first, TileOperation.RequestedFromNetwork, 600)
        recovery.observe(first, TileOperation.EndParse, 700)
        recovery.observe(second, TileOperation.Error, 900)
        complete(relief)
        complete(first.copy(wrap = 1))
        recovery.idle()
        check(deadline() == 1_700L)
        check(recovery.deadline { it == relief } == null)
        check(recovery.deadline { it == second } == 2_400L)

        complete(first)
        check(deadline() == 1_700L)
        recovery.idle()
        check(deadline() == 2_400L)
        recovery.observe(second, TileOperation.LoadFromCache, 21_000)
        recovery.idle()
        check(deadline() != null)
        recovery.observe(second, TileOperation.EndParse, 21_001)
        recovery.idle()
        check(deadline() == null)

        recovery.observe(first, TileOperation.RequestedFromNetwork, 30_000)
        recovery.observe(first, TileOperation.Error, 30_100)
        check(deadline() == 31_600L)
        recovery.clear()
        check(deadline() == null)
    }

    private suspend fun checkStyleSwitch(styles: File) {
        fun style(style: MapStyle, source: MapTileSource): JsonObject {
            val bytes = styles.resolve(style.fileName).readBytes()
            val document = reviewedMapStyle(style, bytes)
            check(runCatching { reviewedMapStyle(style, bytes + 32.toByte()) }.isFailure)
            val rendered = Json.parseToJsonElement(renderMapStyle(document, source)).jsonObject
            check(rendered - "sources" == document - "sources")
            val sources = rendered.getValue("sources").jsonObject
            check(sources - "openmaptiles" == document.getValue("sources").jsonObject - "openmaptiles")
            val vector = sources.getValue("openmaptiles").jsonObject
            check(vector.keys == setOf("type", "tiles", "minzoom", "maxzoom"))
            check(vector.getValue("type").jsonPrimitive.content == "vector")
            check(vector.getValue("tiles").jsonArray.single().jsonPrimitive.content == source.template)
            check(vector.getValue("minzoom").jsonPrimitive.content == "1")
            check(vector.getValue("maxzoom").jsonPrimitive.content == "3")
            return rendered
        }
        val trial = Trial()
        val first = trial.open()
        val light = style(MapStyle.Liberty, first.source)
        val raster = light.getValue("sources").jsonObject.getValue("ne2_shaded").jsonObject
            .getValue("tiles").jsonArray.single().jsonPrimitive.content
        fun expand(template: String) = template.replace("{z}", "2").replace("{x}", "1").replace("{y}", "1")
        val glyphTemplate = light.getValue("glyphs").jsonPrimitive.content
        fun glyphs(face: String) = glyphTemplate
            .replace("{fontstack}", "Noto%20Sans%20$face").replace("{range}", "0-255")

        check(first.options === trial.sdk && trial.sent == 1 && trial.renderers == 1)
        check(first.source.template == "$FIRST/{z}/{x}/{y}.pbf")
        first.fetch(expand(first.source.template))
        first.fetch(expand(raster))
        first.fetch(glyphs("Bold"))
        first.fetch(light.getValue("sprite").jsonPrimitive.content + ".json")

        trial.payload = metadata(SECOND)
        val second = trial.open(MapStyle.Dark)
        val dark = style(MapStyle.Dark, second.source)
        check(glyphTemplate == dark.getValue("glyphs").jsonPrimitive.content)
        check(trial.sdk.steps.count { it == "init" } == 1)
        check(trial.sdk.steps.count { it == "journal" } == 2)
        check(second.source.template == "$SECOND/{z}/{x}/{y}.pbf")
        second.fetch(expand(second.source.template))
        second.fetch(dark.getValue("sprite").jsonPrimitive.content + "@2x.png")
        second.fetch(glyphs("Regular"))
        val sent = trial.sent
        check(sent == 9) // Two metadata requests and seven rendering resources.
        denied { second.fetch(expand(first.source.template)) }
        denied { first.fetch(expand(second.source.template)) }
        denied { second.fetch(expand(raster)) }
        denied { second.fetch(glyphs("Italic")) }
        denied { second.fetch(glyphs("Regular").replace("0-255.pbf", "font.ttf")) }
        denied { second.fetch("$SECOND/0/0/0.pbf") }
        denied { second.fetch("$SECOND/4/0/0.pbf") }
        denied { second.fetch(BASE) }
        denied { trial.open(accepted = false) }
        check(trial.sent == sent && trial.renderers == 2)
    }

    private suspend fun checkRendererTeardown() {
        val trial = Trial()
        val session = trial.open()
        val request = Request.Builder().url("$FIRST/2/1/1.pbf").build()
        var tiles = 0
        var responses = 0
        var failures = 0
        val callback = object : Callback {
            override fun onFailure(call: Call, e: IOException) { failures++ }
            override fun onResponse(call: Call, response: Response) {
                response.use { check(it.body.bytes().contentEquals(MapHttpClientCheck.layer)) }
                responses++
            }
        }
        val calls = MapRenderCalls(session.resources) { tiles++ }
        calls.newCall(request).enqueue(callback)
        check(tiles == 1 && responses == 1)
        val queued = calls.newCall(request)
        val pending = CompletableDeferred<OfflineCall>()
        trial.holdResource = pending
        calls.newCall(request).enqueue(callback)
        val inFlight = pending.await()
        calls.close()
        calls.close()
        check(inFlight.isCanceled())
        // The replacement shares the validated session, never its predecessor's pending calls.
        var replacementTiles = 0
        trial.holdResource = null
        val replacement = MapRenderCalls(session.resources) { replacementTiles++ }
        inFlight.deliverAfterCancellation()
        check(replacementTiles == 0)
        denied { queued.enqueue(callback) }
        denied { calls.newCall(request) }
        check(tiles == 1 && responses == 1 && failures == 1 && trial.sent == 3)
        replacement.newCall(request).enqueue(callback)
        check(replacementTiles == 1 && tiles == 1 && responses == 2 && trial.sent == 4)
        replacement.close()
    }

    private fun MapHttpSession<*>.fetch(url: String) {
        val request = Request.Builder().url(url).header("User-Agent", "SDK").build()
        resources.newCall(request).execute().use { check(it.body.bytes().isNotEmpty()) }
    }

    private class Trial(val sdk: MapPrivacyCheck.FakeSdk = MapPrivacyCheck.FakeSdk()) {
        private val guard = MapPrivacyGuard()
        var payload = metadata(FIRST)
        var status = 200
        var sent = 0
        var factories = 0
        var renderers = 0
        var holdMetadata: CompletableDeferred<OfflineCall>? = null
        var holdResource: CompletableDeferred<OfflineCall>? = null

        suspend fun open(style: MapStyle = MapStyle.Liberty, accepted: Boolean = true) = startMapSession(
            style, accepted,
            preparePrivacy = { if (guard.prepare(it, sdk)) sdk else null },
            clientFor = { policy ->
                check(sdk.steps.last() == "journal")
                factories++
                if (policy != null) renderers++
                Call.Factory { request ->
                    OfflineCall(request, if (policy == null) holdMetadata else holdResource) {
                        mapExchange(policy, request, ::respond)
                    }
                }
            },
        )

        private fun respond(request: Request): Response {
            sent++
            check(request.header("User-Agent") == "PrezziCarburante-MapPreview")
            val path = request.url.encodedPath
            val fixtures = MapHttpClientCheck
            val (kind, bytes) = when {
                request.url.toString() == BASE -> MapResourceKind.TileJson to payload
                path.startsWith("/planet/") -> MapResourceKind.VectorTile to fixtures.layer
                path.startsWith("/fonts/") -> MapResourceKind.Glyphs to byteArrayOf(10, 3, 10, 1, 65)
                path.startsWith("/natural_earth/") -> MapResourceKind.RasterTile to fixtures.png
                path.endsWith(".json") -> MapResourceKind.SpriteJson to fixtures.INDEX.encodeToByteArray()
                path.endsWith(".png") -> MapResourceKind.SpritePng to fixtures.png
                else -> error("Unexpected transport destination")
            }
            return fixtures.reply(request, kind, bytes, status).apply {
                if (status == 302) header("Location", "https://other.invalid/planet")
            }.build()
        }
    }

    // No HTTP client or sockets. Hold only the callback for the cancellation race.
    private class OfflineCall(
        private val request: Request,
        private val pending: CompletableDeferred<OfflineCall>?,
        private val exchange: () -> Response,
    ) : Call {
        private var cancelled = false
        private var executed = false
        private lateinit var callback: Callback
        private lateinit var response: Response

        override fun request() = request
        override fun isExecuted() = executed
        override fun isCanceled() = cancelled
        override fun cancel() { cancelled = true }
        override fun timeout() = Timeout.NONE

        override fun execute(): Response {
            check(!executed && !cancelled)
            executed = true
            return exchange()
        }

        override fun enqueue(responseCallback: Callback) {
            callback = responseCallback
            response = try {
                execute()
            } catch (failure: IOException) {
                callback.onFailure(this, failure)
                return
            }
            if (pending == null) callback.onResponse(this, response) else check(pending.complete(this))
        }

        fun deliverAfterCancellation() {
            check(cancelled)
            val unread = object : ForwardingSource(response.body.source()) {
                override fun read(sink: Buffer, byteCount: Long): Long = error("Cancelled response was read")
            }.buffer()
            val body = unread.asResponseBody(response.body.contentType())
            callback.onResponse(this, response.newBuilder().body(body).build())
            check(!unread.isOpen)
        }

        override fun clone(): Call = error("Unexpected clone")
        override fun addEventListener(eventListener: EventListener) {
            error("Unexpected listener")
        }
        override fun <T : Any> tag(type: KClass<T>): T? = null
        override fun <T> tag(type: Class<out T>): T? = null
        override fun <T : Any> tag(type: KClass<T>, computeIfAbsent: () -> T): T = error("Unexpected tag")
        override fun <T : Any> tag(type: Class<T>, computeIfAbsent: () -> T): T = error("Unexpected tag")
    }
}
