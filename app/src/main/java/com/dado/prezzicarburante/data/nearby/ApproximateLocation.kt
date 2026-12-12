package com.dado.prezzicarburante.data.nearby

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.CancellationSignal
import com.dado.prezzicarburante.data.mimit.StationCoordinates
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

/** A single foreground fix; the caller cancels the coroutine when the activity stops. */
internal suspend fun approximateLocation(context: Context): StationCoordinates? {
    val manager = context.getSystemService(LocationManager::class.java) ?: return null
    if (context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
        throw SecurityException("Approximate location permission required")
    }
    if (!manager.isLocationEnabled) return null
    val provider = listOf(LocationManager.FUSED_PROVIDER, LocationManager.NETWORK_PROVIDER)
        .firstOrNull { manager.hasProvider(it) && manager.isProviderEnabled(it) } ?: return null

    return withTimeoutOrNull(30_000L) {
        suspendCancellableCoroutine<StationCoordinates?> { continuation ->
            val signal = CancellationSignal()
            continuation.invokeOnCancellation { signal.cancel() }
            manager.getCurrentLocation(provider, signal, context.mainExecutor) { location ->
                val point = location?.takeIf { it.latitude in -90.0..90.0 && it.longitude in -180.0..180.0 }
                continuation.resume(point?.let { StationCoordinates(it.latitude, it.longitude) })
            }
        }
    }
}
