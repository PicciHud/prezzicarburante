package com.dado.prezzicarburante.data.map

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal enum class MapNetworkWarning { Offline, Unvalidated }

// Only an actual loss starts an override. A replacement network can be
// available for some time before Android validates Internet access.
internal class MapNetworkOverride(private val setConnected: (Boolean?) -> Unit) {
    private var restorePending = false

    fun update(state: MapNetworkWarning?) {
        when (state) {
            MapNetworkWarning.Offline -> if (!restorePending) {
                restorePending = true
                applyState(false)
            }
            MapNetworkWarning.Unvalidated -> Unit
            null -> restore()
        }
    }

    fun restore() {
        if (restorePending) applyState(null)
    }

    private fun applyState(value: Boolean?) {
        try {
            setConnected(value)
            if (value == null) restorePending = false
        } catch (_: RuntimeException) {
            // Keep warning delivery and session teardown available on SDK failure.
        } catch (_: LinkageError) {
            // The native connectivity listener may be unavailable.
        }
    }
}

// All events and the delay run on the preview's main thread. A replacement default
// network can arrive before the previous network's final callback.
internal class MapConnectivity<N : Any>(
    private val scope: CoroutineScope,
    private val onNetworkChange: (MapNetworkWarning?) -> Unit,
    private val waitForHandover: suspend () -> Unit = { delay(1_500) },
    private val show: (MapNetworkWarning?) -> Unit,
) {
    private var current: N? = null
    private var reported = false
    private var pending: Job? = null
    private var warning: MapNetworkWarning? = null
    private var closed = false

    fun register(subscribe: () -> Unit): Boolean = try {
        subscribe()
        true
    } catch (_: RuntimeException) {
        // Ignore callbacks queued before a registration failure.
        close()
        false
    }

    // Wait for onCapabilitiesChanged before treating a new network as validated.
    fun available(network: N) {
        if (closed || current == network) return
        if (reported && warning == null) {
            // A new default network cannot inherit the previous one's reload eligibility.
            reported = false
            onNetworkChange(MapNetworkWarning.Unvalidated)
        }
        current = network
    }

    fun capabilities(network: N, internet: Boolean, validated: Boolean) {
        if (network != current) return
        update(if (internet && validated) null else MapNetworkWarning.Unvalidated)
    }

    fun lost(network: N) {
        if (network != current) return
        current = null
        update(MapNetworkWarning.Offline)
    }

    fun initiallyOffline() {
        if (current == null) update(MapNetworkWarning.Offline)
    }

    private fun update(next: MapNetworkWarning?) {
        if (closed || (reported && next == warning)) return
        // Report initial validation for manual reload eligibility without changing the banner.
        reported = true
        onNetworkChange(next)
        if (next == warning) return
        warning = next
        pending?.cancel()
        if (next == null) {
            show(null)
        } else {
            pending = scope.launch {
                waitForHandover()
                show(next)
            }
        }
    }

    fun close() {
        closed = true
        current = null
        pending?.cancel()
    }
}

private fun networkManager(app: Context): ConnectivityManager? = try {
    app.getSystemService(ConnectivityManager::class.java)
} catch (_: RuntimeException) {
    null
}

// Used only for an explicit reload when callback registration was unavailable.
internal fun mapNetworkSnapshot(app: Context): MapNetworkWarning? {
    val manager = networkManager(app) ?: return MapNetworkWarning.Unvalidated
    return readMapNetwork({ manager.activeNetwork }) { network ->
        val capabilities = manager.getNetworkCapabilities(network)
        capabilities != null && capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }
}

internal fun <N : Any> readMapNetwork(active: () -> N?, validated: (N) -> Boolean): MapNetworkWarning? {
    return try {
        val network = active() ?: return MapNetworkWarning.Offline
        // Reject a handover between the network and capabilities reads.
        if (validated(network) && active() == network) null else MapNetworkWarning.Unvalidated
    } catch (_: RuntimeException) {
        MapNetworkWarning.Unvalidated
    }
}

internal fun monitorMapConnectivity(
    app: Context,
    scope: CoroutineScope,
    onNetworkChange: (MapNetworkWarning?) -> Unit,
    show: (MapNetworkWarning?) -> Unit,
): AutoCloseable? {
    val manager = networkManager(app) ?: return null
    val state = MapConnectivity<Network>(scope, onNetworkChange, show = show)
    val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) = state.available(network)

        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
            state.capabilities(
                network,
                capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET),
                capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED),
            )
        }

        override fun onLost(network: Network) = state.lost(network)
    }
    val registered = state.register {
        manager.registerDefaultNetworkCallback(callback, Handler(Looper.getMainLooper()))
    }
    if (!registered) return null
    // A disconnected device need not receive any initial callback.
    try {
        if (manager.activeNetwork == null) state.initiallyOffline()
    } catch (_: RuntimeException) {
        // Rely on subsequent callbacks if the initial snapshot is unavailable.
    }
    return AutoCloseable {
        state.close()
        try {
            manager.unregisterNetworkCallback(callback)
        } catch (_: RuntimeException) {
            // The retired observer ignores any callbacks already in transit.
        }
    }
}
