package com.dado.prezzicarburante.data.map

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.Base64
import java.util.zip.GZIPOutputStream
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.asResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import okio.GzipSource
import okio.buffer

object MapHttpClientCheck {
    private const val BASE = "https://tiles.openfreemap.org"
    private const val VECTOR = "$BASE/planet/20261122_124456_pt"
    private const val TILE = "$VECTOR/0/0/0.pbf"
    private const val TEMPLATE = "$VECTOR/{z}/{x}/{y}.pbf"
    private const val METADATA = """{"tilejson":"3.0.0","tiles":["$TEMPLATE"],"minzoom":0,"maxzoom":14}"""
    private const val SPRITE = "$BASE/sprites/ofm_f384/ofm"
    internal const val INDEX = """{"icon":{"x":0,"y":0,"width":1,"height":1,"pixelRatio":1}}"""
    internal val layer = byteArrayOf(0x1a, 5, 0x0a, 1, 65, 0x78, 2)
    internal val png = Base64.getDecoder().decode(
        "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAAC0lEQVR4nGNgAAIAAAUAAXpeqz8AAAAASUVORK5CYII="
    )
    private val metadata = Request.Builder().url(MapResourcePolicy.TILE_JSON_URL).build()
    private val tile = Request.Builder().url(TILE).build()

    @JvmStatic
    fun main(args: Array<String>) {
        val source = checkMetadata()
        checkRequests(source.policy)
        checkResponses(source.policy)
        checkLimits()
        checkResources(source.policy)
        println("Offline map HTTP checks passed for requests, metadata, response limits and resource formats.")
    }

    private fun rejected(label: String, action: () -> Unit) {
        try {
            action()
        } catch (_: IOException) {
            return
        }
        error("Expected rejection of $label")
    }

    internal fun reply(
        request: Request,
        kind: MapResourceKind,
        bytes: ByteArray,
        status: Int = 200,
    ): Response.Builder = Response.Builder()
        .request(request)
        .protocol(Protocol.HTTP_1_1)
        .code(status)
        .message("Test")
        .header("Content-Type", kind.mediaType)
        .body(bytes.toResponseBody(kind.mediaType.toMediaType()))

    private fun checkMetadata(): MapTileSource {
        val source = mapExchange(null, metadata) {
            reply(it, MapResourceKind.TileJson, METADATA.encodeToByteArray()).build()
        }.use { parseMapTileSource(MapStyle.Liberty, it.body.bytes()) }
        check(source.template == TEMPLATE && source.minZoom == 0 && source.maxZoom == 14)
        val invalid = listOf(
            "{}", "[]", "{", METADATA.dropLast(1), METADATA.replace("3.0.0", "2.0.0"),
            METADATA.replace("0,\"maxzoom\"", "\"0\",\"maxzoom\""),
            METADATA.replace("14}", "15}"), METADATA.replace("14}", "14,\"scheme\":\"tms\"}"),
            METADATA.replace("14}", "14.5}"), METADATA.replace("minzoom", "other"),
            METADATA.replace(TEMPLATE, "https://other.invalid/{z}/{x}/{y}.pbf"),
            METADATA.replace(TEMPLATE, "$TEMPLATE?x=1"), METADATA.replace(TEMPLATE, "$VECTOR/../$TEMPLATE"),
            METADATA.replace("\"$TEMPLATE\"", ""), METADATA.replace("\"$TEMPLATE\"", "null"),
            METADATA.replace("\"$TEMPLATE\"", "\"$TEMPLATE\",\"$TEMPLATE\""),
            METADATA.dropLast(1) + ",\"extra\":" + "[".repeat(64) + "]".repeat(64) + "}",
        )
        invalid.forEachIndexed { index, text ->
            rejected("metadata $index") { parseMapTileSource(MapStyle.Dark, text.encodeToByteArray()) }
        }
        rejected("invalid UTF-8") { parseMapTileSource(MapStyle.Dark, byteArrayOf(-1)) }
        return source
    }

    private fun checkRequests(policy: MapResourcePolicy) {
        fun denied(scope: MapResourcePolicy?, request: Request) {
            rejected("request before transport") {
                mapExchange(scope, request) { error("Denied request reached the transport") }
            }
        }
        denied(null, tile)
        denied(policy, metadata)
        denied(policy, tile.newBuilder().url("https://other.invalid/planet").build())
        denied(policy, tile.newBuilder().url("$TILE?extra").build())
        denied(policy, tile.newBuilder().head().build())
        for (header in listOf("Authorization", "Host", "Cookie", "Range", "Accept-Encoding", "X-Extra")) {
            denied(policy, tile.newBuilder().header(header, "unexpected").build())
        }

        val sdk = tile.newBuilder().header("User-Agent", "SDK").header("If-None-Match", "old").build()
        mapExchange(policy, sdk) {
            check(it.url == tile.url && it.method == "GET" && it.body == null)
            check(it.headers.names() == setOf("User-Agent"))
            check(it.header("User-Agent") == "PrezziCarburante-MapPreview")
            reply(it, MapResourceKind.VectorTile, layer)
                .header("ETag", "new").header("Set-Cookie", "unused").build()
        }.use {
            check(it.headers.names() == setOf("Content-Type"))
            check(it.body.bytes().contentEquals(layer))
        }
    }

