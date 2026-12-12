package com.dado.prezzicarburante.data.nearby

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import android.os.SystemClock
import com.dado.prezzicarburante.data.mimit.StationCoordinates
import kotlin.coroutines.resume
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

private const val LOCATION_TIMEOUT_MS = 30_000L
private const val NANOS_PER_MILLISECOND = 1_000_000L
private const val NANOS_PER_SECOND = 1_000_000_000L
private const val FRESH_AGE_NANOS = 30L * NANOS_PER_SECOND
private const val MAX_AGE_NANOS = 120L * NANOS_PER_SECOND

internal data class LocationSample(val point: StationCoordinates, val measuredAtNanos: Long)
internal data class SearchLocation(val point: StationCoordinates, val fallbackAgeSeconds: Long? = null)

private fun Location?.sample(provider: String, source: String, trace: ((String) -> Unit)?): LocationSample? {
    if (this == null) {
        trace?.invoke("$provider $source missing")
        return null
    }
    if (latitude !in -90.0..90.0 || longitude !in -180.0..180.0) {
        trace?.invoke("$provider $source invalid_coordinates")
        return null
    }
    if (elapsedRealtimeNanos <= 0L) {
        trace?.invoke("$provider $source invalid_timestamp")
        return null
    }
    if (trace != null) {
        val age = SystemClock.elapsedRealtimeNanos() - elapsedRealtimeNanos
        trace("$provider $source ageMs=${age / NANOS_PER_MILLISECOND}")
    }
    return LocationSample(StationCoordinates(latitude, longitude), elapsedRealtimeNanos)
}

/** The caller cancels the coroutine when the search leaves the foreground. */
internal suspend fun approximateLocation(context: Context): SearchLocation? {
    val trace = locationDiagnostics()
    trace?.invoke("start")
    try {
        val result = lookupLocation(context, trace)
        trace?.invoke("end result=${if (result == null) "unavailable" else "selected"}")
        return result
    } catch (cancelled: CancellationException) {
        trace?.invoke("end cancelled")
        throw cancelled
    } catch (denied: SecurityException) {
        trace?.invoke("end permission_denied")
        throw denied
    }
}

private suspend fun lookupLocation(context: Context, trace: ((String) -> Unit)?): SearchLocation? {
    val manager = context.getSystemService(LocationManager::class.java)
    if (manager == null) {
        trace?.invoke("location_service_unavailable")
        return null
    }
    if (context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
        throw SecurityException("Approximate location permission required")
    }
    if (!manager.isLocationEnabled) {
        trace?.invoke("location_disabled")
        return null
    }
    val providers = listOf(LocationManager.FUSED_PROVIDER, LocationManager.NETWORK_PROVIDER)
        .filter { provider ->
            val present = manager.hasProvider(provider)
            val enabled = present && manager.isProviderEnabled(provider)
            trace?.invoke("$provider present=$present enabled=$enabled")
            enabled
        }

    val result = resolveLocation(
        providers,
        current = { provider ->
            suspendCancellableCoroutine<LocationSample?> { continuation ->
                val signal = CancellationSignal()
                val start = trace?.let { SystemClock.elapsedRealtime() } ?: 0L
                trace?.invoke("$provider current requested")
                continuation.invokeOnCancellation {
                    signal.cancel()
                    trace?.invoke("$provider current cancelled")
                }
                try {
                    manager.getCurrentLocation(provider, signal, context.mainExecutor) { location ->
                        trace?.invoke("$provider current responseMs=${SystemClock.elapsedRealtime() - start}")
                        continuation.resume(location.sample(provider, "current", trace))
                    }
                } catch (_: IllegalArgumentException) {
                    // Android may remove a provider after the availability check.
                    trace?.invoke("$provider current unavailable")
                    continuation.resume(null)
                }
            }
        },
        lastKnown = { provider ->
            if (context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                throw SecurityException("Approximate location permission required")
            }
            if (manager.isLocationEnabled && manager.isProviderEnabled(provider)) {
                try {
                    manager.getLastKnownLocation(provider).sample(provider, "last", trace)
                } catch (_: IllegalArgumentException) {
                    trace?.invoke("$provider last unavailable")
                    null
                }
            } else {
                trace?.invoke("$provider last disabled")
                null
            }
        },
        elapsedNanos = SystemClock::elapsedRealtimeNanos,
        trace = trace,
    )
    if (result != null && !manager.isLocationEnabled) {
        trace?.invoke("location_disabled")
        return null
    }
    return result
}

internal suspend fun resolveLocation(
    providers: List<String>,
    current: suspend (String) -> LocationSample?,
    lastKnown: (String) -> LocationSample?,
    elapsedNanos: () -> Long,
    trace: ((String) -> Unit)? = null,
): SearchLocation? {
    if (providers.isEmpty()) return null
    currentCoroutineContext().ensureActive()

    // Keep candidates only for this lookup. Recheck their age after waiting for Android.
    var latest: LocationSample? = null
    fun consider(provider: String, sample: LocationSample?) {
        if (sample == null) return
        if (sample.measuredAtNanos !in 1L..elapsedNanos()) {
            trace?.invoke("$provider rejected=invalid_or_future_timestamp")
            return
        }
        if (sample.measuredAtNanos > (latest?.measuredAtNanos ?: 0L)) {
            latest = sample
            trace?.invoke("$provider newest")
        } else {
            trace?.invoke("$provider ignored=not_newer")
        }
    }

    fun freshLocation(): SearchLocation? {
        val sample = latest ?: return null
        val age = elapsedNanos() - sample.measuredAtNanos
        if (age in 0L until FRESH_AGE_NANOS) {
            trace?.invoke("fresh ageMs=${age / NANOS_PER_MILLISECOND}")
            return SearchLocation(sample.point)
        }
        trace?.invoke("not_fresh ageMs=${age / NANOS_PER_MILLISECOND}")
        return null
    }

    providers.forEach { consider(it, lastKnown(it)) }
    freshLocation()?.let { return it }

    var exhausted = false
    val fresh = withTimeoutOrNull(LOCATION_TIMEOUT_MS) {
        val pending = providers.associateWith { provider -> async { current(provider) } }.toMutableMap()
        try {
            while (pending.isNotEmpty()) {
                val (provider, sample) = select<Pair<String, LocationSample?>> {
                    for ((name, request) in pending) {
                        request.onAwait { name to it }
                    }
                }
                pending.remove(provider)
                consider(provider, sample)
                freshLocation()?.let { return@withTimeoutOrNull it }
            }
            exhausted = true
            null
        } finally {
            pending.values.forEach { it.cancel() }
        }
    }
    if (fresh != null) return fresh

    currentCoroutineContext().ensureActive()
    trace?.invoke(if (exhausted) "current exhausted" else "current timeout")
    providers.forEach { consider(it, lastKnown(it)) }
    val fallback = latest
    if (fallback == null) {
        trace?.invoke("fallback missing")
        return null
    }
    val age = elapsedNanos() - fallback.measuredAtNanos
    if (age !in 0L..MAX_AGE_NANOS) {
        trace?.invoke("fallback rejected=age ageMs=${age / NANOS_PER_MILLISECOND}")
        return null
    }
    trace?.invoke("fallback accepted ageMs=${age / NANOS_PER_MILLISECOND}")
    return SearchLocation(fallback.point, age / NANOS_PER_SECOND)
}
