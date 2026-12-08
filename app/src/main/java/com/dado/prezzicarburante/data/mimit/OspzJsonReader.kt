package com.dado.prezzicarburante.data.mimit

import java.time.OffsetDateTime
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonObject

internal object OspzJsonReader {
    fun readArea(body: String): List<OspzStation> {
        val response = Json.parseToJsonElement(body).jsonObject
        require(response.boolean("success") == true) { "Unsuccessful municipality search" }
        return response.array("results").map { station(it.jsonObject) }
    }

    fun readStation(body: String): OspzStation =
        station(Json.parseToJsonElement(body).jsonObject)

    private fun station(source: JsonObject): OspzStation {
        val id = source.id("id")
        return OspzStation(
            id = id,
            name = source.text("name"),
            address = source.text("address"),
            brand = source.text("brand"),
            location = (source["location"] as? JsonObject)?.coordinates(),
            insertDate = source.instant("insertDate"),
            fuels = source.array("fuels").map { fuel(it.jsonObject, id) },
        )
    }

    private fun JsonObject.coordinates(): StationCoordinates? {
        return try {
            val latitude = number("lat") ?: return null
            val longitude = number("lng") ?: return null
            StationCoordinates(latitude.toDouble(), longitude.toDouble())
        } catch (_: IllegalArgumentException) {
            // An unusable location does not invalidate the station's prices.
            null
        }
    }

    private fun fuel(source: JsonObject, stationId: Long): OspzFuelPrice {
        if (source.containsKey("serviceAreaId")) {
            require(source.id("serviceAreaId") == stationId) { "Fuel belongs to another station" }
        }
        return OspzFuelPrice(
            fuelId = source.id("fuelId"),
            name = requireNotNull(source.text("name")).also { require(it.isNotBlank()) },
            isSelf = source.boolean("isSelf"),
            price = source.number("price")?.let(PriceInThousandths::fromEuros),
            insertDate = source.instant("insertDate"),
            validityDate = source.instant("validityDate"),
        )
    }

    private fun JsonObject.array(key: String) =
        requireNotNull(this[key] as? JsonArray) { "Expected array for $key" }

    private fun JsonObject.primitive(key: String): JsonPrimitive? {
        val value = this[key] ?: return null
        if (value is JsonNull) return null
        return requireNotNull(value as? JsonPrimitive) { "Expected scalar for $key" }
    }

    private fun JsonObject.text(key: String) = primitive(key)?.let {
        require(it.isString) { "Expected string for $key" }
        it.content
    }

    private fun JsonObject.number(key: String) = primitive(key)?.let {
        require(!it.isString) { "Expected number for $key" }
        it.content.toBigDecimal()
    }

    private fun JsonObject.id(key: String): Long =
        requireNotNull(number(key)) { "Missing $key" }.longValueExact().also {
            require(it > 0) { "Expected positive $key" }
        }

    private fun JsonObject.boolean(key: String) = primitive(key)?.let {
        require(!it.isString) { "Expected boolean for $key" }
        requireNotNull(it.booleanOrNull) { "Invalid boolean for $key" }
    }

    private fun JsonObject.instant(key: String) =
        text(key)?.let { OffsetDateTime.parse(it).toInstant() }
}
