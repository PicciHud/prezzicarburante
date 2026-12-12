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
import kotlinx.coroutines.async
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

private const val LOCATION_TIMEOUT_MS = 30_000L
private const val NANOS_PER_SECOND = 1_000_000_000L
private const val FRESH_AGE_NANOS = 30L * NANOS_PER_SECOND
private const val MAX_AGE_NANOS = 120L * NANOS_PER_SECOND

internal data class LocationSample(val point: StationCoordinates, val measuredAtNanos: Long)
internal data class SearchLocation(val point: StationCoordinates, val fallbackAgeSeconds: Long? = null)

private fun Location.sample(): LocationSample? {
    if (latitude !in -90.0..90.0 || longitude !in -180.0..180.0) return null
    if (elapsedRealtimeNanos <= 0L) return null
    return LocationSample(StationCoordinates(latitude, longitude), elapsedRealtimeNanos)
}

/** The caller cancels the coroutine when the search leaves the foreground. */
internal suspend fun approximateLocation(context: Context): SearchLocation? {
    val manager = context.getSystemService(LocationManager::class.java) ?: return null
    if (context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
        throw SecurityException("Approximate location permission required")
    }
    if (!manager.isLocationEnabled) return null
    val providers = listOf(LocationManager.FUSED_PROVIDER, LocationManager.NETWORK_PROVIDER)
        .filter { manager.hasProvider(it) && manager.isProviderEnabled(it) }

    val result = resolveLocation(
        providers,
        current = { provider ->
            suspendCancellableCoroutine<LocationSample?> { continuation ->
                val signal = CancellationSignal()
                continuation.invokeOnCancellation { signal.cancel() }
                try {
                    manager.getCurrentLocation(provider, signal, context.mainExecutor) { location ->
                        continuation.resume(location?.sample())
                    }
                } catch (_: IllegalArgumentException) {
                    // Android may remove a provider after the availability check.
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
                    manager.getLastKnownLocation(provider)?.sample()
                } catch (_: IllegalArgumentException) {
                    null
                }
            } else null
        },
        elapsedNanos = SystemClock::elapsedRealtimeNanos,
    )
    return result?.takeIf { manager.isLocationEnabled }
}

internal suspend fun resolveLocation(
    providers: List<String>,
    current: suspend (String) -> LocationSample?,
    lastKnown: (String) -> LocationSample?,
    elapsedNanos: () -> Long,
): SearchLocation? {
    if (providers.isEmpty()) return null
    currentCoroutineContext().ensureActive()

    // Keep candidates only for this lookup. Recheck their age after waiting for Android.
    var latest: LocationSample? = null
    fun consider(sample: LocationSample?) {
        if (sample == null || sample.measuredAtNanos !in 1L..elapsedNanos()) return
        if (sample.measuredAtNanos > (latest?.measuredAtNanos ?: 0L)) latest = sample
    }

    fun freshLocation(): SearchLocation? {
        val sample = latest ?: return null
        val age = elapsedNanos() - sample.measuredAtNanos
        return if (age in 0L until FRESH_AGE_NANOS) SearchLocation(sample.point) else null
    }

    providers.forEach { consider(lastKnown(it)) }
    freshLocation()?.let { return it }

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
                consider(sample)
                freshLocation()?.let { return@withTimeoutOrNull it }
            }
            null
        } finally {
            pending.values.forEach { it.cancel() }
        }
    }
    if (fresh != null) return fresh

    currentCoroutineContext().ensureActive()
    providers.forEach { consider(lastKnown(it)) }
    val fallback = latest ?: return null
    val age = elapsedNanos() - fallback.measuredAtNanos
    if (age !in 0L..MAX_AGE_NANOS) return null
    return SearchLocation(fallback.point, age / NANOS_PER_SECOND)
}
