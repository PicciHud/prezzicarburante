package com.dado.prezzicarburante.data.map

import android.content.Context
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Dispatcher
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.maplibre.android.maps.MapLibreMapOptions

internal class MapHttpSession<Options : Any>(
    val source: MapTileSource,
    val resources: Call.Factory,
    val options: Options,
)

private val transport by lazy {
    OkHttpClient.Builder()
        .dispatcher(Dispatcher().apply {
            maxRequests = 4
            maxRequestsPerHost = 4
        })
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .callTimeout(30, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .retryOnConnectionFailure(false)
        .addNetworkInterceptor { chain ->
            // Reject error responses before OkHttp can issue a follow-up (e.g. 503 with Retry-After: 0).
            val response = chain.proceed(chain.request())
            val encodings = response.headers("Content-Encoding")
            if (response.code != 200 ||
                (encodings.isNotEmpty() && !encodings.singleOrNull().equals("gzip", ignoreCase = true))
            ) {
                response.close()
                throw IOException("Map request failed")
            }
            response
        }
        .build()
}

// The future map screen must pass the user's explicit first-use decision.
internal suspend fun openMapSession(
    context: Context,
    style: MapStyle,
    noticeAccepted: Boolean,
): MapHttpSession<MapLibreMapOptions> = startMapSession(
    style, noticeAccepted, { accepted -> prepareMapPrivacy(context, accepted) }, ::mapClient,
)

// Keep the order of the privacy check, metadata call and rendering factory identical in offline checks.
internal suspend fun <Options : Any> startMapSession(
    style: MapStyle,
    noticeAccepted: Boolean,
    preparePrivacy: suspend (Boolean) -> Options?,
    clientFor: (MapResourcePolicy?) -> Call.Factory,
): MapHttpSession<Options> {
    val options = preparePrivacy(noticeAccepted) ?: throw IOException("Map privacy checks failed")
    currentCoroutineContext().ensureActive()
    val request = Request.Builder().url(MapResourcePolicy.TILE_JSON_URL).build()
    val call = clientFor(null).newCall(request)
    val source = suspendCancellableCoroutine<MapTileSource> { continuation ->
        continuation.invokeOnCancellation { call.cancel() }
        if (!continuation.isActive) return@suspendCancellableCoroutine
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                continuation.resumeWithException(IOException("Map metadata unavailable"))
            }

            override fun onResponse(call: Call, response: Response) {
                if (!continuation.isActive) {
                    response.close()
                    return
                }
                try {
                    val metadata = response.use { parseMapTileSource(style, it.body.bytes()) }
                    continuation.resume(metadata)
                } catch (_: IOException) {
                    continuation.resumeWithException(IOException("Invalid map metadata"))
                }
            }
        })
    }
    currentCoroutineContext().ensureActive()
    return MapHttpSession(source, clientFor(source.policy), options)
}

private fun mapClient(policy: MapResourcePolicy?): Call.Factory = transport.newBuilder()
    .addInterceptor { chain -> mapExchange(policy, chain.request(), chain::proceed) }
    .build()

// A null policy grants access to the metadata endpoint only. Rendering never falls back to it.
internal fun mapExchange(
    policy: MapResourcePolicy?,
    request: Request,
    proceed: (Request) -> Response,
): Response {
    val url = request.url.toString()
    val kind = if (policy == null) {
        if (!MapResourcePolicy.allowsTileJson(request.method, url)) throw IOException("Denied metadata request")
        MapResourceKind.TileJson
    } else {
        policy.classify(request.method, url) ?: throw IOException("Denied map resource")
    }
    if (request.body != null || request.headers.names().any { !isSdkHeader(it) }) {
        throw IOException("Unexpected map request headers or body")
    }

    // Drop the SDK's device-specific identifier, validators and tags. Never forward a caller's Host.
    val outgoing = Request.Builder().url(request.url).header("User-Agent", "PrezziCarburante-MapPreview").build()
    return proceed(outgoing).use { response ->
        if (response.request.url != outgoing.url || response.request.method != "GET" ||
            response.code != 200 || response.priorResponse != null || response.header("Content-Range") != null
        ) throw IOException("Unexpected map response")

        val bytes = readMapBody(kind, response)
        validateMapPayload(kind, bytes)
        // MapLibre buffers the entire body and reads cache headers. Pass back only checked data.
        Response.Builder()
            .request(outgoing)
            .protocol(response.protocol)
            .code(200)
            .message("OK")
            .header("Content-Type", kind.mediaType)
            .body(bytes.toResponseBody(response.body.contentType()))
            .build()
    }
}

private fun isSdkHeader(name: String): Boolean =
    name.equals("User-Agent", true) || name.equals("If-None-Match", true) || name.equals("If-Modified-Since", true)

private fun readMapBody(kind: MapResourceKind, response: Response): ByteArray {
    val body = response.body
    val mime = response.headers("Content-Type").singleOrNull()?.toMediaTypeOrNull()
    if (mime == null || mime != body.contentType() ||
        "${mime.type}/${mime.subtype}" != kind.mediaType || response.header("Content-Encoding") != null
    ) throw IOException("Unexpected map content type or encoding")

    val lengths = response.headers("Content-Length")
    val declared = lengths.singleOrNull()?.takeIf { it.all { digit -> digit in '0'..'9' } }?.toLongOrNull()
    val limit = kind.maxBytes.toLong()
    if (lengths.isNotEmpty() && (declared == null || declared !in 1..limit)) {
        throw IOException("Invalid map response length")
    }
    // Application interceptors run after transparent gzip decoding. The length may be absent.
    val source = body.source()
    if (source.request(limit + 1)) throw IOException("Map response too large")
    val bytes = source.buffer.readByteArray()
    if (bytes.isEmpty() || (declared != null && bytes.size.toLong() != declared)) {
        throw IOException("Incomplete map response")
    }
    return bytes
}
