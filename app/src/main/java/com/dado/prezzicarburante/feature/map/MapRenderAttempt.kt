package com.dado.prezzicarburante.feature.map

// Each native view owns its own readiness signals. Never combine events from two views.
internal class MapRenderAttempt {
    var vectorReceived = false
    var rendered = false
    var incomplete = false
    private var finished = false

    fun finishIfReady(active: MapRenderAttempt?): Boolean {
        if (this !== active || finished || !vectorReceived || !rendered) return false
        finished = true
        return true
    }
}

internal fun canReloadMap(loading: Boolean, incomplete: Boolean, validated: Boolean?, reloading: Boolean) =
    !loading && incomplete && validated != false && !reloading
