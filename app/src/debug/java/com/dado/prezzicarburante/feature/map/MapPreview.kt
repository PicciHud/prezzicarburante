package com.dado.prezzicarburante.feature.map

import android.content.Context
import android.graphics.PointF
import android.view.View
import android.widget.FrameLayout
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.view.doOnLayout
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.dado.prezzicarburante.data.map.MapHttpSession
import com.dado.prezzicarburante.data.map.MapRenderCalls
import com.dado.prezzicarburante.data.map.MapRequests
import com.dado.prezzicarburante.data.map.MapStyle
import com.dado.prezzicarburante.data.map.fileName
import com.dado.prezzicarburante.data.map.openMapSession
import com.dado.prezzicarburante.data.map.renderMapStyle
import com.dado.prezzicarburante.data.map.reviewedMapStyle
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
import org.maplibre.android.maps.MapLibreMap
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

    var content by mutableStateOf<Content?>(null)
        private set
    var loading by mutableStateOf(true)
        private set
    var failed by mutableStateOf(false)
        private set
    var cameraChecks by mutableStateOf(MapCameraChecks())
        private set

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

    override fun onStop(owner: LifecycleOwner) = close()
    override fun onDestroy(owner: LifecycleOwner) = close()

    fun updatePrices(data: Content, items: List<MapPriceMarker>, fuel: SearchFuel, reference: MapReference?) {
        if (content === data) prices?.submit(items, fuel, reference)
    }

    fun mount(context: Context, data: Content): FrameLayout {
        val frame = FrameLayout(context)
        frame.isSaveFromParentEnabled = false
        if (data !== content) return frame
        try {
            val bounds = LatLngBounds.from(area.north, area.east, area.south, area.west)
            val camera = CameraPosition.Builder().target(bounds.center).zoom(INITIAL_ZOOM_LIMIT).build()
            val options = data.session.options.camera(camera).textureMode(true)
                .attributionEnabled(false).logoEnabled(false)
            val overlay = MapPriceOverlay(context) {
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
            var sample: (() -> MapCameraChecks?)? = null
            map.addOnDidFinishRenderingMapListener { fully ->
                if (fully) frame.post {
                    if (view !== map || content !== data) return@post
                    rendered = true
                    checkReady()
                    val read = sample ?: return@post
                    // A diagnostic failure must not change the preview's readiness or retry path.
                    val checks = try {
                        read() ?: return@post
                    } catch (_: RuntimeException) {
                        cameraChecks
                    } catch (_: LinkageError) {
                        cameraChecks
                    }
                    sample = null
                    cameraChecks = checks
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
                        check(map.width > 0 && map.height > 0)
                        val requested = if (!area.singlePoint) {
                            val inset = minOf(map.width, map.height) / 10
                            val fit = checkNotNull(ready.getCameraForLatLngBounds(bounds, IntArray(4) { inset }))
                            check(fit.target != null && fit.zoom.isFinite() && fit.zoom >= 0.0)
                            val position = CameraPosition.Builder(fit)
                                .zoom(minOf(fit.zoom, INITIAL_ZOOM_LIMIT)).build()
                            ready.moveCamera(CameraUpdateFactory.newCameraPosition(position))
                            position
                        } else camera
                        val target = requested.target
                        val initial = MapCameraChecks(
                            requested = target?.let { area.checkCenter(it.latitude, it.longitude) } ?: MapFinding.Unknown,
                        )
                        cameraChecks = initial
                        sample = { observeCamera(ready, map, initial) }
                        overlay.attach(ready)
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

    private fun observeCamera(ready: MapLibreMap, map: MapView, initial: MapCameraChecks): MapCameraChecks? {
        if (ready.style == null || map.width <= 0 || map.height <= 0) return null
        val projection = ready.projection
        val width = map.width.toFloat()
        val height = map.height.toFloat()
        val centre = projection.fromScreenLocation(PointF(width / 2, height / 2))
        val nw = projection.toScreenLocation(LatLng(area.north, area.west))
        val se = projection.toScreenLocation(LatLng(area.south, area.east))
        return initial.copy(
            displayed = area.checkCenter(centre.latitude, centre.longitude),
            coverage = area.checkCoverage(nw.x / width, nw.y / height, se.x / width, se.y / height),
        )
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
        opening?.cancel()
        opening = null
        deadline?.cancel()
        deadline = null
        calls?.let(MapRequests::release)
        calls = null
        content = null
        cameraChecks = MapCameraChecks()
        prices?.release()
        prices = null
        pauseView()
        val previous = view
        view = null
        if (startedView) previous?.onStop()
        startedView = false
        previous?.onDestroy()
    }
}

private const val INITIAL_ZOOM_LIMIT = 14.0
