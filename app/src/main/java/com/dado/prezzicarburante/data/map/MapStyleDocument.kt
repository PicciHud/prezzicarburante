package com.dado.prezzicarburante.data.map

import java.security.MessageDigest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject

internal val MapStyle.fileName: String
    get() = when (this) {
        MapStyle.Liberty -> "liberty.json"
        MapStyle.Dark -> "dark.json"
    }

// Match the two reviewed assets in tools/check_map_assets.py before requesting metadata.
internal fun reviewedMapStyle(style: MapStyle, bytes: ByteArray): JsonObject {
    val expected = when (style) {
        MapStyle.Liberty -> "906a856a240ce1d4c5a6398e3870d7a2c3b56d66c7f108c0bbc2284f16915aa5"
        MapStyle.Dark -> "b5f9316a0ac354903a0bdb927c56b3fbadd7f6f75f61bc77d4ac45f65a88eb4f"
    }
    check(MessageDigest.getInstance("SHA-256").digest(bytes).toHexString() == expected)
    return Json.parseToJsonElement(bytes.decodeToString()).jsonObject
}

// Replace the whole vector source. No remote metadata, style URL or attribution HTML reaches MapLibre.
internal fun renderMapStyle(document: JsonObject, source: MapTileSource): String {
    val sources = document.getValue("sources").jsonObject
    val vector = JsonObject(
        mapOf(
            "type" to JsonPrimitive("vector"),
            "tiles" to JsonArray(listOf(JsonPrimitive(source.template))),
            "minzoom" to JsonPrimitive(source.minZoom),
            "maxzoom" to JsonPrimitive(source.maxZoom),
        )
    )
    val local = JsonObject(sources + ("openmaptiles" to vector))
    return JsonObject(document + ("sources" to local)).toString()
}
