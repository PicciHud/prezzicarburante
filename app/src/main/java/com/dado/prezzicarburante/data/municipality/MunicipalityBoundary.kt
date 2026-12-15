package com.dado.prezzicarburante.data.municipality

import com.dado.prezzicarburante.data.mimit.StationCoordinates
import kotlin.math.asinh
import kotlin.math.atan2
import kotlin.math.atanh
import kotlin.math.cos
import kotlin.math.cosh
import kotlin.math.hypot
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.sqrt
import kotlin.math.tan

internal enum class MunicipalityPosition { Inside, Outside, Boundary, Unavailable }

/** Each predecessor is a separate territory. Each ring stores interleaved UTM millimetres. */
internal class MunicipalityBoundary(internal val components: List<List<LongArray>>) {
    fun classify(location: StationCoordinates?): MunicipalityPosition {
        if (location == null || (location.latitude == 0.0 && location.longitude == 0.0)) {
            return MunicipalityPosition.Unavailable
        }
        // Keep distant valid WGS84 positions away from the transverse Mercator singularities.
        if (location.latitude !in 35.0..48.0 || location.longitude !in 6.0..19.0) {
            return MunicipalityPosition.Outside
        }
        val (east, north) = ItalianGrid.project(location)
        return classifyMillimetres(east, north)
    }

    internal fun classifyMillimetres(east: Long, north: Long): MunicipalityPosition {
        // With the same bounds on decoded vertices, each product is below 4.5e18.
        if (east !in 1L until 1_500_000_000L || north !in 3_000_000_001L until 6_000_000_000L) {
            return MunicipalityPosition.Outside
        }
        var boundary = false
        for (rings in components) {
            var inside = false
            var onEdge = false
            for (ring in rings) {
                when (ring.position(east, north)) {
                    MunicipalityPosition.Boundary -> onEdge = true
                    MunicipalityPosition.Inside -> inside = !inside
                    else -> Unit
                }
            }
            if (inside && !onEdge) return MunicipalityPosition.Inside
            if (onEdge) boundary = true
        }
        return if (boundary) MunicipalityPosition.Boundary else MunicipalityPosition.Outside
    }
}

// Use a half-open northing interval to count a ray crossing at a vertex only once.
private fun LongArray.position(x: Long, y: Long): MunicipalityPosition {
    var odd = false
    var a = this[0]
    var b = this[1]
    for (i in 2 until size step 2) {
        val c = this[i]
        val d = this[i + 1]
        if (y >= minOf(b, d) && y <= maxOf(b, d)) {
            val left = (c - a) * (y - b)
            val right = (x - a) * (d - b)
            if (left == right && x >= minOf(a, c) && x <= maxOf(a, c)) return MunicipalityPosition.Boundary
            if ((b > y) != (d > y) && (left > right) == (d > b)) odd = !odd
        }
        a = c
        b = d
    }
    return if (odd) MunicipalityPosition.Inside else MunicipalityPosition.Outside
}

/** WGS84 to EPSG:32632, fourth-order Krüger series. The entire ISTAT layer uses zone 32N. */
internal object ItalianGrid {
    private const val F = 1.0 / 298.257223563
    private const val N = F / (2 - F)
    private const val N2 = N * N
    private const val N3 = N2 * N
    private const val N4 = N3 * N
    private const val SCALE = 0.9996 * 6378137.0 / (1 + N) * (1 + N2 / 4 + N4 / 64)
    private val eccentricity = sqrt(F * (2 - F))
    private val alpha = doubleArrayOf(
        N / 2 - 2 * N2 / 3 + 5 * N3 / 16 + 41 * N4 / 180,
        13 * N2 / 48 - 3 * N3 / 5 + 557 * N4 / 1440,
        61 * N3 / 240 - 103 * N4 / 140,
        49561 * N4 / 161280,
    )

    fun project(point: StationCoordinates): Pair<Long, Long> {
        val lat = Math.toRadians(point.latitude)
        val lon = Math.toRadians(point.longitude - 9.0)
        val t = sinh(asinh(tan(lat)) - eccentricity * atanh(eccentricity * sin(lat)))
        val u = atan2(t, cos(lon))
        val v = asinh(sin(lon) / hypot(t, cos(lon)))
        var x = v
        var y = u
        for (i in alpha.indices) {
            val k = 2 * (i + 1)
            x += alpha[i] * cos(k * u) * sinh(k * v)
            y += alpha[i] * sin(k * u) * cosh(k * v)
        }
        return round((500000.0 + SCALE * x) * 1000).toLong() to round(SCALE * y * 1000).toLong()
    }
}
