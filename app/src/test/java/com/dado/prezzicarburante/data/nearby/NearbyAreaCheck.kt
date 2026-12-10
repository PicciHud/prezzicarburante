package com.dado.prezzicarburante.data.nearby

import java.io.File

fun main(args: Array<String>) {
    val selector = File(args.single()).inputStream().use { NearbyAreaSelector.read(it) }
    fun verify(label: String, latitude: Double, longitude: Double, radiusKm: Int, expected: Set<SearchArea>) {
        val actual = selector.select(latitude, longitude, radiusKm)
        check(actual == expected) { "$label ($radiusKm km): expected $expected, got $actual" }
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
