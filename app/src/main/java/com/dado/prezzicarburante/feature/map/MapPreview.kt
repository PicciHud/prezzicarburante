package com.dado.prezzicarburante.feature.map

import android.content.Context
import android.view.View
import android.widget.FrameLayout
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.view.doOnLayout
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.dado.prezzicarburante.data.map.MapHttpSession
import com.dado.prezzicarburante.data.map.MapNetworkWarning
import com.dado.prezzicarburante.data.map.MapRenderCalls
import com.dado.prezzicarburante.data.map.MapRequests
import com.dado.prezzicarburante.data.map.MapStyle
import com.dado.prezzicarburante.data.map.fileName
import com.dado.prezzicarburante.data.map.mapNetworkSnapshot
import com.dado.prezzicarburante.data.map.monitorMapConnectivity
import com.dado.prezzicarburante.data.map.openMapSession
import com.dado.prezzicarburante.data.map.renderMapStyle
import com.dado.prezzicarburante.data.map.reviewedMapStyle
import com.dado.prezzicarburante.data.mimit.StationCoordinates
import com.dado.prezzicarburante.feature.search.SearchFuel
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style

// A preview owns one foreground interval. No MapView or camera state is retained by the ViewModel.
internal class MapPreview(
    private val app: Context,
    private val scope: CoroutineScope,
    private val style: MapStyle,
    private val accepted: Boolean,
    private val area: MapArea,
    private val visit: MapVisitState,
) : DefaultLifecycleObserver {
    class Content(val session: MapHttpSession<MapLibreMapOptions>, val json: String)

    val panels = MapPanels()
    var content by mutableStateOf<Content?>(null)
        private set
    var loading by mutableStateOf(true)
        private set
    var failed by mutableStateOf(false)
        private set
    var networkWarning by mutableStateOf<MapNetworkWarning?>(null)
        private set
    var incompleteTiles by mutableStateOf(false)
        private set

    var reloading by mutableStateOf(false)
        private set
    // null means there is no callback. A tap must then validate the active network.
    private var validated by mutableStateOf<Boolean?>(false)
    val canReload get() = canReloadMap(loading, incompleteTiles, validated, reloading) &&
        (validated == null || networkWarning == null)
    private var savedCamera: CameraPosition? = null
    private var attempt: MapRenderAttempt? = null
    private var tileObserver: MapTileObserver? = null
    private var connectivity: AutoCloseable? = null
    private var opening: Job? = null
    private var deadline: Job? = null
    private var view: MapView? = null
    private var prices: MapPriceOverlay? = null
    private var calls: MapRenderCalls? = null
    private var resumed = false
    private var startedView = false
    private var resumedView = false

    override fun onStart(owner: LifecycleOwner) {
        if (failed || opening != null) return
        loading = true
        opening = scope.launch {
            try {
                val document = withContext(Dispatchers.IO) {
                    val bytes = app.assets.open("map/${style.fileName}").use { it.readBytes() }
                    reviewedMapStyle(style, bytes)
                }
                val session = openMapSession(app, style, accepted)
                val json = withContext(Dispatchers.Default) { renderMapStyle(document, session.source) }
                content = Content(session, json)
                deadline = scope.launch {
                    delay(30_000)
                    if (loading) fail()
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: IOException) {
                fail()
            } catch (_: RuntimeException) {
                fail()
            } catch (_: LinkageError) {
                fail()
            }
        }
    }

    override fun onResume(owner: LifecycleOwner) {
        resumed = true
        resumeView()
    }

    override fun onPause(owner: LifecycleOwner) {
        resumed = false
        pauseView()
    }

    override fun onStop(owner: LifecycleOwner) {
        try {
            visit.capture(loading) {
                val camera = prices?.cameraPosition() ?: savedCamera ?: return@capture null
                val target = camera.target ?: return@capture null
                MapVisitState.Camera(
                    target.latitude, target.longitude, camera.zoom, camera.bearing, camera.tilt,
                    paddedForStation = prices?.padded == true,
                )
            }
        } finally {
            close()
        }
    }

    override fun onDestroy(owner: LifecycleOwner) = close()

    fun updatePrices(
        data: Content,
        items: List<MapPriceMarker>,
        fuel: SearchFuel,
        reference: MapReference?,
        insets: MapInsets,
        onPick: (List<Int>) -> Unit,
    ) {
        if (content !== data) return
        val overlay = prices ?: return
        overlay.updateInsets(insets)
        overlay.submit(items, fuel, reference, onPick)
    }

    fun restoreStation(data: Content, items: List<MapPriceMarker>, index: Int) {
        if (content !== data || loading) return
        prices?.restoreStation(items, index, visit.camera?.paddedForStation == true)
    }

    fun selectFromList(data: Content, items: List<MapPriceMarker>, index: Int) {
        if (content === data && !loading) prices?.selectFromList(items, index)
    }

    fun stationMeasured(data: Content, items: List<MapPriceMarker>, index: Int, height: Int) {
        if (content === data) prices?.stationMeasured(items, index, height)
    }

    fun recentre(results: MapSearchResults, entry: MapPriceMarker?) {
        if (loading || reloading) return
        val point = results.recentrePoint(visit.fit?.centre ?: return, entry) ?: return
        prices?.recentre(point)
    }

    fun chooseStation(data: Content, items: List<MapPriceMarker>, index: Int) {
        if (content === data) prices?.chooseStation(items, index)
    }

    fun clearSelection(data: Content) {
        if (content === data) prices?.clearSelection()
    }

    fun mount(context: Context, data: Content, station: StationCoordinates?, insets: MapInsets): FrameLayout {
        val frame = FrameLayout(context)
        frame.isSaveFromParentEnabled = false
        if (data !== content) return frame
        val overlay = try {
            MapPriceOverlay(context, insets, panels::covers) {
                val current = attempt
                frame.post { if (current != null && attempt === current) renderFailed() }
            }.also {
                prices = it
                frame.addView(it, FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT,
                ))
            }
        } catch (_: RuntimeException) {
            fail()
            return frame
        } catch (_: LinkageError) {
            fail()
            return frame
        }
        startRenderer(frame, data, overlay, station, null)
        return frame
    }

    fun reload() {
        val data = content ?: return
        val overlay = prices ?: return
        val frame = overlay.parent as? FrameLayout ?: return
        if (!canReload) return
        if (validated == null) {
            networkWarning = mapNetworkSnapshot(app)
        }
        if (networkWarning != null) return
        val camera = try {
            overlay.cameraPosition() ?: savedCamera ?: return
        } catch (_: RuntimeException) {
            return
        } catch (_: LinkageError) {
            return
        }
        savedCamera = camera
        reloading = true
        stopRenderer()
        startRenderer(frame, data, overlay, null, camera)
    }

    private fun startRenderer(
        frame: FrameLayout,
        data: Content,
        overlay: MapPriceOverlay,
        station: StationCoordinates?,
        restore: CameraPosition?,
    ) {
        val current = MapRenderAttempt()
        attempt = current
        if (restore != null) {
            deadline = scope.launch {
                delay(30_000)
                if (attempt === current && reloading) {
                    // Keep a partial map usable and allow a late success or an explicit retry.
                    reloading = false
                    incompleteTiles = true
                }
            }
        }
        try {
            val bounds = LatLngBounds.from(area.north, area.east, area.south, area.west)
            val requested = station?.let { LatLng(it.latitude, it.longitude) }
            // Manual reload reuses its overlay. A foreground return has fresh panel measurements.
            val returning = if (restore == null) visit.camera else null
            val camera = restore ?: returning?.let {
                CameraPosition.Builder()
                    .target(LatLng(it.latitude, it.longitude))
                    .zoom(it.zoom)
                    .bearing(it.bearing)
                    .tilt(it.tilt)
                    .build()
            } ?: CameraPosition.Builder().target(requested ?: bounds.center).zoom(INITIAL_ZOOM_LIMIT).build()
            val options = data.session.options.camera(camera).textureMode(true)
                .attributionEnabled(false).logoEnabled(false)
            fun checkReady() {
                if (!current.finishIfReady(attempt)) return
                deadline?.cancel()
                overlay.visibility = View.VISIBLE
                loading = false
                reloading = false
                savedCamera = null
                incompleteTiles = current.incomplete
            }
            val requests = MapRenderCalls(data.session.resources) {
                frame.post {
                    current.vectorReceived = true
                    checkReady()
                }
            }
            calls = requests
            MapRequests.install(requests)
            if (connectivity == null) {
                validated = false
                connectivity = monitorMapConnectivity(
                    app, scope,
                    onNetworkChange = { state ->
                        validated = state == null
                        calls?.let { MapRequests.networkChanged(it, state) }
                    },
                    show = { networkWarning = it },
                )
                if (connectivity == null) validated = null
            }
            val map = MapView(frame.context, options)
            map.isSaveFromParentEnabled = false
            view = map
            frame.addView(map, 0, FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT,
            ))
            map.onCreate(null)
            map.addOnDidFailLoadingMapListener {
                frame.post { if (view === map) renderFailed() }
            }
            map.addOnDidFinishRenderingMapListener { fully ->
                if (fully) frame.post {
                    if (view !== map || content !== data) return@post
                    current.rendered = true
                    checkReady()
                }
            }
            map.onStart()
            startedView = true
            resumeView()
            map.getMapAsync { ready ->
                if (view !== map) return@getMapAsync
                map.doOnLayout {
                    if (view !== map || content !== data) return@doOnLayout
                    try {
                        val measured = overlay.insets
                        val position = restore ?: if (returning != null) {
                            CameraPosition.Builder(camera)
                                .padding(0.0, measured.top.toDouble(), 0.0, measured.bottom.toDouble())
                                .build()
                        } else {
                            // Fit once before the local style can request any tiles.
                            val fitPadding = measured.fitPadding(map.width, map.height)
                            val fit = if (area.singlePoint) camera else {
                                checkNotNull(ready.getCameraForLatLngBounds(bounds, fitPadding))
                            }
                            // Capture the ordinary fit before a station opened from List overrides the target.
                            val centre = checkNotNull(fit.target)
                            val initial = visit.initialFit(StationCoordinates(centre.latitude, centre.longitude), fit.zoom)
                            CameraPosition.Builder(fit).apply {
                                if (requested != null) target(requested)
                                zoom(initial.zoom)
                                padding(0.0, measured.top.toDouble(), 0.0, measured.bottom.toDouble())
                            }.build()
                        }
                        ready.moveCamera(CameraUpdateFactory.newCameraPosition(position))
                        overlay.attach(ready, if (restore == null) checkNotNull(visit.fit).zoom else null)
                        tileObserver = MapTileObserver(map, ready, data.session.source) { incomplete ->
                            if (attempt === current) {
                                current.incomplete = incomplete
                                if (savedCamera == null) {
                                    incompleteTiles = incomplete
                                    if (!incomplete && validated == null) networkWarning = null
                                }
                            }
                        }
                        ready.setStyle(Style.Builder().fromJson(data.json))
                    } catch (_: RuntimeException) {
                        frame.post { if (view === map) renderFailed() }
                    } catch (_: LinkageError) {
                        frame.post { if (view === map) renderFailed() }
                    }
                }
            }
        } catch (_: RuntimeException) {
            renderFailed()
        } catch (_: LinkageError) {
            renderFailed()
        }
    }

    private fun resumeView() {
        if (resumed && startedView && !resumedView) {
            view?.onResume()
            resumedView = true
        }
    }

    private fun pauseView() {
        if (resumedView) view?.onPause()
        resumedView = false
    }

    private fun fail() {
        failed = true
        close()
    }

    private fun renderFailed() {
        if (savedCamera == null) return fail()
        stopRenderer()
        reloading = false
        incompleteTiles = true
    }

    private fun stopRenderer() {
        attempt = null
        deadline?.cancel()
        deadline = null
        tileObserver?.close()
        tileObserver = null
        prices?.detachMap()
        calls?.let(MapRequests::release)
        calls = null
        pauseView()
        val previous = view
        view = null
        if (startedView) previous?.onStop()
        startedView = false
        previous?.onDestroy()
        if (previous != null) (previous.parent as? FrameLayout)?.removeView(previous)
    }

    fun close() {
        connectivity?.close()
        connectivity = null
        validated = false
        networkWarning = null
        opening?.cancel()
        opening = null
        stopRenderer()
        savedCamera = null
        reloading = false
        incompleteTiles = false
        content = null
        prices?.release()
        prices = null
        panels.map = null
    }
}
