package com.dado.prezzicarburante.feature.map

import com.dado.prezzicarburante.R
import kotlin.math.abs
import kotlin.math.asinh
import kotlin.math.atan
import kotlin.math.sinh
import kotlin.math.tan

// Temporary step 3B.1 observations. Only fixed categories reach Compose.
internal enum class MapFinding(val label: Int) {
    Unknown(R.string.map_check_unknown),
    Origin(R.string.map_check_origin),
    OutsideRegion(R.string.map_check_region),
    Ordinary(R.string.map_check_ordinary),
    Point(R.string.map_check_point),
    Local(R.string.map_check_local),
    Wide(R.string.map_check_wide),
    Extreme(R.string.map_check_extreme),
    Aligned(R.string.map_check_aligned),
    Offset(R.string.map_check_offset),
    OutsideBounds(R.string.map_check_outside),
    Clipped(R.string.map_check_clipped),
    Small(R.string.map_check_small),
    Fits(R.string.map_check_fits),
}

internal data class MapCameraChecks(
    val requested: MapFinding = MapFinding.Unknown,
    val displayed: MapFinding = MapFinding.Unknown,
    val coverage: MapFinding = MapFinding.Unknown,
)

// The broad rectangle only flags unusual positions. All stations remain eligible.
internal fun MapSearchResults.checkLocations(): MapFinding {
    var status = MapFinding.Unknown
    for (station in stations) {
        val point = station.location ?: continue
        if (point.latitude == 0.0 && point.longitude == 0.0) return MapFinding.Origin
        if (point.latitude !in 35.0..48.0 || point.longitude !in 6.0..19.0) {
            status = MapFinding.OutsideRegion
        } else if (status == MapFinding.Unknown) {
            status = MapFinding.Ordinary
        }
    }
    return status
}

internal fun MapArea.checkExtent(): MapFinding {
    val span = maxOf(north - south, east - west)
    return when {
        singlePoint -> MapFinding.Point
        span <= 0.5 -> MapFinding.Local
        span <= 2.0 -> MapFinding.Wide
        else -> MapFinding.Extreme
    }
}

// Equal padding, no pitch or rotation. Compare in Web Mercator space, including for large spans.
internal fun MapArea.checkCenter(latitude: Double, longitude: Double): MapFinding {
    if (!latitude.isFinite() || !longitude.isFinite() || abs(latitude) >= 90.0) return MapFinding.Unknown
    fun y(degrees: Double) = asinh(tan(Math.toRadians(degrees)))
    val middle = Math.toDegrees(atan(sinh((y(north) + y(south)) / 2)))
    val latTolerance = maxOf(0.0001, (north - south) * 0.01)
    val lonTolerance = maxOf(0.0001, (east - west) * 0.01)
    return when {
        abs(latitude - middle) <= latTolerance && abs(longitude - (east + west) / 2) <= lonTolerance ->
            MapFinding.Aligned
        latitude in south..north && longitude in west..east -> MapFinding.Offset
        else -> MapFinding.OutsideBounds
    }
}

// Normalized screen positions of the north-west and south-east corners at initial fit.
internal fun MapArea.checkCoverage(left: Float, top: Float, right: Float, bottom: Float): MapFinding = when {
    !left.isFinite() || !top.isFinite() || !right.isFinite() || !bottom.isFinite() -> MapFinding.Unknown
    left > right || top > bottom -> MapFinding.Unknown
    left < -0.01f || top < -0.01f || right > 1.01f || bottom > 1.01f -> MapFinding.Clipped
    singlePoint -> MapFinding.Point
    maxOf(right - left, bottom - top) < 0.25f -> MapFinding.Small
    else -> MapFinding.Fits
}
