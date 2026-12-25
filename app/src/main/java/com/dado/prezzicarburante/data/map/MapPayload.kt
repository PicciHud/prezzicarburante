package com.dado.prezzicarburante.data.map

import java.io.IOException
import java.nio.ByteBuffer
import java.util.zip.CRC32
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull

internal class MapTileSource(
    val template: String,
    val minZoom: Int,
    val maxZoom: Int,
    val policy: MapResourcePolicy,
)

@OptIn(ExperimentalSerializationApi::class)
private val mapJson = Json {
    maxNestingDepth = 32
    exceptionsWithDebugInfo = false
}

private fun invalid(): Nothing = throw IOException("Invalid map resource")

private fun jsonObject(bytes: ByteArray): JsonObject = try {
    mapJson.parseToJsonElement(bytes.decodeToString(throwOnInvalidSequence = true)) as? JsonObject ?: invalid()
} catch (_: IllegalArgumentException) {
    invalid()
}

private fun JsonObject.integer(key: String): Int {
    val primitive = get(key) as? JsonPrimitive ?: invalid()
    val number = primitive.content.toIntOrNull() ?: invalid()
    if (primitive.isString || primitive.content != number.toString()) invalid()
    return number
}

// Never pass provider JSON, attribution HTML or auxiliary URLs to the renderer.
internal fun parseMapTileSource(style: MapStyle, bytes: ByteArray): MapTileSource {
    val json = jsonObject(bytes)
    if (json["tilejson"] != JsonPrimitive("3.0.0")) invalid()
    if ("scheme" in json && json["scheme"] != JsonPrimitive("xyz")) invalid()
    val tile = (json["tiles"] as? JsonArray)?.singleOrNull() as? JsonPrimitive ?: invalid()
    if (!tile.isString) invalid()
    val min = json.integer("minzoom")
    val max = json.integer("maxzoom")
    val policy = MapResourcePolicy.fromTemplate(style, tile.content, min, max) ?: invalid()
    return MapTileSource(tile.content, min, max, policy)
}

internal fun validateMapPayload(kind: MapResourceKind, bytes: ByteArray) {
    when (kind) {
        MapResourceKind.TileJson -> Unit // Parsed once by the metadata callback with the selected style.
        MapResourceKind.SpriteJson -> checkSpriteIndex(jsonObject(bytes))
        MapResourceKind.RasterTile -> checkPng(bytes, 1024)
        MapResourceKind.SpritePng -> checkPng(bytes, 2048)
        MapResourceKind.VectorTile -> checkProtobufEnvelope(bytes, 0x1a)
        MapResourceKind.Glyphs -> checkProtobufEnvelope(bytes, 0x0a)
    }
}

private fun checkSpriteIndex(index: JsonObject) {
    if (index.isEmpty()) invalid()
    for ((name, value) in index) {
        val icon = value as? JsonObject ?: invalid()
        val width = icon.integer("width")
        val height = icon.integer("height")
        val ratio = icon["pixelRatio"] as? JsonPrimitive ?: invalid()
        val scale = ratio.doubleOrNull ?: invalid()
        if (name.isBlank() || width !in 1..2048 || height !in 1..2048 ||
            icon.integer("x") !in 0..(2048 - width) || icon.integer("y") !in 0..(2048 - height) ||
            ratio.isString || (scale != 1.0 && scale != 2.0)
        ) invalid()
    }
}

// Bound image dimensions and verify chunk framing and checksums before native decoding.
private fun checkPng(bytes: ByteArray, maxSide: Int) {
    val input = ByteBuffer.wrap(bytes)
    if (input.remaining() < 8 || input.long != 0x89504e470d0a1a0aUL.toLong()) invalid()
    val crc = CRC32()
    var hasData = false
    while (input.remaining() >= 12) {
        val size = input.int
        if (size !in 0..(input.remaining() - 8)) invalid()
        val start = input.position()
        val type = input.int
        if (start == 12) {
            if (type != 0x49484452 || size != 13) invalid() // IHDR
            if (input.int !in 1..maxSide || input.int !in 1..maxSide) invalid()
        } else if (type == 0x49484452) {
            invalid()
        }
        crc.reset()
        crc.update(bytes, start, size + 4)
        input.position(start + size + 4)
        if (input.int != crc.value.toInt()) invalid()
        if (type == 0x49444154 && size > 0) hasData = true // IDAT
        if (type == 0x49454e44) { // IEND
            if (size != 0 || !hasData || input.hasRemaining()) invalid()
            return
        }
    }
    invalid()
}

// Only repeated length-delimited layers (vector) or font stacks (glyphs) at the top level.
// The body caps bound every valid length to at most three varint bytes.
private fun checkProtobufEnvelope(bytes: ByteArray, tag: Int) {
    var offset = 0
    while (offset < bytes.size) {
        if (bytes[offset++].toInt() != tag) invalid()
        var size = 0
        var shift = 0
        do {
            if (offset >= bytes.size || shift > 14) invalid()
            val next = bytes[offset++].toInt() and 0xff
            size = size or ((next and 0x7f) shl shift)
            shift += 7
        } while (next >= 128)
        if (size !in 1..(bytes.size - offset)) invalid()
        offset += size
    }
}
