package com.dado.prezzicarburante.data.nearby

import java.io.File
import java.io.FilterInputStream

fun main(args: Array<String>) {
    val asset = File(args.single())
    val selector = asset.inputStream().use { NearbyAreaSelector.read(it) }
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
    verifyInvalidInputs()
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

private fun verifyInvalidInputs() {
    fun reject(bytes: ByteArray) {
        val error = runCatching { NearbyAreaSelector.read(bytes.inputStream()) }.exceptionOrNull()
        check(error is IllegalArgumentException)
    }
    val magic = "PCB1".encodeToByteArray()
    reject(magic + byteArrayOf(1)) // Truncated little-endian count.
    reject(magic + byteArrayOf(0, 0, 1)) // Extra byte in the buffer.
    val ring = magic + byteArrayOf(1, 0) + ByteArray(21) + byteArrayOf(1, 1)
    reject(ring + byteArrayOf(4, -128)) // Truncated coordinate.
    reject(ring + byteArrayOf(-1, -1, -1, -1, 7)) // Oversized ring.
    reject(ring + byteArrayOf(-1, -1, -1, -1, 8)) // Integer overflow.
}
