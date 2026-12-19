package com.dado.prezzicarburante.feature.map

import com.dado.prezzicarburante.data.mimit.StationCoordinates
import kotlin.math.asinh
import kotlin.math.atan
import kotlin.math.sinh
import kotlin.math.tan
import org.maplibre.android.constants.GeometryConstants.MAX_MERCATOR_LATITUDE
import org.maplibre.android.constants.GeometryConstants.MIN_MERCATOR_LATITUDE

/** Geographic bounds include the optional reference and are independent of station order. */
internal data class MapArea(val north: Double, val east: Double, val south: Double, val west: Double) {
    override fun toString() = "MapArea"
    val singlePoint: Boolean get() = north == south && east == west

    // Mirror the farther edge on each axis so a symmetric fit keeps every station in view.
    fun centredOn(point: StationCoordinates?): MapArea {
        if (point == null || singlePoint) return this
        fun project(latitude: Double) = asinh(tan(Math.toRadians(latitude)))
        fun latitude(y: Double) = Math.toDegrees(atan(sinh(y)))
        val y = project(point.latitude)
        val halfHeight = maxOf(project(north) - y, y - project(south))
        val halfWidth = maxOf(east - point.longitude, point.longitude - west)
        val expanded = MapArea(
            north = maxOf(north, latitude(y + halfHeight)),
            east = maxOf(east, point.longitude + halfWidth),
            south = minOf(south, latitude(y - halfHeight)),
            west = minOf(west, point.longitude - halfWidth),
        )
        return expanded.takeIf {
            it.north <= MAX_MERCATOR_LATITUDE && it.south >= MIN_MERCATOR_LATITUDE &&
                it.west >= -180.0 && it.east <= 180.0
        } ?: this
    }
}

private val MapSearchResults.cameraAnchor: StationCoordinates?
    get() = if (radiusKm == null) municipalityCentre else reference?.point

internal fun MapSearchResults.cameraArea(): MapArea? = mapArea()?.centredOn(cameraAnchor)

internal fun MapSearchResults.mapArea(): MapArea? {
    if (stations.isEmpty()) return null
    val points = buildList<StationCoordinates> {
        for (station in stations) add(checkNotNull(station.location))
        cameraAnchor?.let { add(it) }
    }
    return MapArea(
        north = points.maxOf { it.latitude },
        east = points.maxOf { it.longitude },
        south = points.minOf { it.latitude },
        west = points.minOf { it.longitude },
    )
}

// Heights are measured in map pixels and can change while the native view stays mounted.
internal data class MapInsets(val top: Int, val bottom: Int) {
    // A resize can deliver the new map height before the controls and sheet have been measured.
    fun paddingChange(height: Int, sheetHeight: Int, applied: MapInsets): MapInsets? {
        val next = if (sheetHeight == 0) this else copy(bottom = bottom + sheetHeight)
        return next.takeIf { it != applied && it.top + it.bottom < height }
    }

    fun fitPadding(width: Int, height: Int): IntArray {
        val available = height - top - bottom
        require(width > 0 && available > 0)
        val margin = minOf(width, available) / 10
        // Fit symmetrically to preserve the geographic centre. Apply the actual offset separately.
        val vertical = (top + bottom) / 2 + margin
        return intArrayOf(margin, vertical, margin, vertical)
    }
}

internal const val INITIAL_ZOOM_LIMIT = 14.0

internal fun initialMapZoom(fitted: Double): Double {
    require(fitted.isFinite() && fitted >= 0.0)
    return minOf(fitted, INITIAL_ZOOM_LIMIT)
}
