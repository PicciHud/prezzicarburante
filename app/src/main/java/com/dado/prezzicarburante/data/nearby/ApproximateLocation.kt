package com.dado.prezzicarburante.data.nearby

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.location.LocationRequest
import android.os.SystemClock
import com.dado.prezzicarburante.data.mimit.StationCoordinates
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.withTimeoutOrNull

private const val LOCATION_TIMEOUT_MS = 30_000L
private const val APPROXIMATE_TIMEOUT_MS = 6_000L
private const val NANOS_PER_SECOND = 1_000_000_000L
private const val MAX_APPROXIMATE_AGE_NANOS = 600L * NANOS_PER_SECOND

internal data class LocationSample(val point: StationCoordinates, val measuredAtNanos: Long) {
    fun approximateAt(now: Long): SearchLocation? {
        val age = now - measuredAtNanos
        if (measuredAtNanos <= 0L || age !in 0L..MAX_APPROXIMATE_AGE_NANOS) return null
        return SearchLocation(point, age / NANOS_PER_SECOND)
    }
}

internal data class SearchLocation(val point: StationCoordinates, val approximateAgeSeconds: Long?)

private fun Location.sample(): LocationSample? {
    if (latitude !in -90.0..90.0 || longitude !in -180.0..180.0) return null
    if (elapsedRealtimeNanos <= 0L) return null
    return LocationSample(StationCoordinates(latitude, longitude), elapsedRealtimeNanos)
}

/** The caller cancels the coroutine when the search leaves the foreground. */
internal suspend fun currentLocation(context: Context): SearchLocation? {
    val requestedAtNanos = SystemClock.elapsedRealtimeNanos()
    val manager = context.getSystemService(LocationManager::class.java) ?: return null
    val precise = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    if (!precise &&
        context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED
    ) {
        throw SecurityException("Foreground location permission required")
    }
    if (!manager.isLocationEnabled) return null
    val providers = buildList {
        if (precise) add(LocationManager.GPS_PROVIDER)
        add(LocationManager.FUSED_PROVIDER)
        add(LocationManager.NETWORK_PROVIDER)
    }.filter { manager.hasProvider(it) && manager.isProviderEnabled(it) }

    if (!precise) {
        val latest = providers.mapNotNull { provider ->
            if (context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                throw SecurityException("Foreground location permission required")
            }
            try {
                val sample = manager.getLastKnownLocation(provider)?.sample()
                sample?.takeIf { it.measuredAtNanos <= SystemClock.elapsedRealtimeNanos() }
            } catch (_: IllegalArgumentException) {
                null
            }
        }.maxByOrNull { it.measuredAtNanos }
        val cached = latest?.approximateAt(SystemClock.elapsedRealtimeNanos())
        if (cached != null) {
            if (!manager.isLocationEnabled) return null
            return cached
        }
    }

    val request = LocationRequest.Builder(0L)
        .setDurationMillis(if (precise) LOCATION_TIMEOUT_MS else APPROXIMATE_TIMEOUT_MS)
        .apply { if (precise) setQuality(LocationRequest.QUALITY_HIGH_ACCURACY) }
        .build()
    val result = resolveLocation(
        providers,
        requestedAtNanos,
        updates = { provider ->
            callbackFlow {
                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        location.sample()?.let { trySend(it) }
                    }

                    override fun onProviderDisabled(provider: String) {
                        close()
                    }
                }
                if (context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
                    (precise || context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED)
                ) {
                    throw SecurityException("Foreground location permission required")
                }
                try {
                    manager.requestLocationUpdates(provider, request, context.mainExecutor, listener)
                } catch (_: IllegalArgumentException) {
                    // Android may remove a provider after the availability check.
                    close()
                    return@callbackFlow
                }
                awaitClose { manager.removeUpdates(listener) }
            }
        },
        elapsedNanos = SystemClock::elapsedRealtimeNanos,
        precise = precise,
    ) ?: return null
    if (!manager.isLocationEnabled) return null
    if (precise) return SearchLocation(result.point, null)
    return result.approximateAt(SystemClock.elapsedRealtimeNanos())
}

internal suspend fun resolveLocation(
    providers: List<String>,
    requestedAtNanos: Long,
    updates: (String) -> Flow<LocationSample>,
    elapsedNanos: () -> Long,
    precise: Boolean = true,
): LocationSample? {
    if (providers.isEmpty()) return null
    currentCoroutineContext().ensureActive()

    val result = withTimeoutOrNull(if (precise) LOCATION_TIMEOUT_MS else APPROXIMATE_TIMEOUT_MS) {
        val pending = providers.associateWith { provider ->
            async {
                // A provider can deliver an older fix first. Keep listening for a new one.
                updates(provider).firstOrNull { sample ->
                    val measured = sample.measuredAtNanos
                    val now = elapsedNanos()
                    when {
                        measured <= 0L || measured > now -> false
                        precise -> measured >= requestedAtNanos
                        else -> now - measured <= MAX_APPROXIMATE_AGE_NANOS
                    }
                }
            }
        }.toMutableMap()
        try {
            while (pending.isNotEmpty()) {
                val (provider, sample) = select<Pair<String, LocationSample?>> {
                    for ((name, update) in pending) {
                        update.onAwait { name to it }
                    }
                }
                pending.remove(provider)
                if (sample != null) return@withTimeoutOrNull sample
            }
            null
        } finally {
            pending.values.forEach { it.cancel() }
        }
    }
    currentCoroutineContext().ensureActive()
    return result
}
