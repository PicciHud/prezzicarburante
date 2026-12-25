package com.dado.prezzicarburante.feature.map

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.dado.prezzicarburante.data.map.MapRecovery
import com.dado.prezzicarburante.data.map.MapTileKey
import com.dado.prezzicarburante.data.map.MapTileSource
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.tile.TileOperation

/** Observe the SDK's own recovery without starting requests or changing the camera. */
internal class MapTileObserver(
    private val view: MapView,
    private val map: MapLibreMap,
    private val source: MapTileSource,
    private val show: (Boolean) -> Unit,
) : AutoCloseable {
    private val handler = Handler(Looper.getMainLooper())
    private val recovery = MapRecovery()
    private var closed = false
    private var scheduled = Long.MAX_VALUE
    private val review = Runnable { checkVisibleTiles() }

    private val tiles = MapView.OnTileActionListener { op, x, y, z, wrap, overscaled, id ->
        if (id != "openmaptiles" && id != "ne2_shaded") return@OnTileActionListener
        if (op == TileOperation.StartParse || op == TileOperation.RequestedFromCache ||
            op == TileOperation.NullOp
        ) return@OnTileActionListener
        handler.post {
            if (!closed) {
                recovery.observe(MapTileKey(id, x, y, z, wrap, overscaled), op, SystemClock.uptimeMillis())
                scheduleReview()
            }
        }
    }
    private val idle = MapView.OnDidBecomeIdleListener {
        handler.post {
            if (!closed) {
                recovery.idle()
                scheduleReview()
            }
        }
    }
    private val moved = MapView.OnCameraDidChangeListener {
        handler.post { if (!closed) scheduleReview() }
    }

    init {
        view.addOnTileActionListener(tiles)
        view.addOnDidBecomeIdleListener(idle)
        view.addOnCameraDidChangeListener(moved)
    }

    // Coalesce bursts. Do not postpone a check indefinitely while tiles arrive.
    private fun scheduleReview(at: Long = SystemClock.uptimeMillis() + 100) {
        if (at >= scheduled) return
        scheduled = at
        handler.removeCallbacks(review)
        handler.postAtTime(review, at)
    }

    private fun checkVisibleTiles() {
        scheduled = Long.MAX_VALUE
        if (closed || view.width == 0 || view.height == 0) return
        if (!recovery.tracking) {
            show(false)
            return
        }
        val deadline = try {
            val zoom = map.cameraPosition.zoom
            val bounds = map.projection.visibleRegion.latLngBounds
            recovery.deadline { key ->
                key.matchesZoom(zoom, source.minZoom, source.maxZoom) &&
                    bounds.intersect(LatLngBounds.from(key.z, key.x, key.y)) != null
            }
        } catch (_: RuntimeException) {
            // A transient projection failure must not tear down the map.
            return
        }
        val now = SystemClock.uptimeMillis()
        show(deadline != null && deadline <= now)
        if (deadline != null && deadline > now) scheduleReview(deadline)
    }

    override fun close() {
        closed = true
        view.removeOnTileActionListener(tiles)
        view.removeOnDidBecomeIdleListener(idle)
        view.removeOnCameraDidChangeListener(moved)
        handler.removeCallbacksAndMessages(null)
        recovery.clear()
    }
}
