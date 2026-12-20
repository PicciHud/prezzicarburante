package com.dado.prezzicarburante.data.nearby

import android.content.res.AssetManager
import java.io.InputStream
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

internal val nearbyRadiiKm = setOf(5, 10, 15, 20, 50)

/** Administrative scope of a fuel search. A null province selects the whole region. */
internal data class SearchArea(val regionId: Int, val province: String?)

internal val sardiniaArea = SearchArea(10, null)

/** Immutable index; load once off the UI thread, then reuse it for different centres and fuels. */
internal class NearbyAreaSelector private constructor(private val provinces: List<Province>) {
    fun select(latitude: Double, longitude: Double, radiusKm: Int): Set<SearchArea> {
        require(latitude in -90.0..90.0 && longitude in -180.0..180.0)
        require(radiusKm in nearbyRadiiKm)
        val disk = SearchDisk(latitude, longitude, radiusKm * 1000.0)
        return buildSet {
            for (province in provinces) {
                if (province.area !in this && disk.overlaps(province)) add(province.area)
            }
        }
    }

    companion object {
        fun load(assets: AssetManager): NearbyAreaSelector =
            assets.open("nearby/provinces.bin").use { read(it) }

        internal fun read(input: InputStream): NearbyAreaSelector {
            val data = ProvinceInput(input)
            require(data.text(4) == "PCB1") { "Unsupported province asset" }
            val provinces = List(data.unsignedShort()) {
                val code = data.text(2)
                val region = data.octet()
                data.unsignedShort() // ISTAT territorial unit ID
                val area = if (region == sardiniaArea.regionId) sardiniaArea else SearchArea(region, code)
                val west = data.int() / 1e6
                val south = data.int() / 1e6
                val east = data.int() / 1e6
                val north = data.int() / 1e6
                val rings = buildList {
                    repeat(data.readCount()) {
                        repeat(data.readCount()) { add(data.readRing()) }
                    }
                }
                Province(area, west, south, east, north, rings)
            }
            require(data.exhausted()) { "Unexpected trailing province data" }
            return NearbyAreaSelector(provinces)
        }
    }
}

private data class Province(
    val area: SearchArea,
    val west: Double, val south: Double, val east: Double, val north: Double,
    val rings: List<IntArray>,
)

// Largest ring in the bundled ISTAT edition. Recheck when regenerating provinces.bin.
private const val MAX_RING_POINTS = 31_304

private class ProvinceInput(private val input: InputStream) {
    private val buffer = ByteArray(8192)
    private var position = 0
    private var limit = 0

    fun octet(): Int {
        if (position == limit) {
            limit = input.read(buffer, 0, buffer.size)
            require(limit > 0) { "Truncated province asset" }
            position = 0
        }
        return buffer[position++].toInt() and 0xff
    }

    fun text(size: Int) = ByteArray(size) { octet().toByte() }.decodeToString()
    fun unsignedShort() = octet() or (octet() shl 8)
    fun int() = unsignedShort() or (unsignedShort() shl 16)
    fun exhausted() = position == limit && input.read() == -1
}

private fun ProvinceInput.readCount(): Int {
    var value = 0
    for (shift in 0..28 step 7) {
        val byte = octet()
        require(shift < 28 || byte <= 7) { "Invalid province asset integer" }
        value = value or ((byte and 127) shl shift)
        if (byte < 128) return value
    }
    error("Unterminated province asset integer")
}

private fun ProvinceInput.readDelta(): Int {
    val value = readCount()
    return (value ushr 1) xor -(value and 1)
}

private fun ProvinceInput.readRing(): IntArray {
    val count = readCount()
    require(count in 4..MAX_RING_POINTS) { "Invalid province ring length" }
    val points = IntArray(count * 2)
    var lon = 0
    var lat = 0
    for (i in points.indices step 2) {
        lon += readDelta()
        lat += readDelta()
        points[i] = lon
        points[i + 1] = lat
    }
    return points
}

private class SearchDisk(val latitude: Double, val longitude: Double, radius: Double) {
    // Conservative candidate selection at rounded borders. The station radius is a separate filter.
    private val reach = radius + 1.0
    private val radiusSquared = reach * reach
    private val latitudeSpan = reach / 100_000.0
    private val longitudeSpan = reach / 55_000.0 // Conservative throughout the Italian boundary dataset.
    private val sinLat = sin(Math.toRadians(latitude))
    private val cosLat = cos(Math.toRadians(latitude))

    // Project WGS84 surface points onto the local east/north tangent plane.
    private val eccentricitySquared = 6.6943799901413165e-3
    private val originNormal = normalRadius(sinLat)

    private fun normalRadius(s: Double) = 6378137.0 / sqrt(1.0 - eccentricitySquared * s * s)

    fun overlaps(province: Province): Boolean {
        if (province.east < longitude - longitudeSpan || province.west > longitude + longitudeSpan ||
            province.north < latitude - latitudeSpan || province.south > latitude + latitudeSpan
        ) return false

        var inside = false
        for (ring in province.rings) {
            var previousX = 0.0
            var previousY = 0.0
            // Each source ring includes the closing vertex. Even/odd crossings handle holes and islands.
            for (i in ring.indices step 2) {
                val deltaLon = Math.toRadians(ring[i] / 1e6 - longitude)
                val lat = Math.toRadians(ring[i + 1] / 1e6)
                val s = sin(lat)
                val normal = normalRadius(s)
                val horizontal = normal * cos(lat)
                val x = horizontal * sin(deltaLon)
                val y = cosLat * (1.0 - eccentricitySquared) * (normal * s - originNormal * sinLat) -
                    sinLat * (horizontal * cos(deltaLon) - originNormal * cosLat)
                if (i > 0) {
                    if (touchesSegment(previousX, previousY, x, y)) return true
                    if ((previousY > 0) != (y > 0)) {
                        val crossingX = previousX + (x - previousX) * (-previousY / (y - previousY))
                        if (crossingX > 0) inside = !inside
                    }
                }
                previousX = x
                previousY = y
            }
        }
        return inside
    }

    private fun touchesSegment(ax: Double, ay: Double, bx: Double, by: Double): Boolean {
        val dx = bx - ax
        val dy = by - ay
        val lengthSquared = dx * dx + dy * dy
        val t = if (lengthSquared == 0.0) 0.0 else (-(ax * dx + ay * dy) / lengthSquared).coerceIn(0.0, 1.0)
        val x = ax + t * dx
        val y = ay + t * dy
        return x * x + y * y <= radiusSquared
    }
}
