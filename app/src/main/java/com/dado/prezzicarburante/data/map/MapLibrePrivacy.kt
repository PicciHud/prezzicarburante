package com.dado.prezzicarburante.data.map

import android.content.Context
import android.content.ContextWrapper
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Call
import org.maplibre.android.MapLibre
import org.maplibre.android.log.Logger
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.module.http.HttpRequestUtil
import org.maplibre.android.offline.OfflineManager
import org.maplibre.android.offline.OfflineRegion
import org.maplibre.android.storage.FileSource

private val privacyGuard = MapPrivacyGuard()

// All installation and teardown runs on the main thread. A stale view cannot detach its successor.
internal object MapRequests {
    private val denied = Call.Factory { throw IOException("Map rendering is disabled") }
    private var active: MapRenderCalls? = null
    private val network = MapNetworkOverride { MapLibre.setConnected(it) }

    fun requireIdle() {
        check(active == null)
        HttpRequestUtil.setOkHttpClient(denied)
        network.restore()
    }

    fun install(calls: MapRenderCalls) {
        check(active == null)
        HttpRequestUtil.setOkHttpClient(calls)
        active = calls
    }

    fun networkChanged(calls: MapRenderCalls, state: MapNetworkWarning?) {
        if (active === calls) network.update(state)
    }

    fun release(calls: MapRenderCalls) {
        if (active === calls) {
            HttpRequestUtil.setOkHttpClient(denied)
            active = null
            // Restoring automatic connectivity may wake native requests. Block HTTP first.
            network.restore()
        }
        calls.close()
    }
}

internal suspend fun prepareMapPrivacy(context: Context, noticeAccepted: Boolean): MapLibreMapOptions? =
    withContext(Dispatchers.Main.immediate) {
        val sdk = MapLibrePrivacy(context.applicationContext)
        if (privacyGuard.prepare(noticeAccepted, sdk)) sdk.options else null
    }

private class MapLibrePrivacy(private val app: Context) : MapPrivacySteps {
    private val storage by lazy { MapStorage(app.filesDir, app.cacheDir, app.noBackupFilesDir) }
    lateinit var options: MapLibreMapOptions
        private set

    override fun silenceLogger() {
        Logger.setVerbosity(Logger.NONE)
    }

    override fun hasInstance(): Boolean = MapLibre.hasInstance()

    override suspend fun verifyStorage() {
        withContext(Dispatchers.IO) {
            storage.verify()
            // MapLibre caches this first lookup. Never give the wrapper to the SDK singleton.
            val scoped = object : ContextWrapper(app) {
                override fun getFilesDir(): File = storage.directory
            }
            val selected = FileSource.getResourcesCachePath(scoped)
            check(storage.matches(selected, FileSource.getInternalCachePath(app)))
            check(FileSource.getResourcesCachePath(app) == selected)
        }
    }

    override fun initialize() {
        MapLibre.getInstance(app)
    }

    override fun blockHttpAndLogs() {
        // HttpRequestImpl initializes its identifier from MapLibre's application context.
        HttpRequestUtil.setLogEnabled(false)
        HttpRequestUtil.setPrintRequestUrlOnFailure(false)
        MapRequests.requireIdle()
    }

    override suspend fun offlineRegionsEmpty(): Boolean {
        val result = CompletableDeferred<Boolean>()
        OfflineManager.getInstance(app).listOfflineRegions(object : OfflineManager.ListOfflineRegionsCallback {
            override fun onList(offlineRegions: Array<OfflineRegion>?) {
                result.complete(offlineRegions != null && offlineRegions.isEmpty())
            }

            override fun onError(error: String) {
                result.complete(false)
            }
        })
        return result.await()
    }

    override suspend fun disableAmbientCache(): Boolean {
        val result = CompletableDeferred<Boolean>()
        OfflineManager.getInstance(app).setMaximumAmbientCacheSize(0L, object : OfflineManager.FileSourceCallback {
            override fun onSuccess() {
                result.complete(true)
            }

            override fun onError(message: String) {
                result.complete(false)
            }
        })
        return result.await()
    }

    override fun disableJournal(): Boolean {
        options = MapLibreMapOptions.createFromAttributes(app)
            .actionJournalEnabled(false)
            .actionJournalPath(storage.directory.absolutePath)
        return !options.getActionJournalEnabled() && options.getActionJournalPath() == storage.directory.absolutePath
    }
}
