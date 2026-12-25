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

    private var tileObserver: MapTileObserver? = null
    private var connectivity: AutoCloseable? = null
    private var opening: Job? = null
    private var deadline: Job? = null
    private var view: MapView? = null
    private var prices: MapPriceOverlay? = null
    private var fittedCentre: StationCoordinates? = null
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

    override fun onStop(owner: LifecycleOwner) = close()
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

    fun selectFromList(data: Content, items: List<MapPriceMarker>, index: Int) {
        if (content === data && !loading) prices?.selectFromList(items, index)
    }

    fun stationMeasured(data: Content, items: List<MapPriceMarker>, index: Int, height: Int) {
        if (content === data) prices?.stationMeasured(items, index, height)
    }

    fun recentre(results: MapSearchResults, entry: MapPriceMarker?) {
        if (loading) return
        val point = results.recentrePoint(fittedCentre ?: return, entry) ?: return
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
        try {
            val bounds = LatLngBounds.from(area.north, area.east, area.south, area.west)
            val requested = station?.let { LatLng(it.latitude, it.longitude) }
            val camera = CameraPosition.Builder().target(requested ?: bounds.center).zoom(INITIAL_ZOOM_LIMIT).build()
            val options = data.session.options.camera(camera).textureMode(true)
                .attributionEnabled(false).logoEnabled(false)
            val overlay = MapPriceOverlay(context, insets, panels::covers) {
                frame.post { if (content === data) fail() }
            }
            prices = overlay
            var tileReceived = false
            var rendered = false
            fun checkReady() {
                if (content === data && tileReceived && rendered) {
                    deadline?.cancel()
                    overlay.visibility = View.VISIBLE
                    loading = false
                }
            }
            val requests = MapRenderCalls(data.session.resources) {
                frame.post {
                    tileReceived = true
                    checkReady()
                }
            }
            calls = requests
            MapRequests.install(requests)
            connectivity = monitorMapConnectivity(
                app, scope,
                onNetworkChange = { MapRequests.networkChanged(requests, it) },
                show = { networkWarning = it },
            )
            val map = MapView(context, options)
            map.isSaveFromParentEnabled = false
            view = map
            frame.addView(map, FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT,
            ))
            frame.addView(overlay, FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT,
            ))
            map.onCreate(null)
            map.addOnDidFailLoadingMapListener {
                frame.post { if (view === map) fail() }
            }
            map.addOnDidFinishRenderingMapListener { fully ->
                if (fully) frame.post {
                    if (view !== map || content !== data) return@post
                    rendered = true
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
                        // Fit once before the local style can request any tiles.
                        val measured = overlay.insets
                        val fitPadding = measured.fitPadding(map.width, map.height)
                        val fit = if (area.singlePoint) camera else {
                            checkNotNull(ready.getCameraForLatLngBounds(bounds, fitPadding))
                        }
                        // Capture the ordinary fit before a station opened from List overrides the target.
                        val centre = checkNotNull(fit.target)
                        fittedCentre = StationCoordinates(centre.latitude, centre.longitude)
                        val position = CameraPosition.Builder(fit).apply {
                            if (requested != null) target(requested)
                            zoom(initialMapZoom(fit.zoom))
                            padding(0.0, measured.top.toDouble(), 0.0, measured.bottom.toDouble())
                        }.build()
                        ready.moveCamera(CameraUpdateFactory.newCameraPosition(position))
                        overlay.attach(ready, position.zoom)
                        tileObserver = MapTileObserver(map, ready, data.session.source) { incomplete ->
                            if (view === map && content === data) incompleteTiles = incomplete
                        }
                        ready.setStyle(Style.Builder().fromJson(data.json))
                    } catch (_: RuntimeException) {
                        frame.post { if (view === map) fail() }
                    } catch (_: LinkageError) {
                        frame.post { if (view === map) fail() }
                    }
                }
            }
        } catch (_: RuntimeException) {
            fail()
        } catch (_: LinkageError) {
            fail()
        }
        return frame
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

    fun close() {
        tileObserver?.close()
        tileObserver = null
        incompleteTiles = false
        connectivity?.close()
        connectivity = null
        networkWarning = null
        opening?.cancel()
        opening = null
        deadline?.cancel()
        deadline = null
        calls?.let(MapRequests::release)
        calls = null
        content = null
        prices?.release()
        prices = null
        panels.map = null
        fittedCentre = null
        pauseView()
        val previous = view
        view = null
        if (startedView) previous?.onStop()
        startedView = false
        previous?.onDestroy()
    }
}
