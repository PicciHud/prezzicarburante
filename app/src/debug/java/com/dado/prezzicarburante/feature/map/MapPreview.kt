package com.dado.prezzicarburante.feature.map

import android.content.Context
import android.widget.FrameLayout
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style

// A preview owns one foreground interval. No MapView or camera state is retained by the ViewModel.
internal class MapPreview(
    private val app: Context,
    private val scope: CoroutineScope,
    private val style: MapStyle,
    private val accepted: Boolean,
) : DefaultLifecycleObserver {
    class Content(val session: MapHttpSession<MapLibreMapOptions>, val json: String)

    var content by mutableStateOf<Content?>(null)
        private set
    var loading by mutableStateOf(true)
        private set
    var failed by mutableStateOf(false)
        private set

    private var opening: Job? = null
    private var deadline: Job? = null
    private var view: MapView? = null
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

    fun mount(context: Context, data: Content): FrameLayout {
        val frame = FrameLayout(context)
        frame.isSaveFromParentEnabled = false
        if (data !== content) return frame
        try {
            // Fixed public test point, Arese station 30892. Never read a device fix or search state.
            val camera = CameraPosition.Builder().target(LatLng(45.56176088, 9.05329227)).zoom(14.0).build()
            val options = data.session.options.camera(camera).textureMode(true)
                .attributionEnabled(false).logoEnabled(false)
            var tileReceived = false
            var rendered = false
            fun checkReady() {
                if (content === data && tileReceived && rendered) {
                    deadline?.cancel()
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
            map.onCreate(null)
            map.addOnDidFailLoadingMapListener {
                frame.post { if (view === map) fail() }
            }
            map.addOnDidFinishRenderingMapListener { fully ->
                if (fully) frame.post {
                    rendered = true
                    checkReady()
                }
            }
            map.onStart()
            startedView = true
            resumeView()
            map.getMapAsync { ready ->
                if (view === map) {
                    try {
                        ready.setStyle(Style.Builder().fromJson(data.json))
                    } catch (_: RuntimeException) {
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
        opening?.cancel()
        opening = null
        deadline?.cancel()
        deadline = null
        calls?.let(MapRequests::release)
        calls = null
        content = null
        pauseView()
        val previous = view
        view = null
        if (startedView) previous?.onStop()
        startedView = false
        previous?.onDestroy()
    }
}