    private fun checkResponses(policy: MapResourcePolicy) {
        for (code in listOf(204, 206, 301, 302, 304, 307, 308, 403, 404, 429, 503)) {
            rejected("status $code") {
                mapExchange(policy, tile) {
                    reply(it, MapResourceKind.VectorTile, layer, code).header("Location", TILE).build()
                }
            }
        }
        fun invalid(label: String, change: Response.Builder.() -> Unit) {
            rejected(label) {
                mapExchange(policy, tile) { reply(it, MapResourceKind.VectorTile, layer).apply(change).build() }
            }
        }
        invalid("changed destination") { request(metadata) }
        invalid("partial body") { header("Content-Range", "bytes 0-6/7") }
        invalid("residual encoding") { header("Content-Encoding", "br") }
        invalid("missing type") { removeHeader("Content-Type") }
        invalid("duplicate type") { addHeader("Content-Type", "application/json") }
        invalid("unexpected type") { body(layer.toResponseBody("text/html".toMediaType())) }
        invalid("truncated body") { header("Content-Length", "8") }
        invalid("understated length") { header("Content-Length", "1") }
        invalid("conflicting lengths") { header("Content-Length", "7").addHeader("Content-Length", "1") }
        invalid("bad length") { header("Content-Length", "-1") }
        invalid("signed length") { header("Content-Length", "+7") }
        invalid("empty body") { body(ByteArray(0).toResponseBody(MapResourceKind.VectorTile.mediaType.toMediaType())) }
    }

    private fun checkLimits() {
        val kind = MapResourceKind.TileJson
        val padded = METADATA.padEnd(kind.maxBytes).encodeToByteArray()
        mapExchange(null, metadata) {
            reply(it, kind, padded).header("Content-Length", padded.size.toString()).build()
        }.use { check(it.body.bytes().size == kind.maxBytes) }
        val overflow = padded + 32.toByte()
        rejected("unknown length over limit") {
            mapExchange(null, metadata) { reply(it, kind, overflow).build() }
        }
        rejected("oversized declared length") {
            mapExchange(null, metadata) { reply(it, kind, padded).header("Content-Length", "9999999").build() }
        }

        // Recreate the decoded source that OkHttp supplies to application interceptors.
        fun checkGzip(input: ByteArray) {
            val compressed = ByteArrayOutputStream()
            GZIPOutputStream(compressed).use { it.write(input) }
            check(compressed.size() < kind.maxBytes)
            val decoded = GzipSource(Buffer().write(compressed.toByteArray())).buffer()
            val body = decoded.asResponseBody(kind.mediaType.toMediaType())
            try {
                mapExchange(null, metadata) { reply(it, kind, padded).body(body).build() }.use {
                    check(it.body.bytes().contentEquals(input))
                }
            } finally {
                check(!decoded.isOpen)
            }
        }
        checkGzip(padded)
        rejected("gzip expansion") { checkGzip(overflow) }
    }

    private fun checkResources(policy: MapResourcePolicy) {
        fun resource(url: String, kind: MapResourceKind, bytes: ByteArray) {
            val request = Request.Builder().url(url).build()
            mapExchange(policy, request) { reply(it, kind, bytes).build() }.use {
                check(it.body.bytes().contentEquals(bytes))
            }
        }
        fun index(text: String) = resource("$SPRITE.json", MapResourceKind.SpriteJson, text.encodeToByteArray())
        index(INDEX)
        rejected("invalid index") { index("[]") }
        rejected("missing icon fields") { index("""{"icon":{}}""") }
        rejected("invalid dimensions") { index(INDEX.replace("width\":1", "width\":0")) }
        fun image(bytes: ByteArray) = resource("$SPRITE.png", MapResourceKind.SpritePng, bytes)
        image(png)
        resource("$BASE/natural_earth/ne2sr/0/0/0.png", MapResourceKind.RasterTile, png)
        rejected("truncated PNG") { image(png.copyOf(28)) }
        rejected("PNG checksum") { image(png.clone().apply { this[lastIndex] = 0 }) }
        rejected("PNG dimensions") { image(png.clone().apply { this[16] = 1 }) }
        val glyphs = "$BASE/fonts/Noto%20Sans%20Regular/0-255.pbf"
        resource(glyphs, MapResourceKind.Glyphs, byteArrayOf(10, 3, 10, 1, 65))
        rejected("wrong PBF type") { resource(glyphs, MapResourceKind.Glyphs, layer) }
        rejected("truncated PBF") { resource(TILE, MapResourceKind.VectorTile, layer.copyOf(4)) }
        rejected("bad PBF length") { resource(TILE, MapResourceKind.VectorTile, byteArrayOf(26, -1, -1, -1, 0)) }
    }
}
