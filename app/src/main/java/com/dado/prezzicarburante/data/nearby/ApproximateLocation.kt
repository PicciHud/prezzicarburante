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
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

private const val LOCATION_TIMEOUT_MS = 30_000L
private const val NANOS_PER_SECOND = 1_000_000_000L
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
    for (provider in providers) {
        val sample = withTimeoutOrNull(LOCATION_TIMEOUT_MS / providers.size) { current(provider) } ?: continue
        if (elapsedNanos() - sample.measuredAtNanos in 0L..MAX_AGE_NANOS) return SearchLocation(sample.point)
    }

    currentCoroutineContext().ensureActive()
    val samples = providers.mapNotNull(lastKnown)
    val now = elapsedNanos()
    val latest = samples.filter { now - it.measuredAtNanos in 0L..MAX_AGE_NANOS }
        .maxByOrNull { it.measuredAtNanos } ?: return null
    return SearchLocation(latest.point, (now - latest.measuredAtNanos) / NANOS_PER_SECOND)
}
