package com.dado.prezzicarburante.feature.map

import com.dado.prezzicarburante.data.mimit.StationCoordinates

// Owned by one accepted Map screen, outside the replaceable renderer and startup retry.
internal class MapVisitState {
    // Keep the original framing independent of the user's last camera and native view.
    class Fit(val centre: StationCoordinates, val zoom: Double)
    class Camera(
        val latitude: Double,
        val longitude: Double,
        val zoom: Double,
        val bearing: Double,
        val tilt: Double,
        val paddedForStation: Boolean = false,
    )

    var fit: Fit? = null
        private set
    var camera: Camera? = null
        private set

    // A chooser has no unique station. Never retain indices from a retired overlay.
    var selectedStationId: Long? = null
        private set

    fun select(stationId: Long?) {
        selectedStationId = stationId
    }

    fun restoredIndex(results: MapSearchResults, markers: List<MapPriceMarker>): Int? =
        selectedStationId?.let { results.markerIndexFor(markers, it) }

    fun initialFit(centre: StationCoordinates, zoom: Double): Fit =
        fit ?: Fit(centre, initialMapZoom(zoom)).also { fit = it }

    fun capture(loading: Boolean, read: () -> Camera?) {
        // A second stop during startup must not overwrite the last usable camera.
        if (loading || fit == null) return
        val next = try {
            read()
        } catch (_: RuntimeException) {
            null
        } catch (_: LinkageError) {
            null
        } ?: return
        // MapLibre can return unwrapped longitudes after panning across the date line.
        if (next.latitude !in -90.0..90.0 || !next.longitude.isFinite() ||
            !next.zoom.isFinite() || next.zoom < 0.0 || !next.bearing.isFinite() || !next.tilt.isFinite()
        ) return
        camera = next
    }

    fun clear() {
        selectedStationId = null
        camera = null
        fit = null
    }
}
