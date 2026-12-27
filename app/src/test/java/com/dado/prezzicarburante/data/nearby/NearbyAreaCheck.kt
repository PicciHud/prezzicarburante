package com.dado.prezzicarburante.data.nearby

import java.io.File
import java.io.FilterInputStream
import java.nio.ByteBuffer
import java.security.MessageDigest
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin

fun main(args: Array<String>) {
    val asset = File(args.single())
    val selector = asset.inputStream().use { NearbyAreaSelector.read(it) }
    verifyGeometry(asset, selector)
    // Split the header and variable-length coordinates across reads, even with no size hint.
    val fragmented = object : FilterInputStream(asset.inputStream()) {
        private var chunk = 1
        override fun available() = 0
        override fun read(bytes: ByteArray, offset: Int, length: Int): Int {
            check(length <= 8192)
            val count = super.read(bytes, offset, minOf(length, chunk))
            chunk = minOf(chunk * 2, 509)
            return count
        }
    }.use { NearbyAreaSelector.read(it) }
    verifyInvalidInputs(asset)
    fun verify(label: String, latitude: Double, longitude: Double, radiusKm: Int, expected: Set<SearchArea>) {
        val actual = selector.select(latitude, longitude, radiusKm)
        check(actual == expected) { "$label ($radiusKm km): expected $expected, got $actual" }
        check(fragmented.select(latitude, longitude, radiusKm).toList() == actual.toList())
    }

    val areseLat = 45.56176087890731
    val areseLon = 9.053292274475098
    verify("Arese 30892", areseLat, areseLon, 5, setOf(SearchArea(19, "MI"), SearchArea(19, "MB"), SearchArea(19, "VA")))
    val lombardia = listOf("BG", "CO", "CR", "LC", "LO", "MB", "MI", "PV", "VA").map { SearchArea(19, it) }
    val piemonte = listOf("NO", "VB", "VC").map { SearchArea(13, it) }
    verify("Arese 30892", areseLat, areseLon, 50, (lombardia + piemonte).toSet())
    verify("Piacenza railway bridge", 45.062086, 9.706817, 5, setOf(SearchArea(19, "LO"), SearchArea(14, "PC")))
    verify("Punta Pezzo lighthouse", 38.231090, 15.636527, 5, setOf(SearchArea(7, "RC"), SearchArea(11, "ME")))
    for (radius in listOf(5, 10, 15, 20, 50)) {
        verify("Elmas 51354", 39.26468829561399, 9.07204329352014, radius, setOf(SearchArea(10, null)))
    }
    verify("Outside Italy", 0.0, 0.0, 50, emptySet())
    println("Offline area selection passed for Arese, Piacenza, Punta Pezzo, Elmas and an outside point.")
}

private fun verifyGeometry(asset: File, selector: NearbyAreaSelector) {
    // PCB1 reference: big-endian ring lengths followed by all ordered microdegree pairs.
    val digest = MessageDigest.getInstance("SHA-256")
    val buffer = ByteBuffer.allocate(8192)
    fun append(value: Int) {
        if (!buffer.hasRemaining()) {
            digest.update(buffer.array())
            buffer.clear()
        }
        buffer.putInt(value)
    }
    val provinces = asset.inputStream().use { NearbyAreaSelector.readProvinces(it) }
    val milan = provinces.single { it.area.province == "MI" }
    // Place the centre due east so the easternmost vertex is five metres inside the radius.
    val ring = milan.rings.first { points -> (points.indices step 2).any { points[it] / 1e6 == milan.east } }
    val east = (ring.indices step 2).first { ring[it] / 1e6 == milan.east }
    val latitude = ring[east + 1] / 1e6
    for (radius in nearbyRadiiKm) {
        val angle = (radius - 0.005) / NEARBY_EARTH_RADIUS_KM
        val delta = 2 * asin(sin(angle / 2) / cos(Math.toRadians(latitude)))
        check(milan.area in selector.select(latitude, milan.east + Math.toDegrees(delta), radius)) {
            "Missing in-range province at $radius km"
        }
    }
    for (province in provinces) {
        for (ring in province.rings) {
            append(ring.size / 2)
            for (coordinate in ring) append(coordinate)
        }
    }
    digest.update(buffer.array(), 0, buffer.position())
    val hex = digest.digest().joinToString("") { "%02x".format(it) }
    check(hex == "ee5aea1ae40fb84c34e2456625ba378c69e225e7c5b7dd3ee71014057798df85")
}

private fun verifyInvalidInputs(asset: File) {
    fun reject(bytes: ByteArray, expected: String) {
        val error = runCatching { NearbyAreaSelector.read(bytes.inputStream()) }.exceptionOrNull()
        check(error is IllegalArgumentException && error.message == expected)
    }
    val magic = "PCB2".encodeToByteArray()
    reject("PCB1".encodeToByteArray(), "Unsupported province asset")
    reject(magic + byteArrayOf(1), "Truncated province asset")
    reject(asset.readBytes() + byteArrayOf(1), "Unexpected trailing province data")
    val header = magic + byteArrayOf(110, 0) + ByteArray(21) + byteArrayOf(1, 2)
    reject(header + byteArrayOf(-1, -1, -1, -1, 7), "Invalid province ring length")
    reject(header + byteArrayOf(-1, -1, -1, -1, 8), "Invalid province asset integer")
    val ring = header + byteArrayOf(4)
    reject(ring + byteArrayOf(8, -128), "Truncated province asset")
    reject(ring + byteArrayOf(0), "Invalid province run length")
    reject(ring + byteArrayOf(10), "Invalid province run length")
    reject(ring + byteArrayOf(9, 0, 3), "Invalid province ring reference")
    val second = ring + byteArrayOf(8) + ByteArray(8) + byteArrayOf(4, 9, 0)
    reject(second + byteArrayOf(2), "Invalid province run offset")
    reject(second + byteArrayOf(4), "Invalid province run offset")
}
