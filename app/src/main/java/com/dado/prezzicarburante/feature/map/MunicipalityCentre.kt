package com.dado.prezzicarburante.feature.map

import com.dado.prezzicarburante.data.mimit.StationCoordinates
import com.dado.prezzicarburante.data.municipality.ItalianGrid
import com.dado.prezzicarburante.data.municipality.MunicipalityBoundary
import com.dado.prezzicarburante.data.municipality.MunicipalityPosition
import kotlin.math.abs
import kotlin.math.cos

/** Indicative geographic centre only. MCB1 preserves opposite winding for holes and exterior rings. */
internal fun municipalityCentre(boundary: MunicipalityBoundary): StationCoordinates? {
    val rings = boundary.components.flatten()
    val origin = rings.firstOrNull() ?: return null
    val x0 = origin[0]
    val y0 = origin[1]
    var area = 0.0
    var east = 0.0
    var north = 0.0
    var largest = origin
    var maxArea = 0.0
    for (ring in rings) {
        var sum = 0.0
        for (i in 2 until ring.size step 2) {
            val x = (ring[i - 2] - x0).toDouble()
            val y = (ring[i - 1] - y0).toDouble()
            val u = (ring[i] - x0).toDouble()
            val v = (ring[i + 1] - y0).toDouble()
            val cross = x * v - y * u
            sum += cross
            east += (x + u) * cross
            north += (y + v) * cross
        }
        area += sum
        if (abs(sum) > maxArea) {
            largest = ring
            maxArea = abs(sum)
        }
    }
    if (area == 0.0) return null
    boundary.interiorPoint(x0 + east / (3 * area), y0 + north / (3 * area))?.let { return it }

    // Concavity, holes or islands can put the centroid outside. Cross the largest exterior
    // halfway up its extent, avoiding vertex northings, and try the widest interior spans.
    val indices = 1 until largest.size step 2
    val y = (indices.minOf { largest[it] } + indices.maxOf { largest[it] }) / 2 + 0.5
    val spans = mutableListOf<Pair<Double, Double>>()
    for (component in boundary.components) {
        val cuts = mutableListOf<Double>()
        for (ring in component) {
            for (i in 2 until ring.size step 2) {
                val a = ring[i - 1]
                val b = ring[i + 1]
                if ((a > y) != (b > y)) {
                    cuts.add(ring[i - 2] + (y - a) * (ring[i] - ring[i - 2]) / (b - a))
                }
            }
        }
        cuts.sort()
        for (i in 1 until cuts.size step 2) spans.add(cuts[i - 1] to cuts[i])
    }
    for ((left, right) in spans.sortedByDescending { it.second - it.first }) {
        boundary.interiorPoint((left + right) / 2, y)?.let { return it }
    }
    return null
}

// Invert the same bounded forward projection used for membership. Reject a failed round trip.
private fun MunicipalityBoundary.interiorPoint(east: Double, north: Double): StationCoordinates? {
    if (east !in 0.0..1.5e9 || north !in 3e9..6e9) return null
    var lat = north / 111_000_000
    var lon = 9.0
    repeat(18) {
        val point = StationCoordinates(lat, lon)
        val (x, y) = ItalianGrid.project(point)
        if (abs(east - x) <= 1 && abs(north - y) <= 1) {
            return point.takeIf { classify(it) == MunicipalityPosition.Inside }
        }
        lat += (north - y) / 111_000_000
        lon += (east - x) / (111_320_000 * cos(Math.toRadians(lat)))
    }
    return null
}
